// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: the owner's Krita stack (carvings darken white too, keep the hue), lit runes brighten; prints the spec's table. */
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

	/** Bug: in The Beginning the runes must read as glowing white (TUNIC's glyphs), not the soft lit veil used elsewhere. */
	@Test
	void beginningRunesAreNearWhiteOnEveryBlock() {
		float a = (float) ChiselTuning.BEGINNING_LIT_OPACITY;
		for (Object[] row : BLOCKS) {
			float[] c = RuneShade.shaded(new float[] { (float) row[1], (float) row[2], (float) row[3] });
			float[] lit = { c[0] * (1 - a) + a, c[1] * (1 - a) + a, c[2] * (1 - a) + a };
			assertTrue(RuneShade.lightness(lit) >= 85, row[0] + ": a Beginning rune is near white, L* " + RuneShade.lightness(lit));
		}
		assertTrue(ChiselTuning.BEGINNING_LIT_OPACITY > ChiselTuning.LIT_OPACITY, "brighter than a lit rune elsewhere");
	}

	@Test
	void carvingsDarkenKeepingHueAndLitRunesBrighten() {
		StringBuilder table = new StringBuilder("| Block (on a side face) | L* | Carved | Lit |\n|---|---|---|---|\n");
		for (Object[] row : BLOCKS) {
			float[] average = { (float) row[1], (float) row[2], (float) row[3] };
			float[] c = RuneShade.shaded(average);
			double l = RuneShade.lightness(c);
			float[] m = RuneShade.multiplier(average);
			float[] carved = { c[0] * m[0], c[1] * m[1], c[2] * m[2] };
			float a = (float) ChiselTuning.LIT_OPACITY;
			float[] lit = { c[0] * (1 - a) + a, c[1] * (1 - a) + a, c[2] * (1 - a) + a };
			double dl = RuneShade.lightness(lit) - l;
			table.append("| %s | %.0f | %+.0f | %+.0f |\n".formatted(row[0], l, RuneShade.lightness(carved) - l, dl));
			for (float x : m) {
				assertTrue(x <= 1.0F && x >= 0.0F, row[0] + ": a carving only darkens");
			}
			assertTrue(dl > 0, row[0] + ": a lit rune is brighter than its block");
			assertTrue(c[0] >= c[2] == carved[0] >= carved[2] && c[1] >= c[2] == carved[1] >= carved[2], row[0] + ": channels keep their order (hue)");
		}
		assertEquals(1.0F - ChiselTuning.GROUP_OPACITY, RuneShade.multiplier(new float[] { 0, 0, 0 })[0], 1e-6, "on black: black at the group's opacity");
		float white = (float) (1 - ChiselTuning.GROUP_OPACITY + ChiselTuning.GROUP_OPACITY * ChiselTuning.TEXTURE_OPACITY * (1 + ChiselTuning.LIGHTNESS_FILTER));
		assertEquals(white, RuneShade.multiplier(new float[] { 1, 1, 1 })[0], 1e-5, "on white: the filter darkens it too");
		float[] orange = RuneShade.hslLightness(new float[] { 0.8F, 0.5F, 0.2F }, 0.8);
		assertTrue(orange[0] > orange[1] && orange[1] > orange[2], "the lightness filter keeps the hue");
		System.out.println(table);
	}
}
