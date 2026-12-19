package com.stringclient.core.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Icons drawn once with Java2D (anti-aliased, round line caps) into small white textures, then tinted when
 * drawn. They stay crisp at any GUI scale, unlike icons built from pixel-aligned rectangles.
 */
public final class IconArt {
	private IconArt() {}

	private static final int N = 128;
	private static final Map<String, Identifier> CACHE = new HashMap<>();

	public static final String GEAR = "gear", THEME = "theme", REFRESH = "refresh", SORT = "sort", GRID = "grid", LIST = "list", WINDOW = "window";
	public static final int EMOTES = 8;
	public static String emote(int i) { return "emote" + i; }

	/** Draws the icon {@code size} GUI units wide with its top-left at (x, y), tinted {@code color}. */
	public static void draw(GuiGraphics g, String id, float x, float y, float size, int color) {
		Identifier tex = CACHE.computeIfAbsent(id, IconArt::make);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, Math.round(x), Math.round(y), 0f, 0f, Math.round(size), Math.round(size), N, N, N, N, color);
	}

	private static Identifier make(String id) {
		BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setColor(java.awt.Color.WHITE);
		g.scale(N / 96.0, N / 96.0);
		if (id.equals(GEAR)) gear(g);
		else if (id.equals(THEME)) picture(g);
		else if (id.equals(REFRESH)) refresh(g);
		else if (id.equals(SORT)) sortBars(g);
		else if (id.equals(GRID)) grid(g);
		else if (id.equals(LIST)) rows(g);
		else if (id.equals(WINDOW)) window(g);
		else figure(g, Integer.parseInt(id.substring(5)));
		g.dispose();

		DynamicTexture t = new DynamicTexture(() -> "StringClient icon " + id, N, N, false);
		NativeImage px = t.getPixels();
		for (int yy = 0; yy < N; yy++) for (int xx = 0; xx < N; xx++) {
			int a = img.getRGB(xx, yy) >>> 24;
			px.setPixelABGR(xx, yy, (a << 24) | 0xFFFFFF);
		}
		t.upload();
		Identifier rl = Identifier.fromNamespaceAndPath("stringclient-core", "dynamic/icon/" + id);
		Minecraft.getInstance().getTextureManager().register(rl, t);
		return rl;
	}

	/** A framed landscape: sun and two hills. */
	private static void picture(Graphics2D g) {
		g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new RoundRectangle2D.Double(8, 14, 80, 68, 22, 22));
		g.fill(new Ellipse2D.Double(26, 28, 16, 16));
		line(g, 16, 74, 38, 54, 50, 64, 66, 46, 82, 62);
	}

	private static BasicStroke pen() { return new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); }

	private static void refresh(Graphics2D g) {
		g.setStroke(pen());
		g.draw(new Arc2D.Double(18, 18, 60, 60, 40, 290, Arc2D.OPEN));
		line(g, 76, 14, 73, 34, 54, 32);
	}

	private static void sortBars(Graphics2D g) {
		g.setStroke(pen());
		line(g, 14, 26, 82, 26);
		line(g, 14, 48, 60, 48);
		line(g, 14, 70, 38, 70);
	}

	private static void grid(Graphics2D g) {
		for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) g.fill(new RoundRectangle2D.Double(12 + x * 40, 12 + y * 40, 32, 32, 10, 10));
	}

	private static void rows(Graphics2D g) {
		for (int y = 0; y < 3; y++) g.fill(new RoundRectangle2D.Double(12, 14 + y * 26, 72, 17, 10, 10));
	}

	private static void window(Graphics2D g) {
		g.setStroke(pen());
		g.draw(new RoundRectangle2D.Double(11, 16, 74, 64, 14, 14));
		line(g, 11, 34, 85, 34);
	}

	private static void gear(Graphics2D g) {
		Area a = new Area(new Ellipse2D.Double(48 - 28, 48 - 28, 56, 56));
		for (int i = 0; i < 8; i++) {
			AffineTransform at = AffineTransform.getRotateInstance(i * Math.PI / 4, 48, 48);
			a.add(new Area(at.createTransformedShape(new RoundRectangle2D.Double(48 - 8, 48 - 42, 16, 22, 6, 6))));
		}
		a.subtract(new Area(new Ellipse2D.Double(48 - 12, 48 - 12, 24, 24)));
		g.fill(a);
	}

	private static void line(Graphics2D g, double... p) {
		Path2D path = new Path2D.Double();
		path.moveTo(p[0], p[1]);
		for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
		g.draw(path);
	}

	/** A stick figure, one pose per emote. */
	private static void figure(Graphics2D g, int id) {
		g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		double dy = id == 2 ? -8 : 0;                                // the jump lifts the whole figure
		g.translate(0, dy);
		if (id == 6) {                                                // bow: torso tipped forward
			g.fill(new Ellipse2D.Double(66 - 9, 30 - 9, 18, 18));
			line(g, 38, 62, 60, 42);
			line(g, 38, 62, 30, 86); line(g, 38, 62, 48, 86);
			line(g, 60, 44, 64, 64);
		} else {
			g.fill(new Ellipse2D.Double(48 - 9, 16 - 9, 18, 18));
			line(g, 48, 28, 48, 58);                                  // body
			switch (id) {
				case 1 -> { line(g, 38, 84, 48, 58, 60, 78); }
				case 4 -> { line(g, 40, 84, 48, 58, 56, 84); }
				default -> { line(g, 38, 86, 48, 58, 58, 86); }
			}
		}
		switch (id) {
			case 0 -> { line(g, 48, 36, 34, 54); line(g, 48, 36, 64, 30, 70, 12);   // wave
				g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(new Arc2D.Double(66, 0, 20, 22, -60, 120, Arc2D.OPEN)); }
			case 1 -> { line(g, 48, 36, 28, 30, 22, 12); line(g, 48, 36, 68, 46, 76, 28); }   // dance
			case 2 -> { line(g, 48, 36, 30, 22); line(g, 48, 36, 66, 22);
				g.translate(0, -dy);
				g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				line(g, 34, 92, 62, 92); }
			case 3 -> { line(g, 48, 36, 28, 12); line(g, 48, 36, 68, 12); }                  // cheer
			case 4 -> { line(g, 48, 36, 36, 50); line(g, 48, 36, 60, 50);                     // spin
				g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(new Arc2D.Double(6, 6, 84, 84, 40, 260, Arc2D.OPEN));
				Path2D head = new Path2D.Double();
				head.moveTo(76, 14); head.lineTo(82, 30); head.lineTo(66, 28);
				g.draw(head); }
			case 5 -> { line(g, 48, 36, 34, 54); line(g, 48, 36, 84, 36); }                   // point
			case 6 -> { /* arms hang, drawn above */ }
			default -> { line(g, 48, 36, 30, 40, 26, 20); line(g, 48, 36, 66, 40, 70, 20); }   // flex
		}
	}
}
