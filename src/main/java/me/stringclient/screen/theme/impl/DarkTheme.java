package me.stringclient.screen.theme.impl;

import me.stringclient.screen.theme.Theme;

import java.awt.*;

public class DarkTheme implements Theme {
    @Override
    public Color textColor() {
        return new Color(255, 255, 255);
    }

    @Override
    public Color panelColor() {
        return new Color(15, 15, 15);
    }

    @Override
    public Color modulePanelColor() {
        return new Color(20, 20, 20);
    }

    @Override
    public Color topbarColor() {
        return new Color(25, 25, 25);
    }

    @Override
    public Color buttonColor() {
        return new Color(25, 25, 25);
    }

    @Override
    public Color hoveredColor() {
        return new Color(0, 120, 255);
    }
}
