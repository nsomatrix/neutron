package org.neutron.app.ui.swing;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.neutron.app.i18n.I18n;
import org.neutron.device.ui.NetworkCapture;
import org.neutron.device.ui.NetworkCapture.NetworkEvent;
import org.neutron.device.ui.NetworkCapture.NetworkCaptureListener;

public class SwingNetworkCapturePanel extends SwingDialogPanel implements NetworkCaptureListener {

	private final DefaultTableModel tableModel;
	private final JTable table;
	private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss");

	public SwingNetworkCapturePanel() {
		setLayout(new BorderLayout());

		// Columns
		String[] columnNames = {
			I18n.get("netcap.col.time"),
			I18n.get("netcap.col.type"),
			I18n.get("netcap.col.destination"),
			I18n.get("netcap.col.status")
		};
		tableModel = new DefaultTableModel(columnNames, 0) {
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};

		table = new JTable(tableModel);
		table.getColumnModel().getColumn(0).setPreferredWidth(80);
		table.getColumnModel().getColumn(1).setPreferredWidth(60);
		table.getColumnModel().getColumn(2).setPreferredWidth(300);
		table.getColumnModel().getColumn(3).setPreferredWidth(100);

		JScrollPane scrollPane = new JScrollPane(table);
		add(scrollPane, BorderLayout.CENTER);

		// Top Control Bar
		JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
		
		final JCheckBox chkEnable = new JCheckBox(I18n.get("netcap.enable"), NetworkCapture.isEnabled());
		chkEnable.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				boolean enabled = chkEnable.isSelected();
				NetworkCapture.setEnabled(enabled);
				org.neutron.app.Config.setNetworkCaptureEnabled(enabled);
				org.neutron.app.Common.setStatusBar(I18n.format("netcap.status.state",
						I18n.get(enabled ? "common.enabled" : "common.disabled")));
			}
		});
		controlBar.add(chkEnable);

		JButton btnClear = new JButton(I18n.get("netcap.clear"));
		btnClear.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				NetworkCapture.clear();
				org.neutron.app.Common.setStatusBar(I18n.get("netcap.status.cleared"));
			}
		});
		controlBar.add(btnClear);

		add(controlBar, BorderLayout.NORTH);

		// Load existing events
		List events = NetworkCapture.getEvents();
		for (int i = 0; i < events.size(); i++) {
			addEventToTable((NetworkEvent) events.get(i));
		}

		NetworkCapture.addListener(this);
	}

	private void addEventToTable(NetworkEvent event) {
		String timeStr = dateFormat.format(event.timestamp);
		String typeStr = event.type == NetworkCapture.Type.HTTP ? "HTTP" : "SOCKET";
		tableModel.addRow(new Object[] {
			timeStr,
			typeStr,
			event.urlOrHost,
			event.status
		});
	}

	public void onNetworkEvent(final NetworkEvent event) {
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				addEventToTable(event);
			}
		});
	}

	public void onCleared() {
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				tableModel.setRowCount(0);
			}
		});
	}

	@Override
	public void addNotify() {
		super.addNotify();
		NetworkCapture.addListener(this);
	}

	@Override
	public void removeNotify() {
		super.removeNotify();
		NetworkCapture.removeListener(this);
	}

	public void dispose() {
		NetworkCapture.removeListener(this);
	}
}
