package com.stringclient.home;

import com.stringclient.ui.Frame;
import com.stringclient.ui.Hit;
import com.stringclient.ui.HomeUiKt;
import com.stringclient.ui.PanelModel;
import com.stringclient.ui.Row;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** A Compose panel on the StringClient background, with your player standing beside it. */
abstract class PanelScreen extends Screen {
	protected final Screen parent;
	protected String note = "";
	private final UiSurface surface = new UiSurface();
	private PlayerStage stage;
	private List<Hit> hits = new ArrayList<>();

	PanelScreen(Screen parent, String title) {
		super(Component.literal(title));
		this.parent = parent;
	}

	protected abstract String heading();
	protected abstract String about();
	protected abstract List<Row> rows();
	protected abstract List<Row> buttons();
	protected abstract void run(String id);

	@Override protected void init() { if (stage == null) stage = new PlayerStage(false); }
	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }
	@Override public void removed() { surface.close(); }
	@Override public void onClose() { Minecraft.getInstance().setScreen(parent); }

	/** Draw the player again, after the account changed. */
	protected void newPlayer() { stage = new PlayerStage(false); }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Frame frame = surface.frame();
		float s = surface.unit();
		float dmx = mx / s, dmy = my / s;
		UiSurface.background(g, width, height);
		float x = 990 + frame.getDx() * 0.6f, floor = 590 + frame.getDy() / 2;
		g.pose().pushMatrix();
		g.pose().scale(s, s);
		UiSurface.rings(g, x, floor);
		stage.render(g, x, floor + 8, 330, Math.round(dmx), Math.round(dmy));
		g.pose().popMatrix();
		g.nextStratum();

		List<Row> rows = rows(), buttons = buttons();
		hits = HomeUiKt.panelHits(frame, new PanelModel(heading(), about(), rows, buttons, note, ""));
		String hover = "";
		for (Hit hit : hits) if (hit.contains(dmx, dmy)) hover = hit.getId();
		if (!surface.draw(g, new PanelModel(heading(), about(), rows, buttons, note, hover))) {
			g.pose().pushMatrix();
			g.pose().scale(s, s);
			for (Hit hit : hits) {
				g.fill((int) hit.getX(), (int) hit.getY(), (int) (hit.getX() + hit.getW()), (int) (hit.getY() + hit.getH()), 0xF01D1D21);
				g.drawString(this.font, hit.getId(), (int) hit.getX() + 4, (int) hit.getY() + 4, 0xFFFFFFFF, true);
			}
			g.pose().popMatrix();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (e.button() != 0) return false;
		float s = surface.unit();
		for (Hit hit : hits) {
			if (!hit.contains(e.x() / s, e.y() / s)) continue;
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
			run(hit.getId());
			return true;
		}
		return false;
	}
}
