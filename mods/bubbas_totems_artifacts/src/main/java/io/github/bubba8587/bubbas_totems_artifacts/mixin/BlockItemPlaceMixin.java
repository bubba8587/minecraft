// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSelfHeal;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records player-placed blocks in The Beginning so they self-heal back to the player's inventory. */
@Mixin(BlockItem.class)
abstract class BlockItemPlaceMixin {
	@Inject(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
	private void bta$trackBeginningPlace(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		Level level = context.getLevel();
		if (level instanceof ServerLevel serverLevel && BeginningTuning.isBeginning(serverLevel)) {
			BlockPos pos = context.getClickedPos();
			ServerPlayer player = context.getPlayer() instanceof ServerPlayer sp ? sp : null;
			ItemStack stack = context.getItemInHand();
			BeginningSelfHeal.onPlayerPlaced(serverLevel, pos, player, stack);
		}
	}
}
