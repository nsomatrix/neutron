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

import java.io.IOException;

import org.neutron.cldc.ClosedConnection;

public class Connection implements ClosedConnection {

	public javax.microedition.io.Connection open(String name) throws IOException {

		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}

		if (name == null || !name.startsWith("socket://")) {
			throw new IllegalArgumentException("Invalid socket URL: " + name);
		}
		int port = -1;
		int portSepIndex = name.lastIndexOf(':');
		if (portSepIndex < "socket://".length()) {
			throw new IllegalArgumentException("Port missing");
		}
		String portToParse = name.substring(portSepIndex + 1);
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
		String host = name.substring("socket://".length(), portSepIndex);

		if (host.length() > 0) {
			if (port == -1) {
				throw new IllegalArgumentException("Port missing");
			}
			return new SocketConnection(host, port);
		} else {
			if (port == -1) {
				return new ServerSocketConnection();
			} else {
				return new ServerSocketConnection(port);
			}
		}
	}

	public void close() throws IOException {
		// Implemented in SocketConnection or ServerSocketConnection
	}

}
