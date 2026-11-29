// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.mixin;

import io.github.bubba8587.bubbas_reworked_mining.curve.NoDropCue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The "won't drop" cue, next to vanilla's own repeating hit effects. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	@Shadow
	protected ServerLevel level;
	@Shadow
	@Final
	protected ServerPlayer player;
	@Shadow
	private BlockPos destroyPos;
	@Shadow
	private Direction destroyDirection;
	@Shadow
	private int gameTicks;
	@Shadow
	private int destroyProgressStart;

	@Inject(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V"))
	private void bubbas_reworked_mining$noDropCue(CallbackInfo ci) {
		int ticks = this.gameTicks - this.destroyProgressStart;
		BlockState state = this.level.getBlockState(this.destroyPos);
		if (NoDropCue.shouldCue(this.player, state, ticks)) {
			NoDropCue.play(this.level, this.player, this.destroyPos, this.destroyDirection);
		}
	}
}
