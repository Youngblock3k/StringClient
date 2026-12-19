package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class IntSetting extends Setting<Integer> {
	public final int min, max, step;

	public IntSetting(String id, String name, String description, int def, int min, int max, int step) {
		super(id, name, description, def);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	@Override protected Integer sanitize(Integer v) { return Math.max(min, Math.min(max, v)); }

	/** 0..1 position of the current value, for sliders. */
	public float fraction() { return max == min ? 0f : (value - min) / (float) (max - min); }

	public void setFraction(float f) {
		int raw = Math.round(min + Math.max(0f, Math.min(1f, f)) * (max - min));
		set(step > 1 ? Math.round(raw / (float) step) * step : raw);
	}

	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = sanitize(j.getAsInt()); }
	@Override public String display() { return Integer.toString(value); }
}
