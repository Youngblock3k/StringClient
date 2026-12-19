package com.stringclient.home;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** Swaps the vanilla title screen for the StringClient home screen the moment it appears. */
public class HomeMod implements ClientModInitializer {
	/** When this game was opened, for the "Played for" line. */
	static final long STARTED = System.currentTimeMillis();

	@Override
	public void onInitializeClient() {
		if (STARTED <= 0) return;                                // sets the start time now, not on first use
		Recent.init();
		Stats.init();
		// the menu music was too loud: bring it down once, to 30%. You can raise it again in Options.
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
			java.nio.file.Path flag = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("music-lowered");
			if (java.nio.file.Files.exists(flag)) return;
			try {
				var opt = mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC);
				if (opt.get() > 0.3) opt.set(0.3);
				java.nio.file.Files.createDirectories(flag.getParent());
				java.nio.file.Files.writeString(flag, "done");
			} catch (Exception ignored) { /* leave the volume alone */ }
		});
		Overlays.init();
		PauseStyle.init();
		LastView.init();
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.screen == null) return;
			Class<?> c = mc.screen.getClass();
			// leaving a world or server lands on these vanilla pages: show the StringClient ones instead
			if (c == TitleScreen.class && Compat.maySwapTitle()) mc.setScreen(com.stringclient.core.ui.Prefs.welcomed() ? new HomeScreen() : new WelcomeScreen());
			else if (c == JoinMultiplayerScreen.class && ServersScreen.layout != 2 && !Compat.uiMod()) mc.setScreen(new ServersScreen(new HomeScreen()));
			else if (c == SelectWorldScreen.class && !WorldsScreen.vanilla && !Compat.uiMod()) mc.setScreen(new WorldsScreen(new HomeScreen()));
		});
	}
}
