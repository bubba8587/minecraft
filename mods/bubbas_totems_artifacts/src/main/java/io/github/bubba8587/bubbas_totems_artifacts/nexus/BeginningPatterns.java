// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Deterministic 14-rune patterns for 4x5 Beginning Gates (width 4, height 5, 14 frame blocks). */
public final class BeginningPatterns {
	public static final int FRAME_WIDTH = 4;
	public static final int FRAME_HEIGHT = 5;
	public static final int FRAME_COUNT = 14;

	/** Canonical (u, v) coordinates of the 14 frame blocks: bottom (4), left (3), right (3), top (4). */
	public static final int[][] SLOTS = {
			{ 0, 0 }, { 1, 0 }, { 2, 0 }, { 3, 0 },
			{ 0, 1 }, { 0, 2 }, { 0, 3 },
			{ 3, 1 }, { 3, 2 }, { 3, 3 },
			{ 0, 4 }, { 1, 4 }, { 2, 4 }, { 3, 4 }
	};

	/** Index of each slot's horizontal mirror (u -> 3 - u). */
	private static final int[] MIRROR = {
			3, 2, 1, 0,
			7, 8, 9,
			4, 5, 6,
			13, 12, 11, 10
	};

	private BeginningPatterns() {
	}

	/** Seed-derived 14 runes (0..25) for one dimension slot. */
	public static int[] pattern(long worldSeed, DimensionSlot slot) {
		RandomSource random = RandomSource.create(RandomSupport.mixStafford13(worldSeed ^ slot.salt()));
		int[] runes = new int[FRAME_COUNT];
		for (int i = 0; i < FRAME_COUNT; i++) {
			runes[i] = random.nextInt(ChiselTuning.RUNES);
		}
		return runes;
	}

	/** True when the 14 carved runes match the pattern in normal or horizontally mirrored orientation. */
	public static boolean matches(int[] carved, int[] pattern) {
		if (carved.length != FRAME_COUNT || pattern.length != FRAME_COUNT) {
			return false;
		}
		boolean forward = true;
		boolean mirrored = true;
		for (int i = 0; i < FRAME_COUNT; i++) {
			if (carved[i] != pattern[i]) {
				forward = false;
			}
			if (carved[i] != pattern[MIRROR[i]]) {
				mirrored = false;
			}
			if (!forward && !mirrored) {
				return false;
			}
		}
		return true;
	}

	/** Picks which 5-7 of the 14 frame blocks survive on a weathered ruined gate, rotating by site seed. */
	public static boolean[] ruinedMask(long siteSeed) {
		RandomSource random = RandomSource.create(RandomSupport.mixStafford13(siteSeed ^ 0x52D1E9L));
		int count = BeginningTuning.RUINED_MIN_RUNES + random.nextInt(BeginningTuning.RUINED_MAX_RUNES - BeginningTuning.RUINED_MIN_RUNES + 1);
		int start = random.nextInt(FRAME_COUNT);
		boolean[] mask = new boolean[FRAME_COUNT];
		// Contiguous band plus 1-2 scattered stones so 3 ruined gates reliably cover all 14 slots.
		int band = Math.max(3, count - 2);
		for (int i = 0; i < band; i++) {
			mask[(start + i) % FRAME_COUNT] = true;
		}
		int placed = band;
		while (placed < count) {
			int idx = random.nextInt(FRAME_COUNT);
			if (!mask[idx]) {
				mask[idx] = true;
				placed++;
			}
		}
		return mask;
	}
}
