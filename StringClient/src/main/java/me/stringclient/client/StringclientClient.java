package me.stringclient.client;

import me.stringclient.client.gui.ImGuiManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StringclientClient implements ClientModInitializer {
	private static final Logger STRINGCLIENT_LOG = LoggerFactory.getLogger("StringClient");

	// Right Shift is polled here (glfwGetKey) on every client tick instead of
	// relying on Keyboard.onKey/KeyboardMixin. imgui-java's ImGuiImplGlfw
	// chains onto Minecraft's existing GLFW key callback (see
	// ImGuiManager#init), and once that chain is installed, callback-order
	// and WantCaptureKeyboard interactions between the two backends made the
	// key intermittently never reach the mixin. Polling the raw GLFW key
	// state instead sidesteps the callback chain entirely — it doesn't
	// matter who else is listening to key events.
	private boolean rightShiftWasDown = false;

	@Override
	public void onInitializeClient() {
		// In-world HUD: just the ImGui overlay. The watermark does NOT go
		// here — per design, it should only show over the inventory or the
		// Esc/pause menu, not during ordinary gameplay, not on the title
		// screen/multiplayer list, and not over chat.
		HudRenderCallback.EVENT.register((drawContext, tickDelta) -> ImGuiManager.render());

		ClientTickEvents.END_CLIENT_TICK.register(this::handleOverlayToggleKey);

		// Watermark: only InventoryScreen and GameMenuScreen (the Esc/pause
		// menu) — explicitly not ChatScreen, not any main-menu screen (title,
		// multiplayer list, realms), and not ordinary gameplay HUD.
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof InventoryScreen) && !(screen instanceof GameMenuScreen)) return;
			ScreenEvents.afterRender(screen).register((s, drawContext, mouseX, mouseY, tickDelta) ->
				Watermark.render(drawContext, scaledWidth, scaledHeight));
		});
	}

	private void handleOverlayToggleKey(MinecraftClient client) {
		boolean down = GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		boolean justPressed = down && !rightShiftWasDown;
		rightShiftWasDown = down;

		if (!justPressed) return;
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
