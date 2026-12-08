// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.drowned;

/** Drowned numbers (specs/drowned/README.md). Blocks, blocks per tick, ticks; air 300 a breath (vanilla). */
public final class DrownedTuning {
	// --- fewer, much stronger (attributes; vanilla drowned in brackets) ---------------------------------
	/** Health (vanilla 20). A sword (6-7 damage) needs about 9 hits. */
	public static final double MAX_HEALTH = 60.0;
	/** Armor points (vanilla 2). */
	public static final double ARMOR = 6.0;
	/** Knockback resistance (vanilla 0): hard to shove off its spot, but hits still count toward the grip meter. */
	public static final double KNOCKBACK_RESISTANCE = 0.6;
	/** Base speed (vanilla 0.23). Swimming and dragging use the speeds below. */
	public static final double MOVEMENT_SPEED = 0.23;
	/** On land it crawls: its speed is multiplied by 1 + this (vanilla walks upright at full speed). */
	public static final double LAND_CRAWL_SPEED_BONUS = -0.4;

	// --- natural spawning ---------
	/** Past the cut monster cap, a natural drowned may still spawn while fewer than this many are within NATURAL_NEAR_RANGE (vanilla's own water, depth and darkness rules still apply). */
	public static final int NATURAL_NEAR_CAP = 5;
	public static final double NATURAL_NEAR_RANGE = 48.0;

	// --- waking up: lurk spots near players ------------------------------------------------------
	/** A drowned with a player this close (any mode but spectator) goes looking for a lurk spot; farther, it is vanilla (wanders). */
	public static final double ACTIVATE_RANGE = 32.0;
	/** Lurk spots are looked for around the nearest player, this far from them ... */
	public static final double SPOT_MIN_PLAYER_DISTANCE = 3.0;
	public static final double SPOT_MAX_PLAYER_DISTANCE = 14.0;
	/** ... and at most this far from the drowned (it swims there). */
	public static final double SPOT_MAX_TRAVEL = 32.0;
	/** Random columns tried per search. */
	public static final int SPOT_SEARCH_COLUMNS = 40;
	/** Each column is scanned for a water surface from this many blocks above the player's feet ... */
	public static final int SPOT_SCAN_UP = 3;
	/** ... down to this many below. */
	public static final int SPOT_SCAN_DOWN = 6;
	/** Water exactly this deep over a solid floor. */
	public static final int LURK_DEPTH = 2;
	/** Land (level with the surface, or one block above it) must be this close, in one of 8 directions: the shore it faces. */
	public static final int SHORE_MAX_DISTANCE = 3;
	/** Ticks between spot searches while it has none (a phase-spread scan, not a gameplay cooldown). */
	public static final int SPOT_SEARCH_INTERVAL = 20;
	/** A spot whose nearest player is farther than this is given up (it looks for one near them). */
	public static final double SPOT_RELEASE_DISTANCE = 20.0;
	/** Within this horizontal distance of the spot it stops swimming and takes its place. */
	public static final double ARRIVE_DISTANCE = 1.5;
	/** Swimming to its spot: speed modifier for vanilla's drowned swim control. */
	public static final double TRAVEL_SPEED = 1.2;
	/** Swimming into a ledge it's heading over: rises at this speed (blocks a tick; with water drag about 0.4 block in all). */
	public static final double LEDGE_RISE_SPEED = 0.04;

	// --- lurking ----------------------------------------------------------------------------------
	/** Lurking: its eyes this far above the water's surface. */
	public static final double LURK_EYES_ABOVE_SURFACE = 0.12;
	/** Sunk: the top of its head this far below the surface, or as low as the floor allows (in 2-deep water it stands on the floor and crouches). */
	public static final double SUNK_HEAD_BELOW_SURFACE = 0.1;
	/** How fast it rises and sinks (blocks a tick; the spring toward its height is capped at this). */
	public static final double BOB_SPEED = 0.06;
	/** Ticks between senses scans (one box query); drowned are spread over the phases. */
	public static final int SCAN_INTERVAL = 4;
	/** Things that could look at it or be grabbed are noticed this far (one box query). */
	public static final double SENSE_RANGE = 16.0;
	/** Stared at: something within SENSE_RANGE looking within this many degrees of any point of its head or the water round it, with a clear line of sight to that point. */
	public static final double STARE_HALF_ANGLE = 25.0;
	/** It only moves (changes spot) while nobody looks within this many degrees of it: about the edge of the screen. */
	public static final double UNSEEN_HALF_ANGLE = 70.0;

