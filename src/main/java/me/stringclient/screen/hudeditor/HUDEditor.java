package me.stringclient.screen.hudeditor;

import me.stringclient.screen.elements.Button;
import me.stringclient.screen.modulegui.ModuleGUI;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.function.Supplier;

public class HUDEditor extends Screen {
    public Button modButton;
    public HUDEditor() {
        super(Text.of("HUD Editor"));

    }

    @Override
    protected void init() {
        int modWidth = 80;
        int modHeight = 20;
        this.modButton = this.addDrawableChild(new Button(this.width / 2 - modWidth / 2, this.height / 2 - modHeight / 2, modWidth, modHeight, Text.of("MODS"), new ButtonWidget.PressAction() {
            @Override
            public void onPress(ButtonWidget button) {
                MinecraftClient.getInstance().setScreen(new ModuleGUI());
            }
        }, new ButtonWidget.NarrationSupplier() {
            @Override
            public MutableText createNarrationMessage(Supplier<MutableText> textSupplier) {
                return textSupplier.get();
            }
        }));
        super.init();
    }

}
