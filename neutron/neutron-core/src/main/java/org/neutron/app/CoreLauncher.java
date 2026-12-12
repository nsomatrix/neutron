package org.neutron.app;

/**
 * Entry point for the packed core release archive.
 *
 * <p>When launched from the compressed payload archive, extracts and runs the
 * real application classes through {@link PayloadLauncher}; otherwise falls
 * back to the regular application main class.</p>
 */
public class CoreLauncher {
    public static void main(String[] args) {
        try {
            ClassLoader payloadLoader = PayloadLauncher.prepare(
                    CoreLauncher.class, ".neutron_core_cache", "neutron-core-payload.jar");
            if (payloadLoader == null) {
                Main.main(args);
                return;
            }

            PayloadLauncher.invokeMain(payloadLoader, "org.neutron.app.Main", args);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }
}
