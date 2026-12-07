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
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

/** The three worldgen features that place small sites: one on the surface, one on surface water, one in caves. */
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

	/** A surface site in 1 of every so many chunks. */
	public record Surface() implements Feature {
		public static final MapCodec<Surface> CODEC = MapCodec.unit(Surface::new);

		@Override
		public MapCodec<Surface> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			return random.nextFloat() < WanderingsTuning.SURFACE_CHUNK_CHANCE
					&& SitePlacer.surface(level, random, origin.getX() & ~15, origin.getZ() & ~15) != null;
		}
	}

	/** A water site in 1 of every so many chunks. */
	public record Water() implements Feature {
		public static final MapCodec<Water> CODEC = MapCodec.unit(Water::new);

		@Override
		public MapCodec<Water> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			return random.nextFloat() < WanderingsTuning.WATER_CHUNK_CHANCE
					&& SitePlacer.water(level, random, origin.getX() & ~15, origin.getZ() & ~15) != null;
		}
	}

	/** A cave site in 1 of every so many chunks. */
	public record Cave() implements Feature {
		public static final MapCodec<Cave> CODEC = MapCodec.unit(Cave::new);

		@Override
		public MapCodec<Cave> codec() {
			return CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
			return random.nextFloat() < WanderingsTuning.CAVE_CHUNK_CHANCE
					&& SitePlacer.cave(level, random, origin.getX() & ~15, origin.getZ() & ~15) != null;
		}
	}
}
