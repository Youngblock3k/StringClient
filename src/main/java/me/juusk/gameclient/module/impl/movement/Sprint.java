package me.juusk.gameclient.module.impl.movement;

import me.juusk.gameclient.module.Category;
import me.juusk.gameclient.module.Module;
import me.juusk.gameclient.util.Utils;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class Sprint extends Module {
    public Sprint() {
        super("Sprint", GLFW.GLFW_KEY_UNKNOWN, Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if(!Utils.canUpdate()) return;

        MinecraftClient.getInstance().options.sprintKey.setPressed(true);
        super.onTick();
    }
}
