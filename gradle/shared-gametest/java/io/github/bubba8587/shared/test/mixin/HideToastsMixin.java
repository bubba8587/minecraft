// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client tests draw no toasts (specs/quality.md "Client test parts"). */
@Mixin(ToastManager.class)
abstract class HideToastsMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void sharedTest$hideToasts(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		ci.cancel();
	}
}
