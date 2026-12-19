// dte:C6,B19,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

/** Echoes and the Unending charge (specs/totems-artifacts/echoes.md, "Numbers"). */
public final class EchoTuning {
	// --- spawning ---
	/** Ticks between spawn attempts round a carrier (45-75 s). */
	public static final int INTERVAL_MIN_TICKS = 900;
	public static final int INTERVAL_MAX_TICKS = 1500;
	/** Live Echoes a carrier can have within LOSE_RANGE (as far as an Echo of theirs lives). */
	public static final int MAX_NEARBY = 2;
	/** Spawn ring round the carrier. */
	public static final int SPAWN_MIN_DIST = 10;
	public static final int SPAWN_MAX_DIST = 22;
	public static final int SPAWN_TRIES = 16;

	// --- body ---
	/** Health (zombie 20, vindicator 24). */
	public static final double HEALTH = 30.0;
	/** Melee damage on Normal (zombie 3, wither skeleton 8, vindicator 13); the sword adds nothing. */
	public static final double ATTACK_DAMAGE = 9.0;
	/** Movement speed attribute (zombie 0.23, vindicator 0.35). */
	public static final double MOVEMENT_SPEED = 0.3;
	/** Armor of its own under the copied set (zombie 2): none, it wears only what the carrier wears. */
	public static final double BASE_ARMOR = 0.0;
	public static final double KNOCKBACK_RESISTANCE = 0.5;
	public static final double FOLLOW_RANGE = 48.0;
	/** Speed multipliers for creeping up and for the chase. */
	public static final double STALK_SPEED = 0.8;
	public static final double CHASE_SPEED = 1.15;

	// --- the stare ---
	/** Vanilla isLookingAtMe cone, scaled by distance (Enderman 0.025): about 10 degrees at 4 blocks, 7 at 8, 5 at 16. */
	public static final double STARE_CONE = 0.06;
	/** Beyond this the carrier is gone: it fades. */
	public static final double LOSE_RANGE = 48.0;
	/** Within this, unseen, it stops creeping and strikes. */
	public static final double STRIKE_RANGE = 2.5;

	// --- the mind (ticks) ---
	/** The Finality Echo comes only to a carrier this near the Finality pedestal (the island is 7 blocks in radius). */
	public static final double FINALITY_SPAWN_RANGE = 12.0;
	/** The Finality Echo waits at most this long (2 min), then attacks anyway. */
	public static final int WAIT_MAX_TICKS = 2400;
	/** The Finality Echo attacks once its carrier is this far from where they took the totem (the island is 7 blocks in radius). */
	public static final double LEAVE_DISTANCE = 6.0;
	/** In The Beginning the Finality Echo steps back in behind its carrier once this far off (or fallen below the void line). */
	public static final double REPOSITION_RANGE = 16.0;
	/** Ticks between the level's checks that the fighting Finality Echo is near its carrier (it runs even where the Echo isn't ticking). */
	public static final int STEP_IN_CHECK_TICKS = 5;
	/** Ticks between searches for a spot behind the carrier while one is wanted (each search tries up to 216 spots). */
	public static final int SPOT_SEARCH_TICKS = 5;
	/** It stands this far in front of the carrier. */
	public static final double WAIT_SPAWN_DISTANCE = 3.0;
	public static final int STALK_MIN_TICKS = 600;
	public static final int STALK_MAX_TICKS = 900;
	public static final int SEEN_TICKS = 8;
	/** The moment it stays gone before looking for a spot behind the carrier. */
	public static final int HIDDEN_MOMENT_MIN_TICKS = 20;
	public static final int HIDDEN_MOMENT_MAX_TICKS = 30;
	/** No spot behind the carrier by then: it fades. */
	public static final int HIDDEN_MAX_TICKS = 100;
	/** The warning once back: it stands, faces the carrier and sighs before it moves. */
	public static final int REAPPEAR_TICKS = 12;
	public static final int ATTACK_BEAT = 6;
	public static final int ATTACK_MIN_TICKS = 600;
	public static final int ATTACK_MAX_TICKS = 900;
	/** In the fight with no hit landed or taken for this long: it can't reach the carrier, so it vanishes again. */
	public static final int NO_CONTACT_TICKS = 240;
	/** After a vanish it can't vanish again for this long. */
	public static final int VANISH_COOLDOWN_MIN_TICKS = 200;
	public static final int VANISH_COOLDOWN_MAX_TICKS = 300;
	/** Vanishes in one Echo's life; out of reach after that, it fades instead of vanishing again. */
	public static final int MAX_VANISHES = 2;
	public static final int FADE_TICKS = 20;

