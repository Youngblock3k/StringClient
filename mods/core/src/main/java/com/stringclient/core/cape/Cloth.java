package com.stringclient.core.cape;

/**
 * A cape as fabric hung from the shoulders. One weighted line down the middle is simulated in world
 * space, and each row of the cape is laid flat across it, so it swings and trails like cloth but can
 * never tangle, wrinkle into itself or jitter. No game classes here, so it can be tested on its own.
 */
public final class Cloth {
	public static final int COLS = 9, ROWS = 13;
	static final double WIDTH = 10 * 0.9375 / 16, LENGTH = 16 * 0.9375 / 16, BACK = 2.2 * 0.9375 / 16;
	private static final double LINK = LENGTH / (ROWS - 1), GRAVITY = 0.0045, AIR = 0.9, STIFF = 0.45;
	private static final int STEPS = 4;

	private final double[] p = new double[ROWS * 3], old = new double[ROWS * 3];
	/** Where each point sits seen from the player: right, down, back. Last tick and this one. */
	public final float[] before = new float[ROWS * COLS * 3], now = new float[ROWS * COLS * 3];
	private double px, py, pz, yaw, tilt;
	private boolean placed;
	private long time;

	/**
	 * One game tick. {@code (x, y, z)} is the middle of the shoulders on the player's centre line,
	 * {@code bodyYaw} is in degrees and {@code crouch} tilts the back the cloth rests against.
	 */
	public void tick(double x, double y, double z, double bodyYaw, boolean crouch) {
		double turned = ((bodyYaw - yaw) % 360 + 540) % 360 - 180;
		boolean jumped = !placed || (x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz) > 4;
		if (jumped) {
			px = x; py = y; pz = z; yaw = bodyYaw; turned = 0;
			hang();
		}
		tilt += ((crouch ? 0.55 : 0) - tilt) * 0.5;               // ease into a crouch
		time++;
		for (int step = 1; step <= STEPS; step++) {
			double k = step / (double) STEPS;
			double sx = px + (x - px) * k, sy = py + (y - py) * k, sz = pz + (z - pz) * k;
			double angle = Math.toRadians(yaw + turned * k);
			double fx = -Math.sin(angle), fz = Math.cos(angle);
			p[0] = sx - fx * BACK; p[1] = sy; p[2] = sz - fz * BACK;
			double dirX = 0, dirY = -1, dirZ = 0;
			for (int i = 1; i < ROWS; i++) {
				int j = i * 3;
				double vx = (p[j] - old[j]) * AIR, vy = (p[j + 1] - old[j + 1]) * AIR, vz = (p[j + 2] - old[j + 2]) * AIR;
				old[j] = p[j]; old[j + 1] = p[j + 1]; old[j + 2] = p[j + 2];
				p[j] += vx; p[j + 1] += vy - GRAVITY; p[j + 2] += vz;

				// each link leans towards the one above it, which keeps the curve smooth
				double dx = p[j] - p[j - 3], dy = p[j + 1] - p[j - 2], dz = p[j + 2] - p[j - 1];
				double d = Math.max(1e-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
				dx = dx / d * (1 - STIFF) + dirX * STIFF; dy = dy / d * (1 - STIFF) + dirY * STIFF; dz = dz / d * (1 - STIFF) + dirZ * STIFF;
				d = Math.max(1e-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
				double nx = p[j - 3] + dx / d * LINK, ny = p[j - 2] + dy / d * LINK, nz = p[j - 1] + dz / d * LINK;

				// the back is solid
				double back = -((nx - sx) * fx + (nz - sz) * fz);
				double wall = BACK + Math.max(0, Math.min(sy - ny, 0.7)) * tilt;
				if (back < wall) { nx -= fx * (wall - back); nz -= fz * (wall - back); }

				// moving the point must not turn into speed, or it would bounce
				old[j] += (nx - p[j]) * 0.9; old[j + 1] += (ny - p[j + 1]) * 0.9; old[j + 2] += (nz - p[j + 2]) * 0.9;
				p[j] = nx; p[j + 1] = ny; p[j + 2] = nz;
				dirX = (nx - p[j - 3]) / LINK; dirY = (ny - p[j - 2]) / LINK; dirZ = (nz - p[j - 1]) / LINK;
			}
		}
		px = x; py = y; pz = z; yaw += turned;
		layOut();
		if (jumped) System.arraycopy(now, 0, before, 0, now.length);
		placed = true;
	}

	/** Turns the middle line into the sheet, as the player sees it. */
	private void layOut() {
		double angle = Math.toRadians(yaw), fx = -Math.sin(angle), fz = Math.cos(angle), rx = -fz, rz = fx;
		System.arraycopy(now, 0, before, 0, now.length);
		for (int r = 0; r < ROWS; r++) {
			int j = r * 3;
			double dx = p[j] - px, dz = p[j + 2] - pz;
			double side = dx * rx + dz * rz, down = py - p[j + 1], back = -(dx * fx + dz * fz);
			side = Math.max(-down * 0.3, Math.min(down * 0.3, side));    // it never swings far out to one side
			double flow = Math.max(0, Math.min(1, (back - BACK) * 2.5)) * r / (ROWS - 1);
			for (int c = 0; c < COLS; c++) {
				double across = c / (double) (COLS - 1) - 0.5;
				double ripple = flow * 0.018 * Math.sin(time * 0.35 + r * 0.55 + across * 2);
				int m = (r * COLS + c) * 3;
				now[m] = (float) (side + across * WIDTH);
				now[m + 1] = (float) down;
				now[m + 2] = (float) Math.max(BACK, back + ripple);
			}
		}
	}

	private void hang() {
		double angle = Math.toRadians(yaw), fx = -Math.sin(angle), fz = Math.cos(angle);
		for (int i = 0; i < ROWS; i++) {
			int j = i * 3;
			p[j] = old[j] = px - fx * BACK;
			p[j + 1] = old[j + 1] = py - i * LINK;
			p[j + 2] = old[j + 2] = pz - fz * BACK;
		}
		tilt = 0;
	}
}
