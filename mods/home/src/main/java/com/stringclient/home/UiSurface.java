package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import com.stringclient.ui.Frame;
import com.stringclient.ui.Glyphs;
import com.stringclient.ui.HomeUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;

/** The Compose picture laid over a screen: one texture, one picture pixel to one screen pixel. */
final class UiSurface {
	private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath("stringclient-home", "textures/gui/home_bg.png");
	private static final Identifier RINGS = Identifier.fromNamespaceAndPath("stringclient-home", "textures/gui/home_rings.png");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/home_ui");
	private static boolean broken = false;                   // Compose could not start on this PC

	private HomeUi ui;
	private DynamicTexture texture;
	private int[] shown;
	private int texW, texH;
	private Frame frame;

	/** The design layout for the window as it is now. */
	Frame frame() {
		var window = Minecraft.getInstance().getWindow();
		int w = Math.max(1, window.getWidth()), h = Math.max(1, window.getHeight());
		if (frame == null || w != texW || h != texH) {
			close();
			frame = new Frame(w, h);
			texW = w;
			texH = h;
		}
		return frame;
	}

	/** GUI units per design unit. */
	float unit() { return frame().getScale() / Minecraft.getInstance().getWindow().getGuiScale(); }

	/** The StringClient background, pinned to the right so the sword stays on screen. */
	static void background(GuiGraphics g, int width, int height) {
		float cover = Math.max(width / 2560f, height / 1440f);
		int w = Math.round(2560 * cover), h = Math.round(1440 * cover);
		g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, width - w, (height - h) / 2, 0f, 0f, w, h, w, h, 0xFFFFFFFF);
	}

	/** The two rings the player stands on, centred on ({@code cx}, {@code cy}) in the current units. */
	static void rings(GuiGraphics g, float cx, float cy) {
		g.pose().pushMatrix();
		g.pose().translate(cx - 152, cy - 35);
		g.blit(RenderPipelines.GUI_TEXTURED, RINGS, 0, 0, 0f, 0f, 304, 70, 304, 70, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	/** Draws the Compose picture for a model. False when Compose cannot run, so the screen can draw plainly. */
	boolean draw(GuiGraphics g, Object model) {
		frame();
		if (broken) return false;
		try {
			if (ui == null) {
				ui = new HomeUi(texW, texH, image("textures/font/ascii.png"));
				texture = new DynamicTexture(() -> "StringClient screen", texW, texH, true);
				Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
				shown = null;
			}
			ui.update(model);
			int[] pixels = ui.render(System.nanoTime());
			NativeImage img = texture.getPixels();
			if (pixels != null && img != null) {
				// only touch the pixels that changed
				boolean changed = false;
				for (int row = 0; row < texH; row++) {
					int from = row * texW, to = from + texW;
					if (shown != null && java.util.Arrays.equals(shown, from, to, pixels, from, to)) continue;
					for (int i = from; i < to; i++) {
						if (shown == null || shown[i] != pixels[i]) img.setPixel(i - from, row, pixels[i]);
					}
					changed = true;
				}
				shown = pixels;
				if (changed) texture.upload();
			}
			float gui = Minecraft.getInstance().getWindow().getGuiScale();
			g.pose().pushMatrix();
			g.pose().scale(1f / gui, 1f / gui);
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0f, 0f, texW, texH, texW, texH, texW, texH, 0xFFFFFFFF);
			g.pose().popMatrix();
			return true;
		} catch (Throwable t) {                              // native library or classpath trouble
			broken = true;
			System.err.println("[StringClient] Compose could not start, drawing plain buttons: " + t);
			return false;
		}
	}

	void close() {
		if (ui != null) ui.close();
		ui = null;
		if (texture != null) Minecraft.getInstance().getTextureManager().release(TEXTURE);
		texture = null;
		shown = null;
	}

	/** One of the game's own textures. */
	static Glyphs image(String path) { return HomeScreen.image(path); }
}
