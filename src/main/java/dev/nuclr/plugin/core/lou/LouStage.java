package dev.nuclr.plugin.core.lou;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JComponent;

/**
 * The patch of window Lou stands in: a transparent component in the frame's layered pane that
 * the director moves along with him. It is only solid where he and his bubble are; everywhere
 * else clicks fall through to Commander underneath.
 */
final class LouStage extends JComponent {

	private static final long serialVersionUID = 1L;

	/** Figure units to pixels: a standing Lou is about 100 px tall. */
	static final double SCALE = 0.48;

	static final int WIDTH = 260;
	static final int HEIGHT = 250;

	/** His hip in this component, standing; the component reaches below the bar for his shins when he sits. */
	static final int HIP_X = WIDTH / 2;
	static final int HIP_Y = HEIGHT - 34 - (int) (StickFigure.BELOW_HIP * SCALE);

	private static final int BUBBLE_MAX = 210;

	private final LouShow show;
	private Rectangle body = new Rectangle();
	private Rectangle bubble;

	LouStage(LouShow show) {
		this.show = show;
		setOpaque(false);
		setSize(new Dimension(WIDTH, HEIGHT));
		setFocusable(false);
	}

	@Override
	public boolean contains(int x, int y) {
		return body.contains(x, y) || (bubble != null && bubble.contains(x, y));
	}

	/** Whether {@code (x, y)} is on Lou himself rather than his bubble. */
	boolean onLou(int x, int y) {
		return body.contains(x, y);
	}

	@Override
	protected void paintComponent(Graphics graphics) {
		if (!show.onStage()) {
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			Pose pose = show.pose();
			double hipY = HIP_Y - pose.lift() * SCALE;
			Graphics2D figure = (Graphics2D) g.create();
			Point2D.Double head;
			try {
				figure.translate(HIP_X, hipY);
				figure.scale(SCALE, SCALE);
				head = StickFigure.paint(figure, pose, show.face(), show.prop() == Act.Prop.SHADES);
				StickFigure.paintHat(figure, show.hat(), head, show.face());
				StickFigure.paintProp(figure, show.prop(), head, show.actTime());
			} finally {
				figure.dispose();
			}
			int headX = (int) Math.round(HIP_X + head.x * SCALE);
			int headTop = (int) Math.round(hipY + (head.y - StickFigure.HEAD) * SCALE);
			int feet = (int) Math.round(hipY + StickFigure.BELOW_HIP * SCALE);
			int half = (int) Math.round(30 * SCALE + 10);
			body = new Rectangle(headX - half, headTop - 4, half * 2, Math.max(10, feet - headTop + 8));

			String text = show.bubble();
			bubble = text == null ? null : paintBubble(g, text, show.shout(), headX,
					headTop - (show.prop() == Act.Prop.NONE || show.prop() == Act.Prop.SHADES
							? show.hat() == Hat.NONE ? 6 : 24 : 40));
		} finally {
			g.dispose();
		}
	}

	/** The speech bubble above his head, pointing down at it; returns where it went. */
	private Rectangle paintBubble(Graphics2D g, String text, boolean shout, int tipX, int tipY) {
		Font font = new Font(Font.MONOSPACED, Font.BOLD, shout ? 14 : 12);
		g.setFont(font);
		FontMetrics fm = g.getFontMetrics();
		List<String> lines = wrap(text.toUpperCase(Locale.ROOT), fm, BUBBLE_MAX - 22);
		int textWidth = lines.stream().mapToInt(fm::stringWidth).max().orElse(0);
		int w = textWidth + 22;
		int h = lines.size() * fm.getHeight() + 16;
		int x = Math.max(2, Math.min(WIDTH - w - 6, tipX - w / 2));
		int y = Math.max(2, tipY - 10 - h);

		RoundRectangle2D box = new RoundRectangle2D.Double(x, y, w, h, 18, 18);
		g.setColor(new Color(0, 0, 0, 90));
		g.fill(new RoundRectangle2D.Double(x + 4, y + 4, w, h, 18, 18));
		g.setColor(shout ? StickFigure.YELLOW : Color.WHITE);
		g.fill(box);
		GeneralPath tail = new GeneralPath();
		int tx = Math.max(x + 12, Math.min(x + w - 12, tipX));
		tail.moveTo(tx - 8, y + h - 1.5);
		tail.lineTo(tx, y + h + 9);
		tail.lineTo(tx + 8, y + h - 1.5);
		g.fill(tail);
		g.setColor(StickFigure.INK);
		g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(box);
		g.setColor(shout ? StickFigure.YELLOW : Color.WHITE);
		g.fillRect(tx - 7, y + h - 3, 14, 4);
		g.setColor(StickFigure.INK);
		GeneralPath tailLine = new GeneralPath();
		tailLine.moveTo(tx - 8, y + h);
		tailLine.lineTo(tx, y + h + 9);
		tailLine.lineTo(tx + 8, y + h);
		g.draw(tailLine);

		int lineY = y + 8 + fm.getAscent();
		for (String line : lines) {
			g.drawString(line, x + (w - fm.stringWidth(line)) / 2, lineY);
			lineY += fm.getHeight();
		}
		return new Rectangle(x, y, w + 4, h + 10);
	}

	/** Greedy word wrap; a word wider than a line gets a line of its own and is cut. */
	static List<String> wrap(String text, FontMetrics fm, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String candidate = line.isEmpty() ? word : line + " " + word;
			if (fm.stringWidth(candidate) <= width || line.isEmpty()) {
				line.setLength(0);
				line.append(candidate);
			} else {
				lines.add(line.toString());
				line.setLength(0);
				line.append(word);
			}
		}
		if (!line.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}
}
