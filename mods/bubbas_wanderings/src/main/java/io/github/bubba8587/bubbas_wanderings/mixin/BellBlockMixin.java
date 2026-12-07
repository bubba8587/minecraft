// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hanging bells: ringing a bell by hand or projectile solves an unsolved hanging bell site there. */
@Mixin(BellBlock.class)
public abstract class BellBlockMixin {
	@Inject(method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"))
	private void bubbas$bellRung(@Nullable Entity entity, Level level, BlockPos pos, @Nullable Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && level instanceof ServerLevel serverLevel) {
			Sites.bellRung(serverLevel, pos, entity);
		}
	}
}
