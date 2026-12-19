package com.stringclient.home;

import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * The StringClient pause menu and settings window. The vanilla buttons keep doing the work (so nothing can
 * behave differently); they are made invisible, moved where we want them, and drawn our own way.
 */
final class PauseStyle {
	private PauseStyle() {}

	static void init() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (Compat.uiMod()) return;
			if (screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
				Screens.getButtons(screen).add(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("Card view"), b -> {
					ServersScreen.saveLayout(0);
					mc.setScreen(new ServersScreen(new HomeScreen()));
				}).bounds(w - 90, 6, 84, 20).build());
				return;
			}
			if (screen instanceof PauseScreen) { pause(screen); return; }
			if (screen instanceof OptionsScreen) { settings(screen); return; }
			if (screen instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen
					|| screen instanceof net.minecraft.client.gui.screens.worldselection.EditWorldScreen) {
				ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> {
					if (Compat.foreign(Screens.getButtons(s))) return;
					Draw.resetFade();
					for (AbstractWidget wd : Screens.getButtons(s)) {       // tabs add widgets later, so look every frame
						if (!styled(wd)) continue;
						wd.setAlpha(0f);
						if (wd.visible) pill(s, g, wd, false);
					}
				});
			}
		});
	}

	private static boolean styled(AbstractWidget w) {
		return (w instanceof AbstractButton && !(w instanceof Checkbox) || w instanceof AbstractSliderButton) && !w.getMessage().getString().isEmpty();
	}

	/** The styled widgets in vanilla reading order, remembered before anything is moved. */
	private static void remember(Screen s, List<AbstractWidget> order) {
		long count = Screens.getButtons(s).stream().filter(PauseStyle::styled).count();
		if (order.size() != count || !Screens.getButtons(s).containsAll(order)) {
			order.clear();
			Screens.getButtons(s).stream().filter(PauseStyle::styled)
				.sorted(Comparator.<AbstractWidget>comparingInt(AbstractWidget::getY).thenComparingInt(AbstractWidget::getX))
				.forEach(order::add);
		}
		for (AbstractWidget w : Screens.getButtons(s)) w.setAlpha(0f);        // the vanilla title goes too
	}

	/** A button from another mod showed up: hand the screen back the way the game built it. */
	private static void restore(Screen s, List<AbstractWidget> order, boolean[] plain) {
		plain[0] = true;
		if (order.isEmpty()) return;                              // nothing was moved yet
		for (AbstractWidget w : Screens.getButtons(s)) w.setAlpha(1f);
		Minecraft mc = Minecraft.getInstance();
		mc.execute(mc::resizeDisplay);                            // lays the vanilla buttons out again
	}

	private static void place(AbstractWidget w, int x, int y, int width, int height) {
		w.setX(x);
		w.setY(y);
		w.setWidth(width);
		w.setHeight(height);
	}

	private static String label(AbstractWidget w) { return w.getMessage().getString().replace("...", "").replace("\u2026", ""); }

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private static void pill(Screen s, GuiGraphics g, AbstractWidget w, boolean primary) {
		Font font = s.getFont();
		boolean hv = w.isHoveredOrFocused() && w.active;
		int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
		int fill = !w.active ? 0x70000000 : primary ? (hv ? Theme.ACCENT_HI : Theme.ACCENT) : hv ? 0xE0222226 : 0xC0000000;
		Draw.card(g, x, y, bw, bh, Math.min(bh / 2, 10), fill, primary ? 0x00000000 : hv ? Theme.LINE_HI : Theme.LINE);
		if (w instanceof AbstractSliderButton sl) {
			float v = (float) Math.max(0, Math.min(1, sl.value));
			if (v > 0.02f) Draw.round(g, x + 6, y + bh - 5, (bw - 12) * v, 2, 1, Theme.alpha(Theme.ACCENT, hv ? 0.95f : 0.7f));
		}
		int fg = !w.active ? Theme.TEXT_FAINT : primary ? Theme.ON_ACCENT : hv ? Theme.WHITE : Theme.TEXT;
		Draw.textCentered(g, font, Draw.fit(font, label(w), bw - 10), x + bw / 2f, y + (bh - 8) / 2f, 1f, fg);
	}

	// ------------------------------------------------------------------------------------------ pause menu

	private static final int COL = 190;

	private static void pause(Screen screen) {
		List<AbstractWidget> order = new ArrayList<>();
		int[][] media = new int[3][4];
		boolean[] plain = new boolean[1];
		ScreenEvents.beforeRender(screen).register((s, g, mx, my, dt) -> {
			if (!plain[0] && Compat.foreign(Screens.getButtons(s))) restore(s, order, plain);
			if (!plain[0]) arrangePause(s, order);
		});
		ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> { if (!plain[0]) drawPause(s, g, order, media, mx, my); });
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
			for (int i = 0; i < 3 && !plain[0]; i++) {
				if (!in(e.x(), e.y(), media[i][0], media[i][1], media[i][2], media[i][3])) continue;
				if (i == 0) NowPlaying.previous(); else if (i == 1) NowPlaying.playPause(); else NowPlaying.next();
				return false;
			}
			return true;
		});
	}

	/** A column on the right: Back to Game, then a row each, with Disconnect set apart at the end. */
	private static void arrangePause(Screen s, List<AbstractWidget> order) {
		remember(s, order);
		if (order.isEmpty()) return;                              // F3 + Esc pauses without a menu
		int n = order.size(), rh = Math.max(14, Math.min(22, (s.height - 130) / Math.max(1, n - 1) - 3));
		int total = 46 + 30 + 10 + (n - 2) * (rh + 3) + 12 + rh;
		int x = s.width - COL - 24, y = Math.max(8, (s.height - total) / 2) + 46;
		place(order.get(0), x, y, COL, 30);
		y += 40;
		for (int i = 1; i < n - 1; i++, y += rh + 3) place(order.get(i), x, y, COL, rh);
		if (n > 1) place(order.get(n - 1), x, y + 12, COL, rh);
	}

	private static void drawPause(Screen s, GuiGraphics g, List<AbstractWidget> order, int[][] media, int mx, int my) {
		if (order.isEmpty()) return;
		Draw.resetFade();
		Minecraft mc = Minecraft.getInstance();
		Font font = s.getFont();
		// only soft shade at the edges: the game stays in view
		for (int i = 0; i < 12; i++) g.fill(s.width - (COL + 90) + i * (COL + 90) / 12, 0, s.width, s.height, 0x12000000);
		AbstractWidget back = order.get(0), last = order.get(order.size() - 1);
		int x = back.getX(), top = back.getY() - 46;

		// where you are
		var server = mc.getCurrentServer();
		var local = mc.getSingleplayerServer();
		String name = server != null ? ServerProbe.nameFor(server.ip, server.name) : local != null ? local.getWorldData().getLevelName() : "Your game";
		String info = "Singleplayer";
		if (server != null && mc.player != null) {
			var me = mc.player.connection.getPlayerInfo(mc.player.getUUID());
			info = mc.player.connection.getOnlinePlayers().size() + " online" + (me == null ? "" : "  \u00b7  " + me.getLatency() + " ms");
		}
		Draw.text(g, font, server != null ? "MULTIPLAYER" : "YOUR WORLD", x, top, 0.8f, Theme.TEXT_DIM, true);
		Draw.text(g, font, Draw.fit(font, name, COL - 20), x, top + 11, 1.5f, Theme.WHITE, true);
		Draw.text(g, font, info, x, top + 29, 1f, Theme.TEXT, true);

		pill(s, g, back, true);
		for (int i = 1; i < order.size(); i++) {
			AbstractWidget w = order.get(i);
			boolean quit = w == last, hv = w.isHoveredOrFocused() && w.active;
			int y = w.getY(), h = w.getHeight();
			if (quit) Draw.card(g, x, y, COL, h, 8, hv ? 0x70E0524F : 0x38E0524F, 0x00000000);
			else if (hv) Draw.card(g, x, y, COL, h, 8, 0x30FFFFFF, 0x00000000);
			int shift = hv ? 4 : 0;
			int fg = quit ? 0xFFFF8A85 : !w.active ? Theme.TEXT_FAINT : Theme.WHITE;
			Draw.text(g, font, Draw.fit(font, label(w), COL - 24), x + 10 + shift, y + (h - 8) / 2f, 1f, fg, true);
		}
		sideCards(s, g, media, mx, my);
	}

	/** Bottom left: what is playing, how smooth it runs, and who you are. */
	private static void sideCards(Screen s, GuiGraphics g, int[][] media, int mx, int my) {
		Minecraft mc = Minecraft.getInstance();
		Font font = s.getFont();
		int w = 170, x = 12, y = s.height - 12 - 28;
		Draw.card(g, x, y, w, 28, 10, 0xC00C0C0E, Theme.LINE);
		PlayerSkin skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false).get();
		if (skin != null) PlayerFaceRenderer.draw(g, skin, x + 6, y + 5, 18);
		Draw.text(g, font, mc.getGameProfile().name(), x + 30, y + 10, Theme.WHITE);

		y -= 34;
		int fps = mc.getFps();
		Draw.card(g, x, y, w, 28, 10, 0xC00C0C0E, Theme.LINE);
		Draw.round(g, x + 10, y + 11, 6, 6, 3, fps >= 60 ? 0xFF69DB7C : fps >= 30 ? 0xFFFFC857 : 0xFFFF5F5F);
		Draw.text(g, font, fps + " FPS", x + 22, y + 10, Theme.WHITE);
		Draw.textRight(g, font, String.format("%.1f ms a frame", 1000f / Math.max(1, fps)), x + w - 10, y + 10, Theme.TEXT_DIM);

		y -= 62;
		NowPlaying.Track t = NowPlaying.current();
		Draw.card(g, x, y, w, 56, 12, 0xC00C0C0E, Theme.LINE);
		Draw.text(g, font, Draw.fit(font, t == null ? "Nothing's playing" : t.title(), w - 20), x + 10, y + 8, Theme.WHITE);
		Draw.text(g, font, Draw.fit(font, t == null ? "Start a song on your PC" : t.artist(), w - 20), x + 10, y + 21, Theme.TEXT_DIM);
		String[] marks = {"\u00ab", t != null && t.playing() ? "II" : "\u25ba", "\u00bb"};
		for (int i = 0; i < 3; i++) {
			int bx = x + w / 2 - 40 + i * 28, by = y + 34;
			media[i] = t == null ? new int[4] : new int[] {bx, by, 24, 18};
			boolean hv = t != null && in(mx, my, bx, by, 24, 18);
			Draw.card(g, bx, by, 24, 18, 9, i == 1 && t != null ? Theme.ACCENT : hv ? 0x50FFFFFF : 0x18FFFFFF, 0x00000000);
			Draw.textCentered(g, font, marks[i], bx + 12, by + 5, 1f, i == 1 && t != null ? Theme.ON_ACCENT : t == null ? Theme.TEXT_FAINT : Theme.WHITE);
		}
	}

	// ------------------------------------------------------------------------------------------ settings

	/** One of the settings shown directly in the window: a slider, or an on/off switch when max is 1 and it has no text. */
	private record Control(String name, int min, int max, Supplier<Integer> get, IntConsumer set, IntFunction<String> text) {
		boolean toggle() { return text == null; }
	}

	private static List<Control> controls() {
		Options o = Minecraft.getInstance().options;
		List<Control> out = new ArrayList<>();
		out.add(number("Render distance", o.renderDistance(), 2, 32, v -> v + " chunks"));
		out.add(number("Simulation distance", o.simulationDistance(), 5, 32, v -> v + " chunks"));
		out.add(new Control("Brightness", 0, 100, () -> (int) Math.round(o.gamma().get() * 100), v -> o.gamma().set(v / 100.0), v -> v + "%"));
		out.add(number("GUI scale", o.guiScale(), 0, 5, v -> v == 0 ? "Auto" : v + "x"));
		out.add(number("Max frame rate", o.framerateLimit(), 10, 260, v -> v >= 260 ? "Unlimited" : v + " FPS"));
		out.add(flag("VSync", o.enableVsync()));
		out.add(flag("Fullscreen", o.fullscreen()));
		return out;
	}

	private static Control number(String name, OptionInstance<Integer> o, int min, int max, IntFunction<String> text) {
		return new Control(name, min, max, o::get, o::set, text);
	}

	private static Control flag(String name, OptionInstance<Boolean> o) {
		return new Control(name, 0, 1, () -> o.get() ? 1 : 0, v -> o.set(v == 1), null);
	}

	private static final class Drag { Control control; int value; }

	private static void settings(Screen screen) {
		List<AbstractWidget> order = new ArrayList<>();
		List<Control> controls = controls();
		int[][] rects = new int[controls.size()][4];
		Drag drag = new Drag();
		boolean[] plain = new boolean[1];
		ScreenEvents.beforeRender(screen).register((s, g, mx, my, dt) -> {
			if (!plain[0] && Compat.foreign(Screens.getButtons(s))) restore(s, order, plain);
			if (!plain[0]) arrangeSettings(s, order);
		});
		ScreenEvents.afterRender(screen).register((s, g, mx, my, dt) -> { if (!plain[0]) drawSettings(s, g, order, controls, rects, drag, mx); });
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
			for (int i = 0; i < rects.length && !plain[0]; i++) {
				if (!in(e.x(), e.y(), rects[i][0], rects[i][1], rects[i][2], rects[i][3])) continue;
				Control c = controls.get(i);
				if (c.toggle()) { c.set().accept(1 - c.get().get()); Minecraft.getInstance().options.save(); }
				else { drag.control = c; drag.value = c.get().get(); }
				return false;
			}
			return true;
		});
	}

	private static int winW(Screen s) { return Math.min(520, s.width - 16); }
	private static int winH(Screen s) { return Math.min(310, s.height - 12); }

	/** Categories (the vanilla buttons) down the left, FOV at the top of the page and Done at the bottom right. */
	private static void arrangeSettings(Screen s, List<AbstractWidget> order) {
		remember(s, order);
		if (order.size() < 3) return;
		int ww = winW(s), wh = winH(s), x = (s.width - ww) / 2, y = (s.height - wh) / 2;
		AbstractWidget done = order.get(order.size() - 1);
		List<AbstractWidget> side = new ArrayList<>(order);
		side.remove(done);
		side.removeIf(w -> w instanceof AbstractSliderButton);
		int rh = Math.min(22, (wh - 40) / side.size() - 2), ry = y + 34;
		for (AbstractWidget w : side) { place(w, x + 8, ry, 146, rh); ry += rh + 2; }
		for (AbstractWidget w : order) if (w instanceof AbstractSliderButton) place(w, x + 172, y + 34, ww - 186, 24);
		place(done, x + ww - 104, y + wh - 28, 90, 20);
	}

	private static void drawSettings(Screen s, GuiGraphics g, List<AbstractWidget> order, List<Control> controls, int[][] rects, Drag drag, int mx) {
		if (order.size() < 3) return;
		Draw.resetFade();
		Minecraft mc = Minecraft.getInstance();
		Font font = s.getFont();
		if (mc.level == null) Backdrop.menu(g, s.width, s.height);
		g.fill(0, 0, s.width, s.height, 0x60000000);
		int ww = winW(s), wh = winH(s), x = (s.width - ww) / 2, y = (s.height - wh) / 2;
		Draw.card(g, x, y, ww, wh, 14, 0xF40E0E11, Theme.LINE_HI);
		Draw.text(g, font, "Settings", x + 14, y + 12, 1.35f, Theme.WHITE, false);
		Draw.fill(g, x + 162, y + 1, x + 163, y + wh - 1, Theme.LINE);

		AbstractWidget done = order.get(order.size() - 1);
		for (AbstractWidget w : order) {
			if (w == done) { pill(s, g, w, true); continue; }
			if (w instanceof AbstractSliderButton) { pill(s, g, w, false); continue; }
			boolean hv = w.isHoveredOrFocused() && w.active;
			if (hv) Draw.card(g, w.getX(), w.getY(), w.getWidth(), w.getHeight(), 7, 0x2CFFFFFF, 0x00000000);
			Draw.text(g, font, Draw.fit(font, label(w), w.getWidth() - 14), w.getX() + 8, w.getY() + (w.getHeight() - 8) / 2f, hv ? Theme.WHITE : Theme.TEXT_DIM);
		}

		// a slider being held follows the mouse, and takes effect when you let go
		if (drag.control != null) {
			Control c = drag.control;
			int i = controls.indexOf(c);
			float f = Math.max(0f, Math.min(1f, (mx - rects[i][0]) / (float) rects[i][2]));
			drag.value = Math.round(c.min() + f * (c.max() - c.min()));
			if (c.max() == 260) drag.value = Math.round(drag.value / 10f) * 10;
			if (GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
				drag.control = null;
				if (drag.value != c.get().get()) {
					c.set().accept(drag.value);
					mc.options.save();
					if (c.name().equals("GUI scale")) mc.execute(mc::resizeDisplay);
				}
			}
		}

		int cx = x + 174, cw = ww - 190, top = y + 64, row = Math.min(28, (wh - 98) / 6);
		int toggles = 0;
		for (int i = 0; i < controls.size(); i++) {
			Control c = controls.get(i);
			if (c.toggle()) {
				int tx = cx + toggles * (cw / 2), ty = top + 5 * row;
				boolean on = c.get().get() == 1;
				Draw.text(g, font, c.name(), tx, ty + 5, Theme.TEXT);
				int sx = tx + cw / 2 - 42;
				Draw.round(g, sx, ty + 1, 28, 15, 7, on ? Theme.ACCENT : Theme.OFF);
				Draw.round(g, sx + (on ? 15 : 2), ty + 3, 11, 11, 5, on ? Theme.ON_ACCENT : Theme.WHITE);
				rects[i] = new int[] {tx, ty, cw / 2 - 6, 18};
				toggles++;
				continue;
			}
			int ry = top + i * row;
			int value = drag.control == c ? drag.value : c.get().get();
			Draw.text(g, font, c.name(), cx, ry, Theme.TEXT);
			Draw.textRight(g, font, c.text().apply(value), cx + cw, ry, Theme.TEXT_DIM);
			float f = Math.max(0f, Math.min(1f, (value - c.min()) / (float) (c.max() - c.min())));
			Draw.round(g, cx, ry + 13, cw, 4, 2, Theme.OFF);
			Draw.round(g, cx, ry + 13, Math.max(4, cw * f), 4, 2, Theme.ACCENT);
			Draw.round(g, cx + cw * f - 5, ry + 10, 10, 10, 5, Theme.WHITE);
			rects[i] = new int[] {cx, ry + 6, cw, 18};
		}
	}
}
