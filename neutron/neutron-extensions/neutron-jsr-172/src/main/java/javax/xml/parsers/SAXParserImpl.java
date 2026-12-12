package javax.xml.parsers;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.xml.XMLConstants;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

class SAXParserImpl extends SAXParser {
    private static final String JSR172_FACTORY_NAME = SAXParserFactoryImpl.class.getName();
    private final boolean namespaceAware;
    private final boolean validating;

    SAXParserImpl(boolean namespaceAware, boolean validating) {
        this.namespaceAware = namespaceAware;
        this.validating = validating;
    }

    @Override
    public boolean isNamespaceAware() {
        return namespaceAware;
    }

    @Override
    public boolean isValidating() {
        return validating;
    }

    @Override
    public void parse(InputStream is, DefaultHandler dh) throws SAXException, IOException {
        if (is == null) {
            throw new IllegalArgumentException("InputStream cannot be null");
        }
        try {
            XMLReader reader = createPlatformXMLReader();
            setFeatureQuietly(reader, "http://xml.org/sax/features/namespaces", namespaceAware);
            setFeatureQuietly(reader, "http://xml.org/sax/features/validation", validating);
            configureSecureFeatures(reader);
            if (dh != null) {
                reader.setContentHandler(dh);
                reader.setDTDHandler(dh);
                reader.setEntityResolver(dh);
                reader.setErrorHandler(dh);
            }
            reader.parse(new InputSource(is));
        } catch (ParserConfigurationException e) {
            throw new SAXException(e.getMessage(), e);
        }
    }

    private static XMLReader createPlatformXMLReader() throws ParserConfigurationException, SAXException {
        Object platformFactory = null;
        try {
            Method newDefaultInstance = javax.xml.parsers.SAXParserFactory.class.getMethod("newDefaultInstance");
            Object result = newDefaultInstance.invoke(null);
            if (result != null && !JSR172_FACTORY_NAME.equals(result.getClass().getName())) {
                platformFactory = result;
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through to standard lookup / reflection fallback
        }

        if (platformFactory == null) {
            javax.xml.parsers.SAXParserFactory f = javax.xml.parsers.SAXParserFactory.newInstance();
            if (!JSR172_FACTORY_NAME.equals(f.getClass().getName())) {
                platformFactory = f;
            }
        }

        if (platformFactory != null) {
            try {
                Method setFeature = platformFactory.getClass().getMethod("setFeature", String.class, boolean.class);
                trySetFeature(platformFactory, setFeature, XMLConstants.FEATURE_SECURE_PROCESSING, true);
                trySetFeature(platformFactory, setFeature, "http://apache.org/xml/features/disallow-doctype-decl", true);
                trySetFeature(platformFactory, setFeature, "http://xml.org/sax/features/external-general-entities", false);
                trySetFeature(platformFactory, setFeature, "http://xml.org/sax/features/external-parameter-entities", false);
                trySetFeature(platformFactory, setFeature, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

                Method newSAXParser = platformFactory.getClass().getMethod("newSAXParser");
                Object saxParser = newSAXParser.invoke(platformFactory);
                Method getXMLReader = saxParser.getClass().getMethod("getXMLReader");
                return (XMLReader) getXMLReader.invoke(saxParser);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof SAXException) {
                    throw (SAXException) cause;
                }
                if (cause instanceof ParserConfigurationException) {
                    throw (ParserConfigurationException) cause;
                }
                throw new ParserConfigurationException(String.valueOf(cause));
            } catch (ReflectiveOperationException e) {
                throw new ParserConfigurationException(e.getMessage());
            }
        }

        try {
            Class<?> helper = Class.forName("org.xml.sax.helpers.XMLReaderFactory");
            Method create = helper.getMethod("createXMLReader");
            return (XMLReader) create.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new ParserConfigurationException("Unable to create platform XMLReader: " + e.getMessage());
        }
    }

    private static void trySetFeature(Object factory, Method setFeature, String name, boolean value) {
        try {
            setFeature.invoke(factory, name, Boolean.valueOf(value));
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private static void configureSecureFeatures(XMLReader reader) {
        setFeatureQuietly(reader, "http://apache.org/xml/features/disallow-doctype-decl", true);
        setFeatureQuietly(reader, "http://xml.org/sax/features/external-general-entities", false);
        setFeatureQuietly(reader, "http://xml.org/sax/features/external-parameter-entities", false);
        setFeatureQuietly(reader, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
    }

    private static void setFeatureQuietly(XMLReader reader, String feature, boolean value) {
        try {
            reader.setFeature(feature, value);
        } catch (SAXNotRecognizedException | SAXNotSupportedException ignored) {
        }
    }
}

