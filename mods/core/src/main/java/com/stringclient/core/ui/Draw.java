package com.stringclient.core.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/**
 * Everything the StringClient screens draw with: rounded shapes with smooth edges, rings, glows,
 * text and the logo. A fade level set with {@link #pushAlpha} applies to everything drawn after it,
 * which is how whole screens fade in and out.
 */
public final class Draw {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("stringclient-core", "textures/gui/logo.png");
	/** Inter, smoothed by Minecraft's TrueType renderer, instead of the pixel font. */
	private static final Identifier UI_FONT = Identifier.fromNamespaceAndPath("stringclient-core", "ui");
	private static final float[] ALPHA_STACK = new float[16];
	private static int depth = 0;
	private static float fade = 1f;

	private Draw() {}

	// ------------------------------------------------------------------------- fade

	/** Call at the start of a screen's render so a failed earlier frame can never leave things faded. */
	public static void resetFade() { depth = 0; fade = 1f; }

	public static void pushAlpha(float a) {
		if (depth >= ALPHA_STACK.length) return;
		ALPHA_STACK[depth++] = fade;
		fade *= Math.max(0f, Math.min(1f, a));
	}

	public static void popAlpha() {
		if (depth > 0) fade = ALPHA_STACK[--depth];
	}

	private static int tint(int argb) { return fade >= 0.999f ? argb : Theme.alpha(argb, fade); }
	private static boolean invisible(int argb) { return ((argb >>> 24) & 0xFF) < 4; }

	// ------------------------------------------------------------------------- shapes

	public static void fill(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		color = tint(color);
		if (x2 <= x1 || y2 <= y1 || invisible(color)) return;
		g.fill(x1, y1, x2, y2, color);
	}

	/** One pixel row between two fractional x positions; the ends are blended so the edge looks smooth. */
	private static void span(GuiGraphics g, double from, double to, int y, int color) {
		if (to <= from) return;
		int a = (int) Math.floor(from), b = (int) Math.floor(to);
		if (a == b) { fill(g, a, y, a + 1, y + 1, Theme.alpha(color, (float) (to - from))); return; }
		int firstFull = a;
		double cover = 1.0 - (from - a);
		if (cover < 0.999) { fill(g, a, y, a + 1, y + 1, Theme.alpha(color, (float) cover)); firstFull = a + 1; }
		fill(g, firstFull, y, b, y + 1, color);
		double tail = to - b;
		if (tail > 0.001) fill(g, b, y, b + 1, y + 1, Theme.alpha(color, (float) tail));
	}

	/** How far in the corner arc sits on a row that is {@code row} pixels below the top edge. */
	private static double cut(int r, int row) {
		double dy = r - row - 0.5;
		return r - Math.sqrt(Math.max(0, r * (double) r - dy * dy));
	}

	// Rounded corners are small cached textures (a whole circle of smooth coverage), so a card costs a
	// handful of draws however big it is, instead of one draw per pixel row.
	private static final java.util.Map<Long, Identifier> CORNERS = new java.util.HashMap<>();

