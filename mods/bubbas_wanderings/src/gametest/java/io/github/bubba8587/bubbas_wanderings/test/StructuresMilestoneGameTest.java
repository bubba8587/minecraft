// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import io.github.bubba8587.bubbas_wanderings.structure.ModStructures;
import io.github.bubba8587.bubbas_wanderings.structure.SitePiece;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone: each structure kind builds whole (bodies in StructureSitesGameTest). */
public class StructuresMilestoneGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void lookThroughPlaced(GameTestHelper helper) {
		new StructureSitesGameTest().lookThroughPlaced(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 200)
	public void wishingWellBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().wishingWellBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void flagpoleBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().flagpoleBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void glideRingBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().glideRingBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void siteBuildLeavesNoPendingBlockEntities(GameTestHelper helper) {
		new StructureSitesGameTest().siteBuildLeavesNoPendingBlockEntities(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void glideRingsOvergrowOutsideTheFlightPath(GameTestHelper helper) {
		new StructureSitesGameTest().glideRingsOvergrowOutsideTheFlightPath(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void groundedRingCutsARampBehindIt(GameTestHelper helper) {
		new StructureSitesGameTest().groundedRingCutsARampBehindIt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 60)
	public void realGlideThroughARingPays(GameTestHelper helper) {
		new StructureSitesGameTest().realGlideThroughARingPays(helper);
	}

	/** Every biome glide arches spawn in, and the stone they're built of there (and, below, how they overgrow); a biome in the tag but not here (or here but not in the tag) fails. */
	private static final java.util.Map<String, Integer> GLIDE_ARCH_STONE = java.util.Map.ofEntries(
			java.util.Map.entry("badlands", SitePiece.RED_SANDSTONE), java.util.Map.entry("eroded_badlands", SitePiece.RED_SANDSTONE),
			java.util.Map.entry("wooded_badlands", SitePiece.RED_SANDSTONE),
			java.util.Map.entry("snowy_plains", SitePiece.SNOW), java.util.Map.entry("snowy_beach", SitePiece.SNOW), java.util.Map.entry("snowy_slopes", SitePiece.SNOW),
			java.util.Map.entry("frozen_river", SitePiece.SNOW), java.util.Map.entry("frozen_peaks", SitePiece.SNOW), java.util.Map.entry("jagged_peaks", SitePiece.SNOW),
			java.util.Map.entry("grove", SitePiece.SNOW), java.util.Map.entry("frozen_ocean", SitePiece.SNOW), java.util.Map.entry("deep_frozen_ocean", SitePiece.SNOW),
			java.util.Map.entry("desert", SitePiece.SANDSTONE), java.util.Map.entry("beach", SitePiece.SANDSTONE), java.util.Map.entry("warm_ocean", SitePiece.SANDSTONE),
			java.util.Map.entry("plains", SitePiece.STONE), java.util.Map.entry("sunflower_plains", SitePiece.STONE), java.util.Map.entry("meadow", SitePiece.STONE),
			java.util.Map.entry("savanna", SitePiece.STONE), java.util.Map.entry("savanna_plateau", SitePiece.STONE), java.util.Map.entry("windswept_savanna", SitePiece.STONE),
			java.util.Map.entry("stony_shore", SitePiece.STONE), java.util.Map.entry("windswept_hills", SitePiece.STONE), java.util.Map.entry("windswept_gravelly_hills", SitePiece.STONE),
			java.util.Map.entry("windswept_forest", SitePiece.STONE), java.util.Map.entry("stony_peaks", SitePiece.STONE), java.util.Map.entry("cherry_grove", SitePiece.STONE),
			java.util.Map.entry("river", SitePiece.STONE), java.util.Map.entry("mushroom_fields", SitePiece.STONE),
			java.util.Map.entry("ocean", SitePiece.STONE), java.util.Map.entry("deep_ocean", SitePiece.STONE), java.util.Map.entry("cold_ocean", SitePiece.STONE),
			java.util.Map.entry("deep_cold_ocean", SitePiece.STONE), java.util.Map.entry("lukewarm_ocean", SitePiece.STONE), java.util.Map.entry("deep_lukewarm_ocean", SitePiece.STONE));

	/** How rings overgrow in each biome they spawn in (GlideRingDressing.Theme names); every biome in the stone table is here too. */
	private static final java.util.Map<String, String> GLIDE_ARCH_THEME = themes();

	private static java.util.Map<String, String> themes() {
		java.util.Map<String, String> m = new java.util.HashMap<>();
		for (String b : java.util.List.of("snowy_plains", "snowy_beach", "snowy_slopes", "frozen_river", "frozen_peaks", "jagged_peaks", "grove", "frozen_ocean", "deep_frozen_ocean")) {
			m.put(b, "SNOW");
		}
		for (String b : java.util.List.of("badlands", "eroded_badlands", "wooded_badlands", "desert", "beach", "warm_ocean", "savanna", "savanna_plateau", "windswept_savanna")) {
			m.put(b, "DRY");
		}
		for (String b : java.util.List.of("ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "lukewarm_ocean", "deep_lukewarm_ocean")) {
			m.put(b, "SEA");
		}
		m.put("mushroom_fields", "MUSHROOM");
		m.put("cherry_grove", "CHERRY");
		m.put("meadow", "MEADOW");
		for (String b : java.util.List.of("plains", "sunflower_plains", "stony_shore", "windswept_hills", "windswept_gravelly_hills", "windswept_forest", "stony_peaks", "river")) {
			m.put(b, "LUSH");
		}
		return m;
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 1)
	public void everyGlideArchBiomeHasItsStone(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
		java.util.List<String> wrong = new java.util.ArrayList<>();
		java.util.Set<String> inTag = new java.util.TreeSet<>();
		biomes.getTagOrEmpty(ModStructures.GLIDE_ARCH_BIOMES).forEach(holder -> {
			String id = holder.unwrapKey().orElseThrow().identifier().getPath();
			inTag.add(id);
			Integer want = GLIDE_ARCH_STONE.get(id);
			int got = ModStructures.stone(holder);
			if (want == null || want != got) {
				wrong.add(id + " builds " + got + (want == null ? " (not in the table)" : ", want " + want));
			}
			String theme = io.github.bubba8587.bubbas_wanderings.structure.GlideRingDressing.theme(holder, got).name();
			if (!theme.equals(GLIDE_ARCH_THEME.get(id))) {
				wrong.add(id + " overgrows " + theme + ", want " + GLIDE_ARCH_THEME.get(id));
			}
		});
		for (String id : GLIDE_ARCH_STONE.keySet()) {
			if (!inTag.contains(id)) {
				wrong.add(id + " is in the table but glide arches don't spawn there");
			}
		}
		helper.assertTrue(wrong.isEmpty(), "glide arch biomes (0 stone, 1 sandstone, 2 red sandstone, 3 snow brick): " + wrong);
		helper.succeed();
	}
}
