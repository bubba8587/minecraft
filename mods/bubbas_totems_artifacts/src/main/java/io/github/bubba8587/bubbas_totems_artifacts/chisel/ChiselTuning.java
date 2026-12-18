// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/** Every Chisel and rune number (specs/totems-artifacts/chisel.md). */
public final class ChiselTuning {
	/** Runes in the cycle (vanilla's enchanting-table letters a to z); one more click past the last clears the face. */
	public static final int RUNES = 26;
	/** A lit rune: a white layer over the block at this opacity, normal blend, glowing (emissive). */
	public static final double LIT_OPACITY = 0.45;
	/** Inside The Beginning every rune is lit, and its white layer is this opaque: near-white glyphs on any block. */
	public static final double BEGINNING_LIT_OPACITY = 0.85;
	/** Soft white halo on pixels bordering a lit rune: cardinal neighbours and diagonal-only corners. */
	public static final double LIT_HALO_OPACITY = 0.14;
	public static final double LIT_HALO_CORNER_OPACITY = 0.06;
	/** A lit panel rune sends an enchanting glyph to its vault on 1 tick in this many (vanilla's bookshelf to table: 16, so a 3 x 3 panel sends about one a tick, like a full enchanting setup). */
	public static final int PARTICLE_CHANCE = 8;
	/** Glyphs fly only from runes within this many blocks of the player. */
	public static final int PARTICLE_RANGE = 32;
	/** The face brightness the spec's numbers are worked out for: vanilla's north and south face shade, where most carvings sit. */
	public static final float REFERENCE_SHADE = 0.8F;
	/** The carving (the owner's Krita stack): the block's own texture, clipped to the rune, at this opacity over a black rune. */
	public static final double TEXTURE_OPACITY = 0.95;
	/** Then an HSL lightness filter at this setting (-0.2: Krita's Lightness -20). */
	public static final double LIGHTNESS_FILTER = -0.2;
	/** Then the whole group multiplied over the block at this opacity. */
	public static final double GROUP_OPACITY = 0.6;
	/** The groove's lit lip (the pixel below and right of a stroke): the block brightened by this fraction, gone when lit. */
	public static final double LIP = 0.08;
	/** Seconds a rune takes to light up or go out. */
	public static final float LIGHT_SECONDS = 0.5F;
	/** A Weathered Ruined Gate's runes wake as a player nears: unlit beyond GATE_GLOW_FAR blocks, fully lit by GATE_GLOW_NEAR. */
	public static final double GATE_GLOW_FAR = 24.0;
	public static final double GATE_GLOW_NEAR = 8.0;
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

	/** How lit a Weathered Ruined Gate's rune is with a player this far off (0..1): 0 beyond GATE_GLOW_FAR, 1 within GATE_GLOW_NEAR, smoothstep between. */
	public static float gateGlow(double distance) {
		if (distance <= GATE_GLOW_NEAR) {
			return 1.0F;
		}
		if (distance >= GATE_GLOW_FAR) {
			return 0.0F;
		}
		double t = (GATE_GLOW_FAR - distance) / (GATE_GLOW_FAR - GATE_GLOW_NEAR);
		return (float) (t * t * (3.0 - 2.0 * t));
	}
}
