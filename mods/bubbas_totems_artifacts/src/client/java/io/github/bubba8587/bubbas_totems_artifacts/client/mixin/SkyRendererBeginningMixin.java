// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import io.github.bubba8587.bubbas_totems_artifacts.client.beginning.BeginningGalaxySky;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Beginning: the galaxy in place of the sun, moon and stars. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererBeginningMixin {
	@Inject(method = "prepare", at = @At("HEAD"))
	private void bta$prepareGalaxy(SkyRenderState state, CallbackInfo ci) {
		BeginningGalaxySky.prepare();
	}

	@Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
	private void bta$beginningGalaxy(RenderPass renderPass, PoseStack poseStack, float sunAngle, float moonAngle, float starAngle,
			MoonPhase moonPhase, float rainBrightness, float starBrightness, CallbackInfo ci) {
		if (BeginningGalaxySky.active()) {
			BeginningGalaxySky.render(renderPass, starBrightness);
			ci.cancel();
		}
	}
}
