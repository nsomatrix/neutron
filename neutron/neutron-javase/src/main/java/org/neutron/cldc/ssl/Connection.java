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

package org.neutron.cldc.ssl;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;

import javax.microedition.io.SecureConnection;
import javax.microedition.io.SecurityInfo;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import org.neutron.cldc.CertificateImpl;
import org.neutron.cldc.ClosedConnection;
import org.neutron.cldc.SecurityInfoImpl;

public class Connection extends org.neutron.cldc.socket.SocketConnection implements SecureConnection, ClosedConnection {
	
	private SecurityInfo securityInfo;
	
	public Connection() {
		securityInfo = null;
	}

	public javax.microedition.io.Connection open(String name) throws IOException {
		
		if (!org.neutron.cldc.http.Connection.isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		if (name == null || !name.startsWith("ssl://")) {
			throw new IllegalArgumentException("Invalid SSL URL: " + name);
		}
		int portSepIndex = name.lastIndexOf(':');
		if (portSepIndex <= "ssl://".length()) {
			throw new IllegalArgumentException("Missing port in SSL URL: " + name);
		}
		int port;
		try {
			port = Integer.parseInt(name.substring(portSepIndex + 1));
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid port in SSL URL: " + name);
		}
		if (port < 1 || port > 65535) {
			throw new IllegalArgumentException("SSL port out of range: " + port);
		}
		String host = name.substring("ssl://".length(), portSepIndex);
		
		try {
			SSLContext sc = SSLContext.getDefault();
			SSLSocketFactory factory = sc.getSocketFactory();
			SSLSocket sslSocket = (SSLSocket) factory.createSocket(host, port);
			sslSocket.setKeepAlive(true);
			int timeout = Integer.getInteger("neutron.socket.timeout", 0);
			if (timeout > 0) {
				sslSocket.setSoTimeout(timeout);
			}
			socket = sslSocket;
		} catch (NoSuchAlgorithmException ex) {
			throw new IOException(ex.toString(), ex);
		}
		
		return this;
	}

	public void close() throws IOException {
		if (socket != null) {
			try {
				socket.close();
			} finally {
				socket = null;
			}
		}
	}

	public SecurityInfo getSecurityInfo() throws IOException {
		if (socket == null) {
			throw new IOException("Connection is not open");
		}
		if (securityInfo == null) {
			SSLSession session = ((SSLSocket) socket).getSession();
			
			Certificate[] certs = session.getPeerCertificates();
			if (certs.length == 0) {
				throw new IOException("No peer certificates");
			}
			
			securityInfo = new SecurityInfoImpl(
					session.getCipherSuite(),
					session.getProtocol(),
					new CertificateImpl((X509Certificate) certs[0]));
		}

		return securityInfo;
	}

}
