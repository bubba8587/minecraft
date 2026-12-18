// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin;

/** Every Boss Piglin number the owner tunes by playing (specs/boss-piglin.md). Starting values are the builder's. */
public final class BossPiglinTuning {
	private BossPiglinTuning() {
	}

	// --- stats ---------------------------------------------------------------------------------------

	/** Piglin 16, piglin brute 50. */
	public static final double HEALTH = 70.0;
	/** Piglin and brute: 0.35. */
	public static final double MOVEMENT_SPEED = 0.25;
	/** A piglin's punch (piglin 5, brute 7); it holds nothing. */
	public static final double ATTACK_DAMAGE = 5.0;
	/** The zombified boss's fists (zombified piglin with its golden sword 8, brute with its golden axe 13). */
	public static final double ZOMBIFIED_ATTACK_DAMAGE = 10.0;
	/** The slap's knockback (vanilla attack knockback attribute; a piglin has none). */
	public static final double ATTACK_KNOCKBACK = 1.2;
	/** Piglin and brute: 0. */
	public static final double KNOCKBACK_RESISTANCE = 0.3;
	/** Paths this long (blocks) reach from the throne down to the portal room. */
	public static final double FOLLOW_RANGE = 48.0;
	public static final int XP = 20;

	// --- seated --------------------------------------------------------------------------------------

	/** Its head follows a player this close (blocks) while it sits. */
	public static final double LOOK_RANGE = 16.0;
	/** Average ticks between shouts (vanilla mobs: 80). */
	public static final int SHOUT_INTERVAL = 160;
	/** Voice pitch against a piglin's. */
	public static final float VOICE_PITCH = 0.75F;
	/** Getting up: it steps this far forward off the seat (blocks), the first that is clear. */
	public static final double[] STAND_STEPS = { 2.0, 1.95, 2.1 };
	/** How often (ticks) it checks whether its outpost's roster still lives... */
	public static final int ROSTER_CHECK = 10;
	/** ...and how long (ticks) no member may be loaded and alive before the roster counts as gone. */
	public static final int ROSTER_GONE_TICKS = 100;
	/** Standing up (hit, or his roster gone): the beat in which he grunts and looks before acting (ticks). */
	public static final int STAND_BEAT = 10;

	// --- hit on his throne ---------------------------------------------------------------------------

	/** He fights whoever hit him at most this long (ticks)... */
	public static final int FIGHT_TICKS = 200;
	/** ...at this speed, and lets go of one out of sight this long (vanilla TargetGoal 60). */
	public static final double FIGHT_SPEED = 1.0;
	public static final int FIGHT_UNSEEN = 60;
	/** Walking back to his throne: at most this long (ticks), at this speed... */
	public static final int RETURN_TICKS = 400;
	public static final double RETURN_SPEED = 1.0;
	/** ...renewing the path this often (ticks); this much closer is progress, and this many renewals in a row without it give up. */
	public static final int RETURN_REPATH = 20;
	public static final double RETURN_PROGRESS = 0.5;
	public static final int RETURN_TRIES = 5;
	/** He sits back down within this of the spot in front of the seat (blocks). */
	public static final double SIT_REACH = 2.0;

	// --- going home, claiming a throne ----------------------------------------------------------------

	/** Fleeing with a throne to go to, he heads home once no survival player has been this near (blocks)... */
	public static final double HOME_QUIET_RANGE = 32.0;
	/** ...for this long (ticks; counted on the roster check). */
	public static final int HOME_QUIET_TICKS = 1200;
	/** On a roster reset a survival player this near (blocks) sees him walk back instead of being sat down at once. */
	public static final double RESET_WALK_RANGE = 32.0;
	/** With no throne he looks for one this often (ticks)... */
	public static final int CLAIM_CHECK = 40;
	/** ...this near (blocks): a free outpost throne's seat, or a cushion square's centre. */
	public static final double CLAIM_RANGE = 16.0;
	/** A cushion this far (blocks) from where it was when he claimed it has been moved: the throne is gone. */
	public static final double CUSHION_MOVED = 0.1;
	/** Of the 4 cells (2 across, 2 high) behind a side of a cushion square, at least this many solid make a backrest. */
	public static final int BACKREST_CELLS = 2;

	// --- seated reactions ----------------------------------------------------------------------------

	/** Urging his guards on: average ticks between angry grunts (his idle shouts: SHOUT_INTERVAL). */
	public static final int URGE_SHOUT_INTERVAL = 40;
	/** Cheering a guard's hit: this long (ticks)... */
	public static final int CHEER_TICKS = 40;
	/** ...and not again for this long after it starts (ticks). */
	public static final int CHEER_COOLDOWN = 100;

	// --- warded --------------------------------------------------------------------------------------

	/** Warded (an avoid target in his brain, or a goal that isn't his moving him): at most this long (ticks) before he heads back. */
	public static final int WARDED_TICKS = 200;

