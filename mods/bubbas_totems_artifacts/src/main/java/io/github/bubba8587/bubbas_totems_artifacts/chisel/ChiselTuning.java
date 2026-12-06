// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** How much darker a carved rune is than its block, in CIELAB L*, on a REFERENCE_SHADE face (vanilla's shading on stone: 10 and 21). */
	public static final double CARVE_LIGHTNESS = 14.0;
	/** How much brighter a lit rune is than its block, in L*, on a REFERENCE_SHADE face (less on near-white blocks, which reach white). */
	public static final double LIT_LIGHTNESS = 22.0;
	/** The face brightness the lightness steps are set for: vanilla's north and south face shade, where most carvings sit. */
	public static final float REFERENCE_SHADE = 0.8F;
	/** The power on the block's normalised colour in the carving's multiply: 1 is the hue and saturation of multiplying it by itself. */
	public static final double HUE_DEPTH = 1.0;
	/** The carving never multiplies a block by less than this (near-black blocks, whose runes can't get 14 darker). */
	public static final double CARVE_FLOOR = 0.3;
	/** Seconds a rune takes to light up or go out. */
	public static final float LIGHT_SECONDS = 0.5F;
	/** Runes are at full strength out to this many blocks, then fade to nothing by DRAW_RANGE (no pop). */
	public static final double FADE_START = 48.0;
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
}
