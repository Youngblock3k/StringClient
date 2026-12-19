package com.stringclient.home;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * The Home world: one connected piece of block terrain seen from a standing camera, ray traced once into a
 * picture from the game's own 16x16 block textures. Plain Java (no game classes), so it can be previewed on its own.
 */
final class VoxelScene {
	private VoxelScene() {}

	static final String[] TEXTURES = {"grass_block_top", "grass_block_side", "grass_block_side_overlay", "dirt", "stone", "sand",
		"water_still", "birch_log", "birch_log_top", "birch_leaves", "oak_log", "oak_log_top", "oak_leaves", "cobblestone",
		"crafting_table_top", "crafting_table_front", "hay_block_top", "hay_block_side", "poppy", "dandelion", "short_grass", "red_wool", "green_wool", "white_wool", "yellow_wool", "spruce_planks", "snow", "black_wool"};

	// camera: height above the ground, downward tilt and vertical field of view
	static final double CAM_Y = 3.6, PITCH = Math.toRadians(14), FOV = Math.toRadians(50);

	private static final int AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, SAND = 4, WATER = 5, BLOG = 6, BLEAF = 7, OLOG = 8, OLEAF = 9, COBBLE = 10, TABLE = 11, HAY = 12, PLANK = 13, SNOW = 14, GIFT_RED = 15, GIFT_WHITE = 16, DOOR = 17;
	private static final int X0 = -48, XN = 96, Y0 = -3, YN = 20, ZN = 80;

	private static final double[] SUN = norm(-0.45, 0.8, -0.35);

	/** Screen position (as fractions) of the ground point {@code depth} blocks ahead, and a player's height there. */
	static double[] standing(double depth) {
		double cos = Math.cos(PITCH), sin = Math.sin(PITCH), t = Math.tan(FOV / 2);
		double fwd = depth * cos + CAM_Y * sin, up = depth * sin - CAM_Y * cos;
		double headUp = depth * sin - (CAM_Y - 1.85) * cos, headFwd = depth * cos + (CAM_Y - 1.85) * sin;
		double feet = 0.5 - up / fwd / (2 * t), head = 0.5 - headUp / headFwd / (2 * t);
		return new double[] {0.5, feet, feet - head};
	}

	static int[] render(int w, int h, Function<String, int[]> source) {
		Map<String, int[]> tex = new HashMap<>();
		for (String n : TEXTURES) tex.put(n, source.apply(n));
		byte[] world = build();
		int[] out = new int[w * h];
		double cos = Math.cos(PITCH), sin = Math.sin(PITCH), t = Math.tan(FOV / 2), aspect = w / (double) h;
		IntStream.range(0, h).parallel().forEach(py -> {
			for (int px = 0; px < w; px++) {
				int r = 0, g = 0, b = 0, solid = 0;
				for (int s = 0; s < 4; s++) {                       // 2x2 samples smooth the edges
					double u = (2 * (px + 0.25 + 0.5 * (s & 1)) / w - 1) * t * aspect;
					double v = (1 - 2 * (py + 0.25 + 0.5 * (s >> 1)) / h) * t;
					int c = trace(world, tex, 0.5, CAM_Y, 0.0, u, v * cos - sin, v * sin + cos);
					if (c == 0) continue;                           // open sky
					solid++;
					r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
				}
				out[py * w + px] = solid == 0 ? 0 : (solid * 255 / 4) << 24 | (r / solid) << 16 | (g / solid) << 8 | (b / solid);
			}
		});
		return out;
	}

	// ------------------------------------------------------------------------- the advent calendar and gifts
	// Modelled in small pieces (not whole blocks) and rendered as their own see-through layer, so they
	// can stand in front of either the block world or your last view.

	private record Box(double x0, double y0, double z0, double x1, double y1, double z1, String tex, int tint, int number) {}

	private static final java.util.List<Box> DECOR = new java.util.ArrayList<>();
	/** Front faces of the gifts, as {x0, y0, x1, y1, z}. */
	static final double[][] GIFT_FACES = {{2.2, 0, 2.95, 1.15, 9.6}, {2.8, 0, 3.35, 0.55, 8.6}};

