// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.CavePlacements;
import net.minecraft.data.worldgen.placement.MiscOverworldPlacements;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: numbers next to vanilla's, as text (python3 tools/report.py bubbas_wanderings). */
public class BubbasWanderingsReports {
	/** Site density next to vanilla structures and rare features, read from the game's own worldgen registries. */
	@GameTest
	public void density(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		var sets = access.lookupOrThrow(Registries.STRUCTURE_SET);
		var placed = access.lookupOrThrow(Registries.PLACED_FEATURE);
		double surface = 1 / WanderingsTuning.SURFACE_CHUNK_CHANCE;
		double cave = 1 / WanderingsTuning.CAVE_CHUNK_CHANCE;
		double both = 1 / (WanderingsTuning.SURFACE_CHUNK_CHANCE + WanderingsTuning.CAVE_CHUNK_CHANCE);
		List<List<String>> rows = new ArrayList<>();
		rows.add(row("Surface site (ours)", surface, surface));
		rows.add(row("Cave site (ours)", cave, surface));
		rows.add(row("Any site (ours)", both, surface));
		for (var key : List.of(BuiltinStructureSets.VILLAGES, BuiltinStructureSets.PILLAGER_OUTPOSTS, BuiltinStructureSets.RUINED_PORTALS,
				BuiltinStructureSets.SHIPWRECKS, BuiltinStructureSets.TRAIL_RUINS, BuiltinStructureSets.TRIAL_CHAMBERS,
				BuiltinStructureSets.ANCIENT_CITIES)) {
			StructureSet set = sets.getValueOrThrow(key);
			if (set.placement() instanceof RandomSpreadStructurePlacement spread) {
				rows.add(row(name(key) + " (attempt, spacing " + spread.spacing() + ")", spread.spacing() * (double) spread.spacing(), surface));
			}
		}
		for (ResourceKey<PlacedFeature> key : List.of(CavePlacements.AMETHYST_GEODE, CavePlacements.FOSSIL_UPPER, MiscOverworldPlacements.DESERT_WELL)) {
			placed.getValueOrThrow(key).placement().stream().filter(RarityFilter.class::isInstance).map(RarityFilter.class::cast).findFirst()
					.ifPresent(r -> rows.add(row(name(key) + " (rarity filter)", r.chance(), surface)));
		}
		Report.named("bubbas_wanderings-density")
				.line("How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks).")
				.line("Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its")
				.line("most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.")
				.line("Ours: " + WanderingsTuning.COLUMN_TRIES + " columns per kind before falling back to the next kind.").blank()
				.table(List.of("What", "1 in N chunks", "Spacing (blocks)", "Times as rare as a surface site"), rows).write();
		helper.succeed();
	}

	private static List<String> row(String what, double chunks, double surface) {
		return List.of(what, String.format(Locale.ROOT, "%.0f", chunks), String.format(Locale.ROOT, "%.0f", Math.sqrt(chunks) * 16),
				String.format(Locale.ROOT, "x%.1f", chunks / surface));
	}

	private static String name(ResourceKey<?> key) {
		String path = key.identifier().getPath().replace('_', ' ');
		return Character.toUpperCase(path.charAt(0)) + path.substring(1);
	}
}
