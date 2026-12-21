/*
 * YAJHFC - Yet another Java Hylafax client
 * Copyright (C) 2005-2011 Jonas Wolz <info@yajhfc.de>
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *  
 *  Linking YajHFC statically or dynamically with other modules is making 
 *  a combined work based on YajHFC. Thus, the terms and conditions of 
 *  the GNU General Public License cover the whole combination.
 *  In addition, as a special exception, the copyright holders of YajHFC 
 *  give you permission to combine YajHFC with modules that are loaded using
 *  the YajHFC plugin interface as long as such plugins do not attempt to
 *  change the application's name (for example they may not change the main window title bar 
 *  and may not replace or change the About dialog).
 *  You may copy and distribute such a system following the terms of the
 *  GNU GPL for YajHFC and the licenses of the other code concerned,
 *  provided that you include the source code of that other code when 
 *  and as the GNU GPL requires distribution of source code.
 *  
 *  Note that people who make modified versions of YajHFC are not obligated to grant 
 *  this special exception for their modified versions; it is their choice whether to do so.
 *  The GNU General Public License gives permission to release a modified 
 *  version without this exception; this exception also makes it possible 
 *  to release a modified version which carries forward this exception.
 */
package yajhfc.macosx;

import java.awt.Desktop;
import java.awt.Image;
import java.awt.PopupMenu;
import java.awt.Taskbar;
import java.awt.desktop.AboutEvent;
import java.awt.desktop.AboutHandler;
import java.awt.desktop.AppReopenedEvent;
import java.awt.desktop.AppReopenedListener;
import java.awt.desktop.PreferencesEvent;
import java.awt.desktop.PreferencesHandler;
import java.awt.desktop.QuitEvent;
import java.awt.desktop.QuitHandler;
import java.awt.desktop.QuitResponse;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.Action;
import javax.swing.SwingUtilities;

import yajhfc.launch.MainApplicationFrame;

/**
 * Mac OS X integration based on the java.awt.Desktop and java.awt.Taskbar
 * APIs introduced in Java 9 (replacing the removed com.apple.eawt classes).
 * <p>
 * This class must be compiled for Java 9 or later. On older Java versions
 * loading it fails and MacOSXSupport.getInstance() returns null.
 *
 * @author jonas
 */
public class MacOSXSupportImpl extends MacOSXSupport {
	private static final Logger log = Logger.getLogger(MacOSXSupportImpl.class.getName());

	protected MainApplicationFrame mainWindow;
	protected Action actPreferences;
	protected Action actAbout;
	protected Action actQuit;

	private boolean handlersInstalled = false;

	private static boolean desktopSupports(Desktop.Action action) {
		return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(action);
	}

	private static boolean taskbarSupports(Taskbar.Feature feature) {
		return Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(feature);
	}

	@Override
	public void setApplicationMenuActions(MainApplicationFrame mainWin, Action preferencesAction,
			Action aboutAction, Action quitAction) {
		this.mainWindow = mainWin;
		this.actAbout = aboutAction;
		this.actPreferences = preferencesAction;
		this.actQuit = quitAction;

		if (!Desktop.isDesktopSupported())
			return;
		Desktop desktop = Desktop.getDesktop();

		if (!handlersInstalled) {
			if (desktop.isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
				desktop.setQuitHandler(new QuitHandler() {
					public void handleQuitRequestWith(QuitEvent e, final QuitResponse response) {
						if (actQuit == null) {
							response.performQuit();
							return;
						}
						// Let YajHFC shut down itself (saving settings etc.), like the old implementation did
						response.cancelQuit();
						SwingUtilities.invokeLater(new Runnable() {
							public void run() {
								actQuit.actionPerformed(null);
							}
						});
					}
				});
			}
			if (desktop.isSupported(Desktop.Action.APP_EVENT_REOPENED)) {
				desktop.addAppEventListener(new AppReopenedListener() {
					public void appReopened(AppReopenedEvent e) {
						if (mainWindow != null) {
							mainWindow.bringToFront();
						}
					}
				});
			}
			handlersInstalled = true;
		}

		if (desktop.isSupported(Desktop.Action.APP_ABOUT)) {
			desktop.setAboutHandler(aboutAction == null ? null : new AboutHandler() {
				public void handleAbout(AboutEvent e) {
					if (actAbout != null)
						actAbout.actionPerformed(null);
				}
			});
		}
		if (desktop.isSupported(Desktop.Action.APP_PREFERENCES)) {
			desktop.setPreferencesHandler(preferencesAction == null ? null : new PreferencesHandler() {
				public void handlePreferences(PreferencesEvent e) {
					if (actPreferences != null)
						actPreferences.actionPerformed(null);
				}
			});
		}
	}

	@Override
	public PopupMenu getDockIconMenu() {
		if (taskbarSupports(Taskbar.Feature.MENU))
			return Taskbar.getTaskbar().getMenu();
		return null;
	}

	@Override
	public void setDockIconBadge(String badge) {
		if (taskbarSupports(Taskbar.Feature.ICON_BADGE_TEXT))
			Taskbar.getTaskbar().setIconBadge(badge);
	}

	@Override
	public void setDockIconImage(Image image) {
		if (taskbarSupports(Taskbar.Feature.ICON_IMAGE)) {
			try {
				Taskbar.getTaskbar().setIconImage(image);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not set dock icon", e);
			}
		}
	}

	@Override
	public void setDockIconMenu(PopupMenu menu) {
		if (taskbarSupports(Taskbar.Feature.MENU))
			Taskbar.getTaskbar().setMenu(menu);
	}

}
