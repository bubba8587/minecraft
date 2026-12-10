// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.captain;

/**
 * Every Wither Captain, Soulfire Blaze and Captain's Helm number the owner tunes by playing (specs/wither-captain.md).
 * Starting values are the builder's.
 */
public final class CaptainTuning {
	private CaptainTuning() {
	}

	// --- the captain ----------------------------------------------------------------------------------

	/** Wither skeleton: 20 health. */
	public static final double CAPTAIN_HEALTH = 120.0;
	/** Wither skeleton: 4 (set in its finalizeSpawn), plus the stone sword. */
	public static final double CAPTAIN_ATTACK_DAMAGE = 5.0;
	/** Size against a wither skeleton (the scale attribute: model and hitbox). */
	public static final double CAPTAIN_SCALE = 1.1;
	public static final double CAPTAIN_KNOCKBACK_RESISTANCE = 0.3;
	public static final double CAPTAIN_FOLLOW_RANGE = 24.0;
	/** A player this close (blocks) sees the boss bar. */
	public static final double BOSS_BAR_RANGE = 32.0;
	/** A targeted player this close (blocks) counts as the captain's first fight. */
	public static final double ENGAGE_RANGE = 16.0;

	// --- the summoning phase ---------------------------------------------------------------------------

	/** Hits taken in the normal phase before it summons again. */
	public static final int HITS_TO_SUMMON = 4;
	/** Soulfire Blazes per phase, uniform between these. */
	public static final int BLAZES_MIN = 1;
	public static final int BLAZES_MAX = 3;
	/** Ticks from the phase starting to the first blaze, and between blazes. */
	public static final int FIRST_SUMMON_DELAY = 30;
	public static final int SUMMON_INTERVAL = 50;
	/** Ticks it stays in the phase after the last blaze. */
	public static final int LINGER_AFTER_LAST = 60;
	/** The longest phase (three blazes and the linger after), plus a second: its mind's limit on the phase. */
	public static final int SUMMON_LIMIT = FIRST_SUMMON_DELAY + (BLAZES_MAX - 1) * SUMMON_INTERVAL + LINGER_AFTER_LAST + 20;
	/** Damage it takes in the phase, as a share of normal. */
	public static final float SUMMONING_DAMAGE_FACTOR = 0.25F;
	/** No more summons while this many of its blazes are alive. */
	public static final int MAX_LIVE_BLAZES = 4;
	/** More players, more blazes: each summon beat calls one per player fighting it (hurt it in the last minute, within BOSS_BAR_RANGE), up to this many. */
	public static final int BLAZES_PER_BEAT_MAX = 3;
	/** Each player past the first raises MAX_LIVE_BLAZES by this much. */
	public static final int LIVE_BLAZES_PER_EXTRA_PLAYER = 2;
	/** Summoned blazes appear this far out (horizontal, blocks) and this far up. */
	public static final double SUMMON_RADIUS_MIN = 2.0;
	public static final double SUMMON_RADIUS_MAX = 3.5;
	public static final double SUMMON_HEIGHT = 1.5;
	/** Where SUMMON_HEIGHT has no room (a low ceiling), lower by this much at a time, down to its feet. */
	public static final double SUMMON_HEIGHT_STEP = 0.5;
	/** Spots round it tried before a blaze appears where it stands. */
	public static final int SUMMON_TRIES = 8;
	/** Its summoned blazes are looked for this far out (burning out on its death, the live count). */
	public static final double BLAZE_LINK_RANGE = 48.0;

	// --- soul lava in the summoning phase --------------------------------------------------------------

	/** Soulfire Lava sources it wells up per phase, uniform between these (each floods up to 7 blocks out, as Nether lava does). */
	public static final int LAVA_POOLS_MIN = 3;
	public static final int LAVA_POOLS_MAX = 5;
	/** Ticks from the phase starting to the first pool's warning, and between warnings. */
	public static final int FIRST_LAVA_DELAY = 10;
	public static final int LAVA_INTERVAL = 20;
	/** Ticks a spot bubbles with souls before the lava wells up (its tell). */
	public static final int LAVA_WARNING = 15;
	/** The first pool is at its feet; the rest up to this far out (horizontal, vertical; vanilla LandRandomPos), towards its target. */
	public static final int LAVA_RANGE = 4;
	public static final int LAVA_RANGE_Y = 2;
	/** Spots tried for each pool. */
	public static final int LAVA_TRIES = 10;

	// --- warded off ------------------------------------------------------------------------------------

	/** Warded off (an avoid target in its brain, or a ward's goal moving it): its tell, then at most this long before it is a plain wither skeleton again. */
	public static final int WARDED_BEAT = 10;
	public static final int WARDED_TICKS = 200;

	// --- loot ------------------------------------------------------------------------------------------
	// Shards 1-2 and the helm 1 in 4: data/bubbas_reworked_mobs/loot_table/entities/wither_captain.json.

	// --- natural spawning ------------------------------------------------------------------------------

	/** Chance a natural fortress wither skeleton spawn is a captain instead. */
	public static final float FORTRESS_CAPTAIN_CHANCE = 1.0F / 50.0F;
	/** Never a natural captain within this many blocks of another. */
	public static final double CAPTAIN_SPACING = 48.0;
	/** Soulfire Blaze weight in the soul sand valley's monster spawns (skeleton 20, ghast 50, enderman 1). */
	public static final int SOULFIRE_BLAZE_VALLEY_WEIGHT = 2;

	// --- Soulfire Blazes -------------------------------------------------------------------------------

	/** A charge's whole hit on the living (a blaze fireball does 5). */
	public static final float CHARGE_DAMAGE = 7.5F;
	/** Its fire part, a blaze fireball's: all that undead and Soulguard take; the rest is the soul part, all Fire Resistance lets through. */
	public static final float CHARGE_FIRE_DAMAGE = 5.0F;
	/** Seconds a charge sets its target alight (a blaze fireball: 5). */
	public static final float CHARGE_BURN_SECONDS = 5.0F;
	/** How often (ticks) a summoned blaze checks its captain is still alive. */
	public static final int BLAZE_LINK_CHECK = 20;

	/** A Soulfire Blaze's smoke: each of vanilla's two large smoke puffs a tick becomes a soul particle 1 in this many times. */
	public static final int SOUL_SMOKE_ONE_IN = 6;
}
