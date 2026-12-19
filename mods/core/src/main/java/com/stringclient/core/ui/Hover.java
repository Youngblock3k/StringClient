package com.stringclient.core.ui;

import java.util.HashMap;
import java.util.Map;

/** Smooth 0..1 hover and press values for any number of widgets, keyed by whatever you like. */
public final class Hover {
	private final Map<Object, Ease.Glide> hover = new HashMap<>();
	private final Map<Object, Ease.Glide> press = new HashMap<>();

	/** Call once per frame per widget. Returns 0 when idle, 1 when the mouse is on it. */
	public float of(Object key, boolean hovered) {
		Ease.Glide g = hover.computeIfAbsent(key, k -> new Ease.Glide(0f, 16f));
		g.target = hovered ? 1f : 0f;
		return g.update();
	}

	/** Returns 0..1: how far the widget is pressed in. */
	public float pressed(Object key, boolean down) {
		Ease.Glide g = press.computeIfAbsent(key, k -> new Ease.Glide(0f, 28f));
		g.target = down ? 1f : 0f;
		return g.update();
	}
}
