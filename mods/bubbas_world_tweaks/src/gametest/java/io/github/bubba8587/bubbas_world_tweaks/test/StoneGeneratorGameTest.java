// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Stone generators (specs/world-tweaks/generators.md). */
public class StoneGeneratorGameTest {
	private static final BlockPos SLOT = new BlockPos(2, 1, 2);

	/** Lava placed in the slot over {@code floor}, next to {@code beside}; returns the slot. */
	static BlockPos meet(GameTestHelper helper, Block floor, Block beside, boolean lavaSource) {
		helper.setBlock(SLOT.below(), floor);
		helper.setBlock(SLOT.east(), beside);
		helper.setBlock(SLOT, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, lavaSource ? 0 : 1));
		return SLOT;
	}

	private static void makes(GameTestHelper helper, Block floor, Block beside, boolean lavaSource, Block expected) {
		helper.assertBlockPresent(expected, meet(helper, floor, beside, lavaSource));
		helper.succeed();
	}

	// --- Lava + water ---

	@GameTest public void stoneFloorStillMakesCobblestone(GameTestHelper helper) { makes(helper, Blocks.STONE, Blocks.WATER, false, Blocks.COBBLESTONE); }
	@GameTest public void stoneFloorStillMakesObsidian(GameTestHelper helper) { makes(helper, Blocks.STONE, Blocks.WATER, true, Blocks.OBSIDIAN); }
	@GameTest public void bedrockSourceStillMakesObsidian(GameTestHelper helper) { makes(helper, Blocks.BEDROCK, Blocks.WATER, true, Blocks.OBSIDIAN); }
	@GameTest public void soulSandMakesCryingObsidian(GameTestHelper helper) { makes(helper, Blocks.SOUL_SAND, Blocks.WATER, true, Blocks.CRYING_OBSIDIAN); }
	@GameTest public void soulSandFlowingStillMakesCobblestone(GameTestHelper helper) { makes(helper, Blocks.SOUL_SAND, Blocks.WATER, false, Blocks.COBBLESTONE); }

	/** Lava flowing down into water over bedrock makes deepslate. */
	@GameTest(maxTicks = 100)
	public void bedrockStoneLayoutMakesDeepslate(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.BEDROCK);
		helper.setBlock(SLOT, Blocks.WATER);
		helper.setBlock(SLOT.above(), Blocks.LAVA);
		helper.succeedWhenBlockPresent(Blocks.DEEPSLATE, SLOT);
	}

	/** Vanilla's stone layout on any other floor. */
	@GameTest(maxTicks = 100)
	public void stoneLayoutStillMakesStone(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.DIRT);
		helper.setBlock(SLOT, Blocks.WATER);
		helper.setBlock(SLOT.above(), Blocks.LAVA);
		helper.succeedWhenBlockPresent(Blocks.STONE, SLOT);
	}

	// --- Lava + blue ice ---

	@GameTest public void soulSoilStillMakesBasalt(GameTestHelper helper) { makes(helper, Blocks.SOUL_SOIL, Blocks.BLUE_ICE, false, Blocks.BASALT); }
	@GameTest public void magmaMakesBlackstone(GameTestHelper helper) { makes(helper, Blocks.MAGMA_BLOCK, Blocks.BLUE_ICE, false, Blocks.BLACKSTONE); }
	@GameTest public void anyOtherFloorMakesNetherrack(GameTestHelper helper) { makes(helper, Blocks.STONE, Blocks.BLUE_ICE, false, Blocks.NETHERRACK); }
	@GameTest public void blueIceNextToASourceMakesNetherrack(GameTestHelper helper) { makes(helper, Blocks.DIRT, Blocks.BLUE_ICE, true, Blocks.NETHERRACK); }

	/** Packed ice is not blue ice. */
	@GameTest(maxTicks = 20)
	public void packedIceDoesNothing(GameTestHelper helper) {
		meet(helper, Blocks.STONE, Blocks.PACKED_ICE, false);
		helper.assertBlockPresent(Blocks.LAVA, SLOT);
		helper.succeed();
	}

	// --- In the End (the rule table; game tests run in the Overworld) ---

	@GameTest
	public void inTheEndCobbleAndStoneBecomeEndStone(GameTestHelper helper) {
		BlockState dirt = Blocks.DIRT.defaultBlockState();
		check(helper, StoneGenerators.forFloor(Blocks.COBBLESTONE.defaultBlockState(), dirt, true), Blocks.END_STONE, "End cobblestone");
		check(helper, StoneGenerators.forFloor(Blocks.STONE.defaultBlockState(), dirt, true), Blocks.END_STONE, "End stone layout");
		check(helper, StoneGenerators.forFloor(Blocks.OBSIDIAN.defaultBlockState(), dirt, true), Blocks.OBSIDIAN, "End obsidian");
		check(helper, StoneGenerators.forFloor(Blocks.COBBLESTONE.defaultBlockState(), Blocks.BEDROCK.defaultBlockState(), true),
				Blocks.COBBLED_DEEPSLATE, "End bedrock floor");
		check(helper, StoneGenerators.forFloor(Blocks.COBBLESTONE.defaultBlockState(), dirt, false), Blocks.COBBLESTONE, "Overworld cobblestone");
		helper.succeed();
	}

	private static void check(GameTestHelper helper, BlockState got, Block expected, String what) {
		helper.assertTrue(got.is(expected), what + ": expected " + expected + ", got " + got);
	}
}
