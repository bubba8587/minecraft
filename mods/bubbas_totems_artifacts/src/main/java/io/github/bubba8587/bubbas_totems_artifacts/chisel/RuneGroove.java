// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** A carved rune's groove as pixels: which glyph pixels are cut, and which lie on its lit lip (specs/totems-artifacts/chisel.md). */
public final class RuneGroove {
	private RuneGroove() {
	}

	/**
	 * The lip: pixels not cut whose neighbour up, left or up-left is cut, over a grid one wider and taller than the glyph
	 * ({@code glyph[x][y]}, y down). The far walls of the groove, catching vanilla's top-left light.
	 */
	public static boolean[][] lip(boolean[][] glyph) {
		int w = glyph.length;
		int h = w == 0 ? 0 : glyph[0].length;
		boolean[][] out = new boolean[w + 1][h + 1];
		for (int x = 0; x <= w; x++) {
			for (int y = 0; y <= h; y++) {
				out[x][y] = !cut(glyph, x, y) && (cut(glyph, x, y - 1) || cut(glyph, x - 1, y) || cut(glyph, x - 1, y - 1));
			}
		}
		return out;
	}

	/** Whether a glyph pixel is cut; outside the glyph never. */
	public static boolean cut(boolean[][] glyph, int x, int y) {
		return x >= 0 && y >= 0 && x < glyph.length && y < glyph[x].length && glyph[x][y];
	}

	/** Halo opacity for an uncut pixel bordering a lit rune: cardinal neighbour, diagonal-only corner, or 0. */
	public static double haloOpacity(boolean[][] glyph, int x, int y) {
		if (cut(glyph, x, y)) {
			return 0.0;
		}
		if (cut(glyph, x - 1, y) || cut(glyph, x + 1, y) || cut(glyph, x, y - 1) || cut(glyph, x, y + 1)) {
			return ChiselTuning.LIT_HALO_OPACITY;
		}
		if (cut(glyph, x - 1, y - 1) || cut(glyph, x + 1, y - 1) || cut(glyph, x - 1, y + 1) || cut(glyph, x + 1, y + 1)) {
			return ChiselTuning.LIT_HALO_CORNER_OPACITY;
		}
		return 0.0;
	}
}
