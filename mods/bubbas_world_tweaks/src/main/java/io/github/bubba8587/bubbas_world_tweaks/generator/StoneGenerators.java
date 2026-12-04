// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.generator;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Stone generators: the block lava forms, by the floor under it and the dimension. */
public final class StoneGenerators {
	private StoneGenerators() {
	}

	/** The block to place instead of vanilla's at {@code pos}. */
	public static BlockState replace(LevelAccessor level, BlockPos pos, BlockState vanilla) {
		boolean inEnd = level instanceof Level l && l.dimension() == Level.END;
		BlockState made = forFloor(vanilla, level.getBlockState(pos.below()), inEnd);
		if (made != vanilla) {
			generated(level, pos);
		}
		return made;
	}

	/** Floor Plan: players nearby saw a custom generator make its block. */
	public static void generated(LevelAccessor level, BlockPos pos) {
		if (level instanceof ServerLevel server) {
			EventTrigger.awardNear(server, Vec3.atCenterOf(pos), WorldTweaksTuning.ADVANCEMENT_WITNESS_RADIUS, "custom_stone_generated");
		}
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
		if (made == Blocks.BASALT) {
			return floor.is(Blocks.SOUL_SOIL) ? vanilla
					: floor.is(Blocks.MAGMA_BLOCK) ? Blocks.BLACKSTONE.defaultBlockState()
					: Blocks.NETHERRACK.defaultBlockState();
		}
		return vanilla;
	}
}
