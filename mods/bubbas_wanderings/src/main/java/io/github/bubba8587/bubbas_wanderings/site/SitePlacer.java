// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finds a spot for each kind of site, builds it from natural blocks and records it (specs/wanderings/README.md, "Where sites go"). */
public final class SitePlacer {
	/** The lone block, above ground and below. */
	public static final Block LONE_BLOCK = Blocks.MOSSY_COBBLESTONE;
	/** Dig pattern blocks on grass or dirt, on sand, and on a cave floor. */
	public static final List<Block> DIRT_PATTERNS = List.of(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.PACKED_MUD, Blocks.GRAVEL);
	public static final List<Block> SAND_PATTERNS = List.of(Blocks.GRAVEL, Blocks.COARSE_DIRT);
	public static final List<Block> CAVE_PATTERNS = List.of(Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.PACKED_MUD);

	private static final WeightedList<Site.Kind> SURFACE_KINDS = WeightedList.of(List.of(
			new Weighted<>(Site.Kind.LONE_BLOCK, WanderingsTuning.SURFACE_LONE_WEIGHT),
			new Weighted<>(Site.Kind.DIG, WanderingsTuning.SURFACE_DIG_WEIGHT),
			new Weighted<>(Site.Kind.CAMPFIRE, WanderingsTuning.SURFACE_CAMPFIRE_WEIGHT)));
	private static final WeightedList<Site.Kind> CAVE_KINDS = WeightedList.of(List.of(
			new Weighted<>(Site.Kind.LONE_BLOCK, WanderingsTuning.CAVE_LONE_WEIGHT),
			new Weighted<>(Site.Kind.DIG, WanderingsTuning.CAVE_DIG_WEIGHT),
			new Weighted<>(Site.Kind.CAMPFIRE, WanderingsTuning.CAVE_CAMPFIRE_WEIGHT)));

	/** The eight compass points, as x and z steps. */
	private static final int[][] COMPASS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

	private SitePlacer() {
	}

	/** One chunk's surface site: a rolled kind first, then the others, each over a few columns. */
	public static Site surface(WorldGenLevel level, RandomSource random, int baseX, int baseZ) {
		for (Site.Kind kind : order(SURFACE_KINDS.getRandomOrThrow(random))) {
			for (int i = 0; i < WanderingsTuning.COLUMN_TRIES; i++) {
				Site site = surface(level, random, kind, column(baseX, random), column(baseZ, random));
				if (site != null) {
					return site;
				}
			}
		}
		return null;
	}

	/** One chunk's cave site, the same way. */
	public static Site cave(WorldGenLevel level, RandomSource random, int baseX, int baseZ) {
		for (Site.Kind kind : order(CAVE_KINDS.getRandomOrThrow(random))) {
			for (int i = 0; i < WanderingsTuning.COLUMN_TRIES; i++) {
				Site site = cave(level, random, kind, column(baseX, random), column(baseZ, random));
				if (site != null) {
					return site;
				}
			}
		}
		return null;
	}

	/** A surface site of this kind on column (x, z), built and recorded, or null if the column doesn't suit it. */
	public static Site surface(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		BlockPos pos = new BlockPos(x, y, z);
		if (!open(level, pos)) {
			return null;
		}
		BlockState ground = level.getBlockState(pos.below());
		if (!ground.getFluidState().isEmpty()) {
			return null;
		}
		boolean leaves = ground.is(BlockTags.LEAVES);
		boolean solid = !leaves && sturdy(level, pos.below());
		Site site = switch (kind) {
			case LONE_BLOCK -> leaves || solid && (hilltop(level, x, y, z) || ledge(level, x, y, z)) ? lone(level, pos) : null;
			case CAMPFIRE -> solid && hilltop(level, x, y, z) ? campfire(level, random, pos) : null;
			case DIG -> solid ? surfaceDig(level, random, pos) : null;
		};
		return record(level, site);
	}

