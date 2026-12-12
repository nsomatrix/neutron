package org.neutron.app;

/**
 * Entry point for the packed Swing release archive.
 *
 * <p>When launched from the compressed payload archive, extracts and runs the
 * real application classes through {@link PayloadLauncher}; otherwise falls
 * back to the regular application main class.</p>
 */
public class SwingLauncher {
    public static void main(String[] args) {
        try {
            ClassLoader payloadLoader = PayloadLauncher.prepare(
                    SwingLauncher.class, ".neutron_swing_cache", "neutron-swing-payload.jar");
            if (payloadLoader == null) {
                Main.main(args);
                return;
            }

            String targetClassName = "org.neutron.app.Main";
            String[] effectiveArgs = args;
            if (args != null && args.length > 0 && ("--headless".equals(args[0]) || "-headless".equals(args[0]))) {
                targetClassName = "org.neutron.app.Headless";
                effectiveArgs = new String[args.length - 1];
                System.arraycopy(args, 1, effectiveArgs, 0, effectiveArgs.length);
            }

            PayloadLauncher.invokeMain(payloadLoader, targetClassName, effectiveArgs);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }
}
