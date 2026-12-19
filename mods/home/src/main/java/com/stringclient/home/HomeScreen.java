package com.stringclient.home;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Ease;
import com.stringclient.core.ui.IconArt;
import com.stringclient.core.ui.Theme;
import com.stringclient.ui.Frame;
import com.stringclient.ui.Glyphs;
import com.stringclient.ui.Hit;
import com.stringclient.ui.HomeModel;
import com.stringclient.ui.HomeUiKt;
import com.stringclient.ui.Place;
import com.stringclient.ui.Row;
import com.stringclient.ui.Run;
import net.minecraft.sounds.SoundSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * The StringClient home screen. It replaces the title screen.
 *
 * The background and your player are drawn by the game; everything else is drawn by Jetpack Compose
 * ({@code HomeUi}) in a 1280 x 720 design space, so it looks the same at every window size.
 */
public class HomeScreen extends Screen {
	private static final Path SAVE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("home.properties");
	private static boolean walkedIn = false;                 // the walk-in plays once per launch
	private static float movedX, movedY;                     // how far you have carried the player from the platform
	private static boolean loaded = false;

	private PlayerStage stage;
	private final UiSurface surface = new UiSurface();
	private Frame frame;
	private List<Hit> hits = new ArrayList<>();
	private int places;
	private final Map<String, LevelSummary> worlds = new HashMap<>();
	private boolean turning;                                 // right-dragging to rotate the player
	private String open = "";                                // which dropdown is open
	private String dragging = "";                            // a volume slider being dragged
	private static int theme = -1;
	private static boolean music = true;
	private List<Row> acctRows = new ArrayList<>();
	private List<Accounts.Account> acctRef = new ArrayList<>();
	private String note = "";
	private long noteUntil;

	// the player's box from the last frame, for clicks
	private int[] box = {0, 0, 0, 0};
	private float playerH = 328;
	private boolean carrying;
	private double grabX, grabY, dragged;
	private long lastDragNanos, walkedAt = System.nanoTime();

	public HomeScreen() {
		super(Component.literal("StringClient"));
		loadSpot();
	}

	@Override public void tick() { ServerProbe.tick(); }
	@Override public boolean isPauseScreen() { return false; }

