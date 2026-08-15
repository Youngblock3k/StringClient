package me.stringclient.screen.elements;

import me.stringclient.StringClient;
import me.stringclient.screen.settings.SettingsScreen;
import me.stringclient.screen.theme.impl.DarkTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.util.math.MathHelper;

import java.awt.*;
import java.util.function.Supplier;

public class SettingsButton extends ButtonWidget {
    public static String cog = "\uE154";

    public SettingsButton(int x, int y) {
        super(x, y, 0, 0, net.minecraft.text.Text.of(""), new PressAction() {
            @Override
            public void onPress(ButtonWidget button) {
                MinecraftClient.getInstance().setScreen(new SettingsScreen());
            }
        }, new NarrationSupplier() {
            @Override
            public MutableText createNarrationMessage(Supplier<MutableText> textSupplier) {
                return textSupplier.get();
            }
        });
    }

    float alpha = 0;

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if(this.isHovered()) {
            alpha = MathHelper.lerp(deltaTicks, alpha, 60);
        } else {
            alpha = MathHelper.lerp(deltaTicks, alpha, 0);
        }
        Color color = StringClient.themeManager.selectedTheme.textColor();
        if(StringClient.themeManager.selectedTheme instanceof DarkTheme) {
            StringClient.icons.drawString(context, cog, this.getX(), this.getY(), new Color((int) (color.getRed() - alpha), (int) (color.getGreen() - alpha), (int) (color.getBlue() - alpha)).getRGB());
        } else {
            StringClient.icons.drawString(context, cog, this.getX(), this.getY(), new Color((int) (color.getRed() + alpha), (int) (color.getGreen() + alpha), (int) (color.getBlue() + alpha)).getRGB());
        }
    }

    @Override
    public int getWidth() {
        return (int) StringClient.icons.getWidth(cog);
    }

    @Override
    public int getHeight() {
        return (int) StringClient.icons.getHeight(cog);
    }
}
