package dev.nuclr.plugin.core.lou;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws Lou the way lou.js and the films' Stick.tsx do: a black stickman with a pale outline,
 * so he reads on dark and light themes alike, and yellow sneakers, because in Commander the
 * world is in colour.
 */
final class StickFigure {

	static final Color INK = new Color(0x0b0d12);
	static final Color HALO = new Color(0xdfe9ff);
	static final Color YELLOW = new Color(0xFFD009);

	static final double BODY = 70, HEAD = 24, THIGH = 42, SHIN = 42, UPPER = 34, FORE = 32, LINE = 7;

	/** Head top above the hip and feet below it, in figure units, for a standing Lou. */
	static final double ABOVE_HIP = BODY + 2 * HEAD + 6;
	static final double BELOW_HIP = THIGH + SHIN + 6;

	private StickFigure() {
	}

	/**
	 * Paint Lou with his hip at the origin of {@code g}, already scaled to figure units.
	 *
	 * @return the centre of his head, in figure units, for whatever floats above it
	 */
	static Point2D.Double paint(Graphics2D g, Pose p, int face, boolean shades) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

		double t = Math.toRadians(p.tilt());
		double[] neck = { Math.sin(t) * face * BODY, -Math.cos(t) * BODY };
		double[] head = { neck[0] + Math.sin(t) * face * (HEAD + 3) + p.headF() * face,
				neck[1] - Math.cos(t) * (HEAD + 3) + p.headD() };
		double[] shoulder = { neck[0] - Math.sin(t) * face * 6, neck[1] + Math.cos(t) * 6 };

		double[][] legL = limb(new double[] { 0, 0 }, p.lt(), THIGH, p.ls(), SHIN, face);
		double[][] legR = limb(new double[] { 0, 0 }, p.rt(), THIGH, p.rs(), SHIN, face);
		double[][] armL = limb(shoulder, p.lu(), UPPER, p.lf(), FORE, face);
		double[][] armR = limb(shoulder, p.ru(), UPPER, p.rf(), FORE, face);

		Path2D.Double lines = new Path2D.Double();
		for (double[][] l : new double[][][] { legL, legR, armL, armR }) {
			lines.moveTo(l[0][0], l[0][1]);
			lines.lineTo(l[1][0], l[1][1]);
			lines.lineTo(l[2][0], l[2][1]);
		}
		lines.moveTo(0, 0);
		lines.lineTo(neck[0], neck[1]);

