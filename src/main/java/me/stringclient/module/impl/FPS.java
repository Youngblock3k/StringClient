package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import me.stringclient.module.Module;
import me.stringclient.util.Utils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class FPS extends HudModule {
    public FPS() {
        super("FPS", "Displays FPS.");
        icon = "\uE66A";
    }
    String string = "";

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if(Utils.canUpdate()) {
            string = String.valueOf(mc.getCurrentFps()) + " FPS";
            context.drawTextWithShadow(mc.textRenderer, string, this.getX(), this.getY(), -1);
        }
        super.render(context, tickCounter);
    }

    @Override
    public int getWidth() {
        return mc.textRenderer.getWidth(string);
    }

    @Override
    public int getHeight() {
        return 9;
    }
}
