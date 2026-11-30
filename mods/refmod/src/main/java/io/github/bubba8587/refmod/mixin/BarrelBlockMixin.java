// dte:A2,A4
package io.github.bubba8587.refmod.mixin;

import io.github.bubba8587.refmod.blockdata.BarrelTallies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops a barrel's tally when it becomes another block (specs/reference-projects.md "refmod: how"). */
@Mixin(BarrelBlock.class)
public abstract class BarrelBlockMixin {
	@Inject(method = "affectNeighborsAfterRemoval", at = @At("HEAD"))
	private void refmod$clearTally(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston, CallbackInfo ci) {
		BarrelTallies.clear(level, pos);
	}
}
