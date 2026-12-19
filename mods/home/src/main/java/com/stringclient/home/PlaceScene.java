package com.stringclient.home;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The spot you last played in, as a small block of the world with its own textures, and how it is turned
 * into the Home background: the same camera as the meadow, sharp up close and softly out of focus far away.
 * Plain Java (no game classes), so the file loads anywhere, even for a server you are no longer on.
 */
final class PlaceScene {
	private PlaceScene() {}

	static final int X0 = -48, XN = 96, Y0 = -8, YN = 28, ZN = 80;
	/** How far in front of the camera you were standing. */
	static final int STAND = 7;
	private static final int MAGIC = 0x53435031;

	/** One kind of block as seen here. Bounds are within its cell; {@code cross} is a plant. */
	record Kind(int[] top, int[] side, float[] bounds, boolean cross, boolean glow) {}

	/** {@code cells} holds 0 for air, otherwise 1 + the index into {@code kinds}. */
	record Place(List<Kind> kinds, short[] cells) {}

	static int index(int x, int y, int z) { return ((x - X0) * YN + (y - Y0)) * ZN + z; }

	static void write(OutputStream raw, Place p) throws IOException {
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(raw))) {
			out.writeInt(MAGIC);
			out.writeInt(p.kinds().size());
			for (Kind k : p.kinds()) {
				out.writeBoolean(k.cross());
				out.writeBoolean(k.glow());
				for (float f : k.bounds()) out.writeFloat(f);
				for (int c : k.top()) out.writeInt(c);
				for (int c : k.side()) out.writeInt(c);
			}
			for (short s : p.cells()) out.writeShort(s);
		}
	}

	static Place read(InputStream raw) throws IOException {
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(raw))) {
			if (in.readInt() != MAGIC) throw new IOException("not a saved place");
			int n = in.readInt();
			if (n < 0 || n > 4000) throw new IOException("bad palette");
			List<Kind> kinds = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				boolean cross = in.readBoolean(), glow = in.readBoolean();
				float[] b = new float[6];
				for (int j = 0; j < 6; j++) b[j] = in.readFloat();
				int[] top = new int[256], side = new int[256];
				for (int j = 0; j < 256; j++) top[j] = in.readInt();
				for (int j = 0; j < 256; j++) side[j] = in.readInt();
				kinds.add(new Kind(top, side, b, cross, glow));
			}
			short[] cells = new short[XN * YN * ZN];
			for (int i = 0; i < cells.length; i++) cells[i] = in.readShort();
			return new Place(kinds, cells);
		}
	}

	static int[] render(Place p, int w, int h) {
		int[] out = new int[w * h];
		float[] depth = new float[w * h];
		double cos = Math.cos(VoxelScene.PITCH), sin = Math.sin(VoxelScene.PITCH), t = Math.tan(VoxelScene.FOV / 2), aspect = w / (double) h;
		IntStream.range(0, h).parallel().forEach(py -> {
			double[] far = new double[1];
			for (int px = 0; px < w; px++) {
				int r = 0, g = 0, b = 0, solid = 0;
				double nearest = 1000;
				for (int s = 0; s < 4; s++) {
					double u = (2 * (px + 0.25 + 0.5 * (s & 1)) / w - 1) * t * aspect;
					double v = (1 - 2 * (py + 0.25 + 0.5 * (s >> 1)) / h) * t;
					int c = trace(p, u, v * cos - sin, v * sin + cos, far);
					if (c == 0) continue;
					solid++;
					nearest = Math.min(nearest, far[0]);
					r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
				}
				out[py * w + px] = solid == 0 ? 0 : (solid * 255 / 4) << 24 | (r / solid) << 16 | (g / solid) << 8 | (b / solid);
				depth[py * w + px] = (float) nearest;
			}
		});
		return soften(out, depth, w, h);
	}

	/** Depth of field: the further past the player, the softer. */
	private static int[] soften(int[] src, float[] depth, int w, int h) {
		int[] out = new int[w * h];
		int reach = Math.max(1, w / 320);
		IntStream.range(0, h).parallel().forEach(y -> {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				float amount = Math.min(1f, Math.max(0f, (depth[i] - 13f) / 22f));
				if (amount <= 0.02f || (src[i] >>> 24) == 0) { out[i] = src[i]; continue; }
				int radius = Math.max(1, Math.round(amount * reach));
				int r = 0, g = 0, b = 0, n = 0;
				for (int dy = -2; dy <= 2; dy++) {
					for (int dx = -2; dx <= 2; dx++) {
						int xx = Math.max(0, Math.min(w - 1, x + dx * radius)), yy = Math.max(0, Math.min(h - 1, y + dy * radius));
						int c = src[yy * w + xx];
						if ((c >>> 24) == 0) continue;
						r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; n++;
					}
				}
				out[i] = n == 0 ? src[i] : (src[i] & 0xFF000000) | (r / n) << 16 | (g / n) << 8 | (b / n);
			}
		});
		return out;
	}

	private static int cell(Place p, int x, int y, int z) {
		if (x < X0 || x >= X0 + XN || y < Y0 || y >= Y0 + YN || z < 0 || z >= ZN) return 0;
		return p.cells()[index(x, y, z)] & 0xFFFF;
	}

	private static int shade(int c, double k) {
		int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static int texel(int[] t, double u, double v) {
		return t[(((int) Math.floor(v * 16)) & 15) * 16 + (((int) Math.floor(u * 16)) & 15)];
	}

	private static int trace(Place p, double dx, double dy, double dz, double[] far) {
		double ox = 0.5, oy = VoxelScene.CAM_Y, oz = 0;
		int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = 0;
		int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
		double ix = Math.abs(1 / dx), iy = Math.abs(1 / dy), iz = Math.abs(1 / dz);
		double tx = (dx > 0 ? x + 1 - ox : ox - x) * ix, ty = (dy > 0 ? y + 1 - oy : oy - y) * iy, tz = (dz > 0 ? z + 1 - oz : oz - z) * iz;
		for (int step = 0; step < 220; step++) {
			int id = cell(p, x, y, z);
			if (id > 0) {
				Kind k = p.kinds().get(id - 1);
				int c = k.cross() ? plant(k, x, z, y, ox, oy, oz, dx, dy, dz, far) : boxed(p, k, x, y, z, ox, oy, oz, dx, dy, dz, far);
				if (c != 0) {
					float f = (float) Math.min(0.75, Math.max(0, (far[0] - 28) / 55));
					int r = (int) ((c >> 16 & 255) * (1 - f) + 0xC9 * f), g = (int) ((c >> 8 & 255) * (1 - f) + 0xE0 * f), b = (int) ((c & 255) * (1 - f) + 0xF6 * f);
					return 0xFF000000 | r << 16 | g << 8 | b;
				}
			}
			if (tx < ty && tx < tz) { x += sx; tx += ix; }
			else if (ty < tz) { y += sy; ty += iy; }
			else { z += sz; tz += iz; }
			if (z >= ZN || z < 0 || y < Y0 || (y >= Y0 + YN && sy > 0)) break;
		}
		return 0;
	}

	private static int boxed(Place p, Kind k, int x, int y, int z, double ox, double oy, double oz, double dx, double dy, double dz, double[] far) {
		float[] b = k.bounds();
		double ax = (x + b[0] - ox) / dx, bx = (x + b[3] - ox) / dx, ay = (y + b[1] - oy) / dy, by = (y + b[4] - oy) / dy, az = (z + b[2] - oz) / dz, bz = (z + b[5] - oz) / dz;
		double nx = Math.min(ax, bx), ny = Math.min(ay, by), nz = Math.min(az, bz);
		double in = Math.max(nx, Math.max(ny, nz)), out = Math.min(Math.max(ax, bx), Math.min(Math.max(ay, by), Math.max(az, bz)));
		if (in > out || in <= 0) return 0;
		double hx = ox + dx * in - x, hy = oy + dy * in - y, hz = oz + dz * in - z;
		boolean top = in == ny && dy < 0;
		int c = top ? texel(k.top(), hx, hz) : in == ny ? texel(k.top(), hx, hz) : in == nx ? texel(k.side(), hz, 1 - hy) : texel(k.side(), hx, 1 - hy);
		if ((c >>> 24) < 40) return 0;                                  // see through leaves, glass and torches
		far[0] = in;
		if (k.glow()) return 0xFF000000 | c;
		double light = top ? 1.0 : in == nz ? 0.82 : in == nx ? 0.68 : 0.55;
		if (top && covered(p, x, y, z)) light = 0.68;
		return shade(c, light);
	}

	/** Anything overhead within a few blocks puts a top face in shade. */
	private static boolean covered(Place p, int x, int y, int z) {
		for (int i = 1; i <= 7; i++) {
			int id = cell(p, x - i / 3, y + i, z);
			if (id > 0 && !p.kinds().get(id - 1).cross()) return true;
		}
		return false;
	}

	/** Grass, flowers and the like: one flat picture facing the camera. */
	private static int plant(Kind k, int x, int z, int y, double ox, double oy, double oz, double dx, double dy, double dz, double[] far) {
		double t = (z + 0.5 - oz) / dz;
		if (t <= 0) return 0;
		double hx = ox + dx * t - x, hy = oy + dy * t - y;
		if (hx < 0 || hx >= 1 || hy < 0 || hy >= 1) return 0;
		int c = texel(k.side(), hx, 1 - hy);
		if ((c >>> 24) < 40) return 0;
		far[0] = t;
		return k.glow() ? 0xFF000000 | c : shade(c, 0.92);
	}
}
