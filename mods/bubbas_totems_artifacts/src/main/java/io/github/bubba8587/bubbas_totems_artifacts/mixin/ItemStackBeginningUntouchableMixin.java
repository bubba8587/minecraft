// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningUntouchable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In The Beginning an item used on a block does nothing, as in Adventure mode, unless it's a totem going onto its plinth. */
@Mixin(ItemStack.class)
abstract class ItemStackBeginningUntouchableMixin {
	@ModifyExpressionValue(method = "useOn", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayBuild:Z"))
	private boolean bta$noUseOnBlocks(boolean mayBuild, UseOnContext context) {
		Player player = context.getPlayer();
		return mayBuild && !(player != null && BeginningUntouchable.applies(player, context.getLevel())
				&& !BeginningUntouchable.mayUseOnBlocks((ItemStack) (Object) this));
	}
}
