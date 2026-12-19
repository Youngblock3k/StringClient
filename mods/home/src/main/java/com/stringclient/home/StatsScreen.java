package com.stringclient.home;

import com.stringclient.core.ui.Background;
import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Ease;
import com.stringclient.core.ui.Hover;
import com.stringclient.core.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Your time in game: a live counter, a graph for the last day, week or month, and you standing next to it. */
public final class StatsScreen extends Screen {
	private static final String[] RANGE = {"24 hours", "7 days", "30 days"};
	private static final int[] SLICES = {24, 7, 30};
	private static final long[] SLICE_MS = {3_600_000L, 86_400_000L, 86_400_000L};

	private final Screen parent;
	private final Hover hover = new Hover();
	private final long born = System.nanoTime();
	private PlayerStage stage;
	private int range = 1;
	private double[] data = new double[0];
	private final float[] shown = new float[30];
	private long loadedAt = 0;
	private java.util.List<Stats.Place> places = java.util.List.of();
	private int[][] chips = new int[3][4];
	private int[] back = new int[4];
	private float k = 1f;
	private int vw = -1, vh = -1;

	public StatsScreen(Screen parent) { super(Component.literal("Stats")); this.parent = parent; }

	@Override protected void init() { stage = new PlayerStage(false); reload(); }
	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }
	@Override public void onClose() { Minecraft.getInstance().setScreen(parent); }

	private void reload() {
		data = Stats.buckets(SLICES[range], SLICE_MS[range]);
		places = Stats.places(SLICE_MS[range] * SLICES[range]);
		loadedAt = System.nanoTime();
	}

	private static String clock(long s) { return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60); }
	private static boolean in(double x, double y, int[] r) { return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]; }
	private MouseButtonEvent v(MouseButtonEvent e) { return new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo()); }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		if (width != vw || height != vh) {
			k = Math.min(1f, Math.min(width / 800f, height / 450f));
			vw = Math.round(width / k); vh = Math.round(height / k);
			width = vw; height = vh;
		}
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		scene(g, Math.round(mx / k), Math.round(my / k));
		g.pose().popMatrix();
	}

	private void scene(GuiGraphics g, int mx, int my) {
		Draw.resetFade();
		Font f = font;
		Backdrop.dimmed(g, width, height);
		g.fillGradient(0, 0, width, height, 0xB4000000, 0xDC000000);
		if (System.nanoTime() - loadedAt > 5_000_000_000L) reload();          // keeps the graph live
		float t = Ease.outQuint((System.nanoTime() - born) / 700_000_000f);
		Draw.pushAlpha(t);

		// header
		back = new int[] {20, 16, 70, 24};
		float bv = hover.of("back", in(mx, my, back));
		Draw.card(g, 20, 16, 70, 24, 12, Theme.mix(0x99000000, 0xCC1C1C20, bv), Theme.mix(Theme.LINE, Theme.LINE_HI, bv));
		Draw.text(g, f, "\u2039  Back", 34, 24, Theme.mix(Theme.TEXT_DIM, Theme.WHITE, bv));
		Draw.textCentered(g, f, "Stats", width / 2f, 20, 1.8f, Theme.WHITE);

		// you, on the left
		float ph = Math.min(210f, height * 0.5f);
		stage.render(g, width * 0.14f, height - 70, ph, mx, my);
		Draw.textCentered(g, f, Minecraft.getInstance().getUser().getName(), width * 0.14f, height - 52, 1f, Theme.TEXT_DIM);

		int cx = Math.round(width * 0.28f), cw = width - cx - 36;
		// live counter
		long now = Stats.inGameNow();
		Draw.card(g, cx, 64, cw, 78, 18, 0xB0101013, Theme.LINE);
		Draw.text(g, f, now > 0 ? "In game right now" : "Total time played", cx + 20, 78, Theme.TEXT_DIM);
		Draw.text(g, f, now > 0 ? clock(now) : Stats.span(Stats.within(System.currentTimeMillis())[0]), cx + 20, 94, 2.6f, Theme.WHITE, false);
		if (now > 0) Draw.round(g, cx + cw - 30, 80, 8, 8, 4, Theme.alpha(Theme.OK, 0.6f + 0.4f * (float) Math.sin(System.nanoTime() / 4e8)));
		Draw.textRight(g, f, "Game open for " + Stats.span((System.currentTimeMillis() - Stats.LAUNCHED) / 1000), cx + cw - 20, 118, Theme.TEXT_FAINT);

		// range chips
		int chipX = cx;
		for (int i = 0; i < 3; i++) {
			int w = Draw.width(f, RANGE[i]) + 28;
			chips[i] = new int[] {chipX, 154, w, 24};
			boolean on = i == range;
			float hv = hover.of("r" + i, in(mx, my, chips[i]));
			Draw.card(g, chipX, 154, w, 24, 12, on ? Theme.ACCENT : Theme.mix(0x88000000, 0xCC1C1C20, hv), on ? 0 : Theme.LINE);
			Draw.textCentered(g, f, RANGE[i], chipX + w / 2f, 162, 1f, on ? Theme.ON_ACCENT : Theme.mix(Theme.TEXT_DIM, Theme.WHITE, hv));
			chipX += w + 8;
		}
		double total = 0, max = 1;
		for (double d : data) { total += d; max = Math.max(max, d); }
		Draw.textRight(g, f, Stats.span(Math.round(total)) + " in the last " + RANGE[range], cx + cw, 162, Theme.WHITE);

		// graph (left) and where the time went (right)
		int gx = cx, gy = 196, gh = Math.max(110, height - gy - 24), gw = Math.round(cw * 0.54f);
		Draw.card(g, gx, gy, gw, gh, 18, 0xB0101013, Theme.LINE);
		int n = data.length, pad = 14, slot = (gw - pad * 2) / Math.max(1, n), bw = Math.max(2, slot - (n > 12 ? 2 : 6));
		int base = gy + gh - 24, usable = gh - 50;
		Draw.fill(g, gx + pad, base, gx + gw - pad, base + 1, Theme.LINE);
		for (int i = 0; i < n; i++) {
			float target = (float) (data[i] / max);
			shown[i] += (target - shown[i]) * 0.14f;
			int bh = Math.max(3, Math.round(shown[i] * usable));
			int bx = gx + pad + i * slot + (slot - bw) / 2;
			boolean last = i == n - 1;
			boolean hv = mx >= bx && mx < bx + bw && my >= base - usable && my < base + 2;
			Draw.round(g, bx, base - bh, bw, bh, Math.min(bw / 2, 4), last ? Theme.ACCENT : hv ? Theme.WHITE : Theme.alpha(Theme.WHITE, 0.45f));
			if (hv) {
				String tip = Stats.span(Math.round(data[i]));
				int tw = Draw.width(f, tip) + 14;
				Draw.card(g, bx + bw / 2f - tw / 2f, base - bh - 26, tw, 20, 10, 0xE0101013, Theme.LINE_HI);
				Draw.textCentered(g, f, tip, bx + bw / 2f, base - bh - 20, 1f, Theme.WHITE);
			}
		}
		Draw.text(g, f, range == 0 ? "24 h ago" : RANGE[range] + " ago", gx + pad, base + 7, Theme.TEXT_FAINT);
		Draw.textRight(g, f, "Now", gx + gw - pad, base + 7, Theme.TEXT_FAINT);

		int lx = gx + gw + 10, lw = cw - gw - 10;
		Draw.card(g, lx, gy, lw, gh, 18, 0xB0101013, Theme.LINE);
		int servers = 0, worlds = 0;
		for (Stats.Place pl : places) { if (pl.kind().equals("server")) servers++; else worlds++; }
		Draw.text(g, f, "Where you played", lx + 14, gy + 12, Theme.WHITE);
		Draw.text(g, f, servers + (servers == 1 ? " server" : " servers") + "  ·  " + worlds + (worlds == 1 ? " world" : " worlds"), lx + 14, gy + 26, Theme.TEXT_FAINT);
		long top = places.isEmpty() ? 1 : Math.max(1, places.get(0).secs());
		int rowH = 32, rows = Math.max(0, Math.min(places.size(), (gh - 48) / rowH));
		for (int i = 0; i < rows; i++) {
			Stats.Place pl = places.get(i);
			int ry = gy + 44 + i * rowH;
			boolean icon = pl.kind().equals("server") && ServerIcons.draw(g, pl.ip(), lx + 14, ry + 2, 24);
			if (!icon) {
				Draw.round(g, lx + 14, ry + 2, 24, 24, 12, Theme.S3);
				Draw.textCentered(g, f, pl.name().isEmpty() ? "?" : pl.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT), lx + 26, ry + 9, 1f, Theme.WHITE);
			}
			Draw.text(g, f, Draw.fit(f, pl.name(), lw - 120), lx + 46, ry + 3, Theme.TEXT);
			Draw.round(g, lx + 46, ry + 19, lw - 120, 3, 1, Theme.alpha(Theme.WHITE, 0.12f));
			Draw.round(g, lx + 46, ry + 19, Math.max(3, (lw - 120) * pl.secs() / (float) top), 3, 1, Theme.ACCENT);
			Draw.textRight(g, f, Stats.span(pl.secs()), lx + lw - 14, ry + 3, Theme.TEXT_DIM);
		}
		if (places.isEmpty()) Draw.textCentered(g, f, "Nothing yet. Play a while.", lx + lw / 2f, gy + gh / 2f, 1f, Theme.TEXT_FAINT);
		Draw.popAlpha();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e0, boolean d) {
		MouseButtonEvent e = v(e0);
		if (e.button() == 0) {
			if (in(e.x(), e.y(), back)) { onClose(); return true; }
			for (int i = 0; i < 3; i++) if (in(e.x(), e.y(), chips[i])) { range = i; reload(); java.util.Arrays.fill(shown, 0f); return true; }
		}
		return super.mouseClicked(e0, d);
	}
}
