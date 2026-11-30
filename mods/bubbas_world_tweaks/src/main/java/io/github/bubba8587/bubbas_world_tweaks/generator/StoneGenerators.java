// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.generator;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Stone generators: the block lava forms, by the floor under it and the dimension. */
public final class StoneGenerators {
	private StoneGenerators() {
	}

	/** The block to place instead of vanilla's at {@code pos}. */
	public static BlockState replace(LevelAccessor level, BlockPos pos, BlockState vanilla) {
		boolean inEnd = level instanceof Level l && l.dimension() == Level.END;
		return forFloor(vanilla, level.getBlockState(pos.below()), inEnd);
	}

	/** The rule table. */
	public static BlockState forFloor(BlockState vanilla, BlockState floor, boolean inEnd) {
		Block made = vanilla.getBlock();
		if (made == Blocks.COBBLESTONE) {
			return floor.is(Blocks.BEDROCK) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
					: inEnd ? Blocks.END_STONE.defaultBlockState() : vanilla;
		}
		if (made == Blocks.STONE) {
			return floor.is(Blocks.BEDROCK) ? Blocks.DEEPSLATE.defaultBlockState()
					: inEnd ? Blocks.END_STONE.defaultBlockState() : vanilla;
		}
		if (made == Blocks.OBSIDIAN) {
			return floor.is(Blocks.SOUL_SAND) ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : vanilla;
		}
		if (made == Blocks.BASALT) {
			return floor.is(Blocks.SOUL_SOIL) ? vanilla
					: floor.is(Blocks.MAGMA_BLOCK) ? Blocks.BLACKSTONE.defaultBlockState()
					: Blocks.NETHERRACK.defaultBlockState();
		}
		return vanilla;
	}
}
