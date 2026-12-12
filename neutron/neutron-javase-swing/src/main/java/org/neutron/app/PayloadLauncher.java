package org.neutron.app;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipFile;
import org.tukaani.xz.XZInputStream;

/**
 * Shared payload bootstrap used by the Swing and core launchers.
 *
 * <p>The release archive stores the real application classes as an XZ-compressed
 * JAR resource. This helper extracts that resource into a per-application cache
 * directory, validates the cached JAR and invokes the packaged main class.</p>
 */
final class PayloadLauncher {

    private static final String PAYLOAD_RESOURCE = "/payload.jar.xz";
    private static final String STAMP_FILE_NAME = "payload.stamp";
    private static final int COPY_BUFFER_SIZE = 32 * 1024;

    private PayloadLauncher() {
    }

    /**
     * Extracts the payload JAR when needed and returns a class loader for it.
     *
     * @return the payload class loader, or {@code null} when the current archive
     *         is a regular (non-packed) build without a payload resource
     */
    static ClassLoader prepare(Class<?> launcherClass, String cacheDirName, String payloadFileName) throws IOException {
        URL payloadResource = launcherClass.getResource(PAYLOAD_RESOURCE);
        if (payloadResource == null) {
            return null;
        }

        Path cacheDir = new File(System.getProperty("java.io.tmpdir", "."), cacheDirName).toPath();
        Files.createDirectories(cacheDir);

        Path payloadJar = cacheDir.resolve(payloadFileName);
        Path stampFile = cacheDir.resolve(STAMP_FILE_NAME);

        URLConnection connection = payloadResource.openConnection();
        long resourceLength = connection.getContentLengthLong();
        long resourceModified = connection.getLastModified();
        String currentStamp = payloadResource.toExternalForm() + '|' + resourceLength + '|' + resourceModified;

        if (!isCacheValid(payloadJar, stampFile, currentStamp)) {
            extractPayload(connection, cacheDir, payloadJar, stampFile, currentStamp);
        }

        String existingClassPath = System.getProperty("java.class.path");
        String payloadPath = payloadJar.toAbsolutePath().toString();
        if (existingClassPath == null || !existingClassPath.contains(payloadPath)) {
            System.setProperty("java.class.path",
                    existingClassPath == null || existingClassPath.isEmpty()
                            ? payloadPath
                            : payloadPath + File.pathSeparator + existingClassPath);
        }

        URLClassLoader classLoader = new URLClassLoader(
                new URL[] { payloadJar.toUri().toURL() }, launcherClass.getClassLoader());
        Thread.currentThread().setContextClassLoader(classLoader);
        return classLoader;
    }

    /**
     * Invokes the {@code main(String[])} method of the packaged application class.
     */
    static void invokeMain(ClassLoader classLoader, String mainClassName, String[] args) throws Exception {
        Class<?> mainClass = Class.forName(mainClassName, true, classLoader);
        Method mainMethod = mainClass.getMethod("main", String[].class);
        mainMethod.invoke(null, (Object) args);
    }

    private static boolean isCacheValid(Path payloadJar, Path stampFile, String expectedStamp) {
        try {
            if (!Files.isRegularFile(payloadJar) || Files.size(payloadJar) == 0L
                    || !Files.isRegularFile(stampFile)) {
                return false;
            }
            String actualStamp = new String(Files.readAllBytes(stampFile), StandardCharsets.UTF_8).trim();
            if (!expectedStamp.equals(actualStamp)) {
                return false;
            }
            // A cached file can be left behind by an interrupted copy or an
            // external cleanup tool; make sure it is still a readable archive.
            try (ZipFile ignored = new ZipFile(payloadJar.toFile())) {
                return true;
            }
        } catch (IOException e) {
            return false;
        }
    }

    private static void extractPayload(URLConnection connection, Path cacheDir, Path payloadJar,
            Path stampFile, String stamp) throws IOException {
        Path tempJar = Files.createTempFile(cacheDir, "neutron-payload-", ".tmp");
        try {
            try (InputStream input = connection.getInputStream();
                    XZInputStream xzInput = new XZInputStream(input);
                    OutputStream output = new BufferedOutputStream(Files.newOutputStream(tempJar), COPY_BUFFER_SIZE)) {
                byte[] buffer = new byte[COPY_BUFFER_SIZE];
                int read;
                while ((read = xzInput.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
            }

            moveAtomically(tempJar, payloadJar);
            writeStamp(cacheDir, stampFile, stamp);
        } finally {
            Files.deleteIfExists(tempJar);
        }
    }

    private static void writeStamp(Path cacheDir, Path stampFile, String stamp) throws IOException {
        Path tempStamp = Files.createTempFile(cacheDir, "payload-", ".stamp");
        try {
            Files.write(tempStamp, stamp.getBytes(StandardCharsets.UTF_8));
            moveAtomically(tempStamp, stampFile);
        } finally {
            Files.deleteIfExists(tempStamp);
        }
    }

    private static void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
