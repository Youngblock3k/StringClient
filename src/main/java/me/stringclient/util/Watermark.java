package me.stringclient.util;

import me.stringclient.StringClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Watermark {
	private static final Identifier LOGO_TEXTURE = Identifier.of("stringclient", "textures/watermark_logo.png");

	private static final int LOGO_TEXTURE_SIZE = 1024;

	private static final int ICON_SIZE = 18;
	private static final int PADDING = 5;

	private Watermark() {}

	public static void render(DrawContext context, int screenWidth, int screenHeight) {
		String text = "STRING CLIENT";
		float x = (screenWidth - StringClient.fontRenderer.getWidth(text)) - ICON_SIZE - ICON_SIZE / 2 - PADDING;
		float y = (screenHeight) - ICON_SIZE - PADDING;

		context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO_TEXTURE, (int) (x), (int) y, 0f, 0f,
				ICON_SIZE, ICON_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE, LOGO_TEXTURE_SIZE);

		StringClient.fontRenderer.drawString(context, text, x + ICON_SIZE + 4, y + ICON_SIZE / 2 -  StringClient.fontRenderer.getHeight(text) / 2, -1);
	}
}
