// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player who dies (no totem saved them) sends their Totem of Unending home before anything drops or is kept. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerUnendingDeathMixin {
	@Inject(method = "die", at = @At("HEAD"))
	private void bta$unendingGoesHome(DamageSource source, CallbackInfo ci) {
		TotemOfUnendingItem.homeOnDeath((ServerPlayer) (Object) this);
	}
}