		// A pale outline first, so a black stickman still reads on a dark theme.
		g.setColor(HALO);
		g.setStroke(new BasicStroke((float) (LINE + 5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(lines);
		g.fill(circle(head[0], head[1], HEAD + 2.5));

		g.setColor(INK);
		g.setStroke(new BasicStroke((float) LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(lines);

		g.setStroke(new BasicStroke(1.5f));
		for (double[] foot : new double[][] { legL[2], legR[2] }) {
			Ellipse2D shoe = new Ellipse2D.Double(foot[0] + face * 5 - 10, foot[1] - 5.5, 20, 11);
			g.setColor(YELLOW);
			g.fill(shoe);
			g.setColor(INK);
			g.draw(shoe);
		}

		g.setColor(INK);
		g.fill(circle(head[0], head[1], HEAD));
		paintFace(g, p, face, head, shades);
		if (p.cup() > 0.5) {
			paintCup(g, armR[2]);
		}
		return new Point2D.Double(head[0], head[1]);
	}

	private static void paintFace(Graphics2D g, Pose p, int face, double[] head, boolean shades) {
		double r = HEAD;
		if (shades) {
			double x = head[0] + (face > 0 ? r * 0.02 : -r * 0.87);
			var lens = new RoundRectangle2D.Double(x, head[1] - r * 0.32, r * 0.85, r * 0.32, 8, 8);
			g.setColor(new Color(0x1b2a4a));
			g.fill(lens);
			g.setColor(YELLOW);
			g.setStroke(new BasicStroke(2f));
			g.draw(lens);
		} else if (p.eyes() < 0.15) {
			// Asleep: two short lines.
			g.setColor(Color.WHITE);
			g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (double k : new double[] { 0.18, 0.6 }) {
				double cx = head[0] + face * r * k;
				g.draw(new java.awt.geom.Line2D.Double(cx - 3, head[1] - r * 0.1, cx + 3, head[1] - r * 0.1));
			}
		} else {
			double eye = p.eyes() * r * 0.14;
			g.setColor(Color.WHITE);
			g.fill(circle(head[0] + face * r * 0.18, head[1] - r * 0.12, eye));
			g.fill(circle(head[0] + face * r * 0.6, head[1] - r * 0.12, eye));
		}

		double mx = head[0] + face * r * 0.42, my = head[1] + r * 0.42;
		g.setColor(Color.WHITE);
		if (p.open() > 0.5) {
			g.fill(new Ellipse2D.Double(mx - 5, my + 1 - 7, 10, 14));
		} else {
			g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(new QuadCurve2D.Double(mx - r * 0.2, my, mx, my + p.mood() * r * 0.22, mx + r * 0.2, my));
		}
	}

	private static void paintCup(Graphics2D g, double[] hand) {
		GeneralPath cup = new GeneralPath();
		cup.moveTo(hand[0] - 7, hand[1] - 14);
		cup.lineTo(hand[0] + 7, hand[1] - 14);
		cup.lineTo(hand[0] + 5, hand[1] + 2);
		cup.lineTo(hand[0] - 5, hand[1] + 2);
		cup.closePath();
		g.setColor(Color.WHITE);
		g.fill(cup);
		g.setColor(INK);
		g.setStroke(new BasicStroke(2f));
		g.draw(cup);
		g.setColor(new Color(HALO.getRed(), HALO.getGreen(), HALO.getBlue(), 180));
		g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new QuadCurve2D.Double(hand[0] - 2, hand[1] - 18, hand[0] + 1, hand[1] - 23, hand[0] - 2, hand[1] - 28));
	}

	/** His hat, on top of {@code head}, in figure units; the tip leans the way he faces. */
	static void paintHat(Graphics2D g, Hat hat, Point2D.Double head, int face) {
		if (hat == null || hat == Hat.NONE) {
			return;
		}
		double hx = head.x, top = head.y - HEAD * 0.55;
		BasicStroke halo = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
		BasicStroke ink = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
		switch (hat) {
			case SANTA -> {
				Path2D.Double cone = new Path2D.Double();
				cone.moveTo(hx - HEAD, top);
				cone.quadTo(hx - face * 4, top - 40, hx - face * 30, top - 30);
				cone.lineTo(hx + HEAD, top);
				cone.closePath();
				var brim = new RoundRectangle2D.Double(hx - HEAD - 4, top - 6, HEAD * 2 + 8, 12, 12, 12);
				var bobble = circle(hx - face * 30, top - 30, 7);
				outlineThenFill(g, halo, ink, cone, new Color(0xd62828));
				outlineThenFill(g, halo, ink, brim, Color.WHITE);
				outlineThenFill(g, halo, ink, bobble, Color.WHITE);
			}
			case PARTY -> {
				Path2D.Double cone = new Path2D.Double();
				cone.moveTo(hx - 15, top);
				cone.lineTo(hx + face * 6, top - 46);
				cone.lineTo(hx + 15, top);
				cone.closePath();
				outlineThenFill(g, halo, ink, cone, YELLOW);
				var saved = g.getClip();
				g.clip(cone);
				g.setColor(new Color(0x7b4dff));
				g.setStroke(new BasicStroke(5f));
				for (int i = 0; i < 4; i++) {
					double y = top - 6 - i * 12;
					g.draw(new java.awt.geom.Line2D.Double(hx - 20, y + 6, hx + 20, y - 6));
				}
				g.setClip(saved);
				g.setColor(INK);
				g.setStroke(ink);
				g.draw(cone);
				outlineThenFill(g, halo, ink, circle(hx + face * 6, top - 47, 5), new Color(0xff4d8d));
			}
			case BOSS -> {
				var crown = new java.awt.geom.Rectangle2D.Double(hx - 17, top - 40, 34, 38);
				var brim = new RoundRectangle2D.Double(hx - 29, top - 6, 58, 8, 6, 6);
				outlineThenFill(g, halo, ink, crown, INK);
				outlineThenFill(g, halo, ink, brim, INK);
				g.setColor(YELLOW);
				g.fill(new java.awt.geom.Rectangle2D.Double(hx - 17, top - 13, 34, 6));
			}
			default -> {
			}
		}
	}

	private static void outlineThenFill(Graphics2D g, BasicStroke halo, BasicStroke ink, java.awt.Shape shape, Color fill) {
		g.setColor(HALO);
		g.setStroke(halo);
		g.draw(shape);
		g.setColor(fill);
		g.fill(shape);
		g.setColor(INK);
		g.setStroke(ink);
		g.draw(shape);
	}

	/**
	 * What he carries over his head for some acts, drawn in figure units around {@code head}.
	 */
	static void paintProp(Graphics2D g, Act.Prop prop, Point2D.Double head, double t) {
		AffineTransform saved = g.getTransform();
		try {
			switch (prop) {
				case CLOUD -> paintCloud(g, head, t);
				case STARS -> paintStars(g, head, t);
				case ZZZ -> paintZzz(g, head, t);
				case THOUGHT -> paintThought(g, head, t);
				default -> {
				}
			}
		} finally {
			g.setTransform(saved);
		}
	}

	private static void paintCloud(Graphics2D g, Point2D.Double head, double t) {
		double cx = head.x, cy = head.y - HEAD - 52;
		g.setStroke(new BasicStroke(1.5f));
		g.setColor(new Color(0x5a6272));
		for (double[] puff : new double[][] { { -22, 4, 18 }, { 0, -6, 24 }, { 22, 4, 18 }, { 8, 8, 16 }, { -10, 8, 16 } }) {
			g.fill(circle(cx + puff[0], cy + puff[1], puff[2]));
		}
		g.setColor(new Color(0x8fb8ff));
		g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < 4; i++) {
			double phase = (t * 1.8 + i * 0.27) % 1;
			double dx = cx - 24 + i * 16;
			double dy = cy + 20 + phase * 40;
			g.draw(new java.awt.geom.Line2D.Double(dx, dy, dx - 2, dy + 8));
		}
	}

	private static void paintStars(Graphics2D g, Point2D.Double head, double t) {
		for (int i = 0; i < 3; i++) {
			double a = t * 3.2 + i * Math.PI * 2 / 3;
			double sx = head.x + Math.cos(a) * 34;
			double sy = head.y - HEAD - 6 + Math.sin(a) * 9;
			g.setColor(YELLOW);
			g.fill(star(sx, sy, 8, 3.5));
			g.setColor(INK);
			g.setStroke(new BasicStroke(1.2f));
			g.draw(star(sx, sy, 8, 3.5));
		}
	}

	private static void paintZzz(Graphics2D g, Point2D.Double head, double t) {
		g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 20f));
		for (int i = 0; i < 3; i++) {
			double phase = (t * 0.6 + i / 3.0) % 1;
			float size = (float) (14 + phase * 12);
			g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, size));
			int alpha = (int) (255 * Math.sin(phase * Math.PI));
			g.setColor(new Color(HALO.getRed(), HALO.getGreen(), HALO.getBlue(), Math.max(0, alpha)));
			g.drawString("z", (float) (head.x + 18 + phase * 30), (float) (head.y - HEAD - phase * 50));
		}
	}

	private static void paintThought(Graphics2D g, Point2D.Double head, double t) {
		g.setStroke(new BasicStroke(2f));
		double[][] dots = { { 16, -HEAD - 6, 4 }, { 26, -HEAD - 18, 6 }, { 40, -HEAD - 36, 13 } };
		int shown = 1 + (int) (t * 2.5) % 3;
		for (int i = 0; i < shown; i++) {
			var dot = circle(head.x + dots[i][0], head.y + dots[i][1], dots[i][2]);
			g.setColor(Color.WHITE);
			g.fill(dot);
			g.setColor(INK);
			g.draw(dot);
		}
		if (shown == 3) {
			g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 16f));
			g.drawString("?", (float) (head.x + 36), (float) (head.y - HEAD - 30));
		}
	}

	private static double[][] limb(double[] from, double a, double la, double b, double lb, int face) {
		double ra = Math.toRadians(a), rb = Math.toRadians(b);
		double[] m = { from[0] + Math.sin(ra) * face * la, from[1] + Math.cos(ra) * la };
		double[] end = { m[0] + Math.sin(rb) * face * lb, m[1] + Math.cos(rb) * lb };
		return new double[][] { from, m, end };
	}

	private static Ellipse2D circle(double cx, double cy, double r) {
		return new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
	}

	private static Path2D star(double cx, double cy, double outer, double inner) {
		Path2D.Double star = new Path2D.Double();
		for (int i = 0; i < 10; i++) {
			double r = i % 2 == 0 ? outer : inner;
			double a = -Math.PI / 2 + i * Math.PI / 5;
			if (i == 0) {
				star.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
			} else {
				star.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
			}
		}
		star.closePath();
		return star;
	}
}
