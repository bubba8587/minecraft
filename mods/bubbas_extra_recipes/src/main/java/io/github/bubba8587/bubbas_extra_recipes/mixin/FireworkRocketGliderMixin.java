// dte:C3
package io.github.bubba8587.bubbas_extra_recipes.mixin;

import io.github.bubba8587.bubbas_extra_recipes.ExtraRecipesTuning;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_extra_recipes.glider.GliderHandling;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Weaker rocket boost on the Glider. */
@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketGliderMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(DDD)V"))
	private void bubbas_extra_recipes$weakerGliderBoost(LivingEntity rider, double x, double y, double z, Operation<Void> original) {
		if (GliderHandling.isWearingGlider(rider)) {
			Vec3 boost = GliderHandling.rocketBoost(rider.getLookAngle(), rider.getDeltaMovement(), ExtraRecipesTuning.GLIDER_ROCKET_POWER);
			original.call(rider, boost.x, boost.y, boost.z);
			return;
		}
		original.call(rider, x, y, z);
	}
}
