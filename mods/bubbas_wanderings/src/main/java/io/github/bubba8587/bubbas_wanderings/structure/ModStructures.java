// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** The structure kinds of site: wishing wells, flagpoles and look-throughs, and their one piece type. */
public final class ModStructures {
	public static final StructureType<WishingWellStructure> WISHING_WELL = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("wishing_well"), () -> WishingWellStructure.CODEC);
	public static final StructureType<FlagpoleStructure> FLAGPOLE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("flagpole"), () -> FlagpoleStructure.CODEC);
	public static final StructureType<LookThroughStructure> LOOK_THROUGH = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("look_through"), () -> LookThroughStructure.CODEC);
	public static final StructureType<GlideArchStructure> GLIDE_ARCH = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("glide_arch"), () -> GlideArchStructure.CODEC);
	public static final StructurePieceType SITE_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BubbasWanderings.id("site_piece"),
			(StructurePieceType.ContextlessType) SitePiece::new);
	public static final StructurePieceType GLIDE_RING_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BubbasWanderings.id("glide_ring_piece"),
			(StructurePieceType.ContextlessType) GlideRingPiece::new);

	/** The structures, by key. */
	public static final ResourceKey<Structure> WISHING_WELL_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("wishing_well"));
	public static final ResourceKey<Structure> FLAGPOLE_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("flagpole"));
	public static final ResourceKey<StructureSet> FLAGPOLES_SET = ResourceKey.create(Registries.STRUCTURE_SET, BubbasWanderings.id("flagpoles"));
	public static final ResourceKey<Structure> LOOK_THROUGH_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("look_through"));
	public static final ResourceKey<Structure> GLIDE_ARCH_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("glide_arch"));
	/** Biomes a look-through's arch, pumpkin and sightline may cross: open land, shores and water, no forests. */
	public static final TagKey<Biome> SNOW_BRICK_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("snow_brick_structures"));
	public static final TagKey<Biome> SANDSTONE_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("sandstone_structures"));
	public static final TagKey<Biome> GLIDE_ARCH_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("has_glide_arch"));
	public static final TagKey<Biome> LOOK_THROUGH_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("has_look_through"));

	private ModStructures() {
	}

	public static void initialize() {
	}

	/** Exact columns (surface and floor) and surface-estimate corners already worked out, per world's noise. */
	private static final Map<RandomState, Map<Long, Long>> COLUMNS = Collections.synchronizedMap(new WeakHashMap<>());
	private static final Map<RandomState, Map<Long, Float>> CORNERS = Collections.synchronizedMap(new WeakHashMap<>());
	private static final int CACHE_LIMIT = 200_000;

	/** The noise terrain a structure plans on, with look-through biomes as the open ones (specs/wanderings/README.md, "Planning cost"). */
	static Plans.Terrain terrain(Structure.GenerationContext context) {
		ChunkGenerator generator = context.chunkGenerator();
		LevelHeightAccessor heights = context.heightAccessor();
		RandomState random = context.randomState();
		DensitySampler estimate = generator instanceof NoiseBasedChunkGenerator noise
				? random.getSampler(noise.generatorSettings().value().noiseRouter().chunkSurfaceLevel()) : null;
		Map<Long, Long> columns = COLUMNS.computeIfAbsent(random, r -> new ConcurrentHashMap<>());
		Map<Long, Float> corners = CORNERS.computeIfAbsent(random, r -> new ConcurrentHashMap<>());
		return new Plans.Terrain() {
			/** One noise column read for both heights: surface in the high half, floor in the low. */
			private long column(int x, int z) {
				long key = BlockPos.asLong(x, 0, z);
				Long known = columns.get(key);
				if (known != null) {
					return known;
				}
				NoiseColumn column = generator.getBaseColumn(x, z, heights, random);
				int surface = heights.getMinY();
				int floor = heights.getMinY();
				boolean surfaceFound = false;
				for (int y = heights.getMaxY(); y >= heights.getMinY(); y--) {
					BlockState state = column.getBlock(y);
					if (!surfaceFound && (state == null || Heightmap.Types.WORLD_SURFACE_WG.isOpaque().test(state))) {
						surface = y + 1;
						surfaceFound = true;
					}
					if (state == null || Heightmap.Types.OCEAN_FLOOR_WG.isOpaque().test(state)) {
						floor = y + 1;
						break;
					}
				}
				long packed = (long) surface << 32 | floor & 0xFFFFFFFFL;
				if (columns.size() > CACHE_LIMIT) {
					columns.clear();
				}
				columns.put(key, packed);
				return packed;
			}

			private float corner(int x, int z) {
				long key = BlockPos.asLong(x, 0, z);
				Float known = corners.get(key);
				if (known != null) {
					return known;
				}
				float value = estimate.sampleValue(SamplerContext.EMPTY_UNCACHED, x, 0, z);
				if (corners.size() > CACHE_LIMIT) {
					corners.clear();
				}
				corners.put(key, value);
				return value;
			}

			@Override
			public int surface(int x, int z) {
				return (int) (column(x, z) >> 32);
			}

			@Override
			public int floor(int x, int z) {
				return (int) column(x, z);
			}

			/** Vanilla's chunk surface estimate, sampled at 16-block corners and blended between them as vanilla does. */
			@Override
			public int rough(int x, int z) {
				if (estimate == null) {
					return surface(x, z);
				}
				int x0 = x & ~15;
				int z0 = z & ~15;
				return Mth.floor(Mth.lerp2((x - x0) / 16.0F, (z - z0) / 16.0F, corner(x0, z0), corner(x0 + 16, z0), corner(x0, z0 + 16),
						corner(x0 + 16, z0 + 16)));
			}

			@Override
			public boolean open(int x, int y, int z) {
				return biome(context, x, y, z).is(LOOK_THROUGH_BIOMES);
			}
		};
	}

	static Holder<Biome> biome(Structure.GenerationContext context, int x, int y, int z) {
		return context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
	}

	/** Arch and pumpkin stone for the biome: sandstone in deserts and on beaches, red sandstone in badlands, snow bricks in tundra, stone elsewhere. */
	public static int stone(Holder<Biome> biome) {
		if (biome.is(BiomeTags.IS_BADLANDS)) {
			return SitePiece.RED_SANDSTONE;
		}
		if (biome.is(SNOW_BRICK_BIOMES)) {
			return SitePiece.SNOW;
		}
		return biome.is(SANDSTONE_BIOMES) ? SitePiece.SANDSTONE : SitePiece.STONE;
	}

}
