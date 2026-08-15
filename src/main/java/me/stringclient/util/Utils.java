package me.stringclient.util;

import net.minecraft.client.MinecraftClient;

public class Utils {
    public static boolean canUpdate() {
        return MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().world != null;
    }

    public static boolean isHovered(double mouseX, double mouseY, double x, double y, double width, double height) {
        return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
    }
}