	private static void box(double x0, double y0, double z0, double x1, double y1, double z1, String tex, int tint) {
		DECOR.add(new Box(x0, y0, z0, x1, y1, z1, tex, tint, 0));
	}

	/** The front of one day's parcel as {x0, y0, x1, y1, z}: eight to a shelf, read like a page. */
	static double[] door(int number) {
		int slot = number - 1;
		double x = -4.3 + slot % 8 * 0.41;
		double top = rowTop(slot / 8);
		return new double[] {x, top - 0.36, x + 0.33, top, 9.93};
	}

	/** The top of each of the three rows of parcels. */
	private static double rowTop(int row) {
		return 2.14 - row * 0.6;
	}

	private static void gift(double x, double y, double z, double sx, double sy, String wrap, String ribbon) {
		box(x, y, z, x + sx, y + sy, z + sx, wrap, 0xFFFFFF);
		double cx = x + sx / 2, cz = z + sx / 2, e = 0.012, r = sx * 0.09;
		box(cx - r, y, z - e, cx + r, y + sy + e, z + sx + e, ribbon, 0xFFFFFF);
		box(x - e, y, cz - r, x + sx + e, y + sy + e, cz + r, ribbon, 0xFFFFFF);
		box(cx - 3 * r, y + sy, cz - r, cx - r * 0.6, y + sy + 2 * r, cz + r, ribbon, 0xFFFFFF);        // bow loops
		box(cx + r * 0.6, y + sy, cz - r, cx + 3 * r, y + sy + 2 * r, cz + r, ribbon, 0xFFFFFF);
		box(cx - r * 0.7, y + sy, cz - r * 1.2, cx + r * 0.7, y + sy + 1.4 * r, cz + r * 1.2, ribbon, 0xC8C8C8);
	}

	private static final int CREAM = 0xF2ECDC;

	static {
		for (double post : new double[] {-4.56, -0.98}) {                                      // two posts, each with a lantern
			box(post, 0, 9.9, post + 0.14, 2.36, 10.06, "spruce_planks", 0xFFFFFF);
			box(post - 0.05, 0, 9.85, post + 0.19, 0.14, 10.11, "spruce_planks", 0xA0A0A0);
			box(post - 0.03, 2.36, 9.87, post + 0.17, 2.42, 10.09, "black_wool", 0xFFFFFF);
			box(post, 2.42, 9.9, post + 0.14, 2.6, 10.06, "yellow_wool", 0xFFFFFF);
			box(post - 0.03, 2.6, 9.87, post + 0.17, 2.66, 10.09, "black_wool", 0xFFFFFF);
		}
		for (int row = 0; row < 3; row++) {                                                    // a shelf under each row
			double y = rowTop(row) - 0.36;
			box(-4.45, y - 0.05, 9.86, -0.96, y, 10.04, "spruce_planks", 0xD0D0D0);
		}
		for (int n = 1; n <= 24; n++) {
			double[] d = door(n);
			double cx = (d[0] + d[2]) / 2;
			box(cx - 0.05, d[3] - 0.015, 9.915, cx + 0.05, d[3] + 0.035, 9.93, "white_wool", CREAM);
			DECOR.add(new Box(d[0], d[1], 9.93, d[2], d[3], 10.0, "black_wool", 0xFFFFFF, n));
		}
		// a great spool of string at the foot of the post
		box(-0.7, 0, 9.5, -0.18, 0.08, 10.02, "spruce_planks", 0xFFFFFF);
		box(-0.64, 0.08, 9.56, -0.24, 0.5, 9.96, "white_wool", CREAM);
		box(-0.7, 0.5, 9.5, -0.18, 0.58, 10.02, "spruce_planks", 0xFFFFFF);
		gift(2.2, 0, 9.6, 0.75, 0.62, "black_wool", "white_wool");
		gift(2.36, 0.62, 9.76, 0.43, 0.34, "white_wool", "black_wool");
		gift(2.8, 0, 8.6, 0.55, 0.45, "white_wool", "black_wool");
	}

