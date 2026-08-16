package me.stringclient.screen.elements;

import me.stringclient.StringClient;
import me.stringclient.module.Module;
import me.stringclient.screen.modulegui.ModuleSettingsGUI;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.awt.*;
import java.util.function.Supplier;

public class ModulePanel implements Drawable, Element {

    private int x;
    private int y;
    private int width;
    private int height;
    private Module module;

    private Button enableButton;
    private Button settingsButton;

    private static final int BUTTON_HEIGHT = 15;
    private static final int ICON_SIZE = 24;

    public ModulePanel(int x, int y, int width, int height, Module module) {

        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.module = module;

        // Initialize buttons
        int enableButtonX = x;
        int enableButtonY = y + height - BUTTON_HEIGHT * 2 - 1;
        this.enableButton = new Button(enableButtonX, enableButtonY, width, BUTTON_HEIGHT, Text.of(module.enabled ? "ON" : "OFF"), button -> module.toggle(), new ButtonWidget.NarrationSupplier() {
            @Override
            public MutableText createNarrationMessage(Supplier<MutableText> textSupplier) {
                return textSupplier.get();
            }
        });

        int settingsButtonX = x;
        int settingsButtonY = y + height - BUTTON_HEIGHT;
        this.settingsButton = new Button(settingsButtonX, settingsButtonY, width, BUTTON_HEIGHT, Text.of("SETTINGS"), button -> MinecraftClient.getInstance().setScreen(new ModuleSettingsGUI(module)), new ButtonWidget.NarrationSupplier() {
            @Override
            public MutableText createNarrationMessage(Supplier<MutableText> textSupplier) {
                return textSupplier.get();
            }
        });

    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(x, y, x + width, y + height, StringClient.themeManager.selectedTheme.modulePanelColor().getRGB());
        float availableHeight = (this.height - BUTTON_HEIGHT * 2 - StringClient.fontRenderer.getHeight(module.name) - 4);

        float iconX = this.x + (float) this.width / 2 - StringClient.iconsBig.getWidth(module.icon) / 2;
        float iconY = this.y + availableHeight / 2 - StringClient.iconsBig.getHeight(module.icon) / 2;

        context.getMatrices().pushMatrix();
        StringClient.iconsBig.drawString(context, module.icon, (int)iconX, (int)iconY, StringClient.themeManager.selectedTheme.textColor().getRGB());
        context.getMatrices().popMatrix();

        StringClient.fontRenderer.drawString(context, module.name, this.x + (float) this.width / 2 - StringClient.fontRenderer.getWidth(module.name) / 2, this.y + this.height - BUTTON_HEIGHT * 2 - StringClient.fontRenderer.getHeight(module.name) - 4, StringClient.themeManager.selectedTheme.textColor().getRGB());

        enableButton.setMessage(Text.of(module.enabled ? "ON" : "OFF"));

        enableButton.drawIcon(context, mouseX, mouseY, deltaTicks);
        settingsButton.drawIcon(context, mouseX, mouseY, deltaTicks);

    }


    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (enableButton.mouseClicked(click, doubled)) {
            return true;
        }
        if (settingsButton.mouseClicked(click, doubled)) {
            return true;
        }
        return false;

    }

    @Override
    public void setFocused(boolean focused) {

    }

    @Override
    public boolean isFocused() {
        return false;
    }


}
