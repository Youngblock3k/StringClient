package me.stringclient.mixin;

import me.stringclient.StringClient;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
	private static final Logger STRINGCLIENT_LOG = LoggerFactory.getLogger("StringClient/KeyboardMixin");

	@Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
	private void stringclient$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) {
			StringClient.moduleManager.onKeyUp(input.key(), input.scancode(), input.modifiers());
			return;
		}

		StringClient.moduleManager.onKey(input.key(), input.scancode(), input.modifiers());
	}
}