	static int[] renderDecor(int w, int h, Function<String, int[]> source) {
		Map<String, int[]> tex = new HashMap<>();
		for (String n : TEXTURES) tex.put(n, source.apply(n));
		int[] out = new int[w * h];
		double cos = Math.cos(PITCH), sin = Math.sin(PITCH), t = Math.tan(FOV / 2), aspect = w / (double) h;
		IntStream.range(h / 5, h).parallel().forEach(py -> {
			for (int px = 0; px < w; px++) {
				int r = 0, g = 0, b = 0, a = 0, hits = 0;
				for (int s = 0; s < 4; s++) {
					double u = (2 * (px + 0.25 + 0.5 * (s & 1)) / w - 1) * t * aspect;
					double v = (1 - 2 * (py + 0.25 + 0.5 * (s >> 1)) / h) * t;
					int c = decorRay(tex, u, v * cos - sin, v * sin + cos);
					if (c == 0) continue;
					hits++; a += c >>> 24; r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
				}
				if (hits > 0) out[py * w + px] = (a / 4) << 24 | (r / hits) << 16 | (g / hits) << 8 | (b / hits);
			}
		});
		return out;
	}

	private static int decorRay(Map<String, int[]> tex, double dx, double dy, double dz) {
		double ox = 0.5, oy = CAM_Y, best = 1e9;
		if (!(dz > 0) || hit(-4.8, 0, 8.5, 3.5, 2.9, 10.6, ox, oy, dx, dy, dz) < 0) return shadow(oy, dx, dy, dz);
		Box found = null;
		for (Box bx : DECOR) {
			double d = hit(bx.x0, bx.y0, bx.z0, bx.x1, bx.y1, bx.z1, ox, oy, dx, dy, dz);
			if (d >= 0 && d < best) { best = d; found = bx; }
		}
		if (found == null) return shadow(oy, dx, dy, dz);
		double x = ox + dx * best, y = oy + dy * best, z = dz * best;
		double u, v, light;
		if (Math.abs(y - found.y1) < 1e-6) { u = x - found.x0; v = z - found.z0; light = 1.0; }
		else if (Math.abs(z - found.z0) < 1e-6) { u = x - found.x0; v = found.y1 - y; light = 0.9; }
		else { u = z - found.z0; v = found.y1 - y; light = 0.68; }
		int c;
		if (found.number > 0 && Math.abs(z - found.z0) < 1e-6) {
			int px = (int) (u / (found.x1 - found.x0) * 16), py = (int) (v / (found.y1 - found.y0) * 17);
			String text = Integer.toString(found.number);
			int left = 8 - (text.length() * 4 - 1) / 2, row = py - 7;
			c = texel(tex.get(found.tex), u * 2, v * 2);
			if (px <= 0 || py <= 0 || px >= 15 || py >= 16) c = 0xFFB9B2A0;           // a cream hem
			if (py == 2 && px >= 7 && px <= 8) c = 0xFFE9E3D3;                          // the knot hole
			for (int i = 0; row >= 0 && row < 5 && i < text.length(); i++) {
				int col = px - left - i * 4;
				if (col >= 0 && col < 3 && DIGITS[text.charAt(i) - '0'].charAt(row * 3 + col) == '1') c = 0xFFF2ECDC;
			}
		} else c = mul(texel(tex.get(found.tex), u * 1.4, v * 1.4), found.tint);
		int k = (int) (light * 255);
		return mul(c, k << 16 | k << 8 | k);
	}

	/** Soft contact shadow on the ground under the calendar and gifts. */
	private static int shadow(double oy, double dx, double dy, double dz) {
		if (dy >= 0) return 0;
		double d = -oy / dy, x = 0.5 + dx * d, z = dz * d;
		boolean under = x > -4.65 && x < -4.3 && z > 9.75 && z < 10.4 || x > -1.05 && x < -0.1 && z > 9.45 && z < 10.4 || x > 2.15 && x < 3.15 && z > 9.5 && z < 10.55 || x > 2.75 && x < 3.5 && z > 8.5 && z < 9.35;
		return under ? 0x55000000 | 0x010101 : 0;
	}

	/** Distance along the ray to a box, or -1 when it misses. */
	private static double hit(double x0, double y0, double z0, double x1, double y1, double z1, double ox, double oy, double dx, double dy, double dz) {
		double ax = (x0 - ox) / dx, bx = (x1 - ox) / dx, ay = (y0 - oy) / dy, by = (y1 - oy) / dy, az = z0 / dz, bz = z1 / dz;
		double in = Math.max(Math.max(Math.min(ax, bx), Math.min(ay, by)), Math.min(az, bz));
		double out = Math.min(Math.min(Math.max(ax, bx), Math.max(ay, by)), Math.max(az, bz));
		return in <= out && out > 0 ? Math.max(0, in) : -1;
	}

