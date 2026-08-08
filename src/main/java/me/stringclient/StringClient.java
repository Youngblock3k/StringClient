package me.stringclient;

import me.stringclient.module.ModuleManager;
import me.stringclient.screen.hudeditor.HUDEditor;
import me.stringclient.screen.modulegui.ModuleGUI;
import me.stringclient.screen.theme.ThemeManager;
import me.stringclient.util.Watermark;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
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

	@Override
	public void onInitializeClient() {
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
	}

	private void handleOverlayToggleKey(MinecraftClient client) {

		if (!openGui.wasPressed()) return;
		if (client.player == null) return;

		MinecraftClient.getInstance().setScreen(new HUDEditor());

	}
}
