package me.stringclient.module;

import me.stringclient.module.impl.CPS;
import me.stringclient.module.impl.FPS;
import me.stringclient.module.impl.Keystrokes;
import me.stringclient.module.impl.ToggleSprint;

import java.util.ArrayList;

public class ModuleManager {
    public static ArrayList<Module> mods  = new ArrayList<>();

    public ModuleManager() {
        mods.add(new ToggleSprint());
        mods.add(new FPS());
        mods.add(new CPS());
        mods.add(new Keystrokes());
    }


    public <T extends Module> T get(Class<T> clazz) {
        for (Module m : mods) {
            if (m.getClass() == clazz) {
                return clazz.cast(m);
            }
        }
        return null;
    }




    public void onTick() {
        for(Module m : mods) {
            if(m.enabled) {
                m.onTick();
            }
        }
    }

    public void onKey(int key, int scancode, int modifiers) {
        for(Module m : mods) {
            if(m.enabled) {
                m.onKey(key, scancode, modifiers);
            }
        }
    }

    public void onKeyUp(int key, int scancode, int modifiers) {
        for(Module m : mods) {
            if(m.enabled) {
                m.onKeyUp(key, scancode, modifiers);
            }
        }
    }
}
