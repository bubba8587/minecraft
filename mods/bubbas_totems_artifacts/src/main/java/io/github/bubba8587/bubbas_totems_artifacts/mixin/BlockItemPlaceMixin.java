// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSelfHeal;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records player-placed blocks in The Beginning where they really went, and whether placing used up the item. */
@Mixin(BlockItem.class)
abstract class BlockItemPlaceMixin {
	private static final String CONSUME = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V";

	@Inject(method = "place", at = @At(value = "INVOKE", target = CONSUME))
	private void bta$countBeforeConsume(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir,
			@Local ItemStack itemStack, @Share("count") LocalIntRef count, @Share("placed") LocalRef<ItemStack> placed) {
		count.set(itemStack.getCount());
		placed.set(itemStack.copyWithCount(1));
	}

	@Inject(method = "place", at = @At(value = "INVOKE", target = CONSUME, shift = At.Shift.AFTER))
	private void bta$trackBeginningPlace(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir,
			@Local BlockPos pos, @Local ItemStack itemStack, @Share("count") LocalIntRef count, @Share("placed") LocalRef<ItemStack> placed) {
		if (context.getLevel() instanceof ServerLevel serverLevel && BeginningTuning.isBeginning(serverLevel)) {
			ServerPlayer player = context.getPlayer() instanceof ServerPlayer sp ? sp : null;
			boolean usedUp = itemStack.getCount() < count.get();
			BeginningSelfHeal.onPlayerPlaced(serverLevel, pos, player, placed.get(), usedUp);
		}
	}
}
