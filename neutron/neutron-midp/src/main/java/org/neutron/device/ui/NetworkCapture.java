package org.neutron.device.ui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class NetworkCapture {
	public enum Type { HTTP, SOCKET }

	public static class NetworkEvent {
		public Type type;
		public Date timestamp;
		public String urlOrHost;
		public String methodOrPort;
		public String status;

		public NetworkEvent(Type type, String urlOrHost, String methodOrPort, String status) {
			this.type = type;
			this.timestamp = new Date();
			this.urlOrHost = urlOrHost;
			this.methodOrPort = methodOrPort;
			this.status = status;
		}
	}

	public interface NetworkCaptureListener {
		void onNetworkEvent(NetworkEvent event);
		void onCleared();
	}

	private static final int MAX_EVENTS = 200;
	private static final Deque<NetworkEvent> events = new ArrayDeque<NetworkEvent>();
	private static final List<NetworkCaptureListener> listeners = new CopyOnWriteArrayList<NetworkCaptureListener>();
	private static volatile boolean enabled = true;

	public static boolean isEnabled() {
		return enabled;
	}

	public static void setEnabled(boolean enabled) {
		NetworkCapture.enabled = enabled;
	}

	public static void addListener(NetworkCaptureListener listener) {
		if (listener != null && !listeners.contains(listener)) {
			listeners.add(listener);
		}
	}

	public static void removeListener(NetworkCaptureListener listener) {
		listeners.remove(listener);
	}

	public static void logEvent(Type type, String urlOrHost, String methodOrPort, String status) {
		if (!enabled) {
			return;
		}
		NetworkEvent event = new NetworkEvent(type, urlOrHost, methodOrPort, status);
		synchronized (events) {
			events.addLast(event);
			if (events.size() > MAX_EVENTS) {
				events.removeFirst();
			}
		}
		for (NetworkCaptureListener listener : listeners) {
			try {
				listener.onNetworkEvent(event);
			} catch (Exception ignored) {
			}
		}
	}

	public static List<NetworkEvent> getEvents() {
		synchronized (events) {
			return new ArrayList<NetworkEvent>(events);
		}
	}

	public static void clear() {
		synchronized (events) {
			events.clear();
		}
		for (NetworkCaptureListener listener : listeners) {
			try {
				listener.onCleared();
			} catch (Exception ignored) {
			}
		}
	}
}
