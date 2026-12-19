package com.stringclient.core.ui;

/** Easing curves and a value that glides to its target. */
public final class Ease {
	private Ease() {}

	public static float clamp(float t) { return t < 0f ? 0f : Math.min(t, 1f); }
	public static float outCubic(float t) { float u = 1f - clamp(t); return 1f - u * u * u; }
	public static float outQuint(float t) { float u = 1f - clamp(t); return 1f - u * u * u * u * u; }
	public static float smooth(float t) { t = clamp(t); return t * t * (3f - 2f * t); }

	/** Frame-rate independent exponential approach to a target. */
	public static final class Glide {
		public float value, target;
		private final float speed;
		private long last = System.nanoTime();

		public Glide(float start, float speed) { this.value = start; this.target = start; this.speed = speed; }

		public float update() {
			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
			last = now;
			value += (target - value) * (1f - (float) Math.exp(-dt * speed));
			if (Math.abs(target - value) < 0.0004f) value = target;
			return value;
		}

		public void snap(float v) { value = v; target = v; last = System.nanoTime(); }
	}
}
