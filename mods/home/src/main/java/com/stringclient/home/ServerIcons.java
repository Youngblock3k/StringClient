package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ServerData;
import com.stringclient.core.ui.Draw;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Each server's own icon (the one it sends when pinged), turned into a texture once and reused. */
final class ServerIcons {
	private static final Map<String, ServerData> DATA = new HashMap<>();
	private static final Map<String, Object[]> TEX = new HashMap<>();

	private ServerIcons() {}

	private static final java.nio.file.Path DIR = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("icons");

	/** Remembers the server, and keeps its icon on disk too so it is still there after a restart. */
	static void register(ServerData sd) {
		if (sd == null || sd.ip == null) return;
		DATA.put(sd.ip, sd);
		java.nio.file.Path f = DIR.resolve(Integer.toHexString(sd.ip.hashCode()) + ".png");
		try {
			byte[] b = sd.getIconBytes();
			if (b != null) {
				if (!java.nio.file.Files.exists(f)) { java.nio.file.Files.createDirectories(DIR); java.nio.file.Files.write(f, b); }
			} else if (java.nio.file.Files.exists(f)) {
				sd.setIconBytes(java.nio.file.Files.readAllBytes(f));
			}
		} catch (Exception ignored) { /* the icon just falls back to a letter */ }
	}

	/** The raw icon a server sent, or null. */
	static byte[] bytes(String ip) {
		ServerData sd = DATA.get(ip);
		return sd == null ? null : sd.getIconBytes();
	}

	/** The icon texture for a server address, or null when it has none (yet). */
	static Identifier get(String ip) {
		ServerData sd = DATA.get(ip);
		byte[] bytes = sd == null ? null : sd.getIconBytes();
		if (bytes == null) return null;
		Object[] cached = TEX.get(ip);
		if (cached != null && Arrays.equals((byte[]) cached[0], bytes)) return (Identifier) cached[1];
		try {
			NativeImage img = NativeImage.read(bytes);
			Identifier id = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/srv_" + Integer.toHexString(ip.hashCode()));
			if (cached != null) Minecraft.getInstance().getTextureManager().release(id);
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "StringClient server icon", img));
			TEX.put(ip, new Object[] {bytes, id});
			return id;
		} catch (Exception e) {
			TEX.put(ip, new Object[] {bytes, null});
			return null;
		}
	}

	/** Draws the icon if there is one; returns false so the caller can draw a letter badge instead. */
	static boolean draw(GuiGraphics g, String ip, int x, int y, int size) {
		Identifier id = get(ip);
		if (id == null) return false;
		Draw.circleBlit(g, id, 0, 0, 64, 64, 64, x, y, size, 0xFFFFFFFF);
		return true;
	}
}
