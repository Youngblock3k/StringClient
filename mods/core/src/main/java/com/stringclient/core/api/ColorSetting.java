package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A colour picked from a row of swatches, or "rainbow", which slowly cycles through the hues. */
public class ColorSetting extends Setting<Integer> {
	/** Stored value that means rainbow. */
	public static final int RAINBOW = 0;
	public static final int[] PALETTE = {
		0xFFFFFFFF, 0xFFE9E3D3, 0xFFFF5F5F, 0xFFFFA94D, 0xFFFFE066, 0xFF69DB7C, 0xFF63E6D6, 0xFF74A9FF, 0xFFB197FC, 0xFFFF8AD8, 0xFF8E8E93, 0xFF000000
	};

	public ColorSetting(String id, String name, String description, int def) { super(id, name, description, def); }

	/** The colour to draw with right now (rainbow resolves to the current hue). */
	public int resolve() {
		if (value != RAINBOW) return value;
		float hue = (System.nanoTime() / 1_000_000L % 6000L) / 6000f;
		hue = Math.round(hue * 48f) / 48f;                       // a few dozen steps keeps the text cache small
		return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55f, 1f) & 0xFFFFFF;
	}

	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = j.getAsInt(); }
	@Override public String display() { return value == RAINBOW ? "Rainbow" : String.format("#%06X", value & 0xFFFFFF); }
}
