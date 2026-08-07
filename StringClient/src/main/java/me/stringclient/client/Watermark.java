package me.stringclient.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * "STRING CLIENT" watermark, bottom-right corner — transparent background
 * (no panel behind it), the real brand icon (not a procedurally-drawn
 * shape), and bold text scaled up for legibility. Only shown while the
 * inventory or the Esc/pause menu is open — see
 * StringclientClient#onInitializeClient for the screen-type check.
 */
public final class Watermark {
	private static final Identifier LOGO_TEXTURE = Identifier.of("stringclient", "textures/watermark_logo.png");
	// Full 1024x1024 source badge (circular icon + sparkles), already
	// anti-aliased/soft-shaded — drawn with the renderer's normal linear
	// filtering (not nearest-neighbor) so it downscales cleanly to any
	// on-screen size instead of aliasing.
	private static final int LOGO_TEXTURE_SIZE = 1024;

	private static final int MARGIN = 16;
	private static final int ICON_SIZE = 36;
	private static final int ICON_GAP = 8;
	// MC's DrawContext has no font-size parameter — text is always drawn at
	// native 1x pixel size. This scales the whole text draw up via a matrix
	// push, which is the standard way to get larger UI text without a
	// resource-pack font override.
	private static final float TEXT_SCALE = 1.5f;

	private static final int TEXT_ARGB = 0xFFF5F5F5;

	private Watermark() {}

	public static void render(DrawContext context, int screenWidth, int screenHeight) {
		MinecraftClient client = MinecraftClient.getInstance();
		var textRenderer = client.textRenderer;
		// Bold is the closest built-in approximation to a "better"/heavier
		// font without a custom TTF resource — MC only ships its own blocky
		// pixel font, so this can't become a genuinely different typeface
		// without a font file to bundle (none is available locally and
		// there's no network access right now to fetch one).
		Text label = Text.literal("STRING CLIENT").setStyle(Style.EMPTY.withBold(true));
		int textWidth = (int) (textRenderer.getWidth(label) * TEXT_SCALE);
		int textHeight = (int) (textRenderer.fontHeight * TEXT_SCALE);

		int rowH = Math.max(ICON_SIZE, textHeight);
		int contentW = ICON_SIZE + ICON_GAP + textWidth;

		int right = screenWidth - MARGIN;
		int bottom = screenHeight - MARGIN;
		int left = right - contentW;
		int top = bottom - rowH;

		int iconX = left;
		int iconY = top + (rowH - ICON_SIZE) / 2;
		context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO_TEXTURE, iconX, iconY, 0f, 0f,
			ICON_SIZE, ICON_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE);

		int textX = iconX + ICON_SIZE + ICON_GAP;
		int textY = top + (rowH - textHeight) / 2;

		context.getMatrices().pushMatrix();
		context.getMatrices().translate(textX, textY);
		context.getMatrices().scale(TEXT_SCALE, TEXT_SCALE);
		context.drawText(textRenderer, label, 0, 0, TEXT_ARGB, true);
		context.getMatrices().popMatrix();
	}
}
