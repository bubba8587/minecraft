// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.bubba8587.bubbas_totems_artifacts.fortification.Fortification;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSelfHeal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The blocks an explosion is about to break (and set alight) lose the Totem of Fortification's protected ones and, in The
 * Beginning, the sanctuary's (which heal instead). Block damage only; entity damage and knockback are untouched.
 */
@Mixin(ServerExplosion.class)
abstract class ServerExplosionMixin {
	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	@Final
	private Vec3 center;
	@Shadow
	@Final
	private float radius;
	@Shadow
	@Final
	private Explosion.BlockInteraction blockInteraction;

	@ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
	private List<BlockPos> bta$fortify(List<BlockPos> blocks) {
		return BeginningSelfHeal.onExplosion(this.level, this.blockInteraction,
				Fortification.protect(this.level, this.center, this.radius, this.blockInteraction, blocks));
	}
}
