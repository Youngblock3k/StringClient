package com.stringclient.core.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

/** A keyboard key (GLFW code, or -1 for none) that runs an action while you play. */
public class KeybindSetting extends Setting<Integer> {
	private Runnable action = () -> {};
	boolean wasDown;

	public KeybindSetting(String id, String name, String description, int def) { super(id, name, description, def); }

	public KeybindSetting onPress(Runnable r) { this.action = r; return this; }
	void fire() { action.run(); }

	@Override public JsonElement toJson() { return new JsonPrimitive(value); }
	@Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) value = j.getAsInt(); }

	@Override
	public String display() {
		if (value < 0) return "None";
		return InputConstants.Type.KEYSYM.getOrCreate(value).getDisplayName().getString();
	}
}
