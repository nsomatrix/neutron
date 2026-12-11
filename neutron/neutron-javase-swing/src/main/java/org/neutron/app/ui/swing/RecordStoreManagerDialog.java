/**
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 *
 *  You may not use this file except in compliance with at least one of
 *  the above two licenses.
 *
 *  You may obtain a copy of the LGPL at
 *      http://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
 *
 *  You may obtain a copy of the AL at
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the LGPL or the AL for the specific language governing permissions and
 *  limitations.
 *
 *  @version $Id$
 */
package org.neutron.app.ui.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreNotOpenException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import org.neutron.RecordStoreManager;
import org.neutron.app.Common;
import org.neutron.app.Config;
import org.neutron.app.i18n.I18n;
import org.neutron.app.util.FileRecordStoreManager;
import org.neutron.log.Logger;
import org.neutron.util.ExtendedRecordListener;
import org.neutron.util.MemoryRecordStoreManager;

public class RecordStoreManagerDialog extends JFrame {

	private static final long serialVersionUID = 1L;

	private Common common;

	private SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss.S");

	private JLabel recordStoreTypeLabel = new JLabel();

	private JLabel suiteNameLabel = new JLabel();

	private JLabel typeHeaderLabel;

	private JLabel suiteHeaderLabel;

	private JButton recordStoreTypeChangeButton;

	private JTabbedPane viewPanel;

	private DefaultTableModel modelTable = new DefaultTableModel();

	private JTable logTable = new JTable(modelTable);

	private JScrollPane logScrollPane = new JScrollPane(logTable);

	private ActionListener recordStoreTypeChangeListener = new ActionListener() {

		public void actionPerformed(ActionEvent e) {
			RecordStoreChangePanel recordStoreChangePanel = new RecordStoreChangePanel(common);
			if (SwingDialogWindow.show(RecordStoreManagerDialog.this, I18n.get("rms.change_title"), recordStoreChangePanel,
					true)) {
				boolean wantFileStore = recordStoreChangePanel.isFileRecordStoreSelected();
				boolean currentlyFileStore = common.getRecordStoreManager() instanceof FileRecordStoreManager;
				if (wantFileStore != currentlyFileStore) {
					if (JOptionPane.showConfirmDialog(RecordStoreManagerDialog.this,
							I18n.get("rms.restart_confirm"), I18n.get("common.question"),
							JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
						for (int i = modelTable.getRowCount() - 1; i >= 0; i--) {
							modelTable.removeRow(i);
						}
						RecordStoreManager manager = wantFileStore
								? new FileRecordStoreManager()
								: new MemoryRecordStoreManager();
						common.setRecordStoreManager(manager);
						Config.setRecordStoreManagerClassName(manager.getClass().getName());
						refresh();
						try {
							common.initMIDlet(true);
						} catch (Exception ex) {
							Logger.error(ex);
						}
					}
				}
			}
		}

	};

	public RecordStoreManagerDialog(Frame owner, Common common) {
		super(I18n.get("rms.title"));

		this.common = common;

		setIconImage(owner.getIconImage());
		setFocusableWindowState(false);

		setLayout(new BorderLayout());

		refresh();

		recordStoreTypeChangeButton = new JButton(I18n.get("rms.change_btn"));
		recordStoreTypeChangeButton.addActionListener(recordStoreTypeChangeListener);

		JPanel headerPanel = new JPanel();
		headerPanel.setLayout(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(3, 3, 3, 3);

		c.gridx = 0;
		c.gridy = 0;
		c.gridwidth = 1;
		c.gridheight = 1;
		c.fill = GridBagConstraints.NONE;
		c.weightx = 0.0;
		c.weighty = 0.0;
		typeHeaderLabel = new JLabel(I18n.get("rms.type_label"));
		headerPanel.add(typeHeaderLabel, c);

		c.gridx = 1;
		c.gridy = 0;
		c.gridwidth = 1;
		c.gridheight = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1.0;
		c.weighty = 0.0;
		headerPanel.add(recordStoreTypeLabel, c);

		c.gridx = 2;
		c.gridy = 0;
		c.gridwidth = 1;
		c.gridheight = 1;
		c.fill = GridBagConstraints.NONE;
		c.weightx = 0.0;
		c.weighty = 0.0;
		headerPanel.add(recordStoreTypeChangeButton, c);

		c.gridx = 0;
		c.gridy = 1;
		c.gridwidth = 1;
		c.gridheight = 1;
		c.fill = GridBagConstraints.NONE;
		c.weightx = 0.0;
		c.weighty = 0.0;
		suiteHeaderLabel = new JLabel(I18n.get("rms.suite_label"));
		headerPanel.add(suiteHeaderLabel, c);

		c.gridx = 1;
		c.gridy = 1;
		c.gridwidth = 1;
		c.gridheight = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1.0;
		c.weighty = 0.0;
		headerPanel.add(suiteNameLabel, c);

		modelTable.addColumn(I18n.get("rms.col.timestamp"));
		modelTable.addColumn(I18n.get("rms.col.action"));
		modelTable.addColumn(I18n.get("rms.col.name"));
		modelTable.addColumn(I18n.get("rms.col.details"));
		logTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {

			private Color SUPER_LIGHT_GRAY = new Color(240, 240, 240);

			public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
					boolean hasFocus, int row, int column) {
				if ((row % 2) == 0) {
					setBackground(Color.WHITE);
				} else {
					setBackground(SUPER_LIGHT_GRAY);
				}

				return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			}

			private static final long serialVersionUID = 1L;

		});
		logTable.setShowGrid(false);
		logScrollPane.setAutoscrolls(true);

		viewPanel = new JTabbedPane();
		viewPanel.addTab(I18n.get("rms.tab.log"), logScrollPane);

		getContentPane().add(headerPanel, BorderLayout.NORTH);
		getContentPane().add(viewPanel, BorderLayout.CENTER);
	}

