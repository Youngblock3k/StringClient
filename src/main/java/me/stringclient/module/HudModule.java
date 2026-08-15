package me.stringclient.module;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class HudModule extends Module {
    public int x = 0;
    public int y = 0;
    public int width = 50;
    public int height = 10;

    public HudModule(String name, String description) {
        super(name, description);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void render(DrawContext context, RenderTickCounter tickCounter) {}
}
