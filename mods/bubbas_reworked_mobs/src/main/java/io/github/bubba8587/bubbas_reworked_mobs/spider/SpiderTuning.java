// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.spider;

/**
 * Every spider number the owner tunes by playing (specs/spiders/README.md). Starting values are the builder's; the spec's
 * "Open" list names them.
 */
public final class SpiderTuning {
	private SpiderTuning() {
	}

	// --- cave nests: worldgen -------------------------------------------------------------------------

	/** Chance a chunk tries for a nest at all ("decently common": about one chunk in six). */
	public static final float NEST_CHUNK_CHANCE = 0.17F;
	/** Columns tried per chunk to find the top of a tall room. */
	public static final int NEST_COLUMN_TRIES = 6;
	/** Search band for cave ceilings. */
	public static final int NEST_MIN_Y = -52;
	public static final int NEST_MAX_Y = 56;
	/** "Tall room": at least this much open air straight under the ceiling ("a long drop"). */
	public static final int NEST_MIN_DROP = 10;
	/** The ceiling must be open this far out on all four sides (the top of a room, not a shaft). */
	public static final int NEST_ROOM_HALF_WIDTH = 3;
	/** Cobwebs per nest, and how far they spread from the centre. */
	public static final int NEST_WEBS_MIN = 9;
	public static final int NEST_WEBS_MAX = 15;
	public static final int NEST_RADIUS = 3;
	/** Sleepers a new nest starts with; it only refills back up to that many of its spiders alive, dropped ones included. */
	public static final int NEST_SLEEPERS_MIN = 2;
	public static final int NEST_SLEEPERS_MAX = 3;

	// --- cave nests: the ambush -----------------------------------------------------------------------

	/** The nest looks for players below it every this many ticks. */
	public static final int NEST_SCAN_TICKS = 4;
	/** A player within this horizontal distance of the nest's centre, anywhere below it, sets off a drop. */
	public static final double TRIGGER_RADIUS = 2.5;
	/** Ticks between two drops from the same nest. */
	public static final int DROP_COOLDOWN_TICKS = 40;
	/** Refill: checked every this many ticks, with this chance, only with no player within REFILL_QUIET_RADIUS of the nest or the room below it. */
	public static final int REFILL_CHECK_TICKS = 200;
	public static final float REFILL_CHANCE = 0.04F;
	public static final double REFILL_QUIET_RADIUS = 12.0;
	/** A nest with fewer cobwebs than this left around it is gone (mined out). */
	public static final int NEST_MIN_WEBS_ALIVE = 3;

	/** Drop speed, blocks a tick (straight down, no steering: it has to actually hit). */
	public static final double DROP_SPEED = 0.9;
	/** A miss stops this far above the floor and hangs on its thread this long before the thread snaps. */
	public static final double DANGLE_ABOVE_FLOOR = 1.0;
	public static final int MISS_DANGLE_TICKS = 20;
	/** Damage of the landing bite. */
	public static final float DROP_DAMAGE = 4.0F;

	/** Reel speed up the thread, blocks a tick. */
	public static final double REEL_SPEED = 0.12;

	// --- the nest spider's mind (Phases) ---------------------------------------------------------------

	/** It hangs still this long, hissing, before it lets go of the ceiling (its tell). */
	public static final int DROP_BEAT = 5;
	/** Longest drop (a 100-block fall at DROP_SPEED) and longest reel (a 60-block room at REEL_SPEED). */
	public static final int DROP_TICKS = 120;
	public static final int REEL_TICKS = 600;
	/** If the thread can't snap (the vanilla spider can't be made), it goes back to sleep this long after. */
	public static final int DANGLE_GRACE_TICKS = 40;
	/** Feeding at its cocoon ends after this long at most, and it goes back to sleep. */
	public static final int NEST_FEED_TICKS = 1200;
	/** When its meal gets away, a player this near makes it drop and fight; else it goes back to sleep. */
	public static final double NEST_FIGHT_RANGE = 8.0;

	// --- the grip (adapted from the drowned grab, specs/drowned/README.md "Danger rework") --------------------