	private static Identifier corner(int rq, int tq) {
		long key = ((long) rq << 20) | tq;
		Identifier id = CORNERS.get(key);
		if (id != null) return id;
		int n = rq * 2;
		var tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "StringClient corner", n, n, false);
		var img = tex.getPixels();
		if (img != null) {
			for (int py = 0; py < n; py++) for (int px = 0; px < n; px++) {
				int hit = 0;
				for (int sy = 0; sy < 4; sy++) for (int sx = 0; sx < 4; sx++) {
					double dx = px + (sx + 0.5) / 4 - rq, dy = py + (sy + 0.5) / 4 - rq, d = Math.sqrt(dx * dx + dy * dy);
					if (d <= rq && (tq == 0 || d >= rq - tq)) hit++;
				}
				img.setPixelABGR(px, py, ((hit * 255 / 16) << 24) | 0x00FFFFFF);
			}
			tex.upload();
		}
		id = Identifier.fromNamespaceAndPath("stringclient-core", "dynamic/corner_" + rq + "_" + tq);
		net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id, tex);
		CORNERS.put(key, id);
		return id;
	}

	/** The four rounded corners of a box, in real pixels. {@code t} == 0 fills them, otherwise a ring {@code t} thick. */
	private static void corners(GuiGraphics g, int x, int y, int w, int h, int r, int t, int color) {
		color = tint(color);
		int rq = r > 48 ? Math.max(8, Math.round(r / 8f) * 8) : r;
		int tq = t == 0 ? 0 : Math.max(1, Math.min(rq, Math.round(t * rq / (float) r)));
		Identifier id = corner(rq, tq);
		int n = rq * 2;
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, r, r, rq, rq, n, n, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x + w - r, y, (float) rq, 0f, r, r, rq, rq, n, n, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y + h - r, 0f, (float) rq, r, r, rq, rq, n, n, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x + w - r, y + h - r, (float) rq, (float) rq, r, r, rq, rq, n, n, color);
	}

	public static void round(GuiGraphics g, float fx, float fy, float fw, float fh, int r, int color) {
		int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
		if (w <= 0 || h <= 0 || invisible(tint(color))) return;
		r = Math.max(0, Math.min(radius(r, w, h), Math.min(w, h) / 2));
		int s = scaleOf(g);                       // work in real screen pixels so curves get smooth edges
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		x *= s; y *= s; w *= s; h *= s; r *= s;
		if (r == 0) { fill(g, x, y, x + w, y + h, color); }
		else {
			fill(g, x, y + r, x + w, y + h - r, color);
			fill(g, x + r, y, x + w - r, y + r, color);
			fill(g, x + r, y + h - r, x + w - r, y + h, color);
			corners(g, x, y, w, h, r, 0, color);
		}
		g.pose().popMatrix();
	}

	/** Real screen pixels per unit right now: the GUI scale times any scaling already on the matrix. */
	public static int pixelScale(GuiGraphics g) { return scaleOf(g); }

	private static int scaleOf(GuiGraphics g) { return Math.max(1, Math.round(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale() * g.pose().m00())); }

	/** Outline of a rounded rectangle, {@code t} pixels thick. */
	public static void ring(GuiGraphics g, float fx, float fy, float fw, float fh, int r, int t, int color) {
		int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
		if (w <= 2 * t || h <= 2 * t || invisible(tint(color))) return;
		r = Math.max(0, Math.min(radius(r, w, h), Math.min(w, h) / 2));
		int s = scaleOf(g);
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		x *= s; y *= s; w *= s; h *= s; r *= s; t *= s;
		fill(g, x + r, y, x + w - r, y + t, color);
		fill(g, x + r, y + h - t, x + w - r, y + h, color);
		fill(g, x, y + r, x + t, y + h - r, color);
		fill(g, x + w - t, y + r, x + w, y + h - r, color);
		if (r > 0) corners(g, x, y, w, h, r, Math.min(t, r), color);
		g.pose().popMatrix();
	}

	/** Draws a square piece of a texture as a smooth-edged circle ({@code size} GUI units across). */
	public static void circleBlit(GuiGraphics g, Identifier tex, int u, int v, int src, int texW, int texH, int x, int y, int size, int color) {
		color = tint(color);
		int s = scaleOf(g);
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		int px = x * s, py = y * s, ps = size * s;
		float r = ps / 2f - 0.6f * s;
		int rows = Math.min(ps, 36);               // enough rows to look round, few enough to stay fast
		for (int rr = 0; rr < rows; rr++) {
			int row = rr * ps / rows, rowH = Math.max(1, (rr + 1) * ps / rows - row);
			float dy = row + rowH / 2f - ps / 2f;
			float half = (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
			int w = Math.round(half * 2f);
			if (w <= 0) continue;
			int left = Math.round(ps / 2f - half);
			int sv = v + Math.min(src - 1, row * src / ps), su = u + Math.min(src - 1, left * src / ps);
			int sw = Math.max(1, Math.min(src, w * src / ps));
			g.blit(RenderPipelines.GUI_TEXTURED, tex, px + left, py + row, (float) su, (float) sv, w, rowH, sw, 1, texW, texH, color);
		}
		g.pose().popMatrix();
		ring(g, x, y, size, size, size / 2, 1, 0xFF000000);       // hides the edge so the circle looks smooth
	}

	/** A filled rounded rectangle with a hairline outline: the standard StringClient surface. */
	public static void card(GuiGraphics g, float x, float y, float w, float h, int r, int fill, int border) {
		round(g, x, y, w, h, r, fill);
		ring(g, x, y, w, h, r, 1, border);
	}

	/** Soft light around a rounded rectangle: layers that fade out. */
	public static void glow(GuiGraphics g, float x, float y, float w, float h, int r, int color, int spread, float strength) {
		for (int i = spread; i >= 1; i--) {
			float k = 1f - i / (float) (spread + 1);
			round(g, x - i, y - i, w + i * 2, h + i * 2, r + i, Theme.alpha(color, strength * k * k * 0.45f));
		}
	}

	// ------------------------------------------------------------------------- text

	private static Identifier font() {
		return switch (Prefs.font()) {
			case 1 -> Identifier.withDefaultNamespace("default");
			case 2 -> Identifier.withDefaultNamespace("uniform");
			default -> UI_FONT;
		};
	}

	static void fontChanged() { STYLED.clear(); }

	/** Your corner choice. Circles and pills stay round: only the corners of larger boxes change. */
	private static int radius(int r, int w, int h) {
		return r * 2 >= Math.min(w, h) - 1 ? r : Math.round(r * Prefs.cornerScale());
	}

	/** Text in the StringClient font. */
	public static Component styled(String s) {
		Component c = STYLED.get(s);
		if (c == null) {
			if (STYLED.size() > 600) STYLED.clear();          // text changes rarely: reuse instead of rebuilding every frame
			c = Component.literal(s).withStyle(st -> st.withFont(new FontDescription.Resource(font())));
			STYLED.put(s, c);
		}
		return c;
	}
	private static final java.util.Map<String, Component> STYLED = new java.util.HashMap<>();

	/** Width of {@code s} in the StringClient font. Use this, not {@code font.width}, when laying out. */
	public static int width(Font font, String s) { return font.width(styled(s)); }

	public static void text(GuiGraphics g, Font font, String s, float x, float y, float scale, int color, boolean shadow) {
		color = tint(color);
		if (invisible(color) || s.isEmpty()) return;   // near-zero alpha would turn fully opaque in the vanilla font renderer
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font, styled(s), 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void text(GuiGraphics g, Font font, String s, float x, float y, int color) { text(g, font, s, x, y, 1f, color, false); }

	public static void textCentered(GuiGraphics g, Font font, String s, float cx, float y, float scale, int color) {
		text(g, font, s, cx - width(font, s) * scale / 2f, y, scale, color, false);
	}

	public static void textRight(GuiGraphics g, Font font, String s, float right, float y, int color) {
		text(g, font, s, right - width(font, s), y, 1f, color, false);
	}

	/** Cuts text to fit a width, ending in "..." when it had to. */
	public static String fit(Font font, String s, int maxWidth) {
		if (width(font, s) <= maxWidth) return s;
		int limit = Math.max(0, maxWidth - width(font, "..."));
		int n = s.length();
		while (n > 0 && width(font, s.substring(0, n)) > limit) n--;
		return s.substring(0, n) + "...";
	}

	/** Splits text into lines no wider than {@code maxWidth}, breaking at spaces. */
	public static java.util.List<String> wrap(Font font, String s, int maxWidth) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : s.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && width(font, test) > maxWidth) { lines.add(line.toString()); line = new StringBuilder(word); }
			else line = new StringBuilder(test);
		}
		if (!line.isEmpty()) lines.add(line.toString());
		return lines;
	}

	// ------------------------------------------------------------------------- brand and backdrop

	/** The round night-sky logo. */
	public static void badge(GuiGraphics g, int x, int y, int size) {
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("stringclient-core", "textures/gui/badge.png"), x, y, 0f, 0f, size, size, 256, 256, 256, 256);
	}

	/** The StringClient mark. */
	public static void logo(GuiGraphics g, float x, float y, int size) {
		int c = tint(Theme.WHITE);
		if (invisible(c)) return;
		g.blit(RenderPipelines.GUI_TEXTURED, LOGO, Math.round(x), Math.round(y), 0f, 0f, size, size, 128, 128, 128, 128, c);
	}

	/**
	 * Pure black for OLED, with the faintest blue lift at the top. {@code inWorld} lets a trace of the
	 * game show through behind it.
	 */
	public static void backdrop(GuiGraphics g, int w, int h, boolean inWorld) {
		g.fill(0, 0, w, h, inWorld ? 0xF2000000 : Theme.BG);
		g.fillGradient(0, 0, w, Math.round(h * 0.45f), Theme.alpha(Theme.WHITE, 0.035f), 0x00000000);
	}

	/** Fades the edge of a scrolling area into {@code color} so content dissolves instead of being cut. */
	public static void fadeEdge(GuiGraphics g, int x1, int y1, int x2, int y2, int color, boolean top) {
		int solid = tint(color);
		int clear = Theme.alpha(color, 0f);
		if (top) g.fillGradient(x1, y1, x2, y2, solid, clear); else g.fillGradient(x1, y1, x2, y2, clear, solid);
	}
}
