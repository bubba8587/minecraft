// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** A carved rune's shade in vanilla's crack blend (block colour times twice this): 0.5 leaves the block as it is. */
	public static final float CARVED_SHADE = 0.32F;
	/** A lit rune's shade in the same blend: above 0.5 brightens the block in its own colours. */
	public static final float LIT_SHADE = 0.85F;
	/** Light a lit rune adds on top (0 to 1, additive and emissive), so it glows on dark blocks too. */
	public static final float LIT_GLOW = 0.3F;
	/** Seconds a rune takes to light up or go out. */
	public static final float LIGHT_SECONDS = 0.5F;
	/** Runes are at full strength out to this many blocks, then fade to nothing by DRAW_RANGE. */
	public static final double FADE_START = 32.0;
	/** Runes farther than this aren't drawn. */
	public static final double DRAW_RANGE = 64.0;
	/** How far the decal sits off the face, in blocks (no z-fighting). */
	public static final float FACE_OFFSET = 0.004F;
	/** One rune pixel: one pixel of a 16x block, so runes sit on the block's own pixel grid. */
	public static final float RUNE_PIXEL = 1.0F / 16.0F;

	private ChiselTuning() {
	}

	/** How much of a rune shows at a distance (0..1): 1 out to FADE_START, 0 at DRAW_RANGE, smoothstep between. */
	public static float strength(double distance) {
		if (distance <= FADE_START) {
			return 1.0F;
		}
		if (distance >= DRAW_RANGE) {
			return 0.0F;
		}
		double t = (distance - FADE_START) / (DRAW_RANGE - FADE_START);
		return (float) (1.0 - t * t * (3.0 - 2.0 * t));
	}

	/** The rune's shade in the crack blend, for how lit it is (0..1) and how much of it shows. */
	public static float shade(float lit, float strength) {
		float full = CARVED_SHADE + (LIT_SHADE - CARVED_SHADE) * lit;
		return 0.5F + (full - 0.5F) * strength;
	}

	/** The additive light a rune adds, for how lit it is and how much of it shows. */
	public static float glow(float lit, float strength) {
		return LIT_GLOW * lit * strength;
	}
}
