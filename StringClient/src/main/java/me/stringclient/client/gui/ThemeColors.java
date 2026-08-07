package me.stringclient.client.gui;

/**
 * Color palette lifted directly from the Electron launcher's theme (src/App.tsx
 * inline styles, src/index.css). Keep this in sync if the launcher theme
 * changes — this is the single place the overlay's look is defined.
 */
public final class ThemeColors {
	private ThemeColors() {}

	public static final float[] WINDOW_BG = rgba(0x0b, 0x0b, 0x12, 0.96f);
	public static final float[] PANEL_BG = rgba(255, 255, 255, 0.04f);
	public static final float[] PANEL_BG_HOVER = rgba(255, 255, 255, 0.07f);
	public static final float[] BORDER = rgba(255, 255, 255, 0.08f);
	public static final float[] TEXT = rgba(255, 255, 255, 0.85f);
	public static final float[] TEXT_DIM = rgba(255, 255, 255, 0.40f);
	public static final float[] ACCENT = rgba(0x4a, 0xde, 0x80, 1f);       // launcher instance-color green
	public static final float[] ACCENT_BG = rgba(0x4a, 0xde, 0x80, 0.16f);
	public static final float[] ACCENT_DIM = rgba(0x4a, 0xde, 0x80, 0.25f);
	public static final float[] DANGER = rgba(0xff, 0x6b, 0x6b, 1f);       // console "error" color

	public static final float ROUNDING = 12f;
	public static final float ROUNDING_SM = 8f;

	private static float[] rgba(int r, int g, int b, float a) {
		return new float[] { r / 255f, g / 255f, b / 255f, a };
	}
}
