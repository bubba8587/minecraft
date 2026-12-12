// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsDraw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extra inventory rows: a container screen's background is drawn with the row split on. */
@Mixin(Screen.class)
abstract class ScreenBackgroundExtraRowsMixin {
	@WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private void bubbas_world_tweaks$split(Screen screen, GuiGraphicsExtractor graphics, Operation<Void> original) {
		ExtraRowsDraw.begin(screen);
		try {
			original.call(screen, graphics);
		} finally {
			ExtraRowsDraw.end();
		}
	}
}
