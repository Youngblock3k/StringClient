package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A short piece of text the player can type, such as the label in front of a readout. */
public class TextSetting extends Setting<String> {
	public final int maxLength;

	public TextSetting(String id, String name, String description, String def, int maxLength) {
		super(id, name, description, def);
		this.maxLength = maxLength;
	}

	@Override protected String sanitize(String v) { return v.length() > maxLength ? v.substring(0, maxLength) : v; }
	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = sanitize(j.getAsString()); }
	@Override public String display() { return value; }
}
