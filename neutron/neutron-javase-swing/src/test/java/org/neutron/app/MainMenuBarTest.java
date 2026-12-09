package org.neutron.app;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.neutron.app.i18n.I18n;
import org.neutron.app.ui.swing.EmulatorTheme;
import org.neutron.app.ui.swing.SwingDevicePlatformPanel;
import org.neutron.app.ui.swing.SwingAboutDialog;
import org.neutron.app.ui.swing.SwingSystemInfoDialog;
import org.neutron.app.ui.swing.SwingDocsDialog;
import org.neutron.app.ui.swing.SwingStatusBar;
import org.neutron.app.ui.swing.SwingVirtualKeypadPanel;

import static org.junit.Assert.*;

public class MainMenuBarTest {

    private Main main;
    private JMenuBar menuBar;
    private String originalLanguage;

    @Before
    public void setUp() throws Exception {
        org.junit.Assume.assumeFalse("Skipping UI test in headless environment without display", java.awt.GraphicsEnvironment.isHeadless());
        main = new Main();
        menuBar = main.getJMenuBar();
        originalLanguage = Config.getLanguage();
        if (!"en".equalsIgnoreCase(originalLanguage)) {
            JMenu misc = findMenu(I18n.get("menu.misc"));
            JMenu lang = findSubMenu(misc, I18n.get("menu.misc.language"));
            JMenuItem english = findMenuItem(lang, "English");
            if (english != null) {
                clickMenuItem(english);
            }
        }
    }

    @After
    public void tearDown() {
        if (originalLanguage != null) {
            Config.setLanguage(originalLanguage);
            I18n.init(originalLanguage);
        }
        if (main != null) {
            main.dispose();
        }
    }

    private JMenu findMenu(String name) {
        for (int i = 0; i < menuBar.getMenuCount(); i++) {
            JMenu m = menuBar.getMenu(i);
            if (m != null && name.equalsIgnoreCase(m.getText())) {
                return m;
            }
        }
        return null;
    }

    private JMenuItem findMenuItem(JMenu parent, String name) {
        if (parent == null) return null;
        for (int i = 0; i < parent.getItemCount(); i++) {
            JMenuItem item = parent.getItem(i);
            if (item != null && name.equalsIgnoreCase(item.getText())) {
                return item;
            }
        }
        return null;
    }

