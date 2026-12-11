// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import com.mojang.datafixers.util.Pair;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.biome.BiomeBands;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Biome bands: each disliked biome family's share of the overworld's surface against vanilla's, on fixed seeds. */
public class BiomeBandsGameTest {
	static final Set<ResourceKey<Biome>> SAVANNA = Set.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
	static final Set<ResourceKey<Biome>> JUNGLE = Set.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
	static final Set<ResourceKey<Biome>> FROZEN = Set.of(Biomes.ICE_SPIKES, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
	static final Set<ResourceKey<Biome>> HOT = Set.of(Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);

	/** Surface climate points over a square of the normal overworld, for each seed. */
	static List<Climate.TargetPoint> sample(ServerLevel level, long[] seeds, int half, int step) {
		var registries = level.registryAccess();
		var stem = registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().overworld().orElseThrow();
		var gen = (NoiseBasedChunkGenerator) stem.generator();
		List<Climate.TargetPoint> out = new ArrayList<>();
		for (long seed : seeds) {
			Climate.Sampler sampler = RandomState.createForGenerator(registries.lookupOrThrow(Registries.NOISE), seed, gen, level)
					.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
			for (int x = -half; x <= half; x += step) {
				for (int z = -half; z <= half; z += step) {
					Climate.TargetPoint p = sampler.sample(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z));
					out.add(new Climate.TargetPoint(p.temperature(), p.humidity(), p.continentalness(), p.erosion(), 0L, p.weirdness()));
				}
			}
		}
		return out;
	}

	/** Vanilla's overworld biome table, built with these edges. */
	@SuppressWarnings("unchecked")
	static Climate.ParameterList<ResourceKey<Biome>> table(BiomeBands.Edges edges) {
		List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> out = new ArrayList<>();
		BiomeBands.with(edges, () -> {
			try {
				Method add = OverworldBiomeBuilder.class.getDeclaredMethod("addBiomes", Consumer.class);
				add.setAccessible(true);
				add.invoke(new OverworldBiomeBuilder(), (Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>>) out::add);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		return new Climate.ParameterList<>(out);
	}

	static Map<ResourceKey<Biome>, Integer> count(List<Climate.TargetPoint> points, BiomeBands.Edges edges) {
		Climate.ParameterList<ResourceKey<Biome>> table = table(edges);
		Map<ResourceKey<Biome>, Integer> n = new HashMap<>();
		for (Climate.TargetPoint p : points) {
			n.merge(table.findValue(p), 1, Integer::sum);
		}
		return n;
	}

	static int of(Map<ResourceKey<Biome>, Integer> counts, Set<ResourceKey<Biome>> family) {
		int n = 0;
		for (ResourceKey<Biome> b : family) {
			n += counts.getOrDefault(b, 0);
		}
		return n;
	}

	static double ratio(Map<ResourceKey<Biome>, Integer> ours, Map<ResourceKey<Biome>, Integer> vanilla, Set<ResourceKey<Biome>> family) {
		return (double) of(ours, family) / Math.max(1, of(vanilla, family));
	}

	/**
	 * Milestone. With the shipped edges, on two seeds: savanna land is a tenth of vanilla's, jungle and frozen land
	 * half (each within 0.07), desert and badlands within a tenth of vanilla.
	 */
	@GameTest(maxTicks = 1)
	public void biomeSharesHitTheOwnersTargets(GameTestHelper helper) {
		List<Climate.TargetPoint> points = sample(helper.getLevel(), new long[] {20261116L, 42L}, 12288, 192);
		Map<ResourceKey<Biome>, Integer> vanilla = count(points, BiomeBands.VANILLA);
		Map<ResourceKey<Biome>, Integer> ours = count(points, BiomeBands.current());
		double savanna = ratio(ours, vanilla, SAVANNA);
		double jungle = ratio(ours, vanilla, JUNGLE);
		double frozen = ratio(ours, vanilla, FROZEN);
		double hot = ratio(ours, vanilla, HOT);
		String got = "savanna x%.2f, jungle x%.2f, frozen x%.2f, desert and badlands x%.2f".formatted(savanna, jungle, frozen, hot);
		helper.assertTrue(Math.abs(savanna - WorldTweaksTuning.SAVANNA_KEEP) <= 0.07, got);
		helper.assertTrue(Math.abs(jungle - WorldTweaksTuning.JUNGLE_KEEP) <= 0.07, got);
		helper.assertTrue(Math.abs(frozen - WorldTweaksTuning.FROZEN_KEEP) <= 0.07, got);
		helper.assertTrue(Math.abs(hot - 1.0) <= 0.1, got);
		// the live normal-world biome source uses the same table
		var stem = helper.getLevel().registryAccess().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().overworld().orElseThrow();
		var source = (net.minecraft.world.level.biome.MultiNoiseBiomeSource) stem.generator().getBiomeSource();
		Climate.ParameterList<ResourceKey<Biome>> table = table(BiomeBands.current());
		int differ = 0;
		for (int i = 0; i < points.size(); i += 7) {
			if (!source.getNoiseBiome(points.get(i)).is(table.findValue(points.get(i)))) {
				differ++;
			}
		}
		helper.assertTrue(differ == 0, differ + " sampled points where the world's biome source differs from the banded table");
		helper.succeed();
	}
}
