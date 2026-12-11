/**
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 *
 *  You may not use this file except in compliance with at least one of
 *  the above two licenses.
 *
 *  You may obtain a copy of the LGPL at
 *      http://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
 *
 *  You may obtain a copy of the AL at
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the LGPL or the AL for the specific language governing permissions and
 *  limitations.
 *
 *  @version $Id$
 */
package org.neutron.device.j2se;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

import org.neutron.device.Device;
import org.neutron.device.DeviceFactory;
import org.neutron.device.impl.ButtonName;
import org.neutron.device.impl.SoftButton;
import org.neutron.log.Logger;

/**
 * Maps keyboard and mouse events to Buttons
 * 
 * @author vlads
 * 
 */
public class J2SEDeviceButtonsHelper {

	private static Map devices = new WeakHashMap();

	private static class DeviceInformation {

		Map keyboardKeyCodes = new HashMap();

		Map keyboardCharCodes = new HashMap();

		Map functions = new HashMap();
	}

	public static SoftButton getSoftButton(MouseEvent ev) {
		Iterator it = DeviceFactory.getDevice().getSoftButtons().iterator();
		while (it.hasNext()) {
			SoftButton button = (SoftButton) it.next();
			if (button.isVisible()) {
				org.neutron.device.impl.Rectangle pb = button.getPaintable();
				if (pb != null && pb.contains(ev.getX(), ev.getY())) {
					return button;
				}
			}
		}
		return null;
	}

	public static J2SEButton getSkinButton(MouseEvent ev) {
		for (Enumeration en = DeviceFactory.getDevice().getButtons().elements(); en.hasMoreElements();) {
			J2SEButton button = (J2SEButton) en.nextElement();
			if (button.getShape() != null) {
				if (button.getShape().contains(ev.getX(), ev.getY())) {
					return button;
				}
			}
		}
		return null;
	}

	public static J2SEButton getButton(KeyEvent ev) {
		return getButton(DeviceFactory.getDevice(), ev);
	}

	static J2SEButton getButton(Device dev, KeyEvent ev) {
		DeviceInformation inf = getDeviceInformation(dev);
		J2SEButton button = (J2SEButton) inf.keyboardCharCodes.get(Integer.valueOf(ev.getKeyChar()));
		if (button != null) {
			return button;
		}
		return (J2SEButton) inf.keyboardKeyCodes.get(Integer.valueOf(ev.getKeyCode()));
	}

	public static J2SEButton getButton(ButtonName functionalName) {
		return getButton(DeviceFactory.getDevice(), functionalName);
	}

	static J2SEButton getButton(Device dev, ButtonName functionalName) {
		DeviceInformation inf = getDeviceInformation(dev);
		return (J2SEButton) inf.functions.get(functionalName);
	}

	private static DeviceInformation getDeviceInformation(Device dev) {
		DeviceInformation inf;
		synchronized (J2SEDeviceButtonsHelper.class) {
			inf = (DeviceInformation) devices.get(dev);
			if (inf == null) {
				inf = createDeviceInformation(dev);
				devices.put(dev, inf);
			}
		}
		return inf;
	}

	private static void indexButton(DeviceInformation inf, J2SEButton button) {
		int keyCodes[] = button.getKeyboardKeyCodes();
		if (keyCodes != null) {
			for (int i = 0; i < keyCodes.length; i++) {
				inf.keyboardKeyCodes.put(Integer.valueOf(keyCodes[i]), button);
			}
		}
		char charCodes[] = button.getKeyboardCharCodes();
		if (charCodes != null) {
			for (int i = 0; i < charCodes.length; i++) {
				inf.keyboardCharCodes.put(Integer.valueOf(charCodes[i]), button);
			}
		}
		inf.functions.put(button.getFunctionalName(), button);
	}

	private static DeviceInformation createDeviceInformation(Device dev) {
		DeviceInformation inf = new DeviceInformation();
		boolean hasModeChange = false;
		for (Enumeration en = dev.getButtons().elements(); en.hasMoreElements();) {
			J2SEButton button = (J2SEButton) en.nextElement();
			indexButton(inf, button);
			if (button.isModeChange()) {
				hasModeChange = true;
			}
		}

		// Correction to missing code in xml
		if (!hasModeChange) {
			J2SEButton button = (J2SEButton) inf.functions.get(ButtonName.KEY_POUND);
			if (button != null) {
				button.setModeChange();
			} else {
				Logger.warn("Device has no ModeChange and POUND buttons");
			}
		}

		if (inf.functions.get(ButtonName.DELETE) == null) {
			J2SEButton deleteBtn = new J2SEButton(ButtonName.DELETE);
			dev.getButtons().add(deleteBtn);
			indexButton(inf, deleteBtn);
		}
		if (inf.functions.get(ButtonName.BACK_SPACE) == null) {
			J2SEButton backSpaceBtn = new J2SEButton(ButtonName.BACK_SPACE);
			dev.getButtons().add(backSpaceBtn);
			indexButton(inf, backSpaceBtn);
		}
		return inf;
	}
}
