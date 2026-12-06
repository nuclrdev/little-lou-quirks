package dev.nuclr.plugin.core.lou;

import static dev.nuclr.plugin.core.lou.Messages.tr;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Frame;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import dev.nuclr.platform.NuclrSettings;
import lombok.extern.slf4j.Slf4j;

/**
 * Runs the show: puts Lou's stage into the Commander window in front, drives {@link LouShow}
 * from a Swing timer while he is about, and takes him out again when he has left. Everything
 * here runs on the event-dispatch thread; {@link #perform} and {@link #hide} may be called from
 * any thread.
 */
@Slf4j
final class LouDirector {

	static final String SETTINGS = "LittleLou";
	static final String MUTED = "muted";

	/** Lou's own reactions when someone clicks him. */
	static final List<LouCommand> POKES = List.of(
			LouCommand.of(Act.JUMP, "Hey! That tickles."),
			LouCommand.of(Act.WAVE, "Hi! I moved in. Right here, on the function keys."),
			LouCommand.of(Act.FACEPALM, "I am not a file. Please do not copy me."),
			LouCommand.of(Act.SHRUG, "Do not press F8 on me. I mean it."),
			LouCommand.of(Act.SIT, "My agents do the work. I drink the coffee."),
			LouCommand.of(Act.PANIC, "AAAAAH! Big Gary is still using Explorer!"),
			LouCommand.of(Act.THINK, "Is this the cloud? It looks like a window."),
			LouCommand.of(Act.DANCE, "Two panels! Twice the fun!"),
			LouCommand.of(Act.COOL, "Dark mode. Shades on."),
			LouCommand.of(Act.DIZZY, "Stop clicking. Everything is spinning."));

	private final LouShow show = new LouShow();
	private final LouStage stage = new LouStage(show);
	private final Timer timer = new Timer(33, event -> frame());
	private final Voice voice = Voice.load();
	private final NuclrSettings settings;

	private JLayeredPane pane;
	private Component bar;
	private long lastFrame;
	private boolean away;

	LouDirector(NuclrSettings settings) {
		this.settings = settings;
		stage.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		stage.addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				if (e.isPopupTrigger()) {
					menu(e);
				}
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (e.isPopupTrigger()) {
					menu(e);
				} else if (SwingUtilities.isLeftMouseButton(e) && stage.onLou(e.getX(), e.getY())) {
					poke();
				}
			}
		});
	}

	/** Queue an act; dropped while he is sent home or when he already has plenty to do. */
	void perform(LouCommand command) {
		onEdt(() -> {
			if (away || command == null) {
				return;
			}
			if (show.idle() && !attach()) {
				return;
			}
			if (show.offer(command)) {
				start();
			}
		});
	}

	void hide() {
		onEdt(show::hide);
	}

	/** Gone for good: the plugin is unloading. */
	void dispose() {
		onEdt(() -> {
			timer.stop();
			voice.stop();
			show.reset();
			detach();
		});
	}

	private void start() {
		if (!timer.isRunning()) {
			lastFrame = System.nanoTime();
			timer.start();
		}
	}

	private void frame() {
		long now = System.nanoTime();
		double dt = Math.min(0.1, (now - lastFrame) / 1e9);
		lastFrame = now;

		if (pane == null || !pane.isShowing()) {
			// His window closed or was minimised under him; the next window in front gets him.
			if (!attach()) {
				show.reset();
				timer.stop();
				detach();
				return;
			}
		}

		show.tick(dt, pane.getWidth());
		if (show.takeFreshLine() && !muted()) {
			voice.speak(show.bubble(), show.phase() == LouShow.Phase.RUNNING);
		}

		int floor = floorY();
		stage.setLocation((int) Math.round(show.x()) - LouStage.HIP_X, floor - (LouStage.HEIGHT - 34));
		stage.repaint();

		if (show.idle()) {
			timer.stop();
			detach();
		}
	}

	/** The line he stands on: the top of the function key bar, or the bottom of the window. */
	private int floorY() {
		if (bar != null && bar.isShowing() && bar.getParent() != null) {
			Point top = SwingUtilities.convertPoint(bar.getParent(), bar.getLocation(), pane);
			return top.y;
		}
		return pane.getHeight() - 2;
	}

	/** Put the stage into the Commander window in front; {@code false} when there is none. */
	private boolean attach() {
		JLayeredPane target = frontPane();
		if (target == null) {
			return false;
		}
		if (target != pane) {
			detach();
			pane = target;
			bar = find(target.getRootPane().getContentPane(), "FunctionKeyBar");
			target.add(stage, JLayeredPane.PALETTE_LAYER);
		}
		return true;
	}

	private void detach() {
		if (pane != null) {
			pane.remove(stage);
			pane.repaint(stage.getBounds());
		}
		pane = null;
		bar = null;
	}

	private JLayeredPane frontPane() {
		Window window = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
		while (window != null && !(window instanceof JFrame)) {
			window = window.getOwner();
		}
		if (window instanceof JFrame frame && usable(frame)) {
			return frame.getLayeredPane();
		}
		if (pane != null && pane.isShowing()) {
			return pane;
		}
		for (Frame frame : Frame.getFrames()) {
			if (frame instanceof JFrame swing && usable(swing)) {
				return swing.getLayeredPane();
			}
		}
		return null;
	}

	private static boolean usable(JFrame frame) {
		return frame.isShowing() && (frame.getExtendedState() & Frame.ICONIFIED) == 0
				&& frame.getWidth() > 200 && frame.getHeight() > 150;
	}

	/** The first showing component whose class is called {@code simpleName}, depth first. */
	private static Component find(Container root, String simpleName) {
		for (Component child : root.getComponents()) {
			if (child.isShowing() && child.getClass().getSimpleName().equals(simpleName)) {
				return child;
			}
			if (child instanceof Container container) {
				Component found = find(container, simpleName);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private void poke() {
		if (show.queued() == 0) {
			show.offer(POKES.get(ThreadLocalRandom.current().nextInt(POKES.size())));
			start();
		}
	}

	private void menu(MouseEvent e) {
		JPopupMenu menu = new JPopupMenu();
		JMenuItem mute = new JMenuItem(tr(muted() ? "menu.unmute" : "menu.mute"));
		mute.addActionListener(event -> {
			boolean silence = !muted();
			settings.set(SETTINGS, MUTED, silence);
			if (silence) {
				voice.stop();
			}
		});
		JMenuItem home = new JMenuItem(tr("menu.away"));
		home.setToolTipText(tr("menu.away.tooltip"));
		home.addActionListener(event -> {
			away = true;
			show.hide();
		});
		menu.add(mute);
		menu.add(home);
		menu.show(stage, e.getX(), e.getY());
	}

	private boolean muted() {
		try {
			return Boolean.TRUE.equals(settings.getOrDefault(SETTINGS, MUTED, Boolean.FALSE));
		} catch (RuntimeException e) {
			return false;
		}
	}

	private static void onEdt(Runnable work) {
		if (SwingUtilities.isEventDispatchThread()) {
			work.run();
		} else {
			SwingUtilities.invokeLater(work);
		}
	}
}
