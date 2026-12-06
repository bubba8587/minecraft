// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** A carved rune's shade: its pixels are the block times its own texel times twice this (0.425: the texel darkened to 85 %). */
	public static final float CARVED_SHADE = 0.425F;
	/** A lit rune's shade in the same blend (1: the texel at twice its brightness). */
	public static final float LIT_SHADE = 1.0F;
	/** A lit rune's own texel added on top at this strength (additive and emissive), so it glows on dark blocks too. */
	public static final float LIT_GLOW = 1.0F;
	/** Seconds a rune takes to light up or go out. */
	public static final float LIGHT_SECONDS = 0.5F;
	/** Runes farther than this aren't drawn. */
	public static final double DRAW_RANGE = 64.0;
	/** How far the decal sits off the face, in blocks (no z-fighting). */
	public static final float FACE_OFFSET = 0.004F;
	/** One rune pixel: one pixel of a 16x block, so runes sit on the block's own pixel grid. */
	public static final float RUNE_PIXEL = 1.0F / 16.0F;

	private ChiselTuning() {
	}

	/** The rune's shade in the multiply blend, for how lit it is (0..1). */
	public static float shade(float lit) {
		return CARVED_SHADE + (LIT_SHADE - CARVED_SHADE) * lit;
	}

	/** The share of its own texel a rune adds on top, for how lit it is. */
	public static float glow(float lit) {
		return LIT_GLOW * lit;
	}
}
