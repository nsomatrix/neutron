package javax.bluetooth;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import javax.obex.PasswordAuthentication;
import org.junit.Test;

public class DataElementAndObexTest {

    @Test
    public void testDataElementGetValueAllSupportedReferenceTypes() {
        DataElement urlEl = new DataElement(DataElement.URL, "http://example.com");
        assertEquals("http://example.com", urlEl.getValue());

        DataElement strEl = new DataElement(DataElement.STRING, "hello");
        assertEquals("hello", strEl.getValue());

        UUID uuid = new UUID(0x1101L);
        DataElement uuidEl = new DataElement(DataElement.UUID, uuid);
        assertEquals(uuid, uuidEl.getValue());

        byte[] raw = new byte[] { 1, 2, 3, 4, 5, 6, 7, 8 };
        DataElement uInt8El = new DataElement(DataElement.U_INT_8, raw);
        byte[] copy = (byte[]) uInt8El.getValue();
        assertArrayEquals(raw, copy);
        copy[0] = 99;
        assertEquals(1, ((byte[]) uInt8El.getValue())[0]);

        DataElement seq = new DataElement(DataElement.DATSEQ);
        seq.addElement(strEl);
        Object seqVal = seq.getValue();
        assertTrue(seqVal instanceof Enumeration);
        Enumeration<?> en = (Enumeration<?>) seqVal;
        assertTrue(en.hasMoreElements());
        assertEquals(strEl, en.nextElement());
    }

    @Test(expected = ClassCastException.class)
    public void testDataElementGetValueOnIntegerTypeThrowsClassCastException() {
        DataElement intEl = new DataElement(DataElement.U_INT_1, 42);
        intEl.getValue();
    }

    @Test
    public void testObexPasswordAuthenticationReturnsDefensivelyClonedCredentials() {
        byte[] user = "alice".getBytes(StandardCharsets.UTF_8);
        byte[] pass = "secret".getBytes(StandardCharsets.UTF_8);
        PasswordAuthentication auth = new PasswordAuthentication(user, pass);

        user[0] = 'X';
        pass[0] = 'Y';

        assertArrayEquals("alice".getBytes(StandardCharsets.UTF_8), auth.getUserName());
        assertArrayEquals("secret".getBytes(StandardCharsets.UTF_8), auth.getPassword());

        byte[] gotPass = auth.getPassword();
        assertNotNull(gotPass);
        gotPass[0] = 'Z';
        assertArrayEquals("secret".getBytes(StandardCharsets.UTF_8), auth.getPassword());
    }
}

