package com.stringclient.core.api;

import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A small HUD readout (label + value) with every look-and-feel option a player could want: colours,
 * background, border, rounding, padding, size, shadow, label text and a toggle key. FPS, Coordinates and
 * Clock are each one of these, shipped as their own jar.
 */
public final class ReadoutHud {
	public final StringMod mod;
	private final String id, name;
	private final float x, y;

	private final KeybindSetting toggleKey;
	private final BoolSetting showLabel, shadow, background, border;
	private final TextSetting labelText;
	private final ColorSetting textColor, labelColor, bgColor, borderColor;
	private final IntSetting bgOpacity, rounding, padding, size;

	public ReadoutHud(String id, String name, String glyph, String description, float x, float y, String defaultLabel) {
		this.id = id; this.name = name; this.x = x; this.y = y;
		mod = StringMod.builder("stringclient-" + id, name).description(description).category("HUD").icon(Icons.HUD).glyph(glyph).version("1.0.0").build();
		toggleKey = mod.add(new KeybindSetting("toggleKey", "Toggle key", "Press this key in game to show or hide the readout. Click, then press a key. Backspace clears it.", -1));
		toggleKey.onPress(mod::toggle);
		showLabel = mod.add(new BoolSetting("showLabel", "Show label", "The small word in front of the value.", true));
		labelText = mod.add(new TextSetting("labelText", "Label text", "What the label says. Click, type, press Enter.", defaultLabel, 14));
		textColor = mod.add(new ColorSetting("textColor", "Text colour", "The colour of the value.", 0xFFFFFFFF));
		labelColor = mod.add(new ColorSetting("labelColor", "Label colour", "The colour of the label.", 0xFF8E8E93));
		shadow = mod.add(new BoolSetting("shadow", "Text shadow", "A soft shadow under the text. Handy with no background.", false));
		background = mod.add(new BoolSetting("background", "Background", "A pill behind the readout so it stays easy to read.", true));
		bgColor = mod.add(new ColorSetting("bgColor", "Background colour", "The colour of the pill.", 0xFF000000));
		bgOpacity = mod.add(new IntSetting("bgOpacity", "Background opacity", "How solid the pill is, in percent.", 72, 0, 100, 1));
		border = mod.add(new BoolSetting("border", "Outline", "A thin outline around the pill.", true));
		borderColor = mod.add(new ColorSetting("borderColor", "Outline colour", "The colour of the outline.", 0xFF8E8E93));
		rounding = mod.add(new IntSetting("rounding", "Corner rounding", "How round the corners are.", 8, 0, 12, 1));
		padding = mod.add(new IntSetting("padding", "Padding", "Space between the text and the edge of the pill.", 5, 1, 10, 1));
		size = mod.add(new IntSetting("size", "Text size", "Make the whole readout bigger or smaller, in percent.", 100, 60, 200, 5));
	}

	/** Finishes the mod: {@code value} is the text (may have several lines), {@code valueColor} returns 0 or a colour that overrides the text colour. */
	public StringMod bind(Supplier<String> value, IntSupplier valueColor) {
		mod.add(new Element(id, name, x, y, value, valueColor));
		StringApi.register(mod);
		return mod;
	}

	private final class Element extends HudElement {
		private final Supplier<String> value;
		private final IntSupplier valueColor;

		Element(String id, String name, float x, float y, Supplier<String> value, IntSupplier valueColor) {
			super(id, name, x, y);
			this.value = value;
			this.valueColor = valueColor;
		}

		private Font font() { return Minecraft.getInstance().font; }
		private String[] lines() { return value.get().split("\n"); }
		private String label() { return showLabel.get() && !labelText.get().isEmpty() ? labelText.get() : ""; }
		private int padX() { return padding.get() * 2 + 1; }
		private float k() { return size.get() / 100f; }

		private int rawWidth() {
			Font f = font();
			String[] ls = lines();
			String lab = label();
			int widest = 0;
			for (String l : ls) widest = Math.max(widest, f.width(l));
			if (ls.length == 1) return padX() * 2 + (lab.isEmpty() ? 0 : f.width(lab) + 6) + widest;
			return padX() * 2 + Math.max(widest, f.width(lab));
		}

		private int rawHeight() {
			String[] ls = lines();
			int rows = ls.length + (ls.length > 1 && !label().isEmpty() ? 1 : 0);
			return padding.get() * 2 + 8 + (rows - 1) * 11;
		}

		@Override public int width() { return Math.round(rawWidth() * k()); }
		@Override public int height() { return Math.round(rawHeight() * k()); }

		@Override
		public void render(GuiGraphics g, boolean editing) {
			Font f = font();
			g.pose().scale(k(), k());
			int w = rawWidth(), h = rawHeight();
			boolean sh = shadow.get();
			if (background.get()) {
				int fill = (Math.round(bgOpacity.get() * 2.55f) << 24) | (bgColor.get() == ColorSetting.RAINBOW ? 0 : bgColor.get() & 0xFFFFFF);
				int line = border.get() ? borderColor.resolve() & 0x00FFFFFF | 0x66000000 : 0x00000000;
				Draw.card(g, 0, 0, w, h, rounding.get(), fill, line);
			}
			String[] ls = lines();
			String lab = label();
			int vc = valueColor.getAsInt();
			int tc = vc != 0 ? vc : textColor.resolve();
			int lc = labelColor.resolve();
			int px = padX(), py = padding.get();
			if (ls.length == 1) {
				int tx = px;
				if (!lab.isEmpty()) { Draw.text(g, f, lab, tx, py, 1f, lc, sh); tx += f.width(lab) + 6; }
				Draw.text(g, f, ls[0], tx, py, 1f, tc, sh);
			} else {
				int ty = py;
				if (!lab.isEmpty()) { Draw.text(g, f, lab, px, ty, 1f, lc, sh); ty += 11; }
				for (String l : ls) { Draw.text(g, f, l, px, ty, 1f, tc, sh); ty += 11; }
			}
		}
	}
}
