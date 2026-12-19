package com.stringclient.home;

import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.world.level.storage.LevelSummary;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Your singleplayer worlds, most recently played first. */
public final class WorldsScreen extends ListScreen {
	private volatile List<LevelSummary> worlds = new ArrayList<>();
	private volatile boolean loaded = false;

	/** True while you are on the vanilla world list on purpose (to rename or delete), so it is not swapped away. */
	static boolean vanilla = false;
	private final java.util.Map<String, net.minecraft.resources.Identifier> icons = new java.util.HashMap<>();

	public WorldsScreen(Screen parent) { super("Singleplayer", parent); }

	@Override protected boolean selectOnly() { return true; }
	@Override protected int columns() { return 2; }
	@Override protected int rowHeight() { return 76; }
	@Override protected String[] barExtra() { return new String[] {"Play", "Edit or delete"}; }
	@Override protected boolean barEnabled(int k) { return k == 1 || (sel >= 0 && sel < worlds.size()); }

	@Override
	protected void barRun(int k) {
		if (k == 0) activate(sel);
		else manage();
	}

	private void manage() {
		vanilla = true;
		Minecraft.getInstance().setScreen(new SelectWorldScreen(this));
	}

	/** The world's own picture, if it has one. */
	private net.minecraft.resources.Identifier icon(LevelSummary s) {
		return icons.computeIfAbsent(s.getLevelId(), id -> {
			try (java.io.InputStream in = java.nio.file.Files.newInputStream(s.getIcon())) {
				var img = com.mojang.blaze3d.platform.NativeImage.read(in);
				if (img.getWidth() != 64 || img.getHeight() != 64) { img.close(); return null; }
				var rl = net.minecraft.resources.Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/world/" + Integer.toHexString(id.hashCode()));
				Minecraft.getInstance().getTextureManager().register(rl, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "StringClient world icon", img));
				return rl;
			} catch (Exception e) { return null; }
		});
	}

	@Override
	protected void init() {
		vanilla = false;
		Minecraft mc = Minecraft.getInstance();
		try {
			mc.getLevelSource().loadLevelSummaries(mc.getLevelSource().findLevelCandidates()).thenAccept(all -> {
				List<LevelSummary> sorted = new ArrayList<>(all);
				sorted.sort(Comparator.comparingLong(LevelSummary::getLastPlayed).reversed());
				worlds = sorted;
				loaded = true;
			});
		} catch (Exception e) { loaded = true; }
	}

	@Override protected String heading() { return "Your worlds"; }
	@Override protected String subheading() { return worlds.isEmpty() ? "Your worlds will live here" : "Pick a world, then hit Play (or double-click it)"; }
	@Override protected int count() { return worlds.size(); }
	@Override protected boolean loading() { return !loaded; }
	@Override protected String emptyTitle() { return "No worlds yet"; }
	@Override protected String emptyBody() { return "Hit New world and make your first one."; }
	@Override protected String primaryLabel() { return "New world"; }
	@Override protected void primary() { Minecraft mc = Minecraft.getInstance(); CreateWorldScreen.openFresh(mc, () -> mc.setScreen(this)); }
	@Override protected boolean enabled(int i) { LevelSummary s = worlds.get(i); return !s.isLocked() && !s.isDisabled() && !s.requiresManualConversion(); }
	@Override protected String playLabel(int i) { return enabled(i) ? "Play" : "Open"; }

	@Override
	protected void drawRow(GuiGraphics g, Font font, int i, int x, int y, int w, int h, float hv) {
		LevelSummary s = worlds.get(i);
		int b = 52, bx = x + 12, by = y + (h - b) / 2;
		String name = s.getLevelName();
		var pic = icon(s);
		if (pic != null) {
			g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pic, bx, by, 0f, 0f, b, b, 64, 64, 64, 64);
		} else {
			Draw.round(g, bx, by, b, b, 10, Theme.S3);
			Draw.textCentered(g, font, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT), bx + b / 2f, by + 19, 1.6f, Theme.WHITE);
		}
		int tx = bx + b + 12, tw = w - (tx - x) - 10;
		Draw.text(g, font, Draw.fit(font, name, tw), tx, y + 18, 1.15f, Theme.WHITE, false);
		String[] parts = detail(s).split("  \u00B7  ");
		Draw.text(g, font, Draw.fit(font, parts[0] + (s.isHardcore() ? "  \u00B7  Hardcore" : ""), tw), tx, y + 37, Theme.TEXT_DIM);
		if (parts.length > 1) Draw.text(g, font, Draw.fit(font, parts[parts.length - 1], tw), tx, y + 50, Theme.TEXT_FAINT);
	}

	private String detail(LevelSummary s) {
		if (s.isLocked()) return "Open in another game right now";
		if (s.isDisabled()) return "Made for a different version, open Manage to see options";
		if (s.requiresManualConversion()) return "Needs converting first, open Manage";
		String mode = s.getGameMode().getName();
		mode = mode.substring(0, 1).toUpperCase(Locale.ROOT) + mode.substring(1);
		StringBuilder sb = new StringBuilder(mode);
		if (s.isHardcore()) sb.append("  \u00B7  Hardcore");
		sb.append("  \u00B7  ").append(s.getWorldVersionName().getString());
		sb.append("  \u00B7  ").append(ago(s.getLastPlayed()));
		return sb.toString();
	}

	static String ago(long millis) {
		if (millis <= 0) return "never played";
		long m = Duration.between(Instant.ofEpochMilli(millis), Instant.now()).toMinutes();
		if (m < 1) return "played just now";
		if (m < 60) return "played " + m + " min ago";
		if (m < 60 * 24) return "played " + (m / 60) + " h ago";
		long d = m / 60 / 24;
		return d == 1 ? "played yesterday" : "played " + d + " days ago";
	}

	@Override
	protected void activate(int i) {
		Minecraft mc = Minecraft.getInstance();
		LevelSummary s = worlds.get(i);
		if (!enabled(i)) { manage(); return; }
		Recent.joining(s.getLevelName(), false);
		mc.createWorldOpenFlows().openWorld(s.getLevelId(), () -> mc.setScreen(this));
	}
}
