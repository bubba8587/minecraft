// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** Soulfire Lava block: reacts with adjacent regular lava to form Crying Obsidian (source) or Magma Block (flowing). */
public class SoulfireLavaBlock extends LiquidBlock {
	public SoulfireLavaBlock(FlowingFluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (reactWithNeighbors(level, pos, state)) {
			level.scheduleTick(pos, state.getFluidState().getType(), this.fluid.getTickDelay(level));
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		if (reactWithNeighbors(level, pos, state)) {
			level.scheduleTick(pos, state.getFluidState().getType(), this.fluid.getTickDelay(level));
		}
	}

	/** Returns true if the fluid stays liquid, false if it solidified on contact with regular lava. */
	private static boolean reactWithNeighbors(Level level, BlockPos pos, BlockState state) {
		FluidState self = level.getFluidState(pos);
		for (Direction dir : POSSIBLE_FLOW_DIRECTIONS) {
			BlockPos beside = pos.relative(dir.getOpposite());
			if (level.getFluidState(beside).is(FluidTags.LAVA)) {
				Block made = self.isSource() ? Blocks.CRYING_OBSIDIAN : Blocks.MAGMA_BLOCK;
				level.setBlockAndUpdate(pos, made.defaultBlockState());
				SoulfireLavaFluid.fizz(level, pos);
				return false;
			}
		}
		return true;
	}
}
