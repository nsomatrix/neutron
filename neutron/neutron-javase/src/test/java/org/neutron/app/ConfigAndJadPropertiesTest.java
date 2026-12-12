package org.neutron.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Vector;
import org.junit.Test;
import org.neutron.util.JadMidletEntry;
import org.neutron.util.JadProperties;

public class ConfigAndJadPropertiesTest {

    @Test
    public void testGetDeviceEntryDisplaySizeNullSafe() {
        assertNull(Config.getDeviceEntryDisplaySize(null));
    }

    @Test
    public void testJadPropertiesHandlesMalformedAndUtf8MidletEntries() throws Exception {
        String jadContent =
                "MIDlet-Name: CaféTest\n" +
                "MIDlet-Vendor: Neutron\n" +
                "MIDlet-Version: 1.0.0\n" +
                "MIDlet-1: ValidApp, /icon.png, org.example.Main\n" +
                "MIDlet-2: MalformedSingleTokenWithoutCommas\n";
        JadProperties jad = new JadProperties();
        jad.read(new ByteArrayInputStream(jadContent.getBytes(StandardCharsets.UTF_8)));

        assertEquals("CaféTest", jad.getSuiteName());
        Vector entries = jad.getMidletEntries();
        assertNotNull(entries);
        assertEquals(1, entries.size());
        JadMidletEntry entry = (JadMidletEntry) entries.elementAt(0);
        assertEquals("ValidApp", entry.getName());
        assertEquals("org.example.Main", entry.getClassName());
    }
}

