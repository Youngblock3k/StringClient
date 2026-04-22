package me.juusk.gameclient.util;

import java.awt.*;

public class ColorUtils {

    public static Color rainbow() {
        float hue = (System.currentTimeMillis() % 10000L / 10000F);
        return new Color(Color.HSBtoRGB(hue, 1, 1));
    }
}
