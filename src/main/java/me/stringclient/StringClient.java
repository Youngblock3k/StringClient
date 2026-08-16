package me.stringclient;

import me.stringclient.module.HudModule;
import me.stringclient.module.Module;
import me.stringclient.module.ModuleManager;
import me.stringclient.screen.hudeditor.HUDEditor;
import me.stringclient.screen.modulegui.ModuleGUI;
import me.stringclient.screen.theme.ThemeManager;
import me.stringclient.util.Watermark;
import me.stringclient.util.font.FontRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.io.IOException;
import java.util.Objects;

public class StringClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("StringClient");

	private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("stringclient", "keycategory"));

	public KeyBinding openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
       "Open GUI",
	   InputUtil.Type.KEYSYM,
	   GLFW.GLFW_KEY_RIGHT_SHIFT,
	   CATEGORY
	));

	public static ModuleManager moduleManager;
	public static ThemeManager themeManager;

	public static FontRenderer fontRenderer;
	public static FontRenderer icons;
	public static FontRenderer iconsBig;

	@Override
	public void onInitializeClient() {

        try {
			fontRenderer = new FontRenderer(Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(this.getClass().getClassLoader().getResourceAsStream("assets/stringclient/font/roboto.ttf"))), 9);
			icons = new FontRenderer(Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(this.getClass().getClassLoader().getResourceAsStream("assets/stringclient/font/lucide.ttf"))), 8);
			iconsBig = new FontRenderer(Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(this.getClass().getClassLoader().getResourceAsStream("assets/stringclient/font/lucide.ttf"))), 16);
        } catch (FontFormatException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        themeManager = new ThemeManager();
		moduleManager = new ModuleManager();

		ClientTickEvents.START_CLIENT_TICK.register((client) -> {
			moduleManager.onTick();
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::handleOverlayToggleKey);

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof InventoryScreen) && !(screen instanceof GameMenuScreen)) return;
			ScreenEvents.afterRender(screen).register((s, drawContext, mouseX, mouseY, tickDelta) ->
				Watermark.render(drawContext, scaledWidth, scaledHeight));
		});

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.of("stringclient", "before_chat"), ((drawContext, renderTickCounter) -> {
			for(Module m : moduleManager.mods) {
				if(m instanceof HudModule h) {
					if(h.enabled) {
						h.render(drawContext, renderTickCounter);
					}
				}
			}
		}));
	}

	private void handleOverlayToggleKey(MinecraftClient client) {

		if (!openGui.wasPressed()) return;
		if (client.player == null) return;

		MinecraftClient.getInstance().setScreen(new HUDEditor());

	}
}
