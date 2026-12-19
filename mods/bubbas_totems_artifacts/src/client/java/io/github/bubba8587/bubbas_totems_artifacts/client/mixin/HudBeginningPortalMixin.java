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

/** Standing in a Beginning gate, the screen fades to pure white instead of the Nether portal's purple (vanilla's timing and curve). */
@Mixin(Hud.class)
abstract class HudBeginningPortalMixin {
	@Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
	private void bta$whitePortal(GuiGraphicsExtractor graphics, float alpha, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player == null || player.portalProcess == null || !player.portalProcess.isSamePortal(ModBlocks.BEGINNING_PORTAL)) {
			return;
		}
		if (alpha < 1.0F) {
			alpha *= alpha;
			alpha *= alpha;
			alpha = alpha * 0.8F + 0.2F;
		}
		graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ARGB.white(alpha));
		ci.cancel();
	}
}
