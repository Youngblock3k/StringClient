package me.stringclient.screen.theme.impl;

import me.stringclient.screen.theme.Theme;

import java.awt.*;

public class LightTheme implements Theme {
    @Override
    public Color textColor() {
        return new Color(0, 0, 0);
    }

    @Override
    public Color panelColor() {
        return new Color(220, 220, 220);
    }

    @Override
    public Color sidebarColor() {
        return null;
    }
    @Override
    public Color topbarColor() {
        return null;
    }
}
