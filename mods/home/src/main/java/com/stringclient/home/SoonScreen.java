package com.stringclient.home;

import com.stringclient.core.ui.Draw;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** A page that is on the way: it gets its own tab now, and its content later. */
public final class SoonScreen extends ListScreen {
	private final String what;

	public SoonScreen(Screen parent, String what) { super(what, parent); this.what = what; }

	@Override protected String heading() { return what; }
	@Override protected String subheading() { return "Coming in a later update"; }
	@Override protected int count() { return 0; }
	@Override protected String emptyTitle() { return what + " is on the way"; }
	@Override protected String emptyBody() { return "This tab is reserved. It will fill up in a later version."; }
	@Override protected String primaryLabel() { return "Back"; }
	@Override protected void primary() { onClose(); }
	@Override protected String playLabel(int i) { return ""; }
	@Override protected void activate(int i) {}
	@Override protected void drawRow(GuiGraphics g, Font font, int i, int x, int y, int w, int h, float hv) {}
}
