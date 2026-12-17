// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Seeded 14-rune patterns and 4x5 gate coordinates per dimension (specs/totems-artifacts/the-beginning.md). */
public final class BeginningPatterns {
	public static final int FRAME_SIZE = 14;
	public static final int WIDTH = 4;
	public static final int HEIGHT = 5;

	/** Canonical (u, v) coordinates of the 14 frame blocks around a 4x5 portal. */
	public static final int[][] SLOTS = {
			{0, 0}, {1, 0}, {2, 0}, {3, 0},
			{3, 1}, {3, 2}, {3, 3},
			{3, 4}, {2, 4}, {1, 4}, {0, 4},
			{0, 3}, {0, 2}, {0, 1}
	};

	/** Interior (u, v) coordinates (2x3 = 6 blocks). */
	public static final int[][] INTERIOR = {
			{1, 1}, {2, 1},
			{1, 2}, {2, 2},
			{1, 3}, {2, 3}
	};

	private BeginningPatterns() {
	}

	/** Deterministic 14-rune pattern for a world seed and dimension id. */
	public static int[] pattern(long worldSeed, Identifier dimensionId) {
		long salt = dimensionSalt(dimensionId);
		RandomSource random = RandomSource.create(RandomSupport.mixStafford13(worldSeed ^ salt));
		int[] out = new int[FRAME_SIZE];
		for (int i = 0; i < FRAME_SIZE; i++) {
			out[i] = random.nextInt(ChiselTuning.RUNES);
		}
		return out;
	}

	private static long dimensionSalt(Identifier dimensionId) {
		long h = 0x517CC1B727220A95L;
		String s = dimensionId.toString();
		for (int i = 0; i < s.length(); i++) {
			h = RandomSupport.mixStafford13(h ^ (s.charAt(i) * 0x9E3779B97F4A7C15L));
		}
		return h;
	}

	/** World positions of the 14 frame blocks given bottom-left corner origin and horizontal axis. */
	public static List<BlockPos> framePositions(BlockPos origin, Direction.Axis axis) {
		List<BlockPos> out = new ArrayList<>(FRAME_SIZE);
		for (int[] uv : SLOTS) {
			out.add(at(origin, axis, uv[0], uv[1]));
		}
		return out;
	}

	/** World positions of the 6 interior portal blocks given bottom-left corner origin and horizontal axis. */
	public static List<BlockPos> interiorPositions(BlockPos origin, Direction.Axis axis) {
		List<BlockPos> out = new ArrayList<>(INTERIOR.length);
		for (int[] uv : INTERIOR) {
			out.add(at(origin, axis, uv[0], uv[1]));
		}
		return out;
	}

	/** World position of local (u, v) on a frame anchored at origin along axis. */
	public static BlockPos at(BlockPos origin, Direction.Axis axis, int u, int v) {
		return axis == Direction.Axis.X
				? origin.offset(u, v, 0)
				: origin.offset(0, v, u);
	}

	/**
	 * Checks whether 14 carved runes (in canonical SLOTS order) match the target pattern,
	 * either directly or horizontally mirrored (u -> 3 - u), so gates work regardless of which side the player builds on.
	 */
	public static boolean matches(int[] actual, int[] target) {
		if (actual.length != FRAME_SIZE || target.length != FRAME_SIZE) {
			return false;
		}
		boolean direct = true;
		for (int i = 0; i < FRAME_SIZE; i++) {
			if (actual[i] != target[i]) {
				direct = false;
				break;
			}
		}
		if (direct) {
			return true;
		}
		for (int i = 0; i < FRAME_SIZE; i++) {
			int mirrored = mirrorSlot(i);
			if (actual[i] != target[mirrored]) {
				return false;
			}
		}
		return true;
	}

	/** Horizontal mirror (u -> 3 - u) of slot index i. */
	public static int mirrorSlot(int i) {
		int u = 3 - SLOTS[i][0];
		int v = SLOTS[i][1];
		for (int j = 0; j < FRAME_SIZE; j++) {
			if (SLOTS[j][0] == u && SLOTS[j][1] == v) {
				return j;
			}
		}
		return i;
	}

	/** The two faces perpendicular to a frame's horizontal axis. */
	public static Direction[] facesFor(Direction.Axis axis) {
		return axis == Direction.Axis.X
				? new Direction[] {Direction.NORTH, Direction.SOUTH}
				: new Direction[] {Direction.WEST, Direction.EAST};
	}

	/** Whether a dimension id is one of the playable linkable dimensions in vanilla 26.4. */
	public static boolean isLinkableDimension(Identifier dim) {
		return BeginningTuning.OVERWORLD_ID.equals(dim)
				|| BeginningTuning.NETHER_ID.equals(dim)
				|| BeginningTuning.END_ID.equals(dim);
	}
}
