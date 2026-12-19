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
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Shared look for the Singleplayer and Multiplayer screens: the animated background, a header with a
 * Back pill, and a smooth scrolling list of rounded rows. Subclasses say what the rows contain.
 */
abstract class ListScreen extends Screen {
	protected static final int ROW_H = 60, GAP = 8;
	/** Cards per line (1 is a plain list) and how tall each one is. */
	protected int columns() { return 1; }
	protected int rowHeight() { return ROW_H; }

	private final Screen parent;
	private final Hover hover = new Hover();
	private final Ease.Glide scroll = new Ease.Glide(0f, 14f);
	private float scrollTarget = 0f;
	private final long born = System.nanoTime();
	protected int sel = -1;
	/** True when one click only picks the row (a double click, Enter or the Join button then opens it). */
	protected boolean selectOnly() { return false; }
	/** View choices shown as a small switch at the top right, and which one is on. */
	protected String[] views() { return new String[0]; }
	protected int view() { return 0; }
	protected void setView(int i) {}
	private final java.util.List<int[]> viewRects = new java.util.ArrayList<>();

	// layout, kept from the last frame for clicks
	private int listX, listW, top, bottom;
	private int backX = 20, backY = 16, backW = 70, backH = 24;
	private int[] primary = new int[4], secondary = new int[4];

	protected ListScreen(String title, Screen parent) {
		super(Component.literal(title));
		this.parent = parent;
	}

