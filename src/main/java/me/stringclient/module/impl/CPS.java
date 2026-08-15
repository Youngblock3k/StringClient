package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class CPS extends HudModule {
    public CPS() {
        super("CPS", "Displays CPS");
    }

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if(mc.options.attackKey.wasPressed()) {

        }
        super.render(context, tickCounter);
    }
}
