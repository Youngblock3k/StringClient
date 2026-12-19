package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.IconArt;
import com.stringclient.core.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Multiplayer. The server you have picked stands tall on the left, your servers are tickets with the
 * player count on the stub, and the tools sit in a dock along the bottom. Discover is a carousel of
 * well known public servers you can swipe through.
 */
public final class ServersScreen extends Screen {
	private static final java.nio.file.Path VIEW_FILE = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("serverview.txt");
	/** 0 cards, 1 rows, 2 the normal Minecraft screen. */
	static int layout = readLayout();

	private static final java.nio.file.Path SORT_FILE = VIEW_FILE.resolveSibling("serversort.txt");
	private static final String[] SORTS = {"Your order", "A to Z", "Z to A"};
	private static final Map<String, Integer> TINTS = new HashMap<>();
	private int sort = readSort();
	private boolean sortOpen;

	private final Screen parent;
	private ServerList list;
	private final List<ServerData> servers = new ArrayList<>();
	private final List<ServerData> shown = new ArrayList<>();
	private final ServerStatusPinger pinger = new ServerStatusPinger();
	private final java.util.Set<String> iconSaved = new java.util.HashSet<>();

	private String search = "";
	private static final String[][] FEATURED = {
		{"Hypixel", "hypixel.net", "Skyblock, Bed Wars and a hundred other games"},
		{"CubeCraft", "play.cubecraft.net", "Quick minigames for any group size"},
		{"MCC Island", "play.mccisland.net", "The tournament games, open every day"},
		{"Wynncraft", "play.wynncraft.com", "A whole fantasy RPG, no mods needed"},
		{"Minemen Club", "na.minemen.club", "Practice PvP with ranked ladders"},
		{"PvP Legacy", "play.pvplegacy.net", "Duels and crystal fights"},
		{"Donut SMP", "donutsmp.net", "A very busy survival world"},
		{"Minehut", "mc.minehut.com", "Thousands of player-run servers"}};

	private boolean recentTab, discover, removeArmed, swiping, swiped;
	private float slide, slideTarget, dragFrom, dragSlide;
	private long slidAt = System.nanoTime();
	private String tip;
	private ServerData picked, menuFor;
	private int menuX, menuY, vw, vh, lastClickCard = -1;
	private float k = 1f, scroll, scrollTarget;
	private long lastClickAt, pingedAt;
	/** Click targets, rebuilt every frame. */
	private record Hit(int x, int y, int w, int h, Runnable run) {}
	private final List<Hit> hits = new ArrayList<>();

	public ServersScreen(Screen parent) {
		super(Component.literal("Servers"));
		this.parent = parent;
	}

	private static int readLayout() {
		try { return Math.max(0, Math.min(2, Integer.parseInt(java.nio.file.Files.readString(VIEW_FILE).trim()))); }
		catch (Exception e) { return 0; }
	}

	static void saveLayout(int i) {
		layout = i;
		try { java.nio.file.Files.createDirectories(VIEW_FILE.getParent()); java.nio.file.Files.writeString(VIEW_FILE, Integer.toString(i)); }
		catch (Exception ignored) { /* just not remembered */ }
	}

	private static int readSort() {
		try { return Math.max(0, Math.min(2, Integer.parseInt(java.nio.file.Files.readString(SORT_FILE).trim()))); }
		catch (Exception e) { return 0; }
	}

	private void sortBy(int i) {
		sort = i;
		sortOpen = false;
		scrollTarget = 0;
		try { java.nio.file.Files.createDirectories(SORT_FILE.getParent()); java.nio.file.Files.writeString(SORT_FILE, Integer.toString(i)); }
		catch (Exception ignored) { /* just not remembered */ }
	}

	/** Opens Multiplayer the way you like it. */
	static void open(Screen parent) {
		Minecraft.getInstance().setScreen(layout == 2 ? new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(parent) : new ServersScreen(parent));
	}

	@Override
	protected void init() {
		if (list == null) reload();
	}

	private void reload() {
		Minecraft mc = Minecraft.getInstance();
		pinger.removeAll();
		list = new ServerList(mc);
		list.load();
		servers.clear();
		iconSaved.clear();
		TINTS.clear();
		picked = null;
		pingedAt = System.nanoTime();
		EventLoopGroupHolder holder = EventLoopGroupHolder.remote(mc.options.useNativeTransport());
		for (int i = 0; i < list.size(); i++) {
			ServerData d = list.get(i);
			servers.add(d);
			ServerIcons.register(d);
			d.ping = -2L;
			try { pinger.pingServer(d, () -> ServerList.saveSingleServer(d), () -> {}, holder); }
			catch (Exception e) { d.ping = -1L; }
		}
	}

