// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The comparisons behind the jobs (specs/endermen/how-its-built.md, E1): which real block doesn't belong, and where a
 * carried block should go. Each search visits every column within NEAR_RADIUS nearest first, then a few random columns
 * farther out; each column is a handful of block reads (about one for untouched ground). Spots an enderman gave up on
 * ({@code skip}) are passed over.
 */
public final class EndermanWork {
	/** What to do at a spot. */
	public enum Kind {
		/** Take the block there. */
		TAKE,
		/** Jump on the farmland there until it turns back to dirt. */
		TRAMPLE
	}

	public record Found(BlockPos pos, Kind kind) {
	}

	private EndermanWork() {
	}

	/** Every column within NEAR_RADIUS of {@code around}, nearest first, then {@code random} more within {@code radius}. */
	private static Iterable<BlockPos> columns(BlockPos around, RandomSource random, int extra, int radius) {
		List<BlockPos> columns = new ArrayList<>();
		for (BlockPos column : BlockPos.withinBoxByManhattanDistance(around.atY(0), EndermanTuning.NEAR_RADIUS, 0, EndermanTuning.NEAR_RADIUS)) {
			columns.add(column.immutable());
		}
		for (BlockPos column : BlockPos.randomBetweenClosed(random, extra, around.getX() - radius, 0, around.getZ() - radius,
				around.getX() + radius, 0, around.getZ() + radius)) {
			columns.add(column.immutable());
		}
		return columns;
	}

	/** Missing blocks of the unfinished cairns within reach: worth fetching from anywhere (offerings, End blocks). */
	public static Set<Block> wanted(ServerLevel level, BlockPos around) {
		Set<Block> wanted = new HashSet<>();
		for (CairnSite site : CairnSites.near(level, around, EndermanTuning.SITE_WORK_RADIUS)) {
			for (BlockPos pos : site.order()) {
				BlockState want = site.at(pos);
				if (level.isLoaded(pos) && !TerrainKinds.matches(level.getBlockState(pos), want)) {
					wanted.add(want.getBlock());
				}
			}
		}
		return wanted;
	}

