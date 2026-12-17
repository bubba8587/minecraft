// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.slime;

/** Tuning constants for Slime Geodes, Budding Slime, Slime merging, damage rules, and Largest Slime absorption. */
public final class SlimeTuning {
	private SlimeTuning() {
	}

	// --- Slime Geodes ---
	/** Outer radius of a Slime Geode (larger than vanilla's ~6-block amethyst geode). */
	public static final int GEODE_MIN_RADIUS = 7;
	public static final int GEODE_MAX_RADIUS = 9;
	/** Per-chunk placement odds: rare underground, occasional aboveground in Swamps. */
	public static final float UNDERGROUND_CHUNK_CHANCE = 1.0F / 110.0F;
	public static final float SWAMP_CHUNK_CHANCE = 1.0F / 55.0F;
	public static final int UNDERGROUND_MIN_Y = -32;
	public static final int UNDERGROUND_MAX_Y = 36;
	/** Share of inner cavity-facing Slime Blocks replaced by Budding Slime, and min/max count per geode. */
	public static final float BUD_SHARE = 0.12F;
	public static final int MIN_BUDS = 4;
	public static final int MAX_BUDS = 14;
	/** Distance at which a player's first approach wakes a geode and spawns its initial Slimes. */
	public static final double VISIT_RADIUS = 28.0;
	public static final int INITIAL_SLIME_MIN = 2;
	public static final int INITIAL_SLIME_MAX = 3;
	/** Ticks between budding spawn checks per loaded geode (8 seconds). */
	public static final int BUD_CHECK_INTERVAL = 160;
	/** Inverse-size weighted slime cap per geode (Small=1, Medium=2, Large=4, Largest=8 -> max 8 Small, 4 Medium, 2 Large, or 1 Largest). */
	public static final int MAX_WEIGHTED_SLIMES = 8;
	/** Extra search margin outside a geode's radius when counting its slimes. */
	public static final double SLIME_COUNT_MARGIN = 10.0;
	/** Radius within which at most one Largest Slime may form by merging. */
	public static final double LARGEST_EXCLUSION_RADIUS = 28.0;

	// --- Slime sizes & combat ---
	/** New boss-like Largest Slime size (vanilla sizes are 1, 2, 4). */
	public static final int LARGEST_SIZE = 8;
	/** Ticks between water-dissolution damage ticks while standing in water, and damage per tick. */
	public static final int WATER_DISSOLVE_TICKS = 20;
	public static final float WATER_DISSOLVE_DAMAGE = 1.0F;
	/** Burst damage dealt by a Splash or Lingering Water Bottle. */
	public static final float SPLASH_WATER_DAMAGE = 4.0F;

	// --- Slime merging & absorption AI ---
	/** Interval (ticks) between IDLE checks for merging or absorption targets. */
	public static final int MIND_SCAN_TICKS = 60;
	/** Chance per scan that a size 1/2/4 slime seeks a same-size partner to merge with. */
	public static final float MERGE_CHANCE = 0.25F;
	public static final double MERGE_SEARCH_RADIUS = 10.0;
	public static final double MERGE_MAX_RANGE = 14.0;
	public static final double MERGE_TOUCH_MARGIN = 0.65;
	public static final int MERGE_BEAT_TICKS = 10;
	public static final int MERGE_LIMIT_TICKS = 160;
	public static final int MERGE_COOLDOWN_TICKS = 200;

	/** Largest Slime (size 8+) mob absorption parameters. */
	public static final double ABSORB_SEARCH_RADIUS = 14.0;
	public static final double ABSORB_MAX_RANGE = 18.0;
	public static final double ABSORB_TOUCH_MARGIN = 0.55;
	public static final int ABSORB_BEAT_TICKS = 12;
	public static final int ABSORB_LIMIT_TICKS = 200;
	public static final int ABSORB_COOLDOWN_TICKS = 120;
	/** Permanent attribute growth per absorbed mob (+10% scale up to +100%, +8 max HP). */
	public static final double ABSORB_SCALE_STEP = 0.10;
	public static final int ABSORB_MAX_SCALE_STACKS = 10;
	public static final double ABSORB_HEALTH_STEP = 8.0;

	/** Warded state beat and cap. */
	public static final int WARDED_BEAT_TICKS = 10;
	public static final int WARDED_LIMIT_TICKS = 200;
}
