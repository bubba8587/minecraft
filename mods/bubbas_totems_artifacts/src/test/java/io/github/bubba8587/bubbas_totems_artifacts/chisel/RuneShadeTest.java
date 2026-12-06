// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: every block's runes differ from it by the same lightness, keeping its hue; prints the table in the spec. */
class RuneShadeTest {
	/** Vanilla 26.3 block textures' average colours (sRGB, averaged in linear light; grass tinted plains green). */
	private static final Object[][] BLOCKS = {
			{ "stone_bricks", 0.4876f, 0.4844f, 0.4876f },
			{ "stone", 0.4946f, 0.4946f, 0.4946f },
			{ "deepslate_tiles", 0.2239f, 0.2236f, 0.2251f },
			{ "polished_tuff", 0.3876f, 0.4118f, 0.3960f },
			{ "sandstone", 0.8502f, 0.8016f, 0.6209f },
			{ "red_sandstone", 0.7365f, 0.3940f, 0.1220f },
			{ "oak_planks", 0.6483f, 0.5240f, 0.3175f },
			{ "spruce_planks", 0.4570f, 0.3379f, 0.1939f },
			{ "calcite", 0.8805f, 0.8845f, 0.8698f },
			{ "white_wool", 0.9182f, 0.9283f, 0.9300f },
			{ "polished_blackstone", 0.2158f, 0.2002f, 0.2364f },
			{ "obsidian", 0.0835f, 0.0544f, 0.1356f },
			{ "bricks", 0.5993f, 0.3973f, 0.3475f },
			{ "lapis_block", 0.1217f, 0.2689f, 0.5516f },
			{ "gold_block", 0.9686f, 0.8265f, 0.2722f },
			{ "grass_block_top", 0.3318f, 0.4325f, 0.2037f },
	};

	@Test
	void everyBlockDarkensAndBrightensByTheSameLightness() {
		StringBuilder table = new StringBuilder("| Block (on a side face) | L* | Plain self-multiply | Carved | Lit |\n|---|---|---|---|---|\n");
		for (Object[] row : BLOCKS) {
			float[] c = RuneShade.shaded(new float[] { (float) row[1], (float) row[2], (float) row[3] });
			double l = RuneShade.lightness(c);
			float k = RuneShade.carve(new float[] { (float) row[1], (float) row[2], (float) row[3] });
			float[] m = { RuneShade.multiplier((float) row[1], k), RuneShade.multiplier((float) row[2], k), RuneShade.multiplier((float) row[3], k) };
			float[] carved = { c[0] * m[0], c[1] * m[1], c[2] * m[2] };
			float[] g = RuneShade.lit(new float[] { (float) row[1], (float) row[2], (float) row[3] });
			float[] lit = { Math.min(1, c[0] + g[0]), Math.min(1, c[1] + g[1]), Math.min(1, c[2] + g[2]) };
			float[] old = { c[0] * (float) row[1] * 0.85F, c[1] * (float) row[2] * 0.85F, c[2] * (float) row[3] * 0.85F };
			double dc = RuneShade.lightness(carved) - l;
			double dl = RuneShade.lightness(lit) - l;
			table.append("| %s | %.0f | %+.0f | %+.0f | %+.0f |\n".formatted(row[0], l, RuneShade.lightness(old) - l, dc, dl));
			for (float x : m) {
				assertTrue(x <= 1.0F && x >= 0.0F, row[0] + ": a carving only darkens");
			}
			if (l > ChiselTuning.CARVE_LIGHTNESS + 10) {
				assertEquals(-ChiselTuning.CARVE_LIGHTNESS, dc, 0.5, row[0] + " carved");
			}
			if (l < 100 - ChiselTuning.LIT_LIGHTNESS - 10) {
				assertEquals(ChiselTuning.LIT_LIGHTNESS, dl, 0.5, row[0] + " lit");
			}
			assertTrue(c[0] >= c[2] == carved[0] >= carved[2] && c[1] >= c[2] == carved[1] >= carved[2], row[0] + ": channels keep their order (hue)");
		}
		System.out.println(table);
	}
}
