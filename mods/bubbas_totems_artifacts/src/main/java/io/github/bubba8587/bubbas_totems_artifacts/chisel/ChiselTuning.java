// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** Within this many blocks a rune glows at full brightness and full strength. */
	public static final double GLOW_RANGE = 8.0;
	/** By this many blocks a rune has faded to FAR_ALPHA and takes the world's light. */
	public static final double FADE_RANGE = 24.0;
	/** Runes farther than this aren't drawn. */
	public static final double DRAW_RANGE = 64.0;
	/** Opacity close up (white glow) and far off (black ink), 0 to 1. */
	public static final float NEAR_ALPHA = 0.95F;
	public static final float FAR_ALPHA = 0.45F;
	/** Share of a fully near rune drawn glowing (unshaded, full bright) rather than as a lit carving (0 to 1). */
	public static final float GLOW_STRENGTH = 1.0F;
	/** How far the decal sits off the face, in blocks (no z-fighting). */
	public static final float FACE_OFFSET = 0.004F;
	/** The rune's size as a share of the face. */
	public static final float RUNE_SIZE = 0.8F;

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

	/** Opacity at a distance. */
	public static float alpha(double distance) {
		return FAR_ALPHA + (NEAR_ALPHA - FAR_ALPHA) * nearness(distance);
	}
}
