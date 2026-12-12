package org.neutron.cldc.http;

import org.junit.Test;
import static org.junit.Assert.*;

public class HttpConnectionTest {

    @Test
    public void testGetQueryReturnsQueryString() throws Exception {
        Connection conn = new Connection();
        try {
            conn.openConnection("http://example.com/path?foo=bar&num=123", 0, false);
            // Prior to fix, getQuery() unconditionally returned null
            assertEquals("foo=bar&num=123", conn.getQuery());
        } finally {
            conn.close();
        }
    }

    @Test
    public void testGetQueryNullWhenNoQueryString() throws Exception {
        Connection conn = new Connection();
        try {
            conn.openConnection("http://example.com/path", 0, false);
            assertNull(conn.getQuery());
        } finally {
            conn.close();
        }
    }

    @Test
    public void testDefaultRequestMethodIsGet() throws Exception {
        Connection conn = new Connection();
        try {
            conn.openConnection("http://example.com/path", 0, false);
            // MIDP 2.0 specification: default HTTP request method MUST be GET
            assertEquals("GET", conn.getRequestMethod());
        } finally {
            conn.close();
        }
    }

    @Test
    public void testSetRequestMethodPost() throws Exception {
        Connection conn = new Connection();
        try {
            conn.openConnection("http://example.com/path", 0, false);
            conn.setRequestMethod(javax.microedition.io.HttpConnection.POST);
            assertEquals("POST", conn.getRequestMethod());
        } finally {
            conn.close();
        }
    }

    @Test(expected = java.io.IOException.class)
    public void testRejectsNonHttpProtocol() throws Exception {
        Connection conn = new Connection();
        try {
            conn.openConnection("file:///etc/passwd", 0, false);
        } finally {
            conn.close();
        }
    }

    @Test
    public void testAllowNetworkConnectionToggleBlocksConnect() throws Exception {
        Connection conn = new Connection();
        boolean prev = Connection.isAllowNetworkConnection();
        try {
            Connection.setAllowNetworkConnection(false);
            try {
                conn.openConnection("http://example.com/blocked", 0, false);
                conn.getResponseCode();
                fail("Expected IOException when network connection is disabled");
            } catch (java.io.IOException expected) {
                assertTrue(expected.getMessage().contains("No network"));
            }
        } finally {
            Connection.setAllowNetworkConnection(prev);
            conn.close();
        }
    }
}

