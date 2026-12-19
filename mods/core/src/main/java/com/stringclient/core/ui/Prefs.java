package com.stringclient.core.ui;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** What you picked when you first opened StringClient: colour, font, corners and the optional extras. */
public final class Prefs {
	private Prefs() {}

	public static final String[] COLOUR_NAMES = {"String", "Snow", "Mint", "Rose", "Gold"};
	public static final int[] COLOURS = {0xFFE9E3D3, 0xFFF2F4F8, 0xFF9BE8C4, 0xFFF4AFC4, 0xFFF2CC6B};
	public static final String[] FONT_NAMES = {"Smooth", "Pixel", "Unicode"};
	public static final String[] CORNER_NAMES = {"StringClient", "Normal", "Minecraft"};
	private static final float[] CORNER_SCALE = {1f, 0.55f, 0.15f};

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("prefs.properties");
	private static int colour, font, corners;
	/** True once the welcome questions have been answered. */
	private static boolean welcomed;
	/** Now playing, play time, your last spot and Discover. Off if you declined them. */
	private static boolean extras = true;

	private static boolean clothCapes, stringCape = true;

	static {
		try (InputStream in = Files.newInputStream(FILE)) {
			Properties p = new Properties();
			p.load(in);
			colour = pick(p.getProperty("colour"), COLOURS.length);
			font = pick(p.getProperty("font"), FONT_NAMES.length);
			corners = pick(p.getProperty("corners"), CORNER_NAMES.length);
			welcomed = Boolean.parseBoolean(p.getProperty("welcomed"));
			extras = !"false".equals(p.getProperty("extras"));
			clothCapes = "true".equals(p.getProperty("clothCapes"));
			stringCape = !"false".equals(p.getProperty("stringCape"));
		} catch (Exception ignored) { /* first launch */ }
		applyColour();
	}

	private static int pick(String s, int n) {
		try { return Math.max(0, Math.min(n - 1, Integer.parseInt(s))); } catch (Exception e) { return 0; }
	}

	private static void applyColour() {
		Theme.ACCENT = COLOURS[colour];
		Theme.ACCENT_HI = Theme.mix(COLOURS[colour], 0xFFFFFFFF, 0.55f);
	}

	/** Loads your choices; call once at start-up. */
	public static void load() { /* the static block does the work */ }

	public static int colour() { return colour; }
	public static int font() { return font; }
	public static int corners() { return corners; }
	public static boolean welcomed() { return welcomed; }
	public static boolean extras() { return extras; }
	public static boolean clothCapes() { return clothCapes; }
	public static boolean stringCape() { return stringCape; }
	public static void setClothCapes(boolean on) { clothCapes = on; save(); }
	public static void setStringCape(boolean on) { stringCape = on; save(); }
	public static float cornerScale() { return CORNER_SCALE[corners]; }

	public static void setColour(int i) { colour = i; applyColour(); save(); }
	public static void setFont(int i) { font = i; Draw.fontChanged(); save(); }
	public static void setCorners(int i) { corners = i; save(); }
	public static void setExtras(boolean on) { extras = on; save(); }
	public static void setWelcomed(boolean done) { welcomed = done; save(); }

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Properties p = new Properties();
			p.setProperty("colour", Integer.toString(colour));
			p.setProperty("font", Integer.toString(font));
			p.setProperty("corners", Integer.toString(corners));
			p.setProperty("welcomed", Boolean.toString(welcomed));
			p.setProperty("extras", Boolean.toString(extras));
			p.setProperty("clothCapes", Boolean.toString(clothCapes));
			p.setProperty("stringCape", Boolean.toString(stringCape));
			try (OutputStream out = Files.newOutputStream(FILE)) { p.store(out, "StringClient: your choices"); }
		} catch (Exception e) { System.err.println("[StringClient] could not save your choices: " + e); }
	}
}
