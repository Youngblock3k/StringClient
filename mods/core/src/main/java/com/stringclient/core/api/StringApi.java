package com.stringclient.core.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** The list of String Client mods that are installed. Each mod calls {@link #register} once at startup. */
public final class StringApi {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final List<StringMod> MODS = new ArrayList<>();

	private StringApi() {}

	public static void register(StringMod mod) {
		if (find(mod.id).isPresent()) return;
		MODS.add(mod);
		load(mod);
		mod.onEnabledChange(e -> save(mod));
		for (Setting<?> s : mod.settings()) s.onChange(v -> save(mod));
	}

	public static List<StringMod> all() { return Collections.unmodifiableList(MODS); }

	public static Optional<StringMod> find(String id) {
		return MODS.stream().filter(m -> m.id.equals(id)).findFirst();
	}

	public static List<HudElement> hudElements() {
		List<HudElement> out = new ArrayList<>();
		for (StringMod m : MODS) out.addAll(m.hudElements());
		return out;
	}

	/** Write a mod's config now. Call after moving HUD elements. */
	public static void save(StringMod mod) {
		JsonObject root = new JsonObject();
		root.addProperty("enabled", mod.enabled());
		JsonObject settings = new JsonObject();
		for (Setting<?> s : mod.settings()) settings.add(s.id, s.toJson());
		root.add("settings", settings);
		JsonObject hud = new JsonObject();
		for (HudElement h : mod.hudElements()) {
			JsonObject o = new JsonObject();
			o.addProperty("x", h.xFrac);
			o.addProperty("y", h.yFrac);
			o.addProperty("scale", h.scale);
			hud.add(h.id, o);
		}
		root.add("hud", hud);
		try {
			Path file = file(mod);
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("[String Client] could not save " + mod.id + ": " + e.getMessage());
		}
	}

	private static void load(StringMod mod) {
		Path file = file(mod);
		if (!Files.exists(file)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
			if (root == null) return;
			if (root.has("enabled")) mod.loadEnabled(root.get("enabled").getAsBoolean());
			JsonObject settings = root.has("settings") ? root.getAsJsonObject("settings") : new JsonObject();
			for (Setting<?> s : mod.settings()) {
				JsonElement j = settings.get(s.id);
				if (j != null) s.fromJson(j);
			}
			JsonObject hud = root.has("hud") ? root.getAsJsonObject("hud") : new JsonObject();
			for (HudElement h : mod.hudElements()) {
				if (!hud.has(h.id)) continue;
				JsonObject o = hud.getAsJsonObject(h.id);
				h.xFrac = o.get("x").getAsFloat();
				h.yFrac = o.get("y").getAsFloat();
				h.scale = o.get("scale").getAsFloat();
			}
		} catch (Exception e) {
			System.err.println("[String Client] ignoring broken config for " + mod.id + ": " + e.getMessage());
		}
	}

	private static Path file(StringMod mod) {
		return FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve(mod.id + ".json");
	}
}
