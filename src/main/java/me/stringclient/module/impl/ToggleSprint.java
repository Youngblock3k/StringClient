package me.stringclient.module.impl;

import me.stringclient.module.HudModule;
import me.stringclient.module.Module;
import me.stringclient.util.Utils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.RenderTickCounter;

public class ToggleSprint extends HudModule {
    public ToggleSprint() {
        super("Toggle Sprint", "Toggles sprint.");
        icon = "\uE6DB";
    }
    boolean sprinting = false;
    boolean keyDown = false;
    String string = "";

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if(Utils.canUpdate()) {
            if(keyDown) {
                string = "Sprinting (Key Held)";
            } else if(sprinting) {
                string = "Sprinting (Toggled)";
            } else if(mc.player.isSprinting()) {
                string = "Sprinting (Vanilla)";
            } else {
                string = "";
            }
        }
        context.drawTextWithShadow(mc.textRenderer, string, this.getX(), this.getY(), -1);
        super.render(context, tickCounter);
    }

    @Override
    public void onTick() {
        if(Utils.canUpdate()) {
            if (sprinting) {
                mc.options.sprintKey.setPressed(true);
            }
        }
        super.onTick();
    }

    @Override
    public void onKey(int key, int scancode, int modifiers) {
        if(mc.options.sprintKey.matchesKey(new KeyInput(key, scancode, modifiers))) {
            sprinting = !sprinting;
            keyDown = true;
        }
        super.onKey(key, scancode, modifiers);
    }

    @Override
    public void onKeyUp(int key, int scancode, int modifiers) {
        if(mc.options.sprintKey.matchesKey(new KeyInput(key, scancode, modifiers))) {
            keyDown = false;
        }
        super.onKeyUp(key, scancode, modifiers);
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
