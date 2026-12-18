// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSelfHeal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In The Beginning, a block destroyed without a player (a Wither, a lost support) drops nothing and heals (BeginningSelfHeal.onDestroyBlock). */
@Mixin(Level.class)
abstract class LevelDestroyBlockBeginningMixin {
	@Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
	private void bta$beginningDestroy(BlockPos pos, boolean dropResources, @Nullable Entity breaker, int updateLimit,
			CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerLevel level && BeginningSelfHeal.onDestroyBlock(level, pos)) {
			cir.setReturnValue(true);
		}
	}
}
