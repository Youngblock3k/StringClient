package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import com.stringclient.core.ui.Background;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** The background behind the StringClient screens: our own animated one, or the view from where you last left. */
final class Backdrop {
	private Backdrop() {}

	static final String[] NAMES = {"World", "Classic", "Recent"};
	static final int WORLD = 0, LAST = 2;
	static final String[] ABOUT = {"A snowy meadow", "The animated sky", "The last place you played"};
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("stringclient");
	private static final Path SAVE = DIR.resolve("theme.txt");
	static int selected = load();

	private static int load() {
		try {
			String v = Files.readString(SAVE).trim();
			for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(v)) return i;
			if (v.equals("Last location")) return LAST;
			if (v.equals("StringClient")) return 1;
		} catch (Exception e) { /* not chosen yet */ }
		return WORLD;
	}

	// ---- the block world: rendered once on a background thread, then kept as a texture
	private static final Identifier SCENE = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/world_scene");
	private static final int SW = 1920, SH = 1080;
	private static final Identifier PLACE = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/last_place");
	/** Set when you have been somewhere new, so it is built again. */
	static volatile boolean placeStale = true;
	private static boolean placeBuilding, placeReady;

	/** True once there is somewhere to show for "Recent". */
	static boolean hasPlace() { return Files.exists(LastPlace.FILE); }

	private static void buildPlace() {
		placeStale = false;
		if (!Files.exists(LastPlace.FILE)) return;
		placeBuilding = true;
		java.util.concurrent.CompletableFuture.supplyAsync(() -> {
			try (InputStream in = Files.newInputStream(LastPlace.FILE)) {
				int[] sharp = PlaceScene.render(PlaceScene.read(in), SW, SH);
				return new int[][] {sharp, soften(sharp)};
			}
			catch (Exception e) { System.err.println("[StringClient] could not rebuild your last spot: " + e); return null; }
		}).whenComplete((px, error) -> Minecraft.getInstance().execute(() -> {
			placeBuilding = false;
			if (px != null) { register(PLACE, px[0]); register(PLACE_SOFT, px[1]); placeReady = true; }
		}));
	}

	private static final Identifier SCENE_SOFT = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/world_scene_soft");
	private static final Identifier PLACE_SOFT = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/last_place_soft");
	private static Identifier softShown;

	/** Redraws the background, blurred, inside one rounded rectangle: the glass under a button. */
	static void frost(GuiGraphics g, int w, int h, int x, int y, int bw, int bh, int r) {
		if (softShown == null) return;
		for (int row = 0; row < r; row++) {                           // the rounded top and bottom, a row at a time
			int in = r - (int) Math.floor(Math.sqrt(r * r - (r - row - 0.5) * (r - row - 0.5)));
			patch(g, w, h, x + in, y + row, x + bw - in, y + row + 1);
			patch(g, w, h, x + in, y + bh - row - 1, x + bw - in, y + bh - row);
		}
		patch(g, w, h, x, y + r, x + bw, y + bh - r);
	}

	private static void patch(GuiGraphics g, int w, int h, int x1, int y1, int x2, int y2) {
		if (x2 <= x1 || y2 <= y1) return;
		g.enableScissor(x1, y1, x2, y2);
		cover(g, softShown, SW / 2, SH / 2, w, h);
		g.disableScissor();
	}

	/** Half-size, box-blurred three times: close to a soft lens, and cheap. See-through sky stays see-through. */
	private static int[] soften(int[] px) {
		int w = SW / 2, h = SH / 2;
		int[] a = new int[w * h], b = new int[w * h];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) a[y * w + x] = px[y * 2 * SW + x * 2];
		for (int pass = 0; pass < 3; pass++) {
			blurLine(a, b, w, h, 1, w, 7);
			blurLine(b, a, h, w, w, 1, 7);
		}
		return a;
	}

	private static void blurLine(int[] from, int[] to, int length, int lines, int step, int stride, int r) {
		for (int line = 0; line < lines; line++) {
			int at = line * stride, al = 0, red = 0, gr = 0, bl = 0, n = 2 * r + 1;
			for (int i = -r; i <= r; i++) {
				int c = from[at + Math.max(0, Math.min(length - 1, i)) * step];
				al += c >>> 24; red += c >> 16 & 255; gr += c >> 8 & 255; bl += c & 255;
			}
			for (int i = 0; i < length; i++) {
				to[at + i * step] = al / n << 24 | red / n << 16 | gr / n << 8 | bl / n;
				int out = from[at + Math.max(0, i - r) * step], in = from[at + Math.min(length - 1, i + r + 1) * step];
				al += (in >>> 24) - (out >>> 24); red += (in >> 16 & 255) - (out >> 16 & 255);
				gr += (in >> 8 & 255) - (out >> 8 & 255); bl += (in & 255) - (out & 255);
			}
		}
	}

	private static final Identifier DECOR = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/advent");
	private static boolean sceneStarted, sceneReady, decorReady, decorShown;

	/** True when the calendar and gifts were part of the last picture drawn. */
	static boolean hasDecor() { return decorShown; }

	/** Screen position of a point in the block world, on a w x h screen. */
	static float[] spot(int w, int h, double x, double y, double z) {
		double[] p = VoxelScene.picture(x, y, z);
		float s = Math.max(w / (float) SW, h / (float) SH);
		return new float[] {(float) (p[0] * SW - (SW - w / s) / 2) * s, (float) (p[1] * SH - (SH - h / s) / 2) * s};
	}

	private static void buildScene() {
		sceneStarted = true;
		java.util.Map<String, int[]> tex = new java.util.HashMap<>();
		for (String n : VoxelScene.TEXTURES) {                      // the game's own textures, resource packs included
			try (InputStream in = Minecraft.getInstance().getResourceManager().open(Identifier.withDefaultNamespace("textures/block/" + n + ".png"));
				 NativeImage img = NativeImage.read(in)) {
				int[] px = new int[256];
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = img.getPixel(x * img.getWidth() / 16, y * img.getWidth() / 16);
				tex.put(n, px);
			} catch (Exception e) { return; }                       // keep the animated background instead
		}
		java.util.concurrent.CompletableFuture.supplyAsync(() -> VoxelScene.render(SW, SH, tex::get))
			.thenApply(px -> new int[][] {px, soften(px)})
			.thenAccept(px -> Minecraft.getInstance().execute(() -> { register(SCENE, px[0]); register(SCENE_SOFT, px[1]); sceneReady = true; }));
		java.util.concurrent.CompletableFuture.supplyAsync(() -> VoxelScene.renderDecor(SW, SH, tex::get))
			.thenAccept(px -> Minecraft.getInstance().execute(() -> { register(DECOR, px); decorReady = true; }));
	}

	private static void register(Identifier id, int[] px) {
		int w = px.length == SW * SH ? SW : SW / 2, h = px.length / w;
		NativeImage img = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "StringClient world", img));
	}

	/** A spot on the ground ({@code ox} blocks right of centre, {@code d} blocks ahead) on a w x h screen: {x, y, player height}. */
	static float[] project(int w, int h, double ox, double d) {
		double[] p = VoxelScene.standing(d);
		float s = Math.max(w / (float) SW, h / (float) SH);
		double fwd = d * Math.cos(VoxelScene.PITCH) + VoxelScene.CAM_Y * Math.sin(VoxelScene.PITCH);
		double ix = SW / 2.0 + ox / fwd * (SH / 2.0) / Math.tan(VoxelScene.FOV / 2);
		return new float[] {(float) (ix - (SW - w / s) / 2) * s, (float) (p[1] * SH - (SH - h / s) / 2) * s, (float) (p[2] * SH) * s};
	}

	/** The other way round: which ground spot is under screen point (x, y), as {ox, d}. */
	static double[] ground(int w, int h, float x, float y) {
		double near = 5.0, far = 14.0;
		for (int i = 0; i < 24; i++) {                              // further away is higher up the screen
			double mid = (near + far) / 2;
			if (project(w, h, 0, mid)[1] > y) near = mid; else far = mid;
		}
		float s = Math.max(w / (float) SW, h / (float) SH);
		double fwd = near * Math.cos(VoxelScene.PITCH) + VoxelScene.CAM_Y * Math.sin(VoxelScene.PITCH);
		double ix = x / s + (SW - w / s) / 2;
		return new double[] {(ix - SW / 2.0) * fwd * Math.tan(VoxelScene.FOV / 2) / (SH / 2.0), near};
	}

	private static void cover(GuiGraphics g, Identifier tex, int iw, int ih, int w, int h) {
		float s = Math.max(w / (float) iw, h / (float) ih);        // fill the screen, cropping whichever side is too long
		int cw = Math.round(w / s), ch = Math.round(h / s);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, 0, 0, (iw - cw) / 2f, (ih - ch) / 2f, w, h, cw, ch, iw, ih);
	}

	static void select(int i) {
		selected = i;
		try { Files.createDirectories(DIR); Files.writeString(SAVE, NAMES[i]); } catch (Exception ignored) { /* just not remembered */ }
	}

	static void draw(GuiGraphics g, int w, int h) {
		decorShown = false;
		softShown = null;
		if (selected == WORLD || selected == LAST) {
			if (!sceneStarted) buildScene();
			if (selected == LAST) {                            // the real place, rebuilt in 3D
				if (placeStale && !placeBuilding) buildPlace();
				if (placeReady) { sky(g, w, h); cover(g, PLACE, SW, SH, w, h); softShown = PLACE_SOFT; decor(g, w, h); snow(g, w, h); return; }
			}
			if (sceneReady) { sky(g, w, h); cover(g, SCENE, SW, SH, w, h); softShown = SCENE_SOFT; decor(g, w, h); snow(g, w, h); return; }
		}
		if (!Background.draw(g, w, h)) g.fillGradient(0, 0, w, h, 0xFF0A0A0C, 0xFF151518);
	}

	private static void decor(GuiGraphics g, int w, int h) {
		if (!decorReady) return;
		cover(g, DECOR, SW, SH, w, h);
		decorShown = true;
	}

	/** A sky with depth: a sun, and solid clouds floating over the world towards the horizon, drawn in perspective. */
	private static void sky(GuiGraphics g, int w, int h) {
		float s = Math.max(w / (float) SW, h / (float) SH), ox = (SW - w / s) / 2, oy = (SH - h / s) / 2;
		int horizon = Math.round((SH * 0.30f - oy) * s);
		g.fillGradient(0, 0, w, horizon, 0xFF4F86D8, 0xFFC9E0F6);
		g.fill(0, horizon, w, h, 0xFFC9E0F6);
		for (int i = 4; i >= 1; i--) com.stringclient.core.ui.Draw.round(g, w * 0.74f - 7 * i, h * 0.07f - 7 * i, 14 * i, 14 * i, 7 * i, i == 1 ? 0xFFFFF6D5 : 0x20FFF1BE);

		double sin = Math.sin(VoxelScene.PITCH), cos = Math.cos(VoxelScene.PITCH), focal = SH / 2.0 / Math.tan(VoxelScene.FOV / 2);
		double t = (System.nanoTime() % 3_600_000_000_000L) / 1e9;
		for (int i = 29; i >= 0; i--) {                              // furthest first
			double z0 = 34 + i * 9.5, len = 9 + i % 4 * 3, high = 9 + i % 3 * 1.2, thick = 1.6;
			double half = (6 + i * 7 % 5 * 2.4) / 2, span = z0 * 1.9 + 40;
			double x = ((i * 0.381966 % 1.0) * span + t * 1.6) % span - span / 2;
			float haze = (float) Math.min(1, (z0 - 34) / 290);
			int under = cloud(0xBCCDE6, 0xC9E0F6, haze), side = cloud(0xF7FAFF, 0xCFE2F6, haze);
			// underside: one strip per screen row, from its far edge to its near one
			double near = high * cos + z0 * sin, nearF = z0 * cos - high * sin;
			double far = high * cos + (z0 + len) * sin, farF = (z0 + len) * cos - high * sin;
			int yNear = (int) Math.round((SH / 2.0 - near / nearF * focal - oy) * s), yFar = (int) Math.round((SH / 2.0 - far / farF * focal - oy) * s);
			for (int y = Math.max(0, yNear); y < yFar; y++) {
				double r = (SH / 2.0 - (y / s + oy)) / focal;
				double z = high * (cos + r * sin) / (r * cos - sin), f = z * cos - high * sin;
				g.fill((int) ((SW / 2.0 + (x - half) / f * focal - ox) * s), y, (int) ((SW / 2.0 + (x + half) / f * focal - ox) * s), y + 1, under);
			}
			// front face
			double topF = z0 * cos - (high + thick) * sin;
			int yTop = (int) Math.round((SH / 2.0 - ((high + thick) * cos + z0 * sin) / topF * focal - oy) * s);
			g.fill((int) ((SW / 2.0 + (x - half) / nearF * focal - ox) * s), yTop, (int) ((SW / 2.0 + (x + half) / nearF * focal - ox) * s), yNear, side);
		}
	}

	private static int cloud(int from, int to, float f) {
		int r = Math.round((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * f);
		int g = Math.round((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * f);
		int b = Math.round((from & 255) + ((to & 255) - (from & 255)) * f);
		return 0xF0000000 | r << 16 | g << 8 | b;
	}

	/** Snowflakes drifting down, each on its own gentle path. */
	private static void snow(GuiGraphics g, int w, int h) {
		double t = (System.nanoTime() % 3_600_000_000_000L) / 1e9;
		for (int i = 0; i < 110; i++) {
			double seed = i * 0.6180339887 % 1.0, depth = 0.35 + (i % 7) / 9.0;
			double y = ((i * 0.137 % 1.0) * (h + 20) + t * 22 * depth) % (h + 20) - 10;
			double x = (seed * w + Math.sin(t * 0.7 + i) * 14 * depth + t * 5 * depth) % w;
			int size = depth > 0.8 ? 3 : 2;
			int ix = (int) x, iy = (int) y;
			g.fill(ix, iy, ix + size, iy + size, ((int) (90 + 150 * depth) << 24) | 0xFFFFFF);
		}
	}

	/** StringClient's own animated background, used behind the pause and settings windows. */
	static void menu(GuiGraphics g, int w, int h) {
		if (!Background.draw(g, w, h)) g.fill(0, 0, w, h, 0xFF0B0B0D);
		g.fill(0, 0, w, h, 0x70000000);
	}

	/** The same picture, dimmed, for screens full of lists. */
	static void dimmed(GuiGraphics g, int w, int h) {
		draw(g, w, h);
		g.fill(0, 0, w, h, 0x90000000);
	}
}
