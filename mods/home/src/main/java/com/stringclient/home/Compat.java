package com.stringclient.home;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;

import java.util.List;

/** Steps aside when another mod is changing the same menus, so both keep working. */
final class Compat {
	private Compat() {}

	private static final boolean UI_MOD = List.of("essential", "essential-container", "essential-loader", "fancymenu")
		.stream().anyMatch(FabricLoader.getInstance()::isModLoaded);

	private static int swaps;
	private static long since;
	private static boolean fighting;

	/** True when a mod that redraws menus is installed. */
	static boolean uiMod() { return UI_MOD; }

	/** True when a screen holds a button that another mod made. */
	static boolean foreign(List<AbstractWidget> widgets) {
		for (AbstractWidget w : widgets) {
			String name = w.getClass().getName();
			if (!name.startsWith("net.minecraft.") && !name.startsWith("com.mojang.")) return true;
		}
		return false;
	}

	/** False once something keeps bringing the title screen back, which would rebuild our menu every tick. */
	static boolean maySwapTitle() {
		long now = System.currentTimeMillis();
		if (now - since > 3000) { since = now; swaps = 0; }
		if (++swaps > 3) fighting = true;
		return !fighting;
	}
}