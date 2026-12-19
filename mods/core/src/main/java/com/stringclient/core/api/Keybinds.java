package com.stringclient.core.api;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Watches every {@link KeybindSetting} of every String Client mod while you are playing (no screen open). */
public final class Keybinds {
	private Keybinds() {}

	private static boolean menuDown;

	public static void tick(Minecraft mc) {
		boolean playing = mc.screen == null && mc.level != null;
		boolean shift = playing && InputConstants.isKeyDown(mc.getWindow(), InputConstants.KEY_RSHIFT);
		if (shift && !menuDown) mc.setScreen(new com.stringclient.core.ui.ModMenu());
		menuDown = shift;
		for (StringMod m : StringApi.all()) {
			for (Setting<?> s : m.settings()) {
				if (!(s instanceof KeybindSetting k)) continue;
				boolean down = playing && k.get() >= 0 && InputConstants.isKeyDown(mc.getWindow(), k.get());
				if (down && !k.wasDown) k.fire();
				k.wasDown = down;
			}
		}
	}
}
