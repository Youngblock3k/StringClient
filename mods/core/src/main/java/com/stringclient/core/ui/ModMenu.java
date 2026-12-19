package com.stringclient.core.ui;

import com.stringclient.core.api.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** The window opened with Right Shift: pages down the side, a grid of mods, and a settings page behind each gear. */
public final class ModMenu extends Screen {
	private static final int W = 480, H = 280, SIDE = 120;
	private static final String[] PAGES = {"Mods", "Cosmetics", "Settings"}, FILTERS = {"All", "HUD", "Visual", "Switched on"};
	private static final int PANEL = 0xF7181613, TILE = 0xFF201D19, LINE = 0xFF37332C, CREAM = 0xFFE9E3D3, TEXT = 0xFFE6E1D5, DIM = 0xFF948D80, INK = 0xFF121110;

	private record Area(int x, int y, int w, int h, Runnable action) {}

	private final List<Area> areas = new ArrayList<>();
	private final boolean plus = Files.exists(FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("string-plus"));
	private StringMod open;
	private int page, filter;
	private String search = "";
	private KeybindSetting waiting;
	private int scroll;
	private float k = 1f;

	public ModMenu() { super(Component.literal("StringClient mods")); }

	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { g.fill(0, 0, width, height, 0x80000000); }

	private static String key(StringMod m) { return m.id.replace("stringclient-", ""); }

	private static int tint(StringMod m) {
		return switch (key(m)) { case "fps" -> 0xFFAEC39A; case "clock" -> 0xFFDCA184; case "zoom" -> 0xFFC7A8D4; default -> 0xFF93B0CF; };
	}

	private static String about(StringMod m) {
		return switch (key(m)) {
			case "fps" -> "How smooth the game is running.";
			case "coordinates" -> "Where you are and which way you face.";
			case "clock" -> "The real time, so you know when to stop.";
			case "zoom" -> "Hold a key to look closer.";
			default -> m.description;
		};
	}

