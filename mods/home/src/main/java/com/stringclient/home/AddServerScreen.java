package com.stringclient.home;

import com.stringclient.core.ui.Background;
import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Hover;
import com.stringclient.core.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Add, edit or directly connect to a server: a square card with a live look at the server as you type. */
public final class AddServerScreen extends Screen {
	private static final String[] PACKS = {"Ask me", "Always", "Never"};
	private static final String[] PACK_ABOUT = {"Asks each time the server offers a pack", "Downloads the server's pack without asking", "Never downloads the server's pack"};
	private static final ServerData.ServerPackStatus[] PACK_VALUES = {
		ServerData.ServerPackStatus.PROMPT, ServerData.ServerPackStatus.ENABLED, ServerData.ServerPackStatus.DISABLED};

	private final Screen parent;
	private final ServerData data;
	private final boolean direct;
	private final Consumer<Boolean> done;
	private final Hover hover = new Hover();
	private EditBox name, address;
	private int pack;
	private String typed = "", shownIp = "";
	private long typedAt;
	private int[] doneBtn = new int[4], cancelBtn = new int[4];
	private final int[][] packBtn = new int[3][4];
	private int[] packBox = new int[4], closeBtn = new int[4];
	private boolean packOpen;

	public AddServerScreen(Screen parent, ServerData data, boolean direct, Consumer<Boolean> done) {
		super(Component.literal(direct ? "Direct connect" : "Server"));
		this.parent = parent; this.data = data; this.direct = direct; this.done = done;
		for (int i = 0; i < PACK_VALUES.length; i++) if (PACK_VALUES[i] == data.getResourcePackStatus()) pack = i;
	}

	private int cardW() { return Math.min(direct ? 270 : 450, width - 16); }
	private int cardH() { return direct ? 230 : 236; }
	private int cardX() { return (width - cardW()) / 2; }
	private int cardY() { return Math.max(4, (height - cardH()) / 2); }
	private int previewW() { return direct ? cardW() - 28 : Math.min(180, cardW() * 2 / 5); }
	private int fieldW() { return direct ? cardW() - 28 : cardW() - previewW() - 40; }

