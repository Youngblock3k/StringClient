package me.stringclient.screen.modulegui;

import me.stringclient.module.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModuleSettingsGUI extends Screen {
    Module module;
    public ModuleSettingsGUI(Module module) {
        super(Text.of("Module Settings"));
        this.module = module;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        //super.renderBackground(context, mouseX, mouseY, deltaTicks);
    }
}
