package com.stringclient.home;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.resources.Identifier;

/**
 * Remembers where you are, for the "Recent" background: when you open the pause menu (the way you leave a
 * world or server) and every half minute as a backup.
 */
final class LastView {
	private LastView() {}

	private static boolean wasPaused;
	private static long last;

	static void init() {
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("stringclient-home", "last_view"), (g, tick) -> {
			Minecraft mc = Minecraft.getInstance();
			boolean paused = mc.screen instanceof PauseScreen;
			boolean opened = paused && !wasPaused;
			wasPaused = paused;
			if (mc.level == null || mc.player == null || mc.player.tickCount < 100) return;   // let the world load in first
			long now = System.nanoTime();
			if (!opened && (mc.screen != null || now - last < 30_000_000_000L)) return;
			last = now;
			LastPlace.capture(mc);
		});
	}
}