    private JMenu findSubMenu(JMenu parent, String name) {
        if (parent == null) return null;
        for (int i = 0; i < parent.getItemCount(); i++) {
            JMenuItem item = parent.getItem(i);
            if (item instanceof JMenu && name.equalsIgnoreCase(item.getText())) {
                return (JMenu) item;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> T findChildComponent(Container container, Class<T> clazz) {
        for (Component c : container.getComponents()) {
            if (clazz.isInstance(c)) {
                return (T) c;
            }
            if (c instanceof Container) {
                T found = findChildComponent((Container) c, clazz);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void drainEdt() throws Exception {
        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
            return;
        }
        javax.swing.SwingUtilities.invokeAndWait(new Runnable() {
            public void run() {}
        });
    }

    private void clickMenuItem(final JMenuItem item) throws Exception {
        assertNotNull("MenuItem to click must not be null", item);
        Runnable r = new Runnable() {
            public void run() {
                item.doClick();
            }
        };
        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            javax.swing.SwingUtilities.invokeAndWait(r);
        }
        drainEdt();
    }

    @Test
    public void testMenuBarHierarchyAndStructure() {
        assertNotNull("Main window must have a JMenuBar", menuBar);
        assertEquals("Menu bar must contain 4 top-level menus", 4, menuBar.getMenuCount());

        assertNotNull("Run menu must be present", findMenu("Run"));
        assertNotNull("Config menu must be present", findMenu("Config"));
        assertNotNull("Controls menu must be present", findMenu("Controls"));
        assertNotNull("Misc menu must be present", findMenu("Misc"));
    }

    @Test
    public void testRunMenuFeatures() {
        JMenu runMenu = findMenu("Run");
        assertNotNull(runMenu);

        // Run JAR File
        JMenuItem runJar = findMenuItem(runMenu, "Run JAR File");
        assertNotNull("Run JAR File item must exist", runJar);
        assertTrue("Run JAR File should be enabled", runJar.isEnabled());
        assertNotNull("FileChooser should initialize", main.getFileChooser());
        assertEquals("FileChooser title must be 'Load Jar File'", "Load Jar File", main.getFileChooser().getDialogTitle());

        // Run from URL
        JMenuItem runUrl = findMenuItem(runMenu, "Run from URL");
        assertNotNull("Run from URL item must exist", runUrl);
        assertTrue("Run from URL should be enabled", runUrl.isEnabled());

        // Connected Directories
        JMenu connectedDirs = findSubMenu(runMenu, "Connected Directories");
        assertNotNull("Connected Directories submenu must exist", connectedDirs);

        // Open Root Directory
        JMenuItem openRoot = findMenuItem(runMenu, "Open Root Directory");
        assertNotNull("Open Root Directory item must exist", openRoot);

        // Snapshot Manager
        JMenu snapshotMgr = findSubMenu(runMenu, "Snapshot Manager");
        assertNotNull("Snapshot Manager submenu must exist", snapshotMgr);
        assertNotNull("Backup snapshot item must exist", findMenuItem(snapshotMgr, "Backup"));
        assertNotNull("Restore snapshot item must exist", findMenuItem(snapshotMgr, "Restore"));

        // Screenshot
        JMenuItem screenshot = findMenuItem(runMenu, "Take Screenshot");
        assertNotNull("Take Screenshot item must exist", screenshot);
        assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_S, ActionEvent.CTRL_MASK), screenshot.getAccelerator());

        // Recording Capture Start/Stop
        JMenuItem startCap = findMenuItem(runMenu, "Start Recording");
        JMenuItem stopCap = findMenuItem(runMenu, "Stop Recording");
        assertNotNull("Start Recording item must exist", startCap);
        assertNotNull("Stop Recording item must exist", stopCap);
        assertTrue("Start Recording should be initially enabled", startCap.isEnabled());
        assertFalse("Stop Recording should be initially disabled", stopCap.isEnabled());

        // Exit
        JMenuItem exit = findMenuItem(runMenu, "Exit");
        assertNotNull("Exit item must exist", exit);
        assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Q, ActionEvent.CTRL_MASK), exit.getAccelerator());
    }

    @Test
    public void testConfigMenuDualZoom() throws Exception {
        JMenu configMenu = findMenu("Config");
        assertNotNull(configMenu);

        // Submenu Scaled Display must no longer exist
        assertNull("Submenu Scaled Display should be removed", findSubMenu(configMenu, "Scaled Display"));

        // Single checkable DualZoom menu item must exist
        JCheckBoxMenuItem dualZoom = (JCheckBoxMenuItem) findMenuItem(configMenu, "DualZoom");
        assertNotNull("DualZoom menu item must exist", dualZoom);

        boolean orig = Config.isDualZoomEnabled();
        try {
            clickMenuItem(dualZoom);
            assertEquals("DualZoom should be enabled in Config", !orig, Config.isDualZoomEnabled());
            assertEquals("DualZoom zoom level should be 2 when enabled", !orig ? 2 : -1, Config.getScaledDisplayZoom());

            if (!orig) {
                // Verify window title has no "(2x)"
                boolean foundFrame = false;
                for (java.awt.Frame frame : java.awt.Frame.getFrames()) {
                    if (frame.getTitle() != null && frame.getTitle().contains("DualZoom")) {
                        foundFrame = true;
                        assertEquals(main.getTitle() + " - DualZoom", frame.getTitle());
                        assertFalse("Title must not contain '(2x)'", frame.getTitle().contains("(2x)"));
                    }
                }
                assertTrue("DualZoom frame must be found among active frames", foundFrame);
            }

            clickMenuItem(dualZoom);
            assertEquals("DualZoom should revert in Config", orig, Config.isDualZoomEnabled());
            assertEquals("DualZoom zoom level should revert to original", orig ? 2 : -1, Config.getScaledDisplayZoom());
        } finally {
            Config.setDualZoomEnabled(orig);
            main.setDualZoomVisible(orig);
        }
    }

