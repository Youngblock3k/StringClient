package me.stringclient.screen.modulegui;

import me.stringclient.StringClient;
import me.stringclient.module.Module;
import me.stringclient.screen.elements.ModulePanel;
import me.stringclient.screen.elements.SettingsButton;
import me.stringclient.screen.elements.ThemeCheckbox;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;

public class ModuleGUI extends Screen {
    public int menuWidth = 160;
    public int menuHeight = 100;
    public ArrayList<ModulePanel> modulePanels = new ArrayList<>();

    private static final int PANEL_WIDTH = 60;
    private static final int PANEL_HEIGHT = 90;
    private static final int COLUMNS = 3;
    private static final int PADDING = 6;

    public ModuleGUI() {
        super(Text.of("Module GUI"));
    }

    @Override
    protected void init() {
        this.addDrawableChild(new ThemeCheckbox(this.width / 2 - this.menuWidth + 5, (int) (this.height / 2 - this.menuHeight + StringClient.fontRenderer.getHeight("S") / 2), 20));
        this.addDrawableChild(new SettingsButton((int) (this.width / 2 + this.menuWidth - StringClient.icons.getWidth(SettingsButton.cog) - 5), (int) (this.height / 2 - this.menuHeight + StringClient.fontRenderer.getHeight("S") / 2)));
        modulePanels.clear();

        int xIndex = 0;
        int yIndex = 0;
        int totalModules = StringClient.moduleManager.mods.size();
        int rows = (int) Math.ceil((double) totalModules / COLUMNS);

        int gridWidth = COLUMNS * (PANEL_WIDTH + PADDING) - PADDING;
        int gridHeight = rows * (PANEL_HEIGHT + PADDING) - PADDING;

        int gridStartX = (int) (this.width / 2 - gridWidth / 2);
        int gridStartY = (int) (this.height / 2 - menuHeight + StringClient.fontRenderer.getHeight("S") * 2);

        for(Module m : StringClient.moduleManager.mods) {
            int panelX = gridStartX + xIndex * (PANEL_WIDTH + PADDING);
            int panelY = gridStartY + yIndex * (PANEL_HEIGHT + PADDING);

            modulePanels.add(new ModulePanel(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, m));

            xIndex++;
            if(xIndex >= COLUMNS) {
                yIndex++;
                xIndex = 0;
            }
        }

        super.init();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        context.fill(centerX- menuWidth , centerY - menuHeight, centerX + menuWidth, centerY + menuHeight, StringClient.themeManager.selectedTheme.panelColor().getRGB());

        StringClient.fontRenderer.drawString(context, "STRING CLIENT", centerX - StringClient.fontRenderer.getWidth("STRING CLIENT") / 2, centerY - menuHeight + StringClient.fontRenderer.getHeight("STRING CLIENT") / 2, StringClient.themeManager.selectedTheme.textColor().getRGB());

        int x = centerX - menuWidth;
        int y = (int) (centerY - menuHeight + StringClient.fontRenderer.getHeight("S") * 2);
        context.enableScissor(x, y, centerX + menuWidth, centerY + menuHeight);

        for(ModulePanel panel : modulePanels) {
            panel.render(context, mouseX, mouseY, deltaTicks );
        }

        context.disableScissor();

        super.render(context, mouseX, mouseY, deltaTicks);
    }


    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        //super.renderBackground(context, mouseX, mouseY, deltaTicks);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {

        for(ModulePanel panel : modulePanels) {
            panel.mouseClicked(click, doubled);
        }
        return super.mouseClicked(click, doubled);
    }
}
