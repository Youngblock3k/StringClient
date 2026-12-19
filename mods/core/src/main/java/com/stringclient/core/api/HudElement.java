package com.stringclient.core.api;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Something a mod draws on the in-game HUD that the player can drag around in the HUD editor.
 * Position is stored as a fraction of the free space on screen, so it stays put at any resolution.
 */
public abstract class HudElement {
	public final String id;
	public final String name;
	public final float defaultX, defaultY;

	/** 0..1: where the element sits inside the free space of the screen. */
	public float xFrac, yFrac;
	public float scale = 1f;
	StringMod mod;

	protected HudElement(String id, String name, float defaultX, float defaultY) {
		this.id = id;
		this.name = name;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.xFrac = defaultX;
		this.yFrac = defaultY;
	}

	public StringMod mod() { return mod; }
	public boolean visible() { return mod == null || mod.enabled(); }

	/** Size in GUI pixels before scaling. */
	public abstract int width();
	public abstract int height();

	/** Draw at (0,0). The caller has already moved and scaled the pose. {@code editing} is true inside the HUD editor. */
	public abstract void render(GuiGraphics g, boolean editing);

	public float screenX(int screenW) { return xFrac * Math.max(0, screenW - width() * scale); }
	public float screenY(int screenH) { return yFrac * Math.max(0, screenH - height() * scale); }

	public void setScreenPos(float x, float y, int screenW, int screenH) {
		float freeW = Math.max(1, screenW - width() * scale), freeH = Math.max(1, screenH - height() * scale);
		xFrac = Math.max(0f, Math.min(1f, x / freeW));
		yFrac = Math.max(0f, Math.min(1f, y / freeH));
	}

	public void resetPosition() { xFrac = defaultX; yFrac = defaultY; scale = 1f; }
}
