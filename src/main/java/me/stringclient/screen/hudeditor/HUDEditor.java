package me.stringclient.screen.hudeditor;

import me.stringclient.StringClient;
import me.stringclient.module.HudModule;
import me.stringclient.module.Module;
import me.stringclient.screen.elements.Button;
import me.stringclient.screen.modulegui.ModuleGUI;
import me.stringclient.util.Utils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.awt.*;
import java.util.function.Supplier;

public class HUDEditor extends Screen {
    public Button modButton;
    public double offsetX = 0;
    public double offsetY = 0;

    HudModule selected;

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

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        for(Module m : StringClient.moduleManager.mods) {
            if(m.enabled) {
                if (m instanceof HudModule h) {
                    if (Utils.isHovered(mouseX, mouseY, h.getX(), h.getY(), h.getWidth(), h.getHeight())) {
                        context.fill(h.getX(), h.getY(), h.getX() + h.getWidth(), h.getY() + h.getHeight(), new Color(255, 255, 255, 80).getRGB());
                    }
                }
            }
        }
        if(selected != null) {
            selected.x = (int) (mouseX - offsetX);
            selected.y = (int) (mouseY - offsetY);
        }
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for(Module m : StringClient.moduleManager.mods) {
            if(m.enabled) {
                if (m instanceof HudModule h) {
                    if (Utils.isHovered(click.x(), click.y(), h.getX(), h.getY(), h.getWidth(), h.getHeight())) {
                        this.selected = h;
                        this.offsetX = click.x() - h.getX();
                        this.offsetY = click.y() - h.getY();
                    }
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        //super.renderBackground(context, mouseX, mouseY, deltaTicks);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.selected = null;
        return super.mouseReleased(click);
    }
}
