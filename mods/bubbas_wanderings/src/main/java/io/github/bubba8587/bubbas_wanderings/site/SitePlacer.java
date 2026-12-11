// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

/** Finds a spot for each kind of site, builds it from natural blocks and records it (specs/wanderings/sites.md, "Where sites go"). */
public final class SitePlacer {
	/** The lone block, above ground and below. */
	public static final Block LONE_BLOCK = Blocks.MOSSY_COBBLESTONE;
	/** Dig pattern blocks on grass or dirt, on sand, and on a cave floor. */
	public static final List<Block> DIRT_PATTERNS = List.of(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.PACKED_MUD, Blocks.GRAVEL);
	public static final List<Block> SAND_PATTERNS = List.of(Blocks.GRAVEL, Blocks.COARSE_DIRT);
	public static final List<Block> CAVE_PATTERNS = List.of(Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.PACKED_MUD);

	/** Fairy ring plants: one kind of mushroom per ring, or one flower. */
	public static final List<Block> RING_MUSHROOMS = List.of(Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);
	public static final List<Block> RING_FLOWERS = List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.ALLIUM);
	/** Standing stones, trilithons and boulders: weathered natural stone, mostly stone and mossy cobblestone. */
	public static final List<Block> STONES = List.of(Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE);
	public static final List<Block> LINTEL_SLABS = List.of(Blocks.STONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB);
	public static final List<Block> BOULDER_STONES = List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE);
	/** Biomes for surface fairy rings. */
	public static final TagKey<Biome> MUSHROOM_RING_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("has_mushroom_ring"));
	public static final TagKey<Biome> FLOWER_RING_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("has_flower_ring"));

	private static final WeightedList<Site.Kind> SURFACE_KINDS = WeightedList.of(List.of(
			new Weighted<>(Site.Kind.LONE_BLOCK, WanderingsTuning.SURFACE_LONE_WEIGHT),
			new Weighted<>(Site.Kind.DIG, WanderingsTuning.SURFACE_DIG_WEIGHT),
			new Weighted<>(Site.Kind.CAMPFIRE, WanderingsTuning.SURFACE_CAMPFIRE_WEIGHT),
			new Weighted<>(Site.Kind.MUSHROOM_RING, WanderingsTuning.SURFACE_MUSHROOM_RING_WEIGHT),
			new Weighted<>(Site.Kind.FLOWER_RING, WanderingsTuning.SURFACE_FLOWER_RING_WEIGHT),
			new Weighted<>(Site.Kind.STANDING_STONES, WanderingsTuning.SURFACE_STANDING_STONES_WEIGHT),
			new Weighted<>(Site.Kind.TRILITHON, WanderingsTuning.SURFACE_TRILITHON_WEIGHT),
			new Weighted<>(Site.Kind.TWIN_BOULDERS, WanderingsTuning.SURFACE_TWIN_BOULDERS_WEIGHT),
			new Weighted<>(Site.Kind.FLOWER_POTS, WanderingsTuning.SURFACE_FLOWER_POTS_WEIGHT),
			new Weighted<>(Site.Kind.PATTERN, WanderingsTuning.SURFACE_PATTERN_WEIGHT),
			new Weighted<>(Site.Kind.OFFERING_PEDESTALS, WanderingsTuning.SURFACE_OFFERING_WEIGHT),
			new Weighted<>(Site.Kind.RUNE_MONOLITH, WanderingsTuning.SURFACE_MONOLITH_WEIGHT),
			new Weighted<>(Site.Kind.HANGING_BELL, WanderingsTuning.SURFACE_BELL_WEIGHT)));
	private static final WeightedList<Site.Kind> WATER_KINDS = WeightedList.of(List.of(
			new Weighted<>(Site.Kind.LILY_DIVE, WanderingsTuning.WATER_LILY_DIVE_WEIGHT),
			new Weighted<>(Site.Kind.STEPPING_STONES, WanderingsTuning.WATER_STEPPING_STONES_WEIGHT)));
	private static final WeightedList<Site.Kind> CAVE_KINDS = WeightedList.of(List.of(
			new Weighted<>(Site.Kind.LONE_BLOCK, WanderingsTuning.CAVE_LONE_WEIGHT),
			new Weighted<>(Site.Kind.DIG, WanderingsTuning.CAVE_DIG_WEIGHT),
			new Weighted<>(Site.Kind.CAMPFIRE, WanderingsTuning.CAVE_CAMPFIRE_WEIGHT),
			new Weighted<>(Site.Kind.MUSHROOM_RING, WanderingsTuning.CAVE_MUSHROOM_RING_WEIGHT),
			new Weighted<>(Site.Kind.STEPPING_STONES, WanderingsTuning.CAVE_STEPPING_STONES_WEIGHT),
			new Weighted<>(Site.Kind.PATTERN, WanderingsTuning.CAVE_PATTERN_WEIGHT),
			new Weighted<>(Site.Kind.RUNE_PATTERN, WanderingsTuning.CAVE_RUNE_PATTERN_WEIGHT),
			new Weighted<>(Site.Kind.OFFERING_PEDESTALS, WanderingsTuning.CAVE_OFFERING_WEIGHT),
			new Weighted<>(Site.Kind.HANGING_BELL, WanderingsTuning.CAVE_BELL_WEIGHT)));

	/** The eight compass points, as x and z steps. */
	private static final int[][] COMPASS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

	private SitePlacer() {
	}

	/** One chunk's surface site: a rolled kind first, then the others, each over a few columns. */
	public static Site surface(WorldGenLevel level, RandomSource random, int baseX, int baseZ) {
		return surfaceLayer(level, random, SURFACE_KINDS, baseX, baseZ);
	}

	/** One chunk's water site (a lily pad dive or stepping stones), the same way, falling back between the water kinds only. */
	public static Site water(WorldGenLevel level, RandomSource random, int baseX, int baseZ) {
		return surfaceLayer(level, random, WATER_KINDS, baseX, baseZ);
	}

	private static Site surfaceLayer(WorldGenLevel level, RandomSource random, WeightedList<Site.Kind> kinds, int baseX, int baseZ) {
		List<Site.Kind> order = new ArrayList<>(order(kinds, random));
		if (kinds == SURFACE_KINDS && random.nextFloat() < WanderingsTuning.RING_IN_ITS_BIOME_FIRST) {
			// a fairy ring's own biome: that ring first
			int x = baseX + 8;
			int z = baseZ + 8;
			Holder<Biome> biome = level.getBiome(new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z));
			Site.Kind ring = biome.is(FLOWER_RING_BIOMES) ? Site.Kind.FLOWER_RING : biome.is(MUSHROOM_RING_BIOMES) ? Site.Kind.MUSHROOM_RING : null;
			if (ring != null) {
				order.remove(ring);
				order.addFirst(ring);
			}
		}
		for (Site.Kind kind : order) {
			for (int i = 0; i < WanderingsTuning.COLUMN_TRIES; i++) {
				Site site = surface(level, random, kind, column(baseX, kind, random), column(baseZ, kind, random));
				if (site != null) {
					return site;
				}
			}
		}
		return null;
	}

	/** One chunk's cave site, the same way. */
	public static Site cave(WorldGenLevel level, RandomSource random, int baseX, int baseZ) {
		boolean deepOnly = SiteFeatures.crowdsSurface(level, baseX >> 4, baseZ >> 4)
				|| io.github.bubba8587.bubbas_wanderings.structure.Landmarks.nearChunk(level, baseX >> 4, baseZ >> 4);
		for (Site.Kind kind : order(CAVE_KINDS, random)) {
			for (int i = 0; i < WanderingsTuning.COLUMN_TRIES; i++) {
				Site site = cave(level, random, kind, column(baseX, kind, random), column(baseZ, kind, random), deepOnly);
				if (site != null) {
					return site;
				}
			}
		}
		return null;
	}

	/** A surface site of this kind on column (x, z), built and recorded, or null if the column doesn't suit it. */
	public static Site surface(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
		if (!clearOfStructures(level, x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z)) {
			return null;
		}
		return record(level, switch (kind) {
			case LONE_BLOCK, DIG, CAMPFIRE -> marker(level, random, kind, x, z);
			case MUSHROOM_RING, FLOWER_RING -> surfaceRing(level, random, kind, x, z);
			case STANDING_STONES -> standingStones(level, random, x, z);
			case TRILITHON -> trilithon(level, random, x, z);
			case TWIN_BOULDERS -> twinBoulders(level, random, x, z);
			case LILY_DIVE -> lilyDive(level, random, x, z);
			case STEPPING_STONES -> surfaceSteppingStones(level, random, x, z);
			case FLOWER_POTS -> flowerPots(level, random, x, z);
			case PATTERN -> surfacePattern(level, random, x, z);
			case OFFERING_PEDESTALS -> surfaceOfferings(level, random, x, z);
			case RUNE_MONOLITH -> runeMonolith(level, random, x, z);
			case HANGING_BELL -> surfaceBell(level, random, x, z);
			case RUNE_PATTERN, WISHING_WELL, FLAGPOLE, LOOK_THROUGH, GLIDE_ARCH -> null;
		});
	}

	/** A lone block, cold campfire or dig pattern on column (x, z). */
	private static Site marker(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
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
		return switch (kind) {
			case LONE_BLOCK -> leaves || solid && (hilltop(level, x, y, z) || ledge(level, x, y, z)) ? lone(level, pos, surfaceLoneBlock(level, random, pos, leaves)) : null;
			case CAMPFIRE -> solid && hilltop(level, x, y, z) ? campfire(level, random, pos) : null;
			case DIG -> solid ? surfaceDig(level, random, pos) : null;
			default -> null;
		};
	}

	/** A cave site of this kind in column (x, z), on a random floor of it, or null. */
	public static Site cave(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
		return cave(level, random, kind, x, z, false);
	}

	/** The same, with {@code deepOnly} keeping it out of cave mouths and at least CAVE_SURFACE_DEPTH under the surface (a shallow one would crowd surface sites). */
	private static Site cave(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z, boolean deepOnly) {
		int shallowest = deepOnly ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - WanderingsTuning.CAVE_SURFACE_DEPTH : Integer.MAX_VALUE;
		if (kind == Site.Kind.STEPPING_STONES) {
			BlockPos lake = caveLake(level, random, x, z);
			return lake == null || deepOnly && (lake.getY() >= shallowest || caveMouth(level, lake)) ? null : caveAt(level, random, kind, lake);
		}
		List<BlockPos> floors = floors(level, x, z).stream().filter(f -> !deepOnly || f.getY() < shallowest && !caveMouth(level, f)).toList();
		if (floors.isEmpty()) {
			return null;
		}
		if (kind == Site.Kind.HANGING_BELL) {
			for (BlockPos floor : floors) {
				Site bell = caveAt(level, random, kind, floor);
				if (bell != null) {
					return bell;
				}
			}
			return null;
		}
		return caveAt(level, random, kind, floors.get(random.nextInt(floors.size())));
	}

	/** A cave site of this kind on this floor (for stepping stones, this lake surface), built and recorded, or null. */
	public static Site caveAt(WorldGenLevel level, RandomSource random, Site.Kind kind, BlockPos pos) {
		if (!clearOfStructures(level, pos.getX(), pos.getY(), pos.getZ())) {
			return null;
		}
		if (kind == Site.Kind.STEPPING_STONES) {
			return record(level, steppingStones(level, random, pos));
		}
		boolean tip = stalagmiteTip(level.getBlockState(pos.below()));
		Site site = switch (kind) {
			case LONE_BLOCK -> tip || caveLedge(level, pos) ? lone(level, pos, pick(CAVE_LONE_BLOCKS, random)) : null;
			case CAMPFIRE -> !tip && (caveMouth(level, pos) || caveRoom(level, pos)) ? campfire(level, random, pos) : null;
			case DIG -> tip ? null : caveDig(level, random, pos);
			case MUSHROOM_RING -> tip ? null : caveRing(level, random, pos);
			case PATTERN -> tip ? null : cavePattern(level, random, pos);
			case RUNE_PATTERN -> tip ? null : runePattern(level, random, pos);
			case OFFERING_PEDESTALS -> tip ? null : caveOfferings(level, random, pos);
			case HANGING_BELL -> tip ? null : caveBell(level, pos);
			default -> null;
		};
		return record(level, site);
	}

	private static Site record(WorldGenLevel level, Site site) {
		if (site != null) {
			Sites.add(level.getChunk(site.pos()), site);
		}
		return site;
	}

	/** Every kind, each next one rolled by weight from those left. */
	private static List<Site.Kind> order(WeightedList<Site.Kind> kinds, RandomSource random) {
		List<Weighted<Site.Kind>> left = new ArrayList<>(kinds.unwrap());
		List<Site.Kind> order = new ArrayList<>();
		while (!left.isEmpty()) {
			Site.Kind next = WeightedList.of(left).getRandomOrThrow(random);
			left.removeIf(w -> w.value() == next);
			order.add(next);
		}
		return order;
	}

	/** A column far enough inside the chunk that the whole site stays in it. */
	private static int column(int base, Site.Kind kind, RandomSource random) {
		int margin = reach(kind);
		return base + margin + random.nextInt(16 - 2 * margin);
	}

	/** How far a kind's blocks reach from its column. */
	public static int reach(Site.Kind kind) {
		return switch (kind) {
			case LONE_BLOCK, CAMPFIRE, HANGING_BELL -> 1;
			case DIG -> WanderingsTuning.DIG_ARM;
			case MUSHROOM_RING, FLOWER_RING -> WanderingsTuning.FAIRY_RING_RADIUS;
			case STANDING_STONES, OFFERING_PEDESTALS -> WanderingsTuning.STONE_RING_RADIUS;
			case TRILITHON, TWIN_BOULDERS, RUNE_MONOLITH -> 2;
			case LILY_DIVE -> WanderingsTuning.LILY_RING_RADIUS;
			case STEPPING_STONES -> 0;
			case FLOWER_POTS, PATTERN -> 2;
			case RUNE_PATTERN -> WanderingsTuning.RUNE_ROW_MAX / 2 + 1;
			case WISHING_WELL, FLAGPOLE, LOOK_THROUGH, GLIDE_ARCH -> 3;
		};
	}

	private static Site lone(WorldGenLevel level, BlockPos pos, Block block) {
		clearPlant(level, pos);
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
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
		BlockState pattern = pickDifferent(patterns, random, level, cells).defaultBlockState();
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
		BlockState pattern = pickDifferent(CAVE_PATTERNS, random, level, cells).defaultBlockState();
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

	/** A fairy ring around column (x, z) on grass or dirt in a forest, taiga or swamp (mushrooms, on podzol) or a meadow or plains (flowers), following a gentle slope. */
	private static Site surfaceRing(WorldGenLevel level, RandomSource random, Site.Kind kind, int x, int z) {
		boolean mushrooms = kind == Site.Kind.MUSHROOM_RING;
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos centre = surfaceFloor(level, x, z, y, 0);
		if (centre == null || !open(level, centre.above()) || !level.getBiome(centre).is(mushrooms ? MUSHROOM_RING_BIOMES : FLOWER_RING_BIOMES)) {
			return null;
		}
		List<BlockPos> spots = new ArrayList<>();
		for (int[] o : ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			BlockPos spot = surfaceFloor(level, x + o[0], z + o[1], y, WanderingsTuning.GROUND_STEP);
			if (spot == null || !soil(level.getBlockState(spot.below()))) {
				return null;
			}
			spots.add(spot);
		}
		BlockState plant = mushrooms ? pick(RING_MUSHROOMS, random).defaultBlockState() : ringFlower(level, level.getBiome(centre), random, centre);
		for (BlockPos spot : spots) {
			clearPlant(level, spot);
			if (mushrooms && !level.getBlockState(spot.below()).is(BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)) {
				level.setBlock(spot.below(), Blocks.PODZOL.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			level.setBlock(spot, plant, Block.UPDATE_CLIENTS);
		}
		return new Site(kind, centre);
	}

	/** The flower bone meal grows here (the biome's own bone meal flower features), or one of {@link #RING_FLOWERS} if it has none. */
	public static BlockState ringFlower(LevelAccessor level, Holder<Biome> biome, RandomSource random, BlockPos pos) {
		List<BlockState> flowers = new ArrayList<>();
		for (var feature : biome.value().getGenerationSettings().getBoneMealFeatures()) {
			if (feature instanceof SimpleBlockFeature simple) {
				BlockState state = simple.toPlace().value().getState(level, random, pos);
				if (state.getBlock() instanceof FlowerBlock || state.getBlock() instanceof FlowerBedBlock) {
					flowers.add(state);
				}
			}
		}
		return flowers.isEmpty() ? pick(RING_FLOWERS, random).defaultBlockState() : flowers.get(random.nextInt(flowers.size()));
	}

	/** A mushroom ring on a flat cave floor. */
	private static Site caveRing(WorldGenLevel level, RandomSource random, BlockPos centre) {
		List<BlockPos> spots = new ArrayList<>();
		for (int[] o : ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			BlockPos spot = caveFloor(level, centre.offset(o[0], 0, o[1]), 0);
			if (spot == null) {
				return null;
			}
			spots.add(spot);
		}
		BlockState plant = pick(RING_MUSHROOMS, random).defaultBlockState();
		for (BlockPos spot : spots) {
			level.setBlock(spot, plant, Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.MUSHROOM_RING, centre);
	}

	/** A ring of eight pillars around column (x, z), one knocked over (in, out, left or right): its blocks lie in a row from its gap. */
	private static Site standingStones(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		int height = WanderingsTuning.STONE_MIN_HEIGHT + random.nextInt(WanderingsTuning.STONE_MAX_HEIGHT - WanderingsTuning.STONE_MIN_HEIGHT + 1);
		int r = WanderingsTuning.STONE_RING_RADIUS;
		int diagonal = Math.round(r * Mth.SQRT_OF_TWO / 2);
		BlockPos[] ring = new BlockPos[COMPASS.length];
		for (int i = 0; i < COMPASS.length; i++) {
			int[] step = COMPASS[i];
			int out = i % 2 == 0 ? r : diagonal;
			BlockPos base = surfaceFloor(level, x + step[0] * out, z + step[1] * out, y, WanderingsTuning.GROUND_STEP);
			if (base == null || !openColumn(level, base, height + 1)) {
				return null;
			}
			ring[i] = base;
		}
		int start = random.nextInt(4);
		int fallStart = random.nextInt(4);
		int fallen = -1;
		List<BlockPos> lying = null;
		outer:
		for (int t = 0; t < 4; t++) {
			int candidate = 2 * ((start + t) % 4);
			BlockPos gap = ring[candidate];
			for (int d = 0; d < 4; d++) {
				int[] dir = COMPASS[2 * ((fallStart + d) % 4)];
				List<BlockPos> spots = new ArrayList<>();
				for (int k = 1; k <= height; k++) {
					BlockPos spot = surfaceFloor(level, gap.getX() + dir[0] * k, gap.getZ() + dir[1] * k, y, WanderingsTuning.GROUND_STEP);
					if (spot == null || spot.getX() >> 4 != gap.getX() >> 4 || spot.getZ() >> 4 != gap.getZ() >> 4) {
						spots = null;
						break;
					}
					spots.add(spot);
				}
				if (spots != null) {
					fallen = candidate;
					lying = spots;
					break outer;
				}
			}
		}
		if (lying == null) {
			return null;
		}
		BlockPos gap = ring[fallen];
		Stones.Palette palette = Stones.of(level, gap);
		for (int i = 0; i < ring.length; i++) {
			if (i == fallen) {
				continue;
			}
			for (int j = 0; j < height; j++) {
				stone(level, ring[i].above(j), pick(palette.pillars(), random));
			}
		}
		for (BlockPos spot : lying) {
			stone(level, spot, pick(palette.pillars(), random));
		}
		clearPlant(level, gap);
		return new Site(Site.Kind.STANDING_STONES, gap.above(height - 1), gap, lying);
	}

	/** Two pillars a block apart on flat ground, their lintel lying beside them as three blocks or three slabs. */
	private static Site trilithon(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		int height = WanderingsTuning.TRILITHON_HEIGHT;
		boolean firstX = random.nextBoolean();
		int firstSide = random.nextBoolean() ? 2 : -2;
		List<BlockPos> row = null;
		List<BlockPos> lintel = null;
		outer:
		for (boolean alongX : new boolean[] {firstX, !firstX}) {
			List<BlockPos> bases = new ArrayList<>();
			for (int a = -1; a <= 1; a++) {
				BlockPos base = surfaceFloor(level, x + (alongX ? a : 0), z + (alongX ? 0 : a), y, 0);
				if (base == null || !openColumn(level, base, height + 2)) {
					bases = null;
					break;
				}
				bases.add(base);
			}
			if (bases == null) {
				continue;
			}
			for (int side : new int[] {firstSide, -firstSide}) {
				List<BlockPos> spots = new ArrayList<>();
				for (int a = -1; a <= 1; a++) {
					BlockPos spot = surfaceFloor(level, x + (alongX ? a : side), z + (alongX ? side : a), y, WanderingsTuning.GROUND_STEP);
					if (spot == null) {
						spots = null;
						break;
					}
					spots.add(spot);
				}
				if (spots != null) {
					row = bases;
					lintel = spots;
					break outer;
				}
			}
		}
		if (row == null) {
			return null;
		}
		Stones.Palette palette = Stones.of(level, row.get(1));
		for (BlockPos base : List.of(row.getFirst(), row.getLast())) {
			for (int i = 0; i < height; i++) {
				stone(level, base.above(i), pick(palette.pillars(), random));
			}
		}
		boolean slabs = random.nextFloat() < WanderingsTuning.TRILITHON_SLAB_CHANCE;
		Block slab = pick(palette.slabs(), random);
		for (BlockPos spot : lintel) {
			stone(level, spot, slabs ? slab : pick(palette.pillars(), random));
		}
		BlockPos door = row.get(1);
		clearPlant(level, door);
		return new Site(Site.Kind.TRILITHON, door.above(height), door.above(height - 1), lintel);
	}

	/** Two identical boulders (a 2 by 2 with one block on top) a block apart; one is missing a block its twin has. */
	private static Site twinBoulders(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		boolean alongX = random.nextBoolean();
		int[][] cells = {{0, 0}, {1, 0}, {0, 1}, {1, 1}};
		List<BlockPos> twin = new ArrayList<>();
		List<BlockPos> other = new ArrayList<>();
		for (int[] c : cells) {
			for (int start : new int[] {-2, 1}) {
				int a = start + c[0];
				BlockPos base = surfaceFloor(level, x + (alongX ? a : c[1]), z + (alongX ? c[1] : a), y, 0);
				if (base == null || !openColumn(level, base, 2)) {
					return null;
				}
				(start < 0 ? twin : other).add(base);
			}
		}
		int top = random.nextInt(cells.length);
		twin.add(twin.get(top).above());
		other.add(other.get(top).above());
		Stones.Palette palette = Stones.of(level, twin.getFirst());
		Block[] blocks = new Block[twin.size()];
		for (int i = 0; i < blocks.length; i++) {
			blocks[i] = pick(palette.boulders(), random);
		}
		int missing = random.nextInt(cells.length);
		if (missing == top) {
			missing = cells.length;
		}
		boolean flip = random.nextBoolean();
		List<BlockPos> whole = flip ? other : twin;
		List<BlockPos> broken = flip ? twin : other;
		for (int i = 0; i < blocks.length; i++) {
			stone(level, whole.get(i), blocks[i]);
			if (i != missing) {
				stone(level, broken.get(i), blocks[i]);
			}
		}
		clearPlant(level, broken.get(missing));
		return new Site(Site.Kind.TWIN_BOULDERS, broken.get(missing), whole.get(missing));
	}

	/** The ring's cells: offsets whose distance from the middle rounds to the radius. */
	public static List<int[]> ring(int radius) {
		List<int[]> cells = new ArrayList<>();
		BlockPos.betweenClosed(-radius, 0, -radius, radius, 0, radius).forEach(p -> {
			if (Math.round(Math.sqrt(p.getX() * p.getX() + p.getZ() * p.getZ())) == radius) {
				cells.add(new int[] {p.getX(), p.getZ()});
			}
		});
		return cells;
	}

	/** The open block over natural ground in column (x, z), if it is within this many blocks of height y. */
	private static BlockPos surfaceFloor(WorldGenLevel level, int x, int z, int y, int step) {
		int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (Math.abs(h - y) > step) {
			return null;
		}
		BlockPos pos = new BlockPos(x, h, z);
		BlockState ground = level.getBlockState(pos.below());
		boolean natural = soil(ground) || ground.is(BlockTags.SAND) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.TERRACOTTA)
				|| ground.is(Blocks.GRAVEL) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.CALCITE);
		return natural && open(level, pos) && ground.getFluidState().isEmpty() && sturdy(level, pos.below()) ? pos : null;
	}

	/** A cave floor (two air over a full block) at this block's height or up to this many blocks up or down. */
	private static BlockPos caveFloor(WorldGenLevel level, BlockPos pos, int step) {
		for (int dy = -step; dy <= step; dy++) {
			BlockPos p = pos.above(dy);
			if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
					&& level.getBlockState(p.below()).getFluidState().isEmpty() && sturdy(level, p.below())) {
				return p;
			}
		}
		return null;
	}

	private static boolean soil(BlockState ground) {
		return ground.is(BlockTags.DIRT) || ground.is(BlockTags.GRASS_BLOCKS) || ground.is(BlockTags.MOSS_BLOCKS);
	}

	/** Nothing but air or plants for this many blocks up from here. */
	private static boolean openColumn(WorldGenLevel level, BlockPos base, int height) {
		for (int i = 0; i < height; i++) {
			if (!open(level, base.above(i))) {
				return false;
			}
		}
		return true;
	}

	private static void stone(WorldGenLevel level, BlockPos pos, Block block) {
		clearPlant(level, pos);
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		clearPlant(level, pos.above());
	}

	private static <T> T pick(List<T> list, RandomSource random) {
		return list.get(random.nextInt(list.size()));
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
		return plantOrAir(level.getBlockState(pos));
	}

	private static boolean plantOrAir(BlockState state) {
		return state.getFluidState().isEmpty() && (state.canBeReplaced() || state.is(BlockTags.SMALL_FLOWERS)
				|| state.getBlock() instanceof FlowerBedBlock || state.getBlock() instanceof DoublePlantBlock);
	}

	private static boolean sturdy(WorldGenLevel level, BlockPos pos) {
		return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
	}

	/** Grass, flowers or snow on a site's block come off, so the site reads. */
	private static void clearPlant(WorldGenLevel level, BlockPos pos) {
		for (int i = 0; i < 2; i++) {
			BlockState state = level.getBlockState(pos.above(i));
			if (state.isAir() || !plantOrAir(state)) {
				return;
			}
			level.setBlock(pos.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private static Block pickDifferent(List<Block> choices, RandomSource random, WorldGenLevel level, List<BlockPos> cells) {
		List<Block> distinct = new ArrayList<>();
		for (Block choice : choices) {
			boolean used = false;
			for (BlockPos cell : cells) {
				if (level.getBlockState(cell).is(choice)) {
					used = true;
					break;
				}
			}
			if (!used) {
				distinct.add(choice);
			}
		}
		return pick(distinct.isEmpty() ? choices : distinct, random);
	}

	/** Lone blocks above ground (on grass, dirt or stone; on leaves or in snowy places; on sand) and in caves. */
	public static final List<Block> LONE_BLOCKS = List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.SANDSTONE);
	public static final List<Block> COLD_LONE_BLOCKS = List.of(Blocks.MOSSY_COBBLESTONE, Blocks.SANDSTONE);
	public static final List<Block> SAND_LONE_BLOCKS = List.of(Blocks.PACKED_ICE, Blocks.MOSSY_COBBLESTONE);
	public static final List<Block> CAVE_LONE_BLOCKS = List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.SANDSTONE, Blocks.PACKED_ICE);
	/** Rune patterns: walls light enough for a carving to show (not deepslate or tuff). */
	public static final List<Block> RUNE_STONES = List.of(Blocks.STONE, Blocks.ANDESITE, Blocks.GRANITE, Blocks.DIORITE, Blocks.CALCITE);
	/** Stepping stones where the shore isn't stone or sand. */
	public static final List<Block> STEPPING_STONE_BLOCKS = List.of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
	/** Flower pots: the plants a bench's pots hold. */
	public static final List<Block> POTTED_PLANTS = List.of(Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_OXEYE_DAISY,
			Blocks.POTTED_CORNFLOWER, Blocks.POTTED_RED_TULIP, Blocks.POTTED_ALLIUM, Blocks.POTTED_RED_MUSHROOM, Blocks.POTTED_BROWN_MUSHROOM,
			Blocks.POTTED_OAK_SAPLING, Blocks.POTTED_SPRUCE_SAPLING, Blocks.POTTED_BIRCH_SAPLING);
	/** A surface lone block that plainly doesn't belong: packed ice on warm sand, sandstone among trees or snow, mostly mossy cobblestone. */
	private static Block surfaceLoneBlock(WorldGenLevel level, RandomSource random, BlockPos pos, boolean leaves) {
		boolean cold = level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel());
		if (!leaves && !cold && level.getBlockState(pos.below()).is(BlockTags.SAND)) {
			return pick(SAND_LONE_BLOCKS, random);
		}
		return pick(cold || leaves ? COLD_LONE_BLOCKS : LONE_BLOCKS, random);
	}

	/** A cave floor in a room: open this far round it above the floor, and this tall over it. */
	private static boolean caveRoom(WorldGenLevel level, BlockPos pos) {
		for (int i = 0; i < WanderingsTuning.CAVE_ROOM_HEIGHT; i++) {
			if (!level.getBlockState(pos.above(i)).isAir()) {
				return false;
			}
		}
		for (int[] step : COMPASS) {
			for (int k = 1; k <= WanderingsTuning.CAVE_ROOM_REACH; k++) {
				BlockPos p = pos.offset(step[0] * k, 0, step[1] * k);
				if (!level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) {
					return false;
				}
			}
		}
		return true;
	}

	/** Still water: a water source with open air over it. */
	private static boolean stillWater(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.WATER) && state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir();
	}

	/** Blocks of water from this surface block down to a sturdy bed, or 0 if it's deeper than {@code max} or the bed isn't sturdy. */
	private static int depth(WorldGenLevel level, BlockPos top, int max) {
		for (int d = 1; d <= max + 1; d++) {
			BlockPos p = top.below(d);
			if (!level.getBlockState(p).is(Blocks.WATER)) {
				return d <= max && sturdy(level, p) ? d : 0;
			}
		}
		return 0;
	}

	private static boolean seaside(WorldGenLevel level, BlockPos pos) {
		var biome = level.getBiome(pos);
		return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
	}

	/**
	 * A ring of lily pads, a few left out, round open water at column (x, z), away from the sea, never over deep water,
	 * with natural ground high enough to dive from within a sprint-jump of the ring.
	 */
	private static Site lilyDive(WorldGenLevel level, RandomSource random, int x, int z) {
		BlockPos middle = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
		if (!stillWater(level, middle) || depth(level, middle, WanderingsTuning.LILY_MAX_DEPTH) < WanderingsTuning.LILY_MIN_DEPTH) {
			return null;
		}
		int r = WanderingsTuning.LILY_RING_RADIUS;
		int around = r + WanderingsTuning.LILY_JUMP_REACH;
		for (int[] c : new int[][] {{0, 0}, {-around, -around}, {-around, around}, {around, -around}, {around, around}}) {
			if (seaside(level, middle.offset(c[0], 0, c[1]))) {
				return null;
			}
		}
		for (BlockPos p : BlockPos.betweenClosed(middle.offset(-r, 0, -r), middle.offset(r, 0, r))) {
			BlockState water = level.getBlockState(p);
			BlockState above = level.getBlockState(p.above());
			if (!water.is(Blocks.WATER) || !water.getFluidState().isSource() || !(above.isAir() || above.is(Blocks.LILY_PAD))
					|| depth(level, p, WanderingsTuning.LILY_MAX_DEPTH) == 0) {
				return null;
			}
		}
		if (!diveSpot(level, middle)) {
			return null;
		}
		for (BlockPos p : BlockPos.betweenClosed(middle.offset(-r, 1, -r), middle.offset(r, 1, r))) {
			level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		List<int[]> left = new ArrayList<>();
		int pads = 0;
		for (int[] o : ring(r)) {
			if (random.nextFloat() < WanderingsTuning.LILY_PAD_CHANCE) {
				level.setBlock(middle.offset(o[0], 1, o[1]), Blocks.LILY_PAD.defaultBlockState(), Block.UPDATE_CLIENTS);
				pads++;
			} else {
				left.add(o);
			}
		}
		for (; pads < WanderingsTuning.LILY_MIN_PADS && !left.isEmpty(); pads++) {
			int[] o = left.remove(random.nextInt(left.size()));
			level.setBlock(middle.offset(o[0], 1, o[1]), Blocks.LILY_PAD.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.LILY_DIVE, middle);
	}

	/**
	 * Whether natural ground (terrain, not leaves, logs or anything built) stands at least {@link WanderingsTuning#LILY_DIVE_HEIGHT}
	 * blocks over this water surface block, open to stand on, within {@link WanderingsTuning#LILY_JUMP_REACH} blocks across of a ring spot.
	 */
	public static boolean diveSpot(WorldGenLevel level, BlockPos middle) {
		int r = WanderingsTuning.LILY_RING_RADIUS;
		int reach = WanderingsTuning.LILY_JUMP_REACH;
		List<int[]> spots = ring(r);
		for (BlockPos p : BlockPos.betweenClosed(middle.offset(-r - reach, 0, -r - reach), middle.offset(r + reach, 0, r + reach))) {
			int dx = p.getX() - middle.getX();
			int dz = p.getZ() - middle.getZ();
			if (Math.max(Math.abs(dx), Math.abs(dz)) <= r
					|| spots.stream().noneMatch(o -> (dx - o[0]) * (dx - o[0]) + (dz - o[1]) * (dz - o[1]) <= reach * reach)) {
				continue;
			}
			BlockPos top = new BlockPos(p.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) - 1, p.getZ());
			if (level.getBlockState(top).is(Blocks.SNOW)) {
				top = top.below();
			}
			if (top.getY() - middle.getY() >= WanderingsTuning.LILY_DIVE_HEIGHT && terrain(level.getBlockState(top)) && sturdy(level, top)
					&& openColumn(level, top.above(), 2)) {
				return true;
			}
		}
		return false;
	}

	/** Natural ground: soil, sand, gravel, stone, terracotta, clay, snow or ice, as worldgen lays it. */
	private static boolean terrain(BlockState ground) {
		return soil(ground) || ground.is(BlockTags.SAND) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL)
				|| ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.CLAY) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.PACKED_ICE)
				|| ground.is(Blocks.CALCITE) || ground.is(Blocks.DRIPSTONE_BLOCK);
	}

	/** Stepping stones across surface water at column (x, z). */
	private static Site surfaceSteppingStones(WorldGenLevel level, RandomSource random, int x, int z) {
		BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
		return seaside(level, top) ? null : steppingStones(level, random, top);
	}

	/** A cave lake's surface in column (x, z): a random still water surface under the ground, or null. */
	private static BlockPos caveLake(WorldGenLevel level, RandomSource random, int x, int z) {
		List<BlockPos> surfaces = new ArrayList<>();
		int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - WanderingsTuning.CAVE_MIN_DEPTH;
		for (int y = top - 1; y > level.getMinY(); y--) {
			BlockPos p = new BlockPos(x, y, z);
			if (stillWater(level, p) && level.getBlockState(p.above(2)).isAir()) {
				surfaces.add(p);
			}
		}
		return surfaces.isEmpty() ? null : surfaces.get(random.nextInt(surfaces.size()));
	}

	/** A line of stones across the water through this surface block, bank to bank, its stones inside its chunk, one sunk under the surface. */
	private static Site steppingStones(WorldGenLevel level, RandomSource random, BlockPos start) {
		if (!stillWater(level, start)) {
			return null;
		}
		boolean eastFirst = random.nextBoolean();
		for (Direction along : eastFirst ? List.of(Direction.EAST, Direction.SOUTH) : List.of(Direction.SOUTH, Direction.EAST)) {
			Site site = steppingStones(level, random, start, along);
			if (site != null) {
				return site;
			}
		}
		return null;
	}

	private static Site steppingStones(WorldGenLevel level, RandomSource random, BlockPos start, Direction along) {
		int max = WanderingsTuning.STEPPING_MAX_WIDTH;
		BlockPos from = start;
		for (int i = 0; i <= max && stillWater(level, from.relative(along.getOpposite())); i++) {
			from = from.relative(along.getOpposite());
		}
		BlockPos bankA = from.relative(along.getOpposite());
		List<BlockPos> water = new ArrayList<>();
		BlockPos p = from;
		while (stillWater(level, p) && water.size() <= max) {
			water.add(p);
			p = p.relative(along);
		}
		BlockPos bankB = p;
		if (water.size() < WanderingsTuning.STEPPING_MIN_WIDTH || water.size() > max || !bank(level, bankA) || !bank(level, bankB)) {
			return null;
		}
		for (BlockPos w : water) {
			if (depth(level, w, WanderingsTuning.STEPPING_MAX_DEPTH) == 0) {
				return null;
			}
		}
		List<BlockPos> stones = new ArrayList<>();
		for (int k = 1; k <= water.size() - 2; k += WanderingsTuning.STEPPING_SPACING) {
			stones.add(water.get(k));
		}
		int chunkX = start.getX() >> 4;
		int chunkZ = start.getZ() >> 4;
		if (stones.size() < 3 || stones.stream().anyMatch(s -> s.getX() >> 4 != chunkX || s.getZ() >> 4 != chunkZ)) {
			return null;
		}
		Block stone = steppingStone(level, random, bankA, bankB);
		int gap = 1 + random.nextInt(stones.size() - 2);
		for (int i = 0; i < stones.size(); i++) {
			BlockPos s = stones.get(i);
			int d = depth(level, s, WanderingsTuning.STEPPING_MAX_DEPTH);
			if (i == gap && d == 1) {
				level.setBlock(s.below(), stone.defaultBlockState(), Block.UPDATE_CLIENTS);
			} else {
				for (int k = i == gap ? 1 : 0; k < d; k++) {
					level.setBlock(s.below(k), stone.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		return new Site(Site.Kind.STEPPING_STONES, stones.get(gap), stones.get(gap - 1));
	}

	/** A bank: natural ground level with the water's surface or a block above it, open over it. */
	private static boolean bank(WorldGenLevel level, BlockPos pos) {
		for (int up = 0; up <= 1; up++) {
			BlockPos p = pos.above(up);
			BlockState ground = level.getBlockState(p);
			if ((soil(ground) || ground.is(BlockTags.SAND) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL)) && sturdy(level, p)
					&& open(level, p.above())) {
				return true;
			}
		}
		return false;
	}

	/** Stones that match the shore: its own stone, red sandstone by red sand or terracotta, sandstone by sand, else stone, cobblestone or mossy cobblestone. */
	private static Block steppingStone(WorldGenLevel level, RandomSource random, BlockPos bankA, BlockPos bankB) {
		for (BlockPos bank : List.of(bankA, bankB, bankA.above(), bankB.above())) {
			BlockState ground = level.getBlockState(bank);
			if (ground.is(BlockTags.BASE_STONE_OVERWORLD)) {
				return ground.getBlock();
			}
			if (ground.is(Blocks.RED_SAND) || ground.is(BlockTags.TERRACOTTA)) {
				return Blocks.RED_SANDSTONE;
			}
			if (ground.is(BlockTags.SAND)) {
				return Blocks.SANDSTONE;
			}
		}
		return pick(STEPPING_STONE_BLOCKS, random);
	}

	/** A little wooden bench (upside-down stair legs, top slabs between) on flat ground, out of villages, its pots one plant but one. */
	private static Site flowerPots(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		boolean alongX = random.nextBoolean();
		Direction forward = alongX ? Direction.EAST : Direction.SOUTH;
		int pots = WanderingsTuning.BENCH_MIN_POTS + random.nextInt(WanderingsTuning.BENCH_MAX_POTS - WanderingsTuning.BENCH_MIN_POTS + 1);
		List<BlockPos> cells = new ArrayList<>();
		for (int a = -1; a <= pots - 2; a++) {
			BlockPos cell = surfaceFloor(level, x + (alongX ? a : 0), z + (alongX ? 0 : a), y, 0);
			if (cell == null || !openColumn(level, cell, 2)) {
				return null;
			}
			cells.add(cell);
		}
		if (seaside(level, cells.getFirst())) {
			return null;
		}
		BlockPos first = cells.getFirst();
		Woods.Wood wood = Woods.of(level.getBiome(first), level.getBiome(first).value().coldEnoughToSnow(first, level.getSeaLevel()));
		BlockState plant = pick(POTTED_PLANTS, random).defaultBlockState();
		int odd = random.nextInt(cells.size());
		BlockState oddPlant = Blocks.FLOWER_POT.defaultBlockState();
		if (random.nextFloat() >= WanderingsTuning.BENCH_EMPTY_CHANCE) {
			while (oddPlant.is(Blocks.FLOWER_POT) || oddPlant.is(plant.getBlock())) {
				oddPlant = pick(POTTED_PLANTS, random).defaultBlockState();
			}
		}
		for (int i = 0; i < cells.size(); i++) {
			BlockPos cell = cells.get(i);
			boolean end = i == 0 || i == cells.size() - 1;
			BlockState seat = end
					? wood.stairs().defaultBlockState().setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.FACING, i == 0 ? forward.getOpposite() : forward)
					: wood.slab().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
			clearPlant(level, cell);
			level.setBlock(cell, seat, Block.UPDATE_CLIENTS);
			level.setBlock(cell.above(), i == odd ? oddPlant : plant, Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.FLOWER_POTS, cells.getFirst().above(), cells.getLast().above());
	}

	/** Whether a small site at this height in this column's chunk keeps out of villages, cairn sites and every other structure's pieces. */
	public static boolean clearOfStructures(WorldGenLevel level, int x, int y, int z) {
		if (io.github.bubba8587.bubbas_reworked_mobs.api.Endermen.nearCairnCandidate(level.getLevel(), x, z, WanderingsTuning.CAIRN_MARGIN)) {
			return false;
		}
		var references = level.getChunk(x >> 4, z >> 4).getAllReferences();
		if (references.isEmpty()) {
			return true;
		}
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		int m = WanderingsTuning.STRUCTURE_MARGIN;
		int baseX = x & ~15;
		int baseZ = z & ~15;
		BoundingBox around = new BoundingBox(baseX - m, y - m, baseZ - m, baseX + 15 + m, y + m, baseZ + 15 + m);
		for (var entry : references.entrySet()) {
			if (entry.getValue().isEmpty()) {
				continue;
			}
			if (structures.wrapAsHolder(entry.getKey()).is(StructureTags.VILLAGE)) {
				return false;
			}
			for (long ref : entry.getValue()) {
				StructureStart start = level.getChunk(ChunkPos.getX(ref), ChunkPos.getZ(ref), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey());
				if (start != null && start.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().intersects(around))) {
					return false;
				}
			}
		}
		return true;
	}

	/** A pattern laid into flat grass, dirt or sand round column (x, z). */
	private static Site surfacePattern(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		boolean diamond = random.nextBoolean();
		List<BlockPos> shape = patternShape(new BlockPos(x, y - 1, z), diamond);
		boolean sand = false;
		for (BlockPos cell : shape) {
			BlockState ground = level.getBlockState(cell);
			if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cell.getX(), cell.getZ()) != y
					|| !(soil(ground) || ground.is(BlockTags.SAND)) || !ground.getFluidState().isEmpty() || !sturdy(level, cell.below())) {
				return null;
			}
			sand |= ground.is(BlockTags.SAND);
		}
		return pattern(level, random, shape, pickDifferent(sand ? SAND_PATTERNS : DIRT_PATTERNS, random, level, shape), true);
	}

	/** A pattern laid into a flat cave floor of stone or dirt. */
	private static Site cavePattern(WorldGenLevel level, RandomSource random, BlockPos pos) {
		boolean diamond = random.nextBoolean();
		List<BlockPos> shape = patternShape(pos.below(), diamond);
		for (BlockPos cell : shape) {
			BlockState ground = level.getBlockState(cell);
			if (!level.getBlockState(cell.above()).isAir() || !(ground.is(BlockTags.BASE_STONE_OVERWORLD) || soil(ground))
					|| !sturdy(level, cell) || !sturdy(level, cell.below())) {
				return null;
			}
		}
		return pattern(level, random, shape, pickDifferent(CAVE_PATTERNS, random, level, shape), false);
	}

	/** The pattern's cells, row by row: a square of the pattern's size round this block. */
	public static List<BlockPos> patternCells(BlockPos centre) {
		int n = WanderingsTuning.PATTERN_SIZE;
		List<BlockPos> cells = new ArrayList<>();
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++) {
				cells.add(centre.offset(i - n / 2, 0, j - n / 2));
			}
		}
		return cells;
	}

	/** The shape's cells only: a diamond of 8 or a plus of 9 in the pattern's square. */
	private static List<BlockPos> patternShape(BlockPos centre, boolean diamond) {
		int half = WanderingsTuning.PATTERN_SIZE / 2;
		List<BlockPos> shape = new ArrayList<>();
		for (int dj = -half; dj <= half; dj++) {
			for (int di = -half; di <= half; di++) {
				if (diamond ? Math.abs(di) + Math.abs(dj) == half : di == 0 || dj == 0) {
					shape.add(centre.offset(di, 0, dj));
				}
			}
		}
		return shape;
	}

	/** Lays a sparse shape (a diamond or a plus) of one ground block into the ground, one of its cells left as plain ground; its ref is a laid cell. */
	private static Site pattern(WorldGenLevel level, RandomSource random, List<BlockPos> shape, Block block, boolean surface) {
		int odd = random.nextInt(shape.size());
		int ref = (odd + 1) % shape.size();
		for (int k = 0; k < shape.size(); k++) {
			if (k == odd) {
				continue;
			}
			BlockPos cell = shape.get(k);
			if (surface) {
				clearPlant(level, cell.above());
			}
			level.setBlock(cell, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.PATTERN, shape.get(odd), shape.get(ref));
	}

	/** A row or grid of chisel runes on a natural stone wall beside this cave floor, repeating, one face left blank. */
	private static Site runePattern(WorldGenLevel level, RandomSource random, BlockPos floor) {
		RuneLink.Carvings runes = RuneLink.get();
		if (runes == null) {
			return null;
		}
		boolean grid = random.nextFloat() < WanderingsTuning.RUNE_GRID_CHANCE;
		int rows = grid ? 2 + random.nextInt(WanderingsTuning.RUNE_GRID_MAX_ROWS - 1) : 1;
		int columns = grid ? WanderingsTuning.RUNE_GRID_COLUMNS
				: WanderingsTuning.RUNE_ROW_MIN + random.nextInt(WanderingsTuning.RUNE_ROW_MAX - WanderingsTuning.RUNE_ROW_MIN + 1);
		int bottom = rows == 3 ? 0 : 1;
		int start = random.nextInt(4);
		for (int t = 0; t < 4; t++) {
			Direction in = Direction.from2DDataValue((start + t) % 4);
			Direction face = in.getOpposite();
			Direction across = in.getClockWise();
			BlockPos[][] cells = new BlockPos[rows][columns];
			boolean fits = true;
			for (int r = 0; r < rows && fits; r++) {
				for (int c = 0; c < columns && fits; c++) {
					BlockPos cell = floor.relative(in).relative(across, c - columns / 2).above(bottom + r);
					fits = RUNE_STONES.contains(level.getBlockState(cell).getBlock()) && runes.carvable(level, cell)
							&& level.getBlockState(cell.relative(face)).isAir();
					cells[r][c] = cell;
				}
			}
			if (!fits) {
				continue;
			}
			int maxPeriod = rows == 1 ? Math.min(WanderingsTuning.RUNE_MAX_PERIOD, columns - 2) : Math.min(WanderingsTuning.RUNE_MAX_PERIOD, columns);
			int period = WanderingsTuning.RUNE_MIN_PERIOD + random.nextInt(Math.max(1, maxPeriod - WanderingsTuning.RUNE_MIN_PERIOD + 1));
			int[] glyphs = new int[period];
			for (int i = 0; i < period; i++) {
				int g;
				do {
					g = random.nextInt(runes.runes());
				} while (contains(glyphs, i, g));
				glyphs[i] = g;
			}
			int shift = grid && random.nextBoolean() ? 1 : 0;
			int br = random.nextInt(rows);
			int bc = random.nextInt(columns);
			if (rows == 1 && bc - period < 0 && bc + period >= columns) {
				bc = columns - 1;
			}
			int phase = Math.floorMod(bc + br * shift, period);
			BlockPos blank = cells[br][bc];
			BlockPos ref = null;
			for (int r = 0; r < rows; r++) {
				for (int c = 0; c < columns; c++) {
					if ((r != br || c != bc) && Math.floorMod(c + r * shift, period) == phase && (ref == null || cells[r][c].distSqr(blank) < ref.distSqr(blank))) {
						ref = cells[r][c];
					}
				}
			}
			if (ref == null) {
				return null;
			}
			for (int r = 0; r < rows; r++) {
				for (int c = 0; c < columns; c++) {
					if (r != br || c != bc) {
						runes.carve(level.getChunk(cells[r][c]), cells[r][c], face, glyphs[Math.floorMod(c + r * shift, period)]);
					}
				}
			}
			return new Site(Site.Kind.RUNE_PATTERN, blank, ref, face);
		}
		return null;
	}

	private static boolean contains(int[] values, int count, int value) {
		for (int i = 0; i < count; i++) {
			if (values[i] == value) {
				return true;
			}
		}
		return false;
	}

	/** Spaced-out pedestal layouts (3 or 4 pedestals, all within Site.REACH = 3 of centre). */
	private static final List<int[][]> PEDESTAL_LAYOUTS = List.of(
			new int[][] {{0, -2}, {-2, 1}, {2, 1}},
			new int[][] {{-2, 0}, {0, 0}, {2, 0}},
			new int[][] {{0, -2}, {0, 0}, {0, 2}},
			new int[][] {{0, -2}, {2, 0}, {0, 2}, {-2, 0}},
			new int[][] {{-3, 0}, {-1, 0}, {1, 0}, {3, 0}},
			new int[][] {{0, -3}, {0, -1}, {0, 1}, {0, 3}});

	private static final List<Block> SURFACE_BLOCK_OFFERINGS = List.of(Blocks.MELON, Blocks.PUMPKIN, Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.HAY_BLOCK);
	private static final List<net.minecraft.world.item.Item> SURFACE_ITEM_OFFERINGS = List.of(
			net.minecraft.world.item.Items.APPLE, net.minecraft.world.item.Items.SWEET_BERRIES,
			net.minecraft.world.item.Items.HONEYCOMB, net.minecraft.world.item.Items.MELON_SLICE);
	private static final List<Block> CAVE_BLOCK_OFFERINGS = List.of(Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM);

	/** Three or four spaced-out biome-stone pedestals on flat ground with matching offerings, one bare. */
	private static Site surfaceOfferings(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos centre = surfaceFloor(level, x, z, y, 0);
		if (centre == null || seaside(level, centre) || !openColumn(level, centre, 3)) {
			return null;
		}
		int[][] layout = pick(PEDESTAL_LAYOUTS, random);
		List<BlockPos> bases = new ArrayList<>();
		for (int[] o : layout) {
			BlockPos base = surfaceFloor(level, x + o[0], z + o[1], y, WanderingsTuning.GROUND_STEP);
			if (base == null || !openColumn(level, base, 2)) {
				return null;
			}
			bases.add(base);
		}
		Stones.Palette palette = Stones.of(level, centre);
		return buildOfferings(level, random, centre, bases, palette.pillars(), false);
	}

	/** Three or four spaced-out stone pedestals on a flat cave floor with matching offerings, one bare. */
	private static Site caveOfferings(WorldGenLevel level, RandomSource random, BlockPos centre) {
		int[][] layout = pick(PEDESTAL_LAYOUTS, random);
		List<BlockPos> bases = new ArrayList<>();
		for (int[] o : layout) {
			BlockPos base = caveFloor(level, centre.offset(o[0], 0, o[1]), 0);
			if (base == null || !level.getBlockState(base.above()).isAir()) {
				return null;
			}
			bases.add(base);
		}
		return buildOfferings(level, random, centre, bases, STONES, true);
	}

	private static Site buildOfferings(WorldGenLevel level, RandomSource random, BlockPos centre, List<BlockPos> bases, List<Block> stones, boolean cave) {
		int bare = random.nextInt(bases.size());
		boolean placeBlock = random.nextBoolean();
		Block offeredBlock = placeBlock ? pick(cave ? CAVE_BLOCK_OFFERINGS : SURFACE_BLOCK_OFFERINGS, random) : null;
		net.minecraft.world.item.Item offeredItem = placeBlock ? null : (cave ? net.minecraft.world.item.Items.GLOW_BERRIES : pick(SURFACE_ITEM_OFFERINGS, random));
		List<BlockPos> spots = new ArrayList<>();
		for (int i = 0; i < bases.size(); i++) {
			BlockPos base = bases.get(i);
			stone(level, base, pick(stones, random));
			BlockPos top = base.above();
			spots.add(top);
			if (i == bare) {
				continue;
			}
			if (offeredBlock != null) {
				level.setBlock(top, offeredBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
			} else {
				Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
				io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.placeDisplay(level, top, facing, new net.minecraft.world.item.ItemStack(offeredItem));
			}
		}
		return new Site(Site.Kind.OFFERING_PEDESTALS, centre, centre, spots);
	}

	/** Twin 6-block biome-stone monoliths 3 or 4 apart, carved on 2 or 3 open-air sides, optionally rotated or vertically flipped, one blank. */
	private static Site runeMonolith(WorldGenLevel level, RandomSource random, int x, int z) {
		RuneLink.Carvings runes = RuneLink.get();
		if (runes == null) {
			return null;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		int h = WanderingsTuning.MONOLITH_HEIGHT;
		boolean alongX = random.nextBoolean();
		int apart = WanderingsTuning.MONOLITH_MIN_APART + random.nextInt(WanderingsTuning.MONOLITH_MAX_APART - WanderingsTuning.MONOLITH_MIN_APART + 1);
		int lo = -(apart / 2);
		int hi = lo + apart;
		BlockPos a = surfaceFloor(level, x + (alongX ? lo : 0), z + (alongX ? 0 : lo), y, 0);
		BlockPos b = surfaceFloor(level, x + (alongX ? hi : 0), z + (alongX ? 0 : hi), y, 0);
		if (a == null || b == null || !openColumn(level, a, h) || !openColumn(level, b, h)) {
			return null;
		}
		boolean flipSwap = random.nextBoolean();
		BlockPos refBase = flipSwap ? b : a;
		BlockPos twinBase = flipSwap ? a : b;
		Direction baseFace = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		int sideCount = 2 + random.nextInt(2);
		List<Direction> faces = new ArrayList<>();
		for (int s = 0; s < sideCount; s++) {
			faces.add(baseFace);
			baseFace = baseFace.getClockWise();
		}
		int mode = random.nextInt(3); // 0: direct, 1: rotated 90 deg, 2: vertically flipped
		int minY = WanderingsTuning.MONOLITH_RUNE_MIN_Y;
		int maxY = WanderingsTuning.MONOLITH_RUNE_MAX_Y;
		int rows = maxY - minY + 1;
		int blankSide = random.nextInt(sideCount);
		int blankRow = random.nextInt(rows);
		for (Direction rf : faces) {
			Direction tf = mode == 1 ? rf.getClockWise() : rf;
			for (int r = minY; r <= maxY; r++) {
				if (!open(level, refBase.above(r).relative(rf)) || !open(level, twinBase.above(r).relative(tf))) {
					return null;
				}
			}
		}
		Stones.Palette palette = Stones.of(level, a);
		for (int i = 0; i < h; i++) {
			Block block = pick(palette.pillars(), random);
			stone(level, a.above(i), block);
			stone(level, b.above(i), block);
		}
		BlockPos blankPos = null;
		BlockPos refPos = null;
		Direction blankFace = null;
		Direction refFace = null;
		for (int s = 0; s < sideCount; s++) {
			Direction rf = faces.get(s);
			Direction tf = mode == 1 ? rf.getClockWise() : rf;
			for (int r = 0; r < rows; r++) {
				int glyph = random.nextInt(runes.runes());
				int refY = minY + r;
				int twinY = mode == 2 ? maxY - r : refY;
				BlockPos rp = refBase.above(refY);
				BlockPos tp = twinBase.above(twinY);
				runes.carve(level.getChunk(rp), rp, rf, glyph);
				if (s == blankSide && r == blankRow) {
					blankPos = tp;
					refPos = rp;
					blankFace = tf;
					refFace = rf;
				} else {
					runes.carve(level.getChunk(tp), tp, tf, glyph);
				}
			}
		}
		return blankPos == null ? null : new Site(Site.Kind.RUNE_MONOLITH, blankPos, refPos, blankFace, List.of(refPos.relative(refFace)));
	}

	/** A bell chained under an underground cave roof (never a cave mouth) over a tall open column. */
	private static Site caveBell(WorldGenLevel level, BlockPos floor) {
		if (caveMouth(level, floor)) {
			return null;
		}
		BlockPos ceiling = null;
		for (int dy = 1; dy <= WanderingsTuning.BELL_CAVE_MAX_HEIGHT; dy++) {
			BlockPos p = floor.above(dy);
			if (!level.getBlockState(p).isAir()) {
				if (level.getBlockState(p).isFaceSturdy(level, p, Direction.DOWN)) {
					ceiling = p;
				}
				break;
			}
		}
		if (ceiling == null) {
			return null;
		}
		return hang(level, ceiling);
	}

	/** Hangs a bell under this ceiling block on the longest chain that fits, or null. */
	public static @Nullable Site hang(WorldGenLevel level, BlockPos ceiling) {
		for (int chain = WanderingsTuning.BELL_CHAIN_MAX; chain >= 0; chain--) {
			BlockPos bellPos = hangSpot(level, ceiling, chain);
			if (bellPos != null) {
				for (int i = 1; i <= chain; i++) {
					level.setBlock(ceiling.below(i), Blocks.IRON_CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				BlockState bell = Blocks.BELL.defaultBlockState()
						.setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING);
				level.setBlock(bellPos, bell, Block.UPDATE_CLIENTS);
				return new Site(Site.Kind.HANGING_BELL, bellPos);
			}
		}
		return null;
	}

	/** Where a bell hangs under this ceiling on `chain` links: a 3x3 roof (this level or one up) and a clear 3x3 column below, or null. */
	public static @Nullable BlockPos hangSpot(BlockGetter level, BlockPos ceiling, int chain) {
		for (BlockPos top : BlockPos.betweenClosed(ceiling.offset(-1, 0, -1), ceiling.offset(1, 0, 1))) {
			BlockState state = level.getBlockState(top);
			boolean roof = state.isFaceSturdy(level, top, Direction.DOWN)
					|| state.getCollisionShape(level, top).isEmpty() && level.getBlockState(top.above()).isFaceSturdy(level, top.above(), Direction.DOWN);
			if (!roof || top.equals(ceiling) && !state.isFaceSturdy(level, top, Direction.DOWN)) {
				return null;
			}
		}
		BlockPos bell = ceiling.below(1 + chain);
		for (BlockPos p : BlockPos.betweenClosed(bell.offset(-1, -WanderingsTuning.BELL_CLEAR_DEPTH, -1), bell.offset(1, chain, 1))) {
			if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) {
				return null;
			}
		}
		return bell.immutable();
	}

	/** Whether open sky lies a couple of blocks to some side: an overhang, not a cave. */
	private static boolean openSide(WorldGenLevel level, BlockPos air) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos side = air.relative(d, 2);
			if (level.getBlockState(air.relative(d)).isAir() && level.getBlockState(side).isAir()
					&& side.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, side.getX(), side.getZ())) {
				return true;
			}
		}
		return false;
	}

	/** A rare surface bell: under a high-Y overhang, on a high ridge/summit, or beside a single flower or wooden chair. */
	private static Site surfaceBell(WorldGenLevel level, RandomSource random, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (y >= WanderingsTuning.BELL_SURFACE_MIN_Y) {
			// Check for a natural overhang below the surface in this column
			for (int cy = y - 2; cy >= y - WanderingsTuning.BELL_OVERHANG_DEPTH && cy > level.getMinY() + 4; cy--) {
				BlockPos p = new BlockPos(x, cy, z);
				if (level.getBlockState(p).isFaceSturdy(level, p, Direction.DOWN) && openSide(level, p.below(2))) {
					Site hung = hang(level, p);
					if (hung != null) {
						return hung;
					}
				}
			}
		}
		// Otherwise only on high ground (flagpole-like) or very rarely on flat ground beside a single flower or chair
		boolean high = y >= WanderingsTuning.BELL_SURFACE_MIN_Y && hilltop(level, x, y, z);
		if (!high && random.nextFloat() >= WanderingsTuning.BELL_FLAT_CHANCE) {
			return null;
		}
		BlockPos base = surfaceFloor(level, x, z, y, 0);
		if (base == null || seaside(level, base) || !openColumn(level, base, 2)) {
			return null;
		}
		Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		BlockPos beside = surfaceFloor(level, x + side.getStepX(), z + side.getStepZ(), y, 0);
		if (beside == null || !open(level, beside)) {
			return null;
		}
		BlockState bell = Blocks.BELL.defaultBlockState()
				.setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.FLOOR)
				.setValue(net.minecraft.world.level.block.BellBlock.FACING, side);
		clearPlant(level, base);
		level.setBlock(base, bell, Block.UPDATE_CLIENTS);
		clearPlant(level, beside);
		if (random.nextBoolean() && soil(level.getBlockState(beside.below()))) {
			level.setBlock(beside, ringFlower(level, level.getBiome(beside), random, beside), Block.UPDATE_CLIENTS);
		} else {
			Woods.Wood wood = Woods.of(level.getBiome(beside), level.getBiome(beside).value().coldEnoughToSnow(beside, level.getSeaLevel()));
			level.setBlock(beside, wood.stairs().defaultBlockState().setValue(StairBlock.FACING, side.getOpposite()), Block.UPDATE_CLIENTS);
		}
		return new Site(Site.Kind.HANGING_BELL, base);
	}
}
