/**
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 */

package org.neutron.app.ui.swing;

import java.awt.Color;
import java.lang.reflect.Method;
import javax.swing.UIManager;

public enum EmulatorTheme {
	LIGHT("Light", "com.formdev.flatlaf.themes.FlatMacLightLaf",
			"MacLight", "Mac Light", "FlatLaf macOS Light", "FlatLaf Light", "IntelliJ", "FlatLaf IntelliJ"),
	DARK("Dark", "com.formdev.flatlaf.themes.FlatMacDarkLaf",
			"MacDark", "Mac Dark", "FlatLaf macOS Dark", "FlatLaf Dark", "Dracula", "FlatLaf Dracula", "FlatLaf Darcula"),
	SYSTEM("System", null,
			"System Look and Feel");

	private final String displayName;
	private final String lafClassName;
	private final String[] legacyAliases;

	EmulatorTheme(String displayName, String lafClassName, String... legacyAliases) {
		this.displayName = displayName;
		this.lafClassName = lafClassName;
		this.legacyAliases = legacyAliases;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getLafClassName() {
		return lafClassName;
	}

	public static EmulatorTheme fromString(String name) {
		if (name == null || name.trim().isEmpty()) {
			return LIGHT;
		}
		name = name.trim();
		for (EmulatorTheme theme : values()) {
			if (theme.displayName.equalsIgnoreCase(name)) {
				return theme;
			}
			for (String alias : theme.legacyAliases) {
				if (alias.equalsIgnoreCase(name)) {
					return theme;
				}
			}
		}
		return LIGHT;
	}

	private static final String FLATLAF_CLASS_NAME = "com.formdev.flatlaf.FlatLaf";
	private static volatile boolean flatLafChecked = false;
	private static Class<?> flatLafClass;
	private static Method flatLafIsDarkMethod;
	private static Method flatLafUpdateUIMethod;

	private static volatile javax.swing.LookAndFeel cachedLookAndFeel;
	private static volatile boolean cachedDark;

	private static void ensureFlatLafLoaded() {
		if (flatLafChecked) {
			return;
		}
		synchronized (EmulatorTheme.class) {
			if (flatLafChecked) {
				return;
			}
			try {
				Class<?> cls = Class.forName(FLATLAF_CLASS_NAME);
				flatLafIsDarkMethod = cls.getMethod("isLafDark");
				flatLafUpdateUIMethod = cls.getMethod("updateUI");
				flatLafClass = cls;
			} catch (Throwable t) {
				flatLafClass = null;
				flatLafIsDarkMethod = null;
				flatLafUpdateUIMethod = null;
			} finally {
				flatLafChecked = true;
			}
		}
	}

	public static boolean isFlatLafAvailable() {
		ensureFlatLafLoaded();
		return flatLafClass != null;
	}

	public static boolean applyFlatLaf(String lafClassName) {
		if (lafClassName == null || !isFlatLafAvailable()) {
			return false;
		}
		try {
			Class<?> lafClass = Class.forName(lafClassName);
			Method setupMethod = lafClass.getMethod("setup");
			Object applied = setupMethod.invoke(null);
			if (applied instanceof Boolean && !((Boolean) applied).booleanValue()) {
				return false;
			}
			flatLafUpdateUIMethod.invoke(null);
			return true;
		} catch (Exception | LinkageError e) {
			return false;
		}
	}

	public static boolean isDark() {
		javax.swing.LookAndFeel currentLookAndFeel = UIManager.getLookAndFeel();
		if (currentLookAndFeel != cachedLookAndFeel) {
			synchronized (EmulatorTheme.class) {
				if (currentLookAndFeel != cachedLookAndFeel) {
					cachedDark = detectDark();
					cachedLookAndFeel = currentLookAndFeel;
				}
			}
		}
		return cachedDark;
	}

	private static boolean detectDark() {
		if (isFlatLafAvailable() && flatLafIsDarkMethod != null) {
			try {
				return ((Boolean) flatLafIsDarkMethod.invoke(null)).booleanValue();
			} catch (Exception | LinkageError ignored) {
				// Fall back to UIManager luminance check below
			}
		}
		Color bg = UIManager.getColor("Panel.background");
		if (bg != null) {
			double luminance = (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) / 255.0;
			return luminance < 0.5;
		}
		return false;
	}
}
