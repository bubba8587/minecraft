// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test isolation (specs/quality.md "Test isolation"): no distance despawns on the game test server. */
@Mixin(Mob.class)
abstract class TestDespawnMixin {
	@Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
	private void sharedTest$noDistanceDespawn(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (self.level().getServer() instanceof GameTestServer && self.level().getDifficulty() != Difficulty.PEACEFUL) {
			ci.cancel();
		}
	}
}