	/** Grip starts here, rises each tick while it holds, and lets go at 0. Hits loosen it (DrownedMind.gripPoints). */
	public static final float GRIP_START = 50.0F;
	public static final float GRIP_FULL = 100.0F;
	public static final float GRIP_RISE_PER_TICK = 0.2F;
	/** Grip loosening per hit, times the drowned's points (specs/spiders/cocoons.md "Harder to escape"). */
	public static final float GRIP_HIT_FACTOR = 0.45F;
	/** Its bites while it holds: chance a tick and damage, from a fresh grip to a full one. */
	public static final float BITE_CHANCE_PER_TICK = 0.03F;
	public static final float BITE_CHANCE_PER_TICK_FULL = 0.08F;
	public static final float BITE_DAMAGE = 2.0F;
	public static final float BITE_DAMAGE_FULL = 4.0F;
	/** Push on letting go. */
	public static final double RECOIL_SPEED = 0.3;

	// --- giant spiders (old-growth taiga) --------------------------------------------------------------

	/** Size: vanilla's scale attribute ("not too giant", 1.5-2x). */
	public static final double GIANT_SCALE = 1.75;
	public static final double GIANT_HEALTH = 40.0;
	public static final double GIANT_ATTACK = 5.0;
	public static final double GIANT_SPEED = 0.3;

	public static final double LURE_RADIUS = 10.0;
	/** A player who hurt it in the last this many ticks isn't dropped for livestock. */
	public static final int LURE_IGNORED_AFTER_HURT_TICKS = 100;

	/** Hauling: how far it looks for a tree, perch height on the trunk without an overhang, climb speed. */
	public static final double LARDER_SEARCH = 14.0;
	public static final int LARDER_HEIGHT_MIN = 4;
	public static final int LARDER_HEIGHT_MAX = 7;
	public static final double CLIMB_SPEED = 0.15;
	public static final int HAUL_GIVE_UP_TICKS = 300;

	// --- the giant's mind (Phases) ------------------------------------------------------------------------

	/** The pause a giant takes when it grabs a catch, comes down, turns to fight or heads back: it stops, turns, hisses. */
	public static final int GIANT_BEAT = 10;
	/** Longest climb up to its perch or down off it (a 30-block tree at CLIMB_SPEED, with room to spare). */
	public static final int CLIMB_TICKS = 240;
	/** Its body turns at most this many degrees a tick on its perch and in its pauses (vanilla's head turn is 10). */
	public static final float PERCH_TURN_SPEED = 15.0F;
	/** Walking, its body turns at most this many degrees a tick (vanilla's move control: 90); a big spider doesn't spin on the spot. */
	public static final float GIANT_TURN_SPEED = 30.0F;
	/** A fight near its cocoon lasts at most this long, and ends once its foe has been out of sight this long. */
	public static final int GIANT_FIGHT_TICKS = 200;
	public static final int GIANT_FIGHT_UNSEEN = 60;
	/** Feeding at its cocoon ends after this long at most (the catch is long dead by then). */
	public static final int GIANT_FEED_TICKS = 1200;
	/** Warded off (an avoid target in its brain, or a ward's goal moving it): at most this long before it heads back to its cocoon or roams. */
	public static final int GIANT_WARDED_TICKS = 200;
	/** Warded off its perch, it drops toward the column beside it, away from the trunk, at most this fast sideways (blocks a tick). */
	public static final double WARDED_DROP_SIDEWAYS = 0.15;
	/** Walking to its perch: failed path tries before it gives up, the pause between tries, how long a perch is skipped after. */
	public static final int PERCH_TRIES = 5;
	public static final int PERCH_PAUSE_TICKS = 20;
	public static final int PERCH_SKIP_TICKS = 1200;
	/** Times in a row it may fail to get back up to its cocoon before it gives the cocoon up. */
	public static final int RETURN_GIVE_UPS = 3;

	/** Spinning: every 400-800 ticks while roaming, an orb web between two trunks 3-7 apart. */
	public static final int SPIN_INTERVAL_MIN = 400;
	public static final int SPIN_INTERVAL_MAX = 800;
	public static final int SPIN_SEARCH = 8;
	public static final int SPAN_MIN = 3;
	public static final int SPAN_MAX = 7;
	/** Cap: no spinning when this many spun webs are already within AREA_RADIUS (so a forest isn't buried). */
	public static final int AREA_WEB_CAP = 5;
	public static final int AREA_RADIUS = 12;

