package me.stringclient.screen.modulegui;

import me.stringclient.module.Module;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModuleSettingsGUI extends Screen {
    Module module;
    public ModuleSettingsGUI(Module module) {
        super(Text.of("Module Settings"));
        this.module = module;
    }
}