	/** Calm in-game music on the home screen, starting right away (your Music volume applies). */
	@Override
	public net.minecraft.sounds.Music getBackgroundMusic() {
		theme();
		return music ? new net.minecraft.sounds.Music(net.minecraft.sounds.SoundEvents.MUSIC_CREATIVE, 20, 100, true) : null;
	}
	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }

	@Override public void removed() { surface.close(); }

	@Override
	protected void init() {
		if (stage == null) {
			stage = new PlayerStage(!walkedIn);
			walkedIn = true;
		}
		Minecraft mc = Minecraft.getInstance();
		ServerList list = new ServerList(mc);
		list.load();
		for (int i = 0; i < list.size(); i++) ServerIcons.register(list.get(i));
		try {
			mc.getLevelSource().loadLevelSummaries(mc.getLevelSource().findLevelCandidates()).thenAccept(all ->
				mc.execute(() -> all.forEach(w -> worlds.put(w.getLevelId(), w))));
		} catch (Exception ignored) { /* no saves folder yet: that is fine */ }
	}

	// ------------------------------------------------------------------------- remembered spot

	private static void loadSpot() {
		if (loaded) return;
		loaded = true;
		try (InputStream in = Files.newInputStream(SAVE)) {
			Properties p = new Properties();
			p.load(in);
			movedX = Float.parseFloat(p.getProperty("movedX", "0"));
			movedY = Float.parseFloat(p.getProperty("movedY", "0"));
		} catch (Exception ignored) { /* first run */ }
	}

	private static void saveSpot() {
		try {
			Files.createDirectories(SAVE.getParent());
			Properties p = new Properties();
			p.setProperty("movedX", String.valueOf(movedX));
			p.setProperty("movedY", String.valueOf(movedY));
			try (OutputStream out = Files.newOutputStream(SAVE)) { p.store(out, "StringClient home: where your player stands"); }
		} catch (Exception e) { System.err.println("[StringClient] could not save the player's spot: " + e); }
	}

	// ------------------------------------------------------------------------- helpers

	private static boolean over(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private PlayerSkin skin() {
		Minecraft mc = Minecraft.getInstance();
		return mc.getSkinManager().createLookup(mc.getGameProfile(), false).get();
	}

	private String name() { return Minecraft.getInstance().getUser().getName(); }

	private void say(String text) { note = text; noteUntil = System.nanoTime() + 3_000_000_000L; }

	private void soon(String what) { Minecraft.getInstance().setScreen(new SoonScreen(this, what)); }

	/** GUI units per design unit. */
	private float unit() { return frame.getScale() / Minecraft.getInstance().getWindow().getGuiScale(); }

	private float playerX() { return 950 + frame.getDx() + movedX; }
	private float floorY() { return 590 + frame.getDy() / 2 + movedY; }

	// ------------------------------------------------------------------------- render

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		frame = surface.frame();
		float s = unit();
		float dmx = mx / s, dmy = my / s;                       // the mouse in design units

		switch (theme()) {
			case 2, 3 -> {                                        // the snowy meadow, or the last place you stood
				int old = Backdrop.selected;
				Backdrop.selected = theme() == 3 && Backdrop.hasPlace() ? Backdrop.LAST : Backdrop.WORLD;
				Backdrop.draw(g, width, height);
				Backdrop.selected = old;
				g.fill(0, 0, width, height, 0x44000000);
			}
			case 1 -> {
				UiSurface.background(g, width, height);
				g.fill(0, 0, width, height, 0x70081238);
			}
			default -> UiSurface.background(g, width, height);
		}

		g.pose().pushMatrix();
		g.pose().scale(s, s);
		walk();
		UiSurface.rings(g, playerX(), floorY());
		box = stage.render(g, playerX(), floorY() + 8, playerH, Math.round(dmx), Math.round(dmy));
		g.pose().popMatrix();

		String hover = "";
		HomeModel model = model("");
		hits = new ArrayList<>(HomeUiKt.homeHits(frame, places, open, acctRows.size()));
		for (Hit hit : hits) if (hit.contains(dmx, dmy)) { hover = hit.getId(); break; }
		if (!hover.isEmpty()) model = model(hover);
		if (!surface.draw(g, model)) plain(g);
		face(g, s);
		song(g, s);

		g.pose().pushMatrix();
		g.pose().scale(s, s);
		wheel(g, this.font, Math.round(dmx), Math.round(dmy));
		g.pose().popMatrix();
	}

	/** Your face (and hat layer) as a circle inside the ring on the name card, drawn a thin line at a time. */
	private void face(GuiGraphics g, float s) {
		PlayerSkin skin = skin();
		if (skin == null) return;
		Identifier tex = PlayerStage.localSkin != null ? PlayerStage.localSkin : skin.body().texturePath();
		g.pose().pushMatrix();
		g.pose().scale(s, s);
		g.pose().translate(1043.2f + frame.getDx(), 33.2f);       // 32 units across
		g.pose().scale(32f / 96f, 32f / 96f);                     // drawn 96 lines tall, so the edge is smooth
		for (int head : new int[] {8, 40}) {                      // face, then hat
			for (int y = 0; y < 96; y++) {
				float dy = y + 0.5f - 48;
				int x = Math.round(48 - (float) Math.sqrt(48 * 48 - dy * dy)), w = 96 - 2 * x;
				if (w > 0) g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, (float) (head * 12 + x), (float) (8 * 12 + y), w, 1, w, 1, 64 * 12, 64 * 12, 0xFFFFFFFF);
			}
		}
		g.pose().popMatrix();
	}

	/** The song's name, progress and time, drawn every frame so they move smoothly. Long names scroll. */
	private void song(GuiGraphics g, float s) {
		NowPlaying.Track t = NowPlaying.current();
		float x = 840 + frame.getDx(), y = 626 + frame.getDy();
		g.pose().pushMatrix();
		g.pose().scale(s, s);
		g.pose().translate(x, y);
		scrolling(g, t == null ? "Nothing playing" : t.title(), 74, 13, 176, 1.7f, 0xFFFFFFFF);
		scrolling(g, t == null ? "Play a song" : t.artist(), 74, 36, 176, 1.3f, 0xFFB4B4B8);
		// three bars that dance while a song is playing
		float artistWidth = this.font.width(t == null ? "Play a song" : t.artist()) * 1.3f;
		float barX = 74 + Math.min(150, artistWidth + 8);
		double now = System.nanoTime() / 1e9;
		boolean live = t != null && t.playing();
		for (int i = 0; i < 3; i++) {
			int height = live ? 3 + (int) Math.round(8 * Math.abs(Math.sin(now * (4.2 + i * 1.9) + i * 1.3))) : 3;
			g.fill((int) barX + i * 5, 49 - height, (int) barX + i * 5 + 3, 49, live ? 0xFFE9E3D3 : 0x669A9AA2);
		}
		float part = t != null && t.dur() > 0 ? Math.min(1f, t.millis() / (t.dur() * 1000f)) : 0f;
		g.fill(74, 61, 300, 64, 0x40FFFFFF);
		g.pose().pushMatrix();
		g.pose().translate(74, 61);
		g.pose().scale(226 * part, 1);                           // a fraction of a unit at a time
		g.fill(0, 0, 1, 3, 0xFFE9E3D3);
		g.pose().popMatrix();
		if (t != null && t.dur() > 0) {
			String time = clock(t.millis() / 1000);
			g.pose().translate(350 - this.font.width(time) * 1.2f, 58);
			g.pose().scale(1.2f, 1.2f);
			g.drawString(this.font, time, 0, 0, 0xFF9A9AA2, false);
		}
		g.pose().popMatrix();
	}

	private static String clock(long secs) { return String.format("%d:%02d", secs / 60, secs % 60); }

	private void scrolling(GuiGraphics g, String text, int x, int y, int room, float size, int colour) {
		float wide = this.font.width(text) * size;
		float shift = 0;
		if (wide > room) {                                       // wait, glide to the end, wait, start again
			double over = wide - room, glide = over / 24, round = glide + 4;
			double at = System.nanoTime() / 1e9 % round;
			shift = (float) (Math.max(0, Math.min(glide, at - 2)) * 24);
		}
		g.enableScissor(x, y - 2, x + room, y + (int) (10 * size) + 2);
		g.pose().pushMatrix();
		g.pose().translate(x - shift, y);
		g.pose().scale(size, size);
		g.drawString(this.font, text, 0, 0, colour, true);
		g.pose().popMatrix();
		g.disableScissor();
	}

	private static String played() {
		long mins = (System.currentTimeMillis() - HomeMod.STARTED) / 60_000L;
		return mins < 1 ? "under a minute" : mins < 60 ? mins + " min" : mins / 60 + "h " + mins % 60 + "m";
	}

	private static int theme() {
		if (theme < 0) {
			Properties p = new Properties();
			try (InputStream in = Files.newInputStream(SAVE.resolveSibling("look.properties"))) { p.load(in); } catch (Exception ignored) { /* first run */ }
			try { theme = Math.max(0, Math.min(3, Integer.parseInt(p.getProperty("theme", "0")))); } catch (NumberFormatException e) { theme = 0; }
			music = !"false".equals(p.getProperty("music"));
		}
		return theme;
	}

	private static void saveLook() {
		try {
			Files.createDirectories(SAVE.getParent());
			Files.writeString(SAVE.resolveSibling("look.properties"), "theme=" + theme + "\nmusic=" + music + "\n");
		} catch (java.io.IOException e) { System.err.println("[StringClient] could not save the look: " + e); }
	}

	private static void setTheme(int i) { theme(); theme = i; saveLook(); }
	private static boolean lobbyMusic() { theme(); return music; }
	private static void setLobbyMusic(boolean on) {
		theme();
		music = on;
		saveLook();
		var manager = Minecraft.getInstance().getMusicManager();
		if (!on) manager.stopPlaying();
	}

	private void screenshots() {
		Path shots = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
		try { Files.createDirectories(shots); } catch (java.io.IOException e) { System.err.println("[StringClient] no screenshots folder: " + e); }
		net.minecraft.util.Util.getPlatform().openPath(shots);
	}

	/** Reads the saved accounts again (decrypting each once), and lists the one you are signed in as first. */
	private void refreshAccounts() {
		acctRows = new ArrayList<>();
		acctRef = new ArrayList<>();
		String now = name();
		List<Accounts.Account> saved = Accounts.list();
		boolean known = saved.stream().anyMatch(a -> a.name().equals(now));
		if (!known) { acctRows.add(new Row("now", now, "Not saved yet", true)); acctRef.add(null); }
		for (Accounts.Account a : saved) {
			if (acctRows.size() >= 4) break;
			acctRows.add(new Row("a", a.name(), a.expired() ? "Sign-in ran out" : "Saved", a.name().equals(now)));
			acctRef.add(a);
		}
	}

	private void switchTo(int i) {
		if (i >= acctRef.size() || acctRef.get(i) == null || acctRows.get(i).getOn()) return;
		String result = Accounts.use(acctRef.get(i));
		if (result.isEmpty()) Minecraft.getInstance().setScreen(new HomeScreen());
		else say(result);
	}

	/** Opens your Discord invite, if you have put one in the config file. */
	private void discord() {
		Path file = SAVE.resolveSibling("links.properties");
		Properties p = new Properties();
		try {
			if (!Files.exists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, "# Paste your invite after the = sign\ndiscord=\n");
			}
			try (InputStream in = Files.newInputStream(file)) { p.load(in); }
		} catch (java.io.IOException e) { System.err.println("[StringClient] could not read links: " + e); }
		String url = p.getProperty("discord", "").trim();
		if (url.startsWith("https://")) net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this, url);
		else say("No Discord link set yet");
	}

	/** Plain boxes, only if Compose cannot run. */
	private void plain(GuiGraphics g) {
		float s = unit();
		g.pose().pushMatrix();
		g.pose().scale(s, s);
		for (Hit hit : hits) {
			g.fill((int) hit.getX(), (int) hit.getY(), (int) (hit.getX() + hit.getW()), (int) (hit.getY() + hit.getH()), 0xE01D1D21);
			String label = hit.getId().substring(hit.getId().indexOf(':') + 1);
			g.drawString(this.font, label, (int) hit.getX() + 4, (int) hit.getY() + 4, 0xFFFFFFFF, true);
		}
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------------- what the screen shows

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private HomeModel model(String hover) {
		List<Place> list = new ArrayList<>();
		for (int i = 0; i < Math.min(3, Recent.history.size()); i++) list.add(place(Recent.history.get(i)));
		places = list.size();
		NowPlaying.Track t = NowPlaying.current();
		String song = t == null ? "Nothing playing" : t.title(), artist = t == null ? "Play a song" : t.artist();
		float progress = 0f;                                     // drawn live, see song()
		Glyphs art = t == null ? null : albumArt(t.art());
		if (art == null) art = image("textures/item/music_disc_cat.png");
		float tagY = Math.max(200, floorY() - 337);
		var options = Minecraft.getInstance().options;
		return new HomeModel(name(), LocalTime.now().format(CLOCK), null, list, song, artist, progress, t != null && t.playing(), art,
			noteUntil > System.nanoTime() ? note : "", hover, playerX(), tagY, true, open, played(), theme(), acctRows, lobbyMusic(),
			options.getSoundSourceOptionInstance(SoundSource.MUSIC).get().floatValue(), options.getSoundSourceOptionInstance(SoundSource.MASTER).get().floatValue());
	}

	private Place place(String[] e) {
		return e[0].equals("server") ? serverPlace(e) : worldPlace(e);
	}

	private Place serverPlace(String[] e) {
		String ip = e[3];
		ServerData d = ServerProbe.get(ip);
		boolean online = ServerProbe.online(d);
		List<List<Run>> motd = online && d.motd != null ? runs(d.motd) : List.of(List.of(new Run(online ? "" : ServerProbe.status(d).replace("\u2026", "..."), 0xFFC9C9CF)));
		String players = "Offline";
		int bars = 0;
		String ping = "";
		if (online) {
			players = String.format(Locale.US, "%,d / %,d", d.players.online(), d.players.max());
			if (players.length() < 12) players += " players";
			bars = d.ping < 30 ? 5 : d.ping < 90 ? 4 : d.ping < 180 ? 3 : d.ping < 300 ? 2 : 1;
			ping = d.ping + " ms";
		}
		Glyphs logo = icon("server:" + ip, ServerIcons.bytes(ip));
		if (logo == null) logo = image("textures/misc/unknown_server.png");
		return new Place(ServerProbe.nameFor(ip, e[1]), players, motd, logo, bars, ping, true);
	}

	private Place worldPlace(String[] e) {
		LevelSummary w = worlds.get(e[2]);
		String sub = "World", opened = "";
		Glyphs logo = null;
		if (w != null) {
			String mode = w.getGameMode().getName(), difficulty = w.getSettings().difficulty().getKey();
			sub = Character.toUpperCase(mode.charAt(0)) + mode.substring(1) + ", " + difficulty;
			long days = Math.max(0, (System.currentTimeMillis() - w.getLastPlayed()) / 86_400_000L);
			opened = "Last opened " + (days == 0 ? "today" : days == 1 ? "yesterday" : days + " days ago");
			try {
				Path file = w.getIcon();
				if (file != null && Files.isRegularFile(file)) logo = icon("world:" + e[2], Files.readAllBytes(file));
			} catch (Exception ignored) { /* a grass block stands in */ }
		}
		if (logo == null) logo = image("textures/block/grass_block_side.png");
		return new Place(e[1], sub, List.of(List.of(new Run(opened, 0xFFC9C9CF))), logo, -1, "", false);
	}

	/** The message of the day as coloured pieces, in the server's own colours where it set them. */
	private List<List<Run>> runs(Component motd) {
		List<List<Run>> lines = new ArrayList<>();
		for (var raw : this.font.getSplitter().splitLines(motd, 100_000, Style.EMPTY)) {
			if (lines.size() == 2) break;
			int fallback = lines.isEmpty() ? 0xFFC9C9CF : 0xFFE9E3D3;
			List<Run> out = new ArrayList<>();
			StringBuilder text = new StringBuilder();
			int[] colour = {fallback};
			Language.getInstance().getVisualOrder(raw).accept((i, style, code) -> {
				TextColor own = style.getColor();
				int c = own == null ? fallback : 0xFF000000 | own.getValue();
				if (c != colour[0] && !text.isEmpty()) { out.add(new Run(text.toString(), colour[0])); text.setLength(0); }
				colour[0] = c;
				if (!text.isEmpty() || !out.isEmpty() || !Character.isWhitespace(code)) text.appendCodePoint(code);
				return true;
			});
			String last = text.toString().stripTrailing();
			if (!last.isEmpty()) out.add(new Run(last, colour[0]));
			if (!out.isEmpty()) lines.add(out);
		}
		return lines;
	}

	// ------------------------------------------------------------------------- pictures

	private static final Map<String, Glyphs> PICTURES = new HashMap<>();
	private static final Map<String, byte[]> SOURCES = new HashMap<>();

	private static Glyphs pixels(NativeImage img) {
		int w = img.getWidth(), h = Math.min(img.getHeight(), w);          // animated textures: first frame only
		int[] out = new int[w * h];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out[y * w + x] = img.getPixel(x, y);
		return new Glyphs(w, h, out);
	}

	/** One of the game's own textures. */
	static Glyphs image(String path) {
		return PICTURES.computeIfAbsent(path, key -> {
			try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(Identifier.withDefaultNamespace(path)).open();
				 NativeImage img = NativeImage.read(in)) {
				return pixels(img);
			} catch (Exception e) {
				System.err.println("[StringClient] could not read " + path + ": " + e);
				return new Glyphs(16, 16, new int[256]);
			}
		});
	}

	/** A server's or world's own icon; null when it has none. Decoded again only when the bytes change. */
	private static Glyphs icon(String key, byte[] png) {
		if (png == null) return null;
		if (!Arrays.equals(SOURCES.get(key), png)) {
			SOURCES.put(key, png);
			try (NativeImage img = NativeImage.read(png)) {
				PICTURES.put(key, pixels(img));
			} catch (Exception e) {
				PICTURES.remove(key);
			}
		}
		return PICTURES.get(key);
	}

	private static String artKey = "";
	private static Glyphs artPicture;

	/** The cover of what is playing, cropped square and shrunk. */
	private static Glyphs albumArt(String key) {
		if (key.equals(artKey)) return artPicture;
		artKey = key;
		artPicture = null;
		if (key.isEmpty()) return null;
		try {
			java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(new java.io.File(key.substring(0, key.indexOf('?'))));
			if (src == null) return null;
			int n = 72, side = Math.min(src.getWidth(), src.getHeight());
			int[] out = new int[n * n];
			for (int y = 0; y < n; y++) for (int x = 0; x < n; x++)
				out[y * n + x] = 0xFF000000 | src.getRGB((src.getWidth() - side) / 2 + x * side / n, (src.getHeight() - side) / 2 + y * side / n);
			artPicture = new Glyphs(n, n, out);
		} catch (Exception ignored) { /* no picture: the disc stays */ }
		return artPicture;
	}

	// ---- emote wheel, opened with a right-click on the player: a full ring around him
	private static final String[] EMOTES = {"Wave", "Dance", "Jump", "Cheer", "Spin", "Point", "Bow", "Flex"};
	private boolean wheelOpen;
	private final Ease.Glide wheelAnim = new Ease.Glide(0f, 16f);

	private float[] wheelPos(int i) {
		float cx = (box[0] + box[2]) / 2f, cy = (box[1] + box[3]) / 2f;
		double a = -Math.PI / 2 + i * 2 * Math.PI / EMOTES.length;
		float r = Math.max(68f, playerH * 0.66f) * Math.max(0.2f, wheelAnim.value);
		return new float[] {cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, cx, cy};
	}

	private void wheel(GuiGraphics g, Font font, int mx, int my) {
		wheelAnim.target = wheelOpen ? 1f : 0f;
		float t = wheelAnim.update();
		if (t < 0.03f) return;
		Draw.pushAlpha(Math.min(1f, t));
		int hovered = -1;
		for (int i = 0; i < EMOTES.length; i++) {
			float[] p = wheelPos(i);
			boolean hv = Math.hypot(mx - p[0], my - p[1]) <= 19;
			if (hv) hovered = i;
			Draw.card(g, p[0] - 19, p[1] - 19, 38, 38, 19, hv ? Theme.ACCENT : 0xE0101013, hv ? Theme.ACCENT_HI : Theme.LINE_HI);
			IconArt.draw(g, IconArt.emote(i), p[0] - 12, p[1] - 12, 24, hv ? Theme.ON_ACCENT : Theme.WHITE);
		}
		if (hovered >= 0) {
			float[] p = wheelPos(hovered);
			float ty = p[1] < p[3] ? p[1] - 34 : p[1] + 24;
			Draw.textCentered(g, font, EMOTES[hovered], p[0], ty, 1f, Theme.WHITE);
		}
		Draw.popAlpha();
	}

	private static long discordCheckAt = 0;
	private static boolean discordUp = false;


	/** WASD walks him around. */
	private void walk() {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - walkedAt) / 1e9f);
		walkedAt = now;
		var window = Minecraft.getInstance().getWindow();
		int dx = (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_D) ? 1 : 0) - (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_A) ? 1 : 0);
		int dz = (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_W) ? 1 : 0) - (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_S) ? 1 : 0);
		stage.moving = (dx != 0 || dz != 0) && !carrying && !stage.arriving();
		if (stage.moving) {
			stage.heading = dx != 0 ? -dx * (dz > 0 ? 130f : dz < 0 ? 45f : 80f) : dz > 0 ? 180f : 0f;
			movedX += dx * 220 * dt;
			movedY -= dz * 130 * dt;
		}
		// keep him in the open part of the screen, clear of the menu
		movedX = Math.max(-170, Math.min(170, movedX));
		movedY = Math.max(-40, Math.min(60, movedY));
	}

	// ------------------------------------------------------------------------- actions

	private void openPanel(String which) {
		open = open.equals(which) ? "" : which;
		if (open.equals("account")) refreshAccounts();
	}

	private void run(String id) {
		Minecraft mc = Minecraft.getInstance();
		String what = id.substring(id.indexOf(':') + 1);
		switch (id) {
			case "link:Wardrobe", "link:Store", "link:Blog", "tile:Friends" -> soon(what);
			case "tile:Multiplayer" -> ServersScreen.open(this);
			case "tile:Singleplayer" -> mc.setScreen(new WorldsScreen(this));
			case "tile:Stats", "menu:stats" -> mc.setScreen(new StatsScreen(this));
			case "tile:MC Settings", "tool:gear_small" -> mc.setScreen(SettingsScreen.minecraft(this, ""));
			case "menu:sound" -> mc.setScreen(SettingsScreen.minecraft(this, "Sound"));
			case "tool:client" -> mc.setScreen(SettingsScreen.mods(this));
			case "tool:discord", "menu:discord" -> discord();
			case "tool:bell" -> say("No new notifications");
			case "tool:photo" -> openPanel("lobby");
			case "tool:dots" -> openPanel("more");
			case "tool:quit" -> openPanel("quit");
			case "tool:music" -> openPanel("music");
			case "quit:no" -> open = "";
			case "quit:yes" -> mc.stop();
			case "card", "friend" -> openPanel("account");
			case "menu:skin" -> mc.setScreen(new SkinScreen(this));
			case "menu:setup" -> mc.setScreen(new WelcomeScreen());
			case "menu:shots" -> screenshots();
			case "acct:save" -> { say(Accounts.remember()); refreshAccounts(); }
			case "toggle:lobby" -> setLobbyMusic(!lobbyMusic());
			case "join" -> {
				if (Recent.history.isEmpty()) ServersScreen.open(this);
				else Recent.replay(this, 0);
			}
			case "list" -> {
				if (!Recent.history.isEmpty() && Recent.history.get(0)[0].equals("world")) mc.setScreen(new WorldsScreen(this));
				else ServersScreen.open(this);
			}
			case "prev" -> NowPlaying.previous();
			case "play" -> NowPlaying.playPause();
			case "next" -> NowPlaying.next();
			default -> {
				if (id.startsWith("recent:")) Recent.replay(this, Integer.parseInt(what));
				else if (id.startsWith("scene:")) setTheme(Integer.parseInt(what));
				else if (id.startsWith("acct:")) switchTo(Integer.parseInt(what));
			}
		}
	}

	/** Moves one of the volume sliders in a dropdown to where the mouse is. */
	private void slide(String id, double mx) {
		for (Hit h : hits) {
			if (!h.getId().equals(id)) continue;
			double f = Math.max(0, Math.min(1, (mx - h.getX()) / h.getW()));
			var options = Minecraft.getInstance().options;
			options.getSoundSourceOptionInstance(id.equals("slider:game") ? SoundSource.MASTER : SoundSource.MUSIC).set(f);
			return;
		}
	}

	// ------------------------------------------------------------------------- input

	private MouseButtonEvent design(MouseButtonEvent e) {
		float s = unit();
		return new MouseButtonEvent(e.x() / s, e.y() / s, e.buttonInfo());
	}

	/** Left click waves, left drag carries, right drag turns, middle click opens the emotes. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (frame == null) return false;
		MouseButtonEvent e = design(event);
		boolean onPlayer = over(e.x(), e.y(), box[0], box[1], box[2] - box[0], box[3] - box[1]);
		if (e.button() == 2) { wheelOpen = !wheelOpen; return true; }
		if (wheelOpen && e.button() == 0) {
			for (int w = 0; w < EMOTES.length; w++) {
				float[] p = wheelPos(w);
				if (Math.hypot(e.x() - p[0], e.y() - p[1]) <= 18) { stage.emote(w); wheelOpen = false; return true; }
			}
			if (!onPlayer) wheelOpen = false;
		}
		if (e.button() == 0) {
			for (Hit hit : hits) {
				if (!hit.contains(e.x(), e.y())) continue;
				String id = hit.getId();
				Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
				if (id.startsWith("slider:")) { dragging = id; slide(id, e.x()); return true; }
				String before = open;
				run(id);
				boolean inside = id.startsWith("scene:") || id.equals("toggle:lobby") || id.equals("acct:save");
				if (open.equals(before) && !inside) open = "";
				return true;
			}
			if (!open.isEmpty()) { open = ""; return true; }       // a click elsewhere closes the dropdown
		}
		if (onPlayer) {
			dragged = 0;
			lastDragNanos = System.nanoTime();
			if (e.button() == 0) {
				carrying = true;
				grabX = e.x() - movedX;
				grabY = e.y() - movedY;
				stage.setCarried(true);
			} else if (e.button() == 1) {
				turning = true;
			}
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (!dragging.isEmpty()) { slide(dragging, event.x() / unit()); return true; }
		if (turning) {
			stage.turn((float) (dx / unit()) * 0.7f);
			return true;
		}
		if (!carrying) return super.mouseDragged(event, dx, dy);
		MouseButtonEvent e = design(event);
		dragged += Math.abs(dx) + Math.abs(dy);
		long now = System.nanoTime();
		float secs = Math.max(0.004f, (now - lastDragNanos) / 1_000_000_000f);
		lastDragNanos = now;
		stage.carrySpeed((float) (dx / unit() / secs));
		movedX = (float) (e.x() - grabX);
		movedY = (float) (e.y() - grabY);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (!dragging.isEmpty()) { dragging = ""; Minecraft.getInstance().options.save(); return true; }
		if (turning) { turning = false; return true; }
		if (!carrying) return super.mouseReleased(event);
		carrying = false;
		stage.setCarried(false);
		if (dragged < 4) stage.wave(); else saveSpot();
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (frame != null && over(mx / unit(), my / unit(), box[0], box[1], box[2] - box[0], box[3] - box[1])) { stage.turn((float) sy * 18f); return true; }
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { openPanel("account"); return true; }
		return super.keyPressed(e);
	}
}
