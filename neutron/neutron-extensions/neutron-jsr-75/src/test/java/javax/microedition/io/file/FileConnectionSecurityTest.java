package javax.microedition.io.file;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.Enumeration;
import javax.microedition.io.Connector;
import org.junit.BeforeClass;
import org.junit.Test;
import org.neutron.cldc.file.FileSystemFileConnection;

public class FileConnectionSecurityTest {

    @BeforeClass
    public static void initFs() {
        CreateTestFileSystem.init();
    }

    @Test
    public void testListEscapesRegexMetacharactersInFilter() throws Exception {
        File fsRoot = FileSystemFileConnection.getRoot(null);
        File dir = new File(fsRoot, "test/regexfilter");
        dir.mkdirs();
        File matching = new File(dir, "foo[1]bar.txt");
        File decoy = new File(dir, "foo1bar.txt");
        matching.createNewFile();
        decoy.createNewFile();

        FileConnection conn = (FileConnection) Connector.open("file:///test/regexfilter/", Connector.READ);
        try {
            Enumeration<?> items = conn.list("foo[1]*.txt", false);
            boolean sawMatching = false;
            boolean sawDecoy = false;
            while (items.hasMoreElements()) {
                String name = String.valueOf(items.nextElement());
                if ("foo[1]bar.txt".equals(name)) {
                    sawMatching = true;
                } else if ("foo1bar.txt".equals(name)) {
                    sawDecoy = true;
                }
            }
            assertTrue("Expected literal bracket match foo[1]bar.txt", sawMatching);
            assertFalse("Character class [1] must not match foo1bar.txt", sawDecoy);
        } finally {
            conn.close();
            matching.delete();
            decoy.delete();
            dir.delete();
        }
    }

    @Test
    public void testNegativeOffsetsRejected() throws Exception {
        FileConnection conn = (FileConnection) Connector.open("file:///test/dir1/f1.txt", Connector.READ_WRITE);
        try {
            try {
                conn.openOutputStream(-1L);
                fail("Negative offset to openOutputStream must throw IllegalArgumentException");
            } catch (IllegalArgumentException expected) {
                // expected
            }
            try {
                conn.truncate(-1L);
                fail("Negative offset to truncate must throw IllegalArgumentException");
            } catch (IllegalArgumentException expected) {
                // expected
            }
        } finally {
            conn.close();
        }
    }
}

