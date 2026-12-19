package com.stringclient.core;

import com.mojang.blaze3d.platform.InputConstants;
import com.stringclient.core.api.BoolSetting;
import com.stringclient.core.api.IntSetting;
import com.stringclient.core.api.KeybindSetting;
import com.stringclient.core.api.StringApi;
import com.stringclient.core.api.StringMod;
import net.minecraft.client.Minecraft;

/** Hold a key to look closer. */
public final class Zoom {
	private Zoom() {}

	private static final StringMod MOD = StringMod.builder("stringclient-zoom", "Zoom").description("Hold a key to look closer.").category("Visual").build();
	private static final KeybindSetting KEY = MOD.add(new KeybindSetting("key", "Zoom key", "Hold this to zoom. Click, then press a key.", InputConstants.KEY_C));
	private static final IntSetting LEVEL = MOD.add(new IntSetting("level", "How close", "How many times closer.", 4, 2, 10, 1));
	private static final BoolSetting SMOOTH = MOD.add(new BoolSetting("smooth", "Smooth", "Glide in and out instead of snapping.", true));
	private static float current = 1f;
	private static long last;

	static void init() { StringApi.register(MOD); }

	/** How much to divide the field of view by, this frame. */
	public static float factor() {
		Minecraft mc = Minecraft.getInstance();
		boolean held = MOD.enabled() && mc.screen == null && KEY.get() >= 0 && InputConstants.isKeyDown(mc.getWindow(), KEY.get());
		float target = held ? LEVEL.get() : 1f;
		long now = System.nanoTime();
		float seconds = Math.min(0.1f, (now - last) / 1e9f);
		last = now;
		current = SMOOTH.get() ? current + (target - current) * (1f - (float) Math.exp(-14f * seconds)) : target;
		return current;
	}
}
