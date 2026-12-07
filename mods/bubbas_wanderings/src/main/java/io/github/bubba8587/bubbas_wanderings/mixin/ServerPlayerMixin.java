// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.bubbas_wanderings.structure.GlideRings;
import io.github.bubba8587.bubbas_wanderings.structure.Lookouts;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ring sites, look-throughs and glide rings: checked on ServerPlayer.doTick. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "doTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/triggers/PlayerTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;)V"))
	private void bubbas$ringCheck(CallbackInfo ci) {
		Sites.playerChecked((ServerPlayer) (Object) this);
		Lookouts.playerChecked((ServerPlayer) (Object) this);
	}

	@Inject(method = "doTick", at = @At("TAIL"))
	private void bubbas$glideCheck(CallbackInfo ci) {
		ServerPlayer player = (ServerPlayer) (Object) this;
		if (player.isFallFlying() || GlideRings.hasProgress(player)) {
			GlideRings.tick(player);
		}
	}
}
