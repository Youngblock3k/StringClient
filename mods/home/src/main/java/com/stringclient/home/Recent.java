package com.stringclient.home;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Remembers what you played last, whether it was a world or a server, so Continue goes back to the right
 * one. It also holds the name shown on the joining and loading screens.
 */
final class Recent {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("last.properties");

	/** "world", "server" or "" when nothing has been played yet. */
	static String kind = "";
	static String name = "";
	static String worldId = "";      // folder name of a world
	static String address = "";      // ip of a server

	/** Last played, newest first: {kind, name, id, address}. */
	static final java.util.List<String[]> history = new java.util.ArrayList<>();

	static void replay(net.minecraft.client.gui.screens.Screen from, int i) {
		String[] e = history.get(i);
		Minecraft mc = Minecraft.getInstance();
		joining(e[1], e[0].equals("server"));
		if (e[0].equals("server")) {
			ServerData sd = new ServerData(e[1], e[3], ServerData.Type.OTHER);
			net.minecraft.client.gui.screens.ConnectScreen.startConnecting(from, mc, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(e[3]), sd, false, null);
		} else {
			mc.createWorldOpenFlows().openWorld(e[2], () -> mc.setScreen(from));
		}
	}

	// What the loading screens show while joining: set the moment you press Play.
	static String joiningName = null;
	static boolean joiningServer = false;

	private Recent() {}

	static void init() {
		load();
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			try {
				if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
					var server = mc.getSingleplayerServer();
					Path root = server.getWorldPath(LevelResource.ROOT).normalize();
					remember("world", server.getWorldData().getLevelName(), root.getFileName().toString(), "");
				} else if (mc.getCurrentServer() != null) {
					ServerData sd = mc.getCurrentServer();
					remember("server", sd.name, "", sd.ip);
				}
			} catch (RuntimeException e) {
				System.err.println("[StringClient] could not remember what you played: " + e);
			}
			joiningName = null;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> joiningName = null);
	}

	static void joining(String what, boolean server) { joiningName = what; joiningServer = server; }

	static void remember(String k, String n, String id, String ip) {
		kind = k; name = n; worldId = id; address = ip;
		history.removeIf(h -> h[0].equals(k) && h[2].equals(id) && h[3].equals(ip));
		history.add(0, new String[] {k, n, id, ip});
		while (history.size() > 6) history.remove(history.size() - 1);
		try {
			Files.createDirectories(FILE.getParent());
			Properties p = new Properties();
			for (int i = 0; i < history.size(); i++) p.setProperty("h" + i, String.join("", history.get(i)));
			p.setProperty("kind", k); p.setProperty("name", n); p.setProperty("worldId", id); p.setProperty("address", ip);
			try (OutputStream out = Files.newOutputStream(FILE)) { p.store(out, "StringClient: what you played last"); }
		} catch (Exception e) { System.err.println("[StringClient] could not save last played: " + e); }
	}

	private static void load() {
		try (InputStream in = Files.newInputStream(FILE)) {
			Properties p = new Properties();
			p.load(in);
			kind = p.getProperty("kind", ""); name = p.getProperty("name", "");
			worldId = p.getProperty("worldId", ""); address = p.getProperty("address", "");
			for (int i = 0; i < 6; i++) {
				String h = p.getProperty("h" + i);
				if (h != null) { String[] parts = h.split("", -1); if (parts.length == 4) history.add(parts); }
			}
		} catch (Exception ignored) { /* nothing played yet */ }
	}

	/** True if the remembered world's folder is still there. */
	static boolean worldExists(Minecraft mc) {
		return !worldId.isEmpty() && Files.isDirectory(mc.getLevelSource().getBaseDir().resolve(worldId));
	}
}
