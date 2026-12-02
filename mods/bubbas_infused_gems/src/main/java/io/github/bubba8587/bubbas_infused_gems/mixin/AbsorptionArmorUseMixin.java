// dte:C4,B19
package io.github.bubba8587.bubbas_infused_gems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_infused_gems.effect.AbsorptionCooldown;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Absorption refill sweep never blocks hotbar right-click armor equipping (server side). */
@Mixin(ServerPlayerGameMode.class)
abstract class AbsorptionArmorUseMixin {
	@WrapOperation(method = "useItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean bubbas$equipAbsorptionOnCooldown(ItemCooldowns cooldowns, ItemStack stack, Operation<Boolean> original) {
		return !AbsorptionCooldown.carriesAbsorption(stack) && original.call(cooldowns, stack);
	}
}
