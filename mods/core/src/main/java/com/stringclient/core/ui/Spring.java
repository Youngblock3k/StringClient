package com.stringclient.core.ui;

/**
 * A value on a spring. It speeds up toward the target and settles with a small, soft overshoot,
 * which is what makes switches and tiles feel physical instead of mechanical.
 */
public final class Spring {
	public float value, target, velocity;
	private final float stiffness, damping;
	private long last = System.nanoTime();

	/** Good starting points: stiffness 200-400, damping 20-30 (damping near 2*sqrt(stiffness) = no overshoot). */
	public Spring(float start, float stiffness, float damping) {
		this.value = start;
		this.target = start;
		this.stiffness = stiffness;
		this.damping = damping;
	}

	public float update() {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
		last = now;
		int steps = Math.max(1, (int) Math.ceil(dt * 240f));
		float h = dt / steps;
		for (int i = 0; i < steps; i++) {
			velocity += (stiffness * (target - value) - damping * velocity) * h;
			value += velocity * h;
		}
		if (Math.abs(target - value) < 0.0005f && Math.abs(velocity) < 0.005f) { value = target; velocity = 0f; }
		return value;
	}

	public void snap(float v) { value = v; target = v; velocity = 0f; last = System.nanoTime(); }
}
