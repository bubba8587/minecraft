// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Unit tests: small sites' grids never put two tries closer than the separation, and every square gets exactly one. */
class SiteGridTest {
	private static final int SQUARES = 24;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void surfaceTriesKeepTheirDistance() {
		check(SiteFeatures.SURFACE_GRID, WanderingsTuning.SURFACE_SPACING, WanderingsTuning.SURFACE_SEPARATION);
	}

	@Test
	void waterTriesKeepTheirDistance() {
		check(SiteFeatures.WATER_GRID, WanderingsTuning.WATER_SPACING, WanderingsTuning.WATER_SEPARATION);
	}

	@Test
	void caveTriesKeepTheirDistance() {
		check(SiteFeatures.CAVE_GRID, WanderingsTuning.CAVE_SPACING, WanderingsTuning.CAVE_SEPARATION);
	}

	private static void check(RandomSpreadStructurePlacement grid, int spacing, int separation) {
		int area = spacing * SQUARES;
		for (long seed : new long[] { 0L, 720580632118583562L, 20261207L, -2133377435L }) {
			List<int[]> chosen = new ArrayList<>();
			for (int x = 0; x < area; x++) {
				for (int z = 0; z < area; z++) {
					if (SiteFeatures.chosen(grid, seed, x, z)) {
						chosen.add(new int[] { x, z });
					}
				}
			}
			assertEquals(SQUARES * SQUARES, chosen.size(), "one try per square, seed " + seed);
			double closest = Double.MAX_VALUE;
			for (int i = 0; i < chosen.size(); i++) {
				for (int j = i + 1; j < chosen.size(); j++) {
					closest = Math.min(closest, Math.hypot(chosen.get(i)[0] - chosen.get(j)[0], chosen.get(i)[1] - chosen.get(j)[1]));
				}
			}
			assertTrue(closest >= separation + 1, "two tries " + closest + " chunks apart, seed " + seed);
		}
	}
}
