// dte:A2
package io.github.bubba8587.shared.test.mixin;

import java.util.function.BooleanSupplier;

import io.github.bubba8587.shared.test.TickRecorder;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tick budget (specs/quality.md "Tick budget"): each server tick's CPU time and garbage collection while a {@link TickRecorder} runs. */
@Mixin(MinecraftServer.class)
abstract class ServerTickCostMixin {
	@Inject(method = "tickServer", at = @At("HEAD"))
	private void sharedTest$tickStart(BooleanSupplier haveTime, CallbackInfo ci) {
		if (TickRecorder.timing()) {
			TickRecorder.serverTickStart();
		}
	}

	@Inject(method = "tickServer", at = @At("RETURN"))
	private void sharedTest$tickEnd(BooleanSupplier haveTime, CallbackInfo ci) {
		if (TickRecorder.timing()) {
			TickRecorder.serverTickEnd(((MinecraftServer) (Object) this).getTickCount());
		}
	}
}
