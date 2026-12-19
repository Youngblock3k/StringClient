package com.stringclient.core.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The animated StringClient background. It plays the bundled "String" loop, or a picture or GIF you
 * drop into {@code config/stringclient/} as {@code background.gif}, {@code .png} or {@code .jpg}.
 *
 * Frames are decoded on a worker thread and uploaded into a single texture, so a long loop costs
 * memory for one frame rather than for all of them.
 */
public final class Background {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("stringclient-core", "dynamic/background");
	private static final String PRESET = "/assets/stringclient-core/backgrounds/string/f%03d.jpg";
	private static final int PRESET_FRAMES = 96;
	private static final int PRESET_FPS = 12;
	private static final int MAX_CUSTOM_FRAMES = 160;
	private static final int MAX_CUSTOM_WIDTH = 1280;

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "StringClient background");
		t.setDaemon(true);
		return t;
	});

	private static DynamicTexture texture;
	private static int texW = 0, texH = 0;
	private static boolean started = false;
	private static volatile Frame ready;          // the next frame, waiting to be uploaded
	private static volatile boolean decoding = false;
	private static volatile List<int[]> custom;            // decoded custom frames (ABGR), null while using the preset
	private static int customW, customH, customFps = 12;
	private static int shown = -1;
	private static long startNanos;
	private static volatile boolean failed = false;

	private record Frame(int index, int w, int h, int[] abgr) {}

	private Background() {}

	/** Where a custom background is looked for. */
	public static Path customFile() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("stringclient");
		for (String ext : new String[] {"gif", "png", "jpg", "jpeg"}) {
			Path p = dir.resolve("background." + ext);
			if (Files.isRegularFile(p)) return p;
		}
		return null;
	}

	private static void start() {
		started = true;
		startNanos = System.nanoTime();
		Path file = customFile();
		if (file != null) WORKER.execute(() -> loadCustom(file));
	}

	/** Draws the background over the whole screen, cropped to fill it. Returns false if nothing could be shown yet. */
	public static boolean draw(GuiGraphics g, int w, int h) {
		if (!started) start();
		if (failed && custom == null && texture == null) return false;

		int wanted = wantedFrame();
		if (wanted != shown && !decoding && wanted >= 0) {
			if (custom == null) {
				decoding = true;
				final int index = wanted;
				WORKER.execute(() -> {
					try { ready = decodePreset(index); } catch (Exception e) { failed = true; } finally { decoding = false; }
				});
			} else {
				int[] px = custom.get(wanted);
				ready = new Frame(wanted, customW, customH, px);
			}
		}

		Frame f = ready;
		if (f != null) { ready = null; upload(f); }
		if (texture == null || texW == 0) return false;

		// cover-fit: show the largest centred part of the picture that has the screen's shape
		float screen = w / (float) h, pic = texW / (float) texH;
		int rw = texW, rh = texH, ru = 0, rv = 0;
		if (pic > screen) { rw = Math.round(texH * screen); ru = (texW - rw) / 2; }
		else { rh = Math.round(texW / screen); rv = (texH - rh) / 2; }
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, (float) ru, (float) rv, w, h, rw, rh, texW, texH, 0xFFFFFFFF);
		return true;
	}

	private static int wantedFrame() {
		int count = custom != null ? custom.size() : PRESET_FRAMES;
		int fps = custom != null ? customFps : PRESET_FPS;
		if (count <= 0) return -1;
		double seconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;
		return (int) ((long) (seconds * fps) % count);
	}

	private static void upload(Frame f) {
		if (texture == null || f.w != texW || f.h != texH) {
			if (texture != null) { Minecraft.getInstance().getTextureManager().release(TEXTURE); texture = null; }
			texture = new DynamicTexture(() -> "StringClient background", f.w, f.h, false);
			Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
			texW = f.w; texH = f.h;
		}
		NativeImage img = texture.getPixels();
		if (img == null) return;
		org.lwjgl.system.MemoryUtil.memIntBuffer(img.getPointer(), f.w * f.h).put(f.abgr, 0, f.w * f.h);
		texture.upload();
		shown = f.index;
	}

	// ------------------------------------------------------------------------- decoding

	private static Frame decodePreset(int index) throws Exception {
		try (InputStream in = Background.class.getResourceAsStream(String.format(PRESET, index + 1))) {
			if (in == null) throw new IllegalStateException("missing frame " + index);
			BufferedImage img = ImageIO.read(in);
			return new Frame(index, img.getWidth(), img.getHeight(), toAbgr(img, img.getWidth(), img.getHeight()));
		}
	}

	private static int[] toAbgr(BufferedImage img, int w, int h) {
		int[] argb = img.getRGB(0, 0, w, h, null, 0, w);
		for (int i = 0; i < argb.length; i++) {
			int p = argb[i];
			argb[i] = (p & 0xFF00FF00) | ((p >> 16) & 0xFF) | ((p & 0xFF) << 16);   // ARGB to ABGR
		}
		return argb;
	}

	private static void loadCustom(Path file) {
		try {
			String name = file.getFileName().toString().toLowerCase();
			List<BufferedImage> frames = new ArrayList<>();
			int fps = 12;
			if (name.endsWith(".gif")) {
				try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
					Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
					ImageReader reader = readers.next();
					reader.setInput(in, false);
					int n = Math.min(reader.getNumImages(true), MAX_CUSTOM_FRAMES);
					BufferedImage canvas = null;
					for (int i = 0; i < n; i++) {
						BufferedImage part = reader.read(i);
						if (canvas == null) canvas = new BufferedImage(part.getWidth(), part.getHeight(), BufferedImage.TYPE_INT_ARGB);
						canvas.getGraphics().drawImage(part, 0, 0, null);   // frames are often partial: paint over the last one
						BufferedImage copy = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_ARGB);
						copy.getGraphics().drawImage(canvas, 0, 0, null);
						frames.add(copy);
					}
					reader.dispose();
				}
			} else {
				BufferedImage one = ImageIO.read(file.toFile());
				if (one != null) frames.add(one);
			}
			if (frames.isEmpty()) return;

			List<int[]> out = new ArrayList<>();
			int w = frames.get(0).getWidth(), h = frames.get(0).getHeight();
			if (w > MAX_CUSTOM_WIDTH) { h = Math.round(h * (MAX_CUSTOM_WIDTH / (float) w)); w = MAX_CUSTOM_WIDTH; }
			for (BufferedImage f : frames) {
				BufferedImage scaled = f;
				if (f.getWidth() != w || f.getHeight() != h) {
					scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
					java.awt.Graphics2D g2 = scaled.createGraphics();
					g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
					g2.drawImage(f, 0, 0, w, h, null);
					g2.dispose();
				}
				out.add(toAbgr(scaled, w, h));
			}
			customW = w; customH = h; customFps = fps;
			custom = out;
			startNanos = System.nanoTime();
			shown = -1;
		} catch (Exception e) {
			System.err.println("[StringClient] could not load custom background " + file + ": " + e);
		}
	}
}