	// --- restless lurking ------------------------
	/** Unseen, it moves to another lurk spot with a 1-in-this chance a tick (about every 40 s) ... */
	public static final int SHIFT_ONE_IN = 800;
	/** ... or 1 in this (about every 4 s) once its nearest player is farther than SHIFT_FOLLOW_DISTANCE from its spot: it keeps up with you along the shore. */
	public static final int SHIFT_FOLLOW_ONE_IN = 80;
	public static final double SHIFT_FOLLOW_DISTANCE = 10.0;
	/** A new spot is at most this far from the drowned (it swims there under the surface). */
	public static final double SHIFT_MAX_DISTANCE = 16.0;
	/** Lurking, it drifts this far round its spot's centre, slowly (it isn't a statue). */
	public static final double SWAY = 0.15;
	/** Now and then it dips under for a moment: 1 in this a tick (about every 30 s) ... */
	public static final int DIP_ONE_IN = 600;
	/** ... for this many ticks plus up to DIP_TICKS_EXTRA more. */
	public static final int DIP_TICKS = 20;
	public static final int DIP_TICKS_EXTRA = 40;

	// --- ways out: each state's time limit and entry beat (specs/drowned/README.md "The mind") ---------------
	/** Travelling to its spot: at most this long (30 s), then it gives the spot up and looks for another. */
	public static final int TRAVEL_LIMIT = 600;
	/** Setting off (it noticed a player, or moves on unseen): a pause first, looking at the player. */
	public static final int TRAVEL_BEAT = 10;
	/** Tries at a path to its spot before it gives the spot up ... */
	public static final int PATH_TRIES = 3;
	/** ... with this pause between tries ... */
	public static final int PATH_PAUSE_TICKS = 20;
	/** ... after which the spot is skipped this long (1 min). */
	public static final int SPOT_FORGET_TICKS = 1200;
	/** Lurking, pushed farther than this from its spot's centre: it swims back. */
	public static final double PUSHED_OFF_DISTANCE = 2.5;
	/** The lunge's wind-up: it comes up and turns toward the victim this long before it lunges. */
	public static final int SURGE_WIND_UP = 8;
	/** The lunge, wind-up included, lasts at most this long (2 s); then it backs off. */
	public static final int SURGE_LIMIT = 40;
	/** Lunges that run out of time at one victim (a fence, a bank too high) before it leaves them be ... */
	public static final int LUNGE_TRIES = 2;
	/** ... for this long (30 s). */
	public static final int VICTIM_FORGET_TICKS = 600;
	/** Dragging, or holding on beside the one that drags, at most this long (1 min, past every death time); then it lets go. */
	public static final int DRAG_LIMIT = 1200;
	/** Swimming over to join: a pause first, then at most this long (10 s). */
	public static final int JOIN_BEAT = 5;
	public static final int JOIN_LIMIT = 200;
	/** Backing off (after letting go, a lunge that failed, or being hit): a pause looking at what happened, then it swims away for the rest of this (3 s in all). */
	public static final int RETREAT_BEAT = 10;
	public static final int RETREAT_LIMIT = 60;
	/** It swims up to this far away (and this far up or down) when it backs off. */
	public static final int RETREAT_RANGE = 8;
	public static final int RETREAT_HEIGHT = 4;
	/** Warded off (an avoid target in its brain, or a ward's goal moving it): its tell, then at most this long before it rests (IDLE). */
	public static final int WARDED_BEAT = 10;
	public static final int WARDED_TICKS = 200;
	/** Turning: at most this many degrees a tick (half a turn in 9 ticks). */
	public static final float TURN_SPEED = 20.0F;

	// --- hunting swimmers ---------------------------------------------------------------------------
	/** A player afloat or under water this close, in its line of sight, is hunted (vanilla: 35, any player in water, day or night). */
	public static final double HUNT_RANGE = 32.0;
	/** Passive mobs afloat are hunted from this close (one box query, only with a player near). */
	public static final double HUNT_MOB_RANGE = 16.0;
	/** Ticks between looks for a swimmer (a scan rate with a per-drowned offset). */
	public static final int HUNT_SCAN_INTERVAL = 20;
	/** Noticing a swimmer: it rears upright, turns to them and gurgles this long before it sets off. */
	public static final int HUNT_BEAT = 10;
	/** Swimming after its victim (blocks a tick; vanilla's drowned swim control manages about 0.05 sideways, a player swims 0.11 and sprint-swims 0.28). */
	public static final double HUNT_SPEED = 0.16;
	/** It reaches that speed over this many ticks after the beat. */
	public static final int HUNT_RAMP_TICKS = 20;
	/** A hunt lasts at most this long (30 s); then it rests. */
	public static final int HUNT_LIMIT = 600;
	/** After a hunt ends it starts no new one for this long (3 to 5 s). */
	public static final int HUNT_COOLDOWN_MIN = 60;
	public static final int HUNT_COOLDOWN_MAX = 100;
	/** The victim this far away: it gives up. */
	public static final double HUNT_GIVE_UP = 40.0;
	/** The victim out of the water this long (2 s): it gives up and goes back to lurking. */
	public static final int HUNT_DRY_TICKS = 40;
	/** It grabs when the victim's box is within this of its own (vanilla's melee reach is 0.83, so the grab comes first). */
	public static final double HUNT_GRAB_REACH = 1.0;

