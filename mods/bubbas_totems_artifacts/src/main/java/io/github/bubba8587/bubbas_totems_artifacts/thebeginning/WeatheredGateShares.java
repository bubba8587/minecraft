// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Which of the 14 Overworld runes a Weathered Ruined Gate keeps, and the gate's geometry (specs/totems-artifacts/the-beginning.md). */
public final class WeatheredGateShares {
	private static final long SALT = 0x5EA7_6A7E_1C0D_E5L;

	private WeatheredGateShares() {
	}

	/** Which half a gate keeps: a checkerboard on its random_spread placement region. */
	public static int half(ChunkPos chunk) {
		int rx = Math.floorDiv(chunk.x(), BeginningTuning.WEATHERED_GATE_SPACING);
		int rz = Math.floorDiv(chunk.z(), BeginningTuning.WEATHERED_GATE_SPACING);
		return (rx + rz) & 1;
	}

	/** The world's half {@code half} (0 or 1): a stretch of the frame ring at a seeded offset, the other half the rest. */
	public static boolean[] halfRunes(long worldSeed, int half) {
		int runes = BeginningPatterns.RUNES;
		int offset = RandomSource.create(RandomSupport.mixStafford13(worldSeed ^ SALT)).nextInt(runes);
		boolean[] in = new boolean[runes];
		for (int i = 0; i < runes; i++) {
			int along = Math.floorMod(i - offset, runes);
			in[i] = (along < BeginningTuning.WEATHERED_GATE_HALF) == (half == 0);
		}
		return in;
	}

	/** Pattern indices (0-13) a gate keeps: all of its half, plus a few stones of the other, by the gate's own seed. */
	public static boolean[] kept(long worldSeed, int half, long gateSeed) {
		boolean[] keep = halfRunes(worldSeed, half & 1);
		int runes = keep.length;
		RandomSource rng = RandomSource.create(RandomSupport.mixStafford13(gateSeed ^ SALT));
		int extra = BeginningTuning.WEATHERED_GATE_MIN_EXTRA
				+ rng.nextInt(BeginningTuning.WEATHERED_GATE_MAX_EXTRA - BeginningTuning.WEATHERED_GATE_MIN_EXTRA + 1);
		// The half's stretch runs on at one end or both; the last extra may stand alone
		int start = 0;
		while (!(keep[start] && !keep[Math.floorMod(start - 1, runes)])) {
			start++;
		}
		int end = Math.floorMod(start + BeginningTuning.WEATHERED_GATE_HALF - 1, runes);
		int before = 0;
		int after = 0;
		for (int n = 0; n < extra; n++) {
			if (n == extra - 1 && extra > 1 && rng.nextBoolean()) {
				int idx;
				do {
					idx = rng.nextInt(runes);
				} while (keep[idx]);
				keep[idx] = true;
			} else if (rng.nextBoolean()) {
				keep[Math.floorMod(start - 1 - before++, runes)] = true;
			} else {
				keep[Math.floorMod(end + 1 + after++, runes)] = true;
			}
		}
		return keep;
	}

	/**
	 * Frame slots (RUNE_SLOTS order) left standing round the kept ones: a kept stone in a side column stands on the stones
	 * below it, and a kept lintel stone hangs from its nearer corner, whose column stands under it. Nothing floats.
	 */
	public static boolean[] standing(boolean[] keepSlot) {
		boolean[] stand = keepSlot.clone();
		for (int s = 0; s < BeginningPatterns.RUNES; s++) {
			if (!keepSlot[s]) {
				continue;
			}
			int u = BeginningPatterns.RUNE_SLOTS[s][0];
			int v = BeginningPatterns.RUNE_SLOTS[s][1];
			int top = BeginningPatterns.HEIGHT - 1;
			int right = BeginningPatterns.WIDTH - 1;
			if (v == top && u > 0 && u < right) {
				u = u < BeginningPatterns.WIDTH / 2 ? 0 : right;
				stand[slotAt(u, v)] = true;
			}
			if (u == 0 || u == right) {
				for (int y = 0; y < v; y++) {
					stand[slotAt(u, y)] = true;
				}
			}
		}
		return stand;
	}

	/** Index in RUNE_SLOTS of frame block (u, v), or -1 for a keystone or a non-frame block. */
	public static int slotAt(int u, int v) {
		for (int s = 0; s < BeginningPatterns.RUNES; s++) {
			if (BeginningPatterns.RUNE_SLOTS[s][0] == u && BeginningPatterns.RUNE_SLOTS[s][1] == v) {
				return s;
			}
		}
		return -1;
	}

	/** World position of (u along the frame, s toward the front, y above the frame's bottom row). */
	public static BlockPos local(BlockPos origin, Direction front, int u, int s, int y) {
		Direction along = BeginningPatterns.axisFacing(front) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
		return origin.relative(along, u).relative(front, s).above(y);
	}

	/** The rune zone: RUNE_CLEARANCE blocks before and behind the frame, across its full width and height. */
	public static List<BlockPos> runeZone(BlockPos origin, Direction front) {
		List<BlockPos> out = new java.util.ArrayList<>();
		for (int s = 1; s <= BeginningTuning.WEATHERED_GATE_RUNE_CLEARANCE; s++) {
			for (int side : new int[] {s, -s}) {
				for (int u = 0; u < BeginningPatterns.WIDTH; u++) {
					for (int v = 0; v < BeginningPatterns.HEIGHT; v++) {
						out.add(local(origin, front, u, side, v));
					}
				}
			}
		}
		return out;
	}

}
