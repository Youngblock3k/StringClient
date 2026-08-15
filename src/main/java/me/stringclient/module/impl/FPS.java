package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import me.stringclient.module.Module;
import me.stringclient.util.Utils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class FPS extends HudModule {
    public FPS() {
        super("FPS", "Displays FPS");
    }

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if(Utils.canUpdate()) {
            context.drawTextWithShadow(mc.textRenderer, String.valueOf(mc.getCurrentFps()) + " FPS", this.getX(), this.getY(), -1);
        }
        super.render(context, tickCounter);
    }
}