	private static void image(GuiGraphics g, String path, int x, int y, int size, int source) {
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("stringclient-core", path), x, y, 0f, 0f, size, size, source, source, source, source);
	}

	private static void icon(GuiGraphics g, String name, int x, int y, int size) { image(g, "textures/gui/menu_" + name + ".png", x, y, size, 96); }

	private boolean hot(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private void area(int x, int y, int w, int h, Runnable action) { areas.add(new Area(x, y, w, h, action)); }

	private void toggle(GuiGraphics g, int x, int y, boolean on, int color) {
		Draw.round(g, x, y, 24, 13, 6, on ? color : 0xFF3A362F);
		Draw.round(g, x + (on ? 13 : 2), y + 2, 9, 9, 4, on ? INK : 0xFFC4BFB2);
	}

	private void square(GuiGraphics g, int x, int y, int mx, int my, Runnable action) {
		Draw.card(g, x, y, 20, 20, 6, INK, hot(mx, my, x, y, 20, 20) ? CREAM : LINE);
		area(x, y, 20, 20, action);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Draw.resetFade();
		areas.clear();
		k = Math.min(1f, Math.min(width / (W + 12f), height / (H + 12f)));
		int sx = Math.round(mx / k), sy = Math.round(my / k);
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		int x = (Math.round(width / k) - W) / 2, y = (Math.round(height / k) - H) / 2;
		Draw.card(g, x, y, W, H, 12, PANEL, LINE);
		sidebar(g, x, y, sx, sy);
		int cx = x + SIDE;
		g.fill(cx, y + 1, cx + 1, y + H - 1, LINE);
		top(g, cx, y, sx, sy);
		if (open != null) mod(g, cx, y, sx, sy);
		else if (page == 1) cosmetics(g, cx, y, sx, sy);
		else if (page == 2) settings(g, cx, y, sx, sy);
		else mods(g, cx, y, sx, sy);
		g.pose().popMatrix();
	}

	private void go(int target) { page = target; open = null; waiting = null; scroll = 0; }

	private void sidebar(GuiGraphics g, int x, int y, int mx, int my) {
		Draw.badge(g, x + 8, y + 9, 22);
		Draw.text(g, font, "String Client", x + 34, y + 16, 1.05f, TEXT, false);
		entry(g, x, y + 40, mx, my, "Edit HUD", false, () -> Minecraft.getInstance().setScreen(new HudEditor()));
		Draw.text(g, font, "MODS & OPTIONS", x + 14, y + 66, 0.7f, DIM, false);
		entry(g, x, y + 76, mx, my, PAGES[0], page == 0, () -> go(0));
		Draw.text(g, font, "PERSONALISE", x + 14, y + 104, 0.7f, DIM, false);
		entry(g, x, y + 114, mx, my, PAGES[1], page == 1, () -> go(1));
		entry(g, x, y + 134, mx, my, PAGES[2], page == 2, () -> go(2));
		user(g, x, y);
	}

	private void entry(GuiGraphics g, int x, int y, int mx, int my, String name, boolean on, Runnable action) {
		boolean hv = hot(mx, my, x + 8, y, SIDE - 16, 18);
		if (on) Draw.round(g, x + 8, y, SIDE - 16, 18, 5, CREAM);
		else if (hv) Draw.round(g, x + 8, y, SIDE - 16, 18, 5, 0x18FFFFFF);
		Draw.text(g, font, name, x + 16, y + 5, on ? INK : hv ? TEXT : DIM);
		area(x + 8, y, SIDE - 16, 18, action);
	}

	private void top(GuiGraphics g, int x, int y, int mx, int my) {
		int right = x + W - SIDE;
		Draw.text(g, font, open != null ? open.name : PAGES[page], x + 14, y + 13, 1.4f, TEXT, false);
		square(g, right - 30, y + 8, mx, my, this::onClose);
		Draw.textCentered(g, font, "x", right - 20, y + 14, 1f, CREAM);
		if (open != null || page != 0) return;
		Draw.card(g, right - 166, y + 9, 128, 18, 6, INK, search.isEmpty() ? LINE : CREAM);
		Draw.text(g, font, search.isEmpty() ? "Type to search..." : Draw.fit(font, search, 112), right - 158, y + 14, search.isEmpty() ? DIM : TEXT);
		int px = x + 14;
		for (int i = 0; i < FILTERS.length; i++) {
			int w = Draw.width(font, FILTERS[i]) + 16, target = i;
			boolean on = filter == i;
			Draw.card(g, px, y + 34, w, 16, 5, on ? CREAM : TILE, on || hot(mx, my, px, y + 34, w, 16) ? CREAM : LINE);
			Draw.text(g, font, FILTERS[i], px + 8, y + 38, on ? INK : DIM);
			area(px, y + 34, w, 16, () -> { filter = target; scroll = 0; });
			px += w + 5;
		}
	}

	private boolean shown(StringMod m) {
		if (!m.name.toLowerCase().contains(search.toLowerCase())) return false;
		return switch (filter) { case 1 -> m.category.equals("HUD"); case 2 -> m.category.equals("Visual"); case 3 -> m.enabled(); default -> true; };
	}

	private void mods(GuiGraphics g, int x, int y, int mx, int my) {
		List<StringMod> list = StringApi.all().stream().filter(this::shown).toList();
		int tw = 78, th = 82, gap = 8, top = y + 58, bottom = y + H - 8;
		scroll = Math.max(0, Math.min(scroll, (list.size() + 3) / 4 * (th + gap) - (bottom - top)));
		if (list.isEmpty()) Draw.textCentered(g, font, "Nothing by that name.", x + (W - SIDE) / 2f, y + 120, 1f, DIM);
		g.enableScissor(x + 1, top, x + W - SIDE - 1, bottom);
		for (int i = 0; i < list.size(); i++) {
			StringMod m = list.get(i);
			int tx = x + 12 + i % 4 * (tw + gap), ty = top + i / 4 * (th + gap) - scroll;
			boolean hv = hot(mx, my, tx, ty, tw, th), on = m.enabled();
			Draw.card(g, tx, ty, tw, th, 8, TILE, LINE);
			icon(g, key(m), tx + 23, ty + 14, 32);
			Draw.round(g, tx, ty + th - 22, tw, 22, 8, on ? tint(m) : 0xFF2E2A24);
			g.fill(tx, ty + th - 22, tx + tw, ty + th - 14, on ? tint(m) : 0xFF2E2A24);
			if (hv) Draw.ring(g, tx, ty, tw, th, 8, 1, CREAM);
			Draw.textCentered(g, font, Draw.fit(font, m.name, tw - 6), tx + tw / 2f, ty + th - 15, 1f, on ? INK : DIM);
			int gx = tx + tw - 18, gy = ty + 4;
			if (hot(mx, my, gx, gy, 14, 14)) Draw.round(g, gx, gy, 14, 14, 4, 0x30FFFFFF);
			icon(g, "gear", gx + 2, gy + 2, 10);
			if (ty + th - 22 < bottom && ty + th > top) {
				area(gx, gy, 14, 14, () -> { open = m; scroll = 0; });
				area(tx, ty + th - 22, tw, 22, m::toggle);
				area(tx, ty, tw, th - 22, () -> { open = m; scroll = 0; });
			}
		}
		g.disableScissor();
		if (list.size() <= 4) Draw.text(g, font, "Click a name to switch it on or off. Click the picture for its settings.", x + 12, y + H - 18, 0.8f, DIM, false);
	}

	private void cosmetics(GuiGraphics g, int x, int y, int mx, int my) {
		Draw.card(g, x + 14, y + 40, 110, 176, 10, INK, LINE);
		Identifier cape = Identifier.fromNamespaceAndPath("stringclient-core", "textures/cape/night_thread.png");
		g.blit(RenderPipelines.GUI_TEXTURED, cape, x + 34, y + 58, 16f, 16f, 70, 112, 160, 256, 1024, 512);
		Draw.textCentered(g, font, "Night Sky", x + 69, y + 190, 1f, TEXT);
		option(g, x + 134, y + 40, mx, my, "String cape", "Our cape and elytra. Only you see it.", Prefs.stringCape(), () -> Prefs.setStringCape(!Prefs.stringCape()));
	}

	private void settings(GuiGraphics g, int x, int y, int mx, int my) {
		option(g, x + 14, y + 40, mx, my, "Cloth Capes", "Capes trail and swing like fabric.", Prefs.clothCapes(), () -> Prefs.setClothCapes(!Prefs.clothCapes()));
		Draw.text(g, font, "Right Shift opens this window. Esc closes it.", x + 16, y + 98, DIM);
	}

	private void art(GuiGraphics g, StringMod m, int x, int y, int color) {
		switch (key(m)) {
			case "fps" -> {
				int[] bars = {6, 10, 8, 13, 11, 16, 12, 20, 15, 18, 14};
				for (int i = 0; i < bars.length; i++) g.fill(x + i * 7, y + 22 - bars[i], x + i * 7 + 4, y + 22, color);
			}
			case "clock" -> Draw.text(g, font, java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")), x, y + 4, 2f, color, false);
			case "zoom" -> {
				for (int i = 0; i < 3; i++) Draw.ring(g, x + 38 - (i + 1) * 9, y + 11 - (i + 1) * 4, (i + 1) * 18, (i + 1) * 8, 4, 1, color);
			}
			default -> {
				int[] path = {19, 18, 15, 13, 14, 12, 9, 8, 5};
				for (int i = 0; i < path.length; i++) g.fill(x + i * 8, y + path[i], x + i * 8 + 3, y + path[i] + 3, color);
				Draw.round(g, x + 68, y, 9, 9, 4, color);
			}
		}
	}

	private void option(GuiGraphics g, int x, int y, int mx, int my, String name, String about, boolean on, Runnable flip) {
		Draw.card(g, x, y, 212, 46, 10, TILE, hot(mx, my, x, y, 212, 46) ? CREAM : LINE);
		Draw.text(g, font, name, x + 12, y + 9, 1.1f, TEXT, false);
		List<String> lines = Draw.wrap(font, about, (int) (164 / 0.85f));
		for (int l = 0; l < Math.min(2, lines.size()); l++) Draw.text(g, font, lines.get(l), x + 12, y + 23 + l * 10, 0.85f, DIM, false);
		toggle(g, x + 212 - 34, y + 9, on, CREAM);
		area(x, y, 212, 46, flip);
	}

	/** One mod's page: a live preview on the left, its options on the right. */
	private void mod(GuiGraphics g, int x, int y, int mx, int my) {
		StringMod m = open;
		int color = tint(m);
		int edge = x + W - SIDE - 12;
		square(g, x + 12, y + 34, mx, my, () -> { open = null; waiting = null; scroll = 0; });
		Draw.textCentered(g, font, "<", x + 22, y + 40, 1f, CREAM);
		Draw.text(g, font, about(m), x + 40, y + 40, DIM);
		toggle(g, edge - 24, y + 37, m.enabled(), color);
		area(edge - 28, y + 34, 32, 20, m::toggle);

		int px = x + 12, py = y + 60;
		Draw.card(g, px, py, W - SIDE - 24, 64, 10, 0xFF222B26, LINE);
		Draw.text(g, font, "Preview", px + 8, py + 7, 0.8f, DIM, false);
		if (!m.hudElements().isEmpty()) {
			HudElement e = m.hudElements().get(0);
			float fit = Math.min(1.5f, Math.min(240f / Math.max(1, e.width()), 44f / Math.max(1, e.height())));
			g.pose().pushMatrix();
			g.pose().translate(px + 168 - e.width() * fit / 2f, py + 34 - e.height() * fit / 2f);
			g.pose().scale(fit, fit);
			e.render(g, true);
			g.pose().popMatrix();
		} else {
			art(g, m, px + 130, py + 22, color);
		}

		int rx = px, rw = W - SIDE - 24, top = py + 70, bottom = y + H - 8, row = 30;
		List<Setting<?>> list = m.settings().stream().filter(s -> !(s instanceof TextSetting)).toList();
		scroll = Math.max(0, Math.min(scroll, list.size() * row - (bottom - top)));
		g.enableScissor(rx, top, rx + rw, bottom);
		for (int i = 0; i < list.size(); i++) {
			Setting<?> s = list.get(i);
			int ry = top + i * row - scroll, right = rx + rw - 10;
			if (ry + row <= top || ry >= bottom) continue;
			boolean inside = my >= top && my < bottom;
			Draw.card(g, rx, ry, rw, row - 3, 7, TILE, inside && hot(mx, my, rx, ry, rw, row - 3) ? color : LINE);
			Draw.text(g, font, s.name, rx + 10, ry + 5, TEXT);
			Draw.text(g, font, Draw.fit(font, s.description, (int) ((rw - 90) / 0.75f)), rx + 10, ry + 17, 0.75f, DIM, false);
			if (s instanceof BoolSetting b) {
				toggle(g, right - 24, ry + 7, b.get(), color);
				row(rx, ry, rw, top, bottom, b::toggle);
			} else if (s instanceof IntSetting n) {
				Draw.textCentered(g, font, "-", right - 48, ry + 9, 1.2f, CREAM);
				Draw.textCentered(g, font, n.display(), right - 27, ry + 10, 1f, TEXT);
				Draw.textCentered(g, font, "+", right - 6, ry + 9, 1.2f, CREAM);
				row(right - 58, ry, 20, top, bottom, () -> n.set(n.get() - n.step));
				row(right - 16, ry, 20, top, bottom, () -> n.set(n.get() + n.step));
			} else if (s instanceof ColorSetting c) {
				Draw.round(g, right - 15, ry + 6, 15, 15, 7, c.resolve());
				row(rx, ry, rw, top, bottom, () -> {
					int at = -1;
					for (int p = 0; p < ColorSetting.PALETTE.length; p++) if (ColorSetting.PALETTE[p] == c.get()) at = p;
					c.set(ColorSetting.PALETTE[(at + 1) % ColorSetting.PALETTE.length]);
				});
			} else {
				Draw.textRight(g, font, s == waiting ? "Press a key" : s.display(), right, ry + 10, color);
				if (s instanceof ChoiceSetting c) row(rx, ry, rw, top, bottom, c::next);
				if (s instanceof KeybindSetting bind) row(rx, ry, rw, top, bottom, () -> waiting = bind);
			}
		}
		g.disableScissor();
	}

	private void row(int x, int y, int w, int top, int bottom, Runnable action) {
		int from = Math.max(y, top), to = Math.min(y + 27, bottom);
		if (to > from) area(x, from, w, to - from, action);
	}

	private void user(GuiGraphics g, int x, int y) {
		Minecraft mc = Minecraft.getInstance();
		int uy = y + H - 36;
		g.fill(x + 8, uy - 6, x + SIDE - 8, uy - 5, LINE);
		PlayerSkin skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false).get();
		if (skin != null) PlayerFaceRenderer.draw(g, skin, x + 12, uy + 3, 22);
		Draw.text(g, font, Draw.fit(font, mc.getGameProfile().name(), 70), x + 40, uy + 5, TEXT);
		Draw.text(g, font, plus ? "String+" : "Free player", x + 40, uy + 17, 0.85f, plus ? CREAM : DIM, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (e.button() != 0) return false;
		double mx = e.x() / k, my = e.y() / k;
		for (Area a : areas) {
			if (mx >= a.x && mx < a.x + a.w && my >= a.y && my < a.y + a.h) { a.action.run(); return true; }
		}
		return false;
	}

	@Override
	public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
		if (open != null || page != 0 || search.length() >= 20) return false;
		search += Character.toString(e.codepoint());
		scroll = 0;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		scroll -= (int) (dy * 15);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (waiting != null) {
			int code = e.key();
			waiting.set(code == GLFW.GLFW_KEY_ESCAPE || code == GLFW.GLFW_KEY_BACKSPACE ? -1 : code);
			waiting = null;
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_ESCAPE && (open != null || page != 0)) { go(0); return true; }
		if (e.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
		if (e.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; }
		return super.keyPressed(e);
	}
}
