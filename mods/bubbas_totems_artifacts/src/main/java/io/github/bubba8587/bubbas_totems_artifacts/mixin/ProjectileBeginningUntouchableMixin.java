// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningUntouchable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A held player's projectile breaks nothing in The Beginning (vanilla's Adventure check: chorus flowers, pointed dripstone). */
@Mixin(Projectile.class)
abstract class ProjectileBeginningUntouchableMixin {
	@Inject(method = "ownerCanBreakBlock", at = @At("HEAD"), cancellable = true)
	private void bta$noBreakingByProjectile(ServerLevel level, BlockInWorld block, CallbackInfoReturnable<Boolean> cir) {
		if (((Projectile) (Object) this).getOwner() instanceof Player player && BeginningUntouchable.applies(player, level)) {
			cir.setReturnValue(false);
		}
	}
}
