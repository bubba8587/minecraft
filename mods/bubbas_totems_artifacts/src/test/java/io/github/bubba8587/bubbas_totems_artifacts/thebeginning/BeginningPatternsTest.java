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

		int[] mirrored = new int[BeginningPatterns.RUNES];
		for (int i = 0; i < BeginningPatterns.RUNES; i++) {
			mirrored[i] = target[BeginningPatterns.mirrorSlot(i)];
		}
		assertTrue(BeginningPatterns.matches(mirrored, target));

		int[] broken = target.clone();
		broken[0] = (broken[0] + 1) % ChiselTuning.RUNES;
		assertFalse(BeginningPatterns.matches(broken, target));
	}

	@Test
	void frameHas16BlocksOf14RunesAnd2KeystonesRoundA3x3Interior() {
		assertEquals(14, BeginningPatterns.RUNES);
		assertEquals(14, BeginningPatterns.RUNE_SLOTS.length);
		assertEquals(2, BeginningPatterns.KEYSTONES.length);
		assertEquals(16, BeginningPatterns.FRAME_BLOCKS);
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			List<BlockPos> frame = BeginningPatterns.allFramePositions(BlockPos.ZERO, axis);
			List<BlockPos> interior = BeginningPatterns.interiorPositions(BlockPos.ZERO, axis);
			assertEquals(16, frame.size());
			assertEquals(9, interior.size());
			Set<BlockPos> all = new HashSet<>(frame);
			assertEquals(16, all.size());
			for (BlockPos ip : interior) {
				assertFalse(all.contains(ip));
			}
			// Frame plus interior fill the 5x5 square exactly
			all.addAll(interior);
			assertEquals(BeginningPatterns.WIDTH * BeginningPatterns.HEIGHT, all.size());
		}
	}

	@Test
	void keystonesAreCentredAndSelfMirrored() {
		for (int[] k : BeginningPatterns.KEYSTONES) {
			assertEquals(2, k[0]);
			assertEquals(k[0], BeginningPatterns.WIDTH - 1 - k[0]);
		}
		assertEquals(new BlockPos(2, 2, 0), BeginningPatterns.center(BlockPos.ZERO, Direction.Axis.X));
		assertEquals(new BlockPos(0, 2, 2), BeginningPatterns.center(BlockPos.ZERO, Direction.Axis.Z));
	}

	@Test
	void mirrorIsAnInvolutionWithTheExpectedPairs() {
		int[][] pairs = {{0, 3}, {1, 2}, {4, 13}, {5, 12}, {6, 11}, {7, 10}, {8, 9}};
		for (int[] pair : pairs) {
			assertEquals(pair[1], BeginningPatterns.mirrorSlot(pair[0]));
			assertEquals(pair[0], BeginningPatterns.mirrorSlot(pair[1]));
		}
		for (int i = 0; i < BeginningPatterns.RUNES; i++) {
			assertEquals(i, BeginningPatterns.mirrorSlot(BeginningPatterns.mirrorSlot(i)));
			assertTrue(BeginningPatterns.mirrorSlot(i) != i, "no rune slot sits on the centre line");
		}
	}
}