	/** A cave site of this kind in column (x, z), on a random floor of it, or null. */
	public static Site cave(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
		List<BlockPos> floors = floors(level, x, z);
		if (floors.isEmpty()) {
			return null;
		}
		BlockPos pos = floors.get(random.nextInt(floors.size()));
		boolean tip = stalagmiteTip(level.getBlockState(pos.below()));
		Site site = switch (kind) {
			case LONE_BLOCK -> tip || caveLedge(level, pos) ? lone(level, pos) : null;
			case CAMPFIRE -> !tip && caveMouth(level, pos) ? campfire(level, random, pos) : null;
			case DIG -> tip ? null : caveDig(level, random, pos);
		};
		return record(level, site);
	}

	private static Site record(WorldGenLevel level, Site site) {
		if (site != null) {
			Sites.add(level.getChunk(site.pos()), site);
		}
		return site;
	}

	private static List<Site.Kind> order(Site.Kind first) {
		List<Site.Kind> kinds = new ArrayList<>(List.of(Site.Kind.values()));
		kinds.remove(first);
		kinds.addFirst(first);
		return kinds;
	}

	/** A column far enough inside the chunk that a dig pattern's arms stay in it. */
	private static int column(int base, RandomSource random) {
		int margin = WanderingsTuning.DIG_ARM;
		return base + margin + random.nextInt(16 - 2 * margin);
	}

