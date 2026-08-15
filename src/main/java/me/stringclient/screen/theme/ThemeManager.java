package me.stringclient.screen.theme;

import me.stringclient.screen.theme.impl.DarkTheme;
import me.stringclient.screen.theme.impl.LightTheme;

import java.util.ArrayList;

public class ThemeManager {
    public ArrayList<Theme> themes = new ArrayList<>();
    public Theme selectedTheme = new DarkTheme();

    public ThemeManager() {
        themes.add(new DarkTheme());
        themes.add(new LightTheme());


    }

    public void toggle() {
        if(selectedTheme instanceof DarkTheme) {
            selectedTheme = new LightTheme();
        } else {
            selectedTheme = new DarkTheme();
        }
    }
}
