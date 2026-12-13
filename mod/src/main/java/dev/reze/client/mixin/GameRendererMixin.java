package dev.reze.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;

import dev.reze.client.Features;

/** No Hurt Shake: keep the camera steady when you take damage. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void reze$noHurtShake(CameraRenderState camera, PoseStack pose, CallbackInfo ci) {
		if (Features.noHurtShake) ci.cancel();
	}
}
