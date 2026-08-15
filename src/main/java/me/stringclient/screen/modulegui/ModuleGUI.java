package me.stringclient.screen.modulegui;

import me.stringclient.StringClient;
import me.stringclient.screen.elements.SettingsButton;
import me.stringclient.screen.elements.ThemeCheckbox;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModuleGUI extends Screen {
    public int menuWidth = 100;
    public int menuHeight = 140;



    public ModuleGUI() {
        super(Text.of("ModuleGUI"));
    }

    @Override
    protected void init() {
        this.addDrawableChild(new ThemeCheckbox(this.width / 2 - this.menuWidth + 5, (int) (this.height / 2 - this.menuHeight + StringClient.fontRenderer.getHeight("S") / 2), 20));
        this.addDrawableChild(new SettingsButton((int) (this.width / 2 + this.menuWidth - StringClient.icons.getWidth(SettingsButton.cog) - 5), (int) (this.height / 2 - this.menuHeight + StringClient.fontRenderer.getHeight("S") / 2)));
        super.init();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        context.fill(centerX- menuWidth , centerY - menuHeight, centerX + menuWidth, centerY + menuHeight, StringClient.themeManager.selectedTheme.panelColor().getRGB());

        StringClient.fontRenderer.drawString(context, "STRING CLIENT", centerX - StringClient.fontRenderer.getWidth("STRING CLIENT") / 2, centerY - menuHeight + StringClient.fontRenderer.getHeight("STRING CLIENT") / 2, StringClient.themeManager.selectedTheme.textColor().getRGB());

        super.render(context, mouseX, mouseY, deltaTicks);
    }

}
