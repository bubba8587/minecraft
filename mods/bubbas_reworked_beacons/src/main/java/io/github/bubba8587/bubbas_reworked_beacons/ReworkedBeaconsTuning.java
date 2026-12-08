// dte:C5
package io.github.bubba8587.bubbas_reworked_beacons;

/** Every number the owner tunes by playing. */
public final class ReworkedBeaconsTuning {
	private ReworkedBeaconsTuning() {
	}

	/** Ticks between pulses: vanilla's 4 seconds. */
	public static final int PULSE_TICKS = 80;
	/** Ticks between checks for an upside-down beacon above. */
	public static final int PAIR_CHECK_TICKS = 20;
	/** Highest Gem Power each pyramid layer count lets through, indexed by layers 0-4: 1 layer I, 2 up to III, 3 up to V, 4 VI. */
	private static final int[] POWER_CAP_BY_LEVELS = { 0, 1, 3, 5, 6 };
	/** A pair's sideways reach, as a multiple of vanilla's range: 60 / 90 / 120 / 150. */
	public static final int PAIRED_RANGE_MULTIPLIER = 3;
	/** A pair's box reaches this many blocks below the floor pyramid and above the ceiling pyramid. */
	public static final int PAIRED_VERTICAL_MARGIN = 10;

	/** The Gem Power cap for a pyramid of this many layers. */
	public static int powerCap(int levels) {
		return POWER_CAP_BY_LEVELS[Math.max(0, Math.min(levels, POWER_CAP_BY_LEVELS.length - 1))];
	}
}
