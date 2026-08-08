package me.stringclient.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Watermark {
	private static final Identifier LOGO_TEXTURE = Identifier.of("stringclient", "textures/watermark_logo.png");

	private static final int LOGO_TEXTURE_SIZE = 1024;

	private static final int MARGIN = 16;
	private static final int ICON_SIZE = 18;
	private static final int ICON_GAP = 8;

	private static final double TEXT_SCALE = 1;

	private static final int TEXT_ARGB = 0xFFF5F5F5;

	private Watermark() {}

	public static void render(DrawContext context, int screenWidth, int screenHeight) {
		MinecraftClient client = MinecraftClient.getInstance();
		var textRenderer = client.textRenderer;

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
		context.getMatrices().scale((float) TEXT_SCALE, (float) TEXT_SCALE);
		context.drawText(textRenderer, label, 0, 0, TEXT_ARGB, true);
		context.getMatrices().popMatrix();
	}
}
