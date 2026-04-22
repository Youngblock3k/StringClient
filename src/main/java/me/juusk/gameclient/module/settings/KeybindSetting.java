package me.juusk.gameclient.module.settings;

import me.juusk.hedgehogclient.utils.KeyboardUtils;

public class KeybindSetting extends Setting{
    private int key;

    public KeybindSetting(String name, int defaultKey) {
        super(name);
        this.key = defaultKey;
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    public String getStringKey() {
        return KeyboardUtils.getKeyName(key);
    }
}
