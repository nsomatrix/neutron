package javax.microedition.content;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.neutron.MIDletBridge;

public class Registry {
    private static ResponseListener responseListener;
    private static RequestListener requestListener;

    public static Registry getRegistry(String classname) {
        return new Registry();
    }

    public static boolean invoke(Invocation invocation) throws IllegalArgumentException, IOException, ContentHandlerException {
        if (invocation == null) throw new IllegalArgumentException();

        if (invocation.getURL() != null) {
            URI uri;
            try {
                uri = new URI(invocation.getURL());
            } catch (URISyntaxException e) {
                throw new IllegalArgumentException("Invalid invocation URL: " + e.getMessage());
            }
            String scheme = uri.getScheme();
            if (scheme != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null
                    && MIDletBridge.getCurrentMIDlet() != null
                    && !GraphicsEnvironment.isHeadless()
                    && !Boolean.getBoolean("neutron.disable.external.browse")) {
                try {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        Desktop.getDesktop().browse(uri);
                    }
                } catch (IOException | RuntimeException e) {
                    Logger.getLogger(Registry.class.getName()).log(Level.WARNING, "Failed to open invocation URI: " + uri, e);
                }
            }
        }
        invocation.setStatus(Invocation.OK);
        return true;
    }

    public static boolean invoke(Invocation invocation, Invocation previous) throws IllegalArgumentException, IOException, ContentHandlerException {
        return invoke(invocation);
    }

    public static Invocation getResponse(boolean wait) {
        return null;
    }

    public static void setResponseListener(ResponseListener listener) {
        responseListener = listener;
    }

    public static void setRequestListener(String classname, RequestListener listener) {
        requestListener = listener;
    }

    public static ContentHandler forID(String id, boolean exact) {
        return null;
    }

    public static ContentHandler[] forType(String type) {
        return new ContentHandler[0];
    }

    public static ContentHandler[] forURL(String url) {
        return new ContentHandler[0];
    }

    public static ContentHandler[] forAction(String action) {
        return new ContentHandler[0];
    }

    public static ContentHandler[] getHandlers() {
        return new ContentHandler[0];
    }
}

