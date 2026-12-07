// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.bubbas_wanderings.structure.Lookouts;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ring sites: checked with vanilla's once-a-second player location check (the advancement "location" trigger). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "doTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/triggers/PlayerTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;)V"))
	private void bubbas$ringCheck(CallbackInfo ci) {
		Sites.playerChecked((ServerPlayer) (Object) this);
		Lookouts.playerChecked((ServerPlayer) (Object) this);
	}
}
