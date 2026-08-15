package me.stringclient.util;

import net.minecraft.client.MinecraftClient;

public class Utils {
    public static boolean canUpdate() {
        return MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().world != null;
    }
}
