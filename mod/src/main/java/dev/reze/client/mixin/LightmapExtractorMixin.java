package dev.reze.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;

import dev.reze.client.Features;

/** Fullbright: light the world as if night vision were on. */
@Mixin(LightmapRenderStateExtractor.class)
public class LightmapExtractorMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void reze$fullbright(LightmapRenderState state, float partialTick, CallbackInfo ci) {
		if (Features.fullbright) {
			state.nightVisionEffectIntensity = 1.0f;
			state.darknessEffectScale = 0.0f;
		}
	}
}
