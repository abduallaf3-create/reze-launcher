package dev.reze.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import dev.reze.client.Features;

/** Low Fire and Totem Pop: lower the fire overlay and shrink the totem animation. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "submitFire", at = @At("HEAD"))
	private static void reze$lowFireStart(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		if (Features.lowFire > 0) {
			pose.pushPose();
			pose.translate(0.0f, -0.35f * Features.lowFire, 0.0f);
		}
	}

	@Inject(method = "submitFire", at = @At("RETURN"))
	private static void reze$lowFireEnd(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		if (Features.lowFire > 0) pose.popPose();
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
	private void reze$totemStart(PlayerRenderState player, PoseStack pose, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
		float s = Features.totemScale;
		if (s <= 0.01f) {
			ci.cancel();
			return;
		}
		if (s < 0.999f) {
			pose.pushPose();
			pose.scale(s, s, s);
		}
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("RETURN"))
	private void reze$totemEnd(PlayerRenderState player, PoseStack pose, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
		float s = Features.totemScale;
		if (s > 0.01f && s < 0.999f) pose.popPose();
	}
}
