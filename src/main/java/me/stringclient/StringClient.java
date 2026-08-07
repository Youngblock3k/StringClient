package me.stringclient;

import me.stringclient.gui.ImGuiManager;
import me.stringclient.module.ModuleManager;
import me.stringclient.util.OverlayState;
import me.stringclient.util.Watermark;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StringClient implements ClientModInitializer {
	private static final Logger STRINGCLIENT_LOG = LoggerFactory.getLogger("StringClient");

	private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("stringclient", "keycategory"));

	public KeyBinding openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
       "Open GUI",
	   InputUtil.Type.KEYSYM,
	   GLFW.GLFW_KEY_RIGHT_SHIFT,
	   CATEGORY
	));

	public static ModuleManager moduleManager;


	@Override
	public void onInitializeClient() {

		moduleManager = new ModuleManager();

		HudRenderCallback.EVENT.register((drawContext, tickDelta) -> ImGuiManager.render());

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
		if (client.currentScreen instanceof ChatScreen) return;


		if (OverlayState.isOpen()) {
			STRINGCLIENT_LOG.info("Closing overlay.");
			OverlayState.close();
		} else {
			STRINGCLIENT_LOG.info("Opening overlay.");
			OverlayState.openToHudEditor();
		}
	}
}
