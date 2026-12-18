// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The isles' canonical layout keeps the sanctuary's fixed spots, stays small, and hangs nothing from thin air. */
class BeginningIslesTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Map<BlockPos, BlockState> layout() {
		return BeginningSanctuaryBuilder.sanctuaryLayout();
	}

	@Test
	void blockCountsStaySmall() {
		int sanctuary = layout().size();
		int finality = BeginningSanctuaryBuilder.finalityLayout().size();
		System.out.println("Beginning isles: sanctuary " + sanctuary + " blocks, Finality " + finality + " blocks");
		assertTrue(sanctuary > 1500 && sanctuary < 9000, "sanctuary blocks: " + sanctuary);
		assertTrue(finality < 2500, "Finality blocks: " + finality);
	}

	@Test
	void finalityNeverOverlapsTheSanctuary() {
		for (BlockPos p : BeginningSanctuaryBuilder.finalityLayout().keySet()) {
			assertFalse(layout().containsKey(p), "sanctuary and Finality both claim " + p);
		}
		assertFalse(layout().containsKey(BeginningSanctuaryBuilder.FINALITY_STATUE));
	}

	@Test
	void fixedSpotsKept() {
		int y = BeginningTuning.PLAZA_Y;
		for (BeginningSanctuaryBuilder.Plinth p : BeginningSanctuaryBuilder.PLINTHS) {
			assertEquals(p.accentBlock(), layout().get(p.plinthPos().below()).getBlock(), "accent under " + p.type());
			assertEquals(BeginningIsles.PLINTH_BLOCK, layout().get(p.plinthPos()).getBlock());
		}
		assertEquals(Blocks.CHISELED_QUARTZ_BLOCK, layout().get(BeginningSanctuaryBuilder.HEART_ALTAR_BASE).getBlock());
		assertNull(layout().get(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE), "the altar's statue spot must stay open");
		// Spawn and landing spots: a floor below, two blocks of air
		assertStandable(BeginningSanctuaryBuilder.PLAZA_SPAWN);
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			assertStandable(gate.landingPos());
			for (BlockPos ip : BeginningPatterns.interiorPositions(gate.origin(), gate.axis())) {
				assertNull(layout().get(ip), "a block in the " + gate.cardinal() + " gate's opening");
			}
			for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
				assertEquals(gate.keystoneBlock(), layout().get(kp).getBlock());
			}
			assertTrue(gate.accentBlock() != gate.keystoneBlock() && gate.accentBlock() != gate.frameBlock(), "corners must differ");
			// Bridge deck: 3 wide at plaza height all the way out
			Direction right = gate.cardinal().getClockWise();
			for (int step = BeginningTuning.PLAZA_RADIUS; step <= BeginningTuning.GATE_DISTANCE; step++) {
				BlockPos c = new BlockPos(gate.cardinal().getStepX() * step, y, gate.cardinal().getStepZ() * step);
				for (int side = -1; side <= 1; side++) {
					assertNotNull(layout().get(c.relative(right, side)), "a hole in the " + gate.cardinal() + " bridge at " + step);
					if (step <= BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF) {
						assertNull(layout().get(c.relative(right, side).above()), "something on the " + gate.cardinal() + " deck at " + step);
					}
				}
			}
		}
		assertNotNull(BeginningSanctuaryBuilder.finalityLayout().get(new BlockPos(0, y, BeginningTuning.FINALITY_BRIDGE_START_Z)));
	}

	@Test
	void bridgesAreBrokenByBarrierGaps() {
		int y = BeginningTuning.PLAZA_Y;
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			Direction right = gate.cardinal().getClockWise();
			int gaps = 0, open = 0;
			boolean inGap = false;
			for (int step = BeginningTuning.PLAZA_RADIUS; step < BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF; step++) {
				BlockPos c = new BlockPos(gate.cardinal().getStepX() * step, y, gate.cardinal().getStepZ() * step);
				boolean gap = BeginningIsles.isGapStep(step);
				for (int side = -1; side <= 1; side++) {
					BlockPos p = c.relative(right, side);
					assertEquals(gap, layout().get(p).is(Blocks.BARRIER), "barrier mismatch at " + p);
					if (gap) {
						assertNull(layout().get(p.below()), "a visible block under the gap at " + p);
					}
				}
				if (gap) {
					open++;
					if (!inGap) {
						gaps++;
					}
				}
				inGap = gap;
			}
			assertTrue(gaps >= 3 && open >= 8, gate.cardinal() + " bridge: " + gaps + " gaps, " + open + " open steps");
		}
		long finalityBarriers = BeginningSanctuaryBuilder.finalityLayout().values().stream().filter(s -> s.is(Blocks.BARRIER)).count();
		assertTrue(finalityBarriers >= 18, "Finality's bridge has " + finalityBarriers + " barrier cells");
	}

	@Test
	void coldLightOnly() {
		Map<BlockPos, BlockState> all = new java.util.HashMap<>(layout());
		all.putAll(BeginningSanctuaryBuilder.finalityLayout());
		all.forEach((p, s) -> assertFalse(s.getBlock() instanceof LanternBlock || s.getBlock() instanceof net.minecraft.world.level.block.AbstractCandleBlock
				|| s.getBlock() instanceof net.minecraft.world.level.block.TorchBlock || s.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock
				|| s.getBlock() instanceof net.minecraft.world.level.block.WallTorchBlock, "a fire light at " + p + ": " + s));
	}

	@Test
	void endIslandUsesOnlyEndBlocksInItsQuartzFrame() {
		BeginningSanctuaryBuilder.CardinalGate end = BeginningSanctuaryBuilder.gateForDimension(BeginningTuning.END_ID);
		Set<Block> endBlocks = Set.of(Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR,
				Blocks.END_ROD, Blocks.CHORUS_PLANT, Blocks.CHORUS_FLOWER, Blocks.OBSIDIAN, Blocks.END_STONE_BRICK_STAIRS,
				// the Beginning's own quartz frame and stand the specimen sits in
				Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK);
		int d = BeginningTuning.GATE_DISTANCE;
		layout().forEach((p, s) -> {
			if (p.getX() <= -d + BeginningTuning.PLATFORM_HALF && Math.abs(p.getZ()) <= 8) {
				assertTrue(endBlocks.contains(s.getBlock()), "not an End block on the End island: " + s + " at " + p);
			}
		});
		assertTrue(endBlocks.contains(end.accentBlock()) && endBlocks.contains(end.frameBlock()) && endBlocks.contains(end.keystoneBlock()));
	}

	@Test
	void nothingHangsFromThinAir() {
		Map<BlockPos, BlockState> all = new java.util.HashMap<>(layout());
		all.putAll(BeginningSanctuaryBuilder.finalityLayout());
		all.forEach((p, s) -> {
			boolean hanging = s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.HANGING_ROOTS) || s.is(Blocks.WEEPING_VINES)
					|| s.is(Blocks.WEEPING_VINES_PLANT) || s.is(Blocks.IRON_CHAIN)
					|| (s.getBlock() instanceof LanternBlock && s.getValue(LanternBlock.HANGING)) || s.is(Blocks.AMETHYST_CLUSTER)
					&& s.getValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING) == Direction.DOWN;
			boolean standing = s.is(Blocks.CANDLE) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.LILY_OF_THE_VALLEY) || s.is(Blocks.CORNFLOWER)
					|| s.is(Blocks.CRIMSON_ROOTS) || s.is(Blocks.WARPED_ROOTS) || s.is(Blocks.CRIMSON_FUNGUS) || s.is(Blocks.WARPED_FUNGUS)
					|| s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)
					|| (s.getBlock() instanceof LanternBlock && !s.getValue(LanternBlock.HANGING));
			if (hanging) {
				assertNotNull(all.get(p.above()), s + " hangs from nothing at " + p);
			}
			if (standing) {
				assertNotNull(all.get(p.below()), s + " stands on nothing at " + p);
			}
		});
	}

	private static void assertStandable(BlockPos feet) {
		assertNotNull(layout().get(feet.below()), "no floor under " + feet);
		assertNull(layout().get(feet), "a block at " + feet);
		assertNull(layout().get(feet.above()), "a block over " + feet);
	}
}