	/** Where a point in the world lands on the picture, as fractions of its width and height (16:9). */
	static double[] picture(double x, double y, double z) {
		double cos = Math.cos(PITCH), sin = Math.sin(PITCH), t = Math.tan(FOV / 2), ry = y - CAM_Y;
		double fwd = z * cos - ry * sin, up = ry * cos + z * sin;
		return new double[] {0.5 + (x - 0.5) / fwd / (2 * t * 16 / 9), 0.5 - up / fwd / (2 * t)};
	}

	private static double[] norm(double x, double y, double z) {
		double l = Math.sqrt(x * x + y * y + z * z);
		return new double[] {x / l, y / l, z / l};
	}

	// ------------------------------------------------------------------------- the land

	private static double noise(int x, int z) {
		int v = x * 374761393 + z * 668265263;
		v = (v ^ (v >>> 13)) * 1274126177;
		return ((v ^ (v >>> 16)) & 1023) / 1023.0;
	}

	private static void set(byte[] w, int x, int y, int z, int id) {
		if (x < X0 || x >= X0 + XN || y < Y0 || y >= Y0 + YN || z < 0 || z >= ZN) return;
		w[((x - X0) * YN + (y - Y0)) * ZN + z] = (byte) id;
	}

	private static int get(byte[] w, int x, int y, int z) {
		if (x < X0 || x >= X0 + XN || y < Y0 || y >= Y0 + YN || z < 0 || z >= ZN) return AIR;
		return w[((x - X0) * YN + (y - Y0)) * ZN + z];
	}

	private static byte[] build() {
		byte[] w = new byte[XN * YN * ZN];
		for (int x = X0; x < X0 + XN; x++) for (int z = 0; z < ZN; z++) {
			// level where you stand, rolling hills further back
			double far = Math.max(0, z - 24 + Math.abs(x) * 0.25);
			int top = (int) Math.floor(Math.min(7, far * 0.14) * (0.75 + 0.4 * Math.sin(x * 0.13 + 1.7) * Math.cos(z * 0.09)));
			double pond = Math.hypot((x - 12) / 7.0, (z - 19) / 5.5) + noise(x, z) * 0.12;
			for (int y = Y0; y < top - 1; y++) set(w, x, y, z, y < top - 3 ? STONE : DIRT);
			if (pond < 1.0) {
				set(w, x, -2, z, SAND);
				set(w, x, -1, z, WATER);
			} else {
				set(w, x, top - 1, z, pond < 1.28 ? SAND : GRASS);
			}
		}
		tree(w, -12, 19, 6, BLOG, BLEAF);
		tree(w, -15, 27, 6, BLOG, BLEAF);
		tree(w, 9, 29, 5, OLOG, OLEAF);
		tree(w, -4, 34, 5, OLOG, OLEAF);
		tree(w, 17, 38, 6, BLOG, BLEAF);
		tree(w, -22, 36, 6, OLOG, OLEAF);
		tree(w, 3, 52, 5, BLOG, BLEAF);
		set(w, 6, 0, 13, HAY); set(w, 5, 0, 7, COBBLE);
		return w;
	}

