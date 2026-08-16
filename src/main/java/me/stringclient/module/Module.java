package me.stringclient.module;

import net.minecraft.client.MinecraftClient;

public class Module {
    public String name;
    public String description;
    public boolean enabled;
    public String icon;

    protected MinecraftClient mc = MinecraftClient.getInstance();


    public Module(String name, String description) {
        this.name = name;
        this.description = description;
        this.enabled = false;
    }

    public void onTick() {

    }

    public void onKey(int key, int scancode, int modifiers) {

    }

    public void onKeyUp(int key, int scancode, int modifiers) {

    }

    public void toggle() {
        this.enabled = !enabled;
    }
}
