package com.stringclient.core.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small vector icons drawn from rounded rectangles, so they stay sharp at any size and take the
 * colour you give them. Each one is designed on a 16 x 16 grid.
 */
public final class Icons {
	private Icons() {}

	public static final String GRID = "grid", HUD = "hud", HOME = "home", SERVER = "server", CLOSE = "close", CARDS = "cards", SIDEBAR = "sidebar", SEARCH = "search", MUSIC = "music", PLAY = "play", COG = "cog";

	/** Draws icon {@code id} with its top-left corner at (x, y), {@code size} GUI pixels wide. Unknown ids draw {@code fallback}. */
	public static void draw(GuiGraphics g, Font font, String id, String fallback, float x, float y, float size, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		float k = size / 16f;
		g.pose().scale(k, k);
		switch (id) {
			case GRID -> {
				Draw.round(g, 1, 1, 6, 6, 2, color);
				Draw.round(g, 9, 1, 6, 6, 2, color);
				Draw.round(g, 1, 9, 6, 6, 2, color);
				Draw.round(g, 9, 9, 6, 6, 2, color);
			}
			case HUD -> {
				Draw.ring(g, 0, 2, 16, 12, 3, 1, color);
				Draw.round(g, 3, 5, 5, 2, 1, color);
				Draw.round(g, 3, 9, 9, 2, 1, color);
			}
			case HOME -> {
				for (int j = 0; j < 7; j++) Draw.fill(g, 8 - (j + 1), 1 + j, 8 + (j + 1), 2 + j, color);
				Draw.round(g, 3, 8, 10, 7, 1, color);
				Draw.fill(g, 7, 11, 9, 15, 0xFF000000);
			}
			case SERVER -> {
				Draw.round(g, 1, 1, 14, 4, 2, color);
				Draw.round(g, 1, 6, 14, 4, 2, color);
				Draw.round(g, 1, 11, 14, 4, 2, color);
				Draw.fill(g, 11, 2, 13, 4, 0xFF000000);
				Draw.fill(g, 11, 7, 13, 9, 0xFF000000);
				Draw.fill(g, 11, 12, 13, 14, 0xFF000000);
			}
			case CARDS -> {
				Draw.round(g, 0, 5, 3, 6, 1, Theme.alpha(color, 0.55f));
				Draw.round(g, 4, 2, 8, 12, 2, color);
				Draw.round(g, 13, 5, 3, 6, 1, Theme.alpha(color, 0.55f));
			}
			case SIDEBAR -> {
				Draw.round(g, 0, 1, 5, 14, 2, color);
				Draw.round(g, 7, 1, 9, 6, 2, color);
				Draw.round(g, 7, 9, 9, 6, 2, color);
			}
			case CLOSE -> {
				for (int i = 3; i <= 12; i++) {
					Draw.fill(g, i, i, i + 2, i + 1, color);
					Draw.fill(g, i, 15 - i, i + 2, 16 - i, color);
				}
			}
			case SEARCH -> {
				Draw.ring(g, 1, 1, 10, 10, 5, 2, color);
				for (int i = 0; i < 4; i++) Draw.fill(g, 10 + i, 10 + i, 12 + i, 12 + i, color);
			}
			case MUSIC -> {
				Draw.round(g, 1, 9, 7, 6, 3, color);
				Draw.round(g, 7, 1, 2, 11, 1, color);
				Draw.round(g, 8, 1, 7, 4, 2, color);
			}
			case PLAY -> {
				for (int j = 0; j < 14; j++) {
					int w = Math.round(10 * (1f - Math.abs(j - 6.5f) / 6.5f)) + 1;
					Draw.fill(g, 4, 1 + j, 4 + w, 2 + j, color);
				}
			}
			case COG -> IconArt.draw(g, IconArt.GEAR, 0, 0, 16, color);
			default -> {
				String s = fallback == null || fallback.isEmpty() ? "?" : fallback;
				Draw.text(g, font, s, 8 - Draw.width(font, s) / 2f, 4, 1f, color, false);
			}
		}
		g.pose().popMatrix();
	}
}
