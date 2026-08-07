package me.stringclient.module.impl;

import me.stringclient.module.Module;
import net.minecraft.client.input.KeyInput;

public class ToggleSprint extends Module {
    public ToggleSprint() {
        super("Toggle Sprint", "Toggles sprint");
    }
    boolean sprinting = false;

    @Override
    public void onTick() {
        if(sprinting) {
            mc.options.sprintKey.setPressed(true);
        }
        super.onTick();
    }

    @Override
    public void onKey(int key, int scancode, int modifiers) {
        if(mc.options.sprintKey.matchesKey(new KeyInput(key, scancode, modifiers))) {
            sprinting = !sprinting;
        }
        super.onKey(key, scancode, modifiers);
    }
}
