// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pointed dripstone under Soulfire Lava drips soul flame (the drip into cauldrons is the fluid's own transfer chance). */
@Mixin(PointedDripstoneBlock.class)
abstract class PointedDripstoneSoulLavaMixin {
	@Inject(method = "getDripParticle", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$soulDripParticle(Level level, @Nullable Fluid fluid, BlockPos pos,
			CallbackInfoReturnable<ParticleOptions> cir) {
		if (fluid != null && SoulfireLava.isSoulfireLava(fluid)) {
			cir.setReturnValue(ParticleTypes.SOUL_FIRE_FLAME);
		}
	}
}
