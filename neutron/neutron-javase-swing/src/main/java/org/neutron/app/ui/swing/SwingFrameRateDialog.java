/**
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 */

package org.neutron.app.ui.swing;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.neutron.app.Common;
import org.neutron.app.Config;
import org.neutron.app.i18n.I18n;

public class SwingFrameRateDialog extends JDialog {

	private static final int[] FPS_VALUES = { 0, 15, 24, 30, 60, 90, 120, 144, 240 };

	private JComboBox<String> fpsComboBox;
	private boolean updating = false;

	public SwingFrameRateDialog(JFrame owner) {
		super(owner, I18n.get("fps.dialog.title"), true);
		initUI();
		pack();
		setResizable(false);
		setLocationRelativeTo(owner);
	}

	private void initUI() {
		JPanel mainPanel = new JPanel(new BorderLayout(8, 8));
		mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

		JPanel contentPanel = new JPanel(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(4, 4, 4, 4);
		gbc.fill = GridBagConstraints.HORIZONTAL;

		String[] fpsOptions = new String[FPS_VALUES.length];
		fpsOptions[0] = I18n.get("fps.dialog.uncapped");
		for (int i = 1; i < FPS_VALUES.length; i++) {
			fpsOptions[i] = I18n.format("fps.dialog.fps_value", FPS_VALUES[i]);
		}
		fpsComboBox = new JComboBox<>(fpsOptions);
		fpsComboBox.setPreferredSize(new Dimension(180, 26));

		selectFpsCombo(Config.getMaxFps());

		fpsComboBox.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (updating) return;
				int idx = fpsComboBox.getSelectedIndex();
				int selectedFps = (idx >= 0 && idx < FPS_VALUES.length) ? FPS_VALUES[idx] : 0;
				Config.setMaxFps(selectedFps);
				org.neutron.device.ui.EventDispatcher.maxFps = selectedFps;
				Common.setStatusBar(I18n.format("fps.dialog.cap_status", formatFpsLabel(selectedFps)));
			}
		});

		gbc.gridx = 0; gbc.gridy = 0;
		contentPanel.add(new JLabel(I18n.get("fps.dialog.target")), gbc);
		gbc.gridx = 1; gbc.gridy = 0;
		contentPanel.add(fpsComboBox, gbc);

		// Presets Row
		JPanel presetPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 2));
		int[] quickFps = { 0, 30, 60, 120 };
		for (final int fps : quickFps) {
			String label = formatFpsLabel(fps);
			JButton btnPreset = new JButton(label);
			btnPreset.setMargin(new Insets(2, 6, 2, 6));
			btnPreset.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					selectFpsCombo(fps);
					Config.setMaxFps(fps);
					org.neutron.device.ui.EventDispatcher.maxFps = fps;
					Common.setStatusBar(I18n.format("fps.dialog.cap_status", formatFpsLabel(fps)));
				}
			});
			presetPanel.add(btnPreset);
		}

		gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
		contentPanel.add(presetPanel, gbc);

		mainPanel.add(contentPanel, BorderLayout.CENTER);

		// Bottom Buttons
		JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
		JButton btnReset = new JButton(I18n.get("common.reset"));
		btnReset.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				selectFpsCombo(0);
				Config.setMaxFps(0);
				org.neutron.device.ui.EventDispatcher.maxFps = 0;
				Common.setStatusBar(I18n.format("fps.dialog.cap_status", formatFpsLabel(0)));
			}
		});

		JButton btnClose = new JButton(I18n.get("common.close"));
		btnClose.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				dispose();
			}
		});

		buttonPanel.add(btnReset);
		buttonPanel.add(btnClose);
		mainPanel.add(buttonPanel, BorderLayout.SOUTH);

		setContentPane(mainPanel);
	}

	private static String formatFpsLabel(int fps) {
		return fps <= 0 ? I18n.get("common.unlimited") : I18n.format("fps.dialog.fps_value", fps);
	}

	private void selectFpsCombo(int fps) {
		updating = true;
		if (fps <= 0) {
			fpsComboBox.setSelectedIndex(0);
		} else {
			for (int i = 1; i < FPS_VALUES.length; i++) {
				if (FPS_VALUES[i] == fps) {
					fpsComboBox.setSelectedIndex(i);
					break;
				}
			}
		}
		updating = false;
	}
}
