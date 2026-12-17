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
	/** Geode shell: inner cavity, slime lining and honey layer radii (outer radius minus these), and the mouth. */
	public static final double CAVITY_INSET = 2.6;
	public static final double LINING_INSET = 1.4;
	public static final double HONEY_INSET = 0.9;
	public static final double SHELL_WOBBLE = 0.55;
	public static final double MOUTH_FORWARD_SHARE = 0.22;
	public static final float HONEY_SHARE = 0.65F;
	public static final float MUD_SHARE = 0.55F;
	public static final float PACKED_MUD_SHARE = 0.35F;
	/** Surface geodes: how far past the shell the earth mound eases out, how ragged its edge is, and the deepest drop it fills. */
	public static final int MOUND_REACH = 12;
	public static final double MOUND_RAGGEDNESS = 0.3;
	public static final int MOUND_MAX_DROP = 4;
	/** Where (cosine from the mouth's direction) the mound starts dropping to the mouth's sill, and where it's fully down. */
	public static final double MOUND_FRONT_FROM = 0.05;
	public static final double MOUND_FRONT_FULL = 0.45;
	/** Mud seeping into the ground or rock round the shell: how far, and its share right at the shell. */
	public static final int SEEP_REACH = 4;
	public static final double SEEP_SHARE = 0.7;
	/** Slimes placed in the cavity when the geode generates (persistent, so they wait for a player). */
	public static final int INITIAL_SLIME_MIN = 2;
	public static final int INITIAL_SLIME_MAX = 3;
	/** Budding Slime spawns on a random tick only with a player this close (blocks). */
	public static final double BUD_PLAYER_RADIUS = 28.0;
	/** A player this close who can see a Budding Slime has found the geode (advancement). */
	public static final double FIND_RADIUS = 24.0;
	/** Half-size of the box round a Budding Slime in which its geode's slimes are counted. */
	public static final double BUD_COUNT_RADIUS = GEODE_MAX_RADIUS + 10.0;
	public static final double BUD_SPAWN_SPEED = 0.18;
	public static final double BUD_SPAWN_LIFT = 0.22;
	/** Inverse-size weighted slime cap per geode (Small=1, Medium=2, Large=4, Largest=8 -> max 8 Small, 4 Medium, 2 Large, or 1 Largest). */
	public static final int MAX_WEIGHTED_SLIMES = 8;
	/** Radius within which at most one Largest Slime may form by merging, and within which buds stay quiet while one lives. */
	public static final double LARGEST_EXCLUSION_RADIUS = 48.0;

	// --- Slime sizes & combat ---
	/** New boss-like Largest Slime size (vanilla sizes are 1, 2, 4). */
	public static final int LARGEST_SIZE = 8;
	/** Ticks between water-dissolution damage ticks while standing in water, and damage per tick. */
	public static final int WATER_DISSOLVE_TICKS = 20;
	public static final float WATER_DISSOLVE_DAMAGE = 1.0F;
	/** Burst damage dealt by a Splash or Lingering Water Bottle. */
	public static final float SPLASH_WATER_DAMAGE = 4.0F;
	public static final double SPLASH_WATER_RADIUS = 4.0;
	/** Shortest gap between two bounce effects (vanilla's hurt cooldown). */
	public static final int BOUNCE_COOLDOWN_TICKS = 20;
	/** Knockback of a bounced hit. */
	public static final double BOUNCE_PUSH = 0.22;
	public static final double BOUNCE_LIFT = 0.12;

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
	/** A slime must be this old (ticks) before it merges, so a killed Largest Slime's pieces can't re-form at once. */
	public static final int MERGE_MIN_AGE_TICKS = 1200;
	public static final double MERGE_STEER_SPEED = 1.15;
	/** Most degrees a merging or absorbing slime turns per tick. */
	public static final float STEER_TURN_DEGREES = 16.0F;

	/** Largest Slime (size 8+) mob absorption parameters. */
	public static final double ABSORB_SEARCH_RADIUS = 14.0;
	public static final double ABSORB_MAX_RANGE = 18.0;
	public static final double ABSORB_TOUCH_MARGIN = 0.55;
	public static final int ABSORB_BEAT_TICKS = 12;
	public static final int ABSORB_LIMIT_TICKS = 200;
	public static final int ABSORB_COOLDOWN_TICKS = 120;
	public static final double ABSORB_STEER_SPEED = 1.25;
	/** Permanent attribute growth per absorbed mob (+10% scale and +8 max HP, both up to 10 mobs: 2x scale, 144 HP). */
	public static final double ABSORB_SCALE_STEP = 0.10;
	public static final int ABSORB_MAX_SCALE_STACKS = 10;
	public static final double ABSORB_HEALTH_STEP = 8.0;
	public static final int ABSORB_MAX_HEALTH_STACKS = 10;

	/** Warded state beat and cap. */
	public static final int WARDED_BEAT_TICKS = 10;
	public static final int WARDED_LIMIT_TICKS = 200;
}
