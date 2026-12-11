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
package org.neutron.app.util;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

import org.neutron.MIDletBridge;
import org.neutron.MIDletContext;
import org.neutron.log.Logger;
import org.neutron.util.ThreadUtils;

/**
 * MIDletContext is used to hold keys to running Threads created by  MIDlet  
 * 
 * @author vlads
 */
public class MIDletThread extends Thread {

	public static int graceTerminationPeriod = 5000;
	
	private static final String THREAD_NAME_PREFIX = "";
	
    static boolean debug = false;

	private static volatile boolean terminator = false;
	
	private static final Map midlets = Collections.synchronizedMap(new WeakHashMap());
	
    private static int threadInitNumber;
    
    private String callLocation;
    
    private static synchronized int nextThreadNum() {
    	return threadInitNumber++;
    }
    
	public MIDletThread() {
		super(THREAD_NAME_PREFIX + nextThreadNum());
		register(this);
	}
	
	public MIDletThread(Runnable target) {
		super(target, THREAD_NAME_PREFIX + nextThreadNum());
		register(this);
	}
	
	public MIDletThread(Runnable target, String name) {
		super(target, THREAD_NAME_PREFIX + name);
		register(this);
	}
	
	public MIDletThread(String name) {
		super(THREAD_NAME_PREFIX + name);
		register(this);
	}

	public static void sleep(long millis) throws InterruptedException {
		if (SleepManager.isSleepModeActive()) {
			SleepManager.checkSleep();
		}
		double multiplier = org.neutron.app.Config.getSpeedMultiplier();
		if (multiplier > 0.0 && multiplier != 1.0) {
			millis = (long) (millis / multiplier);
		}
		Thread.sleep(millis);
	}

	public static void sleep(long millis, int nanos) throws InterruptedException {
		if (SleepManager.isSleepModeActive()) {
			SleepManager.checkSleep();
		}
		double multiplier = org.neutron.app.Config.getSpeedMultiplier();
		if (multiplier > 0.0 && multiplier != 1.0) {
			long totalNanos = millis * 1000000L + nanos;
			totalNanos = (long) (totalNanos / multiplier);
			millis = totalNanos / 1000000L;
			nanos = (int) (totalNanos % 1000000L);
		}
		Thread.sleep(millis, nanos);
	}
	
	private static void register(MIDletThread thread) {
		MIDletContext midletContext = MIDletBridge.getMIDletContext();
		if (midletContext == null && debug) {
			Logger.error("Creating thread with no MIDlet context", new Throwable());
			return;
		}
		thread.callLocation = ThreadUtils.getCallLocation(MIDletThread.class.getName());
		synchronized (midlets) {
			Map threads = (Map) midlets.get(midletContext);
			if (threads == null) {
				threads = Collections.synchronizedMap(new WeakHashMap());
				midlets.put(midletContext, threads);
			}
			threads.put(thread, Boolean.TRUE);
		}
	}
	
	//TODO overrite run() in user Threads using ASM
	public void run() {
		try {
			super.run();
		} catch (Throwable e) {
			Logger.error("Uncaught exception in MIDlet thread [" + getName() + "]", e);
		}
		//Logger.debug("thread ends, created from " + callLocation);	
	}
	
	/**
	 * Terminate all Threads created by MIDlet
	 * @param previousMidletAccess
	 */
	public static void contextDestroyed(final MIDletContext midletContext) {
		if (midletContext == null) {
			return;
		}
		final Map threads = (Map)midlets.remove(midletContext);
		if ((threads != null) && (threads.size() != 0)) {
			terminator = true;
			Thread terminator = new Thread("MIDletThreadsTerminator") {
				public void run() {
					terminateThreads(threads);
				}
			};
			terminator.start();
		}
		MIDletTimer.contextDestroyed(midletContext);
	}
	
	public static boolean hasRunningThreads(MIDletContext midletContext) {
		//return (midlets.get(midletContext) != null);
		return terminator;
	}
	
	private static void terminateThreads(Map threads) {
		// First pass: interrupt all threads immediately so sleeping/waiting loops exit without delay
		for (Iterator iter = threads.keySet().iterator(); iter.hasNext();) {
			Object o = iter.next();
			if (o instanceof MIDletThread) {
				MIDletThread t = (MIDletThread) o;
				if (t.isAlive()) {
					t.interrupt();
				}
			}
		}

		long endTime = System.currentTimeMillis() + 1000;
		for (Iterator iter = threads.keySet().iterator(); iter.hasNext();) {
			Object o = iter.next();
			if (o == null) {
				continue;
			}
			if (o instanceof MIDletThread) {
				MIDletThread t = (MIDletThread) o;
				if (t.isAlive()) {
					long waitTime = endTime - System.currentTimeMillis();
					if (waitTime > 0) {
						try {
							t.join(Math.min(waitTime, 200));
						} catch (InterruptedException e) {
							break;
						}
					}
					if (t.isAlive()) {
						Logger.warn("MIDlet thread [" + t.getName() + "] did not terminate on interrupt.");
						t.interrupt();
						try {
							java.lang.reflect.Method stopMethod = Thread.class.getMethod("stop");
							stopMethod.invoke(t);
						} catch (java.lang.reflect.InvocationTargetException ite) {
							if (!(ite.getCause() instanceof UnsupportedOperationException)) {
								Logger.debug("Thread.stop failed: " + ite.getCause());
							}
						} catch (Throwable ignored) {
							// Thread.stop() permanently removed or blocked in modern JVMs
						}
					}
				}
			} else {
				Logger.debug("unrecognized Object [" + o.getClass().getName() + "]");
			}
		}
		Logger.debug("all " + threads.size() + " thread(s) finished");
		terminator = false;
	}

}
