package com.stringclient.core;

import com.stringclient.core.api.HudElement;
import com.stringclient.core.api.StringApi;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Draws every visible HUD element of every String Client mod. */
public final class HudRenderer {
	/** The HUD editor sets this so the live HUD does not draw a second copy under it. */
	public static volatile boolean editorOpen = false;

	private HudRenderer() {}

	public static void init() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("stringclient", "hud"), (graphics, tickCounter) -> {
			if (editorOpen) return;
			Minecraft mc = Minecraft.getInstance();
			if (mc.options.hideGui) return;
			drawAll(graphics, mc, false);
		});
	}

	public static void drawAll(GuiGraphics g, Minecraft mc, boolean editing) {
		int sw = g.guiWidth(), sh = g.guiHeight();
		for (HudElement e : StringApi.hudElements()) {
			if (!editing && !e.visible()) continue;
			draw(g, e, sw, sh, editing);
		}
	}

	public static void draw(GuiGraphics g, HudElement e, int sw, int sh, boolean editing) {
		g.pose().pushMatrix();
		g.pose().translate(e.screenX(sw), e.screenY(sh));
		g.pose().scale(e.scale, e.scale);
		e.render(g, editing);
		g.pose().popMatrix();
	}
}
