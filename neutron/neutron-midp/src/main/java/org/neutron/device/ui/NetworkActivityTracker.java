package org.neutron.device.ui;

import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class NetworkActivityTracker {

	public interface NetworkActivityListener {
		void onActivityUpdate(long totalRead, long totalWritten, double readSpeed, double writeSpeed, int ping);
	}

	private static final AtomicLong totalBytesRead = new AtomicLong(0);
	private static final AtomicLong totalBytesWritten = new AtomicLong(0);

	private static double currentReadSpeed = 0.0; // KB/s
	private static double currentWriteSpeed = 0.0; // KB/s

	private static String lastHost = "8.8.8.8";
	private static int lastPort = 53;
	private static int currentPing = -1; // ms

	private static final List<NetworkActivityListener> listeners = new CopyOnWriteArrayList<NetworkActivityListener>();
	private static Timer timer;
	private static volatile boolean pingRunning = false;
	private static boolean pingEnabled = false; // Default disabled to prevent aggressive socket spam to game servers
	private static volatile boolean networkAccessEnabled = true;

	public static void setNetworkAccessEnabled(boolean enabled) {
		networkAccessEnabled = enabled;
	}

	public static boolean isNetworkAccessEnabled() {
		return networkAccessEnabled;
	}

	private static synchronized void startTimer() {
		if (timer != null) {
			return;
		}
		timer = new Timer(true); // daemon thread
		timer.scheduleAtFixedRate(new TimerTask() {
			private long lastRead = 0;
			private long lastWritten = 0;
			private long lastTime = System.currentTimeMillis();
			private int tickCount = 0;

			public void run() {
				long now = System.currentTimeMillis();
				long elapsed = now - lastTime;
				if (elapsed <= 0) {
					elapsed = 1000;
				}

				long currentRead = totalBytesRead.get();
				long currentWritten = totalBytesWritten.get();

				long readDiff = currentRead - lastRead;
				long writeDiff = currentWritten - lastWritten;

				lastRead = currentRead;
				lastWritten = currentWritten;
				lastTime = now;

				// Calculate speeds in KB/s
				double rSpeed = (readDiff / 1024.0) / (elapsed / 1000.0);
				double wSpeed = (writeDiff / 1024.0) / (elapsed / 1000.0);

				synchronized (NetworkActivityTracker.class) {
					currentReadSpeed = rSpeed;
					currentWriteSpeed = wSpeed;
				}

				int pingVal;
				synchronized (NetworkActivityTracker.class) {
					pingVal = currentPing;
				}

				notifyListeners(currentRead, currentWritten, rSpeed, wSpeed, pingVal);

				tickCount++;
				if (tickCount >= 3) {
					tickCount = 0;
					triggerPingCheck();
				}
			}
		}, 1000, 1000);
	}

	private static void triggerPingCheck() {
		if (!pingEnabled || pingRunning) {
			return;
		}
		pingRunning = true;
		new Thread("NetworkPingChecker") {
			public void run() {
				String host;
				int port;
				synchronized (NetworkActivityTracker.class) {
					host = lastHost;
					port = lastPort;
				}

				long start = System.currentTimeMillis();
				int pingVal = -1;
				java.net.Socket socket = null;
				try {
					socket = new java.net.Socket();
					socket.connect(new java.net.InetSocketAddress(host, port), 2000);
					pingVal = (int) (System.currentTimeMillis() - start);
				} catch (Exception e) {
					if (e instanceof java.net.ConnectException) {
						pingVal = (int) (System.currentTimeMillis() - start);
					} else {
						pingVal = -1;
					}
				} finally {
					if (socket != null) {
						try { socket.close(); } catch (Exception e) {}
					}
				}

				long currentRead = totalBytesRead.get();
				long currentWritten = totalBytesWritten.get();
				double rSpeed;
				double wSpeed;
				synchronized (NetworkActivityTracker.class) {
					currentPing = pingVal;
					rSpeed = currentReadSpeed;
					wSpeed = currentWriteSpeed;
				}
				pingRunning = false;

				notifyListeners(currentRead, currentWritten, rSpeed, wSpeed, pingVal);
			}
		}.start();
	}

	public static synchronized void setLastHostAndPort(String host, int port) {
		if (host != null && !host.trim().isEmpty()) {
			lastHost = host;
			lastPort = port;
		}
	}

	public static synchronized void setPingEnabled(boolean enabled) {
		pingEnabled = enabled;
	}

	public static synchronized boolean isPingEnabled() {
		return pingEnabled;
	}

	public static void addListener(NetworkActivityListener listener) {
		if (listener == null) {
			return;
		}
		if (!listeners.contains(listener)) {
			listeners.add(listener);
		}
		startTimer();
		double rSpeed;
		double wSpeed;
		int pingVal;
		synchronized (NetworkActivityTracker.class) {
			rSpeed = currentReadSpeed;
			wSpeed = currentWriteSpeed;
			pingVal = currentPing;
		}
		listener.onActivityUpdate(totalBytesRead.get(), totalBytesWritten.get(), rSpeed, wSpeed, pingVal);
	}

	public static void removeListener(NetworkActivityListener listener) {
		listeners.remove(listener);
	}

	public static void trackRead(long bytes) {
		if (bytes > 0) {
			totalBytesRead.addAndGet(bytes);
		}
	}

	public static void trackWrite(long bytes) {
		if (bytes > 0) {
			totalBytesWritten.addAndGet(bytes);
		}
	}

	public static long getTotalBytesRead() {
		return totalBytesRead.get();
	}

	public static long getTotalBytesWritten() {
		return totalBytesWritten.get();
	}

	public static synchronized double getCurrentReadSpeed() {
		return currentReadSpeed;
	}

	public static synchronized double getCurrentWriteSpeed() {
		return currentWriteSpeed;
	}

	public static synchronized int getCurrentPing() {
		return currentPing;
	}

	public static synchronized void reset() {
		totalBytesRead.set(0);
		totalBytesWritten.set(0);
		currentReadSpeed = 0.0;
		currentWriteSpeed = 0.0;
		currentPing = -1;
		notifyListeners(0, 0, 0.0, 0.0, -1);
	}

	private static void notifyListeners(long totalRead, long totalWritten, double readSpeed, double writeSpeed, int ping) {
		for (NetworkActivityListener listener : listeners) {
			try {
				listener.onActivityUpdate(totalRead, totalWritten, readSpeed, writeSpeed, ping);
			} catch (Exception e) {
				// ignore
			}
		}
	}

	public static class TrackingInputStream extends java.io.InputStream {
		private final java.io.InputStream in;

		public TrackingInputStream(java.io.InputStream in) {
			this.in = in;
		}

		private void checkNetworkAccess() throws java.io.IOException {
			if (!networkAccessEnabled) {
				throw new java.io.IOException("No network");
			}
		}

		public int read() throws java.io.IOException {
			checkNetworkAccess();
			int b = in.read();
			if (b != -1) {
				trackRead(1);
			}
			return b;
		}

		public int read(byte[] b) throws java.io.IOException {
			checkNetworkAccess();
			int n = in.read(b);
			if (n > 0) {
				trackRead(n);
			}
			return n;
		}

		public int read(byte[] b, int off, int len) throws java.io.IOException {
			checkNetworkAccess();
			int n = in.read(b, off, len);
			if (n > 0) {
				trackRead(n);
			}
			return n;
		}

		public long skip(long n) throws java.io.IOException {
			checkNetworkAccess();
			return in.skip(n);
		}

		public int available() throws java.io.IOException {
			checkNetworkAccess();
			return in.available();
		}

		public void close() throws java.io.IOException {
			in.close();
		}

		public synchronized void mark(int readlimit) {
			in.mark(readlimit);
		}

		public synchronized void reset() throws java.io.IOException {
			checkNetworkAccess();
			in.reset();
		}

		public boolean markSupported() {
			return in.markSupported();
		}
	}

	public static class TrackingOutputStream extends java.io.OutputStream {
		private final java.io.OutputStream out;

		public TrackingOutputStream(java.io.OutputStream out) {
			this.out = out;
		}

		private void checkNetworkAccess() throws java.io.IOException {
			if (!networkAccessEnabled) {
				throw new java.io.IOException("No network");
			}
		}

		public void write(int b) throws java.io.IOException {
			checkNetworkAccess();
			out.write(b);
			trackWrite(1);
		}

		public void write(byte[] b) throws java.io.IOException {
			checkNetworkAccess();
			out.write(b);
			trackWrite(b.length);
		}

		public void write(byte[] b, int off, int len) throws java.io.IOException {
			checkNetworkAccess();
			out.write(b, off, len);
			trackWrite(len);
		}

		public void flush() throws java.io.IOException {
			checkNetworkAccess();
			out.flush();
		}

		public void close() throws java.io.IOException {
			out.close();
		}
	}
}
