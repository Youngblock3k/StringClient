package me.stringclient.screen.elements;

import io.netty.util.internal.MathUtil;
import me.stringclient.StringClient;
import me.stringclient.screen.theme.impl.DarkTheme;
import me.stringclient.screen.theme.impl.LightTheme;
import me.stringclient.util.RenderUtils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.function.Supplier;

public class ThemeCheckbox extends ButtonWidget {
    String moon = "\uE11E";
    String sun = "\uE178";
    String icon = "\uE11E";

    public static final double ANIMATION_SPEED = 15;

    public ThemeCheckbox(int x, int y, int width) {
        super(x, y, width, 0, net.minecraft.text.Text.of(""), new PressAction() {
            @Override
            public void onPress(ButtonWidget button) {
                StringClient.themeManager.toggle();
            }
        }, new NarrationSupplier() {
            @Override
            public MutableText createNarrationMessage(Supplier<MutableText> textSupplier) {
                return textSupplier.get();
            }
        });
    }
    float animationHeight = 0;
    float offset = 0;
    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), (int) (this.getWidth()), (int) (this.getHeight()), 5, StringClient.themeManager.selectedTheme.buttonColor().getRGB());
/*
        context.getMatrices().pushMatrix();
        int bottom = this.getY() + this.getHeight();
        int top = bottom - (int) animationHeight;
        context.enableScissor(this.getX(), top, this.getX() + this.getWidth(), bottom);
        RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), (int) (this.getWidth()), (int) (this.getHeight()), 5, StringClient.themeManager.selectedTheme.hoveredColor().getRGB());
        context.disableScissor();
        context.getMatrices().popMatrix();

        if(isHovered()) {
            if(animationHeight < this.getHeight()) {
                animationHeight += deltaTicks * ANIMATION_SPEED;
            } else {
                animationHeight = this.getHeight();
            }
        } else {
            if(animationHeight > 0) {
                animationHeight -= deltaTicks * ANIMATION_SPEED;
            } else {
                animationHeight = 0;
            }
        }*/

        icon = (StringClient.themeManager.selectedTheme instanceof DarkTheme) ? moon : sun;
        float target = StringClient.themeManager.selectedTheme instanceof LightTheme
                ? getWidth() - StringClient.icons.getWidth(icon)
                : 0;

        offset = MathHelper.lerp(deltaTicks, offset, target);

        StringClient.icons.drawString(context, icon, this.getX() + offset, this.getY(), StringClient.themeManager.selectedTheme.textColor().getRGB());


    }


    @Override
    public int getHeight() {
        return (int) StringClient.icons.getHeight(icon);
    }
}
