// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** Within this many blocks a rune glows at full strength. */
	public static final double GLOW_RANGE = 8.0;
	/** By this many blocks the glow is gone and the ink at INK_FAR. */
	public static final double FADE_RANGE = 24.0;
	/** Runes farther than this aren't drawn. */
	public static final double DRAW_RANGE = 64.0;
	/** The black ink's opacity far off and close up (0 to 1); between, it goes with nearness. */
	public static final float INK_FAR = 0.45F;
	public static final float INK_NEAR = 0.3F;
	/** Light the glow adds close up (0 to 1, added to the block's colour); none far off. */
	public static final float GLOW = 0.5F;
	/** How far the decal sits off the face, in blocks (no z-fighting). */
	public static final float FACE_OFFSET = 0.004F;
	/** One rune pixel: one pixel of a 16x block, so runes sit on the block's own pixel grid. */
	public static final float RUNE_PIXEL = 1.0F / 16.0F;

	private ChiselTuning() {
	}

	/** Strength (0..1) of a rune's glow and opacity at a distance: 1 inside GLOW_RANGE, 0 at FADE_RANGE and beyond. */
	public static float nearness(double distance) {
		if (distance <= GLOW_RANGE) {
			return 1.0F;
		}
		if (distance >= FADE_RANGE) {
			return 0.0F;
		}
		double t = (distance - GLOW_RANGE) / (FADE_RANGE - GLOW_RANGE);
		return (float) (1.0 - t * t * (3.0 - 2.0 * t));
	}

	/** The ink's opacity at a distance. */
	public static float ink(double distance) {
		return INK_FAR + (INK_NEAR - INK_FAR) * nearness(distance);
	}

	/** The glow's added light at a distance. */
	public static float glow(double distance) {
		return GLOW * nearness(distance);
	}
}
