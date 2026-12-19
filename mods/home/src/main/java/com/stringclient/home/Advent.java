package com.stringclient.home;

import com.stringclient.core.ui.Draw;
import com.stringclient.core.ui.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Month;

/** The countdown string and the gifts on Home: untie a parcel on or after its day, or give a gift a poke. */
final class Advent {
	private Advent() {}

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("advent.txt");
	private static final Item[] TREATS = {Items.COOKIE, Items.APPLE, Items.CAKE, Items.DIAMOND, Items.EMERALD, Items.SNOWBALL,
		Items.PUMPKIN_PIE, Items.GOLDEN_APPLE, Items.SWEET_BERRIES, Items.NAME_TAG, Items.COMPASS, Items.CLOCK};
	private static int opened = load();
	private static String note = "";
	private static long noteAt, burstAt;
	private static float burstX, burstY;
	private static String hover;

	private static int load() {
		try {
			String[] p = Files.readString(FILE).trim().split(" ");
			return Integer.parseInt(p[0]) == LocalDate.now().getYear() ? Integer.parseInt(p[1]) : 0;
		} catch (Exception e) { return 0; }
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, LocalDate.now().getYear() + " " + opened);
		} catch (Exception ignored) { /* the door just closes again next time */ }
	}

	/** {x, y, width, height} on screen of a door or gift face. */
	private static float[] rect(int w, int h, double[] face) {
		float[] a = Backdrop.spot(w, h, face[0], face[3], face[4]), b = Backdrop.spot(w, h, face[2], face[1], face[4]);
		return new float[] {a[0], a[1], b[0] - a[0], b[1] - a[1]};
	}

	private static boolean in(double x, double y, float[] r) { return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]; }

	/** The open doors and the hover glow, drawn right on the calendar (so before the player). */
	static void doors(GuiGraphics g, int w, int h, int mx, int my) {
		hover = null;
		if (!Backdrop.hasDecor()) return;
		LocalDate today = LocalDate.now();
		for (int n = 1; n <= 24; n++) {
			float[] r = rect(w, h, VoxelScene.door(n));
			int x = Math.round(r[0]), y = Math.round(r[1]), dw = Math.round(r[2]), dh = Math.round(r[3]);
			if ((opened >> (n - 1) & 1) != 0) {                      // the door stands open, with the treat inside
				g.fill(x, y, x + dw, y + dh, 0xFF8C8574);
				g.fill(x + 1, y + 1, x + dw - 1, y + dh - 1, 0xFFE9E3D3);
				float s = Math.min(dw, dh) / 18f;
				g.pose().pushMatrix();
				g.pose().translate(x + dw / 2f - 8 * s, y + dh / 2f - 8 * s);
				g.pose().scale(s, s);
				g.renderItem(new ItemStack(TREATS[(n * 5) % TREATS.length]), 0, 0);
				g.pose().popMatrix();
				g.nextStratum();
			} else if (in(mx, my, r)) {
				g.fill(x, y, x + dw, y + dh, 0x40FFFFFF);
				boolean ready = today.getMonth() == Month.DECEMBER && n <= today.getDayOfMonth();
				hover = ready ? "Untie day " + n : "Day " + n + " unties on " + n + " December";
			}
		}
	}

	/** Sparkles, the hover tip and the message, drawn over everything else. */
	static void overlay(GuiGraphics g, Font font, int w, int mx, int my) {
		if (hover != null) tip(g, font, hover, mx, my);
		float age = (System.nanoTime() - burstAt) / 1e9f;
		if (age < 1f) {
			for (int i = 0; i < 18; i++) {
				double a = i * Math.PI * 2 / 18;
				int px = (int) (burstX + Math.cos(a) * age * 60), py = (int) (burstY + Math.sin(a) * age * 45 + age * age * 50);
				g.fill(px, py, px + 3, py + 3, Theme.alpha(i % 3 == 0 ? 0xFFFF6B66 : i % 3 == 1 ? 0xFF69DB7C : 0xFFFFFFFF, 1f - age));
			}
		}
		if (System.nanoTime() - noteAt < 3_000_000_000L) {
			int tw = Draw.width(font, note) + 24;
			Draw.card(g, w / 2f - tw / 2f, 62, tw, 22, 11, 0xE6101013, Theme.ACCENT);
			Draw.textCentered(g, font, note, w / 2f, 69, 1f, Theme.WHITE);
		}
	}

	private static void tip(GuiGraphics g, Font font, String s, int mx, int my) {
		int tw = Draw.width(font, s) + 14;
		Draw.card(g, mx - tw / 2f, my - 24, tw, 18, 9, 0xF0101013, Theme.LINE_HI);
		Draw.textCentered(g, font, s, mx, my - 19, 1f, Theme.WHITE);
	}

	private static void say(String s) { note = s; noteAt = System.nanoTime(); }

	private static void sound(net.minecraft.sounds.SoundEvent e) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1.0f));
	}

	static boolean click(int w, int h, double mx, double my) {
		if (!Backdrop.hasDecor()) return false;
		LocalDate today = LocalDate.now();
		for (int n = 1; n <= 24; n++) {
			float[] r = rect(w, h, VoxelScene.door(n));
			if (!in(mx, my, r) || (opened >> (n - 1) & 1) != 0) continue;
			if (today.getMonth() == Month.DECEMBER && n <= today.getDayOfMonth()) {
				opened |= 1 << (n - 1);
				save();
				burstAt = System.nanoTime(); burstX = (float) mx; burstY = (float) my;
				sound(SoundEvents.PLAYER_LEVELUP);
				say("Day " + n + ": " + new ItemStack(TREATS[(n * 5) % TREATS.length]).getHoverName().getString() + ". Enjoy!");
			} else say("Still knotted. Day " + n + " unties on " + n + " December.");
			return true;
		}
		for (double[] gift : VoxelScene.GIFT_FACES) {
			if (!in(mx, my, rect(w, h, gift))) continue;
			burstAt = System.nanoTime(); burstX = (float) mx; burstY = (float) my;
			sound(SoundEvents.AMETHYST_BLOCK_CHIME);
			say("Happy holidays!");
			return true;
		}
		return false;
	}
}
