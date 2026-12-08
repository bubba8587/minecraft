// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.structure.WishingWells;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.WaterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wishing wells: an item touching water (vanilla's entity-inside-fluid check) reaches WishingWells. */
@Mixin(WaterFluid.class)
public abstract class WaterFluidMixin {
	@Inject(method = "entityInside", at = @At("HEAD"))
	private void bubbas$wellOffering(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, CallbackInfo ci) {
		if (entity instanceof ItemEntity item && level instanceof ServerLevel server) {
			WishingWells.itemInWater(server, pos, item);
		}
	}
}
