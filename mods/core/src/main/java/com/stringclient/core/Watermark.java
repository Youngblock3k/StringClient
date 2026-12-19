package com.stringclient.core;

import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;

/** A small mark and name in the bottom-right corner of menus. Not in the pause menu or chat. */
final class Watermark {
	private Watermark() {}

	static void init() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			// the StringClient screens already carry their own branding
			if (screen.getClass().getName().startsWith("com.stringclient") || screen instanceof PauseScreen || screen instanceof ChatScreen) return;
			ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> {
				Draw.resetFade();
				Font font = s.getFont();
				int y = s.height - 12;
				int x = s.width - Math.round(Draw.width(font, "STRINGCLIENT") * 0.85f) - 6;
				Draw.badge(g, x - 15, y - 2, 12);
				Draw.text(g, font, "STRINGCLIENT", x, y, 0.85f, Theme.WHITE, true);
			});
		});
	}
}
