package com.stringclient.core;

import net.fabricmc.api.ClientModInitializer;

public class StringClientCore implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		com.stringclient.core.ui.Prefs.load();
		HudRenderer.init();
		Watermark.init();
		Zoom.init();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(com.stringclient.core.cape.CapeCloth::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(com.stringclient.core.api.Keybinds::tick);
	}
}
