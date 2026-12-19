package com.stringclient.home;

import com.stringclient.core.ui.Ease;
import com.stringclient.core.ui.Prefs;
import com.stringclient.ui.Choice;
import com.stringclient.ui.Frame;
import com.stringclient.ui.Hit;
import com.stringclient.ui.HomeUiKt;
import com.stringclient.ui.WelcomeModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Shown the first time you open StringClient: what the client does on your PC, then a few questions about
 * how it should look. Your player walks out from behind the panel and stands beside it.
 */
public final class WelcomeScreen extends Screen {
	private static final int STEPS = 6;
	private static final float WAIT = 0.35f, WALK = 2.6f;    // seconds

	private final UiSurface surface = new UiSurface();
	private int step;
	private String page = "";                                 // "terms" or "privacy" while reading one
	private kotlin.jvm.functions.Function1<String, Integer> widths;
	private PlayerStage stage;
	private long openedAt;
	private boolean arrived;
	private List<Hit> hits = new ArrayList<>();
	private WelcomeModel model;

	public WelcomeScreen() { super(Component.literal("Welcome")); }

	@Override
	protected void init() {
		if (stage == null) {
			stage = new PlayerStage(false);
			openedAt = System.nanoTime();
		}
	}

	@Override public boolean isPauseScreen() { return false; }
	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }
	@Override public void removed() { surface.close(); }

	private void go(int to) {
		if (to >= STEPS) {
			Prefs.setWelcomed(true);
			Minecraft.getInstance().setScreen(new HomeScreen());
			return;
		}
		step = to;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Frame frame = surface.frame();
		float s = surface.unit();
		float dmx = mx / s, dmy = my / s;

		UiSurface.background(g, width, height);

		// from behind the panel and a step further back, out to the ring
		Hit panel = HomeUiKt.welcomePanel(frame);
		float t = Math.max(0f, Math.min(1f, ((System.nanoTime() - openedAt) / 1e9f - WAIT) / WALK));
		float e = Ease.smooth(t);
		float endX = 990 + frame.getDx() * 0.6f, floor = 590 + frame.getDy() / 2;
		float startX = panel.getX() + panel.getW() - 190;
		g.fill(0, 0, width, height, 0x70081238);                 // night
		float x = startX + (endX - startX) * e;
		float y = floor - 110 * (1 - e);
		stage.moving = t > 0f && t < 1f;
		stage.heading = -80f;                                    // facing the way it walks
		if (t >= 1f && !arrived) { arrived = true; stage.wave(); }

		g.pose().pushMatrix();
		g.pose().scale(s, s);
		UiSurface.rings(g, endX, floor);
		stage.render(g, x, y + 8, 330 * (0.74f + 0.26f * e), Math.round(dmx), Math.round(dmy));
		g.pose().popMatrix();
		g.nextStratum();                                         // the panel goes in front of the player

		WelcomeModel next = model("");
		if (widths == null) widths = HomeUiKt.fontWidths(UiSurface.image("textures/font/ascii.png"));
		hits = HomeUiKt.welcomeHits(frame, next, widths);
		for (Hit hit : hits) if (hit.contains(dmx, dmy)) next = model(hit.getId());
		model = next;
		if (!surface.draw(g, model)) {
			g.pose().pushMatrix();
			g.pose().scale(s, s);
			for (Hit hit : hits) {
				g.fill((int) hit.getX(), (int) hit.getY(), (int) (hit.getX() + hit.getW()), (int) (hit.getY() + hit.getH()), 0xF01D1D21);
				g.drawString(this.font, hit.getId(), (int) hit.getX() + 4, (int) hit.getY() + 4, 0xFFFFFFFF, true);
			}
			g.pose().popMatrix();
		}
	}

	private WelcomeModel model(String hover) {
		String title = "", sub = "";
		List<Choice> choices = new ArrayList<>();
		switch (step) {
			case 0 -> { }
			case 1 -> {
				title = "Pick your colour";
				sub = "For highlights on the other StringClient screens";
				for (int i = 0; i < Prefs.COLOURS.length; i++) choices.add(new Choice(Prefs.COLOUR_NAMES[i], "", 0xFF000000 | Prefs.COLOURS[i], Prefs.colour() == i));
			}
			case 2 -> {
				title = "Choose a font";
				sub = "Used on the other StringClient screens";
				add(choices, Prefs.FONT_NAMES, new String[] {"Clean and sharp", "Classic Minecraft", "Fine pixel"}, Prefs.font());
			}
			case 3 -> {
				title = "UI Style";
				sub = "How soft should cards and buttons be?";
				add(choices, Prefs.CORNER_NAMES, new String[] {"Pill soft", "A little curve", "Crisp edges"}, Prefs.corners());
			}
			case 4 -> {
				title = "Your background";
				sub = "For the server and world screens";
				add(choices, Backdrop.NAMES, new String[] {"Snowy meadow", "Animated sky", "Your last spot"}, Backdrop.selected);
			}
			default -> {
				title = "Your server list";
				sub = "Switch any time from the bottom of Multiplayer";
				add(choices, new String[] {"Tickets", "Rows", "Classic"}, new String[] {"Cards with stubs", "One per line", "Minecraft's own"}, ServersScreen.layout);
			}
		}
		return new WelcomeModel(step, STEPS, title, sub, choices, hover, page);
	}

	private static void add(List<Choice> to, String[] names, String[] about, int current) {
		for (int i = 0; i < names.length; i++) to.add(new Choice(names[i], about[i], 0, i == current));
	}

	private void run(String id) {
		switch (id) {
			case "terms", "privacy" -> page = id;
			case "close" -> page = "";
			case "decline" -> { Prefs.setExtras(false); go(1); }
			case "agree" -> { Prefs.setExtras(true); go(1); }
			case "back" -> go(step - 1);
			case "next" -> go(step + 1);
			default -> {
				int i = Integer.parseInt(id.substring(id.indexOf(':') + 1));
				switch (step) {
					case 1 -> Prefs.setColour(i);
					case 2 -> Prefs.setFont(i);
					case 3 -> Prefs.setCorners(i);
					case 4 -> Backdrop.select(i);
					default -> ServersScreen.saveLayout(i);
				}
			}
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

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (page.isEmpty() && step > 0 && (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER)) { go(step + 1); return true; }
		return super.keyPressed(e);
	}
}
