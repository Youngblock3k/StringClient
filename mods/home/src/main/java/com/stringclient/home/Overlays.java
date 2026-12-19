package com.stringclient.home;

import com.stringclient.core.ui.Background;
import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Ease;
import com.stringclient.core.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;

/**
 * Restyles the joining screen and the world loading screen. The vanilla screen keeps doing the work
 * (connecting, loading); the StringClient picture is drawn over it, after it, so it is all you see. The
 * vanilla Cancel button stays where it is, and the pill drawn over it takes the clicks.
 */
final class Overlays {
	private Overlays() {}

	static void init() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			final long born = System.nanoTime();
			if (screen instanceof ConnectScreen cs) {
				ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> joining(g, cs, mx, my, born));
			} else if (screen instanceof LevelLoadingScreen ls) {
				ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> loading(g, ls, mx, my, born));
			}
		});
	}

	private static float fadeIn(long born) { return Ease.outCubic((System.nanoTime() - born) / 450_000_000f); }

	private static void backdrop(GuiGraphics g, Screen s) {
		Backdrop.dimmed(g, s.width, s.height);
	}

	/** The mark in the middle, softly breathing. */
	private static void mark(GuiGraphics g, Screen s, int cy) {
		float pulse = 0.78f + 0.22f * (float) Math.sin(System.nanoTime() / 1_000_000_000.0 * 2.4);
		Draw.pushAlpha(pulse);
		Draw.logo(g, s.width / 2f - 32, cy - 32, 64);
		Draw.popAlpha();
	}

	/** A bar that is either filled to {@code progress}, or (negative) a highlight sliding back and forth. */
	private static void bar(GuiGraphics g, int cx, int y, int w, float progress) {
		int x = cx - w / 2;
		Draw.round(g, x, y, w, 4, 2, Theme.alpha(Theme.WHITE, 0.14f));
		if (progress >= 0f) {
			Draw.round(g, x, y, Math.max(4, w * progress), 4, 2, Theme.ACCENT);
		} else {
			double t = (System.nanoTime() / 1_000_000_000.0) % 1.6 / 1.6;
			float ease = Ease.smooth((float) (t < 0.5 ? t * 2 : (1 - t) * 2));
			int seg = w / 4;
			Draw.round(g, x + (w - seg) * ease, y, seg, 4, 2, Theme.ACCENT);
		}
	}

	/** Top of the vanilla Cancel button: the joining layout is built upward from it so nothing collides. */
	private static int cancelY(Screen s) {
		List<AbstractWidget> buttons = Screens.getButtons(s);
		return buttons.isEmpty() ? s.height / 2 + 70 : buttons.get(buttons.size() - 1).getY();
	}

	private static void cancel(GuiGraphics g, Font font, Screen s, int mx, int my) {
		List<AbstractWidget> buttons = Screens.getButtons(s);
		int x = s.width / 2 - 45, y = s.height / 2 + 70, w = 90, h = 24;
		if (!buttons.isEmpty()) {              // sit exactly on the vanilla button so its clicks still work
			AbstractWidget b = buttons.get(buttons.size() - 1);
			x = b.getX() + (b.getWidth() - w) / 2; y = b.getY() + (b.getHeight() - h) / 2;
		}
		boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
		Draw.card(g, x, y, w, h, 12, hov ? 0xE0202024 : 0xA0000000, hov ? Theme.LINE_HI : Theme.LINE);
		Draw.textCentered(g, font, "Cancel", x + w / 2f, y + 8, 1f, hov ? Theme.WHITE : Theme.TEXT_DIM);
	}

	private static void joining(GuiGraphics g, ConnectScreen cs, int mx, int my, long born) {
		Font font = Minecraft.getInstance().font;
		Draw.resetFade();
		Draw.pushAlpha(fadeIn(born));
		backdrop(g, cs);
		int by = cancelY(cs);
		var server = Minecraft.getInstance().getCurrentServer();
		String what = Recent.joiningName != null ? Recent.joiningName : "the server";
		if (server != null) {                                    // the server's own picture and name, not ours
			what = ServerProbe.nameFor(server.ip, server.name);
			ServerProbe.get(server.ip);
			ServerProbe.tick();
		}
		if (server == null || !ServerIcons.draw(g, server.ip, cs.width / 2 - 32, by - 160, 64)) mark(g, cs, by - 128);
		Draw.textCentered(g, font, "Joining", cs.width / 2f, by - 86, 1f, Theme.TEXT_DIM);
		Draw.textCentered(g, font, Draw.fit(font, what, cs.width - 80), cs.width / 2f, by - 72, 1.8f, Theme.WHITE);
		bar(g, cs.width / 2, by - 40, 200, -1f);
		String status = cs.status == null ? "" : cs.status.getString();
		Draw.textCentered(g, font, status, cs.width / 2f, by - 28, 1f, Theme.TEXT_FAINT);
		cancel(g, font, cs, mx, my);
		Draw.popAlpha();
	}

	private static void loading(GuiGraphics g, LevelLoadingScreen ls, int mx, int my, long born) {
		Font font = Minecraft.getInstance().font;
		Draw.resetFade();
		Draw.pushAlpha(fadeIn(born));
		backdrop(g, ls);
		int cy = ls.height / 2 - 30;
		mark(g, ls, cy - 18);
		float p = Math.max(0f, Math.min(1f, ls.smoothedProgress));
		boolean server = Recent.joiningServer;
		String what = Recent.joiningName != null ? Recent.joiningName : (server ? "the server" : "your world");
		Draw.textCentered(g, font, server ? "Getting into" : "Loading", ls.width / 2f, cy + 28, 1f, Theme.TEXT_DIM);
		Draw.textCentered(g, font, Draw.fit(font, what, ls.width - 80), ls.width / 2f, cy + 42, 1.8f, Theme.WHITE);
		bar(g, ls.width / 2, cy + 68, 220, p);
		String line = p < 0.25f ? "Waking things up" : p < 0.6f ? "Laying out the land" : p < 0.95f ? "Putting on the finishing touches" : "Ready when you are";
		Draw.textCentered(g, font, line + "  \u00B7  " + Math.round(p * 100) + "%", ls.width / 2f, cy + 82, 1f, Theme.TEXT_FAINT);
		Draw.popAlpha();
	}
}
