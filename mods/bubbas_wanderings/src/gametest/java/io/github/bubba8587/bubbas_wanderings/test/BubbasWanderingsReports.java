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
		double surface = (double) WanderingsTuning.SURFACE_SPACING * WanderingsTuning.SURFACE_SPACING;
		double cave = (double) WanderingsTuning.CAVE_SPACING * WanderingsTuning.CAVE_SPACING;
		double water = (double) WanderingsTuning.WATER_SPACING * WanderingsTuning.WATER_SPACING;
		double any = 1 / (1 / surface + 1 / water + 1 / cave);
		List<List<String>> rows = new ArrayList<>();
		rows.add(row("Surface site (ours, one try per " + WanderingsTuning.SURFACE_SPACING + "-chunk square)", surface, surface));
		rows.add(row("Water site (ours, one try per " + WanderingsTuning.WATER_SPACING + "-chunk square)", water, surface));
		rows.add(row("Cave site (ours, one try per " + WanderingsTuning.CAVE_SPACING + "-chunk square)", cave, surface));
		rows.add(row("Any site (ours: surface, water and cave grids together)", any, surface));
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
				.line("How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks). Small sites use vanilla's")
				.line("random spread like a structure set: one try per square, neighbouring tries at least separation + 1 chunks apart.")
				.line("Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its")
				.line("most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.")
				.line("Ours: " + WanderingsTuning.COLUMN_TRIES + " columns per kind before falling back to another kind, rolled by weight.").blank()
				.table(List.of("What", "1 in N chunks", "Spacing (blocks)", "Times as rare as a surface site"), rows).blank()
				.line("How each layer's chance is shared: the kind a chunk rolls first, by weight. A kind that finds no spot (a ring")
				.line("outside its biomes, stones on broken ground) falls back to another kind of the same layer rolled by weight from those")
				.line("left, so the mix stays near the weights. Water sites have their own grid: they need still water, so they never")
				.line("meet a land site, and their tries come on top of the surface ones.").blank()
				.table(List.of("Kind", "Surface weight", "Surface: 1 in N chunks", "Water weight", "Water: 1 in N chunks", "Cave weight", "Cave: 1 in N chunks"),
						kindRows()).write();
		helper.succeed();
	}

	private static List<List<String>> kindRows() {
		int[][] w = {
				{WanderingsTuning.SURFACE_LONE_WEIGHT, 0, WanderingsTuning.CAVE_LONE_WEIGHT},
				{WanderingsTuning.SURFACE_DIG_WEIGHT, 0, WanderingsTuning.CAVE_DIG_WEIGHT},
				{WanderingsTuning.SURFACE_CAMPFIRE_WEIGHT, 0, WanderingsTuning.CAVE_CAMPFIRE_WEIGHT},
				{WanderingsTuning.SURFACE_MUSHROOM_RING_WEIGHT, 0, WanderingsTuning.CAVE_MUSHROOM_RING_WEIGHT},
				{WanderingsTuning.SURFACE_FLOWER_RING_WEIGHT, 0, 0},
				{WanderingsTuning.SURFACE_STANDING_STONES_WEIGHT, 0, 0},
				{WanderingsTuning.SURFACE_TRILITHON_WEIGHT, 0, 0},
				{WanderingsTuning.SURFACE_TWIN_BOULDERS_WEIGHT, 0, 0},
				{0, WanderingsTuning.WATER_LILY_DIVE_WEIGHT, 0},
				{0, WanderingsTuning.WATER_STEPPING_STONES_WEIGHT, WanderingsTuning.CAVE_STEPPING_STONES_WEIGHT},
				{WanderingsTuning.SURFACE_FLOWER_POTS_WEIGHT, 0, 0},
				{WanderingsTuning.SURFACE_PATTERN_WEIGHT, 0, WanderingsTuning.CAVE_PATTERN_WEIGHT},
				{0, 0, WanderingsTuning.CAVE_RUNE_PATTERN_WEIGHT},
				{WanderingsTuning.SURFACE_OFFERING_WEIGHT, 0, WanderingsTuning.CAVE_OFFERING_WEIGHT},
				{WanderingsTuning.SURFACE_MONOLITH_WEIGHT, 0, 0},
				{WanderingsTuning.SURFACE_BELL_WEIGHT, 0, WanderingsTuning.CAVE_BELL_WEIGHT}};
		String[] names = {"Lone block", "Dig pattern", "Cold campfire", "Mushroom ring", "Flower ring", "Standing stones", "Trilithon", "Twin boulders",
				"Lily pad dive", "Stepping stones", "Flower pots on a bench", "Complete the pattern", "Rune pattern", "Offering pedestals", "Rune monolith",
				"Hanging bell"};
		float[] chances = {1F / (WanderingsTuning.SURFACE_SPACING * WanderingsTuning.SURFACE_SPACING), 1F / (WanderingsTuning.WATER_SPACING * WanderingsTuning.WATER_SPACING),
				1F / (WanderingsTuning.CAVE_SPACING * WanderingsTuning.CAVE_SPACING)};
		int[] totals = new int[3];
		for (int[] k : w) {
			for (int layer = 0; layer < 3; layer++) {
				totals[layer] += k[layer];
			}
		}
		List<List<String>> rows = new ArrayList<>();
		for (int i = 0; i < w.length; i++) {
			List<String> row = new ArrayList<>(List.of(names[i]));
			for (int layer = 0; layer < 3; layer++) {
				row.add(w[i][layer] == 0 ? "-" : Integer.toString(w[i][layer]));
				row.add(share(w[i][layer], totals[layer], chances[layer]));
			}
			rows.add(row);
		}
		return rows;
	}

	private static String share(int weight, int total, float chance) {
		return weight == 0 ? "-" : String.format(Locale.ROOT, "%.0f", total / (weight * (double) chance));
	}

	private static List<String> row(String what, double chunks, double surface) {
		return List.of(what, String.format(Locale.ROOT, "%.0f", chunks), String.format(Locale.ROOT, "%.0f", Math.sqrt(chunks) * 16),
				String.format(Locale.ROOT, "x%.1f", chunks / surface));
	}

	/** Structure sites (wishing wells, flagpoles, look-throughs) next to vanilla's desert well, villages and our small sites. */
	@GameTest
	public void structures(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		var sets = access.lookupOrThrow(Registries.STRUCTURE_SET);
		var placed = access.lookupOrThrow(Registries.PLACED_FEATURE);
		double surface = (double) WanderingsTuning.SURFACE_SPACING * WanderingsTuning.SURFACE_SPACING;
		List<List<String>> rows = new ArrayList<>();
		for (String set : List.of("wishing_wells", "flagpoles", "look_throughs", "glide_arches")) {
			StructureSet s = sets.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id(set)));
			if (s.placement() instanceof RandomSpreadStructurePlacement spread) {
				rows.add(row(name(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id(set)))
						+ " (ours, attempt, spacing " + spread.spacing() + ", separation " + spread.separation() + ")", spread.spacing() * (double) spread.spacing(), surface));
			}
		}
		rows.add(row("Surface site (ours)", surface, surface));
		StructureSet villages = sets.getValueOrThrow(BuiltinStructureSets.VILLAGES);
		if (villages.placement() instanceof RandomSpreadStructurePlacement spread) {
			rows.add(row("Villages (attempt, spacing " + spread.spacing() + ")", spread.spacing() * (double) spread.spacing(), surface));
		}
		placed.getValueOrThrow(MiscOverworldPlacements.DESERT_WELL).placement().stream().filter(RarityFilter.class::isInstance).map(RarityFilter.class::cast)
				.findFirst().ifPresent(r -> rows.add(row("Desert well (rarity filter, deserts only)", r.chance(), surface)));
		Report.named("bubbas_wanderings-structures")
				.line("How often a structure site is tried, next to vanilla's (1 in N chunks). A structure set tries once per")
				.line("spacing-by-spacing region of chunks; each attempt then needs its own ground: a well needs dry, even ground in its")
				.line("biomes (plains, forests, taigas, savanna, cherry groves), a flagpole the highest ground within "
						+ WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS + " blocks at y " + WanderingsTuning.FLAGPOLE_MIN_Y + " or more,")
				.line("a look-through open land with a clear sightline " + WanderingsTuning.LOOK_MIN_DISTANCE + " to " + WanderingsTuning.LOOK_MAX_DISTANCE
						+ " blocks long (" + WanderingsTuning.LOOK_TRIES + " directions tried). So each is rarer in play than its row.").blank()
				.table(List.of("What", "1 in N chunks", "Spacing (blocks)", "Times as rare as a surface site"), rows).write();
		helper.succeed();
	}

	private static String name(ResourceKey<?> key) {
		String path = key.identifier().getPath().replace('_', ' ');
		return Character.toUpperCase(path.charAt(0)) + path.substring(1);
	}

	/** Every creative tab entry of ours with its vanilla neighbours, and any item of ours in no tab (all our mods are loaded with -PallOurMods). */
	@GameTest
	public void creativeTabs(GameTestHelper helper) {
		var level = helper.getLevel();
		net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
		Report report = Report.named("creativeTabs");
		java.util.Set<net.minecraft.world.item.Item> shown = new java.util.HashSet<>();
		for (var tab : net.minecraft.world.item.CreativeModeTabs.tabs()) {
			if (tab.getType() != net.minecraft.world.item.CreativeModeTab.Type.CATEGORY) {
				continue;
			}
			List<net.minecraft.world.item.ItemStack> items = new ArrayList<>(tab.getDisplayItems());
			String tabId = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
			boolean ours = tabId.startsWith("bubbas_");
			List<List<String>> rows = new ArrayList<>();
			for (int i = 0; i < items.size(); i++) {
				var stack = items.get(i);
				shown.add(stack.getItem());
				String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
				if (!ours && !id.startsWith("bubbas_")) {
					continue;
				}
				String before = i > 0 ? String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(items.get(i - 1).getItem())) : "-";
				String after = i + 1 < items.size() ? String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(items.get(i + 1).getItem())) : "-";
				rows.add(List.of(String.valueOf(i), stack.getHoverName().getString(), id, ours ? "" : before + " / " + after));
			}
			if (!rows.isEmpty()) {
				report.line("Tab " + tabId + " (" + tab.getDisplayName().getString() + ", " + items.size() + " entries)");
				report.table(List.of("#", "Name", "Item", "Between"), rows);
				report.blank();
			}
		}
		for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
			if (id.startsWith("bubbas_") && !shown.contains(item)) {
				report.flag("In no creative tab: " + id);
			}
		}
		report.write();
		helper.succeed();
	}
}
