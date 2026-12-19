package com.stringclient.home.mixin;

import com.stringclient.home.Splash;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paints the StringClient launch screen over the vanilla one, fading in and out with it. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow private float currentProgress;
	@Shadow private long fadeOutStart;
	@Shadow private long fadeInStart;
	@Shadow @org.spongepowered.asm.mixin.Final private boolean fadeIn;

	// The game's red background and logo would show through while ours fades, so they are not drawn at all.
	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
	private void stringclient$noRed(GuiGraphics g, int x0, int y0, int x1, int y1, int colour) {}

	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"))
	private void stringclient$noLogo(GuiGraphics g, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int w, int h, int regionW, int regionH, int textureW, int textureH, int colour) {}

	@Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
	private void stringclient$noBar(CallbackInfo ci) { ci.cancel(); }

	@Inject(method = "render", at = @At("TAIL"))
	private void stringclient$splash(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
		long now = Util.getMillis();
		float alpha = 1f;
		if (fadeOutStart > -1L) alpha = 2f - (now - fadeOutStart) / 1000f;
		else if (fadeIn && fadeInStart > -1L) alpha = (now - fadeInStart) / 500f;
		Splash.draw(g, currentProgress, Math.max(0f, Math.min(1f, alpha)));
	}
}