	// ---- what a subclass provides
	protected abstract String heading();
	protected abstract String subheading();
	protected abstract int count();
	protected abstract void drawRow(GuiGraphics g, Font font, int i, int x, int y, int w, int h, float hv);
	protected abstract String playLabel(int i);
	protected abstract void activate(int i);
	protected abstract String emptyTitle();
	protected abstract String emptyBody();
	protected abstract String primaryLabel();
	protected abstract void primary();
	protected String secondaryLabel() { return null; }
	protected void secondary() {}
	protected boolean loading() { return false; }
	protected boolean enabled(int i) { return true; }
	/** Extra buttons in the bottom bar (Join, Edit, Delete...); enabled-ness and action by index. */
	protected String[] barExtra() { return new String[0]; }
	protected boolean barEnabled(int k) { return true; }
	protected void barRun(int k) {}
	private final java.util.List<int[]> barRects = new java.util.ArrayList<>();
	/** Small extra buttons shown on a row while hovering it (Edit, Remove...). */
	protected String[] rowActions(int i) { return new String[0]; }
	protected void rowAction(int i, int k) {}
	private final java.util.List<int[]> actionRects = new java.util.ArrayList<>();

	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }
	@Override public void onClose() { Minecraft.getInstance().setScreen(parent); }

	private float rise(float delay) {
		float age = (System.nanoTime() - born) / 1_000_000_000f;
		return Ease.outQuint((age - delay) / 0.6f);
	}

	private static boolean over(double mx, double my, int[] r) { return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]; }

	private float k = 1f;

	private int vw = -1, vh = -1;

	private MouseButtonEvent v(MouseButtonEvent e) { return new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo()); }
	@Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { return clicked(v(e), d); }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		if (width != vw || height != vh) {         // a fresh real size: fit the layout to it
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
		Font font = this.font;
		Backdrop.dimmed(g, width, height);
		g.fillGradient(0, 0, width, height, 0xB0000000, 0xD8000000);      // calm the picture down so rows read clearly

		listW = Math.min(columns() > 1 ? 680 : 620, width - 40);
		listX = (width - listW) / 2;
		top = 66;
		bottom = height - 54;

		header(g, font, mx, my);
		list(g, font, mx, my);
	}

	private void header(GuiGraphics g, Font font, int mx, int my) {
		float t = rise(0f);
		Draw.pushAlpha(t);
		// Back
		boolean hb = over(mx, my, new int[] {backX, backY, backW, backH});
		float bv = hover.of("back", hb);
		Draw.card(g, backX, backY, backW, backH, 12, Theme.mix(0x99000000, 0xCC1C1C20, bv), Theme.mix(Theme.LINE, Theme.LINE_HI, bv));
		Draw.text(g, font, "\u2039  Back", backX + 14, backY + 8, Theme.mix(Theme.TEXT_DIM, Theme.WHITE, bv));

		// the view switch, top right
		viewRects.clear();
		String[] vs = views();
		if (vs.length > 0) {
			int total = 6;
			for (String s : vs) total += Draw.width(font, s) + 20;
			int vx = width - total - 20;
			Draw.card(g, vx, backY, total, backH, 12, 0x99000000, Theme.LINE);
			vx += 3;
			for (int i = 0; i < vs.length; i++) {
				int wdt = Draw.width(font, vs[i]) + 20;
				int[] r = {vx, backY + 3, wdt, backH - 6};
				viewRects.add(r);
				boolean on = i == view(), hov = over(mx, my, r);
				if (on || hov) Draw.card(g, r[0], r[1], wdt, r[3], 9, on ? Theme.ACCENT : 0x30FFFFFF, 0x00000000);
				Draw.textCentered(g, font, vs[i], vx + wdt / 2f, backY + 8, 1f, on ? Theme.ON_ACCENT : Theme.TEXT);
				vx += wdt;
			}
		}
		// centred title block
		Draw.textCentered(g, font, heading(), width / 2f, 14, 1.8f, Theme.WHITE);
		Draw.textCentered(g, font, subheading(), width / 2f, 40, 1f, Theme.TEXT_DIM);

		// the action bar sits along the bottom, like the vanilla screens: extras, then the secondary and primary buttons
		java.util.List<String> labels = new java.util.ArrayList<>(java.util.List.of(barExtra()));
		int extras = labels.size();
		if (secondaryLabel() != null) labels.add(secondaryLabel());
		labels.add(primaryLabel());
		int bh = 26, gap = 8, by = height - bh - 14, total = gap * (labels.size() - 1);
		int[] ws = new int[labels.size()];
		for (int i = 0; i < ws.length; i++) { ws[i] = Draw.width(font, labels.get(i)) + 28; total += ws[i]; }
		int x = (width - total) / 2;
		barRects.clear();
		for (int i = 0; i < ws.length; i++) {
			boolean isPrimary = i == ws.length - 1, extra = i < extras;
			boolean on = !extra || barEnabled(i);
			int[] r = {x, by, ws[i], bh};
			barRects.add(r);
			float v = on ? hover.of("bar" + i, over(mx, my, r)) : 0f;
			if (isPrimary) {
				Draw.card(g, x, by, ws[i], bh, 13, Theme.mix(Theme.ACCENT, Theme.ACCENT_HI, v), 0x00000000);
				Draw.textCentered(g, font, labels.get(i), x + ws[i] / 2f, by + 8, 1f, Theme.ON_ACCENT);
			} else {
				Draw.card(g, x, by, ws[i], bh, 13, Theme.mix(0x99000000, 0xCC1C1C20, v), Theme.mix(Theme.LINE, Theme.LINE_HI, v));
				Draw.textCentered(g, font, labels.get(i), x + ws[i] / 2f, by + 8, 1f, on ? Theme.mix(Theme.TEXT, Theme.WHITE, v) : Theme.TEXT_FAINT);
			}
			x += ws[i] + gap;
		}
		Draw.popAlpha();
	}

	private void list(GuiGraphics g, Font font, int mx, int my) {
		int n = count();
		if (n == 0) {
			Draw.pushAlpha(rise(0.1f));
			String title = loading() ? "Looking around\u2026" : emptyTitle();
			Draw.textCentered(g, font, title, width / 2f, height / 2f - 18, 1.6f, Theme.WHITE);
			if (!loading()) Draw.textCentered(g, font, emptyBody(), width / 2f, height / 2f + 4, 1f, Theme.TEXT_DIM);
			Draw.popAlpha();
			return;
		}
		int cols = columns(), rh = rowHeight(), cw = (listW - (cols - 1) * GAP) / cols;
		float content = ((n + cols - 1) / cols) * (rh + GAP);
		float max = Math.max(0f, content - (bottom - top));
		scrollTarget = Math.max(0f, Math.min(max, scrollTarget));
		scroll.target = scrollTarget;
		float off = scroll.update();

		actionRects.clear();
		g.enableScissor(0, top - 6, width, bottom);
		for (int i = 0; i < n; i++) {
			float y = top + (i / cols) * (rh + GAP) - off;
			if (y + rh < top - 6 || y > bottom) continue;
			int cx = listX + (i % cols) * (cw + GAP);
			float t = rise(0.08f + Math.min(i, 8) * 0.045f);
			boolean inside = my >= top && my < bottom && mx >= cx && mx < cx + cw;
			boolean hov = inside && my >= y && my < y + rh;
			float hv = hover.of("row" + i, hov || sel == i);
			float lift = (1f - t) * 16f - hv * 1.5f;
			int ry = Math.round(y + lift);

			Draw.pushAlpha(t * (enabled(i) ? 1f : 0.6f));
			Draw.card(g, cx, ry, cw, rh, 16, Theme.mix(0xC0101013, 0xE81C1C21, hv), Theme.mix(Theme.LINE, sel == i ? Theme.ACCENT : Theme.LINE_HI, hv));
			if (sel == i) Draw.ring(g, cx, ry, cw, rh, 16, 1, Theme.ACCENT);
			drawRow(g, font, i, cx, ry, cw, rh, cols > 1 ? 0f : hv);

			// the Play pill slides in on hover
			if (cols == 1 && hv > 0.02f && !playLabel(i).isEmpty()) {
				String pl = playLabel(i);
				int pw = Draw.width(font, pl) + 26;
				int px = Math.round(listX + listW - pw - 14 + (1f - hv) * 10f);
				Draw.pushAlpha(hv);
				Draw.card(g, px, ry + (ROW_H - 24) / 2, pw, 24, 12, Theme.ACCENT, 0x00000000);
				Draw.text(g, font, pl, px + 13, ry + (ROW_H - 24) / 2 + 8, Theme.ON_ACCENT);
				Draw.popAlpha();
				// extra actions sit just left of the Play pill
				String[] acts = rowActions(i);
				int ax = px - 8;
				for (int k = acts.length - 1; k >= 0; k--) {
					int aw = Draw.width(font, acts[k]) + 18;
					ax -= aw;
					int ay = ry + (ROW_H - 24) / 2;
					actionRects.add(new int[] {i, k, ax, ay, aw, 24});
					boolean ah = mx >= ax && mx < ax + aw && my >= ay && my < ay + 24;
					Draw.pushAlpha(hv);
					Draw.card(g, ax, ay, aw, 24, 12, ah ? 0xE0262629 : 0x80000000, ah ? Theme.LINE_HI : Theme.LINE);
					Draw.textCentered(g, font, acts[k], ax + aw / 2f, ay + 8, 1f, ah ? Theme.WHITE : Theme.TEXT_DIM);
					Draw.popAlpha();
					ax -= 6;
				}
			}
			Draw.popAlpha();
		}
		g.disableScissor();
	}

	// ------------------------------------------------------------------------- input

	private boolean clicked(MouseButtonEvent e, boolean doubled) {
		if (e.button() == 0) {
			if (over(e.x(), e.y(), new int[] {backX, backY, backW, backH})) { onClose(); return true; }
			for (int i = 0; i < viewRects.size(); i++) if (over(e.x(), e.y(), viewRects.get(i))) { setView(i); return true; }
			int extras = barExtra().length;
			for (int i = 0; i < barRects.size(); i++) {
				if (!over(e.x(), e.y(), barRects.get(i))) continue;
				if (i < extras) { if (barEnabled(i)) barRun(i); }
				else if (i == barRects.size() - 1) primary();
				else secondary();
				return true;
			}
			for (int[] r : actionRects) {
				if (e.x() >= r[2] && e.x() < r[2] + r[4] && e.y() >= r[3] && e.y() < r[3] + r[5]) { rowAction(r[0], r[1]); return true; }
			}
			if (e.y() >= top && e.y() < bottom && e.x() >= listX && e.x() < listX + listW) {
				int cols = columns(), rh = rowHeight(), cw = (listW - (cols - 1) * GAP) / cols;
				int row = (int) ((e.y() - top + scroll.value) / (rh + GAP)), col = (int) ((e.x() - listX) / (cw + GAP));
				float down = (float) ((e.y() - top + scroll.value) - row * (rh + GAP)), across = (float) (e.x() - listX - col * (cw + GAP));
				int i = row * cols + col;
				if (row >= 0 && col < cols && i < count() && down < rh && across < cw) { sel = i; if (!selectOnly() || doubled) activate(i); return true; }
			}
		}
		return super.mouseClicked(e, doubled);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scrollTarget -= (float) sy * 64f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key(), n = count();
		int cols = columns();
		int step = k == GLFW.GLFW_KEY_DOWN ? cols : k == GLFW.GLFW_KEY_UP ? -cols : cols > 1 && k == GLFW.GLFW_KEY_RIGHT ? 1 : cols > 1 && k == GLFW.GLFW_KEY_LEFT ? -1 : 0;
		if (n > 0 && step != 0) {
			sel = sel < 0 ? 0 : Math.max(0, Math.min(n - 1, sel + step));
			float rowTop = (sel / cols) * (rowHeight() + GAP), rowBottom = rowTop + rowHeight(), view = bottom - top;
			if (rowTop < scrollTarget) scrollTarget = rowTop;
			if (rowBottom > scrollTarget + view) scrollTarget = rowBottom - view;
			return true;
		}
		if ((k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) && sel >= 0 && sel < n) { activate(sel); return true; }
		return super.keyPressed(e);
	}
}