	// --- territories ------------------------------------------------------------------------------------

	/** Webs a giant keeps in its territory: its home web and 4 subsidiary webs. */
	public static final int TERRITORY_WEBS = 5;
	/** A new web in a territory has its hub at least this far (sideways) from the territory's other webs. */
	public static final double TERRITORY_WEB_SPACING = 6.0;
	/** Spinning while its territory has fewer than TERRITORY_WEBS webs: every 200-400 ticks. */
	public static final int TERRITORY_SPIN_INTERVAL_MIN = 200;
	public static final int TERRITORY_SPIN_INTERVAL_MAX = 400;
	/** A giant with webs but no territory tries to claim one round its newest web this often. */
	public static final int TERRITORY_CLAIM_RETRY_TICKS = 200;
	/** Territories are checked for a missing giant this often, and released after it's been missing this long. */
	public static final int TERRITORY_CHECK_TICKS = 200;
	public static final int TERRITORY_STALE_TICKS = 6000;
	/** Small spiders in a territory: how often they look for a subsidiary web, and how many settle at one. */
	public static final int SETTLE_CHECK_TICKS = 100;
	public static final int SETTLERS_PER_WEB = 2;
	/** A settled spider's home is its web's hub, this radius (vanilla home restriction). */
	public static final int SETTLE_HOME_RADIUS = 8;
	/** It gives up walking to its web after this long. */
	public static final int SETTLE_WALK_TICKS = 300;
	/** Under its web, the chance it climbs up and rests in it, for how long, and its climb speed. */
	public static final float REST_CHANCE = 0.5F;
	public static final int REST_TICKS_MIN = 300;
	public static final int REST_TICKS_MAX = 700;
	public static final double REST_CLIMB_SPEED = 0.1;
	/** Longest climb up to a web or down from it (a hub 16 up at REST_CLIMB_SPEED, with room to spare). */
	public static final int REST_CLIMB_TICKS = 240;
	/** How far under a web's hub it looks for the ground to stand on. */
	public static final int SETTLE_GROUND_DEPTH = 16;
	/** Walking to its web: failed path tries before it gives up, the pause between tries, how long the web is skipped after. */
	public static final int SETTLE_PATH_TRIES = 3;
	public static final int SETTLE_PATH_PAUSE_TICKS = 20;
	public static final int SETTLE_SKIP_TICKS = 1200;
	/** A giant rests in its web by day: at most this long (a whole day), else until dusk. */
	public static final int GIANT_REST_TICKS = 12000;

	/** Little spiders: summoned when it's hurt, this many, at most this many alive near it, then a cooldown. */
	public static final int SPIDERLINGS_PER_CALL = 2;
	public static final int SPIDERLINGS_CAP = 4;
	public static final int SPIDERLING_COOLDOWN_TICKS = 200;
	/** More players, more spiderlings: per call and cap scale with the players fighting it (hurt it in the last minute, within this range), up to this many. */
	public static final double SPIDERLING_FIGHTER_RANGE = 32.0;
	public static final int SPIDERLING_FIGHTERS_MAX = 3;
	public static final int SPIDERLINGS_CAP_PER_EXTRA_PLAYER = 2;
	public static final double SPIDERLING_SCALE = 0.5;
	public static final double SPIDERLING_HEALTH = 6.0;
	public static final double SPIDERLING_ATTACK = 1.0;

	// --- spun webs ---------------------------

