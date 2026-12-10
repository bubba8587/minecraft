// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_wanderings.site.Woods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Every Overworld biome is either in each biome-tagged site's list or left out of it on purpose; wood and ring flowers follow the biome. */
public class BiomeCoverageGameTest {
	private static final Set<String> UNDERGROUND = Set.of("dripstone_caves", "lush_caves", "deep_dark", "sulfur_caves", "ice_caves");
	private static final Set<String> WATER = Set.of("river", "frozen_river", "warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "ocean", "deep_ocean",
			"cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean");
	private static final Set<String> PEAKS = Set.of("stony_peaks", "jagged_peaks", "frozen_peaks", "snowy_slopes");
	private static final Set<String> SHORES = Set.of("beach", "snowy_beach", "stony_shore");

	/** Per tag, the biomes left out on purpose, besides caves (underground). */
	private static Map<String, Set<String>> leftOut() {
		Map<String, Set<String>> m = new LinkedHashMap<>();
		m.put("has_wishing_well", union(WATER, PEAKS, SHORES, Set.of("desert", // vanilla's desert well
				"badlands", "eroded_badlands", "windswept_hills", "windswept_gravelly_hills", "windswept_savanna", // too rough for a flat well
				"swamp", "mangrove_swamp", "jungle", "bamboo_jungle", "mushroom_fields"))); // wet, crowded, treeless island
		m.put("has_look_through", union(Set.of("forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "dark_forest", "pale_garden",
				"dappled_forest", "taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "grove", "cherry_grove", "jungle",
				"sparse_jungle", "bamboo_jungle", "swamp", "mangrove_swamp", "wooded_badlands", "windswept_forest", // trees block the sightline
				"ice_spikes"))); // spikes block the sightline
		m.put("has_flower_ring", union(WATER, PEAKS, SHORES, Set.of("desert", "badlands", "eroded_badlands", "wooded_badlands", // no grass
				"snowy_plains", "ice_spikes", "snowy_taiga", "grove", // snow
				"taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "dark_forest", "dappled_forest", "mushroom_fields", // mushroom ring ground
				"jungle", "sparse_jungle", "bamboo_jungle", "mangrove_swamp", // crowded or wet
				"windswept_hills", "windswept_gravelly_hills", "windswept_forest", "windswept_savanna"))); // rough
		m.put("has_mushroom_ring", union(WATER, PEAKS, SHORES, Set.of("plains", "sunflower_plains", "meadow", "flower_forest", "cherry_grove", // flower ring ground
				"desert", "badlands", "eroded_badlands", "wooded_badlands", "savanna", "savanna_plateau", "windswept_savanna", // dry
				"snowy_plains", "ice_spikes", "grove", // snow
				"jungle", "sparse_jungle", "bamboo_jungle", "mangrove_swamp", "pale_garden", // crowded, wet, or the pale garden's own eyeblossoms
				"windswept_hills", "windswept_gravelly_hills", "windswept_forest"))); // rough
		return m;
	}

	@SafeVarargs
	private static Set<String> union(Set<String>... sets) {
		java.util.HashSet<String> all = new java.util.HashSet<>(UNDERGROUND);
		for (Set<String> s : sets) {
			all.addAll(s);
		}
		return all;
	}

	/** Each biome-tagged site's list and its left-out list together name every Overworld biome, and never both. */
	public void everyBiomeConsidered(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		List<String> problems = new ArrayList<>();
		for (var entry : leftOut().entrySet()) {
			TagKey<Biome> tag = TagKey.create(Registries.BIOME, BubbasWanderings.id(entry.getKey()));
			biomes.getTagOrEmpty(BiomeTags.IS_OVERWORLD).forEach(biome -> {
				String name = biome.unwrapKey().orElseThrow().identifier().getPath();
				boolean in = biome.is(tag);
				boolean out = entry.getValue().contains(name);
				if (in == out) {
					problems.add(entry.getKey() + ": " + name + (in ? " is both in and left out" : " is neither in nor left out"));
				}
			});
		}
		helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
		helper.succeed();
	}

	/** Wood follows the trees of the biome; a flower ring grows the biome's own bone meal flower. */
	public void woodAndFlowersFollowTheBiome(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Map<ResourceKey<Biome>, Block> logs = Map.of(Biomes.PLAINS, Blocks.OAK_LOG, Biomes.TAIGA, Blocks.SPRUCE_LOG, Biomes.SAVANNA, Blocks.ACACIA_LOG,
				Biomes.CHERRY_GROVE, Blocks.CHERRY_LOG, Biomes.PALE_GARDEN, Blocks.PALE_OAK_LOG, Biomes.DAPPLED_FOREST, Blocks.POPLAR_LOG,
				Biomes.SPARSE_JUNGLE, Blocks.JUNGLE_LOG, Biomes.BIRCH_FOREST, Blocks.BIRCH_LOG, Biomes.DARK_FOREST, Blocks.DARK_OAK_LOG);
		logs.forEach((key, log) -> {
			Block got = Woods.of(biomes.getOrThrow(key), false).log();
			helper.assertTrue(got == log, key.identifier() + ": wood " + got + ", expected " + log);
		});
		RandomSource random = RandomSource.create(1);
		BlockPos pos = helper.absolutePos(BlockPos.ZERO);
		Block petals = SitePlacer.ringFlower(helper.getLevel(), biomes.getOrThrow(Biomes.CHERRY_GROVE), random, pos).getBlock();
		helper.assertTrue(petals == Blocks.PINK_PETALS, "cherry grove ring: " + petals);
		Block eye = SitePlacer.ringFlower(helper.getLevel(), biomes.getOrThrow(Biomes.PALE_GARDEN), random, pos).getBlock();
		helper.assertTrue(eye == Blocks.CLOSED_EYEBLOSSOM, "pale garden ring: " + eye);
		Block swamp = SitePlacer.ringFlower(helper.getLevel(), biomes.getOrThrow(Biomes.SWAMP), random, pos).getBlock();
		helper.assertTrue(swamp == Blocks.BLUE_ORCHID, "swamp ring: " + swamp);
		helper.succeed();
	}
}
