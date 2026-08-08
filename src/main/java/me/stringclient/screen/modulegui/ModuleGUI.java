package me.stringclient.screen.modulegui;

import me.stringclient.StringClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModuleGUI extends Screen {
    public int menuWidth = 200;
    public int sidebarWidth = 90;

    public int topbarHeight = 30;

    public int menuHeight = 120;
    public ModuleGUI() {
        super(Text.of("ModuleGUI"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        context.fill(centerX- menuWidth, centerY - menuHeight, centerX + menuWidth, centerY + menuHeight, StringClient.themeManager.selectedTheme.panelColor().getRGB());

        context.fill(centerX-menuWidth, centerY - menuHeight, centerX - menuWidth + sidebarWidth, centerY + menuHeight, StringClient.themeManager.selectedTheme.sidebarColor().getRGB());

        context.fill(centerX-menuWidth, centerY - menuHeight, centerX + menuWidth, centerY - menuHeight + topbarHeight, StringClient.themeManager.selectedTheme.topbarColor().getRGB());

        context.drawText(MinecraftClient.getInstance().textRenderer, "String Client", centerX- menuWidth + 5, centerY - menuHeight + topbarHeight / 2 - MinecraftClient.getInstance().textRenderer.fontHeight / 2, StringClient.themeManager.selectedTheme.textColor().getRGB(), false);

        super.render(context, mouseX, mouseY, deltaTicks);
    }

}