	@Override
	public void tick() {
		pinger.tick();
		ServerProbe.tick();
		boolean changed = false;
		for (ServerData d : servers) if (d.getIconBytes() != null && iconSaved.add(d.ip)) { ServerIcons.register(d); TINTS.remove(d.ip); changed = true; }
		if (changed && list != null) list.save();                   // keeps each icon in servers.dat too
	}

	@Override public void onClose() { pinger.removeAll(); Minecraft.getInstance().setScreen(parent); }
	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }

	// ------------------------------------------------------------------------------------------ what is shown

	private static String name(ServerData s) { return ServerProbe.nameFor(s.ip, s.name); }
	private static boolean online(ServerData s) { return s.ping >= 0 && s.players != null; }

	private String status(ServerData s) {
		if (online(s)) return String.format(Locale.US, "%,d online  \u00b7  %d ms", s.players.online(), s.ping);
		return System.nanoTime() - pingedAt < 12_000_000_000L && s.ping == -2L ? "Saying hello\u2026" : "Not answering";
	}

	private void filter() {
		shown.clear();
		String q = search.toLowerCase(Locale.ROOT);
		if (recentTab) {
			for (String[] h : Recent.history) {
				if (!h[0].equals("server")) continue;
				for (ServerData s : servers) if (s.ip.equalsIgnoreCase(h[3]) && !shown.contains(s)) { shown.add(s); break; }
			}
		} else {
			shown.addAll(servers);
			if (sort != 0) {
				java.util.Comparator<ServerData> byName = java.util.Comparator.comparing(ServersScreen::name, String.CASE_INSENSITIVE_ORDER);
				shown.sort(sort == 1 ? byName : byName.reversed());
			}
		}
		shown.removeIf(s -> !(name(s) + " " + s.ip).toLowerCase(Locale.ROOT).contains(q));
		if (picked == null || !shown.contains(picked)) picked = shown.isEmpty() ? null : shown.getFirst();
	}

	/** The liveliest colour in the server's icon; the cream string colour when it has none. */
	static int tint(ServerData s) {
		Integer known = TINTS.get(s.ip);
		if (known != null) return known;
		byte[] bytes = s.getIconBytes();
		if (bytes == null) return Theme.ACCENT & 0xFFFFFF;
		long r = 0, g = 0, b = 0, total = 0;
		try (NativeImage img = NativeImage.read(bytes)) {
			for (int y = 0; y < img.getHeight(); y += 2) {
				for (int x = 0; x < img.getWidth(); x += 2) {
					int c = img.getPixel(x, y);
					int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
					int weight = (c >>> 24) < 128 ? 0 : Math.max(cr, Math.max(cg, cb)) - Math.min(cr, Math.min(cg, cb));
					r += (long) cr * weight; g += (long) cg * weight; b += (long) cb * weight; total += weight;
				}
			}
		} catch (Exception ignored) { /* a broken icon just gets the default */ }
		int out = total == 0 ? Theme.ACCENT & 0xFFFFFF : (int) (r / total) << 16 | (int) (g / total) << 8 | (int) (b / total);
		TINTS.put(s.ip, out);
		return out;
	}

	// ------------------------------------------------------------------------------------------ drawing

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		k = Math.max(0.1f, Math.min(1f, Math.min(width / 800f, height / 450f)));
		vw = Math.round(width / k);
		vh = Math.round(height / k);
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		scene(g, Math.round(mx / k), Math.round(my / k));
		g.pose().popMatrix();
	}

	private void scene(GuiGraphics g, int mx, int my) {
		Draw.resetFade();
		hits.clear();
		tip = null;
		Font font = this.font;
		Backdrop.dimmed(g, vw, vh);
		g.fill(0, 0, vw, vh, 0x80000000);
		filter();

		header(g, font, mx, my);
		if (discover) carousel(g, font, mx, my);
		else {
			int hero = 220;
			panel(g, font, 14, 50, hero, vh - 62, mx, my);
			grid(g, font, hero + 26, 50, vw - hero - 40, vh - 96, mx, my);
		}
		dock(g, font, mx, my);
		if (menuFor != null) menu(g, font, mx, my);
		if (sortOpen) sortMenu(g, font, mx, my);
		if (tip != null) {
			int w = Draw.width(font, tip) + 14;
			Draw.card(g, Math.min(vw - w - 4, Math.max(4, mx - w / 2f)), my - 26, w, 18, 9, 0xF2101013, Theme.LINE_HI);
			Draw.textCentered(g, font, tip, Math.min(vw - w / 2f - 4, Math.max(4 + w / 2f, mx)), my - 21, 1f, Theme.WHITE);
		}
	}

	private boolean free() { return menuFor == null && !sortOpen; }

	private boolean button(GuiGraphics g, Font font, String label, int x, int y, int w, int h, boolean primary, int mx, int my, Runnable run) {
		boolean hv = free() && in(mx, my, x, y, w, h);
		Draw.card(g, x, y, w, h, h / 2, primary ? (hv ? Theme.ACCENT_HI : Theme.ACCENT) : hv ? 0xF02A2A2F : 0xC0161619, primary ? 0x00000000 : hv ? Theme.LINE_HI : Theme.LINE);
		Draw.textCentered(g, font, label, x + w / 2f, y + (h - 8) / 2f, 1f, primary ? Theme.ON_ACCENT : hv ? Theme.WHITE : Theme.TEXT);
		hits.add(new Hit(x, y, w, h, run));
		return hv;
	}

	private void iconButton(GuiGraphics g, String icon, String hint, int x, int y, boolean primary, int mx, int my, Runnable run) {
		boolean hv = free() && in(mx, my, x, y, 28, 28);
		Draw.card(g, x, y, 28, 28, 14, primary ? (hv ? Theme.ACCENT_HI : Theme.ACCENT) : hv ? 0x40FFFFFF : 0x14FFFFFF, 0x00000000);
		if (icon.equals("+")) {
			g.fill(x + 9, y + 13, x + 19, y + 15, Theme.ON_ACCENT);
			g.fill(x + 13, y + 9, x + 15, y + 19, Theme.ON_ACCENT);
		} else IconArt.draw(g, icon, x + 7, y + 7, 14, primary ? Theme.ON_ACCENT : Theme.WHITE);
		if (hv) tip = hint;
		hits.add(new Hit(x, y, 28, 28, run));
	}

	private void header(GuiGraphics g, Font font, int mx, int my) {
		button(g, font, "\u2039  Home", 14, 14, 62, 24, false, mx, my, this::onClose);
		Draw.text(g, font, "Servers", 86, 20, 1.5f, Theme.WHITE, true);

		String[] tabs = com.stringclient.core.ui.Prefs.extras() ? new String[] {"Mine", "Recent", "Discover"} : new String[] {"Mine", "Recent"};
		int tw = 66, x = vw / 2 - tw * tabs.length / 2, on = discover ? 2 : recentTab ? 1 : 0;
		Draw.card(g, x - 3, 14, tw * tabs.length + 6, 24, 12, 0xC00E0E11, Theme.LINE);
		for (int i = 0; i < tabs.length; i++) {
			int pick = i, tx = x + i * tw;
			if (on == i) Draw.card(g, tx, 17, tw, 18, 9, Theme.ACCENT, 0x00000000);
			Draw.textCentered(g, font, tabs[i], tx + tw / 2f, 22, 1f, on == i ? Theme.ON_ACCENT : free() && in(mx, my, tx, 17, tw, 18) ? Theme.WHITE : Theme.TEXT_DIM);
			hits.add(new Hit(tx, 17, tw, 18, () -> { discover = pick == 2; recentTab = pick == 1; scrollTarget = 0; }));
		}

		if (discover) return;
		int sw = Math.min(190, vw / 2 - tw * 3 / 2 - 26), sx = vw - sw - 14;
		Draw.card(g, sx, 14, sw, 24, 12, 0xC00E0E11, search.isEmpty() ? Theme.LINE : Theme.ACCENT);
		boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
		String text = search.isEmpty() ? "Type to search" : Draw.fit(font, search, sw - 28) + (caret ? "_" : "");
		Draw.text(g, font, text, sx + 12, 22, search.isEmpty() ? Theme.TEXT_FAINT : Theme.WHITE);
	}

	private void dock(GuiGraphics g, Font font, int mx, int my) {
		int w = 5 * 34 + 8, x = discover ? vw / 2 - w / 2 : (246 + vw - 14) / 2 - w / 2, y = vh - 40;
		Draw.card(g, x, y, w, 34, 17, 0xF00E0E11, Theme.LINE_HI);
		x += 6;
		iconButton(g, "+", "Add a server", x, y + 3, true, mx, my, this::add);
		iconButton(g, IconArt.WINDOW, "Direct connect", x + 34, y + 3, false, mx, my, this::direct);
		iconButton(g, IconArt.REFRESH, "Refresh", x + 68, y + 3, false, mx, my, this::reload);
		iconButton(g, IconArt.SORT, "Sort: " + SORTS[sort], x + 102, y + 3, false, mx, my, () -> sortOpen = true);
		sortAnchor = x + 116;
		String view = layout == 1 ? "Minecraft's list" : "Rows";
		iconButton(g, layout == 1 ? IconArt.LIST : IconArt.GRID, "View: " + (layout == 1 ? "Rows" : "Tickets") + "  \u2192  " + view, x + 136, y + 3, false, mx, my, this::nextView);
	}

	/** One button for the three looks: tickets, rows, then the normal Minecraft screen. */
	private void nextView() {
		scrollTarget = 0;
		if (layout != 1) { saveLayout(1); return; }
		saveLayout(2);
		pinger.removeAll();
		open(new HomeScreen());
	}

	private int sortAnchor;

	private void sortMenu(GuiGraphics g, Font font, int mx, int my) {
		int w = 118, x = Math.min(vw - w - 8, sortAnchor - w / 2), y = vh - 128;
		hits.clear();
		Draw.card(g, x, y, w, 82, 10, 0xFA121215, Theme.LINE_HI);
		Draw.text(g, font, "Sort your servers", x + 11, y + 9, Theme.TEXT_DIM);
		for (int i = 0; i < SORTS.length; i++) {
			int ry = y + 22 + i * 18, pick = i;
			if (in(mx, my, x + 4, ry, w - 8, 18)) Draw.card(g, x + 4, ry, w - 8, 18, 6, 0x28FFFFFF, 0x00000000);
			if (sort == i) Draw.round(g, x + 11, ry + 7, 4, 4, 2, Theme.ACCENT);
			Draw.text(g, font, SORTS[i], x + 21, ry + 5, Theme.TEXT);
			hits.add(new Hit(x + 4, ry, w - 8, 18, () -> sortBy(pick)));
		}
	}

	private void grid(GuiGraphics g, Font font, int x, int top, int w, int h, int mx, int my) {
		if (shown.isEmpty()) {
			String title = !search.isEmpty() ? "No server matches that" : recentTab ? "Nothing played lately" : "No servers saved yet";
			String body = !search.isEmpty() ? "Check the spelling, or clear the box with Esc" : recentTab ? "Servers you join will line up here" : "Press + below, or have a look at Discover";
			Draw.textCentered(g, font, title, x + w / 2f, top + h / 2f - 16, 1.4f, Theme.WHITE);
			Draw.textCentered(g, font, body, x + w / 2f, top + h / 2f + 4, 1f, Theme.TEXT_DIM);
			return;
		}
		int cols = layout == 1 ? 1 : Math.max(1, Math.min(2, w / 250)), gap = 7, ch = layout == 1 ? 44 : 66, cw = (w - gap * (cols - 1)) / cols;
		int content = (shown.size() + cols - 1) / cols * (ch + gap);
		scrollTarget = Math.max(0, Math.min(Math.max(0, content - h), scrollTarget));
		scroll += (scrollTarget - scroll) * 0.3f;
		g.enableScissor(x, top, x + w, top + h);
		for (int i = 0; i < shown.size(); i++) {
			int cx = x + i % cols * (cw + gap), cy = top + i / cols * (ch + gap) - Math.round(scroll);
			if (cy + ch < top || cy > top + h) continue;
			if (layout == 1) row(g, font, shown.get(i), i, cx, cy, cw, ch, top, top + h, mx, my);
			else ticket(g, font, shown.get(i), i, cx, cy, cw, ch, top, top + h, mx, my);
		}
		g.disableScissor();
	}

	private static int pingColour(ServerData s) {
		return !online(s) ? 0xFFFF6B66 : s.ping < 100 ? 0xFF69DB7C : s.ping < 250 ? 0xFFFFC857 : 0xFFFF8A65;
	}

	private static String compact(int n) { return n < 1000 ? Integer.toString(n) : String.format(Locale.US, n < 10_000 ? "%.1fk" : "%.0fk", n / 1000f); }

	/** A ticket: the server on the left, a tear-off stub with the player count on the right. */
	private void ticket(GuiGraphics g, Font font, ServerData s, int index, int x, int y, int w, int h, int clipTop, int clipBottom, int mx, int my) {
		base(g, s, x, y, w, h, clipTop, clipBottom, mx, my);
		int stub = 52, cut = x + w - stub;
		Draw.round(g, cut - 4, y - 4, 8, 8, 4, 0xF0060608);                       // the two notches
		Draw.round(g, cut - 4, y + h - 4, 8, 8, 4, 0xF0060608);
		for (int dy = 8; dy < h - 8; dy += 6) g.fill(cut, y + dy, cut + 1, y + dy + 3, Theme.LINE_HI);

		icon(g, font, s, x + 9, y + 16, 34);
		int tx = x + 50, tw = w - 50 - stub - 6;
		Draw.text(g, font, Draw.fit(font, name(s), tw), tx, y + 10, 1.1f, Theme.WHITE, false);
		if (s.motd != null && online(s)) Motd.draw(g, Minecraft.getInstance().font, s.motd, tx, y + 29, tw, 2, false);
		else Draw.text(g, font, Draw.fit(font, status(s), tw), tx, y + 32, Theme.TEXT_FAINT);

		float sc = cut + stub / 2f;
		Draw.textCentered(g, font, online(s) ? compact(s.players.online()) : "\u2013", sc, y + 15, 1.4f, Theme.WHITE);
		Draw.textCentered(g, font, "playing", sc, y + 29, 0.8f, Theme.TEXT_FAINT);
		Draw.round(g, sc - 2.5f, y + 42, 5, 5, 2, pingColour(s));
		Draw.textCentered(g, font, online(s) ? s.ping + " ms" : "offline", sc, y + 51, 0.8f, Theme.TEXT_DIM);
		clicks(g, font, s, index, x, y, w, h, clipTop, clipBottom, cut - 9, y + 8);
	}

	/** One server per line: name and message on the left, players, ping and Join on the right. */
	private void row(GuiGraphics g, Font font, ServerData s, int index, int x, int y, int w, int h, int clipTop, int clipBottom, int mx, int my) {
		base(g, s, x, y, w, h, clipTop, clipBottom, mx, my);
		icon(g, font, s, x + 9, y + 7, 30);
		int tx = x + 47, tw = Math.max(40, w - 47 - 190);
		if (s.motd == null || !online(s)) Draw.text(g, font, Draw.fit(font, name(s), tw), tx, y + 18, Theme.WHITE);
		else {
			Draw.text(g, font, Draw.fit(font, name(s), tw), tx, y + 5, Theme.WHITE);
			Motd.draw(g, Minecraft.getInstance().font, s.motd, tx, y + 17, tw, 2, false);
		}
		Draw.textRight(g, font, online(s) ? compact(s.players.online()) + " online" : status(s), x + w - 124, y + 18, online(s) ? Theme.TEXT : 0xFFFF6B66);
		if (online(s)) {
			Draw.round(g, x + w - 116, y + 20, 5, 5, 2, pingColour(s));
			Draw.text(g, font, s.ping + " ms", x + w - 108, y + 18, Theme.TEXT_DIM);
		}
		clicks(g, font, s, index, x, y, w, h, clipTop, clipBottom, x + w - 12, y + 18);
		if (y + 11 >= clipTop && y + 33 <= clipBottom) button(g, font, "Join", x + w - 66, y + 11, 42, 22, true, mx, my, () -> join(s));
	}

	private boolean base(GuiGraphics g, ServerData s, int x, int y, int w, int h, int clipTop, int clipBottom, int mx, int my) {
		boolean inside = free() && my >= clipTop && my < clipBottom && in(mx, my, x, y, w, h), on = s == picked;
		int tint = tint(s);
		Draw.card(g, x, y, w, h, 11, inside ? 0xF21B1B20 : 0xE8111114, 0x00000000);
		for (int i = 6; i >= 1; i--) Draw.round(g, x, y, w * i / 9f, h, 11, (inside || on ? 0x0E : 0x09) << 24 | tint);   // a wash of the icon's colour
		Draw.ring(g, x, y, w, h, 11, 1, on ? Theme.ACCENT : inside ? Theme.LINE_HI : Theme.LINE);
		return inside;
	}

	/** The dots, and where clicking goes: the card picks (twice joins), the dots open its menu. */
	private void clicks(GuiGraphics g, Font font, ServerData s, int index, int x, int y, int w, int h, int clipTop, int clipBottom, int dx, int dy) {
		Draw.textCentered(g, font, "\u22ee", dx, dy, 1f, Theme.TEXT_DIM);
		int hy = Math.max(y, clipTop), hh = Math.min(y + h, clipBottom) - hy;
		hits.add(new Hit(x, hy, w, hh, () -> {
			long now = System.nanoTime();
			if (lastClickCard == index && picked == s && now - lastClickAt < 350_000_000L) join(s);
			picked = s;
			lastClickCard = index;
			lastClickAt = now;
		}));
		if (dy - 5 >= clipTop && dy + 13 <= clipBottom) hits.add(new Hit(dx - 10, dy - 5, 20, 20, () -> {
			menuFor = s;
			picked = s;
			removeArmed = false;
			menuX = dx - 100;
			menuY = dy + 15;
		}));
	}

	private void icon(GuiGraphics g, Font font, ServerData s, int x, int y, int size) {
		if (ServerIcons.draw(g, s.ip, x, y, size)) return;
		Draw.round(g, x, y, size, size, size / 2, Theme.S3);
		String n = name(s);
		Draw.textCentered(g, font, n.isEmpty() ? "?" : n.substring(0, 1).toUpperCase(Locale.ROOT), x + size / 2f, y + size / 2f - 5, 1.3f, Theme.WHITE);
	}

	/** The picked server, large. */
	private void panel(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my) {
		Draw.card(g, x, y, w, h, 16, 0xE60E0E11, Theme.LINE);
		if (picked == null) {
			Draw.textCentered(g, font, "Nothing picked", x + w / 2f, y + h / 2f - 4, 1f, Theme.TEXT_DIM);
			return;
		}
		ServerData s = picked;
		for (int i = 5; i >= 1; i--) Draw.round(g, x, y, w, 24 * i, 16, 0x09 << 24 | tint(s));
		icon(g, font, s, x + 14, y + 16, 56);
		Draw.text(g, font, Draw.fit(font, name(s), (int) ((w - 28) / 1.5f)), x + 14, y + 84, 1.5f, Theme.WHITE, false);
		Draw.text(g, font, Draw.fit(font, s.ip, w - 28), x + 14, y + 101, Theme.TEXT_DIM);
		if (s.motd != null && online(s)) Motd.draw(g, Minecraft.getInstance().font, s.motd, x + 14, y + 120, w - 28, 2, true);

		int ry = y + 152, third = (w - 28) / 3;
		stat(g, font, "Playing", online(s) ? compact(s.players.online()) : "\u2013", x + 14, ry, third - 4);
		stat(g, font, "Slots", online(s) ? compact(s.players.max()) : "\u2013", x + 14 + third, ry, third - 4);
		stat(g, font, "Ping", online(s) ? s.ping + "" : "\u2013", x + 14 + third * 2, ry, third - 4);
		String version = s.version == null || !online(s) ? status(s) : s.version.getString();
		Draw.textCentered(g, font, Draw.fit(font, version, w - 28), x + w / 2f, ry + 44, 1f, Theme.TEXT_FAINT);

		button(g, font, "Join", x + 12, y + h - 60, w - 24, 26, true, mx, my, () -> join(s));
		button(g, font, "Edit", x + 12, y + h - 30, (w - 30) / 2, 20, false, mx, my, () -> edit(s));
		button(g, font, "Copy address", x + 18 + (w - 30) / 2, y + h - 30, (w - 30) / 2, 20, false, mx, my, () -> Minecraft.getInstance().keyboardHandler.setClipboard(s.ip));
	}

	private void stat(GuiGraphics g, Font font, String label, String value, int x, int y, int w) {
		Draw.card(g, x, y, w, 34, 10, 0x14FFFFFF, 0x00000000);
		Draw.textCentered(g, font, value, x + w / 2f, y + 7, 1.2f, Theme.WHITE);
		Draw.textCentered(g, font, label, x + w / 2f, y + 22, 0.8f, Theme.TEXT_FAINT);
	}

	// ------------------------------------------------------------------------------------------ discover

	/** Public servers as a row of big cards: drag to swipe, or let them go round on their own. */
	private void carousel(GuiGraphics g, Font font, int mx, int my) {
		int n = FEATURED.length, cw = 300, ch = Math.min(230, vh - 150), cy = 56 + (vh - 56 - 96 - ch) / 2;
		long now = System.nanoTime();
		boolean over = in(mx, my, vw / 2 - cw / 2, cy, cw, ch);
		if (swiping || over || !free()) slidAt = now;
		else if (now - slidAt > 4_000_000_000L) { slideTarget = Math.round(slideTarget) + 1; slidAt = now; }
		if (!swiping) slide += (slideTarget - slide) * 0.14f;

		int middle = Math.round(slide);
		for (int off : new int[] {-2, 2, -1, 1, 0}) {
			int i = middle + off;
			float pos = i - slide;
			float scale = 1f - Math.min(1f, Math.abs(pos)) * 0.18f;
			float cx = vw / 2f + pos * (cw * 0.86f);
			if (cx + cw / 2f < 0 || cx - cw / 2f > vw) continue;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy + ch / 2f);
			g.pose().scale(scale, scale);
			Draw.pushAlpha(Math.max(0.25f, 1f - Math.abs(pos) * 0.5f));
			featured(g, font, Math.floorMod(i, n), -cw / 2, -ch / 2, cw, ch, off == 0);
			Draw.popAlpha();
			g.pose().popMatrix();
			g.nextStratum();
		}

		int dots = vw / 2 - n * 6;
		for (int i = 0; i < n; i++) {
			boolean on = Math.floorMod(middle, n) == i;
			Draw.round(g, dots + i * 12 + (on ? -2 : 0), cy + ch + 12, on ? 10 : 6, 6, 3, on ? Theme.ACCENT : 0x60FFFFFF);
		}
		String[] f = FEATURED[Math.floorMod(middle, n)];
		button(g, font, "Join", vw / 2 - 96, cy + ch + 26, 92, 26, true, mx, my, () -> join(new ServerData(f[0], f[1], ServerData.Type.OTHER)));
		boolean saved = servers.stream().anyMatch(s -> s.ip.equalsIgnoreCase(f[1]));
		button(g, font, saved ? "Saved" : "Save to mine", vw / 2 + 4, cy + ch + 26, 92, 26, false, mx, my, () -> {
			if (saved) return;
			list.add(new ServerData(f[0], f[1], ServerData.Type.OTHER), false);
			list.save();
			ServerProbe.reload();
			reload();
		});
		button(g, font, "\u2039", vw / 2 - cw / 2 - 40, cy + ch / 2 - 14, 28, 28, false, mx, my, () -> { slideTarget = Math.round(slideTarget) - 1; slidAt = System.nanoTime(); });
		button(g, font, "\u203a", vw / 2 + cw / 2 + 12, cy + ch / 2 - 14, 28, 28, false, mx, my, () -> { slideTarget = Math.round(slideTarget) + 1; slidAt = System.nanoTime(); });
	}

	private void featured(GuiGraphics g, Font font, int i, int x, int y, int w, int h, boolean front) {
		String[] f = FEATURED[i];
		ServerData d = ServerProbe.get(f[1]);
		int tint = tint(d);
		Draw.card(g, x, y, w, h, 20, 0xFA101013, 0x00000000);
		for (int k = 6; k >= 1; k--) Draw.round(g, x, y, w, h * k / 8f, 20, 0x0E << 24 | tint);
		Draw.ring(g, x, y, w, h, 20, 1, front ? Theme.ACCENT : Theme.LINE);
		if (!ServerIcons.draw(g, d.ip, x + w / 2 - 30, y + 18, 60)) {
			Draw.round(g, x + w / 2 - 30, y + 18, 60, 60, 30, Theme.S3);
			Draw.textCentered(g, font, f[0].substring(0, 1), x + w / 2f, y + 42, 2f, Theme.WHITE);
		}
		Draw.textCentered(g, font, f[0], x + w / 2f, y + 88, 1.8f, Theme.WHITE);
		Draw.textCentered(g, font, Draw.fit(font, f[2], w - 24), x + w / 2f, y + 110, 1f, Theme.TEXT);
		Draw.textCentered(g, font, ServerProbe.status(d), x + w / 2f, y + 128, 1f, Theme.TEXT_DIM);
		if (d.motd != null && ServerProbe.online(d)) Motd.draw(g, Minecraft.getInstance().font, d.motd, x + 16, y + 150, w - 32, 2, true);
		Draw.textCentered(g, font, f[1], x + w / 2f, y + h - 18, 1f, Theme.TEXT_FAINT);
	}

	private void menu(GuiGraphics g, Font font, int mx, int my) {
		ServerData s = menuFor;
		String[] labels = {"Edit", "Copy address", removeArmed ? "Really remove?" : "Remove"};
		int w = 104, x = Math.max(8, Math.min(vw - w - 8, menuX)), y = Math.min(vh - 66, menuY);
		hits.clear();                                                   // while the menu is open only it can be clicked
		Draw.card(g, x, y, w, 62, 10, 0xFA121215, Theme.LINE_HI);
		for (int i = 0; i < 3; i++) {
			int ry = y + 4 + i * 18;
			boolean hv = in(mx, my, x + 4, ry, w - 8, 18);
			if (hv) Draw.card(g, x + 4, ry, w - 8, 18, 6, 0x28FFFFFF, 0x00000000);
			Draw.text(g, font, labels[i], x + 11, ry + 5, i == 2 ? 0xFFFF8A85 : Theme.TEXT);
			int pick = i;
			hits.add(new Hit(x + 4, ry, w - 8, 18, () -> {
				if (pick == 2 && !removeArmed) { removeArmed = true; return; }
				menuFor = null;
				if (pick == 0) edit(s);
				else if (pick == 1) Minecraft.getInstance().keyboardHandler.setClipboard(s.ip);
				else { list.remove(s); list.save(); servers.remove(s); }
			}));
		}
	}

	// ------------------------------------------------------------------------------------------ actions

	private void join(ServerData s) {
		Minecraft mc = Minecraft.getInstance();
		pinger.removeAll();
		Recent.joining(s.name, true);
		ConnectScreen.startConnecting(this, mc, ServerAddress.parseString(s.ip), s, false, null);
	}

	private void add() {
		Minecraft mc = Minecraft.getInstance();
		ServerData nd = new ServerData("Minecraft Server", "", ServerData.Type.OTHER);
		mc.setScreen(new AddServerScreen(this, nd, false, ok -> {
			if (ok) { list.add(nd, false); list.save(); reload(); }
			mc.setScreen(this);
		}));
	}

	private void direct() {
		Minecraft mc = Minecraft.getInstance();
		ServerData nd = new ServerData("Direct", "", ServerData.Type.OTHER);
		mc.setScreen(new AddServerScreen(this, nd, true, ok -> {
			if (ok && !nd.ip.isBlank()) { list.add(nd, true); list.save(); join(nd); }
			else mc.setScreen(this);
		}));
	}

	private void edit(ServerData s) {
		Minecraft mc = Minecraft.getInstance();
		mc.setScreen(new AddServerScreen(this, s, false, ok -> {
			if (ok) { list.save(); ServerProbe.reload(); reload(); }
			mc.setScreen(this);
		}));
	}

	// ------------------------------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (e.button() != 0) { menuFor = null; sortOpen = false; return true; }
		double mx = e.x() / k, my = e.y() / k;
		if (discover) { swiping = true; swiped = false; dragFrom = (float) mx; dragSlide = slide; }
		for (int i = hits.size() - 1; i >= 0; i--) {                    // topmost first
			Hit h = hits.get(i);
			if (in(mx, my, h.x(), h.y(), h.w(), h.h())) { h.run().run(); return true; }
		}
		menuFor = null;
		sortOpen = false;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!swiping) return super.mouseDragged(e, dx, dy);
		float moved = (float) (e.x() / k) - dragFrom;
		if (Math.abs(moved) > 4) swiped = true;
		slide = dragSlide - moved / 258f;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (!swiping) return super.mouseReleased(e);
		swiping = false;
		if (swiped) slideTarget = Math.round(slide + (slide - dragSlide) * 0.3f);     // a flick carries on a little
		slidAt = System.nanoTime();
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (discover) { slideTarget = Math.round(slideTarget) - (float) Math.signum(sy + sx); slidAt = System.nanoTime(); }
		scrollTarget -= (float) sy * 60f;
		menuFor = null;
		sortOpen = false;
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		if (!discover && search.length() < 40) search += e.codepointAsString();
		scrollTarget = 0;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int key = e.key();
		if (key == GLFW.GLFW_KEY_ESCAPE && (sortOpen || menuFor != null || !search.isEmpty())) {
			if (sortOpen) sortOpen = false; else if (menuFor != null) menuFor = null; else search = "";
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE) {
			if (!search.isEmpty()) search = search.substring(0, search.offsetByCodePoints(search.length(), -1));
			return true;
		}
		if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && picked != null) { join(picked); return true; }
		if (key == GLFW.GLFW_KEY_F5) { reload(); return true; }
		return super.keyPressed(e);
	}
}
