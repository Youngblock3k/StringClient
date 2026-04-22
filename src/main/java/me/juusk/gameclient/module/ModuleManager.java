package me.juusk.gameclient.module;

import me.juusk.gameclient.module.impl.movement.Flight;
import me.juusk.gameclient.module.impl.movement.Sprint;

import java.util.ArrayList;

public class ModuleManager {

    public ArrayList<Module> modules = new ArrayList<>();

    public ModuleManager() {
        addMods();
    }

    public void addMods() {
        //COMBAT

        //MOVEMENT
        addMod(new Flight());
        addMod(new Sprint());

        //RENDER

        //MISC

    }

    public void addMod(Module m) {
        modules.add(m);
    }
}
