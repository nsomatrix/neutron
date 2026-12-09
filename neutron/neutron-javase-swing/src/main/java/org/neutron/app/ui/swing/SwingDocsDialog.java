/*
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 *
 *  You may not use this file except in compliance with at least one of
 *  the above two licenses.
 */

package org.neutron.app.ui.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.UIManager;

import org.neutron.app.i18n.I18n;

public class SwingDocsDialog extends SwingDialogPanel {

	private static final long serialVersionUID = 1L;

	public SwingDocsDialog() {
		setLayout(new BorderLayout());
		setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
		setPreferredSize(new Dimension(540, 360)); // Compact and neat size

		JTabbedPane tabbedPane = new JTabbedPane();

		tabbedPane.addTab(I18n.get("docs.tab.run"), createScrollPane(getRunMenuHtml()));
		tabbedPane.addTab(I18n.get("docs.tab.config"), createScrollPane(getConfigMenuHtml()));
		tabbedPane.addTab(I18n.get("docs.tab.controls"), createScrollPane(getControlsMenuHtml()));

		add(tabbedPane, BorderLayout.CENTER);
	}

	private JScrollPane createScrollPane(String htmlBody) {
		JEditorPane editorPane = new JEditorPane();
		editorPane.setContentType("text/html");
		editorPane.setEditable(false);

		// Respect Look & Feel display properties
		editorPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);

		// Dynamic theme colors
		Color bg = UIManager.getColor("Panel.background");
		Color fg = UIManager.getColor("Label.foreground");
		Font font = UIManager.getFont("Label.font");

		if (bg != null) editorPane.setBackground(bg);
		if (fg != null) editorPane.setForeground(fg);
		if (font != null) editorPane.setFont(font);

		// Wrap body in CSS stylesheet derived from active Look and Feel
		String styledHtml = getThemeCssHeader() + htmlBody + "</body></html>";
		editorPane.setText(styledHtml);
		editorPane.setCaretPosition(0);

		JScrollPane scrollPane = new JScrollPane(editorPane);
		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		return scrollPane;
	}

	private static String toHtmlColor(Color color) {
		if (color == null) {
			return "#000000";
		}
		return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
	}

	private String getThemeCssHeader() {
		Color fg = UIManager.getColor("Label.foreground");
		Color accent = UIManager.getColor("textHighlight");
		if (accent == null || accent.equals(fg)) {
			accent = UIManager.getColor("Link.foreground");
		}
		if (accent == null) {
			accent = new Color(180, 180, 180); // Fallback monochrome gray
		}

		Color borderCol = UIManager.getColor("Separator.foreground");
		if (borderCol == null) {
			borderCol = UIManager.getColor("Separator.background");
		}
		if (borderCol == null) {
			borderCol = new Color(200, 200, 200);
		}

		Font font = UIManager.getFont("Label.font");
		String fontFamily = font != null ? font.getFamily() : "sans-serif";
		int fontSize = font != null ? font.getSize() : 12;

		return "<html><head><style>"
				+ "body { font-family: " + fontFamily + ", sans-serif; font-size: " + (fontSize - 1) + "px; margin: 8px; line-height: 1.35; }"
				+ "h3 { color: " + toHtmlColor(accent) + "; margin-top: 4px; margin-bottom: 4px; font-size: " + (fontSize) + "px; border-bottom: 1px solid " + toHtmlColor(borderCol) + "; padding-bottom: 2px; }"
				+ "ul { margin-top: 0px; margin-bottom: 8px; padding-left: 14px; }"
				+ "li { margin-bottom: 4px; }"
				+ "b { color: " + toHtmlColor(accent) + "; }"
				+ "code { font-family: monospace; font-size: " + (fontSize - 1) + "px; }"
				+ "</style></head><body>";
	}

	private String getRunMenuHtml() {
		return I18n.get("docs.run_html");
	}

	private String getConfigMenuHtml() {
		String themeItem = org.neutron.app.Main.isFlatLafAvailable() ? I18n.get("docs.config_theme_item") : "";
		return I18n.format("docs.config_html", themeItem);
	}

	private String getControlsMenuHtml() {
		return I18n.get("docs.controls_html");
	}
}
