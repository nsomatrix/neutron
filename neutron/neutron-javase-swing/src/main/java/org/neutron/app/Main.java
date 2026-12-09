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
 */

package org.neutron.app;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.awt.Image;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;                                                                
import java.util.NoSuchElementException;                                              
import java.util.Timer;                                                               
import java.util.TimerTask; 

import javax.microedition.midlet.MIDletStateChangeException;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.neutron.DisplayAccess;
import org.neutron.DisplayComponent;
import org.neutron.MIDletAccess;
import org.neutron.MIDletBridge;
import org.neutron.MIDletEntry;
import org.neutron.app.capture.AnimatedGifEncoder;
import org.neutron.app.i18n.I18n;
import org.neutron.app.classloader.MIDletClassLoader;
import org.neutron.app.ui.DisplayRepaintListener;
import org.neutron.app.ui.Message;
import org.neutron.app.ui.ResponseInterfaceListener;
import org.neutron.app.ui.StatusBarListener;
import org.neutron.app.ui.GameStateListener;
import org.neutron.app.ui.swing.DropTransferHandler;
import org.neutron.app.ui.swing.ExtensionFileFilter;
import org.neutron.app.ui.swing.JMRUMenu;
import org.neutron.app.ui.swing.MIDletUrlPanel;
import org.neutron.app.ui.swing.RecordStoreManagerDialog;
import org.neutron.app.ui.swing.ResizeDeviceDisplayDialog;
import org.neutron.app.ui.swing.SwingAboutDialog;
import org.neutron.app.ui.swing.EmulatorTheme;
import org.neutron.app.ui.swing.SwingDeviceComponent;
import org.neutron.app.ui.swing.SwingVirtualKeypadPanel;
import org.neutron.app.ui.swing.SwingDialogWindow;
import org.neutron.app.ui.swing.SwingDisplayComponent;
import org.neutron.app.ui.swing.SwingErrorMessageDialogPanel;
import org.neutron.app.ui.swing.SwingLogConsoleDialog;
import org.neutron.app.ui.swing.SwingVideoSettingsPanel;
import org.neutron.app.ui.swing.SwingProxySettingsPanel;
import org.neutron.app.ui.swing.SwingNetworkCapturePanel;
import org.neutron.app.ui.swing.SwingFrameRateDialog;
import org.neutron.app.ui.swing.SwingStatusBar;
import org.neutron.app.ui.swing.SwingPerfHUD;
import org.neutron.app.ui.swing.SwingNetworkOverlay;
import org.neutron.app.ui.swing.SwingLibraryExplorerDialog;
import org.neutron.app.ui.swing.SwingSystemInfoDialog;
import org.neutron.app.ui.swing.SwingDevicePlatformPanel;
import org.neutron.app.util.DeviceEntry;
import org.neutron.app.util.IOUtils;
import org.neutron.app.util.MidletURLReference;
import org.neutron.device.Device;
import org.neutron.device.DeviceDisplay;
import org.neutron.device.DeviceFactory;
import org.neutron.device.EmulatorContext;
import org.neutron.device.FontManager;
import org.neutron.device.InputMethod;
import org.neutron.device.impl.DeviceDisplayImpl;                                    
import org.neutron.device.impl.DeviceImpl;                                           
import org.neutron.device.impl.Rectangle; 
import org.neutron.device.impl.SoftButton;
import org.neutron.device.j2se.J2SEDevice;
import org.neutron.device.j2se.J2SEDeviceDisplay;
import org.neutron.device.j2se.J2SEFontManager;
import org.neutron.device.j2se.J2SEGraphicsSurface;
import org.neutron.device.j2se.J2SEInputMethod;
import org.neutron.log.Logger;
import org.neutron.log.QueueAppender;
import org.neutron.util.JadMidletEntry;

public class Main extends JFrame {

	private static final long serialVersionUID = 1L;

	protected Common common;

	private MIDletUrlPanel midletUrlPanel = null;

	private JFileChooser fileChooser = null;

	private JFileChooser captureFileChooser = null;

	private JFileChooser screenshotFileChooser = null;

	private JMenuItem menuOpenMIDletFile;

	private JMenuItem menuOpenMIDletURL;



	private JMenuItem menuStartCapture;

	private JMenuItem menuStopCapture;

	private JMenuItem menuScreenshot;

	private JCheckBoxMenuItem menuAirplaneMode;

	private JCheckBoxMenuItem menuLogConsole;

	private JCheckBoxMenuItem menuRecordStoreManager;

	private JCheckBoxMenuItem menuSleepMode;

	private JCheckBoxMenuItem menuHudOverlay;

	private JCheckBoxMenuItem menuNetworkOverlay;

