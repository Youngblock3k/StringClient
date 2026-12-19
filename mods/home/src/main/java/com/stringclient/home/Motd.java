package com.stringclient.home;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * A server's message of the day. Servers pad their lines with spaces to centre them for the vanilla
 * list, which pushes them sideways anywhere else, so the padding is removed and each line is centred
 * (or left aligned) here, shrinking to fit rather than being cut off.
 */
final class Motd {
	private Motd() {}

	private record Glyph(Style style, int code) {}

	static void draw(GuiGraphics g, Font font, Component motd, int x, int y, int w, int maxLines, boolean centred) {
		int drawn = 0;
		for (var raw : font.getSplitter().splitLines(motd, 100_000, Style.EMPTY)) {
			if (drawn >= maxLines) return;
			List<Glyph> chars = new ArrayList<>();
			Language.getInstance().getVisualOrder(raw).accept((i, style, code) -> { chars.add(new Glyph(style, code)); return true; });
			while (!chars.isEmpty() && Character.isWhitespace(chars.getFirst().code())) chars.removeFirst();
			while (!chars.isEmpty() && Character.isWhitespace(chars.getLast().code())) chars.removeLast();
			if (chars.isEmpty()) continue;
			FormattedCharSequence line = FormattedCharSequence.composite(chars.stream()
				.map(c -> FormattedCharSequence.codepoint(c.code(), c.style())).toList());
			int lw = font.width(line);
			float s = Math.min(1f, w / (float) lw);
			g.pose().pushMatrix();
			g.pose().translate(centred ? x + (w - lw * s) / 2f : x, y + drawn * 11);
			g.pose().scale(s, s);
			g.drawString(font, line, 0, 0, 0xFFFFFFFF, true);
			g.pose().popMatrix();
			drawn++;
		}
	}
}
