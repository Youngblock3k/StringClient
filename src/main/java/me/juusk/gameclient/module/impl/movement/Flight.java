package me.juusk.gameclient.module.impl.movement;

import me.juusk.gameclient.module.Category;
import me.juusk.gameclient.module.Module;
import me.juusk.gameclient.util.Utils;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class Flight extends Module {
    public Flight() {
        super("Flight", GLFW.GLFW_KEY_UNKNOWN, Category.MOVEMENT);
    }

    @Override
    public void onEnable() {
        if(!Utils.canUpdate()) return;
        MinecraftClient.getInstance().player.getAbilities().allowFlying = true;
        MinecraftClient.getInstance().player.getAbilities().flying = true;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        if(!Utils.canUpdate()) return;
        MinecraftClient.getInstance().player.getAbilities().allowFlying = false;
        MinecraftClient.getInstance().player.getAbilities().flying = false;
        super.onDisable();
    }
}