	/** Movement through the strands: exactly a cobweb block's. */
	public static final net.minecraft.world.phys.Vec3 WEB_STUCK = new net.minecraft.world.phys.Vec3(0.25, 0.05F, 0.25);
	public static final net.minecraft.world.phys.Vec3 WEB_STUCK_WEAVING = new net.minecraft.world.phys.Vec3(0.5, 0.25, 0.5);
	/** Hits to bring one down, how torn each hit leaves it, and string from a clean cut with shears. */
	public static final int WEB_HITS_TO_CUT = 3;
	public static final float WEB_TEAR_PER_HIT = 0.25F;
	public static final int WEB_SHEAR_STRING = 2;
	/** How close a crosshair, swing or projectile must pass to a strand to hit it. */
	public static final double WEB_PICK_RADIUS = 0.3;
	/** Ageing: torn up to WEB_AGE_TEAR_MAX over this many ticks (five in-game days). */
	public static final int WEB_AGE_TICKS_TO_TATTERS = 24000 * 5;
	public static final float WEB_AGE_TEAR_MAX = 0.45F;
	/** The tangle. Shortest strand. */
	public static final double WEB_STRAND_MIN = 2.5;
	/** Between trees: rays cast for anchors, how far they reach, strands strung. */
	public static final int TREE_WEB_RAYS = 22;
	public static final double TREE_WEB_REACH = 7.0;
	public static final int TREE_WEB_STRANDS = 14;
	/** Cobweb blocks where its busiest strands meet the trunks (ties the strands to Minecraft's own web). */
	public static final int TREE_WEB_TIE_OFFS = 3;
	/** Round a nest's cobweb core: one tangle reaching the ceiling and upper walls. */
	public static final int NEST_SPUN_WEBS = 1;
	public static final int NEST_WEB_RAYS = 26;
	public static final double NEST_WEB_REACH = 11.0;
	public static final int NEST_WEB_STRANDS = 16;

	// --- cocoons ------------------------------------------------------------------

	/** Silk to cut through, and how much each hit cuts by what it's made with (a fist ~24 hits, a sword ~9). */
	public static final float COCOON_SILK = 300.0F;
	public static final float COCOON_CUT_HAND = 13.0F;
	public static final float COCOON_CUT_OTHER = 18.0F;
	public static final float COCOON_CUT_AXE = 28.0F;
	public static final float COCOON_CUT_SWORD = 35.0F;
	public static final float COCOON_CUT_SHEARS = 40.0F;
	/** Using shears on it from outside (right click). */
	public static final float COCOON_SHEAR_USE = 50.0F;
	/** Poison while wrapped (vanilla Poison never takes the last half heart), refreshed while it hangs. */
	public static final int COCOON_POISON_TICKS = 200;
	/** Cocooned livestock cry out every this many ticks, this loud (a normal mob sound is 1). */
	public static final int COCOON_CRY_MIN = 30;
	public static final int COCOON_CRY_MAX = 70;
	public static final float COCOON_CRY_VOLUME = 2.5F;
	/** After wrapping, the spider backs off and waits this long, then comes back to feed: a bite every so often. */
	public static final int COCOON_WAIT_TICKS = 600;
	/** While it waits it creeps to a new spot this often, up to this far from where it backed off to. */
	public static final int WAIT_PACE_TICKS = 50;
	/** On the perch after cocooning, before it drops down to prowl. */
	public static final int WAIT_PERCH_TICKS = 120;
	/** How far from its cocoon it strolls while it waits (vanilla home radius). */
	public static final int PROWL_RADIUS = 10;
	/** Vanilla stroll interval (mean ticks between strolls). */
	public static final int STROLL_INTERVAL = 60;
	/** Roaming, it strolls to a spot up to this far off (sideways; vanilla LandRandomPos). */
	public static final int ROAM_RANGE = 10;
	/** Up or down for a stroll spot on the ground (vanilla's stroll: 7), and from up a tree or the canopy (so it comes down). */
	public static final int WANDER_VERTICAL = 7;
	public static final int WANDER_DEPTH = 16;
	/** Spots more than this far above it come last (it doesn't ratchet up walls); further above the ground than this, it's up a tree. */
	public static final int WANDER_RISE = 3;
	/** Within this far (sideways) of a stroll spot it has arrived; a spot it can't reach is skipped this long. */
	public static final double WANDER_ARRIVE = 1.5;
	public static final int WANDER_SKIP_TICKS = 600;
	/** With a full territory it wanders round its home web: the web's span, out to this far past it. */
	public static final double WEB_HOME_MARGIN = 3.0;
	/** How far down it looks for the ground under it (past trunks and canopy). */
	public static final int GROUND_SEARCH_DEPTH = 48;
	/** How far a giant notices players and livestock (a vanilla spider: 16). */
	public static final double GIANT_FOLLOW_RANGE = 32.0;
	/** How many of its own webs it remembers, and how far it looks for one to take a catch to. */
	public static final int OWN_WEBS_MAX = 6;
	public static final double OWN_WEB_SEARCH = 24.0;
	public static final double WAIT_PACE_RADIUS = 2.0;
	public static final int COCOON_FEED_BITE_TICKS = 40;
	public static final float COCOON_FEED_BITE_DAMAGE = 3.0F;
	/** Cocoon hangs this far below the spider holding it. */
	public static final double COCOON_DROP_BELOW = 0.15;

