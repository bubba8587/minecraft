// dte:C6,B19
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Unending charge: a placed building block is paid for with charge, not the block, while a charged totem is in the other hand. */
@Mixin(BlockItem.class)
abstract class BlockItemUnendingMixin {
	@WrapOperation(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
	private void bta$unendingCharge(ItemStack stack, int amount, LivingEntity owner, Operation<Void> original,
			@Local(argsOnly = true) BlockPlaceContext context) {
		if (owner instanceof Player player && UnendingCharge.spendInsteadOfBlock(player, context.getHand(), stack)) {
			return;
		}
		original.call(stack, amount, owner);
	}
}
