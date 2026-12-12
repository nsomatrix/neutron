package org.neutron.jsr172;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public class SAXParserSecurityTest {

    private static final class IsolatedSaxParser {
        final Object parser;
        final Method parseMethod;
        IsolatedSaxParser(Object parser, Method parseMethod) {
            this.parser = parser;
            this.parseMethod = parseMethod;
        }
    }

    private static IsolatedSaxParser newJsr172SaxParser() throws Exception {
        // Isolate JSR-172's javax.xml.parsers.* from JDK's java.xml module on test classpath
        URL classesUrl = javax.xml.rpc.Stub.class
                .getProtectionDomain().getCodeSource().getLocation();
        URLClassLoader childFirst = new URLClassLoader(new URL[] { classesUrl }, SAXParserSecurityTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("javax.xml.parsers.")) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        loaded = findClass(name);
                    }
                    if (resolve) {
                        resolveClass(loaded);
                    }
                    return loaded;
                }
                return super.loadClass(name, resolve);
            }
        };
        Class<?> factoryClass = Class.forName("javax.xml.parsers.SAXParserFactory", true, childFirst);
        Class<?> parserBaseClass = Class.forName("javax.xml.parsers.SAXParser", true, childFirst);
        Object factory = factoryClass.getMethod("newInstance").invoke(null);
        Object parser = factoryClass.getMethod("newSAXParser").invoke(factory);
        Method parseMethod = parserBaseClass.getMethod("parse", InputStream.class, DefaultHandler.class);
        return new IsolatedSaxParser(parser, parseMethod);
    }

    @Test
    public void testValidXmlParsesWithoutRecursion() throws Exception {
        String xml = "<root id=\"1\"><item>ok</item></root>";
        final StringBuilder text = new StringBuilder();
        IsolatedSaxParser isolated = newJsr172SaxParser();
        isolated.parseMethod.invoke(isolated.parser,
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
                new DefaultHandler() {
                    @Override
                    public void characters(char[] ch, int start, int length) {
                        text.append(ch, start, length);
                    }
                });
        assertEquals("ok", text.toString());
    }

    @Test
    public void testRejectsDoctypeAndXxePayload() throws Exception {
        String xxeXml =
                "<?xml version=\"1.0\"?>\n" +
                "<!DOCTYPE root [ <!ENTITY xxe SYSTEM \"file:///etc/passwd\"> ]>\n" +
                "<root>&xxe;</root>";
        IsolatedSaxParser isolated = newJsr172SaxParser();
        try {
            isolated.parseMethod.invoke(isolated.parser,
                    new ByteArrayInputStream(xxeXml.getBytes(StandardCharsets.UTF_8)),
                    new DefaultHandler() {
                        @Override
                        public void startElement(String uri, String localName, String qName, Attributes attributes) {
                            // no-op
                        }
                    });
            fail("Expected SAXException when DOCTYPE / external entity is present");
        } catch (InvocationTargetException e) {
            if (!(e.getCause() instanceof SAXException)) {
                throw e;
            }
        }
    }
}
