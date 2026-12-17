// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeCombat;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Splash and Lingering Water Bottles deal burst water damage to Slimes (specs/slimes.md). */
@Mixin(AbstractThrownPotion.class)
abstract class WaterPotionSlimeMixin {
	@Inject(method = "onHit", at = @At("HEAD"))
	private void brm$splashWaterOnSlimes(HitResult result, CallbackInfo ci) {
		AbstractThrownPotion self = (AbstractThrownPotion) (Object) this;
		if (!(self.level() instanceof ServerLevel level)) {
			return;
		}
		PotionContents contents = self.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		if (contents.is(Potions.WATER)) {
			SlimeCombat.splashWater(level, result.getLocation(), self.getOwner(), self);
		}
	}
}
