package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public class ChoiceSetting extends Setting<String> {
	public final List<String> options;

	public ChoiceSetting(String id, String name, String description, String def, List<String> options) {
		super(id, name, description, def);
		this.options = options;
	}

	public void next() {
		int i = options.indexOf(value);
		set(options.get((i + 1) % options.size()));
	}

	public void previous() {
		int i = options.indexOf(value);
		set(options.get((i - 1 + options.size()) % options.size()));
	}

	@Override protected String sanitize(String v) { return options.contains(v) ? v : options.get(0); }
	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = sanitize(j.getAsString()); }
	@Override public String display() { return value; }
}