	// --- boats --------------------------------------------------------------------------------------
	/** A blow on a boat's hull (vanilla zombie attack damage: 3). A boat takes 10 x damage, breaks above 40, and mends 1 a tick. */
	public static final float BOAT_HIT_DAMAGE = 3.0F;
	/** Ticks between blows on a hull (vanilla zombie attack: 20). */
	public static final int BOAT_HIT_INTERVAL = 25;
	/** Reaching the hull: this long before its first blow. */
	public static final int BOAT_REACH_BEAT = 10;
	/** The boat breaks: this long before any drowned grabs the rider (not vanilla's item pickup delay, 10). */
	public static final int BOAT_BREAK_BEAT = 15;
	/** Hunting a boat out of sight or out of water: ticks between path searches to the hull, plus a random 0-6 (vanilla MeleeAttackGoal's 4-10). */
	public static final int BOAT_REPATH_TICKS = 4;
	public static final int BOAT_REPATH_SPREAD = 7;

	/** Blows that break a boat, by vanilla's boat damage rules (VehicleEntity.hurtServer, AbstractBoat.tick). */
	public static int boatBlows(float damage, int interval) {
		float hull = 0.0F;
		for (int blow = 1; blow <= 100; blow++) {
			hull += damage * 10.0F;
			if (hull > 40.0F) {
				return blow;
			}
			hull = Math.max(0.0F, hull - interval);
		}
		return Integer.MAX_VALUE;
	}

	// --- the surge --------------------------------------------------------------------------------
	/** A victim this close (horizontally) ... */
	public static final double SURGE_RANGE = 4.5;
	/** ... standing between this far below the water's surface ... */
	public static final double SURGE_BELOW_SURFACE = 1.0;
	/** ... and this far above it (on the bank) ... */
	public static final double SURGE_ABOVE_SURFACE = 2.5;
	/** ... with its back turned: the drowned is more than this many degrees from where it faces (its screen ends at about 50) ... */
	public static final double BACK_TURNED_ANGLE = 100.0;
	/** ... and nothing staring at the drowned (a friend watching the water keeps you safe). */
	public static final boolean WATCHED_BLOCKS_SURGE = true;
	/** Lunge speed toward the victim (blocks a tick: faster than a sprint, for a moment). */
	public static final double SURGE_SPEED = 0.3;
	/** Upward kick when the victim stands higher than it (climbing out onto the bank). */
	public static final double SURGE_CLIMB = 0.42;
	/** It leaves the water at most this far (horizontally from its lurk spot) to reach a victim at the edge. */
	public static final double LAND_REACH = 3.5;
	/** It gives up the surge when the victim gets this far away. */
	public static final double SURGE_GIVE_UP = 7.0;
	/** It grabs when the victim's box is within this of its own. */
	public static final double GRAB_REACH = 0.8;

	// --- the grab ---------------------------------------------------------------------------------
	/**
	 * Held by the ankles: upright, the victim's soles sit at its outstretched hands (vanilla's
	 * zombie arm pose, about 80 degrees forward from hanging), this far in front of it (centre to centre) ...
	 */
	public static final double HOLD_FORWARD = 0.72;
	/** ... and this far above its own feet, so the victim floats above it and goes down feet first. */
	public static final double HOLD_UP = 1.2;
	/** Lying (crawling on land), its hands reach past its head along the ground: the victim's feet this far in front ... */
	public static final double HOLD_LYING_FORWARD = 1.2;
	/** ... at ground level. Between the two, the hold follows its swim amount (the posture easing in and out). */
	public static final double HOLD_LYING_UP = 0.0;
	/** Deep water is looked for this far around (a square, every DEEP_SEARCH_STEP columns). */
	public static final int DEEP_SEARCH_RADIUS = 10;
	public static final int DEEP_SEARCH_STEP = 2;
	/** Depth is measured down to this many blocks. */
	public static final int DEEP_MAX_DEPTH = 24;
	/** Dragging backwards through water (blocks a tick; a player swims about 0.1). */
	public static final double DRAG_SPEED = 0.07;
	/** Crawling backwards on land, dragging. */
	public static final double DRAG_LAND_SPEED = 0.06;
	/** Within this of its deep-water spot it looks for deeper water again (and stays if there is none). */
	public static final double DRAG_ARRIVE = 0.8;
	/* The grip's hits, scaled along the grip meter from start to full values (specs/drowned/README.md "The grip"). */
	/** Its hits: a chance each tick (no fixed rhythm, B19), from 1/50 (about every 2.5 s) ... */
	public static final float HIT_CHANCE_PER_TICK = 1.0F / 50.0F;
	/** ... to 1/10 (about every half second). */
	public static final float HIT_CHANCE_FULL = 1.0F / 10.0F;
	/** Damage of one hit, from 2 (vanilla drowned melee: 3 on normal) ... */
	public static final float HIT_DAMAGE = 2.0F;
	/** ... to 4. */
	public static final float HIT_DAMAGE_FULL = 4.0F;
	/** Air knocked out by a hit, from 45 (1.5 bubbles) ... (specs/drowned/README.md "Air loss"). */
	public static final int HIT_AIR_LOSS = 45;
	/** ... to 90 (3 bubbles). */
	public static final int HIT_AIR_LOSS_FULL = 90;
	/** Bubbles streaming off the victim every 2 ticks: 1 at the start, up to 1 + this when the grip is at its tightest. */
	public static final int ESCALATION_BUBBLES = 6;