	private ConfigChangeListener configChangeListener = new ConfigChangeListener() {
		public void onConfigChanged(String key, Object newValue) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					syncMenuStates();
				}
			});
		}
	};



	private static Main instance;

	private ActionListener menuSleepModeListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			boolean enabled = menuSleepMode.isSelected();
			Config.setSleepModeEnabled(enabled);
			org.neutron.app.util.SleepManager.setSleepEnabled(enabled);
			Common.setStatusBar(I18n.format("status.sleep_mode",
					I18n.get(enabled ? "common.enabled" : "common.disabled")));
		}
	};

	public static void updateSleepModeMenuState(final boolean active) {
		if (instance != null && instance.menuSleepMode != null) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					instance.menuSleepMode.setSelected(active);
				}
			});
		}
	}

	public void syncMenuStates() {
		if (menuAirplaneMode != null) {
			menuAirplaneMode.setSelected(Config.isAirplaneModeEnabled());
		}
		if (menuHudOverlay != null) {
			menuHudOverlay.setSelected(Config.isPerfHudEnabled());
		}
		if (menuNetworkOverlay != null) {
			menuNetworkOverlay.setSelected(Config.isNetworkOverlayEnabled());
		}
		if (menuSleepMode != null) {
			menuSleepMode.setSelected(Config.isSleepModeEnabled());
		}
		if (menuVirtualButtons != null) {
			boolean isFs = Config.isFullscreen();
			menuVirtualButtons.setEnabled(!isFs);
			menuVirtualButtons.setSelected(!isFs && Config.isVirtualButtonsEnabled());
		}
		if (menuShowMouseCoordinates != null) {
			menuShowMouseCoordinates.setSelected(Config.isShowMouseCoordinates());
		}
		if (menuFullscreen != null) {
			menuFullscreen.setSelected(Config.isFullscreen());
		}
		if (menuDualZoom != null) {
			menuDualZoom.setSelected(Config.isDualZoomEnabled());
		}
	}

	private JFrame scaledDisplayFrame;

	private DisplayRepaintListener updateDualZoomRepaintListener;

	private JMenu menuTheme;

	private JMenu menuFilter;

	private JCheckBoxMenuItem menuDualZoom;

	private SwingDeviceComponent devicePanel;

	private SwingLogConsoleDialog logConsoleDialog;

	private JDialog docsDialog;

	private RecordStoreManagerDialog recordStoreManagerDialog;

	private QueueAppender logQueueAppender;

	private DeviceEntry deviceEntry;

	private AnimatedGifEncoder encoder;

	private File currentCaptureFile;

	private SwingStatusBar statusBar = new SwingStatusBar();

	private SwingErrorMessageDialogPanel messageDialogPanel;

	private JCheckBoxMenuItem menuShowMouseCoordinates;

	private JCheckBoxMenuItem menuVirtualButtons;

	private SwingVirtualKeypadPanel virtualKeypadPanel;

	private JPanel emulatorContainer;

	private JCheckBoxMenuItem menuFullscreen;

	private JMenuBar menuBar;

	private JButton floatingMenuButton;

	private volatile long lastActivityTime = System.currentTimeMillis();

	private Timer menuTimer;

	private javax.swing.Timer statusBarHideTimer = null;

	private java.awt.event.AWTEventListener awtEventListener;

	private boolean awtListenerAttached = false;

	private java.util.Map<String, ImageIcon> menuIconCache = new java.util.HashMap<String, ImageIcon>();



	private JButton resizeButton = new JButton();

	private ResizeDeviceDisplayDialog resizeDeviceDisplayDialog = null;

	protected EmulatorContext emulatorContext = new EmulatorContext() {

		private InputMethod inputMethod = new J2SEInputMethod();

		private DeviceDisplay deviceDisplay = new J2SEDeviceDisplay(this);

		private FontManager fontManager = new J2SEFontManager();

		public DisplayComponent getDisplayComponent() {
			return devicePanel.getDisplayComponent();
		}

		public InputMethod getDeviceInputMethod() {
			return inputMethod;
		}

		public DeviceDisplay getDeviceDisplay() {
			return deviceDisplay;
		}

		public FontManager getDeviceFontManager() {
			return fontManager;
		}

		public InputStream getResourceAsStream(Class origClass, String name) {
            return MIDletBridge.getCurrentMIDlet().getClass().getResourceAsStream(name);
		}
		
		public boolean platformRequest(final String URL) {
			new Thread(new Runnable() {
				public void run() {
					boolean opened = false;
					try {
						if (java.awt.Desktop.isDesktopSupported()) {
							java.awt.Desktop desktop = java.awt.Desktop.getDesktop();
							if (desktop.isSupported(java.awt.Desktop.Action.BROWSE)) {
								desktop.browse(new java.net.URI(URL));
								opened = true;
							}
						}
					} catch (Exception e) {
						org.neutron.log.Logger.error("Failed to open URL in browser: " + URL, e);
					}

					if (!opened) {
						SwingUtilities.invokeLater(new Runnable() {
							public void run() {
								Message.info(I18n.format("dialog.midlet_platform_url", URL));
							}
						});
					} else {
						org.neutron.log.Logger.info("MIDlet requested and opened URL: " + URL);
					}
				}
			}).start();

			return false;
		}
	};

	public JFileChooser getFileChooser() {
		if (fileChooser == null) {
			ExtensionFileFilter fileFilter = new ExtensionFileFilter(I18n.get("dialog.load_jar.filter"));
			fileFilter.addExtension("jad");
			fileFilter.addExtension("jar");
			fileChooser = new JFileChooser();
			fileChooser.setFileFilter(fileFilter);
			fileChooser.setDialogTitle(I18n.get("dialog.load_jar.title"));
			fileChooser.setCurrentDirectory(new File(Config.getRecentDirectory("recentJadDirectory")));
		}
		return fileChooser;
	}

	private ActionListener menuOpenMIDletFileListener = new ActionListener() {
		public void actionPerformed(ActionEvent ev) {
			JFileChooser chooser = getFileChooser();
			chooser.updateUI();

			int returnVal = chooser.showOpenDialog(Main.this);
			if (returnVal == JFileChooser.APPROVE_OPTION) {
				Config.setRecentDirectory("recentJadDirectory", chooser.getCurrentDirectory().getAbsolutePath());
				String url = IOUtils.getCanonicalFileURL(chooser.getSelectedFile());
				Common.openMIDletUrlSafe(url, new Runnable() {
					public void run() {
						SwingUtilities.invokeLater(new Runnable() {
							public void run() {
								if (recordStoreManagerDialog != null) {
									recordStoreManagerDialog.refresh();
								}
							}
						});
					}
				});
			}
		}
	};

	private ActionListener menuOpenMIDletURLListener = new ActionListener() {
		public void actionPerformed(ActionEvent ev) {
			if (midletUrlPanel == null) {
				midletUrlPanel = new MIDletUrlPanel();
			}
			if (SwingDialogWindow.show(Main.this, I18n.get("dialog.midlet_url.title"), midletUrlPanel, true)) {
				Common.openMIDletUrlSafe(midletUrlPanel.getText(), new Runnable() {
					public void run() {
						SwingUtilities.invokeLater(new Runnable() {
							public void run() {
								if (recordStoreManagerDialog != null) {
									recordStoreManagerDialog.refresh();
								}
							}
						});
					}
				});
			}
		}
	};





	private ActionListener menuStartCaptureListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			if (captureFileChooser == null) {
				ExtensionFileFilter fileFilter = new ExtensionFileFilter(I18n.get("dialog.capture_gif.filter"));
				fileFilter.addExtension("gif");
				captureFileChooser = new JFileChooser();
				captureFileChooser.setFileFilter(fileFilter);
				captureFileChooser.setDialogTitle(I18n.get("dialog.capture_gif.title"));
				captureFileChooser.setCurrentDirectory(new File(Config.getRecentDirectory("recentCaptureDirectory")));
			} else {
				captureFileChooser.updateUI();
			}

			if (captureFileChooser.showSaveDialog(Main.this) == JFileChooser.APPROVE_OPTION) {
				Config.setRecentDirectory("recentCaptureDirectory", captureFileChooser.getCurrentDirectory()
						.getAbsolutePath());
				String name = captureFileChooser.getSelectedFile().getName();
				if (!name.toLowerCase().endsWith(".gif") && name.indexOf('.') == -1) {
					name = name + ".gif";
				}
				File captureFile = new File(captureFileChooser.getSelectedFile().getParentFile(), name);
				if (!allowOverride(captureFile)) {
					return;
				}

				encoder = new AnimatedGifEncoder();
				encoder.start(captureFile.getAbsolutePath());
				currentCaptureFile = captureFile;
				Common.setStatusBar(I18n.format("status.recording_started", captureFile.getName()));

				menuStartCapture.setEnabled(false);
				menuStopCapture.setEnabled(true);

				((SwingDisplayComponent) emulatorContext.getDisplayComponent())
						.addDisplayRepaintListener(new DisplayRepaintListener() {
					long start = 0;

					public void repaintInvoked(Object repaintObject) {
						synchronized (Main.this) {
							if (encoder != null) {
								if (start == 0) {
									start = System.currentTimeMillis();
								} else {
									long current = System.currentTimeMillis();
									encoder.setDelay((int) (current - start));
									start = current;
								}

								encoder.addFrame(((J2SEGraphicsSurface) repaintObject).getImage());
							}
						}
					}
				});
			}
		}

		private boolean allowOverride(File file) {
			if (file.exists()) {
				int answer = JOptionPane.showConfirmDialog(Main.this, I18n.format("dialog.override_file", file),
						I18n.get("common.question"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
				if (answer == 1 /* no */) {
					return false;
				}
			}

			return true;
		}
	};

	private ActionListener menuStopCaptureListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			menuStopCapture.setEnabled(false);

			String filename = "";
			synchronized (Main.this) {
				if (encoder != null) {
					encoder.finish();
					encoder = null;
					if (currentCaptureFile != null) {
						filename = currentCaptureFile.getName();
						currentCaptureFile = null;
					}
				}
			}
			if (!filename.isEmpty()) {
				Common.setStatusBar(I18n.format("status.recording_saved", filename));
			}

			menuStartCapture.setEnabled(true);
		}
	};

	private ActionListener menuScreenshotListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			SwingDisplayComponent displayComponent = (SwingDisplayComponent) emulatorContext.getDisplayComponent();
			J2SEGraphicsSurface graphicsSurface = displayComponent.getGraphicsSurface();
			if (graphicsSurface == null || graphicsSurface.getImage() == null) {
				JOptionPane.showMessageDialog(Main.this, I18n.get("error.screenshot.no_display"),
						I18n.get("error.screenshot.title"), JOptionPane.ERROR_MESSAGE);
				return;
			}

			if (screenshotFileChooser == null) {
				ExtensionFileFilter fileFilter = new ExtensionFileFilter(I18n.get("dialog.screenshot.filter"));
				fileFilter.addExtension("png");
				screenshotFileChooser = new JFileChooser();
				screenshotFileChooser.setFileFilter(fileFilter);
				screenshotFileChooser.setDialogTitle(I18n.get("dialog.screenshot.title"));
				screenshotFileChooser.setCurrentDirectory(new File(Config.getRecentDirectory("recentCaptureDirectory")));
			} else {
				screenshotFileChooser.updateUI();
			}

			java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss");
			String defaultName = "screenshot_" + sdf.format(new java.util.Date()) + ".png";
			screenshotFileChooser.setSelectedFile(new File(screenshotFileChooser.getCurrentDirectory(), defaultName));

			if (screenshotFileChooser.showSaveDialog(Main.this) == JFileChooser.APPROVE_OPTION) {
				Config.setRecentDirectory("recentCaptureDirectory", screenshotFileChooser.getCurrentDirectory().getAbsolutePath());
				File file = screenshotFileChooser.getSelectedFile();
				String name = file.getName();
				if (!name.toLowerCase().endsWith(".png") && name.indexOf('.') == -1) {
					file = new File(file.getParentFile(), name + ".png");
				}

				if (file.exists()) {
					int answer = JOptionPane.showConfirmDialog(Main.this, I18n.format("dialog.override_file", file),
							I18n.get("common.question"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
					if (answer != JOptionPane.YES_OPTION) {
						return;
					}
				}

				try {
					BufferedImage img = graphicsSurface.getImage();
					BufferedImage imgCopy;
					synchronized (graphicsSurface) {
						imgCopy = new BufferedImage(img.getWidth(), img.getHeight(), img.getType());
						java.awt.Graphics2D g = imgCopy.createGraphics();
						g.drawImage(img, 0, 0, null);
						g.dispose();
					}
					javax.imageio.ImageIO.write(imgCopy, "png", file);
					Common.setStatusBar(I18n.format("status.screenshot_saved", file.getName()));
				} catch (Exception ex) {
					Common.setStatusBar(I18n.get("status.screenshot_failed"));
					JOptionPane.showMessageDialog(Main.this, I18n.format("error.screenshot.save", ex.getMessage()),
							I18n.get("common.error"), JOptionPane.ERROR_MESSAGE);
				}
			}
		}
	};

	private ActionListener menuAirplaneModeListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			boolean airplaneMode = menuAirplaneMode.isSelected();
			boolean allowed = !airplaneMode;
			org.neutron.cldc.http.Connection.setAllowNetworkConnection(allowed);
			org.neutron.device.ui.NetworkActivityTracker.setNetworkAccessEnabled(allowed);
			Config.setAirplaneModeEnabled(airplaneMode);
			Common.setStatusBar(I18n.format("status.airplane_mode",
					I18n.get(airplaneMode ? "common.enabled" : "common.disabled")));
		}
	};

	private ActionListener menuRecordStoreManagerListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			if (recordStoreManagerDialog == null) {
				recordStoreManagerDialog = new RecordStoreManagerDialog(Main.this, common);
				recordStoreManagerDialog.addWindowListener(new WindowAdapter() {
					public void windowClosing(WindowEvent e) {
						menuRecordStoreManager.setState(false);
						Common.setStatusBar(I18n.format("status.record_store", I18n.get("common.closed")));
					}
				});
				recordStoreManagerDialog.pack();
				Rectangle window = Config.getWindow("recordStoreManager", new Rectangle(0, 0, 640, 320));
				recordStoreManagerDialog.setBounds(window.x, window.y, window.width, window.height);
			}
			boolean visible = !recordStoreManagerDialog.isVisible();
			recordStoreManagerDialog.setVisible(visible);
			menuRecordStoreManager.setState(visible);
			Common.setStatusBar(I18n.format("status.record_store",
					I18n.get(visible ? "common.opened" : "common.closed")));
		}
	};

	private ActionListener menuLogConsoleListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			if (logConsoleDialog == null) {
				logConsoleDialog = new SwingLogConsoleDialog(Main.this, Main.this.logQueueAppender);
				logConsoleDialog.addWindowListener(new WindowAdapter() {
					public void windowClosing(WindowEvent e) {
						menuLogConsole.setState(false);
						Common.setStatusBar(I18n.format("status.log_console", I18n.get("common.closed")));
					}
				});
				logConsoleDialog.pack();
				// To avoid NPE on MacOS setFocusableWindowState(false) have to be called after pack()
				logConsoleDialog.setFocusableWindowState(false);
				Rectangle window = Config.getWindow("logConsole", new Rectangle(0, 0, 640, 320));
				logConsoleDialog.setBounds(window.x, window.y, window.width, window.height);
			}
			boolean visible = !logConsoleDialog.isVisible();
			logConsoleDialog.setVisible(visible);
			menuLogConsole.setState(visible);
			Common.setStatusBar(I18n.format("status.log_console",
					I18n.get(visible ? "common.opened" : "common.closed")));
		}
	};

	private ActionListener menuAboutListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			Common.setStatusBar(I18n.get("status.about_opened"));
			SwingDialogWindow.show(Main.this, I18n.get("dialog.about.title"), new SwingAboutDialog(), false);
		}
	};

	private ActionListener menuSystemInfoListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			Common.setStatusBar(I18n.get("status.system_info_opened"));
			SwingDialogWindow.show(Main.this, I18n.get("dialog.system_info.title"), new SwingSystemInfoDialog(), false);
		}
	};

	private ActionListener menuDocsListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			Common.setStatusBar(I18n.get("status.docs_opened"));
			if (docsDialog == null) {
				docsDialog = new JDialog(Main.this, I18n.get("dialog.docs.title"), false);
				docsDialog.setIconImage(Main.this.getIconImage());
				rebuildDocsDialogContent();

				// Center relative to parent window
				Dimension frameSize = docsDialog.getSize();
				int x = Main.this.getLocation().x + ((Main.this.getWidth() - frameSize.width) / 2);
				int y = Main.this.getLocation().y + ((Main.this.getHeight() - frameSize.height) / 2);
				docsDialog.setLocation(Math.max(0, x), Math.max(0, y));
			}
			docsDialog.setVisible(true);
			docsDialog.toFront();
		}
	};

	private void rebuildDocsDialogContent() {
		if (docsDialog == null) {
			return;
		}
		docsDialog.setTitle(I18n.get("dialog.docs.title"));
		final org.neutron.app.ui.swing.SwingDocsDialog panel = new org.neutron.app.ui.swing.SwingDocsDialog();
		Container contentPane = docsDialog.getContentPane();
		contentPane.removeAll();
		contentPane.setLayout(new BorderLayout());
		contentPane.add(panel, BorderLayout.CENTER);

		javax.swing.JPanel actionPanel = new javax.swing.JPanel();
		actionPanel.add(panel.btOk);
		contentPane.add(actionPanel, BorderLayout.SOUTH);
		panel.btOk.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ev) {
				docsDialog.setVisible(false);
			}
		});
		docsDialog.pack();
	}

	private ActionListener menuExitListener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			synchronized (Main.this) {
				if (encoder != null) {
					encoder.finish();
					encoder = null;
				}
			}

			if (logConsoleDialog != null) {
				Config.setWindow("logConsole", new Rectangle(logConsoleDialog.getX(), logConsoleDialog.getY(),
						logConsoleDialog.getWidth(), logConsoleDialog.getHeight()), logConsoleDialog.isVisible());
			}
			if (recordStoreManagerDialog != null) {
				Config.setWindow("recordStoreManager", new Rectangle(recordStoreManagerDialog.getX(),
						recordStoreManagerDialog.getY(), recordStoreManagerDialog.getWidth(), recordStoreManagerDialog
								.getHeight()), recordStoreManagerDialog.isVisible());
			}
			if (scaledDisplayFrame != null) {
				Config.setWindow("scaledDisplay", new Rectangle(scaledDisplayFrame.getX(), scaledDisplayFrame.getY(),
						0, 0), false);
			}
			boolean isMaximized = (Main.this.getExtendedState() & (JFrame.MAXIMIZED_BOTH | JFrame.ICONIFIED)) != 0;
			boolean isFullscreen = Config.isFullscreen();
			javax.microedition.midlet.MIDlet current = MIDletBridge.getCurrentMIDlet();
			boolean isGameRunning = (current != null && !(current instanceof org.neutron.app.launcher.Launcher));

			if (!isGameRunning && !isMaximized && !isFullscreen && deviceEntry != null && devicePanel != null && devicePanel.getWidth() >= 64 && devicePanel.getHeight() >= 64) {
				Config.setDeviceEntryDisplaySize(deviceEntry, new Rectangle(0, 0, devicePanel.getWidth(), devicePanel.getHeight()));
			}
			Config.setWindow("main", new Rectangle(Main.this.getX(), Main.this.getY(), Main.this.getWidth(), Main.this
					.getHeight()), true);

			System.exit(0);
		}
	};

	public void setDualZoomVisible(boolean enabled) {
		final int scale = 2;
		if (enabled) {
			if (scaledDisplayFrame != null) {
				if (updateDualZoomRepaintListener != null && emulatorContext != null && emulatorContext.getDisplayComponent() != null) {
					((SwingDisplayComponent) emulatorContext.getDisplayComponent())
							.removeDisplayRepaintListener(updateDualZoomRepaintListener);
				}
				scaledDisplayFrame.dispose();
			}
			scaledDisplayFrame = new JFrame(getTitle() + " - DualZoom");
			scaledDisplayFrame.setContentPane(new JLabel(new ImageIcon()));
			updateDualZoomRepaintListener = new DisplayRepaintListener() {
				public void repaintInvoked(Object repaintObject) {
					updateScaledImage(scale, scaledDisplayFrame);
					scaledDisplayFrame.validate();
				}
			};
			scaledDisplayFrame.addWindowListener(new WindowAdapter() {
				public void windowClosing(WindowEvent event) {
					if (menuDualZoom != null) {
						menuDualZoom.setSelected(false);
					}
					setDualZoomVisible(false);
				}
			});
			scaledDisplayFrame.getContentPane().addMouseListener(new MouseListener() {
				private MouseListener receiver = (emulatorContext != null && emulatorContext.getDisplayComponent() != null)
						? ((SwingDisplayComponent) emulatorContext.getDisplayComponent()).getMouseListener() : null;

				public void mouseClicked(MouseEvent e) {
					if (receiver != null) receiver.mouseClicked(createAdaptedMouseEvent(e, scale));
				}

				public void mousePressed(MouseEvent e) {
					if (receiver != null) receiver.mousePressed(createAdaptedMouseEvent(e, scale));
				}

				public void mouseReleased(MouseEvent e) {
					if (receiver != null) receiver.mouseReleased(createAdaptedMouseEvent(e, scale));
				}

				public void mouseEntered(MouseEvent e) {
					if (receiver != null) receiver.mouseEntered(createAdaptedMouseEvent(e, scale));
				}

				public void mouseExited(MouseEvent e) {
					if (receiver != null) receiver.mouseExited(createAdaptedMouseEvent(e, scale));
				}
			});
			scaledDisplayFrame.getContentPane().addMouseMotionListener(new MouseMotionListener() {
				private MouseMotionListener receiver = (emulatorContext != null && emulatorContext.getDisplayComponent() != null)
						? ((SwingDisplayComponent) emulatorContext.getDisplayComponent()).getMouseMotionListener() : null;

				public void mouseDragged(MouseEvent e) {
					if (receiver != null) receiver.mouseDragged(createAdaptedMouseEvent(e, scale));
				}

				public void mouseMoved(MouseEvent e) {
					if (receiver != null) receiver.mouseMoved(createAdaptedMouseEvent(e, scale));
				}
			});
			scaledDisplayFrame.getContentPane().addMouseWheelListener(new MouseWheelListener() {
				private MouseWheelListener receiver = (emulatorContext != null && emulatorContext.getDisplayComponent() != null)
						? ((SwingDisplayComponent) emulatorContext.getDisplayComponent()).getMouseWheelListener() : null;

				public void mouseWheelMoved(MouseWheelEvent e) {
					if (receiver != null) receiver.mouseWheelMoved(createAdaptedMouseWheelEvent(e, scale));
				}
			});
			if (devicePanel != null) {
				scaledDisplayFrame.addKeyListener(devicePanel);
			}

			updateScaledImage(scale, scaledDisplayFrame);
			if (emulatorContext != null && emulatorContext.getDisplayComponent() != null) {
				((SwingDisplayComponent) emulatorContext.getDisplayComponent())
						.addDisplayRepaintListener(updateDualZoomRepaintListener);
			}
			scaledDisplayFrame.setIconImage(getIconImage());
			scaledDisplayFrame.setResizable(false);
			Point location = getLocation();
			Dimension size = getSize();
			Rectangle window = Config.getWindow("scaledDisplay", new Rectangle(location.x + size.width, location.y,
					0, 0));
			scaledDisplayFrame.setLocation(window.x, window.y);
			Config.setWindow("scaledDisplay", new Rectangle(scaledDisplayFrame.getX(), scaledDisplayFrame.getY(),
					0, 0), false);
			Config.setDualZoomEnabled(true);
			if (menuDualZoom != null) {
				menuDualZoom.setSelected(true);
			}
			scaledDisplayFrame.pack();
			scaledDisplayFrame.setVisible(true);
			Common.setStatusBar(I18n.format("status.dualzoom", I18n.get("common.enabled")));
		} else {
			if (updateDualZoomRepaintListener != null && emulatorContext != null && emulatorContext.getDisplayComponent() != null) {
				((SwingDisplayComponent) emulatorContext.getDisplayComponent())
						.removeDisplayRepaintListener(updateDualZoomRepaintListener);
			}
			if (scaledDisplayFrame != null) {
				scaledDisplayFrame.dispose();
				scaledDisplayFrame = null;
			}
			Config.setDualZoomEnabled(false);
			if (menuDualZoom != null) {
				menuDualZoom.setSelected(false);
			}
			Common.setStatusBar(I18n.format("status.dualzoom", I18n.get("common.disabled")));
		}
	}

	private MouseEvent createAdaptedMouseEvent(MouseEvent e, int scale) {
		return new MouseEvent(e.getComponent(), e.getID(), e.getWhen(), e.getModifiers(), e.getX() / scale, e
				.getY()
				/ scale, e.getClickCount(), e.isPopupTrigger(), e.getButton());
	}

	private MouseWheelEvent createAdaptedMouseWheelEvent(MouseWheelEvent e, int scale) {
		return new MouseWheelEvent(e.getComponent(), e.getID(), e.getWhen(), e.getModifiers(), e.getX() / scale, e
				.getY()
				/ scale, e.getClickCount(), e.isPopupTrigger(), e.getScrollType(), e.getScrollAmount(), e
				.getWheelRotation());
	}

	private void updateScaledImage(int scale, JFrame scaledLCDFrame) {
		if (emulatorContext == null || emulatorContext.getDisplayComponent() == null || scaledLCDFrame == null) {
			return;
		}
		SwingDisplayComponent sdc = (SwingDisplayComponent) emulatorContext.getDisplayComponent();
		J2SEGraphicsSurface graphicsSurface = sdc.getGraphicsSurface();
		if (graphicsSurface == null) {
			return;
		}
		
		BufferedImage img = graphicsSurface.getImage();
		if (img == null) {
			return;
		}
		int imgType = img.getType() == 0 ? BufferedImage.TYPE_INT_ARGB : img.getType();
		BufferedImage scaledImg = new BufferedImage(Math.max(1, img.getWidth() * scale), Math.max(1, img.getHeight() * scale), imgType);
		Graphics2D imgGraphics = scaledImg.createGraphics();
		imgGraphics.scale(scale, scale);
		imgGraphics.drawImage(img, 0, 0, null);
		imgGraphics.dispose();
		
		if (scaledLCDFrame.getContentPane() instanceof JLabel) {
			JLabel label = (JLabel) scaledLCDFrame.getContentPane();
			if (label.getIcon() instanceof ImageIcon) {
				((ImageIcon) label.getIcon()).setImage(scaledImg);
				label.repaint();
			}
		}
	}

	private StatusBarListener statusBarListener = new StatusBarListener() {
		public void statusBarChanged(final String text) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					statusBar.setText(text);
					if (Config.isFullscreen() && text != null && !text.trim().isEmpty()) {
						statusBar.setVisible(true);
						revalidate();
						repaint();
						if (statusBarHideTimer == null) {
							statusBarHideTimer = new javax.swing.Timer(5000, new ActionListener() {
								public void actionPerformed(ActionEvent e) {
									if (Config.isFullscreen()) {
										statusBar.setVisible(false);
										statusBar.clearTransientMessage();
										revalidate();
										repaint();
									}
								}
							});
							statusBarHideTimer.setRepeats(false);
						}
						statusBarHideTimer.restart();
					}
				}
			});
		}
	};

	private ResponseInterfaceListener responseInterfaceListener = new ResponseInterfaceListener() {
		public void stateChanged(final boolean state) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					menuOpenMIDletFile.setEnabled(state);
					menuOpenMIDletURL.setEnabled(state);
				}
			});
		}
	};

	private javax.swing.Timer resizeDebounceTimer = null;

	private ComponentListener componentListener = new ComponentAdapter() {
		public void componentResized(ComponentEvent e) {
			DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
			if (deviceDisplay != null && deviceDisplay.isResizable()) {
				boolean isMaximized = (getExtendedState() & (JFrame.MAXIMIZED_BOTH | JFrame.ICONIFIED)) != 0;
				boolean isFullscreen = Config.isFullscreen();
				javax.microedition.midlet.MIDlet current = MIDletBridge.getCurrentMIDlet();
				boolean isGameRunning = (current != null && !(current instanceof org.neutron.app.launcher.Launcher));

				if (!isGameRunning && !isMaximized && !isFullscreen) {
					int newW = devicePanel.getWidth();
					int newH = devicePanel.getHeight();
					if (newW >= 64 && newH >= 64 && (newW != deviceDisplay.getFullWidth() || newH != deviceDisplay.getFullHeight())) {
						setDeviceSize(deviceDisplay, newW, newH);
						devicePanel.revalidate();
						devicePanel.repaint();
						statusBarListener.statusBarChanged(I18n.format("status.new_size",
								String.valueOf(deviceDisplay.getFullWidth()),
								String.valueOf(deviceDisplay.getFullHeight())));
					}

					if (resizeDebounceTimer == null) {
						resizeDebounceTimer = new javax.swing.Timer(1500, new ActionListener() {
							public void actionPerformed(ActionEvent evt) {
								if (deviceEntry != null && devicePanel != null && devicePanel.getWidth() >= 64 && devicePanel.getHeight() >= 64) {
									Config.setDeviceEntryDisplaySize(deviceEntry, new Rectangle(0, 0, devicePanel.getWidth(), devicePanel.getHeight()));
								}
								statusBarListener.statusBarChanged("");
							}
						});
						resizeDebounceTimer.setRepeats(false);
					}
					resizeDebounceTimer.restart();
				} else {
					devicePanel.revalidate();
					devicePanel.repaint();
					if (devicePanel.getWidth() != deviceDisplay.getFullWidth() || devicePanel.getHeight() != deviceDisplay.getFullHeight()) {
						statusBarListener.statusBarChanged(I18n.format("status.window_size",
								String.valueOf(devicePanel.getWidth()),
								String.valueOf(devicePanel.getHeight()),
								String.valueOf(deviceDisplay.getFullWidth()),
								String.valueOf(deviceDisplay.getFullHeight())));
					} else {
						statusBarListener.statusBarChanged("");
					}
				}
			}
		}
	};

	private WindowAdapter windowListener = new WindowAdapter() {
		public void windowClosing(WindowEvent ev) {
			menuExitListener.actionPerformed(null);
		}

		public void windowIconified(WindowEvent ev) {
			if (Config.isSleepModeEnabled()) {
				org.neutron.app.util.SleepManager.onWindowIconified();
			} else {
				MIDletAccess ma = MIDletBridge.getMIDletAccess(MIDletBridge.getCurrentMIDlet());
				if (ma != null) {
					ma.pauseApp();
				}
			}
		}

		public void windowDeiconified(WindowEvent ev) {
			if (!Config.isSleepModeEnabled()) {
				try {
					MIDletAccess ma = MIDletBridge.getMIDletAccess(MIDletBridge.getCurrentMIDlet());
					if (ma != null) {
						ma.startApp();
					}
				} catch (MIDletStateChangeException ex) {
					Logger.error("Failed to startApp() on window focus", ex);
				}
			}
		}

		public void windowGainedFocus(WindowEvent ev) {
			org.neutron.app.util.SleepManager.notifyActivity();
		}
	};


	private void switchLanguageLive(String languageCode, String displayName) {
		Config.setLanguage(languageCode);
		I18n.init(languageCode);
		javax.swing.JComponent.setDefaultLocale(I18n.getCurrentLocale());
		fileChooser = null;
		captureFileChooser = null;
		screenshotFileChooser = null;
		midletUrlPanel = null;
		resizeDeviceDisplayDialog = null;
		setTitle(I18n.get("app.title"));
		if (docsDialog != null) {
			if (docsDialog.isVisible()) {
				rebuildDocsDialogContent();
			} else {
				docsDialog.dispose();
				docsDialog = null;
			}
		}
		if (recordStoreManagerDialog != null) {
			if (recordStoreManagerDialog.isVisible()) {
				recordStoreManagerDialog.updateLocalization();
			} else {
				recordStoreManagerDialog.dispose();
				recordStoreManagerDialog = null;
			}
		}
		if (logConsoleDialog != null) {
			logConsoleDialog.updateLocalization();
		}
		if (virtualKeypadPanel != null) {
			virtualKeypadPanel.updateLocalization();
		}
		if (floatingMenuButton != null) {
			floatingMenuButton.setToolTipText(I18n.get("fullscreen.show_menu_bar"));
		}
		if (statusBar != null) {
			statusBar.refreshLocalization();
		}
		resizeButton.setText(I18n.get("resize.button"));
		if (statusBar != null) {
			statusBar.revalidate();
			statusBar.repaint();
		}
		populateMenuBar();
		syncMenuStates();
		Common.setStatusBar(I18n.format("status.language", displayName));
	}

	private void populateMenuBar() {
		boolean midletOpenEnabled = (menuOpenMIDletFile == null) || menuOpenMIDletFile.isEnabled();
		boolean capturing = (encoder != null);
		boolean rsmVisible = (recordStoreManagerDialog != null && recordStoreManagerDialog.isVisible());
		boolean logVisible = (logConsoleDialog != null && logConsoleDialog.isVisible());
		menuBar.removeAll();

		JMenu menuFile = new JMenu(I18n.get("menu.run"));

		menuOpenMIDletFile = new JMenuItem("Run JAR File");
		menuOpenMIDletFile.addActionListener(menuOpenMIDletFileListener);
		menuFile.add(menuOpenMIDletFile);

		menuOpenMIDletURL = new JMenuItem("Run from URL");
		menuOpenMIDletURL.addActionListener(menuOpenMIDletURLListener);
		menuFile.add(menuOpenMIDletURL);

		final JMenu menuConnectedDirs = new JMenu(I18n.get("menu.run.connected_dirs"));
		menuConnectedDirs.addMenuListener(new javax.swing.event.MenuListener() {
			public void menuSelected(javax.swing.event.MenuEvent e) {
				menuConnectedDirs.removeAll();

				JMenuItem explorerItem = new JMenuItem(I18n.get("menu.run.library_explorer"));
				explorerItem.addActionListener(new ActionListener() {
					public void actionPerformed(ActionEvent ev) {
						Common.setStatusBar(I18n.get("status.library_explorer_opened"));
						SwingLibraryExplorerDialog dialog = new SwingLibraryExplorerDialog(Main.this);
						dialog.setVisible(true);
					}
				});
				menuConnectedDirs.add(explorerItem);

				JMenuItem connectItem = new JMenuItem(I18n.get("menu.run.connect_dir"));
				connectItem.addActionListener(new ActionListener() {
					public void actionPerformed(ActionEvent ev) {
						JFileChooser chooser = new JFileChooser();
						chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
						chooser.setDialogTitle(I18n.get("dialog.connect_dir.title"));
						String lastDir = Config.getRecentDirectory("recentLibraryDirectory");
						if (lastDir != null && !lastDir.isEmpty()) {
							chooser.setCurrentDirectory(new File(lastDir));
						}
						if (chooser.showOpenDialog(Main.this) == JFileChooser.APPROVE_OPTION) {
							File dir = chooser.getSelectedFile();
							Config.setRecentDirectory("recentLibraryDirectory", dir.getParent());
							Config.addConnectedDirectory(dir.getAbsolutePath());
							Common.setStatusBar(I18n.format("status.connected_dir", dir.getName()));
						}
					}
				});
				menuConnectedDirs.add(connectItem);

				java.util.List dirs = Config.getConnectedDirectories();
				if (!dirs.isEmpty()) {
					menuConnectedDirs.addSeparator();
					for (int i = 0; i < dirs.size(); i++) {
						final String dirPath = (String) dirs.get(i);
						File dir = new File(dirPath);
						String dirName = dir.getName();
						if (dirName.isEmpty()) {
							dirName = dirPath;
						}
						final JMenu dirMenu = new JMenu(dirName);
						dirMenu.setToolTipText(dirPath);
						dirMenu.add(new JMenuItem(I18n.get("common.loading")));

						dirMenu.addMenuListener(new javax.swing.event.MenuListener() {
							public void menuSelected(javax.swing.event.MenuEvent ev2) {
								dirMenu.removeAll();
								java.util.List games = getCachedOrScannedGames(dirPath);
								if (games.isEmpty()) {
									JMenuItem noneItem = new JMenuItem(I18n.get("menu.run.no_jars"));
									noneItem.setEnabled(false);
									dirMenu.add(noneItem);
								} else {
									for (int j = 0; j < games.size(); j++) {
										final SwingLibraryExplorerDialog.GameInfo game = (SwingLibraryExplorerDialog.GameInfo) games.get(j);
										JMenuItem gameItem = new JMenuItem(game.name);
										if (game.iconCachePath != null) {
											ImageIcon cachedIcon = menuIconCache.get(game.iconCachePath);
											if (cachedIcon == null) {
												File iconFile = new File(game.iconCachePath);
												if (iconFile.exists()) {
													try {
														ImageIcon icon = new ImageIcon(iconFile.getAbsolutePath());
														if (icon.getIconWidth() != 16 || icon.getIconHeight() != 16) {
															Image img = icon.getImage();
															Image scaled = img.getScaledInstance(16, 16, Image.SCALE_SMOOTH);
															cachedIcon = new ImageIcon(scaled);
														} else {
															cachedIcon = icon;
														}
														menuIconCache.put(game.iconCachePath, cachedIcon);
													} catch (Exception ex) {
														// ignore icon load errors
													}
												}
											}
											if (cachedIcon != null) {
												gameItem.setIcon(cachedIcon);
											}
										}
										gameItem.addActionListener(new ActionListener() {
											public void actionPerformed(ActionEvent ev3) {
												String url = IOUtils.getCanonicalFileURL(new File(game.jarPath));
												Common.openMIDletUrlSafe(url, null);
											}
										});
										dirMenu.add(gameItem);
									}
								}
							}
							public void menuDeselected(javax.swing.event.MenuEvent ev2) {}
							public void menuCanceled(javax.swing.event.MenuEvent ev2) {}
						});
						menuConnectedDirs.add(dirMenu);
					}
				}
			}
			public void menuDeselected(javax.swing.event.MenuEvent e) {}
			public void menuCanceled(javax.swing.event.MenuEvent e) {}
		});
		menuFile.add(menuConnectedDirs);
		menuFile.addSeparator();

		JMRUMenu urlsMRU = new JMRUMenu(I18n.get("menu.run.installed_games"));
		urlsMRU.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent event) {
				if (event instanceof JMRUMenu.MRUActionEvent) {
					Common.openMIDletUrlSafe(((MidletURLReference) ((JMRUMenu.MRUActionEvent) event).getSourceMRU())
							.getUrl(), new Runnable() {
						public void run() {
							SwingUtilities.invokeLater(new Runnable() {
								public void run() {
									if (recordStoreManagerDialog != null) {
										recordStoreManagerDialog.refresh();
									}
								}
							});
						}
					});
				}
			}
		});

		Config.getUrlsMRU().setListener(urlsMRU);
		menuFile.add(urlsMRU);



		menuFile.addSeparator();

		JMenuItem menuOpenRootDirectory = new JMenuItem(I18n.get("menu.run.open_root"));
		menuOpenRootDirectory.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				try {
					if (java.awt.Desktop.isDesktopSupported()) {
						java.awt.Desktop.getDesktop().open(Config.getConfigPath());
						Common.setStatusBar(I18n.get("status.opened_root"));
					} else {
						JOptionPane.showMessageDialog(Main.this, I18n.get("error.desktop_unsupported"),
								I18n.get("common.error"), JOptionPane.ERROR_MESSAGE);
					}
				} catch (Exception ex) {
					JOptionPane.showMessageDialog(Main.this, I18n.format("error.open_directory", ex.getMessage()),
							I18n.get("common.error"), JOptionPane.ERROR_MESSAGE);
				}
			}
		});
		menuFile.add(menuOpenRootDirectory);

		JMenu menuSnapshot = new JMenu(I18n.get("menu.run.snapshot"));
		JMenuItem menuBackup = new JMenuItem(I18n.get("menu.run.snapshot.backup"));
		menuBackup.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				org.neutron.app.util.SnapshotManager.backup(Main.this);
			}
		});
		menuSnapshot.add(menuBackup);

		JMenuItem menuRestore = new JMenuItem(I18n.get("menu.run.snapshot.restore"));
		menuRestore.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				org.neutron.app.util.SnapshotManager.restore(Main.this);
			}
		});
		menuSnapshot.add(menuRestore);
		menuFile.add(menuSnapshot);

		menuScreenshot = new JMenuItem(I18n.get("menu.run.screenshot"));
		menuScreenshot.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, ActionEvent.CTRL_MASK));
		menuScreenshot.addActionListener(menuScreenshotListener);
		menuFile.add(menuScreenshot);

		menuStartCapture = new JMenuItem(I18n.get("menu.run.start_recording"));
		menuStartCapture.addActionListener(menuStartCaptureListener);
		menuFile.add(menuStartCapture);

		menuStopCapture = new JMenuItem(I18n.get("menu.run.stop_recording"));
		menuStopCapture.setEnabled(false);
		menuStopCapture.addActionListener(menuStopCaptureListener);
		menuFile.add(menuStopCapture);

		menuFile.addSeparator();

		JMenuItem menuItem = new JMenuItem(I18n.get("menu.run.exit"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, ActionEvent.CTRL_MASK));
		menuItem.addActionListener(menuExitListener);
		menuFile.add(menuItem);

		JMenu menuOptions = new JMenu(I18n.get("menu.config"));

		menuDualZoom = new JCheckBoxMenuItem(I18n.get("menu.config.dualzoom"));
		menuDualZoom.setState(Config.isDualZoomEnabled());
		menuDualZoom.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setDualZoomVisible(menuDualZoom.isSelected());
			}
		});
		menuOptions.add(menuDualZoom);

		menuRecordStoreManager = new JCheckBoxMenuItem(I18n.get("menu.config.record_store"));
		menuRecordStoreManager.setState(false);
		menuRecordStoreManager.addActionListener(menuRecordStoreManagerListener);
		menuOptions.add(menuRecordStoreManager);

		menuLogConsole = new JCheckBoxMenuItem(I18n.get("menu.config.log_console"));
		menuLogConsole.setState(false);
		menuLogConsole.addActionListener(menuLogConsoleListener);
		menuOptions.add(menuLogConsole);

		menuSleepMode = new JCheckBoxMenuItem(I18n.get("menu.config.sleep_mode"));
		menuSleepMode.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, ActionEvent.CTRL_MASK));
		menuSleepMode.setState(Config.isSleepModeEnabled());
		menuSleepMode.addActionListener(menuSleepModeListener);
		menuOptions.add(menuSleepMode);

		if (isFlatLafAvailable()) {
			menuTheme = new JMenu(I18n.get("menu.config.theme"));
			ButtonGroup themeGroup = new ButtonGroup();
			String currentThemeStr = Config.getTheme();
			EmulatorTheme activeTheme = EmulatorTheme.fromString(currentThemeStr);
			for (final EmulatorTheme theme : EmulatorTheme.values()) {
				final String themeName = theme.getDisplayName();
				JRadioButtonMenuItem themeItem = new JRadioButtonMenuItem(themeName, theme == activeTheme);
				themeItem.addActionListener(new ActionListener() {
					public void actionPerformed(ActionEvent e) {
						Config.setTheme(themeName);
						applyTheme(themeName, devicePanel);
						Common.setStatusBar(I18n.format("status.theme", themeName));
					}
				});
				themeGroup.add(themeItem);
				menuTheme.add(themeItem);
			}
			menuOptions.add(menuTheme);
		}


		menuFilter = new JMenu(I18n.get("menu.config.filter"));
		ButtonGroup filterGroup = new ButtonGroup();
		String[] filters = {
			"Nearest Neighbor", "Bilinear", "CRT Scanlines", "LCD Grid", "xBRZ 2x", "xBRZ 4x"
		};
		String[] filterKeys = {
			"filter.nearest", "filter.bilinear", "filter.crt", "filter.lcd", "filter.xbrz2x", "filter.xbrz4x"
		};
		String currentFilter = Config.getGraphicsFilter();
		for (int i = 0; i < filters.length; i++) {
			final String filterName = filters[i];
			final String filterLabel = I18n.get(filterKeys[i]);
			JRadioButtonMenuItem filterItem = new JRadioButtonMenuItem(filterLabel,
					filterName.equalsIgnoreCase(currentFilter));
			filterItem.setActionCommand(filterName);
			filterItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Config.setGraphicsFilter(filterName);
					if (devicePanel != null) {
						SwingDisplayComponent sdc = (SwingDisplayComponent) devicePanel.getDisplayComponent();
						if (sdc != null) {
							sdc.repaint();
						}
					}
					Common.setStatusBar(I18n.format("status.filter", filterLabel));
				}
			});
			filterGroup.add(filterItem);
			menuFilter.add(filterItem);
		}
		menuOptions.add(menuFilter);

		JMenuItem itemVideoSettings = new JMenuItem(I18n.get("menu.config.video_settings"));
		itemVideoSettings.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingVideoSettingsPanel panel = new SwingVideoSettingsPanel(devicePanel);
				if (SwingDialogWindow.show(Main.this, I18n.get("dialog.video_settings.title"), panel, true)) {
					Common.setStatusBar(I18n.get("status.video_updated"));
				} else {
					panel.revertSettings();
				}
			}
		});
		menuOptions.add(itemVideoSettings);

		JMenu menuMemoryLimit = new JMenu(I18n.get("menu.config.memory_limit"));
		ButtonGroup memoryGroup = new ButtonGroup();
		int[] memoryLimits = {0, 32, 64, 128, 256, 512};
		String[] memoryLabels = {I18n.get("common.unlimited"), "32 MB", "64 MB", "128 MB", "256 MB", "512 MB"};
		int currentLimit = Config.getMemoryLimit();
		for (int i = 0; i < memoryLimits.length; i++) {
			final int limitVal = memoryLimits[i];
			final String label = memoryLabels[i];
			JRadioButtonMenuItem limitItem = new JRadioButtonMenuItem(label, currentLimit == limitVal);
			limitItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Config.setMemoryLimit(limitVal);
					Common.setStatusBar(I18n.format("status.memory_limit", label));
				}
			});
			memoryGroup.add(limitItem);
			menuMemoryLimit.add(limitItem);
		}
		menuOptions.add(menuMemoryLimit);

		menuOptions.addSeparator();
		menuShowMouseCoordinates = new JCheckBoxMenuItem(I18n.get("menu.config.mouse_coords"));
		menuShowMouseCoordinates.setState(Config.isShowMouseCoordinates());
		menuShowMouseCoordinates.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent event) {
				boolean enabled = menuShowMouseCoordinates.isSelected();
				Config.setShowMouseCoordinates(enabled);
				devicePanel.switchShowMouseCoordinates();
			}
		});
		menuOptions.add(menuShowMouseCoordinates);

		menuVirtualButtons = new JCheckBoxMenuItem(I18n.get("menu.config.virtual_buttons"));
		menuVirtualButtons.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, ActionEvent.CTRL_MASK));
		boolean isFs = Config.isFullscreen();
		menuVirtualButtons.setEnabled(!isFs);
		menuVirtualButtons.setSelected(!isFs && Config.isVirtualButtonsEnabled());
		menuVirtualButtons.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (Config.isFullscreen()) {
					menuVirtualButtons.setSelected(false);
					return;
				}
				boolean enabled = menuVirtualButtons.isSelected();
				Config.setVirtualButtonsEnabled(enabled);
				setVirtualButtonsVisible(enabled);
				Common.setStatusBar(I18n.format("status.virtual_buttons",
						I18n.get(enabled ? "common.enabled" : "common.disabled")));
			}
		});
		menuOptions.add(menuVirtualButtons);

		JMenu menuControls = new JMenu(I18n.get("menu.controls"));
		menuFullscreen = new JCheckBoxMenuItem(I18n.get("menu.controls.fullscreen"));
		menuFullscreen.setState(Config.isFullscreen());
		menuFullscreen.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				boolean enabled = menuFullscreen.isSelected();
				Config.setFullscreen(enabled);
				setFullscreenMode(enabled);
				Common.setStatusBar(I18n.format("status.fullscreen",
						I18n.get(enabled ? "common.enabled" : "common.disabled")));
			}
		});
		menuControls.add(menuFullscreen);

		JMenuItem menuProxySettings = new JMenuItem(I18n.get("menu.controls.proxy"));
		menuProxySettings.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingProxySettingsPanel panel = new SwingProxySettingsPanel();
				if (SwingDialogWindow.show(Main.this, I18n.get("dialog.proxy_settings.title"), panel, true)) {
					Common.setStatusBar(I18n.get("status.proxy_updated"));
				}
			}
		});
		menuControls.add(menuProxySettings);

		menuAirplaneMode = new JCheckBoxMenuItem(I18n.get("menu.controls.airplane"));
		menuAirplaneMode.setSelected(Config.isAirplaneModeEnabled());
		menuAirplaneMode.addActionListener(menuAirplaneModeListener);
		menuControls.add(menuAirplaneMode);

		final JMenu menuFrameRate = new JMenu(I18n.get("menu.controls.fps"));
		final ButtonGroup fpsGroup = new ButtonGroup();
		final int[] fpsValues = { -1, 60, 30, 15 };
		final String[] fpsLabels = { I18n.get("common.unlimited"), "60 FPS", "30 FPS", "15 FPS" };
		final JRadioButtonMenuItem[] fpsItems = new JRadioButtonMenuItem[fpsValues.length];

		for (int i = 0; i < fpsValues.length; i++) {
			final int fpsVal = fpsValues[i];
			final String label = fpsLabels[i];
			fpsItems[i] = new JRadioButtonMenuItem(label);
			fpsItems[i].addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Config.setMaxFps(fpsVal);
					org.neutron.device.ui.EventDispatcher.maxFps = fpsVal;
					Common.setStatusBar(I18n.format("status.fps_limit", label));
				}
			});
			fpsGroup.add(fpsItems[i]);
			menuFrameRate.add(fpsItems[i]);
		}
		menuFrameRate.addSeparator();
		final JRadioButtonMenuItem configureFpsItem = new JRadioButtonMenuItem(I18n.get("menu.controls.fps.custom"));
		configureFpsItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingFrameRateDialog dialog = new SwingFrameRateDialog(Main.this);
				dialog.setVisible(true);
			}
		});
		fpsGroup.add(configureFpsItem);
		menuFrameRate.add(configureFpsItem);

		menuFrameRate.addMenuListener(new MenuListener() {
			public void menuSelected(MenuEvent e) {
				int curFps = Config.getMaxFps();
				boolean matched = false;
				for (int i = 0; i < fpsValues.length; i++) {
					if (curFps == fpsValues[i]) {
						fpsItems[i].setSelected(true);
						matched = true;
						break;
					}
				}
				if (!matched) {
					configureFpsItem.setText(curFps <= 0
							? I18n.get("menu.controls.fps.custom")
							: I18n.format("menu.controls.fps.custom_value", curFps));
					configureFpsItem.setSelected(true);
				} else {
					configureFpsItem.setText(I18n.get("menu.controls.fps.custom"));
				}
			}
			public void menuDeselected(MenuEvent e) {}
			public void menuCanceled(MenuEvent e) {}
		});
		menuControls.add(menuFrameRate);

		final JMenu menuEmulationSpeed = new JMenu(I18n.get("menu.controls.speed"));
		final ButtonGroup speedGroup = new ButtonGroup();
		final double[] mainSpeeds = { 0.50, 1.00, 1.50, 2.00, 3.00 };
		final JRadioButtonMenuItem[] speedItems = new JRadioButtonMenuItem[mainSpeeds.length];

		for (int i = 0; i < mainSpeeds.length; i++) {
			final double speedVal = mainSpeeds[i];
			final String label = String.format(java.util.Locale.US, "%.2fx", speedVal);
			speedItems[i] = new JRadioButtonMenuItem(label);
			speedItems[i].addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Config.setSpeedMultiplier(speedVal);
					Common.setStatusBar(I18n.format("status.emulation_speed", label));
				}
			});
			speedGroup.add(speedItems[i]);
			menuEmulationSpeed.add(speedItems[i]);
		}

		menuEmulationSpeed.addMenuListener(new MenuListener() {
			public void menuSelected(MenuEvent e) {
				double curSpeed = Config.getSpeedMultiplier();
				for (int i = 0; i < mainSpeeds.length; i++) {
					if (Math.abs(curSpeed - mainSpeeds[i]) < 0.001) {
						speedItems[i].setSelected(true);
						break;
					}
				}
			}
			public void menuDeselected(MenuEvent e) {}
			public void menuCanceled(MenuEvent e) {}
		});
		menuControls.add(menuEmulationSpeed);

		JMenuItem menuNetworkCapture = new JMenuItem(I18n.get("menu.controls.network_capture"));
		menuNetworkCapture.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingNetworkCapturePanel panel = new SwingNetworkCapturePanel();
				SwingDialogWindow.show(Main.this, I18n.get("dialog.network_capture.title"), panel, true);
				panel.dispose();
			}
		});
		menuControls.add(menuNetworkCapture);

		menuHudOverlay = new JCheckBoxMenuItem(I18n.get("menu.controls.stats_overlay"), Config.isPerfHudEnabled());
		menuHudOverlay.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				boolean enabled = menuHudOverlay.isSelected();
				Config.setPerfHudEnabled(enabled);
				SwingPerfHUD.setEnabled(enabled);
				if (devicePanel != null && devicePanel.getDisplayComponent() != null) {
					((SwingDisplayComponent) devicePanel.getDisplayComponent()).repaint();
				}
				Common.setStatusBar(I18n.format("status.stats_overlay",
						I18n.get(enabled ? "common.enabled" : "common.disabled")));
			}
		});
		menuControls.add(menuHudOverlay);

		menuNetworkOverlay = new JCheckBoxMenuItem(I18n.get("menu.controls.network_overlay"), Config.isNetworkOverlayEnabled());
		menuNetworkOverlay.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				boolean enabled = menuNetworkOverlay.isSelected();
				Config.setNetworkOverlayEnabled(enabled);
				SwingNetworkOverlay.setEnabled(enabled);
				org.neutron.device.ui.NetworkActivityTracker.setPingEnabled(enabled);
				if (devicePanel != null && devicePanel.getDisplayComponent() != null) {
					((SwingDisplayComponent) devicePanel.getDisplayComponent()).repaint();
				}
				Common.setStatusBar(I18n.format("status.network_overlay",
						I18n.get(enabled ? "common.enabled" : "common.disabled")));
			}
		});
		menuControls.add(menuNetworkOverlay);

		JMenu menuMisc = new JMenu(I18n.get("menu.misc"));
		JMenuItem menuDevicePlatform = new JMenuItem(I18n.get("menu.misc.device_platform"));
		menuDevicePlatform.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Common.setStatusBar(I18n.get("status.device_platform_opened"));
				SwingDevicePlatformPanel panel = new SwingDevicePlatformPanel();
				if (SwingDialogWindow.show(Main.this, I18n.get("dialog.device_platform.title"), panel, true)) {
					Common.setStatusBar(I18n.format("status.device_platform_updated", Config.getDevicePlatform()));
				}
			}
		});
		menuMisc.add(menuDevicePlatform);

		JMenuItem menuAbout = new JMenuItem(I18n.get("menu.misc.about"));
		menuAbout.addActionListener(menuAboutListener);
		menuMisc.add(menuAbout);

		JMenuItem menuSystemInfo = new JMenuItem(I18n.get("menu.misc.system"));
		menuSystemInfo.addActionListener(menuSystemInfoListener);
		menuMisc.add(menuSystemInfo);

		JMenu menuLanguage = new JMenu(I18n.get("menu.misc.language"));
		ButtonGroup languageGroup = new ButtonGroup();
		String currentLang = Config.getLanguage();
		final String systemLabel = I18n.get("menu.misc.language.system");
		JRadioButtonMenuItem systemLangItem = new JRadioButtonMenuItem(
				systemLabel, I18n.SYSTEM_LANGUAGE.equalsIgnoreCase(currentLang));
		systemLangItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchLanguageLive(I18n.SYSTEM_LANGUAGE, systemLabel);
			}
		});
		languageGroup.add(systemLangItem);
		menuLanguage.add(systemLangItem);
		menuLanguage.addSeparator();
		for (final I18n.LanguageOption option : I18n.getSupportedLanguages()) {
			JRadioButtonMenuItem langItem = new JRadioButtonMenuItem(
					option.getDisplayName(), option.getCode().equalsIgnoreCase(currentLang));
			langItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					switchLanguageLive(option.getCode(), option.getDisplayName());
				}
			});
			languageGroup.add(langItem);
			menuLanguage.add(langItem);
		}
		menuMisc.add(menuLanguage);

		JMenuItem menuDocs = new JMenuItem(I18n.get("menu.misc.docs"));
		menuDocs.addActionListener(menuDocsListener);
		menuMisc.add(menuDocs);


		menuBar.add(menuFile);
		menuBar.add(menuOptions);
		menuBar.add(menuControls);
		menuBar.add(menuMisc);

		menuOpenMIDletFile.setEnabled(midletOpenEnabled);
		menuOpenMIDletURL.setEnabled(midletOpenEnabled);
		menuStartCapture.setEnabled(!capturing);
		menuStopCapture.setEnabled(capturing);
		menuRecordStoreManager.setState(rsmVisible);
		menuLogConsole.setState(logVisible);

		menuBar.revalidate();
		menuBar.repaint();
	}

	public Main() {
		this(null);
	}

	public Main(DeviceEntry defaultDevice) {
		instance = this;

		Config.loadConfig(defaultDevice, emulatorContext);
		I18n.init(Config.getLanguage());
		javax.swing.JComponent.setDefaultLocale(I18n.getCurrentLocale());
		Config.addConfigChangeListener(configChangeListener);

		this.logQueueAppender = new QueueAppender(1024);
		Logger.addAppender(logQueueAppender);

		menuBar = new JMenuBar();
		resizeButton.setText(I18n.get("resize.button"));
		populateMenuBar();
		setJMenuBar(menuBar);


		setTitle(I18n.get("app.title"));
		getRootPane().putClientProperty("flatlaf.menuBarEmbedded", Boolean.FALSE);

		this.setIconImage(Toolkit.getDefaultToolkit().getImage(Main.class.getResource("/org/neutron/icon.png")));

		addWindowListener(windowListener);
		addWindowFocusListener(windowListener);


		org.neutron.cldc.http.Connection.setAllowNetworkConnection(Config.isNetworkAccessEnabled());
		org.neutron.device.ui.NetworkActivityTracker.setNetworkAccessEnabled(Config.isNetworkAccessEnabled());
		org.neutron.device.ui.EventDispatcher.maxFps = Config.getMaxFps();
		Logger.setLocationEnabled(Config.isLogConsoleLocationEnabled());
		org.neutron.app.ui.swing.SwingPerfHUD.setEnabled(Config.isPerfHudEnabled());
		org.neutron.app.ui.swing.SwingNetworkOverlay.setEnabled(Config.isNetworkOverlayEnabled());
		org.neutron.device.ui.NetworkCapture.setEnabled(Config.isNetworkCaptureEnabled());
		syncMenuStates();

		boolean sleepEnabled = Config.isSleepModeEnabled();
		menuSleepMode.setState(sleepEnabled);
		org.neutron.app.util.SleepManager.setSleepEnabled(sleepEnabled);

		Rectangle window = Config.getWindow("main", new Rectangle(0, 0, 160, 120));
		this.setLocation(window.x, window.y);

		getContentPane().add(createContents(getContentPane()), "Center");

		this.common = new Common(emulatorContext);
		this.common.setStatusBarListener(statusBarListener);
		this.common.setResponseInterfaceListener(responseInterfaceListener);
		this.common.setGameStateListener(new GameStateListener() {
			public void gameStateChanged(final boolean gameRunning) {
				SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						org.neutron.app.ui.swing.SwingSleepUI.resetSleepState();
						Device device = DeviceFactory.getDevice();
						DeviceDisplayImpl deviceDisplay = (device != null) ? (DeviceDisplayImpl) device.getDeviceDisplay() : null;
						if (gameRunning) {
							org.neutron.app.ui.swing.SwingLoadingUI.onGameStarted();
						} else {
							org.neutron.app.ui.swing.SwingLoadingUI.dismiss();
							if (devicePanel != null && devicePanel.getDisplayComponent() != null) {
								((SwingDisplayComponent) devicePanel.getDisplayComponent()).init();
							}
							if (deviceDisplay != null) {
								deviceDisplay.resetCanvas();
							}
						}
						updateResizeButtonVisibility();
						if (statusBar != null) {
							statusBar.setGameRunning(gameRunning);
						}
						if (deviceDisplay != null) {
							deviceDisplay.repaint(0, 0, deviceDisplay.getFullWidth(), deviceDisplay.getFullHeight());
						}
						if (devicePanel != null) {
							devicePanel.revalidate();
							devicePanel.repaint();
						}
					}
				});
			}

			public void gameLoading(final String urlString) {
				SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						org.neutron.app.ui.swing.SwingSleepUI.resetSleepState();
						if (devicePanel != null && devicePanel.getDisplayComponent() != null) {
							((SwingDisplayComponent) devicePanel.getDisplayComponent()).init();
						}
						DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
						if (deviceDisplay != null) {
							deviceDisplay.resetCanvas();
						}
						org.neutron.app.ui.swing.SwingLoadingUI.startLoading(urlString, null);
					}
				});
			}
		});
		this.common.loadImplementationsFromConfig();

		this.resizeButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ev) {
				javax.microedition.midlet.MIDlet current = MIDletBridge.getCurrentMIDlet();
				if (current != null && !(current instanceof org.neutron.app.launcher.Launcher)) {
					JOptionPane.showMessageDialog(Main.this,
							I18n.get("dialog.resize.blocked.message"),
							I18n.get("dialog.resize.blocked.title"),
							JOptionPane.INFORMATION_MESSAGE);
					return;
				}
				if (resizeDeviceDisplayDialog == null) {
					resizeDeviceDisplayDialog = new ResizeDeviceDisplayDialog();
				}
				DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
				resizeDeviceDisplayDialog.setDeviceDisplaySize(deviceDisplay.getFullWidth(), deviceDisplay
						.getFullHeight());
				if (SwingDialogWindow.show(Main.this, I18n.get("dialog.resize.title"), resizeDeviceDisplayDialog, true)) {
					int targetW = resizeDeviceDisplayDialog.getDeviceDisplayWidth();
					int targetH = resizeDeviceDisplayDialog.getDeviceDisplayHeight();
					devicePanel.setPreferredSize(new Dimension(targetW, targetH));
				    setDeviceSize(deviceDisplay, targetW, targetH);
					pack();
					if (deviceEntry != null) {
						Config.setDeviceEntryDisplaySize(deviceEntry, new Rectangle(0, 0, targetW, targetH));
					}
					devicePanel.setPreferredSize(null);
					devicePanel.requestFocus();
					Common.setStatusBar(I18n.format("status.device_resolution",
							String.valueOf(targetW), String.valueOf(targetH)));
				}
			}
		});

		org.neutron.device.ui.NetworkActivityTracker.setPingEnabled(Config.isNetworkOverlayEnabled());

		this.resizeButton.putClientProperty("JButton.buttonType", "toolBarButton");
		this.resizeButton.setFont(this.resizeButton.getFont().deriveFont(11.0f));
		this.resizeButton.setFocusable(false);
		this.resizeButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));

		if (isFlatLafAvailable()) {
			this.resizeButton.setMargin(new java.awt.Insets(1, 4, 1, 4));
		} else {
			this.resizeButton.setContentAreaFilled(false);
			this.resizeButton.setBorderPainted(false);
			this.resizeButton.setFocusPainted(false);
			this.resizeButton.setOpaque(false);
			this.resizeButton.setMargin(new java.awt.Insets(1, 4, 1, 4));
			this.resizeButton.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 6, 2, 6));

			this.resizeButton.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override
				public void mouseEntered(java.awt.event.MouseEvent e) {
					if (resizeButton.isEnabled()) {
						resizeButton.setContentAreaFilled(true);
						java.awt.Color bg = UIManager.getColor("Panel.background");
						if (bg != null) {
							double luminance = (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) / 255.0;
							resizeButton.setBackground(luminance < 0.5 ? new java.awt.Color(255, 255, 255, 25) : new java.awt.Color(0, 0, 0, 18));
						} else {
							resizeButton.setBackground(new java.awt.Color(0, 0, 0, 18));
						}
					}
				}

				@Override
				public void mouseExited(java.awt.event.MouseEvent e) {
					resizeButton.setContentAreaFilled(false);
				}
			});
		}

		statusBar.getRightPanel().add(this.resizeButton);

		statusBar.setOnCoordinateBadgeClick(new Runnable() {
			public void run() {
				if (devicePanel != null) {
					devicePanel.switchShowMouseCoordinates();
					if (menuShowMouseCoordinates != null) {
						menuShowMouseCoordinates.setSelected(Config.isShowMouseCoordinates());
					}
				}
			}
		});

		getContentPane().add(statusBar, "South");

		messageDialogPanel = new SwingErrorMessageDialogPanel(this);
		Message.addListener(messageDialogPanel);

		DropTransferHandler dropHandler = new DropTransferHandler();
		devicePanel.setTransferHandler(dropHandler);
		setTransferHandler(dropHandler);
		getRootPane().setTransferHandler(dropHandler);

		// Floating Menu Button setup
		floatingMenuButton = new JButton("") {
			@Override
			protected void paintComponent(java.awt.Graphics g) {
				java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
				g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);

				// Drop Shadow
				g2.setColor(new java.awt.Color(0, 0, 0, 40));
				g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);

				// Button Circular Background
				if (getModel().isPressed()) {
					g2.setColor(new java.awt.Color(50, 50, 50, 220));
				} else if (getModel().isRollover()) {
					g2.setColor(new java.awt.Color(80, 80, 80, 210));
				} else {
					g2.setColor(new java.awt.Color(40, 40, 40, 190));
				}
				g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);

				// Subtle crisp 1px border
				g2.setColor(new java.awt.Color(255, 255, 255, 60));
				g2.drawOval(2, 2, getWidth() - 4, getHeight() - 4);

				// Clean cross-platform 2D vector hamburger icon (3 bars)
				// Never relies on Unicode font glyphs that render as empty boxes on Windows
				g2.setColor(java.awt.Color.WHITE);
				g2.setStroke(new java.awt.BasicStroke(2.0f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
				int barLeft = 10;
				int barRight = getWidth() - 10;
				int cy = getHeight() / 2;
				g2.drawLine(barLeft, cy - 4, barRight, cy - 4);
				g2.drawLine(barLeft, cy, barRight, cy);
				g2.drawLine(barLeft, cy + 4, barRight, cy + 4);

				g2.dispose();
			}
		};
		floatingMenuButton.setFocusable(false);
		floatingMenuButton.setToolTipText(I18n.get("fullscreen.show_menu_bar"));
		floatingMenuButton.setSize(32, 32);
		floatingMenuButton.setContentAreaFilled(false);
		floatingMenuButton.setBorderPainted(false);
		floatingMenuButton.setFocusPainted(false);
		floatingMenuButton.setOpaque(false);
		getLayeredPane().add(floatingMenuButton, JLayeredPane.PALETTE_LAYER);
		floatingMenuButton.setVisible(false);

		floatingMenuButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				menuBar.setVisible(true);
				floatingMenuButton.setVisible(false);
				revalidate();
				repaint();
				resetMenuInactivityTimer();
			}
		});

		// Global listener to track mouse activity to reset 30s inactivity timer in fullscreen
		awtEventListener = new java.awt.event.AWTEventListener() {
			public void eventDispatched(java.awt.AWTEvent event) {
				if (event instanceof java.awt.event.MouseEvent) {
					resetMenuInactivityTimer();
				}
			}
		};

		// Periodic checker to auto-hide menu bar after 30 seconds of inactivity
		menuTimer = new Timer(true);
		menuTimer.scheduleAtFixedRate(new TimerTask() {
			@Override
			public void run() {
				if (Config.isFullscreen() && menuBar.isVisible()) {
					boolean isMenuOpen = false;
					try {
						isMenuOpen = javax.swing.MenuSelectionManager.defaultManager().getSelectedPath().length > 0;
					} catch (Exception ex) {
						// ignore
					}
					if (isMenuOpen) {
						resetMenuInactivityTimer();
					} else if (System.currentTimeMillis() - lastActivityTime > 30000) {
						SwingUtilities.invokeLater(new Runnable() {
							public void run() {
								if (Config.isFullscreen() && menuBar.isVisible()) {
									menuBar.setVisible(false);
									floatingMenuButton.setVisible(true);
									revalidate();
									repaint();
								}
							}
						});
					}
				}
			}
		}, 1000, 1000);

		// Set initial fullscreen mode
		setFullscreenMode(Config.isFullscreen());

		if (Config.isDualZoomEnabled()) {
			menuDualZoom.setSelected(true);
			setDualZoomVisible(true);
		}
	}

	protected Component createContents(Container parent) {
		devicePanel = new SwingDeviceComponent();
		devicePanel.addKeyListener(devicePanel);
		addKeyListener(devicePanel);

		virtualKeypadPanel = new SwingVirtualKeypadPanel();
		virtualKeypadPanel.setVisible(!Config.isFullscreen() && Config.isVirtualButtonsEnabled());
		virtualKeypadPanel.setCloseActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Config.setVirtualButtonsEnabled(false);
				setVirtualButtonsVisible(false);
			}
		});

		emulatorContainer = new JPanel(new BorderLayout());
		emulatorContainer.add(devicePanel, BorderLayout.CENTER);
		emulatorContainer.add(virtualKeypadPanel, BorderLayout.SOUTH);

		return emulatorContainer;
	}

	public void setVirtualButtonsVisible(boolean visible) {
		if (visible && Config.isFullscreen()) {
			if (menuVirtualButtons != null) {
				menuVirtualButtons.setSelected(false);
			}
			return;
		}
		if (virtualKeypadPanel != null) {
			if (virtualKeypadPanel.isVisible() == visible) {
				return;
			}

			int keypadHeight = virtualKeypadPanel.getHeight();
			if (keypadHeight <= 0) {
				Dimension pref = virtualKeypadPanel.getPreferredSize();
				keypadHeight = (pref != null && pref.height > 0) ? pref.height : 142;
			}

			virtualKeypadPanel.setVisible(visible);
			if (menuVirtualButtons != null) {
				menuVirtualButtons.setSelected(visible);
			}

			boolean isMaximized = (getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0 || Config.isFullscreen();
			if (!isMaximized) {
				int curW = getWidth();
				int curH = getHeight();
				if (visible) {
					setSize(curW, curH + keypadHeight);
				} else {
					setSize(curW, Math.max(curH - keypadHeight, 100));
				}
			}

			revalidate();
			repaint();
			if (devicePanel != null) {
				devicePanel.requestFocus();
			}
		}
	}

	@Override
	public void validate() {
		super.validate();
		updateFloatingButtonBounds();
	}

	private void updateFloatingButtonBounds() {
		if (floatingMenuButton != null && floatingMenuButton.isVisible()) {
			Point p = SwingUtilities.convertPoint(getContentPane(), new Point(10, 10), getLayeredPane());
			floatingMenuButton.setLocation(p.x, p.y);
		}
	}

	private void updateAwtEventListener(boolean enable) {
		try {
			if (enable && !awtListenerAttached && awtEventListener != null) {
				java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(awtEventListener, java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK);
				awtListenerAttached = true;
			} else if (!enable && awtListenerAttached && awtEventListener != null) {
				java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(awtEventListener);
				awtListenerAttached = false;
			}
		} catch (SecurityException ex) {
			// ignore
		}
	}

	public void setFullscreenMode(final boolean enabled) {
		Config.setFullscreen(enabled);
		updateAwtEventListener(enabled);
		Runnable updateRunnable = new Runnable() {
			public void run() {
				if (menuFullscreen != null) {
					menuFullscreen.setSelected(enabled);
				}
				Config.setVirtualButtonsEnabled(false);
				if (virtualKeypadPanel != null) {
					virtualKeypadPanel.setVisible(false);
				}
				if (enabled) {
					if (menuBar != null) {
						menuBar.setVisible(false);
					}
					if (statusBar != null) {
						statusBar.setVisible(false);
					}
					if (floatingMenuButton != null) {
						updateFloatingButtonBounds();
						floatingMenuButton.setVisible(true);
					}
					if (menuVirtualButtons != null) {
						menuVirtualButtons.setEnabled(false);
						menuVirtualButtons.setSelected(false);
					}
				} else {
					if (menuBar != null) {
						menuBar.setVisible(true);
					}
					if (statusBar != null) {
						statusBar.setVisible(true);
					}
					if (floatingMenuButton != null) {
						floatingMenuButton.setVisible(false);
					}
					if (menuVirtualButtons != null) {
						menuVirtualButtons.setEnabled(true);
						menuVirtualButtons.setSelected(false);
					}
				}
				revalidate();
				repaint();
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			updateRunnable.run();
		} else {
			try {
				SwingUtilities.invokeAndWait(updateRunnable);
			} catch (Exception ex) {
				SwingUtilities.invokeLater(updateRunnable);
			}
		}
	}

	private void resetMenuInactivityTimer() {
		lastActivityTime = System.currentTimeMillis();
	}

	@Override
	public void dispose() {
		if (messageDialogPanel != null) {
			Message.removeListener(messageDialogPanel);
			messageDialogPanel = null;
		}
		Config.removeConfigChangeListener(configChangeListener);
		updateAwtEventListener(false);
		if (menuTimer != null) {
			menuTimer.cancel();
		}
		if (statusBarHideTimer != null) {
			statusBarHideTimer.stop();
			statusBarHideTimer = null;
		}
		if (updateDualZoomRepaintListener != null && emulatorContext != null && emulatorContext.getDisplayComponent() != null) {
			((SwingDisplayComponent) emulatorContext.getDisplayComponent())
					.removeDisplayRepaintListener(updateDualZoomRepaintListener);
		}
		if (scaledDisplayFrame != null) {
			scaledDisplayFrame.dispose();
			scaledDisplayFrame = null;
		}
		super.dispose();
	}

	public boolean setDevice(DeviceEntry entry) {
		if (DeviceFactory.getDevice() != null) {
			// ((J2SEDevice) DeviceFactory.getDevice()).dispose();
		}
		final String errorTitle = I18n.get("error.device.create");
		try {
			ClassLoader classLoader = getClass().getClassLoader();
			if (entry.getFileName() != null) {
				URL[] urls = new URL[1];
				urls[0] = new File(Config.getConfigPath(), entry.getFileName()).toURI().toURL();
				classLoader = Common.createExtensionsClassLoader(urls);
			}

			// TODO font manager have to be moved from emulatorContext into
			// device
			emulatorContext.getDeviceFontManager().init();

			Device device = DeviceImpl.create(emulatorContext, classLoader, entry.getDescriptorLocation(),
					J2SEDevice.class);
			this.deviceEntry = entry;

			DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) device.getDeviceDisplay();
			if (deviceDisplay.isResizable()) {
				Rectangle size = Config.getDeviceEntryDisplaySize(entry);
				if (size != null && size.width >= 64 && size.height >= 64) {
				    setDeviceSize(deviceDisplay, size.width, size.height);
				} else {
					setDeviceSize(deviceDisplay, deviceDisplay.getFullWidth(), deviceDisplay.getFullHeight());
				}
			}
			common.setDevice(device);
			updateDevice();
			return true;
		} catch (MalformedURLException e) {
			Message.error(errorTitle, errorTitle + ", " + Message.getCauseMessage(e), e);
		} catch (IOException e) {
			Message.error(errorTitle, errorTitle + ", " + Message.getCauseMessage(e), e);
		} catch (Throwable e) {
			Message.error(errorTitle, errorTitle + ", " + Message.getCauseMessage(e), e);
		}
		return false;
	}
	
	protected void setDeviceSize(DeviceDisplayImpl deviceDisplay, int width, int height) {
		// move the soft buttons and scrollbar indicator icons
		int menuh = 0;
		Enumeration en = DeviceFactory.getDevice().getSoftButtons().elements();
		while (en.hasMoreElements()) {
			SoftButton button = (SoftButton) en.nextElement();
			menuh = Math.max(menuh, button.getPaintable().height);
		}
		en = DeviceFactory.getDevice().getSoftButtons().elements();
		while (en.hasMoreElements()) {
			SoftButton button = (SoftButton) en.nextElement();
			Rectangle paintable = button.getPaintable();
			String name = button.getName();
			if ("SOFT2".equals(name)) {
				paintable.x = width - paintable.width - 1;
				paintable.y = height - paintable.height;
			} else if ("SOFT1".equals(name)) {
				paintable.x = 1;
				paintable.y = height - paintable.height;
			} else if ("up".equals(name)) {
				paintable.x = Math.max(0, (width / 2) - paintable.width);
				paintable.y = height - menuh + Math.max(0, (menuh - paintable.height) / 2);
			} else if ("down".equals(name)) {
				paintable.x = width / 2;
				paintable.y = height - menuh + Math.max(0, (menuh - paintable.height) / 2);
			} else {
				paintable.y = height - paintable.height;
			}
		}
        // resize the display area
        deviceDisplay.setDisplayPaintable(new Rectangle(0, 0, width, height - menuh));
        deviceDisplay.setDisplayRectangle(new Rectangle(0, 0, width, height));
        ((SwingDisplayComponent) devicePanel.getDisplayComponent()).init();
        // update display
        MIDletAccess ma = MIDletBridge.getMIDletAccess();
        if (ma == null) {
            return;
        }
        DisplayAccess da = ma.getDisplayAccess();
        if (da != null) {
            da.sizeChanged();
            deviceDisplay.repaint(0, 0, deviceDisplay.getFullWidth(), deviceDisplay.getFullHeight());
        }
	}

	protected void updateThemeSelection() {
		if (menuTheme == null) return;
		String currentThemeStr = Config.getTheme();
		EmulatorTheme activeTheme = EmulatorTheme.fromString(currentThemeStr);
		for (int i = 0; i < menuTheme.getItemCount(); i++) {
			JMenuItem item = menuTheme.getItem(i);
			if (item instanceof JRadioButtonMenuItem) {
				if (item.getText().equalsIgnoreCase(activeTheme.getDisplayName())) {
					item.setSelected(true);
					break;
				}
			}
		}
	}

	protected void updateFilterSelection() {
		if (menuFilter == null) {
			return;
		}
		String currentFilter = Config.getGraphicsFilter();
		for (int i = 0; i < menuFilter.getItemCount(); i++) {
			JMenuItem item = menuFilter.getItem(i);
			if (item instanceof JRadioButtonMenuItem) {
				String filterId = item.getActionCommand();
				if (currentFilter.equalsIgnoreCase(filterId != null && !filterId.isEmpty() ? filterId : item.getText())) {
					item.setSelected(true);
					break;
				}
			}
		}
	}

	private void updateResizeButtonVisibility() {
		if (DeviceFactory.getDevice() == null || DeviceFactory.getDevice().getDeviceDisplay() == null) {
			resizeButton.setVisible(false);
			return;
		}
		DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
		javax.microedition.midlet.MIDlet current = MIDletBridge.getCurrentMIDlet();
		boolean isGameRunning = (current != null && !(current instanceof org.neutron.app.launcher.Launcher));

		if (deviceDisplay.isResizable()) {
			resizeButton.setVisible(!isGameRunning);
		} else {
			resizeButton.setVisible(false);
		}
		statusBar.revalidate();
		statusBar.repaint();
	}

	protected void updateDevice() {
		devicePanel.init();
		DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
		if (deviceDisplay.isResizable()) {
			setResizable(true);
		} else {
			setResizable(false);
		}
		updateResizeButtonVisibility();

		pack();

		if (deviceDisplay.isResizable()) {
			setDeviceSize(deviceDisplay, devicePanel.getWidth(), devicePanel.getHeight());
		}

		devicePanel.requestFocus();
	}

	public static boolean isFlatLafAvailable() {
		return EmulatorTheme.isFlatLafAvailable();
	}

	public static void applyTheme(String theme) {
		applyTheme(theme, null);
	}

	public static void applyTheme(String theme, SwingDeviceComponent devicePanel) {
		try {
			EmulatorTheme emulatorTheme = EmulatorTheme.fromString(theme);
			String lafClassName = emulatorTheme.getLafClassName();
			if (!EmulatorTheme.applyFlatLaf(lafClassName)) {
				UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
				for (java.awt.Window window : java.awt.Window.getWindows()) {
					SwingUtilities.updateComponentTreeUI(window);
				}
			}

			if (devicePanel != null) {
				try {
					SwingDisplayComponent sdc = (SwingDisplayComponent) devicePanel.getDisplayComponent();
					if (sdc != null) {
						Device device = DeviceFactory.getDevice();
						if (device != null) {
							int w = device.getDeviceDisplay().getFullWidth();
							int h = device.getDeviceDisplay().getFullHeight();
							sdc.repaintRequest(0, 0, w, h);
						}
					}
				} catch (Throwable t) {
					// ignore
				}
			}
		} catch (Exception ex) {
			Logger.error(ex);
		}
	}

	public static void main(String args[]) {
		System.setProperty("apple.laf.useScreenMenuBar", "true");
		System.setProperty("apple.awt.application.name", "Neutron");
		System.setProperty("apple.awt.application.appearance", "system");
		if (isFlatLafAvailable()) {
			System.setProperty("flatlaf.useWindowDecorations", "true");
			System.setProperty("flatlaf.useSystemFileChooser", "false");
			UIManager.put("TitlePane.menuBarEmbedded", Boolean.FALSE);
		}
		List params = new ArrayList();
		StringBuffer debugArgs = new StringBuffer();
		for (int i = 0; i < args.length; i++) {
			params.add(args[i]);
			if (debugArgs.length() != 0) {
				debugArgs.append(", ");
			}
			debugArgs.append("[").append(args[i]).append("]");
		}
		if (params.contains("--headless")) {
			Headless.main(args);
			return;
		}

		applyTheme(Config.preLoadTheme());


		final Main app = new Main();
		if (args.length > 0) {
			Logger.debug("arguments", debugArgs.toString());
		}
		
		DeviceEntry devEntry = Config.getDefaultDeviceEntry();
		app.deviceEntry = devEntry;
		if (app.common.initParams(params, devEntry, J2SEDevice.class)) {
			DeviceDisplayImpl deviceDisplay = (DeviceDisplayImpl) DeviceFactory.getDevice().getDeviceDisplay();
			if (deviceDisplay.isResizable()) {
				Rectangle size = Config.getDeviceEntryDisplaySize(app.deviceEntry);
				if (size != null && size.width >= 64 && size.height >= 64) {
					app.setDeviceSize(deviceDisplay, size.width, size.height);
				} else {
					app.setDeviceSize(deviceDisplay, deviceDisplay.getFullWidth(), deviceDisplay.getFullHeight());
				}
			}
		}
		app.updateThemeSelection();
		app.updateFilterSelection();
		app.updateDevice();

		app.validate();
		app.setVisible(true);

		if (Config.isWindowOnStart("logConsole")) {
			app.menuLogConsoleListener.actionPerformed(null);
			app.menuLogConsole.setSelected(true);
		}
		if (Config.isWindowOnStart("recordStoreManager")) {
			app.menuRecordStoreManagerListener.actionPerformed(null);
			app.menuRecordStoreManager.setSelected(true);
		}

		String midletString;
		try {
			midletString = (String) params.iterator().next();
		} catch (NoSuchElementException ex) {
			midletString = null;
		}
		app.common.initMIDlet(true);

		app.addComponentListener(app.componentListener);

		app.responseInterfaceListener.stateChanged(true);
	}

	private java.util.List getCachedOrScannedGames(String dirPath) {
		java.util.List list = new java.util.ArrayList();
		File dir = new File(dirPath);
		if (!dir.exists() || !dir.isDirectory()) {
			return list;
		}

		File[] files = dir.listFiles();
		if (files != null) {
			for (int i = 0; i < files.length; i++) {
				File file = files[i];
				if (file.isFile() && file.getName().toLowerCase().endsWith(".jar")) {
					SwingLibraryExplorerDialog.GameInfo info = SwingLibraryExplorerDialog.getOrScanGame(file);
					list.add(info);
				}
			}
		}
		return list;
	}

}
