package me.stringclient.mixin;

import me.stringclient.client.OverlayState;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Escape closes the ImGui overlay instead of opening the vanilla pause menu
 * underneath it while the overlay is showing.
 *
 * Right Shift used to be handled here too, but callback-order/
 * WantCaptureKeyboard interactions between this mixin's chained GLFW key
 * callback and imgui-java's ImGuiImplGlfw (also chained onto the same
 * window, see ImGuiManager#init) made the key intermittently never reach
 * this method. Right Shift is now polled directly via glfwGetKey on the
 * client tick instead — see StringclientClient#handleOverlayToggleKey —
 * which sidesteps the callback chain entirely.
 *
 * Minecraft 1.21.11 replaced Keyboard#onKey's old (long, int, int, int, int)
 * signature (window, key, scancode, action, mods) with
 * (long, int, KeyInput) — window, action, and a KeyInput record carrying
 * key/scancode/modifiers. Targeting the old 5-int signature here is exactly
 * what made Fabric refuse to load this mod on real 1.21.11 (mixin apply
 * failure: "Invalid descriptor... Expected (JILnet/minecraft/class_11908;...)
 * but found (JIIIIL...)").
 */
@Mixin(Keyboard.class)
public class KeyboardMixin {
	private static final Logger STRINGCLIENT_LOG = LoggerFactory.getLogger("StringClient/KeyboardMixin");

	@Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
	private void stringclient$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) {
			return;
		}

		if (input.key() == GLFW.GLFW_KEY_ESCAPE && OverlayState.isOpen()) {
			STRINGCLIENT_LOG.info("Escape pressed while overlay open — closing.");
			OverlayState.close();
			ci.cancel();
		}
	}
}