	// --- giant spider lairs (specs/spiders/lairs.md) ------------------------------------------------------

	/** Giant trees round the glade, how far out (blocks from the centre, give or take LAIR_TREE_JITTER), and how unevenly spaced (fractions of an even gap). */
	public static final int LAIR_TREES_MIN = 6;
	public static final int LAIR_TREES_MAX = 8;
	public static final double LAIR_TREE_RING = 11.0;
	public static final double LAIR_TREE_JITTER = 2.0;
	public static final double LAIR_TREE_SPACING_JITTER = 0.6;
	/** Ordinary trees scattered round the outside of the ring, and how far out. */
	public static final int LAIR_EXTRA_TREES_MIN = 3;
	public static final int LAIR_EXTRA_TREES_MAX = 6;
	public static final double LAIR_EXTRA_RING_MIN = 14.0;
	public static final double LAIR_EXTRA_RING_MAX = 18.0;
	/** A lair tree's trunk reaches at least this far over the glade floor (vanilla's giant trees: jungle 10-31, spruce and pine 13-30). */
	public static final int LAIR_TREE_MIN_HEIGHT = 22;
	/** How far out from the centre the lair builds (its trees' crowns); worldgen lets a piece write 16-31 out from its chunk. */
	public static final int LAIR_REACH = 22;
	/** The glade's radius; the top of the web dome over its floor. */
	public static final int LAIR_GLADE = 7;
	public static final int LAIR_ROOF = 17;
	/** Cobweb fill out and down from the dome's top middle: this full there, this at the edge, falling off by this power of the distance left. */
	public static final double LAIR_WEB_CORE_FILL = 0.95;
	public static final double LAIR_WEB_EDGE_FILL = 0.08;
	public static final double LAIR_WEB_FALLOFF = 1.6;
	/** The web dome's depth under its top, and how full the layer above the top is, as a share of the top's. */
	public static final int LAIR_WEB_DEPTH = 6;
	public static final double LAIR_WEB_ABOVE_FILL = 0.15;
	/** The most a lair's ground may rise or fall across it. */
	public static final int LAIR_MAX_SLOPE = 5;
	/** Web curtains between neighbouring trees, out at the lair's edge: fill grows from 0.35x low down to 1.35x at the roof; the way in is open below this height. */
	public static final double LAIR_CURTAIN_FILL = 0.22;
	public static final int LAIR_WAY_IN_HEIGHT = 7;
	/** Cobweb chances: per glade floor block (twice this in the middle, none at the edge), round a trunk, a strand hanging from the roof at full fill (and its longest run, in the middle). */
	public static final double LAIR_FLOOR_WEBS = 0.07;
	public static final double LAIR_TRUNK_WEBS = 0.09;
	public static final double LAIR_HANGING_WEBS = 0.16;
	public static final int LAIR_HANGING_RUN = 6;
	/** Spun webs strung when it wakes: one per gap between trees, plus these close round the home web. */
	public static final int LAIR_GLADE_WEBS = 6;
	/** How far out the glade webs hang round the home web. */
	public static final double LAIR_GLADE_WEB_RING = 3.0;
	/** Cocoons hanging in a lair when it wakes. */
	public static final int LAIR_COCOONS = 2;
	/** A player this close (blocks, sideways) wakes the lair: webs strung, giant out. */
	public static final double LAIR_TRIGGER_RANGE = 48.0;
	/** Nobody within this many blocks counts as away (the daily refill check). */
	public static final double LAIR_AWAY_RANGE = 96.0;
	/** Chance a day that a lair with its giant dead and a web standing gets a new giant while everyone is away. */
	public static final float LAIR_RESET_CHANCE = 1.0F / 3.0F;
	/** Ticks between lair checks. */
	public static final int LAIR_CHECK_TICKS = 20;
	/** Advancement reach round the lair's square (blocks). */
	public static final double LAIR_ADVANCEMENT_MARGIN = 8.0;
}
