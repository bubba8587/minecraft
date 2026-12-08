// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Site checks: every server block change reaches Sites, whatever made it (hand, fire arrow, explosion, piston). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@Inject(method = "sendBlockUpdated", at = @At("HEAD"))
	private void bubbas$siteCheck(BlockPos pos, BlockState old, BlockState current, int updateFlags, CallbackInfo ci) {
		Sites.blockChanged((ServerLevel) (Object) this, pos, old, current);
	}
}