	private static Site lone(WorldGenLevel level, BlockPos pos) {
		level.setBlock(pos, LONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
		return new Site(Site.Kind.LONE_BLOCK, pos);
	}

	private static Site campfire(WorldGenLevel level, RandomSource random, BlockPos pos) {
		BlockState fire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)
				.setValue(CampfireBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
		level.setBlock(pos, fire, Block.UPDATE_CLIENTS);
		clearPlant(level, pos.above());
		return new Site(Site.Kind.CAMPFIRE, pos);
	}

	/** An X on flat grass, dirt or sand: every cell's ground the same height and a full block under it. */
	private static Site surfaceDig(WorldGenLevel level, RandomSource random, BlockPos pos) {
		int y = pos.getY();
		List<BlockPos> cells = xCells(pos.below());
		boolean sand = false;
		for (BlockPos cell : cells) {
			BlockState ground = level.getBlockState(cell);
			if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cell.getX(), cell.getZ()) != y
					|| !(ground.is(BlockTags.DIRT) || ground.is(BlockTags.GRASS_BLOCKS) || ground.is(BlockTags.SAND)) || !sturdy(level, cell.below())) {
				return null;
			}
			sand |= ground.is(BlockTags.SAND);
		}
		List<Block> patterns = sand ? SAND_PATTERNS : DIRT_PATTERNS;
		BlockState pattern = patterns.get(random.nextInt(patterns.size())).defaultBlockState();
		for (BlockPos cell : cells) {
			level.setBlock(cell, pattern, Block.UPDATE_CLIENTS);
			clearPlant(level, cell.above());
		}
		return new Site(Site.Kind.DIG, pos.below());
	}

	/** An X on a flat cave floor of stone or dirt. */
	private static Site caveDig(WorldGenLevel level, RandomSource random, BlockPos pos) {
		List<BlockPos> cells = xCells(pos.below());
		for (BlockPos cell : cells) {
			BlockState ground = level.getBlockState(cell);
			if (!level.getBlockState(cell.above()).isAir() || !(ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.DIRT) || ground.is(BlockTags.GRASS_BLOCKS))
					|| !sturdy(level, cell) || !sturdy(level, cell.below())) {
				return null;
			}
		}
		BlockState pattern = CAVE_PATTERNS.get(random.nextInt(CAVE_PATTERNS.size())).defaultBlockState();
		for (BlockPos cell : cells) {
			level.setBlock(cell, pattern, Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.DIG, pos.below());
	}

	/** The X's cells around its centre: the centre and each diagonal arm. */
	public static List<BlockPos> xCells(BlockPos centre) {
		List<BlockPos> cells = new ArrayList<>();
		cells.add(centre);
		for (int i = 1; i <= WanderingsTuning.DIG_ARM; i++) {
			cells.add(centre.offset(i, 0, i));
			cells.add(centre.offset(i, 0, -i));
			cells.add(centre.offset(-i, 0, i));
			cells.add(centre.offset(-i, 0, -i));
		}
		return cells;
	}

	/** Higher than or level with the ground all around, and clearly above some of it. */
	private static boolean hilltop(WorldGenLevel level, int x, int y, int z) {
		int r = WanderingsTuning.HILL_RADIUS;
		int lowest = y;
		for (int[] step : COMPASS) {
			int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + step[0] * r, z + step[1] * r);
			if (h > y) {
				return false;
			}
			lowest = Math.min(lowest, h);
		}
		return y - lowest >= WanderingsTuning.HILL_MIN_RISE;
	}

	/** A neighbouring column drops away by at least a ledge's height. */
	private static boolean ledge(WorldGenLevel level, int x, int y, int z) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + d.getStepX(), z + d.getStepZ()) <= y - WanderingsTuning.LEDGE_DROP) {
				return true;
			}
		}
		return false;
	}

	/** A cave floor beside a drop of at least a ledge's height. */
	private static boolean caveLedge(WorldGenLevel level, BlockPos pos) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos side = pos.relative(d);
			boolean drop = true;
			for (int i = 0; i <= WanderingsTuning.LEDGE_DROP && drop; i++) {
				drop = level.getBlockState(side.below(i)).isAir();
			}
			if (drop) {
				return true;
			}
		}
		return false;
	}

	/** A covered floor with open sky a few steps away at the same height, and air all the way there. */
	private static boolean caveMouth(WorldGenLevel level, BlockPos pos) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			for (int k = 1; k <= WanderingsTuning.MOUTH_REACH; k++) {
				BlockPos step = pos.relative(d, k);
				if (!level.getBlockState(step).isAir()) {
					break;
				}
				if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, step.getX(), step.getZ()) <= pos.getY()) {
					return true;
				}
			}
		}
		return false;
	}

	/** Cave floors in a column under the surface: two air blocks over a full block or a stalagmite tip. */
	private static List<BlockPos> floors(WorldGenLevel level, int x, int z) {
		List<BlockPos> floors = new ArrayList<>();
		int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - WanderingsTuning.CAVE_MIN_DEPTH;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
		boolean airAbove = level.getBlockState(pos).isAir();
		for (int y = top - 1; y > level.getMinY(); y--) {
			pos.setY(y);
			boolean air = level.getBlockState(pos).isAir();
			if (air && airAbove) {
				BlockPos below = pos.below();
				BlockState under = level.getBlockState(below);
				if (under.getFluidState().isEmpty() && (sturdy(level, below) || stalagmiteTip(under))) {
					floors.add(pos.immutable());
				}
			}
			airAbove = air;
		}
		return floors;
	}

	private static boolean stalagmiteTip(BlockState state) {
		return state.getBlock() instanceof SpeleothemBlock && state.getValue(SpeleothemBlock.TIP_DIRECTION) == Direction.UP
				&& state.getValue(SpeleothemBlock.THICKNESS) == SpeleothemThickness.TIP;
	}

	private static boolean open(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.canBeReplaced() && state.getFluidState().isEmpty();
	}

	private static boolean sturdy(WorldGenLevel level, BlockPos pos) {
		return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
	}

	/** Grass, flowers or snow on a site's block come off, so the site reads. */
	private static void clearPlant(WorldGenLevel level, BlockPos pos) {
		for (int i = 0; i < 2; i++) {
			BlockState state = level.getBlockState(pos.above(i));
			if (state.isAir() || !state.canBeReplaced() || !state.getFluidState().isEmpty()) {
				return;
			}
			level.setBlock(pos.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}
}
