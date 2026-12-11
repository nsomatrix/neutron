/*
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
 *  Contributor(s):
 *    3GLab
 *    
 *  @version $Id$    
 */

package org.neutron;

import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.midlet.MIDlet;

import org.neutron.app.launcher.Launcher;

/**
 * 
 * Enables access to MIDlet and MIDletAccess by threadLocal
 *
 */
public class MIDletBridge {

	static Neutron emulator = null;

	static ThreadLocal /*<MIDletContext>*/ threadMIDletContexts = null;
	
	static Map /*<MIDlet, MIDletContext>*/ midletContexts = null;

	static volatile MIDlet currentMIDlet = null;

	public static void setNeutron(Neutron emulator) {
		MIDletBridge.emulator = emulator;
		
		if (threadMIDletContexts == null) { 
			threadMIDletContexts = new ThreadLocal();
		}
		if (midletContexts == null) {
			midletContexts = java.util.Collections.synchronizedMap(new WeakHashMap());
		}
	}
	
	public static Neutron getNeutron() {
		return emulator;
	}
	
	public static void setThreadMIDletContext(MIDletContext midletContext) {
		threadMIDletContexts.set(midletContext);
	}
	
	public static void registerMIDletAccess(MIDletAccess accessor) {
		if (threadMIDletContexts == null) {
			threadMIDletContexts = new ThreadLocal();
		}
		if (midletContexts == null) {
			midletContexts = java.util.Collections.synchronizedMap(new WeakHashMap());
		}
		MIDletContext c = (MIDletContext)threadMIDletContexts.get();
		if (c == null) {
			//throw new Error("setThreadMIDletContext should be called");
			c = new MIDletContext();
			setThreadMIDletContext(c);
		}
		c.setMIDletAccess(accessor);
		registerMIDletContext(c);
	}
	
	public static void registerMIDletContext(MIDletContext midletContext) {
		midletContexts.put(midletContext.getMIDlet(), midletContext);
	}

	public static MIDletContext getMIDletContext(MIDlet midlet) {
		if (midlet == null) {
			return null;
		}
		if (midletContexts != null) {
			MIDletContext ctx = (MIDletContext) midletContexts.get(midlet);
			if (ctx != null) {
				return ctx;
			}
		}
		if (threadMIDletContexts != null) {
			MIDletContext threadCtx = (MIDletContext) threadMIDletContexts.get();
			if (threadCtx != null && threadCtx.getMIDlet() == midlet) {
				return threadCtx;
			}
		}
		return null;
	}
	
	public static MIDletContext getMIDletContext() {
		if (threadMIDletContexts == null) {
			return null;
		}
		MIDletContext c = (MIDletContext)threadMIDletContexts.get();
		if (c != null) {
			return c;
		}
		return getMIDletContext(currentMIDlet);
	}

	public static void setCurrentMIDlet(MIDlet midlet) {
		currentMIDlet = midlet;
	}

	public static MIDlet getCurrentMIDlet() {
		MIDletContext c = getMIDletContext();
		if (c == null) {
			return null;
		}
		return c.getMIDlet();
	}
	
	public static MIDletAccess getMIDletAccess() {
		MIDletContext c = getMIDletContext();
		if (c == null) {
			return null;
		}
		return c.getMIDletAccess();
	}

	public static MIDletAccess getMIDletAccess(MIDlet midlet) {
		MIDletContext ctx = getMIDletContext(midlet);
		if (ctx == null) {
			return null;
		}
		return ctx.getMIDletAccess();
	}

	
	public static RecordStoreManager getRecordStoreManager() {
		return emulator.getRecordStoreManager();
	}

	public static String getAppProperty(String key) {
		return emulator.getAppProperty(key);
	}
	
	public static InputStream getResourceAsStream(Class origClass, String name) {
		return emulator.getResourceAsStream(origClass, name);
	}


	public static void notifyDestroyed() {
		MIDletContext midletContext = getMIDletContext();
		emulator.notifyDestroyed(midletContext);
		destroyMIDletContext(midletContext);
	}

	public static void destroyMIDletContext(MIDletContext midletContext) {
		if (midletContext == null) {
			return;
		}
		emulator.destroyMIDletContext(midletContext);
		synchronized (midletContexts) {
			if (midletContexts.containsValue(midletContext)) {
				for (Iterator i = midletContexts.entrySet().iterator(); i.hasNext();) {
					Map.Entry entry = (Map.Entry) i.next();
					if (entry.getValue() == midletContext) {
						midletContexts.remove(entry.getKey());
						break;
					}
				}
			}
		}
	}
	
	public static int checkPermission(String permission) {
		return emulator.checkPermission(permission);
	}
	
	public static boolean platformRequest(String URL) throws ConnectionNotFoundException {
		return emulator.platformRequest(URL);
	}

	public static void clear() {
		
		currentMIDlet = null;
		
		synchronized (midletContexts) {
			MIDletContext launcherContext = null;
			Object launcherKey = null;
			for (Iterator i = midletContexts.entrySet().iterator(); i.hasNext();) {
				Map.Entry entry = (Map.Entry) i.next();
				MIDlet test = ((MIDletContext) entry.getValue()).getMIDlet();
				if (test instanceof Launcher) {
					launcherKey = entry.getKey();
					launcherContext = (MIDletContext) entry.getValue();
					break;
				}
			}
			midletContexts.clear();
			if (launcherContext != null) {
				midletContexts.put(launcherKey, launcherContext);
			}
		}
	}

	public static MIDletContext getMIDletContext(Display display) {
		if (display == null) {
			return null;
		}
		synchronized (midletContexts) {
			for (Iterator i = midletContexts.values().iterator(); i.hasNext();) {
				MIDletContext context = (MIDletContext) i.next();
				if (context.getMIDletAccess() != null) {
					DisplayAccess da = context.getMIDletAccess().getDisplayAccess();
					if (da != null && da.getDisplay() == display) {
						return context;
					}
				}
			}
		}
		return null;
	}
	
	static final Map /*<GameCanvas, GameCanvasKeyAccess>*/ gameCanvasAccesses = java.util.Collections.synchronizedMap(new WeakHashMap());	

	public static GameCanvasKeyAccess getGameCanvasKeyAccess(GameCanvas gameCanvas) {
		return (GameCanvasKeyAccess) gameCanvasAccesses.get(gameCanvas);
	}

	public static void registerGameCanvasKeyAccess(GameCanvas gameCanvas, GameCanvasKeyAccess access) {
		gameCanvasAccesses.put(gameCanvas, access);
	}



}
