package me.stringclient.screen.elements;

import me.stringclient.StringClient;
import me.stringclient.util.RenderUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.datafixer.fix.StriderGravityFix;

public class Button extends ButtonWidget {
    public static final double ANIMATION_SPEED = 15;
    ButtonWidget.PressAction pressAction;
    private float animationHeight = 0;
    public Button(int x, int y, int width, int height, net.minecraft.text.Text message, ButtonWidget.PressAction action, NarrationSupplier supplier) {
        super(x, y, width, height, message, action, supplier);
        this.pressAction = action;
    }


    @Override
    public void onPress(AbstractInput input) {
        this.pressAction.onPress(this);
    }

    @Override
    public void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), StringClient.themeManager.selectedTheme.buttonColor().getRGB());
        context.enableScissor(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight());
        context.fill(this.getX(), this.getY() + getHeight(), this.getX() + this.getWidth(), (int) (this.getY() + this.getHeight() - animationHeight), StringClient.themeManager.selectedTheme.hoveredColor().getRGB());
        context.disableScissor();
        if(isHovered(mouseX, mouseY, this.getX(), this.getY(), this.getWidth(), this.getHeight())) {
            RenderUtils.outline(context, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 1, StringClient.themeManager.selectedTheme.buttonColor().brighter().getRGB());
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
        }

        context.drawText(MinecraftClient.getInstance().textRenderer, this.getMessage(), this.getX() + this.getWidth() / 2 - MinecraftClient.getInstance().textRenderer.getWidth(this.getMessage()) / 2, this.getY() + this.getHeight() / 2 - MinecraftClient.getInstance().textRenderer.fontHeight / 2, StringClient.themeManager.selectedTheme.textColor().getRGB(), false);
    }



    @Override
    public void appendClickableNarrations(NarrationMessageBuilder builder) {

    }

    public static boolean isHovered(double mouseX, double mouseY, double x, double y, double width, double height) {
        return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
    }
}
