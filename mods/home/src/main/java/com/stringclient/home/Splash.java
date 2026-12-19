package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * The launch screen: logo and name in a row, and a thin bar showing the real loading progress. The picture
 * is read straight from the mod and sized to the exact pixels it covers, because this shows before the game has loaded any of its own resources.
 */
public final class Splash {
	private Splash() {}

	private static final Identifier LOCKUP = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/splash_lockup");
	private static int builtFor;
	private static int lockW, lockH;
	private static boolean failed;
	private static float shown;
	private static long last;

	private static int argb(float a, int rgb) { return Math.round(a * 255) << 24 | rgb; }

	/** Loads a picture, shrinks it smoothly to {@code height} pixels and registers it. Returns its width. */
	private static int picture(String name, int height, Identifier id) throws Exception {
		BufferedImage src;
		try (InputStream in = Splash.class.getResourceAsStream("/assets/stringclient-home/splash/" + name)) { src = ImageIO.read(in); }
		int width = Math.max(1, Math.round(src.getWidth() * (float) height / src.getHeight()));
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(src.getScaledInstance(width, height, Image.SCALE_AREA_AVERAGING), 0, 0, null);
		g.dispose();
		NativeImage img = new NativeImage(width, height, true);
		for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) img.setPixel(x, y, out.getRGB(x, y));
		DynamicTexture texture = new DynamicTexture(() -> "StringClient splash", img);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		texture.upload();
		return width;
	}

	public static void draw(GuiGraphics g, float progress, float alpha) {
		if (alpha <= 0.02f) return;
		g.nextStratum();
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), argb(alpha, 0x0B0B0D));

		var window = Minecraft.getInstance().getWindow();
		int w = window.getWidth(), h = window.getHeight();
		float gui = window.getGuiScale();
		int unit = Math.max(1, Math.min(w / 16, h / 9));          // the height of a 16:9 window, in ninths
		if (!failed && builtFor != unit) {
			try {
				lockH = Math.round(unit * 0.64f);
				lockW = picture("lockup.png", lockH, LOCKUP);
				builtFor = unit;
			} catch (Exception e) {
				failed = true;
				System.err.println("[StringClient] launch art is unavailable: " + e);
			}
		}

		g.pose().pushMatrix();
		g.pose().scale(1f / gui, 1f / gui);                       // from here on, one unit is one screen pixel
		int cx = w / 2;
		if (!failed) g.blit(RenderPipelines.GUI_TEXTURED, LOCKUP, cx - lockW / 2, h / 2 - Math.round(unit * 0.27f) - lockH / 2, 0f, 0f, lockW, lockH, lockW, lockH, argb(alpha, 0xFFFFFF));

		// the bar eases toward the real progress, so it never jumps
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - last) / 1e9f);
		last = now;
		if (progress < shown - 0.5f) shown = 0;                   // a fresh load
		shown += (Math.max(0, Math.min(1, progress)) - shown) * (1 - (float) Math.exp(-dt * 6));

		int barW = Math.round(unit * 5.6f), barH = Math.max(2, unit / 40), bx = cx - barW / 2, by = h / 2 + Math.round(unit * 0.87f);
		pill(g, bx, by, barW, barH, argb(alpha * 0.14f, 0xFFFFFF));
		int done = Math.round(barW * shown);
		if (done > 0) pill(g, bx, by, done, barH, argb(alpha, 0xE9E3D3));
		g.pose().popMatrix();
	}

	/** A bar with round ends. */
	private static void pill(GuiGraphics g, int x, int y, int w, int h, int colour) {
		float r = h / 2f;
		for (int row = 0; row < h; row++) {
			float dy = row + 0.5f - r;
			int inset = Math.round(r - (float) Math.sqrt(Math.max(0, r * r - dy * dy)));
			g.fill(x + inset, y + row, x + w - inset, y + row + 1, colour);
		}
	}
}
