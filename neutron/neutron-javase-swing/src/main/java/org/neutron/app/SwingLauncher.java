package org.neutron.app;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import org.tukaani.xz.XZInputStream;

public class SwingLauncher {
    public static void main(String[] args) {
        try {
            URL payloadResource = SwingLauncher.class.getResource("/payload.jar.xz");
            if (payloadResource == null) {
                Main.main(args);
                return;
            }

            Path cacheDir = Paths.get(System.getProperty("user.home"), ".neutron", "cache", "swing");
            try {
                Files.createDirectories(cacheDir);
            } catch (Exception e) {
                cacheDir = Files.createTempDirectory("neutron-swing-cache-");
            }
            File tempDir = cacheDir.toFile();
            File payloadJar = new File(tempDir, "neutron-swing-payload.jar");

            java.net.URLConnection conn = payloadResource.openConnection();
            long resourceLength = conn.getContentLengthLong();
            long resourceModified = conn.getLastModified();
            File stampFile = new File(tempDir, "payload.stamp");
            String currentStamp = resourceLength + ":" + resourceModified;

            boolean cacheValid = false;
            if (payloadJar.exists() && payloadJar.length() > 0 && stampFile.exists()) {
                try {
                    String saved = new String(Files.readAllBytes(stampFile.toPath()), StandardCharsets.UTF_8).trim();
                    if (currentStamp.equals(saved)) {
                        cacheValid = true;
                    }
                } catch (Exception e) {
                    // Cache stamp unreadable; re-extract payload
                }
            }

            if (!cacheValid) {
                File tempFile = File.createTempFile("neutron-swing-payload-", ".tmp", tempDir);
                try {
                    try (InputStream is = conn.getInputStream();
                         XZInputStream xzIn = new XZInputStream(is);
                         FileOutputStream fos = new FileOutputStream(tempFile)) {
                        byte[] buffer = new byte[32768];
                        int n;
                        while ((n = xzIn.read(buffer)) != -1) {
                            fos.write(buffer, 0, n);
                        }
                        fos.flush();
                    }

                    try {
                        Files.move(tempFile.toPath(), payloadJar.toPath(),
                                StandardCopyOption.REPLACE_EXISTING,
                                StandardCopyOption.ATOMIC_MOVE);
                    } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                        Files.move(tempFile.toPath(), payloadJar.toPath(),
                                StandardCopyOption.REPLACE_EXISTING);
                    }

                    Files.write(stampFile.toPath(), currentStamp.getBytes(StandardCharsets.UTF_8));
                } finally {
                    Files.deleteIfExists(tempFile.toPath());
                }
            }

            String existingCp = System.getProperty("java.class.path");
            if (existingCp == null || !existingCp.contains(payloadJar.getAbsolutePath())) {
                System.setProperty("java.class.path", payloadJar.getAbsolutePath() + (existingCp != null && !existingCp.isEmpty() ? File.pathSeparator + existingCp : ""));
            }

            String targetClassName = "org.neutron.app.Main";
            if (args != null && args.length > 0 && ("--headless".equals(args[0]) || "-headless".equals(args[0]))) {
                targetClassName = "org.neutron.app.Headless";
                String[] stripped = new String[args.length - 1];
                System.arraycopy(args, 1, stripped, 0, stripped.length);
                args = stripped;
            }

            URLClassLoader classLoader = new URLClassLoader(new URL[]{payloadJar.toURI().toURL()}, SwingLauncher.class.getClassLoader());
            Thread.currentThread().setContextClassLoader(classLoader);
            Class<?> mainClass = Class.forName(targetClassName, true, classLoader);
            Method mainMethod = mainClass.getMethod("main", String[].class);
            mainMethod.invoke(null, (Object) args);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }
}

