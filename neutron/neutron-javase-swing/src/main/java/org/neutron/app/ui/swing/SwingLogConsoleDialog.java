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

import java.awt.Font;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.neutron.app.Config;
import org.neutron.app.i18n.I18n;
import org.neutron.app.ui.swing.logconsole.LogTextArea;
import org.neutron.app.util.RuntimeDetect;
import org.neutron.log.Logger;
import org.neutron.log.LoggerAppender;
import org.neutron.log.LoggingEvent;
import org.neutron.log.QueueAppender;
import org.neutron.log.StdOutAppender;

public class SwingLogConsoleDialog extends JFrame implements LoggerAppender {

	private static final long serialVersionUID = 1L;

	private static final ThreadLocal<DateFormat> dateFormatThreadLocal = new ThreadLocal<DateFormat>() {
		@Override
		protected DateFormat initialValue() {
			return new SimpleDateFormat("HH:mm:ss.SSS ");
		}
	};

	private boolean isShown;

	private LogTextArea logArea;

	private Vector logLinesQueue = new Vector();

	private class SwingLogUpdater implements Runnable {

		private String getNextLine() {
			synchronized (logLinesQueue) {
				if (logLinesQueue.isEmpty()) {
					return null;
				}
				String line = (String) logLinesQueue.firstElement();
				logLinesQueue.removeElementAt(0);
				return line;
			}
		}

		public void run() {
			String line;
			while ((line = getNextLine()) != null) {
				logArea.append(line);
			}
		}
	}

	public SwingLogConsoleDialog(Frame owner, QueueAppender logQueueAppender) {
		super(I18n.get("log.title"));

		setIconImage(owner.getIconImage());

		JMenuBar menuBar = new JMenuBar();
		setJMenuBar(menuBar);
		populateLogMenuBar(menuBar);
		getRootPane().putClientProperty("flatlaf.menuBarEmbedded", Boolean.FALSE);

		this.logArea = new LogTextArea(20, 40, 1000);
		Font logFont = new Font("Monospaced", Font.PLAIN, 12);
		this.logArea.setFont(logFont);

		JScrollPane scrollPane = new JScrollPane(this.logArea);
		scrollPane.setAutoscrolls(false);

		getContentPane().add(scrollPane);

		Logger.addAppender(this);
		Logger.removeAppender(logQueueAppender);

		LoggingEvent event = null;
		while ((event = logQueueAppender.poll()) != null) {
			append(event);
		}

	}

	public void updateLocalization() {
		setTitle(I18n.get("log.title"));
		JMenuBar menuBar = getJMenuBar();
		if (menuBar != null) {
			populateLogMenuBar(menuBar);
		}
	}

	private void populateLogMenuBar(JMenuBar menuBar) {
		menuBar.removeAll();
		JMenu menu = new JMenu(I18n.get("log.menu"));

		JMenuItem menuClear = new JMenuItem(I18n.get("log.clear"));
		menuClear.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingLogConsoleDialog.this.logArea.setText("");
			}
		});
		menu.add(menuClear);

		menu.addSeparator();

		final JCheckBoxMenuItem menuRecordLocation = new JCheckBoxMenuItem(I18n.get("log.show_location"));
		menuRecordLocation.setState(Logger.isLocationEnabled());
		menuRecordLocation.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Logger.setLocationEnabled(menuRecordLocation.getState());
				Config.setLogConsoleLocationEnabled(menuRecordLocation.getState());
			}
		});
		menu.add(menuRecordLocation);

		final JCheckBoxMenuItem menuStdOut = new JCheckBoxMenuItem(I18n.get("log.stdout"));
		boolean stdOutOn = Config.isStdOutEnabled();
		StdOutAppender.enabled = stdOutOn;
		menuStdOut.setState(stdOutOn);
		menuStdOut.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				boolean enabled = menuStdOut.getState();
				StdOutAppender.enabled = enabled;
				Config.setStdOutEnabled(enabled);
			}
		});
		menu.add(menuStdOut);

		menuBar.add(menu);

		if (RuntimeDetect.isJava15()) {
			JMenu j5Menu = new JMenu(I18n.get("log.threads"));
			JMenuItem menuThreadDump = new JMenuItem(I18n.get("log.thread_dump_console"));
			menuThreadDump.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Logger.threadDumpToConsole();
				}
			});
			j5Menu.add(menuThreadDump);
			JMenuItem menuThreadDumpFile = new JMenuItem(I18n.get("log.thread_dump_file"));
			menuThreadDumpFile.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					Logger.threadDumpToFile();
				}
			});
			j5Menu.add(menuThreadDumpFile);
			menuBar.add(j5Menu);
		}
		menuBar.revalidate();
		menuBar.repaint();
	}

	public void setVisible(boolean b) {
		super.setVisible(b);
		isShown = b;
		if (isShown) {
			SwingUtilities.invokeLater(new SwingLogUpdater());
		}
	}

	private static final int MAX_LOG_QUEUE = 1000;

	private void log(String message) {
		boolean createUpdater = false;
		synchronized (logLinesQueue) {
			if (logLinesQueue.isEmpty()) {
				createUpdater = true;
			}
			logLinesQueue.addElement(message);
			if (logLinesQueue.size() > MAX_LOG_QUEUE) {
				logLinesQueue.removeElementAt(0);
			}
		}
		if (createUpdater && isShown) {
			SwingUtilities.invokeLater(new SwingLogUpdater());
		}
	}

	private String formatLocation(StackTraceElement ste) {
		if (ste == null) {
			return "";
		}
		return ste.getClassName() + "." + ste.getMethodName() + "(" + ste.getFileName() + ":" + ste.getLineNumber()
				+ ")";
	}

	private String formatEventTime(long eventTime) {
		return dateFormatThreadLocal.get().format(new Date(eventTime));
	}

	public void append(LoggingEvent event) {
		StringBuffer bug = new StringBuffer(formatEventTime(event.getEventTime()));
		if (event.getLevel() == LoggingEvent.ERROR) {
			bug.append(I18n.get("log.error_prefix"));
		}
		bug.append(event.getMessage());
		if (event.hasData()) {
			bug.append(" [").append(event.getFormatedData()).append("]");
		}
		String location = formatLocation(event.getLocation());
		if (location.length() > 0) {
			bug.append("\n\t  ");
		}
		bug.append(location);
		if (event.getThrowable() != null) {
			OutputStream out = new ByteArrayOutputStream();
			PrintStream stream = new PrintStream(out);
			event.getThrowable().printStackTrace(stream);
			stream.flush();
			bug.append(out.toString());
		}
		bug.append("\n");
		log(bug.toString());
	}

}
