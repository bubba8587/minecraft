// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsDraw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra inventory rows: texture blits during a container background go through the row split. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtraRowsMixin {
	@Inject(method = "blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$split(GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int w, int h,
			int srcW, int srcH, int texW, int texH, int color, CallbackInfo ci) {
		if (ExtraRowsDraw.blit((GuiGraphicsExtractor) (Object) this, pipeline, texture, x, y, u, v, w, h, srcW, srcH, texW, texH, color)) {
			ci.cancel();
		}
	}
}
