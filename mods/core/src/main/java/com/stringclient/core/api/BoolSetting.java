package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String name, String description, boolean def) {
		super(id, name, description, def);
	}

	public void toggle() { set(!value); }

	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = j.getAsBoolean(); }
	@Override public String display() { return value ? "On" : "Off"; }
}
