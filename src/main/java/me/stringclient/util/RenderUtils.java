package me.stringclient.util;

import net.minecraft.client.gui.DrawContext;

public class RenderUtils {

    public static void outline(DrawContext context, int x, int y, int width, int height, int thickness, int color) {
        int right = x + width;
        int bottom = y + height;

        // Top
        context.fill(x - thickness, y, right + thickness, y - thickness, color);

        // Bottom
        context.fill(x - thickness, bottom + thickness, right + thickness, bottom, color);

        // Left
        context.fill(x, y, x - thickness, bottom, color);

        // Right
        context.fill(right + thickness, y, right, bottom, color);
    }
}