	// --- fleeing -------------------------------------------------------------------------------------

	/** While fleeing, a player (not creative or spectator) this near, seen or not, sets it running. */
	public static final float FLEE_DISTANCE = 16.0F;
	/** Players this near when he starts to flee are told of it (the field guide's page). */
	public static final double FLED_WITNESS_RADIUS = 32.0;
	/** Fleeing: spots this far (blocks) round him in this many directions are scored; only spots at least FLEE_MIN_GAIN farther from the player count, best first, FLEE_PATH_TRIES paths at most. */
	public static final double FLEE_STEP = 12.0;
	public static final int FLEE_DIRECTIONS = 16;
	public static final double FLEE_MIN_GAIN = 2.0;
	public static final int FLEE_PATH_TRIES = 4;
	/** Re-planned when the route has this few nodes left, or the player has closed in by this much (blocks) since the last plan. */
	public static final int FLEE_REPLAN_NODES_LEFT = 3;
	public static final double FLEE_CLOSING = 2.0;
	/** Re-planned this often (ticks) while running, and kept up this long after the last player drops out of range. */
	public static final int FLEE_REPATH_TICKS = 10;
	public static final int FLEE_LINGER_TICKS = 60;
	/** Moved less than this (blocks) between two plans with a route still to go, he's wedged: routes through the next FLEE_STUCK_STEPS steps of that route are skipped for FLEE_STUCK_TICKS. */
	public static final double FLEE_STUCK_MOVE = 0.5;
	public static final int FLEE_STUCK_STEPS = 3;
	public static final int FLEE_STUCK_TICKS = 100;
	/** Fleeing, routes through cells within this (blocks, each way) of his seat are skipped: his throne is a dead end. */
	public static final double FLEE_AVOID_SEAT = 1.6;
	/** Closer than this he sprints (FLEE_SPRINT), else walks fast (FLEE_WALK). */
	public static final double FLEE_SPRINT_DISTANCE = 8.0;
	/** A run target's ground is looked for from this many blocks above him downward. */
	public static final int FLEE_SCAN_UP = 4;
	/** Speed against its own movement speed: walking away, and with a player within 7 blocks. */
	public static final double FLEE_WALK = 1.0;
	public static final double FLEE_SPRINT = 1.2;
	/** Heading for a lit portal. */
	public static final double ESCAPE_SPEED = 1.1;
	/** Heading for the portal, it re-plans its path this often (ticks)... */
	public static final int PORTAL_REPATH_TICKS = 20;
	/** ...and gives up (a frustrated grunt; it just flees) when no path fits it, or it is no closer by this much (blocks)... */
	public static final double PORTAL_PROGRESS = 0.5;
	/** ...for this many ticks... */
	public static final int PORTAL_STALL_TICKS = 80;
	/** ...then tries again after this many ticks. */
	public static final int PORTAL_GIVE_UP_TICKS = 600;
	/** It steps through a portal block this close (blocks, sideways from its hitbox): from the floor in front of the frame. */
	public static final double PORTAL_REACH = 1.0;
	/** Its path to the portal may end this many blocks short (the floor in front of the frame). */
	public static final int PORTAL_PATH_ACCURACY = 1;
	/** Wandering round the outpost when it has nowhere to go. */
	public static final double HIDE_SPEED = 0.8;
	/** It hides within the outpost's radius plus this. */
	public static final int HOME_MARGIN = 4;

	// --- cornered ------------------------------------------------------------------------------------

	/** A player this close (blocks)... */
	public static final double CORNER_RANGE = 2.0;
	/** ...for this many ticks in a row gets slapped... */
	public static final int CORNER_TICKS = 20;
	/** ...after a beat of this many ticks (he stops and turns to them; a grunt before a slap)... */
	public static final int SLAP_BEAT = 8;
	/** ...if they are still within CORNER_RANGE plus this (blocks) when it lands... */
	public static final double SLAP_REACH_SLACK = 1.0;
	/** ...and not again for this many ticks. The first cornering is a bribe instead (one barter roll), once per boss. */
	public static final int SLAP_COOLDOWN = 40;
	/** The bribe's nervous squeal, pitch against his voice. */
	public static final float BRIBE_SQUEAL_PITCH = 1.3F;

	// --- client --------------------------------------------------------------------------------------

	/** The seated and fleeing looks blend in or out by this much a tick (10 ticks). */
	public static final float BLEND_STEP = 0.1F;

	/** Fleeing, the drop he'll plan a path over (vanilla mobs: about 3): high enough that cliffs don't stop him. */
	public static final int FLEE_MAX_FALL = 64;

	// --- zombified -----------------------------------------------------------------------------------

	/** Nausea on the new zombified boss (vanilla's piglin conversion: 200). */
	public static final int CONVERTED_NAUSEA_TICKS = 200;
	/** Out of His Element goes to players this close when a boss zombifies. */
	public static final double ZOMBIFY_WITNESS_RADIUS = 32.0;
}
