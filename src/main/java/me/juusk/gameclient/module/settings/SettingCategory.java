package me.juusk.gameclient.module.settings;

import java.util.ArrayList;
import java.util.Arrays;

public class SettingCategory {
    public String name;
    public ArrayList<Setting> settings = new ArrayList<>();

    public SettingCategory(String name) {
        this.name = name;
    }

    public void addSettings(Setting... settings) {
        this.settings.addAll(Arrays.asList(settings));
    }
}
