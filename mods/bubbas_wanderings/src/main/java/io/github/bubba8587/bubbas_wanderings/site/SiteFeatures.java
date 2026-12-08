// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import com.mojang.serialization.MapCodec;
import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import io.github.bubba8587.bubbas_wanderings.structure.Landmarks;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

/** The three worldgen features that place small sites: on land, on water and in caves, each on its own grid. */
public final class SiteFeatures {
	public static final ResourceKey<PlacedFeature> SURFACE = ResourceKey.create(Registries.PLACED_FEATURE, BubbasWanderings.id("surface_site"));
	public static final ResourceKey<PlacedFeature> WATER = ResourceKey.create(Registries.PLACED_FEATURE, BubbasWanderings.id("water_site"));
	public static final ResourceKey<PlacedFeature> CAVE = ResourceKey.create(Registries.PLACED_FEATURE, BubbasWanderings.id("cave_site"));

	private SiteFeatures() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BubbasWanderings.id("surface_site"), Surface.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BubbasWanderings.id("water_site"), Water.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BubbasWanderings.id("cave_site"), Cave.CODEC);
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, SURFACE);
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, WATER);
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_DECORATION, CAVE);
	}

	/** Surface, water and cave sites' grids: vanilla's random spread, one chosen chunk per square. */
	static final RandomSpreadStructurePlacement SURFACE_GRID = new RandomSpreadStructurePlacement(WanderingsTuning.SURFACE_SPACING,
			WanderingsTuning.SURFACE_SEPARATION, RandomSpreadType.LINEAR, WanderingsTuning.SURFACE_SALT);
	static final RandomSpreadStructurePlacement WATER_GRID = new RandomSpreadStructurePlacement(WanderingsTuning.WATER_SPACING,
			WanderingsTuning.WATER_SEPARATION, RandomSpreadType.LINEAR, WanderingsTuning.WATER_SALT);
	static final RandomSpreadStructurePlacement CAVE_GRID = new RandomSpreadStructurePlacement(WanderingsTuning.CAVE_SPACING,
			WanderingsTuning.CAVE_SEPARATION, RandomSpreadType.LINEAR, WanderingsTuning.CAVE_SALT);

	/** Whether this chunk is its square's chosen chunk on this grid. */
	public static boolean chosen(RandomSpreadStructurePlacement grid, long seed, int chunkX, int chunkZ) {
		ChunkPos pick = grid.getPotentialStructureChunk(seed, chunkX, chunkZ);
		return pick.x() == chunkX && pick.z() == chunkZ;
	}

	/** Whether a site in this chunk would come within the surface spacing of any square's surface try (a shallow cave site would). */
	public static boolean crowdsSurface(WorldGenLevel level, int chunkX, int chunkZ) {
		int s = WanderingsTuning.SURFACE_SPACING;
		int keep = WanderingsTuning.SURFACE_SEPARATION + 1;
		for (int gx = Math.floorDiv(chunkX - keep, s); gx <= Math.floorDiv(chunkX + keep, s); gx++) {
			for (int gz = Math.floorDiv(chunkZ - keep, s); gz <= Math.floorDiv(chunkZ + keep, s); gz++) {
				ChunkPos pick = SURFACE_GRID.getPotentialStructureChunk(level.getSeed(), gx * s, gz * s);
				if (Math.hypot(pick.x() - chunkX, pick.z() - chunkZ) < keep) {
					return true;
				}
			}
		}
		return false;
	}

	/** A surface site in its square's chosen chunk, clear of Wanderings structures. */
	public record Surface() implements Feature {
		public static final MapCodec<Surface> CODEC = MapCodec.unit(Surface::new);

		@Override
		public MapCodec<Surface> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			int cx = origin.getX() >> 4;
			int cz = origin.getZ() >> 4;
			if (!chosen(SURFACE_GRID, level.getSeed(), cx, cz) || Landmarks.nearChunk(level, cx, cz)) {
				return false;
			}
			return SitePlacer.surface(level, random, cx << 4, cz << 4) != null;
		}
	}

	/** A water site in its square's chosen chunk, clear of Wanderings structures. */
	public record Water() implements Feature {
		public static final MapCodec<Water> CODEC = MapCodec.unit(Water::new);

		@Override
		public MapCodec<Water> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			int cx = origin.getX() >> 4;
			int cz = origin.getZ() >> 4;
			return chosen(WATER_GRID, level.getSeed(), cx, cz) && !Landmarks.nearChunk(level, cx, cz)
					&& SitePlacer.water(level, random, cx << 4, cz << 4) != null;
		}
	}

	/** A cave site in its square's chosen chunk. */
	public record Cave() implements Feature {
		public static final MapCodec<Cave> CODEC = MapCodec.unit(Cave::new);

		@Override
		public MapCodec<Cave> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			int cx = origin.getX() >> 4;
			int cz = origin.getZ() >> 4;
			return chosen(CAVE_GRID, level.getSeed(), cx, cz) && SitePlacer.cave(level, random, cx << 4, cz << 4) != null;
		}
	}
}
