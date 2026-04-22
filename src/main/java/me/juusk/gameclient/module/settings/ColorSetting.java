package me.juusk.gameclient.module.settings;


import me.juusk.hedgehogclient.utils.ColorUtils;

import java.awt.*;

public class ColorSetting extends Setting {


    private Color value;
    public boolean rainbow = false;


    public ColorSetting(String name, Color value) {
        super(name);
        this.value = value;

    }



    public Color getValue() {
        if(rainbow) {
            return ColorUtils.rainbow();
        }
        return value;
    }

    public Color getValueWithoutRainbow() {
        return value;
    }


    public void setValue(Color value) {
        this.value = value;
    }
    public void setRainbow(boolean rainbow) {
        this.rainbow = rainbow;
    }

}
