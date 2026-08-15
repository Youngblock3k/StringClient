package me.stringclient.screen.theme.impl;

import me.stringclient.screen.theme.Theme;

import java.awt.*;

public class LightTheme implements Theme {
    @Override
    public Color textColor() {
        return new Color(30, 30, 30);
    }

    @Override
    public Color panelColor() {
        return new Color(220, 220, 220);
    }

    @Override
    public Color modulePanelColor() {
        return new Color(230, 230, 230);
    }

    @Override
    public Color topbarColor() {
        return new Color(240, 240, 240);
    }

    @Override
    public Color buttonColor() {
        return new Color(245, 245, 245);
    }

    @Override
    public Color hoveredColor() {
        return new Color(0, 120, 255);
    }
}
