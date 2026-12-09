package org.neutron.app.ui.swing;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;

import org.neutron.app.i18n.I18n;

public class SwingSystemInfoDialog extends SwingDialogPanel {

	private static final long serialVersionUID = 1L;

	private Timer refreshTimer;
	private JLabel threadsValueLabel;
	private JLabel uptimeValueLabel;
	private JLabel cpuValueLabel;
	private JLabel gcValueLabel;
	private JProgressBar memoryBar;

	public SwingSystemInfoDialog() {
		setLayout(new BorderLayout());
		setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		setPreferredSize(new Dimension(400, 280));

		JPanel contentPanel = new JPanel(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(6, 6, 6, 6);
		c.fill = GridBagConstraints.HORIZONTAL;

		String osDetails = System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")";
		String jvmDetails = System.getProperty("java.vm.name") + " (" + System.getProperty("java.vm.version") + ")";
		String javaVendor = System.getProperty("java.vendor");

		String na = I18n.get("sysinfo.na");
		threadsValueLabel = new JLabel(na);
		uptimeValueLabel = new JLabel(na);
		cpuValueLabel = new JLabel(na);
		gcValueLabel = new JLabel(na);
		memoryBar = new JProgressBar();
		memoryBar.setStringPainted(true);
		memoryBar.setPreferredSize(new Dimension(180, 18));

		addPropRow(contentPanel, c, I18n.get("sysinfo.os"), osDetails, 0);
		addPropRow(contentPanel, c, I18n.get("sysinfo.jvm"), jvmDetails, 1);
		addPropRow(contentPanel, c, I18n.get("sysinfo.vendor"), javaVendor, 2);
		addComponentRow(contentPanel, c, I18n.get("sysinfo.cpu"), cpuValueLabel, 3);
		addComponentRow(contentPanel, c, I18n.get("sysinfo.threads"), threadsValueLabel, 4);
		addComponentRow(contentPanel, c, I18n.get("sysinfo.gc"), gcValueLabel, 5);
		addComponentRow(contentPanel, c, I18n.get("sysinfo.uptime"), uptimeValueLabel, 6);
		addComponentRow(contentPanel, c, I18n.get("sysinfo.memory"), memoryBar, 7);

		// Fill the bottom space
		c.gridy = 8;
		c.gridx = 0;
		c.gridwidth = 2;
		c.weighty = 1.0;
		contentPanel.add(new JLabel(""), c);

		add(contentPanel, BorderLayout.CENTER);

		// Setup Timer to refresh dynamic fields every 1 second
		refreshTimer = new Timer(1000, new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				refreshDynamicInfo();
			}
		});
		refreshDynamicInfo();
	}

	private void addPropRow(JPanel panel, GridBagConstraints gbc, String labelText, String valueText, int row) {
		gbc.gridy = row;
		gbc.gridx = 0;
		gbc.weightx = 0.0;
		gbc.anchor = GridBagConstraints.EAST;
		JLabel lbl = new JLabel(labelText);
		lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
		panel.add(lbl, gbc);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.anchor = GridBagConstraints.WEST;
		panel.add(new JLabel(valueText), gbc);
	}

	private void addComponentRow(JPanel panel, GridBagConstraints gbc, String labelText, JComponent comp, int row) {
		gbc.gridy = row;
		gbc.gridx = 0;
		gbc.weightx = 0.0;
		gbc.anchor = GridBagConstraints.EAST;
		JLabel lbl = new JLabel(labelText);
		lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
		panel.add(lbl, gbc);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.anchor = GridBagConstraints.WEST;
		panel.add(comp, gbc);
	}

	private void refreshDynamicInfo() {
		// Memory usage
		long maxMemory = Runtime.getRuntime().maxMemory();
		long totalMemory = Runtime.getRuntime().totalMemory();
		long freeMemory = Runtime.getRuntime().freeMemory();
		long usedMemory = totalMemory - freeMemory;

		int maxMb = (int) (maxMemory / 1024 / 1024);
		int usedMb = (int) (usedMemory / 1024 / 1024);

		if (maxMemory == Long.MAX_VALUE) {
			int totalMb = (int) (totalMemory / 1024 / 1024);
			memoryBar.setMaximum(totalMb);
			memoryBar.setValue(usedMb);
			memoryBar.setString(I18n.format("sysinfo.memory_allocated", usedMb, totalMb));
		} else {
			memoryBar.setMaximum(maxMb);
			memoryBar.setValue(usedMb);
			memoryBar.setString(I18n.format("sysinfo.memory_usage", usedMb, maxMb));
		}

		// Active threads
		threadsValueLabel.setText(String.valueOf(Thread.activeCount()));

		// Process CPU Load
		double processCpu = -1;
		try {
			java.lang.management.OperatingSystemMXBean osBean = java.lang.management.ManagementFactory.getOperatingSystemMXBean();
			if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
				processCpu = ((com.sun.management.OperatingSystemMXBean) osBean).getProcessCpuLoad();
			}
		} catch (Throwable t) {
			// ignore
		}
		if (processCpu >= 0) {
			cpuValueLabel.setText(String.format(I18n.getCurrentLocale(), "%.1f%%", processCpu * 100));
		} else {
			cpuValueLabel.setText(I18n.get("sysinfo.na"));
		}

		// Garbage Collection activity
		long gcCount = 0;
		long gcTime = 0;
		try {
			for (java.lang.management.GarbageCollectorMXBean gc : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
				long count = gc.getCollectionCount();
				long time = gc.getCollectionTime();
				if (count != -1) gcCount += count;
				if (time != -1) gcTime += time;
			}
		} catch (Throwable t) {
			// ignore
		}
		gcValueLabel.setText(I18n.format("sysinfo.gc_format",
				gcCount, String.format(I18n.getCurrentLocale(), "%.2f", gcTime / 1000.0)));

		// JVM Uptime
		try {
			long uptimeMs = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
			long seconds = uptimeMs / 1000;
			long minutes = seconds / 60;
			long hours = minutes / 60;
			long days = hours / 24;
			uptimeValueLabel.setText(I18n.format("sysinfo.uptime_format",
					days,
					String.format("%02d", hours % 24),
					String.format("%02d", minutes % 60),
					String.format("%02d", seconds % 60)));
		} catch (Throwable t) {
			uptimeValueLabel.setText(I18n.get("sysinfo.na"));
		}
	}

	protected void showNotify() {
		if (refreshTimer != null) {
			refreshTimer.start();
		}
	}

	protected void hideNotify() {
		if (refreshTimer != null) {
			refreshTimer.stop();
		}
	}
}
