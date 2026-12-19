// dte:C1,B22
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.sugar.Local;

/** No mob picks up an item in {@code #never_picked_up} (vanilla's own pickup in Mob.aiStep: zombies, piglins, foxes, allays, dolphins). */
@Mixin(Mob.class)
abstract class MobNeverPicksUpMixin {
	@ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Mob;wantsToPickUp(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean brm$neverPickedUp(boolean wants, @Local ItemEntity entity) {
		return wants && !entity.getItem().is(ModTags.NEVER_PICKED_UP);
	}
}
