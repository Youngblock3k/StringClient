package me.stringclient.util;

import net.minecraft.client.gl.RenderPipelines;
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



    public static void drawRoundedRect(DrawContext context,
                                       float x, float y,
                                       float width, float height,
                                       float radius,
                                       int color) {

        final float SCALE = 8.0f;

        var matrices = context.getMatrices();
        matrices.pushMatrix();

        matrices.scale(1.0f / SCALE, 1.0f / SCALE);

        drawRoundedRectScaled(
                context,
                x * SCALE,
                y * SCALE,
                width * SCALE,
                height * SCALE,
                radius * SCALE,
                color
        );

        matrices.popMatrix();
    }

    private static void drawRoundedRectScaled(DrawContext context,
                                              float x, float y,
                                              float width, float height,
                                              float radius,
                                              int color) {

        float clampedRadius = Math.min(radius, Math.min(width, height) / 2f);

        int ix = (int) x;
        int iy = (int) y;
        int iw = (int) (x + width);
        int ih = (int) (y + height);
        int cx0 = (int) (x + clampedRadius);
        int cy0 = (int) (y + clampedRadius);
        int cx1 = (int) (x + width - clampedRadius);
        int cy1 = (int) (y + height - clampedRadius);

        context.fill(RenderPipelines.GUI, cx0, iy, cx1, cy0, color);
        context.fill(RenderPipelines.GUI, ix, cy0, cx0, cy1, color);
        context.fill(RenderPipelines.GUI, cx0, cy0, cx1, cy1, color);
        context.fill(RenderPipelines.GUI, cx1, cy0, iw, cy1, color);
        context.fill(RenderPipelines.GUI, cx0, cy1, cx1, ih, color);

        float rSq = clampedRadius * clampedRadius;

        // Top-left
        for (int py = iy; py < cy0; py++) {
            float dy = py + 0.5f - (y + clampedRadius);
            float dx = (float) Math.sqrt(Math.max(0, rSq - dy * dy));
            int xs = (int) (x + clampedRadius - dx + 0.5f);
            context.fill(RenderPipelines.GUI, xs, py, cx0, py + 1, color);
        }

        // Top-right
        for (int py = iy; py < cy0; py++) {
            float dy = py + 0.5f - (y + clampedRadius);
            float dx = (float) Math.sqrt(Math.max(0, rSq - dy * dy));
            int xe = (int) (x + width - clampedRadius + dx + 0.5f);
            context.fill(RenderPipelines.GUI, cx1, py, xe, py + 1, color);
        }

        // Bottom-left
        for (int py = cy1; py < ih; py++) {
            float dy = (y + height - clampedRadius) - (py + 0.5f);
            float dx = (float) Math.sqrt(Math.max(0, rSq - dy * dy));
            int xs = (int) (x + clampedRadius - dx + 0.5f);
            context.fill(RenderPipelines.GUI, xs, py, cx0, py + 1, color);
        }

        // Bottom-right
        for (int py = cy1; py < ih; py++) {
            float dy = (y + height - clampedRadius) - (py + 0.5f);
            float dx = (float) Math.sqrt(Math.max(0, rSq - dy * dy));
            int xe = (int) (x + width - clampedRadius + dx + 0.5f);
            context.fill(RenderPipelines.GUI, cx1, py, xe, py + 1, color);
        }
    }
}