	// --- the spot behind ---
	/** Distances behind the carrier tried, nearest first after the first. */
	public static final double[] BEHIND_DISTANCES = {3.0, 2.0, 4.0};
	/** Angles off straight behind tried (degrees), straight behind first. */
	public static final int[] BEHIND_ANGLES = {0, 30, -30, 60, -60};
	/** The Finality Echo's further angles off straight behind (degrees) when nothing behind passes: round the sides to the front. */
	public static final int[] FALLBACK_ANGLES = {90, -90, 120, -120, 150, -150, 180};
	/** Heights tried round the carrier's feet. */
	public static final int[] BEHIND_HEIGHTS = {0, 1, -1, 2, -2, -3};

	// --- the Echo Sword's echo strike and Echoes' damage rules ---
	/** Ticks from a player's sword hit to its echo: half of vanilla's 20-tick hurt cooldown, so the echo lands just as a second hit could, before the sword's next full swing (12.5 ticks). */
	/** Ticks a stepped-in Echo stays unseen at its new spot, so clients finish moving it before it shows (no glide). */
	public static final int REVEAL_DELAY_TICKS = 4;
	public static final int STRIKE_DELAY_TICKS = 10;
	/** One echo per 1.5 s, shown on the sword as vanilla's cooldown sweep (about one full-strength swing in three echoes). */
	public static final int STRIKE_COOLDOWN_TICKS = 30;
	/** A sword's full-strength swing (vanilla attack speed 1.6 a second). */
	public static final double SWORD_SWING_TICKS = 20.0 / 1.6;
	/** The echo's share of the hit it repeats (the hit's damage before armor). */
	public static final float STRIKE_DAMAGE_FRACTION = 1.0F / 3.0F;
	/** The echo's pull toward the attacker: vanilla's own melee knockback strength, reversed. */
	public static final double STRIKE_PULL = 0.4;
	/** The echo strike's Warden sonic boom: quiet (the Warden's is 3.0) and high, a small echo of it. */
	public static final float BOOM_VOLUME = 0.45F;
	public static final float BOOM_PITCH = 1.7F;
	/** What an Echo takes of normal physical damage (melee, projectiles, explosions, falling blocks), after its copied armor. */
	public static final float PHYSICAL_DAMAGE_TAKEN = 1.0F / 3.0F;
	/** What an Echo takes of an echo strike. */
	public static final float STRIKE_DAMAGE_TAKEN = 3.0F;

	// --- the Unending charge ---
	/** A full bar: nine stacks, a hotbar's worth. */
	public static final int CHARGE_CAPACITY = 576;
	/** One of your Echoes slain: a quarter stack. */
	public static final int CHARGE_PER_ECHO = 16;
	/** One ghostly haunted-camp mob slain (Reworked Mobs calls UnendingCharge.add with this): four blocks. */
	public static final int CHARGE_PER_CAMP_MOB = 4;
	// --- what a placed block costs (the highest of its tags and its rarity; more than the bar holds: no charge spent) ---
	/** Plain building blocks (#unending_building_blocks): one charge, one block. */
	public static final int COST_BUILDING = 1;
	/** Any other block (crafted blocks, containers, redstone): a camp mob's worth. */
	public static final int COST_DEFAULT = 4;
	/** Ores, metal and lapis/redstone/coal blocks, shulker boxes (#unending_cost_valuable), uncommon rarity: two Echoes. */
	public static final int COST_VALUABLE = 32;
	/** Diamond and emerald (ore and block), ancient debris, conduit, Wanderite (#unending_cost_precious): a quarter bar, nine Echoes. */
	public static final int COST_PRECIOUS = 144;
	/** Netherite block, beacon, spawner, wither skeleton skull (#unending_cost_priceless), rare rarity: half the bar. */
	public static final int COST_PRICELESS = 288;
	/** Dragon egg, dragon head, heavy core (#unending_cost_unique), epic rarity: the whole bar, 36 Echoes. */
	public static final int COST_UNIQUE = CHARGE_CAPACITY;
	/** How often an Echo re-copies its carrier's armor (1 s). */
	public static final int MIRROR_CHECK_TICKS = 20;
	/** Glints over a block placed with charge, plus this many per doubling of its cost (1: 5, 32: 25, 576: 42). */
	public static final int GLINTS_PER_PLACE = 5;
	public static final double GLINTS_PER_COST_DOUBLING = 4.0;
	/** The bar's colour: pale ghostly cyan. */
	public static final int CHARGE_BAR_COLOR = 0xA8ECFF;

	private EchoTuning() {
	}
}