    @Test
    public void testConfigMenuSleepModeToggle() throws Exception {
        JMenu configMenu = findMenu("Config");
        JCheckBoxMenuItem sleepMode = (JCheckBoxMenuItem) findMenuItem(configMenu, "Sleep Mode");
        assertNotNull("Sleep Mode toggle must exist", sleepMode);
        assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_L, ActionEvent.CTRL_MASK), sleepMode.getAccelerator());

        boolean orig = Config.isSleepModeEnabled();
        try {
            clickMenuItem(sleepMode);
            assertEquals("Config sleep mode should match toggled state", !orig, Config.isSleepModeEnabled());

            clickMenuItem(sleepMode);
            assertEquals("Config sleep mode should revert cleanly", orig, Config.isSleepModeEnabled());
        } finally {
            Config.setSleepModeEnabled(orig);
        }
    }

    @Test
    public void testConfigMenuGraphicsFilters() throws Exception {
        JMenu configMenu = findMenu("Config");
        JMenu filterMenu = findSubMenu(configMenu, "Graphics Filter");
        assertNotNull("Graphics Filter submenu must exist", filterMenu);

        String[] expectedFilters = {
            "Nearest Neighbor", "Bilinear", "CRT Scanlines", "LCD Grid", "xBRZ 2x", "xBRZ 4x"
        };

        for (String filterName : expectedFilters) {
            JMenuItem filterItem = findMenuItem(filterMenu, filterName);
            assertNotNull("Filter item '" + filterName + "' must exist", filterItem);
        }

        String orig = Config.getGraphicsFilter();
        try {
            JMenuItem xbrz4x = findMenuItem(filterMenu, "xBRZ 4x");
            clickMenuItem(xbrz4x);
            assertEquals("Config graphics filter should update to xBRZ 4x", "xBRZ 4x", Config.getGraphicsFilter());

            JMenuItem crt = findMenuItem(filterMenu, "CRT Scanlines");
            clickMenuItem(crt);
            assertEquals("Config graphics filter should update to CRT Scanlines", "CRT Scanlines", Config.getGraphicsFilter());
        } finally {
            Config.setGraphicsFilter(orig);
        }
    }

    @Test
    public void testConfigMenuMemoryLimit() throws Exception {
        JMenu configMenu = findMenu("Config");
        JMenu memoryMenu = findSubMenu(configMenu, "Memory Limit");
        assertNotNull("Memory Limit submenu must exist", memoryMenu);

        String[] expectedLabels = {"Unlimited", "32 MB", "64 MB", "128 MB", "256 MB", "512 MB"};
        int[] expectedValues = {0, 32, 64, 128, 256, 512};

        int origLimit = Config.getMemoryLimit();
        try {
            for (int i = 0; i < expectedLabels.length; i++) {
                JMenuItem limitItem = findMenuItem(memoryMenu, expectedLabels[i]);
                assertNotNull("Memory limit item '" + expectedLabels[i] + "' must exist", limitItem);
                clickMenuItem(limitItem);
                assertEquals("Config memory limit should match selected preset", expectedValues[i], Config.getMemoryLimit());
            }
        } finally {
            Config.setMemoryLimit(origLimit);
        }
    }

    @Test
    public void testConfigMenuVirtualButtons() throws Exception {
        JMenu configMenu = findMenu("Config");
        JCheckBoxMenuItem virtBtn = (JCheckBoxMenuItem) findMenuItem(configMenu, "Virtual Buttons");
        assertNotNull("Virtual Buttons item must exist", virtBtn);
        assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_B, ActionEvent.CTRL_MASK), virtBtn.getAccelerator());

        boolean orig = Config.isVirtualButtonsEnabled();
        try {
            clickMenuItem(virtBtn);
            assertEquals("Virtual buttons toggled", !orig, Config.isVirtualButtonsEnabled());

            clickMenuItem(virtBtn);
            assertEquals("Virtual buttons reverted", orig, Config.isVirtualButtonsEnabled());
        } finally {
            Config.setVirtualButtonsEnabled(orig);
            main.setVirtualButtonsVisible(orig);
        }
    }

    @Test
    public void testConfigMenuMouseCoordinates() throws Exception {
        JMenu configMenu = findMenu("Config");
        JCheckBoxMenuItem mouseCoords = (JCheckBoxMenuItem) findMenuItem(configMenu, "Mouse Coordinates");
        assertNotNull("Mouse Coordinates item must exist", mouseCoords);

        boolean orig = Config.isShowMouseCoordinates();
        try {
            clickMenuItem(mouseCoords);
            assertEquals("Mouse coordinates toggled", !orig, Config.isShowMouseCoordinates());

            clickMenuItem(mouseCoords);
            assertEquals("Mouse coordinates reverted", orig, Config.isShowMouseCoordinates());
        } finally {
            Config.setShowMouseCoordinates(orig);
        }
    }

    @Test
    public void testControlsMenuFullscreenToggle() throws Exception {
        JMenu controlsMenu = findMenu("Controls");
        assertNotNull(controlsMenu);
        JCheckBoxMenuItem fs = (JCheckBoxMenuItem) findMenuItem(controlsMenu, "Fullscreen");
        assertNotNull("Fullscreen toggle item must exist", fs);

        JMenu configMenu = findMenu("Config");
        JCheckBoxMenuItem virtBtn = (JCheckBoxMenuItem) findMenuItem(configMenu, "Virtual Buttons");
        assertNotNull(virtBtn);

        try {
            clickMenuItem(fs);
            assertTrue("Config fullscreen should be true", Config.isFullscreen());
            assertFalse("MenuBar should be hidden in fullscreen", menuBar.isVisible());
            assertFalse("Virtual buttons item should be disabled in fullscreen", virtBtn.isEnabled());
            assertFalse("Virtual buttons item should be unselected in fullscreen", virtBtn.isSelected());

            clickMenuItem(fs);
            assertFalse("Config fullscreen should be false", Config.isFullscreen());
            assertTrue("MenuBar should be restored", menuBar.isVisible());
            assertTrue("Virtual buttons item should be re-enabled after exiting fullscreen", virtBtn.isEnabled());
        } finally {
            main.setFullscreenMode(false);
        }
    }

    @Test
    public void testVirtualButtonsDisabledInFullscreenMode() throws Exception {
        JMenu configMenu = findMenu("Config");
        JCheckBoxMenuItem virtBtn = (JCheckBoxMenuItem) findMenuItem(configMenu, "Virtual Buttons");
        assertNotNull(virtBtn);

        boolean origVb = Config.isVirtualButtonsEnabled();
        try {
            // First ensure virtual buttons are enabled in windowed mode
            main.setFullscreenMode(false);
            Config.setVirtualButtonsEnabled(true);
            main.setVirtualButtonsVisible(true);
            drainEdt();
            assertTrue("Virtual buttons should be enabled in windowed mode", Config.isVirtualButtonsEnabled());
            assertTrue("Virtual buttons menu should be enabled", virtBtn.isEnabled());
            assertTrue("Virtual buttons menu should be selected", virtBtn.isSelected());

            // Switch to fullscreen
            main.setFullscreenMode(true);
            drainEdt();
            assertTrue("Fullscreen should be active", Config.isFullscreen());
            assertFalse("Virtual buttons menu should be disabled in fullscreen", virtBtn.isEnabled());
            assertFalse("Virtual buttons menu should be unselected in fullscreen", virtBtn.isSelected());

            // Attempting to show virtual buttons in fullscreen should be blocked
            main.setVirtualButtonsVisible(true);
            drainEdt();
            assertFalse("Virtual buttons menu must remain unselected in fullscreen", virtBtn.isSelected());

            // Exit fullscreen: virtual buttons should remain disabled by default to prevent display shrinking
            main.setFullscreenMode(false);
            drainEdt();
            assertFalse("Fullscreen should be inactive", Config.isFullscreen());
            assertTrue("Virtual buttons menu should be re-enabled after exiting fullscreen", virtBtn.isEnabled());
            assertFalse("Virtual buttons menu should be disabled by default after exiting fullscreen", virtBtn.isSelected());
            assertFalse("Config virtual buttons should be false after exiting fullscreen", Config.isVirtualButtonsEnabled());

            // User can manually turn virtual buttons back on
            clickMenuItem(virtBtn);
            assertTrue("Virtual buttons menu should be selected when manually enabled", virtBtn.isSelected());
            assertTrue("Config virtual buttons should be true when manually enabled", Config.isVirtualButtonsEnabled());
        } finally {
            main.setFullscreenMode(false);
            Config.setVirtualButtonsEnabled(origVb);
            main.setVirtualButtonsVisible(origVb);
            drainEdt();
        }
    }

    @Test
    public void testControlsMenuAirplaneMode() throws Exception {
        JMenu controlsMenu = findMenu("Controls");
        JCheckBoxMenuItem airplane = (JCheckBoxMenuItem) findMenuItem(controlsMenu, "Airplane Mode");
        assertNotNull("Airplane Mode item must exist", airplane);

        boolean orig = Config.isAirplaneModeEnabled();
        try {
            clickMenuItem(airplane);
            assertEquals("Airplane mode should be toggled in Config", !orig, Config.isAirplaneModeEnabled());
            assertEquals("Network allowed state should match inverse of Airplane Mode",
                    orig, org.neutron.cldc.http.Connection.isAllowNetworkConnection());

            clickMenuItem(airplane);
            assertEquals("Airplane mode should revert cleanly", orig, Config.isAirplaneModeEnabled());
            assertEquals("Network allowed state should revert cleanly",
                    !orig, org.neutron.cldc.http.Connection.isAllowNetworkConnection());
        } finally {
            Config.setAirplaneModeEnabled(orig);
            org.neutron.cldc.http.Connection.setAllowNetworkConnection(!orig);
        }
    }

    @Test
    public void testControlsMenuFrameRateLimits() throws Exception {
        JMenu controlsMenu = findMenu("Controls");
        JMenu fpsMenu = findSubMenu(controlsMenu, "Frame Rate");
        assertNotNull("Frame Rate submenu must exist", fpsMenu);

        String[] labels = { "Unlimited", "60 FPS", "30 FPS", "15 FPS" };
        int[] values = { -1, 60, 30, 15 };

        int origFps = Config.getMaxFps();
        try {
            for (int i = 0; i < labels.length; i++) {
                JMenuItem item = findMenuItem(fpsMenu, labels[i]);
                assertNotNull("FPS item '" + labels[i] + "' must exist", item);
                clickMenuItem(item);
                assertEquals("Config max FPS should update", values[i], Config.getMaxFps());
                assertEquals("EventDispatcher max FPS should update", values[i], org.neutron.device.ui.EventDispatcher.maxFps);
            }
        } finally {
            Config.setMaxFps(origFps);
            org.neutron.device.ui.EventDispatcher.maxFps = origFps;
        }
    }

    @Test
    public void testControlsMenuEmulationSpeed() throws Exception {
        JMenu controlsMenu = findMenu("Controls");
        JMenu speedMenu = findSubMenu(controlsMenu, "Emulation Speed");
        assertNotNull("Emulation Speed submenu must exist", speedMenu);

        String[] labels = { "0.50x", "1.00x", "1.50x", "2.00x", "3.00x" };
        double[] values = { 0.50, 1.00, 1.50, 2.00, 3.00 };

        double origSpeed = Config.getSpeedMultiplier();
        try {
            for (int i = 0; i < labels.length; i++) {
                JMenuItem item = findMenuItem(speedMenu, labels[i]);
                assertNotNull("Speed item '" + labels[i] + "' must exist", item);
                clickMenuItem(item);
                assertEquals("Config speed multiplier should update", values[i], Config.getSpeedMultiplier(), 0.001);
            }

            // Verify Custom item is removed
            assertNull("Custom speed item must be removed", findMenuItem(speedMenu, "Custom"));

            // Verify safety clamping to 3.00x max limit
            Config.setSpeedMultiplier(5.00);
            assertEquals("Speed multiplier must be clamped to 3.00x max limit", 3.00, Config.getSpeedMultiplier(), 0.001);

            Config.setSpeedMultiplier(10.00);
            assertEquals("Speed multiplier must be clamped to 3.00x max limit", 3.00, Config.getSpeedMultiplier(), 0.001);

            Config.setSpeedMultiplier(0.10);
            assertEquals("Speed multiplier must be clamped to 0.25x min limit", 0.25, Config.getSpeedMultiplier(), 0.001);
        } finally {
            Config.setSpeedMultiplier(origSpeed);
        }
    }

    @Test
    public void testControlsMenuOverlays() throws Exception {
        JMenu controlsMenu = findMenu("Controls");

        JCheckBoxMenuItem hud = (JCheckBoxMenuItem) findMenuItem(controlsMenu, "Stats Overlay");
        assertNotNull("Stats Overlay item must exist", hud);
        boolean origHud = Config.isPerfHudEnabled();
        try {
            clickMenuItem(hud);
            assertEquals("Stats overlay toggled", !origHud, Config.isPerfHudEnabled());
            clickMenuItem(hud);
            assertEquals("Stats overlay reverted", origHud, Config.isPerfHudEnabled());
        } finally {
            Config.setPerfHudEnabled(origHud);
        }

        JCheckBoxMenuItem net = (JCheckBoxMenuItem) findMenuItem(controlsMenu, "Network Overlay");
        assertNotNull("Network Overlay item must exist", net);
        boolean origNet = Config.isNetworkOverlayEnabled();
        try {
            clickMenuItem(net);
            assertEquals("Network overlay toggled", !origNet, Config.isNetworkOverlayEnabled());
            clickMenuItem(net);
            assertEquals("Network overlay reverted", origNet, Config.isNetworkOverlayEnabled());
        } finally {
            Config.setNetworkOverlayEnabled(origNet);
        }
    }

    @Test
    public void testMiscMenuDialogPanels() {
        JMenu miscMenu = findMenu("Misc");
        assertNotNull(miscMenu);

        assertNotNull("Device Platform item must exist", findMenuItem(miscMenu, "Device Platform"));
        assertNotNull("About item must exist", findMenuItem(miscMenu, "About"));
        assertNotNull("System item must exist", findMenuItem(miscMenu, "System"));
        assertNotNull("Docs item must exist", findMenuItem(miscMenu, "Docs"));

        // Verify Dialog Panels construct and validate cleanly
        SwingDevicePlatformPanel platformPanel = new SwingDevicePlatformPanel();
        assertNotNull(platformPanel);
        assertTrue(platformPanel.check(false));

        JComboBox<?> presetCombo = findChildComponent(platformPanel, JComboBox.class);
        assertNotNull("Preset combo box must exist in Device Platform dialog", presetCombo);
        Object lastPreset = presetCombo.getItemAt(presetCombo.getItemCount() - 1);
        assertEquals("Custom", lastPreset.toString());

        SwingAboutDialog aboutPanel = new SwingAboutDialog();
        assertNotNull(aboutPanel);

        SwingSystemInfoDialog sysPanel = new SwingSystemInfoDialog();
        assertNotNull(sysPanel);

        SwingDocsDialog docsPanel = new SwingDocsDialog();
        assertNotNull(docsPanel);
        assertNotNull(docsPanel.btOk);
    }

    @Test
    public void testMiscMenuLanguageLiveSwitch() throws Exception {
        JMenu miscMenu = findMenu("Misc");
        assertNotNull(miscMenu);

        int languageIdx = -1;
        int docsIdx = -1;
        for (int i = 0; i < miscMenu.getItemCount(); i++) {
            JMenuItem item = miscMenu.getItem(i);
            if (item != null && "Language".equals(item.getText())) {
                languageIdx = i;
            } else if (item != null && "Docs".equals(item.getText())) {
                docsIdx = i;
            }
        }
        assertTrue("Language submenu must exist in Misc", languageIdx >= 0);
        assertEquals("Language must appear immediately above Docs", docsIdx - 1, languageIdx);

        JMenu languageMenu = findSubMenu(miscMenu, "Language");
        assertNotNull(languageMenu);
        assertNotNull(findMenuItem(languageMenu, "System Default"));
        for (I18n.LanguageOption option : I18n.getSupportedLanguages()) {
            assertNotNull("Language option missing: " + option.getDisplayName(),
                    findMenuItem(languageMenu, option.getDisplayName()));
        }

        // Switch live to Spanish and verify menus update immediately without restart
        JMenuItem spanishItem = findMenuItem(languageMenu, "Español");
        assertNotNull(spanishItem);
        clickMenuItem(spanishItem);

        assertEquals("es", Config.getLanguage());
        JMenu spanishRun = findMenu("Ejecutar");
        assertNotNull("Run menu should switch live to Ejecutar", spanishRun);
        JMenu spanishConfig = findMenu("Configuración");
        assertNotNull("Config menu should switch live to Configuración", spanishConfig);
        assertNotNull("Controls menu should switch live to Controles", findMenu("Controles"));
        assertNotNull("Misc menu should switch live to Varios", findMenu("Varios"));
        // "Run JAR File" and "Run from URL" must remain untranslated
        assertNotNull("Run JAR File must remain untranslated", findMenuItem(spanishRun, "Run JAR File"));
        assertNotNull("Run from URL must remain untranslated", findMenuItem(spanishRun, "Run from URL"));
        // Localized Graphics Filter label still maps to canonical Config filter key
        JMenu spanishFilterMenu = findSubMenu(spanishConfig, "Filtro gráfico");
        assertNotNull("Graphics Filter menu should switch live to Filtro gráfico", spanishFilterMenu);
        JMenuItem crtSpanish = findMenuItem(spanishFilterMenu, "Líneas CRT");
        assertNotNull(crtSpanish);
        String origFilter = Config.getGraphicsFilter();
        try {
            Config.setGraphicsFilter("CRT Scanlines");
            main.updateFilterSelection();
            assertTrue("updateFilterSelection must match localized filter via canonical actionCommand", crtSpanish.isSelected());
        } finally {
            Config.setGraphicsFilter(origFilter);
            main.updateFilterSelection();
        }

        // Verify localized window title, status strings, and resize button update live
        assertEquals(I18n.get("app.title"), main.getTitle());
        assertFalse(I18n.get("dialog.system_info.title").startsWith("!"));
        assertFalse(I18n.get("fullscreen.show_menu_bar").startsWith("!"));
        assertFalse(I18n.format("status.record_store", I18n.get("common.closed")).startsWith("!"));
        assertFalse(I18n.format("status.new_size", "240", "320").startsWith("!"));
        assertFalse(I18n.format("status.window_size", "480", "640", "240", "320").startsWith("!"));
        SwingStatusBar statusBar = findChildComponent(main.getContentPane(), SwingStatusBar.class);
        assertNotNull("Status bar should be present in main content pane", statusBar);
        javax.swing.JButton resizeBtn = findChildComponent(statusBar, javax.swing.JButton.class);
        assertNotNull("Resize button should be present in status bar", resizeBtn);
        assertEquals(I18n.get("resize.button"), resizeBtn.getText());

        SwingVirtualKeypadPanel virtualKeypad = findChildComponent(main.getContentPane(), SwingVirtualKeypadPanel.class);
        assertNotNull("Virtual keypad panel should be present in main content pane", virtualKeypad);
        javax.swing.JButton closeKeypadBtn = findChildComponent(virtualKeypad, javax.swing.JButton.class);
        assertNotNull("Virtual keypad close button should be present", closeKeypadBtn);
        assertEquals(I18n.get("common.close"), closeKeypadBtn.getText());
        // Switch live back to English
        JMenu spanishMisc = findMenu("Varios");
        JMenu spanishLang = findSubMenu(spanishMisc, "Idioma");
        assertNotNull(spanishLang);
        clickMenuItem(findMenuItem(spanishLang, "English"));

        assertEquals("en", Config.getLanguage());
        assertNotNull("Run menu should switch live back to Run", findMenu("Run"));
        assertEquals("Resize", resizeBtn.getText());
        assertEquals("Close", closeKeypadBtn.getText());
    }

    @Test
    public void testThemeMenuIfPresent() throws Exception {
        if (!Main.isFlatLafAvailable()) {
            return;
        }
        JMenu configMenu = findMenu("Config");
        JMenu themeMenu = findSubMenu(configMenu, "Theme");
        assertNotNull("Theme submenu should exist when FlatLaf is available", themeMenu);
        assertEquals("Theme submenu should have exactly 3 items (Light, Dark, System)", 3, themeMenu.getItemCount());
        assertEquals(EmulatorTheme.LIGHT, EmulatorTheme.fromString("MacLight"));
        assertEquals(EmulatorTheme.DARK, EmulatorTheme.fromString("FlatLaf macOS Dark"));
        assertEquals(EmulatorTheme.SYSTEM, EmulatorTheme.fromString("System Look and Feel"));

        String origTheme = Config.getTheme();
        try {
            for (EmulatorTheme theme : EmulatorTheme.values()) {
                JMenuItem item = findMenuItem(themeMenu, theme.getDisplayName());
                assertNotNull("Theme item '" + theme.getDisplayName() + "' must exist", item);
                clickMenuItem(item);
                assertEquals("Config theme should update", theme.getDisplayName(), Config.getTheme());
                if (theme == EmulatorTheme.LIGHT || theme == EmulatorTheme.DARK) {
                    assertNotNull("MenuBar.hoverBackground must be resolved", javax.swing.UIManager.getColor("MenuBar.hoverBackground"));
                    assertNotNull("MenuBar.borderColor must be resolved", javax.swing.UIManager.getColor("MenuBar.borderColor"));
                    java.awt.Color accel = javax.swing.UIManager.getColor("MenuItem.acceleratorForeground");
                    assertNotNull("MenuItem.acceleratorForeground must be resolved", accel);
                    if (theme == EmulatorTheme.DARK) {
                        double lum = (0.299 * accel.getRed() + 0.587 * accel.getGreen() + 0.114 * accel.getBlue()) / 255.0;
                        assertTrue("Dark theme accelerator text must remain legible, got " + accel, lum > 0.5);
                    }
                }
            }
        } finally {
            Config.setTheme(origTheme);
            Main.applyTheme(origTheme);
        }
    }
}
