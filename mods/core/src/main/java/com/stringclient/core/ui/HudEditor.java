package com.stringclient.core.ui;

import com.stringclient.core.HudRenderer;
import com.stringclient.core.api.HudElement;
import com.stringclient.core.api.StringApi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the readouts where you want them. */
public final class HudEditor extends Screen {
	private HudElement held;
	private double grabX, grabY;

	public HudEditor() { super(Component.literal("Edit HUD")); }

	@Override public boolean isPauseScreen() { return false; }
	@Override protected void init() { HudRenderer.editorOpen = true; }
	@Override public void removed() { HudRenderer.editorOpen = false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { g.fill(0, 0, width, height, 0x66000000); }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Draw.resetFade();
		for (HudElement e : StringApi.hudElements()) {
			if (!e.visible()) continue;
			int x = Math.round(e.screenX(width)), y = Math.round(e.screenY(height));
			int w = Math.round(e.width() * e.scale), h = Math.round(e.height() * e.scale);
			Draw.ring(g, x - 2, y - 2, w + 4, h + 4, 4, 1, e == held ? 0xFFE9E3D3 : 0x80E9E3D3);
			HudRenderer.draw(g, e, width, height, true);
		}
		Draw.textCentered(g, font, "Drag to move. Press Esc when you're done.", width / 2f, height / 2f - 4, 1f, 0xFFE6E1D5);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		for (HudElement e : StringApi.hudElements()) {
			float x = e.screenX(width), y = e.screenY(height);
			if (!e.visible() || click.x() < x || click.y() < y || click.x() > x + e.width() * e.scale || click.y() > y + e.height() * e.scale) continue;
			held = e;
			grabX = click.x() - x;
			grabY = click.y() - y;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
		if (held == null) return false;
		held.setScreenPos((float) (click.x() - grabX), (float) (click.y() - grabY), width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (held == null) return false;
		StringApi.save(held.mod());
		held = null;
		return true;
	}
}
