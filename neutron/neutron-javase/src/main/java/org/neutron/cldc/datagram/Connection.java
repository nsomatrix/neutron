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

package org.neutron.cldc.datagram;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;

import javax.microedition.io.Datagram;
import javax.microedition.io.DatagramConnection;
import javax.microedition.io.UDPDatagramConnection;

import org.neutron.microedition.io.ConnectionImplementation;

/**
 * {@link ConnectionImplementation} for the datagram protocol (UDP).
 */
public class Connection implements DatagramConnection, UDPDatagramConnection, ConnectionImplementation {

	/**
	 * The datagram protocol constant
	 */
	public final static String PROTOCOL = "datagram://";

	/**
	 * The encapsulated {@link DatagramSocket}
	 */
	private DatagramSocket socket;

	/**
	 * The connection address in the format <tt>host:port</tt>
	 */
	private String address;

	public void close() throws IOException {
		if (socket != null) {
			try {
				socket.close();
			} finally {
				socket = null;
			}
		}
	}

	public int getMaximumLength() throws IOException {
		if (socket == null) {
			throw new IOException("Datagram connection is closed");
		}
		return Math.min(socket.getReceiveBufferSize(), socket.getSendBufferSize());
	}

	public int getNominalLength() throws IOException {
		return getMaximumLength();
	}

	public void send(Datagram dgram) throws IOException {
		if (socket == null) {
			throw new IOException("Datagram connection is closed");
		}
		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		socket.send(((DatagramImpl) dgram).getDatagramPacket());
		org.neutron.device.ui.NetworkActivityTracker.trackWrite(dgram.getLength());
	}

	public void receive(Datagram dgram) throws IOException {
		if (socket == null) {
			throw new IOException("Datagram connection is closed");
		}
		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		socket.receive(((DatagramImpl) dgram).getDatagramPacket());
		((DatagramImpl) dgram).resetInputStream();
		org.neutron.device.ui.NetworkActivityTracker.trackRead(dgram.getLength());
	}

	public Datagram newDatagram(int size) throws IOException {
		if (address != null) {
			return newDatagram(size, address);
		}
		return new DatagramImpl(size);
	}

	public Datagram newDatagram(int size, String addr) throws IOException {
		if (!addr.startsWith(PROTOCOL)) {
			throw new IllegalArgumentException("Invalid Protocol " + addr);
		}
		Datagram datagram = new DatagramImpl(size);
		datagram.setAddress(addr);
		return datagram;
	}

	public Datagram newDatagram(byte[] buf, int size) throws IOException {
		if (address != null) {
			return newDatagram(buf, size, address);
		}
		return new DatagramImpl(buf, size);
	}

	public Datagram newDatagram(byte[] buf, int size, String addr) throws IOException {
		if (!addr.startsWith(PROTOCOL)) {
			throw new IllegalArgumentException("Invalid Protocol " + addr);
		}
		Datagram datagram = new DatagramImpl(buf, size);
		datagram.setAddress(addr);
		return datagram;
	}

	public String getLocalAddress() throws IOException {
		InetAddress address = socket.getInetAddress();
		if (address == null) {
			/*
			 * server mode we get the localhost from InetAddress otherwise we
			 * get '0.0.0.0'
			 */
			address = InetAddress.getLocalHost();
		} else {
			/*
			 * client mode we can get the localhost from the socket here
			 */
			address = socket.getLocalAddress();
		}
		return address.getHostAddress();
	}

	public int getLocalPort() throws IOException {
		return socket.getLocalPort();
	}

	public javax.microedition.io.Connection openConnection(String name, int mode, boolean timeouts) throws IOException {
		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		if (!name.startsWith(PROTOCOL)) {
			throw new IOException("Invalid Protocol " + name);
		}
		// TODO currently we ignore the mode
		String rawAddress = name.substring(PROTOCOL.length());
		int port = -1;
		int index = rawAddress.indexOf(':');
		if (index == -1) {
			throw new IllegalArgumentException("Port missing");
		}
		String portToParse = rawAddress.substring(index + 1);
		if (portToParse.length() > 0) {
			try {
				port = Integer.parseInt(portToParse);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Invalid port: " + portToParse);
			}
			if (port < 0 || port > 65535) {
				throw new IllegalArgumentException("Port out of range: " + port);
			}
		}
		if (index == 0) {
			// server mode
			this.address = null;
			if (port == -1) {
				socket = new DatagramSocket();
			} else {
				socket = new DatagramSocket(port);
			}
		} else {
			// client mode
			if (port == -1) {
				throw new IllegalArgumentException("Port missing");
			}
			this.address = name;
			String host = rawAddress.substring(0, index);
			DatagramSocket newSocket = new DatagramSocket();
			try {
				newSocket.connect(InetAddress.getByName(host), port);
			} catch (IOException | RuntimeException e) {
				newSocket.close();
				throw e;
			}
			socket = newSocket;
		}
		return this;
	}
}