	@Override
	protected void init() {
		int fx = cardX() + 14, fw = fieldW();
		String oldName = name != null ? name.getValue() : data.name == null || data.name.equals("Minecraft Server") ? "" : data.name;
		String oldIp = address != null ? address.getValue() : data.ip == null ? "" : data.ip;
		if (!direct) {
			name = new EditBox(font, fx + 8, cardY() + 53, fw - 16, 12, Component.literal("Name"));
			name.setBordered(false); name.setMaxLength(64); name.setValue(oldName);
			name.setHint(Component.literal("Minecraft Server"));
			addRenderableWidget(name);
		}
		address = new EditBox(font, fx + 8, cardY() + (direct ? 41 : 97), fw - 16, 12, Component.literal("Address"));
		address.setBordered(false); address.setMaxLength(128); address.setValue(oldIp);
		address.setHint(Component.literal(direct ? "Server address" : "play.example.net"));
		addRenderableWidget(address);
		setInitialFocus(direct || !oldName.isEmpty() ? address : name);
		typed = shownIp = oldIp.trim();
	}

	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* own background */ }
	@Override public void onClose() { done.accept(false); }
	@Override public void tick() { ServerProbe.tick(); }

	private void finish() {
		if (address.getValue().isBlank()) return;
		data.ip = address.getValue().trim();
		data.name = !direct && !name.getValue().isBlank() ? name.getValue().trim() : ServerProbe.pretty(data.ip);
		data.setResourcePackStatus(PACK_VALUES[pack]);
		done.accept(true);
	}

	private static boolean in(double x, double y, int[] r) { return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]; }

	/** The server as it will look: icon, name, message and who is on, updated a moment after you stop typing. */
	private void preview(GuiGraphics g, int x, int y, int w, int h) {
		String now = address.getValue().trim();
		if (!now.equals(typed)) { typed = now; typedAt = System.nanoTime(); }
		if (!typed.equals(shownIp) && System.nanoTime() - typedAt > 600_000_000L) shownIp = typed;
		ServerData d = shownIp.length() > 3 && shownIp.contains(".") || shownIp.startsWith("localhost") ? ServerProbe.get(shownIp) : null;

		int tint = d == null ? Theme.ACCENT & 0xFFFFFF : ServersScreen.tint(d);
		Draw.card(g, x, y, w, h, 12, 0xFF121216, 0x00000000);
		for (int i = 6; i >= 1; i--) Draw.round(g, x, y, w, h * i / 8f, 12, 0x0B << 24 | tint);       // washed with its icon's colour
		Draw.ring(g, x, y, w, h, 12, 1, Theme.LINE_HI);

		int b = direct ? 32 : 44, top = y + (direct ? 10 : 22);
		if (d == null || !ServerIcons.draw(g, d.ip, x + 12, top, b)) {
			Draw.round(g, x + 12, top, b, b, 8, Theme.S3);
			Draw.logo(g, x + 12 + b / 2f - 12, top + b / 2f - 12, 24);
		}
		String title = !direct && !name.getValue().isBlank() ? name.getValue() : d == null ? "Your server" : ServerProbe.pretty(d.ip);
		int ty = top + b + 10;
		Draw.text(g, font, Draw.fit(font, title, w - 24), x + 12, ty, 1f, Theme.WHITE, false);
		Draw.text(g, font, Draw.fit(font, d == null ? "Type an address to take a look" : ServerProbe.status(d), w - 24), x + 12, ty + 14, Theme.TEXT_DIM);
		if (d != null && ServerProbe.online(d) && d.motd != null) {
			Motd.draw(g, font, d.motd, x + 12, ty + 30, w - 24, direct ? 1 : 2, false);
		}
	}

	private void field(GuiGraphics g, int x, int y, int w, boolean focused) {
		Draw.card(g, x, y, w, 24, 9, 0xFF18181C, focused ? Theme.ACCENT : Theme.LINE);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Draw.resetFade();
		// the server list stays visible behind the form, softly dimmed
		if (parent != null) parent.render(g, -1000, -1000, delta); else Background.draw(g, width, height);
		g.nextStratum();
		Draw.resetFade();
		g.fill(0, 0, width, height, 0xB0000000);
		int cx = cardX(), cy = cardY(), cw = cardW(), ch = cardH();
		Draw.card(g, cx, cy, cw, ch, 16, 0xFA0E0E11, Theme.LINE_HI);
		Draw.text(g, font, direct ? "Direct connect" : data.ip == null || data.ip.isEmpty() ? "Add server" : "Edit server", cx + 14, cy + 13, 1.2f, Theme.WHITE, false);
		closeBtn = new int[] {cx + cw - 28, cy + 8, 20, 20};
		Draw.textCentered(g, font, "\u00d7", cx + cw - 18, cy + 14, 1f, in(mx, my, closeBtn) ? Theme.WHITE : Theme.TEXT_DIM);

		int fx = cx + 14, fw = fieldW();
		if (direct) {
			field(g, fx, cy + 34, fw, address.isFocused());
			preview(g, fx, cy + 66, fw, 118);
		} else {
			Draw.text(g, font, "Server name", fx, cy + 34, Theme.TEXT);
			field(g, fx, cy + 46, fw, name.isFocused());
			Draw.text(g, font, "Server address", fx, cy + 78, Theme.TEXT);
			field(g, fx, cy + 90, fw, address.isFocused());
			Draw.text(g, font, "Server texture packs", fx, cy + 124, Theme.TEXT);
			packBox = new int[] {fx, cy + 136, fw, 24};
			field(g, fx, cy + 136, fw, packOpen);
			Draw.text(g, font, PACKS[pack], fx + 9, cy + 144, Theme.WHITE);
			Draw.textRight(g, font, packOpen ? "\u25b4" : "\u25be", fx + fw - 9, cy + 144, Theme.TEXT_DIM);
			Draw.text(g, font, Draw.fit(font, PACK_ABOUT[pack], fw), fx, cy + 166, Theme.TEXT_DIM);
			preview(g, cx + cw - previewW() - 14, cy + 34, previewW(), 158);
		}

		int by = cy + ch - 32;
		doneBtn = new int[] {cx + cw - 82, by, 68, 22};
		cancelBtn = new int[] {cx + cw - 154, by, 66, 22};
		float vc = hover.of("c", in(mx, my, cancelBtn)), vd = hover.of("d", in(mx, my, doneBtn));
		Draw.card(g, cancelBtn[0], by, 66, 22, 9, Theme.mix(0x99000000, 0xCC1C1C20, vc), Theme.mix(Theme.LINE_HI, Theme.WHITE, vc * 0.5f));
		Draw.textCentered(g, font, "Cancel", cancelBtn[0] + 33, by + 7, 1f, Theme.mix(Theme.TEXT, Theme.WHITE, vc));
		boolean ok = !address.getValue().isBlank();
		Draw.card(g, doneBtn[0], by, 68, 22, 9, ok ? Theme.mix(Theme.ACCENT, Theme.ACCENT_HI, vd) : Theme.S3, 0x00000000);
		Draw.textCentered(g, font, direct ? "Connect" : "Save", doneBtn[0] + 34, by + 7, 1f, ok ? Theme.ON_ACCENT : Theme.TEXT_FAINT);
		super.render(g, mx, my, delta);

		if (packOpen) {                                              // the dropdown sits over everything else
			g.nextStratum();
			Draw.card(g, fx, cy + 162, fw, 62, 9, 0xFF17171B, Theme.LINE_HI);
			for (int i = 0; i < 3; i++) {
				packBtn[i] = new int[] {fx + 3, cy + 165 + i * 19, fw - 6, 19};
				if (in(mx, my, packBtn[i])) Draw.card(g, packBtn[i][0], packBtn[i][1], fw - 6, 19, 6, 0x28FFFFFF, 0x00000000);
				if (i == pack) Draw.round(g, fx + 11, cy + 172 + i * 19, 4, 4, 2, Theme.ACCENT);
				Draw.text(g, font, PACKS[i], fx + 21, cy + 170 + i * 19, Theme.TEXT);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (e.button() == 0) {
			if (packOpen) {
				for (int i = 0; i < 3; i++) if (in(e.x(), e.y(), packBtn[i])) pack = i;
				packOpen = false;
				return true;
			}
			if (!direct && in(e.x(), e.y(), packBox)) { packOpen = true; return true; }
			if (in(e.x(), e.y(), cancelBtn) || in(e.x(), e.y(), closeBtn)) { done.accept(false); return true; }
			if (in(e.x(), e.y(), doneBtn)) { finish(); return true; }
		}
		return super.mouseClicked(e, doubled);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER) { finish(); return true; }
		return super.keyPressed(e);
	}
}