	public void updateLocalization() {
		setTitle(I18n.get("rms.title"));
		typeHeaderLabel.setText(I18n.get("rms.type_label"));
		suiteHeaderLabel.setText(I18n.get("rms.suite_label"));
		recordStoreTypeChangeButton.setText(I18n.get("rms.change_btn"));
		recordStoreTypeLabel.setText(I18n.get(
				common.getRecordStoreManager() instanceof FileRecordStoreManager ? "rms.file_store" : "rms.memory_store"));
		if (viewPanel != null && viewPanel.getTabCount() > 0) {
			viewPanel.setTitleAt(0, I18n.get("rms.tab.log"));
		}
		String[] headers = {
			I18n.get("rms.col.timestamp"),
			I18n.get("rms.col.action"),
			I18n.get("rms.col.name"),
			I18n.get("rms.col.details")
		};
		for (int i = 0; i < headers.length && i < logTable.getColumnModel().getColumnCount(); i++) {
			logTable.getColumnModel().getColumn(i).setHeaderValue(headers[i]);
		}
		logTable.getTableHeader().resizeAndRepaint();
	}

	@Override
	public void setVisible(boolean b) {
		super.setVisible(b);
		if (!b && common != null && common.getRecordStoreManager() != null) {
			common.getRecordStoreManager().setRecordListener(null);
		}
	}

	public void refresh() {
		recordStoreTypeLabel.setText(I18n.get(
				common.getRecordStoreManager() instanceof FileRecordStoreManager ? "rms.file_store" : "rms.memory_store"));

		suiteNameLabel.setText(common.getSuiteName());

		common.getRecordStoreManager().setRecordListener(new ExtendedRecordListener() {

			public void recordEvent(int type, final long timestamp, RecordStore recordStore, final int recordId) {
				String eventMessageType = null;

				switch (type) {
				case ExtendedRecordListener.RECORD_ADD:
					eventMessageType = I18n.get("rms.action.added");
					break;
				case ExtendedRecordListener.RECORD_READ:
					eventMessageType = I18n.get("rms.action.read");
					break;
				case ExtendedRecordListener.RECORD_CHANGE:
					eventMessageType = I18n.get("rms.action.changed");
					break;
				case ExtendedRecordListener.RECORD_DELETE:
					eventMessageType = I18n.get("rms.action.deleted");
					break;
				}

				final String eventLabel = I18n.format("rms.event.record", eventMessageType);
				final String storeName;
				try {
					storeName = recordStore.getName();
				} catch (RecordStoreNotOpenException e) {
					return;
				}
				final String formattedTime;
				synchronized (dateFormat) {
					formattedTime = dateFormat.format(new Date(timestamp));
				}

				javax.swing.SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						modelTable.addRow(new Object[] { formattedTime, eventLabel, storeName,
								I18n.format("rms.record_id", String.valueOf(recordId)) });
						if (modelTable.getRowCount() > 500) {
							modelTable.removeRow(0);
						}
						int rowCount = modelTable.getRowCount();
						if (rowCount > 0) {
							logTable.scrollRectToVisible(logTable.getCellRect(rowCount - 1, 0, true));
						}
					}
				});
			}

			public void recordStoreEvent(int type, final long timestamp, final String recordStoreName) {
				String eventMessageType = null;

				switch (type) {
				case ExtendedRecordListener.RECORDSTORE_OPEN:
					eventMessageType = I18n.get("rms.action.opened");
					break;
				case ExtendedRecordListener.RECORDSTORE_CLOSE:
					eventMessageType = I18n.get("rms.action.closed");
					break;
				case ExtendedRecordListener.RECORDSTORE_DELETE:
					eventMessageType = I18n.get("rms.action.deleted");
					break;
				}

				final String eventLabel = I18n.format("rms.event.store", eventMessageType);
				final String formattedTime;
				synchronized (dateFormat) {
					formattedTime = dateFormat.format(new Date(timestamp));
				}

				javax.swing.SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						modelTable.addRow(new Object[] { formattedTime, eventLabel, recordStoreName, null });
						if (modelTable.getRowCount() > 500) {
							modelTable.removeRow(0);
						}
						int rowCount = modelTable.getRowCount();
						if (rowCount > 0) {
							logTable.scrollRectToVisible(logTable.getCellRect(rowCount - 1, 0, true));
						}
					}
				});
			}

			public void recordAdded(RecordStore recordStore, int recordId) {
				// already handled by recordEvent
			}

			public void recordChanged(RecordStore recordStore, int recordId) {
				// already handled by recordEvent
			}

			public void recordDeleted(RecordStore recordStore, int recordId) {
				// already handled by recordEvent
			}

		});
	}
}
