package me.stringclient.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class LauncherConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private LauncherConfig() {}

	private static Path configDir() {
		String appData = System.getenv("APPDATA");
		if (appData == null) appData = System.getProperty("user.home");
		return Paths.get(appData, "String Client", "config");
	}

	private static Path hudLayoutPath() {
		return configDir().resolve("hud-layout.json");
	}

	private static Path cosmeticsPath() {
		return configDir().resolve("cosmetics.json");
	}

	public static JsonObject readHudLayout() {
		return readJson(hudLayoutPath());
	}

	public static void writeHudLayout(JsonObject layout) {
		writeJson(hudLayoutPath(), layout);
	}

	public static JsonObject readCosmetics() {
		return readJson(cosmeticsPath());
	}

	private static JsonObject readJson(Path path) {
		if (!Files.exists(path)) return null;
		try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			return GSON.fromJson(r, JsonObject.class);
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	private static void writeJson(Path path, JsonObject data) {
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(data), StandardCharsets.UTF_8);
		} catch (IOException ignored) {
		}
	}
}
