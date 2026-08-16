package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;

public class CPS extends HudModule {
    public CPS() {
        super("CPS", "Displays CPS.");
        icon = "\uE28E";
    }
    private ArrayList<Long> clicks = new ArrayList<>();
    private ArrayList<Long> rightClicks = new ArrayList<>();
    private boolean wasPressed = false;
    private boolean wasPressed2 = false;
    String string = "";

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if(mc.options.attackKey.isPressed()) {
            if(!wasPressed) {
                this.clicks.add(System.currentTimeMillis());
                wasPressed = true;
            }
        } else {
            wasPressed = false;
        }

        if(mc.options.useKey.isPressed()) {
            if(!wasPressed2) {
                this.rightClicks.add(System.currentTimeMillis());
                wasPressed2 = true;
            }
        } else {
            wasPressed2 = false;
        }

        clicks.removeIf(l -> (l + 1000) < System.currentTimeMillis());
        rightClicks.removeIf(l -> (l + 1000) < System.currentTimeMillis());
        string = clicks.size() + " | " + rightClicks.size() + " CPS";
        context.drawTextWithShadow(mc.textRenderer, string, this.getX(), this.getY(), -1);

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
