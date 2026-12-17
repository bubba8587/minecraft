// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class BeginningPatternsTest {
	@Test
	void patternIsDeterministicPerSeedAndDimension() {
		int[] a1 = BeginningPatterns.pattern(123456L, BeginningTuning.OVERWORLD_ID);
		int[] a2 = BeginningPatterns.pattern(123456L, BeginningTuning.OVERWORLD_ID);
		int[] nether = BeginningPatterns.pattern(123456L, BeginningTuning.NETHER_ID);
		int[] otherSeed = BeginningPatterns.pattern(999999L, BeginningTuning.OVERWORLD_ID);

		assertEquals(14, a1.length);
		assertArrayEquals(a1, a2);
		assertFalse(Arrays.equals(a1, nether));
		assertFalse(Arrays.equals(a1, otherSeed));
		for (int r : a1) {
			assertTrue(r >= 0 && r < ChiselTuning.RUNES);
		}
	}

	@Test
	void matchesDirectAndMirroredRejectsSingleMismatch() {
		int[] target = BeginningPatterns.pattern(42L, BeginningTuning.OVERWORLD_ID);
		assertTrue(BeginningPatterns.matches(target, target));

		int[] mirrored = new int[BeginningPatterns.FRAME_SIZE];
		for (int i = 0; i < BeginningPatterns.FRAME_SIZE; i++) {
			mirrored[i] = target[BeginningPatterns.mirrorSlot(i)];
		}
		assertTrue(BeginningPatterns.matches(mirrored, target));

		int[] broken = target.clone();
		broken[0] = (broken[0] + 1) % ChiselTuning.RUNES;
		assertFalse(BeginningPatterns.matches(broken, target));
	}

	@Test
	void frameHas14UniqueBlocksAnd6DisjointInteriorBlocks() {
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			List<BlockPos> frame = BeginningPatterns.framePositions(BlockPos.ZERO, axis);
			List<BlockPos> interior = BeginningPatterns.interiorPositions(BlockPos.ZERO, axis);
			assertEquals(14, frame.size());
			assertEquals(6, interior.size());
			Set<BlockPos> all = new HashSet<>(frame);
			assertEquals(14, all.size());
			for (BlockPos ip : interior) {
				assertFalse(all.contains(ip));
			}
		}
	}
}
