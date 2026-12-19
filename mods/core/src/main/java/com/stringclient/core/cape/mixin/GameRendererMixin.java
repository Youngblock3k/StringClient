package com.stringclient.core.cape.mixin;

import com.stringclient.core.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "getFov(Lnet/minecraft/client/Camera;FZ)F", at = @At("RETURN"), cancellable = true)
	private void stringclient$zoom(Camera camera, float partial, boolean world, CallbackInfoReturnable<Float> cir) {
		if (world) cir.setReturnValue(cir.getReturnValueF() / Zoom.factor());
	}
}
