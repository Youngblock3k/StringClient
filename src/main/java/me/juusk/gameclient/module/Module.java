package me.juusk.gameclient.module;

import me.juusk.gameclient.module.settings.Setting;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public String name;
    private boolean enabled;
    public int key;
    public String description;
    public Category category;

    public List<Setting> settings = new ArrayList<>();

    public Module(String name, int key, Category category, String description) {
        this.name = name;
        this.key = key;
        this.description = description;
        this.category = category;

        this.enabled = false;
    }

    public Module(String name, int key, Category category) {
        this.name = name;
        this.key = key;
        this.description = "category." + name.toLowerCase();
        this.category = category;

        this.enabled = false;
    }

    public void toggle() {
        this.enabled = !enabled;
        if(enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }


    public void onDisable() {

    }

    public void onEnable() {

    }

    public void onTick() {

    }


}
