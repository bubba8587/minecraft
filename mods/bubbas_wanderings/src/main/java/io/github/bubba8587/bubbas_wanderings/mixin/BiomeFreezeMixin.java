// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.structure.WishingWells;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wishing wells: the water at the bottom of a well shaft stays liquid in snowy biomes. */
@Mixin(Biome.class)
public abstract class BiomeFreezeMixin {
	@Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", at = @At("RETURN"), cancellable = true)
	private void bubbas$keepWishingWellLiquid(LevelReader level, BlockPos pos, boolean mustBeAtEdge, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && WishingWells.isWellWater(level, pos)) {
			cir.setReturnValue(false);
		}
	}
}
