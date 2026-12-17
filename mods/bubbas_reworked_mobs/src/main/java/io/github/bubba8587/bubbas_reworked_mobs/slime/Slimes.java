// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Slime Geodes & Slimes registration (specs/slimes.md): worldgen features, tick loop, and Budding Slime break hook. */
public final class Slimes {
	public static final ResourceKey<PlacedFeature> UNDERGROUND_GEODE = ResourceKey.create(
			Registries.PLACED_FEATURE, BubbasReworkedMobs.id("slime_geode_underground"));
	public static final ResourceKey<PlacedFeature> SWAMP_GEODE = ResourceKey.create(
			Registries.PLACED_FEATURE, BubbasReworkedMobs.id("slime_geode_swamp"));

	private Slimes() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BubbasReworkedMobs.id("slime_geode"), SlimeGeodeFeature.CODEC);
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
				GenerationStep.Decoration.UNDERGROUND_DECORATION, UNDERGROUND_GEODE);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP),
				GenerationStep.Decoration.SURFACE_STRUCTURES, SWAMP_GEODE);
		ServerTickEvents.END_LEVEL_TICK.register(SlimeGeodes::tick);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && state.is(ModBlocks.BUDDING_SLIME)) {
				SlimeGeodes.onBudBroken(serverLevel, pos);
			}
		});
	}
}
