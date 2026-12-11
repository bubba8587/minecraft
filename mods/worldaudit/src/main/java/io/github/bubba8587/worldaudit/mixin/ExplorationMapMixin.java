// dte:A2
package io.github.bubba8587.worldaudit.mixin;

import io.github.bubba8587.worldaudit.WorldAudit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While the audit rolls tables, an explorer map is just the map: no structure search or drawing per roll. */
@Mixin(ExplorationMapFunction.class)
abstract class ExplorationMapMixin {
	@Inject(method = "run", at = @At("HEAD"), cancellable = true)
	private void worldaudit$skip(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
		if (WorldAudit.rolling) {
			cir.setReturnValue(stack);
		}
	}
}
