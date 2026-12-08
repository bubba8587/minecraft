// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client test default FOV (specs/quality.md "Client test parts"). */
@Mixin(targets = "net.fabricmc.fabric.impl.client.gametest.context.ClientGameTestContextImpl")
abstract class ScreenshotFovMixin {
	private static final int FOV = 90;

	@Inject(method = "initGameOptions", at = @At("HEAD"))
	private static void sharedTest$wideFov(Options options, CallbackInfo ci) {
		options.fov().set(FOV);
	}
}
