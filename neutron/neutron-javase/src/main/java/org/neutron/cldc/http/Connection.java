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

package org.neutron.cldc.http;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;

import javax.microedition.io.HttpConnection;

import org.neutron.microedition.io.ConnectionImplementation;

public class Connection implements HttpConnection, ConnectionImplementation {

	protected URLConnection cn;

	protected boolean connected = false;

	protected static volatile boolean allowNetworkConnection = true;

	public javax.microedition.io.Connection openConnection(String name, int mode, boolean timeouts) throws IOException {
		if (!isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
		URL url;
		try {
			url = new URL(name);
		} catch (MalformedURLException ex) {
			throw new IOException(ex.toString());
		}
		String protocol = url.getProtocol();
		if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
			throw new IOException("Unsupported HTTP protocol: " + protocol);
		}
		org.neutron.device.ui.NetworkActivityTracker.setLastHostAndPort(
			url.getHost(), 
			url.getPort() != -1 ? url.getPort() : (url.getProtocol().equalsIgnoreCase("https") ? 443 : 80)
		);
		java.net.Proxy proxy = org.neutron.app.Config.getProxyInstance();
		cn = url.openConnection(proxy);
		int connectTimeout = Integer.getInteger("neutron.http.connect.timeout", 30000);
		int readTimeout = Integer.getInteger("neutron.http.read.timeout", 30000);
		if (connectTimeout > 0) {
			cn.setConnectTimeout(connectTimeout);
		}
		if (readTimeout > 0) {
			cn.setReadTimeout(readTimeout);
		}
		// J2ME do not follow redirects. Test this url
		// http://www.neutron.org/test/r/
		if (cn instanceof HttpURLConnection) {
			((HttpURLConnection) cn).setInstanceFollowRedirects(false);
		}
		org.neutron.device.ui.NetworkCapture.logEvent(
			org.neutron.device.ui.NetworkCapture.Type.HTTP, name, "CONNECTING", "Open Connection"
		);
		return this;
	}

	public void close() throws IOException {
		if (cn == null) {
			return;
		}

		String url = getURL();
		String method = getRequestMethod();
		org.neutron.device.ui.NetworkCapture.logEvent(
			org.neutron.device.ui.NetworkCapture.Type.HTTP, url, method, "CLOSED"
		);

		if (cn instanceof HttpURLConnection) {
			((HttpURLConnection) cn).disconnect();
		}

		cn = null;
	}

	public String getURL() {
		if (cn == null) {
			return null;
		}

		return cn.getURL().toString();
	}

	public String getProtocol() {
		return "http";
	}

	public String getHost() {
		if (cn == null) {
			return null;
		}

		return cn.getURL().getHost();
	}

	public String getFile() {
		if (cn == null) {
			return null;
		}

		return cn.getURL().getFile();
	}

	public String getRef() {
		if (cn == null) {
			return null;
		}

		return cn.getURL().getRef();
	}

	public String getQuery() {
		if (cn == null) {
			return null;
		}

		return cn.getURL().getQuery();
	}

	public int getPort() {
		if (cn == null) {
			return -1;
		}

		int port = cn.getURL().getPort();
		if (port == -1) {
			return 80;
		}
		return port;
	}

	public String getRequestMethod() {
		if (cn == null) {
			return null;
		}

		if (cn instanceof HttpURLConnection) {
			return ((HttpURLConnection) cn).getRequestMethod();
		} else {
			return null;
		}
	}

	public void setRequestMethod(String method) throws IOException {
		if (cn == null) {
			throw new IOException();
		}

		if (method.equals(HttpConnection.POST)) {
			cn.setDoOutput(true);
		}

		if (cn instanceof HttpURLConnection) {
			((HttpURLConnection) cn).setRequestMethod(method);
		}
	}

	public String getRequestProperty(String key) {
		if (cn == null) {
			return null;
		}

		return cn.getRequestProperty(key);
	}

	public void setRequestProperty(String key, String value) throws IOException {
		if (cn == null || connected) {
			throw new IOException();
		}

		cn.setRequestProperty(key, value);
	}

	private void checkNetworkAccess() throws IOException {
		if (!isAllowNetworkConnection()) {
			throw new IOException("No network");
		}
	}

	public int getResponseCode() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		if (cn instanceof HttpURLConnection) {
			int code = ((HttpURLConnection) cn).getResponseCode();
			org.neutron.device.ui.NetworkCapture.logEvent(
				org.neutron.device.ui.NetworkCapture.Type.HTTP, getURL(), getRequestMethod(), "HTTP " + code
			);
			return code;
		} else {
			return -1;
		}
	}

	public String getResponseMessage() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		if (cn instanceof HttpURLConnection) {
			return ((HttpURLConnection) cn).getResponseMessage();
		} else {
			return null;
		}
	}

	public long getExpiration() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getExpiration();
	}

	public long getDate() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getDate();
	}

	public long getLastModified() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getLastModified();
	}

	public String getHeaderField(String name) throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getHeaderField(name);
	}

	public int getHeaderFieldInt(String name, int def) throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getHeaderFieldInt(name, def);
	}

	public long getHeaderFieldDate(String name, long def) throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getHeaderFieldDate(name, def);
	}

	public String getHeaderField(int n) throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getHeaderField(getImplIndex(n));
	}

	public String getHeaderFieldKey(int n) throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}
		if (!connected) {
			cn.connect();
			connected = true;
		}

		return cn.getHeaderFieldKey(getImplIndex(n));
	}

	private int getImplIndex(int index){
		if (cn.getHeaderFieldKey(0) == null && cn.getHeaderField(0) != null){
			index++;
		}
		return index;
	}

	public InputStream openInputStream() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}

		connected = true;
		org.neutron.device.ui.NetworkCapture.logEvent(
			org.neutron.device.ui.NetworkCapture.Type.HTTP, getURL(), getRequestMethod(), "STREAM_IN"
		);

		return new org.neutron.device.ui.NetworkActivityTracker.TrackingInputStream(cn.getInputStream());
	}

	public DataInputStream openDataInputStream() throws IOException {
		return new DataInputStream(openInputStream());
	}

	public OutputStream openOutputStream() throws IOException {
		checkNetworkAccess();
		if (cn == null) {
			throw new IOException();
		}

		cn.setDoOutput(true);
		connected = true;
		org.neutron.device.ui.NetworkCapture.logEvent(
			org.neutron.device.ui.NetworkCapture.Type.HTTP, getURL(), getRequestMethod(), "STREAM_OUT"
		);

		return new org.neutron.device.ui.NetworkActivityTracker.TrackingOutputStream(cn.getOutputStream());
	}

	public DataOutputStream openDataOutputStream() throws IOException {
		return new DataOutputStream(openOutputStream());
	}

	public String getType() {
		try {
			return getHeaderField("content-type");
		} catch (IOException ex) {
			return null;
		}
	}

	public String getEncoding() {
		try {
			return getHeaderField("content-encoding");
		} catch (IOException ex) {
			return null;
		}
	}

	public long getLength() {
		try {
			return getHeaderFieldInt("content-length", -1);
		} catch (IOException ex) {
			return -1;
		}
	}

	public static boolean isAllowNetworkConnection() {
		return allowNetworkConnection;
	}

	public static void setAllowNetworkConnection(boolean allowNetworkConnection) {
		Connection.allowNetworkConnection = allowNetworkConnection;
	}

}
