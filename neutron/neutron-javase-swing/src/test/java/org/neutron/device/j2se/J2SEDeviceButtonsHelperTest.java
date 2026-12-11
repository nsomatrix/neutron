package org.neutron.device.j2se;

import java.awt.Component;
import java.awt.event.KeyEvent;
import org.junit.Test;
import org.neutron.device.impl.ButtonName;

import static org.junit.Assert.*;

public class J2SEDeviceButtonsHelperTest {

    @Test
    public void testBackspaceAndDeleteAreIndexedOnFirstLookupWithoutLeakingButtons() {
        J2SEDevice device = new J2SEDevice();
        int initialSize = device.getButtons().size();
        Component dummy = new Component() {};

        KeyEvent bsEvent = new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, KeyEvent.VK_BACK_SPACE, '\b');
        J2SEButton bsButton = J2SEDeviceButtonsHelper.getButton(device, bsEvent);
        assertNotNull("VK_BACK_SPACE must map to a J2SEButton on first lookup", bsButton);
        assertEquals(ButtonName.BACK_SPACE, bsButton.getFunctionalName());

        KeyEvent delEvent = new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, KeyEvent.VK_DELETE, KeyEvent.CHAR_UNDEFINED);
        J2SEButton delButton = J2SEDeviceButtonsHelper.getButton(device, delEvent);
        assertNotNull("VK_DELETE must map to a J2SEButton on first lookup", delButton);
        assertEquals(ButtonName.DELETE, delButton.getFunctionalName());

        assertSame(bsButton, J2SEDeviceButtonsHelper.getButton(device, ButtonName.BACK_SPACE));
        assertSame(delButton, J2SEDeviceButtonsHelper.getButton(device, ButtonName.DELETE));

        int sizeAfterFirstLookup = device.getButtons().size();
        assertTrue(sizeAfterFirstLookup <= initialSize + 2);

        // Subsequent lookups must not keep appending buttons
        J2SEDeviceButtonsHelper.getButton(device, bsEvent);
        J2SEDeviceButtonsHelper.getButton(device, delEvent);
        assertEquals(sizeAfterFirstLookup, device.getButtons().size());
    }
}