	// --- others join in -----------------------------------------------------------------------------
	/** Drowned already this close to one that drags someone swim over and grab the other leg (no new ones spawn). */
	public static final double JOIN_RANGE = 16.0;
	/** At most this many join (2: three holding in all). */
	public static final int MAX_EXTRA_HOLDERS = 2;
	/** Undertow: break a grip with this many drowned holding on (the dragger and every helper it can have). */
	public static final int UNDERTOW_HOLDERS = 1 + MAX_EXTRA_HOLDERS;
	/** Ticks between the dragging drowned's looks for helpers (one box query of JOIN_RANGE; a scan rate, not a gameplay cooldown). */
	public static final int JOIN_SCAN_INTERVAL = 20;
	/** Swimming over to the victim (blocks a tick). */
	public static final double JOIN_SPEED = 0.15;
	/** It takes hold within this of its grip point. */
	public static final double JOIN_REACH = 1.0;
	/** It gives up joining past this distance from the victim. */
	public static final double JOIN_GIVE_UP = 24.0;
	/** Each extra holder grips from the side: this many degrees round from the first one's grip. */
	public static final float JOIN_SIDE_ANGLE = 90.0F;
	/** Grip-break points per hit are divided by 1 + this per extra holder (two holding: /1.6; three: /2.2). Hits on any holder count. */
	public static final float GRIP_EXTRA_HOLDER_DIVISOR = 0.6F;
	/** Each extra holder makes the drag this much faster (+35 %). */
	public static final double DRAG_SPEED_PER_HELPER = 0.35;

	// --- the grip meter ----------------------------
	/** The grip, 0 to this: at 0 you're free; at the top its hits are at their worst. */
	public static final float GRIP_FULL = 100.0F;
	/** It starts here when a drowned grabs (half). */
	public static final float GRIP_START = 50.0F;
	/** It rises this much each tick it drags you (5 a second: from half to full in 10 s if nobody fights) ... */
	public static final float GRIP_RISE_PER_TICK = 0.25F;
	/** ... and this much faster per extra holder (+50 %: two holding, 7.5 a second; three, 10). */
	public static final float GRIP_RISE_PER_HELPER = 0.5F;
	/** Every hit with an attacker (anyone's: the victim, a friend, an arrow) ... */
	public static final float GRIP_HIT_POINTS = 6.0F;
	/** ... plus this per point of damage (before armor). An iron sword hit (6) is 24; fists (1, at most two a second through vanilla's hurt time) 9. */
	public static final float GRIP_DAMAGE_POINTS = 3.0F;
	/** Axes multiply the hit's points (an iron axe hit, 9 damage: 49.5; two fast ones free you from a fresh grab). */
	public static final float GRIP_AXE_MULTIPLIER = 1.5F;
	/** Per level of Impaling on the weapon (a thrown or stabbing trident). */
	public static final float GRIP_IMPALING_POINTS_PER_LEVEL = 12.0F;
	/** Per level of Knockback on the weapon. */
	public static final float GRIP_KNOCKBACK_POINTS_PER_LEVEL = 10.0F;
	/** Released: the drowned is pushed back this fast (away from the victim) ... */
	public static final double RECOIL_SPEED = 0.5;
	/** ... and the victim nudged up (toward the surface) this fast. */
	public static final double RELEASE_LIFT = 0.3;

	// --- tridents (D6) ---------------------------------------------------------------------------
	/** Buried treasure gets one more pool rolling a trident at this chance ("a rare item"). Drowned no longer spawn holding one. */
	public static final float TREASURE_TRIDENT_CHANCE = 0.1F;

	private DrownedTuning() {
	}

	/** Ticks before a dragging drowned looks again for deeper water after finding none. */
	public static final int DEEP_SEARCH_RETRY_TICKS = 10;
}
