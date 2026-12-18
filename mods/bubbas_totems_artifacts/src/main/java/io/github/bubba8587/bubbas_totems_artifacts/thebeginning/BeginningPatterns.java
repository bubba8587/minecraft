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

/** Seeded 14-rune patterns and 5x5 gate coordinates per dimension (specs/totems-artifacts/the-beginning.md). */
public final class BeginningPatterns {
	/** Runes in a pattern. */
	public static final int RUNES = 14;
	/** Frame blocks: 14 rune slots and 2 plain keystones. */
	public static final int FRAME_BLOCKS = 16;
	public static final int WIDTH = 5;
	public static final int HEIGHT = 5;

	/** Rune slots (u, v) in pattern order, round the frame from the bottom-left corner. */
	public static final int[][] RUNE_SLOTS = {
			{0, 0}, {1, 0}, {3, 0}, {4, 0},
			{4, 1}, {4, 2}, {4, 3},
			{4, 4}, {3, 4}, {1, 4}, {0, 4},
			{0, 3}, {0, 2}, {0, 1}
	};

	/** Plain keystones (u, v): bottom and top centre, carvable and uncarved. */
	public static final int[][] KEYSTONES = {
			{2, 0}, {2, 4}
	};

	/** Interior (u, v) coordinates (3x3 = 9 blocks). */
	public static final int[][] INTERIOR = {
			{1, 1}, {2, 1}, {3, 1},
			{1, 2}, {2, 2}, {3, 2},
			{1, 3}, {2, 3}, {3, 3}
	};

	private BeginningPatterns() {
	}

	/** Deterministic 14-rune pattern for a world seed and dimension id. */
	public static int[] pattern(long worldSeed, Identifier dimensionId) {
		long salt = dimensionSalt(dimensionId);
		RandomSource random = RandomSource.create(RandomSupport.mixStafford13(worldSeed ^ salt));
		int[] out = new int[RUNES];
		for (int i = 0; i < RUNES; i++) {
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

	/** World positions of the 14 rune slots (pattern order) given bottom-left corner origin and horizontal axis. */
	public static List<BlockPos> framePositions(BlockPos origin, Direction.Axis axis) {
		return positions(origin, axis, RUNE_SLOTS);
	}

	/** World positions of the 2 keystones. */
	public static List<BlockPos> keystonePositions(BlockPos origin, Direction.Axis axis) {
		return positions(origin, axis, KEYSTONES);
	}

	/** World positions of all 16 frame blocks (rune slots then keystones). */
	public static List<BlockPos> allFramePositions(BlockPos origin, Direction.Axis axis) {
		List<BlockPos> out = new ArrayList<>(FRAME_BLOCKS);
		out.addAll(framePositions(origin, axis));
		out.addAll(keystonePositions(origin, axis));
		return out;
	}

	private static List<BlockPos> positions(BlockPos origin, Direction.Axis axis, int[][] uvs) {
		List<BlockPos> out = new ArrayList<>(uvs.length);
		for (int[] uv : uvs) {
			out.add(at(origin, axis, uv[0], uv[1]));
		}
		return out;
	}

	/** World position of the interior's centre block. */
	public static BlockPos center(BlockPos origin, Direction.Axis axis) {
		return at(origin, axis, WIDTH / 2, HEIGHT / 2);
	}

	/** World positions of the 9 interior portal blocks given bottom-left corner origin and horizontal axis. */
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
	 * Checks whether 14 carved runes (in RUNE_SLOTS order) match the target pattern,
	 * either directly or horizontally mirrored (u -> 4 - u), so gates work regardless of which side the player builds on.
	 */
	public static boolean matches(int[] actual, int[] target) {
		if (actual.length != RUNES || target.length != RUNES) {
			return false;
		}
		boolean direct = true;
		for (int i = 0; i < RUNES; i++) {
			if (actual[i] != target[i]) {
				direct = false;
				break;
			}
		}
		if (direct) {
			return true;
		}
		for (int i = 0; i < RUNES; i++) {
			int mirrored = mirrorSlot(i);
			if (actual[i] != target[mirrored]) {
				return false;
			}
		}
		return true;
	}

	/** Horizontal mirror (u -> 4 - u) of rune slot index i. */
	public static int mirrorSlot(int i) {
		int u = WIDTH - 1 - RUNE_SLOTS[i][0];
		int v = RUNE_SLOTS[i][1];
		for (int j = 0; j < RUNES; j++) {
			if (RUNE_SLOTS[j][0] == u && RUNE_SLOTS[j][1] == v) {
				return j;
			}
		}
		return i;
	}

	/** A frame's horizontal axis when its face looks toward {@code front}. */
	public static Direction.Axis axisFacing(Direction front) {
		return front.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
	}

	/**
	 * Rune slot holding pattern rune {@code i} so the pattern reads left to right from the {@code front} side:
	 * mirrored when the viewer's right runs against u.
	 */
	public static int slotReadFrom(Direction front, int i) {
		return front.getCounterClockWise().getAxisDirection() == Direction.AxisDirection.NEGATIVE ? mirrorSlot(i) : i;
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
