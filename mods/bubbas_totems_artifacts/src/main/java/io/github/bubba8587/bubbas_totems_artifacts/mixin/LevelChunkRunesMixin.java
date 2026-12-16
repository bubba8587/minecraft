// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Chiselled runes: a block that becomes another block loses its runes. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkRunesMixin {
	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void bubbas_totems_artifacts$clearRunes(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
		BlockState old = cir.getReturnValue();
		LevelChunk self = (LevelChunk) (Object) this;
		Level level = self.getLevel();
		if (old != null && !old.is(state.getBlock()) && level instanceof ServerLevel server && self.hasAttached(ModAttachments.RUNES)) {
			if (Runes.clear(self, pos)) {
				io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.cleared(server, pos);
				io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.CLEARED.invoker().cleared(server, pos);
			}
		}
	}
}