	/** A block near {@code around} that doesn't belong (to take) or farmland that should be dirt, or null. */
	public static @Nullable Found findWork(ServerLevel level, BlockPos around, RandomSource random, Set<Block> wanted, Predicate<BlockPos> skip) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (BlockPos column : columns(around, random, EndermanTuning.SCAN_COLUMNS, EndermanTuning.SCAN_RADIUS)) {
			int x = column.getX();
			int z = column.getZ();
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			// From the real top (under leaves, at most SCAN_HEIGHT above the original ground) down to just below the
			// original ground: piles, pillars and walls on it, and its top layer.
			int surface = TargetWorld.surface(level, x, z);
			if (surface == Integer.MIN_VALUE) {
				continue;
			}
			int top = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), surface + EndermanTuning.SCAN_HEIGHT);
			for (int y = top; y >= surface - 1; y--) {
				pos.set(x, y, z);
				Kind kind = skip.test(pos) ? null : judge(level, pos, random, wanted, skip);
				if (kind != null) {
					return new Found(pos.immutable(), kind);
				}
			}
		}
		return null;
	}

	/** What an enderman would do about the block at {@code pos}, or null to leave it. */
	public static @Nullable Kind judge(ServerLevel level, BlockPos pos, RandomSource random, Set<Block> wanted, Predicate<BlockPos> skip) {
		BlockState real = level.getBlockState(pos);
		if (real.isAir()) {
			return null;
		}
		BlockState target = TargetWorld.target(level, pos);
		if (target == null || TerrainKinds.matches(real, target)) {
			return null;
		}
		CairnSite site = CairnSites.covering(level, pos);
		if (site != null && site.at(pos) != null) {
			// Part of the cairn's design: leave it if it is the designed block (its offerings are natural blocks endermen
			// can carry: they used to take a finished cairn's own offerings, so it never stayed complete and lost its
			// vigil; audit 2026-11-16). Something else in the way (grass where its footing goes, a player's block): clear it.
			if (TerrainKinds.matches(real, site.at(pos))) {
				return null;
			}
			return TerrainKinds.clearable(level, pos, real) ? Kind.TAKE : null;
		}
		if (real.is(Blocks.FARMLAND)) {
			return TerrainKinds.family(target) == TerrainKinds.Family.SOIL ? Kind.TRAMPLE : null;
		}
		if (wanted.contains(real.getBlock()) && target.isAir()) {
			// a cairn block lying near its cairn: fetched once it fits
			return readyCairnBlock(level, pos, real, skip) ? Kind.TAKE : null;
		}
		if (!TerrainKinds.liftable(level, pos, real)) {
			return null;
		}
		if (wanted.contains(real.getBlock()) && TerrainKinds.family(real) == null) {
			// A loose natural thing a cairn wants (a flower, a pumpkin): fetch it. Never dig ground out for an offering.
			return Kind.TAKE;
		}
		TerrainKinds.Family family = TerrainKinds.family(real);
		if (family != null) {
			int surface = TargetWorld.surface(level, pos.getX(), pos.getZ());
			if (target.isAir()) {
				// Ground where there was none: a pile, a pillar, a wall of dirt.
				return Kind.TAKE;
			}
			TerrainKinds.Family targetFamily = TerrainKinds.family(target);
			if (targetFamily != null && targetFamily != family && pos.getY() >= surface - 1 && !nearWater(level, pos)) {
				// The wrong material on the top layer (sand where grass was).
				return Kind.TAKE;
			}
			return null;
		}
		if (TerrainKinds.isNatural(real)) {
			// Trees, ores, plants, pumpkins: features the target can't reproduce. Only fetched when a cairn wants them.
			return null;
		}
		int surface = TargetWorld.surface(level, pos.getX(), pos.getZ());
		if (pos.getY() >= surface - 2 && exposed(level, pos) && random.nextFloat() < EndermanTuning.UNNATURAL_CHANCE) {
			return Kind.TAKE;
		}
		return null;
	}

	/**
	 * A block lying where the ground was open that a nearby unwarded cairn can take in now (a builder set it down
	 * when it didn't fit yet), at a spot the enderman hasn't given up on.
	 */
	public static boolean readyCairnBlock(ServerLevel level, BlockPos pos, BlockState real, Predicate<BlockPos> skip) {
		if (real.isAir() || real.hasBlockEntity() || !real.getFluidState().isEmpty() || real.getDestroySpeed(level, pos) < 0.0F
				|| !offCairn(level, pos)) {
			return false;
		}
		BlockState target = TargetWorld.target(level, pos);
		if (target == null || !target.isAir()) {
			return false;
		}
		for (CairnSite site : CairnSites.near(level, pos, EndermanTuning.SITE_WORK_RADIUS)) {
			if (!EndermanWards.isWarded(level, site.origin()) && site.spotFor(level, real, skip) != null) {
				return true;
			}
		}
		return false;
	}

	/** Not a block of any cairn's design, nor resting on one. */
	public static boolean offCairn(ServerLevel level, BlockPos pos) {
		CairnSite site = CairnSites.covering(level, pos);
		CairnSite under = CairnSites.covering(level, pos.below());
		return (site == null || site.at(pos) == null) && (under == null || under.at(pos.below()) == null);
	}

	/**
	 * A spot that needs {@code carried}: a missing block of its home cairn or a cairn near {@code around}, nearest first,
	 * else a hole in the terrain whose original block is in the same family. Null when there's none.
	 */
	public static @Nullable BlockPos destination(ServerLevel level, BlockPos around, @Nullable CairnSite home, BlockState carried, RandomSource random,
			Predicate<BlockPos> skip) {
		List<CairnSite> sites = CairnSites.near(level, around, EndermanTuning.SITE_WORK_RADIUS);
		if (home != null && !sites.contains(home)) {
			sites.add(home);
		}
		sites.sort(Comparator.comparingDouble(s -> s.origin().distSqr(around)));
		for (CairnSite site : sites) {
			if (EndermanWards.isWarded(level, site.origin())) {
				continue;
			}
			BlockPos spot = site.spotFor(level, carried, skip);
			if (spot != null) {
				return spot;
			}
		}
		return hole(level, around, carried, random, skip);
	}

	/** A hole near {@code around} (air where the original terrain was solid, with a floor) that {@code carried} fills. */
	public static @Nullable BlockPos hole(ServerLevel level, BlockPos around, BlockState carried, RandomSource random, Predicate<BlockPos> skip) {
		if (TerrainKinds.family(carried) == null) {
			return null;
		}
		// Ground a player broke nearby that this block fills (EndermanHoles), before a random look round.
		BlockPos known = EndermanHoles.claimFor(level, around, EndermanTuning.FILL_RADIUS * 2, carried, skip);
		if (known != null) {
			return known;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (BlockPos column : columns(around, random, EndermanTuning.FILL_COLUMNS, EndermanTuning.FILL_RADIUS)) {
			BlockPos hole = holeInColumn(level, column.getX(), column.getZ(), carried, pos);
			if (hole != null && !skip.test(hole)) {
				return hole;
			}
		}
		return null;
	}

	/**
	 * The bottom of the hole in this column, if it has one {@code carried} fills: scanning down from the original
	 * surface to the first real block (one block read for untouched ground), the air just above it.
	 */
	public static @Nullable BlockPos holeInColumn(ServerLevel level, int x, int z, BlockState carried, BlockPos.MutableBlockPos pos) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		int surface = TargetWorld.surface(level, x, z);
		if (surface == Integer.MIN_VALUE) {
			return null;
		}
		for (int y = surface; y > surface - EndermanTuning.FILL_DEPTH; y--) {
			pos.set(x, y, z);
			if (!level.getBlockState(pos).isAir()) {
				if (y == surface) {
					return null;
				}
				pos.set(x, y + 1, z);
				return needsFill(level, pos, carried) ? pos.immutable() : null;
			}
		}
		return null;
	}

	/** Whether {@code pos} is a hole {@code carried} should fill now: air, a solid floor, and the target is its family. */
	public static boolean needsFill(ServerLevel level, BlockPos pos, BlockState carried) {
		if (!level.getBlockState(pos).isAir()) {
			return false;
		}
		BlockPos below = pos.below();
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
			return false;
		}
		BlockState target = TargetWorld.target(level, pos);
		return target != null && !target.isAir() && target.getFluidState().isEmpty() && TerrainKinds.fills(carried, target)
				&& CairnSites.covering(level, pos) == null;
	}

	/** What to put at {@code pos} for {@code carried}: the cairn's design, or the original terrain block of its family. */
	public static @Nullable BlockState placement(ServerLevel level, BlockPos pos, BlockState carried) {
		CairnSite site = CairnSites.covering(level, pos);
		BlockState cairn = site == null ? null : site.at(pos);
		if (cairn != null) {
			return cairn.getBlock() == carried.getBlock() && CairnSite.canPlace(level, pos, cairn) ? cairn : null;
		}
		if (needsFill(level, pos, carried)) {
			return TargetWorld.target(level, pos);
		}
		return null;
	}

	private static boolean exposed(ServerLevel level, BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (level.getBlockState(pos.relative(d)).isAir()) {
				return true;
			}
		}
		return false;
	}

	/** A fluid touches one of its six faces. */
	static boolean nearWater(ServerLevel level, BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (!level.getFluidState(pos.relative(d)).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The first hole in column x, z (from the generated surface down FILL_DEPTH) whose original block belongs back: the
	 * enderman carries that block and sets off to deliver it. False when the column has none or isn't ready.
	 */
	static boolean carryToHole(ServerLevel level, net.minecraft.world.entity.monster.Enderman enderman, EndermanMind mind, int x, int z) {
		int surface = TargetWorld.surface(level, x, z);
		if (surface == Integer.MIN_VALUE || !level.hasChunk(x >> 4, z >> 4)) {
			return false;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = surface; y > surface - EndermanTuning.FILL_DEPTH; y--) {
			at.set(x, y, z);
			BlockState target = TargetWorld.target(level, at);
			if (target != null && TerrainKinds.family(target) != null && needsFill(level, at, target)) {
				enderman.setCarriedBlock(target);
				mind.go(EndermanMind.State.DELIVER, at, "arrives with a hole's block");
				return true;
			}
		}
		return false;
	}
}
