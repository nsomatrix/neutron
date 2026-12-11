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
 */

package org.neutron.cldc.socket;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

public class SocketConnection implements javax.microedition.io.SocketConnection {

	protected Socket socket;
	
	public SocketConnection() {		
	}

	public SocketConnection(String host, int port) throws IOException {
		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		java.net.Proxy proxy = org.neutron.app.Config.getProxyInstance();
		if (proxy != null && proxy.type() == java.net.Proxy.Type.SOCKS) {
			this.socket = new java.net.Socket(proxy);
		} else {
			this.socket = new java.net.Socket();
		}
		this.socket.setKeepAlive(true);
		int timeout = Integer.getInteger("neutron.socket.timeout", 0);
		if (timeout > 0) {
			this.socket.setSoTimeout(timeout);
		}
		int connectTimeout = (timeout > 0) ? Math.min(timeout, 30000) : 30000;
		this.socket.connect(new java.net.InetSocketAddress(host, port), connectTimeout);
		org.neutron.device.ui.NetworkActivityTracker.setLastHostAndPort(host, port);
		org.neutron.device.ui.NetworkCapture.logEvent(
			org.neutron.device.ui.NetworkCapture.Type.SOCKET, host, String.valueOf(port), "CONNECTED"
		);
	}
	public SocketConnection(java.net.Socket socket) {
		this.socket = socket;
		try {
			this.socket.setKeepAlive(true);
			int timeout = Integer.getInteger("neutron.socket.timeout", 0);
			if (timeout > 0) {
				this.socket.setSoTimeout(timeout);
			}
			org.neutron.device.ui.NetworkCapture.logEvent(
				org.neutron.device.ui.NetworkCapture.Type.SOCKET, 
				socket.getInetAddress() != null ? socket.getInetAddress().toString() : "unknown", 
				String.valueOf(socket.getPort()), "CONNECTED"
			);
		} catch (java.io.IOException e) {
			// ignore if we can't set it
		}
	}

	public String getAddress() throws IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}

		return socket.getInetAddress().toString();
	}

	public String getLocalAddress() throws IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}

		return socket.getLocalAddress().toString();
	}

	public int getLocalPort() throws IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}

		return socket.getLocalPort();
	}

	public int getPort() throws IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}

		return socket.getPort();
	}

	public int getSocketOption(byte option) throws IllegalArgumentException,
			IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}
		switch (option) {
		case DELAY:
			if (socket.getTcpNoDelay()) {
				return 1;
			} else {
				return 0;
			}
		case LINGER:
			int value = socket.getSoLinger();
			if (value == -1) {
				return 0;
			} else {
				return value;
			}
		case KEEPALIVE:
			if (socket.getKeepAlive()) {
				return 1;
			} else {
				return 0;
			}
		case RCVBUF:
			return socket.getReceiveBufferSize();
		case SNDBUF:
			return socket.getSendBufferSize();
		default:
			throw new IllegalArgumentException();
		}
	}

	public void setSocketOption(byte option, int value)
			throws IllegalArgumentException, IOException {
		if (socket == null || socket.isClosed()) {
			throw new IOException();
		}
		switch (option) {
		case DELAY:
			int delay;
			if (value == 0) {
				delay = 0;
			} else {
				delay = 1;
			}
			socket.setTcpNoDelay(delay == 0 ? false : true);
			break;
		case LINGER:
			if (value < 0) {
				throw new IllegalArgumentException();
			}
			socket.setSoLinger(value == 0 ? false : true, value);
			break;
		case KEEPALIVE:
			int keepalive;
			if (value == 0) {
				keepalive = 0;
			} else {
				keepalive = 1;
			}
			socket.setKeepAlive(keepalive == 0 ? false : true);
			break;
		case RCVBUF:
			if (value <= 0) {
				throw new IllegalArgumentException();
			}
			socket.setReceiveBufferSize(value);
			break;
		case SNDBUF:
			if (value <= 0) {
				throw new IllegalArgumentException();
			}
			socket.setSendBufferSize(value);
			break;
		default:
			throw new IllegalArgumentException();
		}
	}

	public void close() throws IOException {
		// TODO fix differences between Java ME and Java SE
		
		try {
			String host = socket.getInetAddress() != null ? socket.getInetAddress().toString() : "unknown";
			String port = String.valueOf(socket.getPort());
			org.neutron.device.ui.NetworkCapture.logEvent(
				org.neutron.device.ui.NetworkCapture.Type.SOCKET, host, port, "CLOSED"
			);
		} catch (Exception e) {}
		socket.close();
	}

	public InputStream openInputStream() throws IOException {
		return new org.neutron.device.ui.NetworkActivityTracker.TrackingInputStream(socket.getInputStream());
	}

	public DataInputStream openDataInputStream() throws IOException {
		return new DataInputStream(openInputStream());
	}

	public OutputStream openOutputStream() throws IOException {
		return new org.neutron.device.ui.NetworkActivityTracker.TrackingOutputStream(socket.getOutputStream());
	}

	public DataOutputStream openDataOutputStream() throws IOException {
		return new DataOutputStream(openOutputStream());
	}

}