	private static void tree(byte[] w, int x, int z, int height, int log, int leaf) {
		for (int dy = height - 2; dy <= height + 1; dy++) {
			int r = dy < height ? 2 : 1;
			for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
				if (Math.abs(dx) == r && Math.abs(dz) == r && noise(x + dx * 7 + dy, z + dz * 5) < 0.6) continue;
				set(w, x + dx, dy, z + dz, leaf);
			}
		}
		for (int y = 0; y < height; y++) set(w, x, y, z, log);
	}

	// ------------------------------------------------------------------------- rays

	private static int texel(int[] t, double u, double v) {
		int x = (int) (u * 16) & 15, y = (int) (v * 16) & 15;
		return t[y * 16 + x];
	}

	private static int mul(int c, int tint) {
		return 0xFF000000 | ((c >> 16 & 255) * (tint >> 16 & 255) / 255) << 16 | ((c >> 8 & 255) * (tint >> 8 & 255) / 255) << 8 | ((c & 255) * (tint & 255) / 255);
	}

	private static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	private static int sky(double dx, double dy, double dz) {
		double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
		int c = mix(0xFFC4DDF4, 0xFF6EA2E4, dy / l * 3.2);
		if (dy > 0.015) {                                            // flat, blocky clouds like the game's
			double k = 40 / dy;
			int cx = (int) Math.floor((0.5 + dx * k) / 22), cz = (int) Math.floor(dz * k / 14);
			if (noise(cx + 11, cz + 5) > 0.72) c = mix(c, 0xFFFFFFFF, 0.75 - Math.min(0.55, k / 4000));
		}
		return c;
	}

	private static final String[] DIGITS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
		"111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111"};

	/** One advent door: red or green wool in a wooden frame with its number, the numbers shuffled like a real calendar. */
	private static int door(Map<String, int[]> tex, int axis, int x, int y, double u, double v) {
		int px = (int) (u * 16) & 15, py = (int) (v * 16) & 15;
		if (axis != 2 || px == 0 || py == 0 || px == 15 || py == 15) return texel(tex.get("spruce_planks"), u, v);
		int slot = (3 - y) * 8 + (x + 9);
		int number = Math.floorMod(slot * 7 + 12, 24) + 1;
		String text = Integer.toString(number);
		int left = 8 - (text.length() * 4 - 1) / 2, row = py - 6;
		if (row >= 0 && row < 5) {
			for (int i = 0; i < text.length(); i++) {
				int col = px - left - i * 4;
				if (col >= 0 && col < 3 && DIGITS[text.charAt(i) - '0'].charAt(row * 3 + col) == '1') return 0xFFFFFFFF;
			}
		}
		return texel(tex.get(number % 2 == 0 ? "green_wool" : "red_wool"), u, v);
	}

	private static int colour(Map<String, int[]> tex, int id, int axis, int step, double u, double v) {
		boolean top = axis == 1 && step < 0;
		switch (id) {
			case GRASS: {
				if (top) return mul(texel(tex.get("grass_block_top"), u, v), 0x83BD57);
				if (axis == 1) return texel(tex.get("dirt"), u, v);
				int over = texel(tex.get("grass_block_side_overlay"), u, v);
				return (over >>> 24) > 127 ? mul(over, 0x83BD57) : texel(tex.get("grass_block_side"), u, v);
			}
			case DIRT: return texel(tex.get("dirt"), u, v);
			case STONE: return texel(tex.get("stone"), u, v);
			case SAND: return texel(tex.get("sand"), u, v);
			case BLOG: return texel(tex.get(axis == 1 ? "birch_log_top" : "birch_log"), u, v);
			case OLOG: return texel(tex.get(axis == 1 ? "oak_log_top" : "oak_log"), u, v);
			case BLEAF: case OLEAF: {                                // see-through pixels become shade, so canopies stay solid
				int c = texel(tex.get(id == BLEAF ? "birch_leaves" : "oak_leaves"), u, v);
				int tint = id == BLEAF ? 0x86B05A : 0x5FA03A;
				return (c >>> 24) > 127 ? mul(c, tint) : mul(0xFF6E6E6E, tint);
			}
			case COBBLE: return texel(tex.get("cobblestone"), u, v);
			case TABLE: return texel(tex.get(axis == 1 ? "crafting_table_top" : "crafting_table_front"), u, v);
			case PLANK: return texel(tex.get("spruce_planks"), u, v);
			case SNOW: return texel(tex.get("snow"), u, v);
			case GIFT_RED: case GIFT_WHITE: {                          // wool with a ribbon tied across every face
				boolean ribbon = u >= 0.4 && u < 0.6 || (axis == 1 && v >= 0.4 && v < 0.6);
				String wool = id == GIFT_RED ? (ribbon ? "yellow_wool" : "red_wool") : (ribbon ? "red_wool" : "white_wool");
				return texel(tex.get(wool), u, v);
			}
			case HAY: return texel(tex.get(axis == 1 ? "hay_block_top" : "hay_block_side"), u, v);
			default: return 0xFFFF00FF;
		}
	}

	private static int trace(byte[] w, Map<String, int[]> tex, double ox, double oy, double oz, double dx, double dy, double dz) {
		int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
		int sx = dx < 0 ? -1 : 1, sy = dy < 0 ? -1 : 1, sz = dz < 0 ? -1 : 1;
		double ix = Math.abs(1 / dx), iy = Math.abs(1 / dy), iz = Math.abs(1 / dz);
		double tx = (dx < 0 ? ox - x : x + 1 - ox) * ix, ty = (dy < 0 ? oy - y : y + 1 - oy) * iy, tz = (dz < 0 ? oz - z : z + 1 - oz) * iz;
		for (int i = 0; i < 220; i++) {
			int axis;
			double t;
			if (tx < ty && tx < tz) { x += sx; t = tx; tx += ix; axis = 0; }
			else if (ty < tz) { y += sy; t = ty; ty += iy; axis = 1; }
			else { z += sz; t = tz; tz += iz; axis = 2; }
			int id = get(w, x, y, z);
			if (id == AIR) {
				if (z >= ZN || (y >= Y0 + YN && sy > 0)) break;
				if (y == 0 && get(w, x, -1, z) == GRASS) {            // little plants standing on the grass
					int plant = flower(tex, w, x, z, ox, oy, oz, dx, dy, dz);
					if (plant != 0) return plant;
				}
				continue;
			}
			double hx = ox + dx * t, hy = oy + dy * t, hz = oz + dz * t;
			double u = axis == 0 ? hz - Math.floor(hz) : hx - Math.floor(hx);
			double v = axis == 1 ? hz - Math.floor(hz) : 1 - (hy - Math.floor(hy));
			int step = axis == 0 ? sx : axis == 1 ? sy : sz;
			int c;
			if (id == WATER) {
				int water = mul(texel(tex.get("water_still"), u, v), 0x3F76E4);
				c = mix(water, sky(dx, Math.abs(dy), dz), 0.3);
			} else if (id == DOOR) {
				c = door(tex, axis, x, y, u, v);
			} else {
				c = colour(tex, id, axis, step, u, v);
			}
			double light = axis == 1 ? (step < 0 ? 1.0 : 0.55) : axis == 2 ? 0.8 : 0.66;
			if (shadowed(w, hx + (axis == 0 ? -sx * 0.01 : 0), hy + (axis == 1 ? -sy * 0.01 : 0), hz + (axis == 2 ? -sz * 0.01 : 0))) light *= 0.68;
			c = mul(c, 0xFF000000 | (int) (255 * light) * 0x010101);
			return mix(c, 0xFFC4DDF4, (t - 28) / 60);                 // distance haze
		}
		return 0;
	}

	private static boolean shadowed(byte[] w, double x, double y, double z) {
		for (int i = 1; i <= 24; i++) {
			double d = i * 0.4;
			int id = get(w, (int) Math.floor(x + SUN[0] * d), (int) Math.floor(y + SUN[1] * d), (int) Math.floor(z + SUN[2] * d));
			if (id != AIR && id != WATER) return true;
		}
		return false;
	}

	/** A flat plant facing the camera in the middle of its block; returns 0 where the ray passes it by. */
	private static int flower(Map<String, int[]> tex, byte[] w, int x, int z, double ox, double oy, double oz, double dx, double dy, double dz) {
		double n = noise(x * 3 + 1, z * 5 + 2);
		if (n > 0.14 || dz <= 0 || (Math.abs(x) < 2 && z < 11)) return 0;    // keep the standing spot clear
		double t = (z + 0.5 - oz) / dz, hx = ox + dx * t - x, hy = oy + dy * t;
		if (hx < 0 || hx >= 1 || hy < 0 || hy >= 1) return 0;
		String name = n < 0.012 ? "poppy" : n < 0.024 ? "dandelion" : "short_grass";
		int c = texel(tex.get(name), hx, 1 - hy);
		if ((c >>> 24) < 128) return 0;
		if (name.equals("short_grass")) c = mul(c, 0x83BD57);
		return mix(mul(c, 0xFFEEEEEE), 0xFFC4DDF4, (t - 28) / 60);
	}
}
