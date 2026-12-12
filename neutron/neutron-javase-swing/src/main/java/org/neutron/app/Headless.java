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
 */
package org.neutron.app;

import java.io.InputStream;
import java.util.ArrayList;

import org.neutron.DisplayComponent;
import org.neutron.MIDletBridge;
import org.neutron.app.ui.Message;
import org.neutron.app.ui.noui.NoUiDisplayComponent;
import org.neutron.app.util.DeviceEntry;
import org.neutron.device.DeviceDisplay;
import org.neutron.device.EmulatorContext;
import org.neutron.device.FontManager;
import org.neutron.device.InputMethod;
import org.neutron.device.impl.DeviceImpl;
import org.neutron.device.j2se.J2SEDevice;
import org.neutron.device.j2se.J2SEDeviceDisplay;
import org.neutron.device.j2se.J2SEFontManager;
import org.neutron.device.j2se.J2SEInputMethod;
import org.neutron.log.Logger;

public class Headless {

	private Common emulator;

	private EmulatorContext context = new EmulatorContext() {

		private DisplayComponent displayComponent = new NoUiDisplayComponent();

		private InputMethod inputMethod = new J2SEInputMethod();

		private DeviceDisplay deviceDisplay = new J2SEDeviceDisplay(this);

		private FontManager fontManager = new J2SEFontManager();

		public DisplayComponent getDisplayComponent() {
			return displayComponent;
		}

		public InputMethod getDeviceInputMethod() {
			return inputMethod;
		}

		public DeviceDisplay getDeviceDisplay() {
			return deviceDisplay;
		}

		public FontManager getDeviceFontManager() {
			return fontManager;
		}

		public InputStream getResourceAsStream(Class origClass, String name) {
			javax.microedition.midlet.MIDlet current = MIDletBridge.getCurrentMIDlet();
			if (current != null) {
				return current.getClass().getResourceAsStream(name);
			}
			return origClass != null ? origClass.getResourceAsStream(name) : null;
		}
		
		public boolean platformRequest(final String URL) {
			if (URL == null || !org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
				return false;
			}
			new Thread(new Runnable() {
				public void run() {
					boolean opened = false;
					try {
						if (!java.awt.GraphicsEnvironment.isHeadless() && java.awt.Desktop.isDesktopSupported()) {
							java.awt.Desktop desktop = java.awt.Desktop.getDesktop();
							if (desktop.isSupported(java.awt.Desktop.Action.BROWSE)) {
								desktop.browse(new java.net.URI(URL));
								opened = true;
							}
						}
					} catch (Exception e) {
						org.neutron.log.Logger.error("Failed to open URL in browser: " + URL, e);
					}

					if (!opened) {
						org.neutron.log.Logger.info("MIDlet requested URL (fallback): " + URL);
					} else {
						org.neutron.log.Logger.info("MIDlet requested and opened URL: " + URL);
					}
				}
			}).start();

			return false;
		}
	};

	public Headless() {
		emulator = new Common(context);
	}

	public static void main(String[] args) {
		StringBuffer debugArgs = new StringBuffer();
		ArrayList params = new ArrayList();

		// Allow to override in command line
		// Non-persistent RMS
		params.add("--rms");
		params.add("memory");

		for (int i = 0; i < args.length; i++) {
			params.add(args[i]);
			if (debugArgs.length() != 0) {
				debugArgs.append(", ");
			}
			debugArgs.append("[").append(args[i]).append("]");
		}

		if (args.length > 0) {
			Logger.debug("headless arguments", debugArgs.toString());
		}

		Headless app = new Headless();

		DeviceEntry defaultDevice = new DeviceEntry("Resizable device", null, DeviceImpl.DEFAULT_LOCATION, true, false);

		app.emulator.initParams(params, defaultDevice, J2SEDevice.class);
		app.emulator.initMIDlet(true);
	}

}
