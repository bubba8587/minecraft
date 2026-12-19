// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Standing in a Beginning gate, pure white wipes up the screen from the bottom instead of the Nether portal's purple swirl (vanilla's timing). */
@Mixin(Hud.class)
abstract class HudBeginningPortalMixin {
	@Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
	private void bta$whitePortal(GuiGraphicsExtractor graphics, float alpha, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player == null || player.portalProcess == null || !player.portalProcess.isSamePortal(ModBlocks.BEGINNING_PORTAL)) {
			return;
		}
		// White rises from the bottom as the transition builds (eased), its edge a soft band
		// Vanilla's intensity grows 0.0125 a tick; a Beginning gate sends you on after PORTAL_TRANSITION_TICKS, when the wipe is full
		float progress = Math.min(1.0F, alpha / (io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning.PORTAL_TRANSITION_TICKS * 0.0125F));
		float rise = 1.0F - (1.0F - progress) * (1.0F - progress);
		int height = graphics.guiHeight();
		int top = Math.round(height * (1.0F - rise));
		int band = Math.max(4, height / 16);
		graphics.fill(0, top, graphics.guiWidth(), height, ARGB.white(1.0F));
		graphics.fillGradient(0, Math.max(0, top - band), graphics.guiWidth(), top, ARGB.white(0.0F), ARGB.white(1.0F));
		ci.cancel();
	}
}
