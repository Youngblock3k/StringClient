package com.stringclient.core.ui;

/**
 * StringClient colours (ARGB). Built for OLED screens: the background is true black, surfaces step up
 * in tiny amounts, and the one accent is a clean blue.
 */
public final class Theme {
	private Theme() {}

	public static final int BG          = 0xFF000000;
	public static final int S1          = 0xFF070709;   // big panels
	public static final int S2          = 0xFF0D0D11;   // cards and rows
	public static final int S3          = 0xFF15151B;   // hover
	public static final int S4          = 0xFF1D1D25;   // selected or pressed

	public static final int LINE        = 0x1AFFFFFF;   // 10% white hairline
	public static final int LINE_HI     = 0x3AFFFFFF;

	public static final int TEXT        = 0xFFF4F4F6;
	public static final int TEXT_DIM    = 0xFF9696A3;
	public static final int TEXT_FAINT  = 0xFF5C5C68;

	public static int ACCENT            = 0xFFE9E3D3;   // string: the warm off-white of thread. Buttons, switches, highlights
	public static int ACCENT_HI         = 0xFFFFFBF0;   // string, lit up
	public static final int ON_ACCENT   = 0xFF0B0B0D;   // text and icons that sit on a string-coloured fill
	public static final int OK          = 0xFF3DDC97;
	public static final int OFF         = 0xFF2A2A33;
	public static final int WHITE       = 0xFFFFFFFF;

	/** Same colour with its alpha multiplied by {@code a} (0..1). */
	public static int alpha(int argb, float a) {
		int na = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 0xFF) * a)));
		return (na << 24) | (argb & 0x00FFFFFF);
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
			| (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
	}
}
