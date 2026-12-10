// dte:B15
package io.github.bubba8587.bubbas_wanderings;

/** Every number the owner tunes by playing (specs/wanderings/numbers.md). */
public final class WanderingsTuning {
	/** Surface sites: one try per square of this many chunks a side (vanilla's random spread). */
	public static final int SURFACE_SPACING = 20;
	/** Chunks kept between two neighbouring squares' tries: surface sites are never closer than about 11 chunks. */
	public static final int SURFACE_SEPARATION = 10;
	public static final int SURFACE_SALT = 20261210;
	/** Water sites (lily pad dive, stepping stones): their own grid, one try per square of this many chunks a side; on water, so they never meet land sites. */
	public static final int WATER_SPACING = 14;
	/** Chunks kept between two neighbouring squares' water tries: about 8 chunks apart at least. */
	public static final int WATER_SEPARATION = 7;
	public static final int WATER_SALT = 20261212;
	/** Cave sites: one try per square of this many chunks a side. */
	public static final int CAVE_SPACING = 17;
	/** Chunks kept between two neighbouring squares' cave tries: about 9 chunks apart at least. */
	public static final int CAVE_SEPARATION = 8;
	public static final int CAVE_SALT = 20261211;
	/** A cave site within this many blocks under the surface (a cave mouth) is kept as far from surface sites and structures as they are. */
	public static final int CAVE_SURFACE_DEPTH = 12;
	/** No two different Wander structures' pieces within this many blocks of each other (the earlier-ranked kind is built). */
	public static final int LANDMARK_SPACING = 64;
	/** No surface or water site's chunk within this many blocks of a Wander structure's pieces. */
	public static final int SITE_LANDMARK_MARGIN = 48;
	/** How far, in chunks, a Wander structure's pieces reach from its start chunk (look-through arches and glide courses, 7). */
	public static final int LANDMARK_PIECE_REACH = 8;
	/** Structure plans: blocks of error allowed for vanilla's surface estimate when screening, and exact climb steps to a summit's top. */
	public static final int ROUGH_SLACK = 8;
	public static final int SUMMIT_EXACT_STEPS = 6;
	/** No small site within this many blocks of another structure's pieces (any village in its chunk refuses it outright). */
	public static final int STRUCTURE_MARGIN = 8;
	/** No small site within this many blocks horizontally of an Enderman Cairn site candidate (Reworked Mobs). */
	public static final int CAIRN_MARGIN = 48;
	/** Columns a chunk tries for its site's kind before falling back to the next kind. */
	public static final int COLUMN_TRIES = 20;

	/** Surface kind weights (total 30 with the later kinds below): weighted by geometric difficulty so strict footprints try first and easy 1x1/1x3 sites act as fallback. */
	public static final int SURFACE_LONE_WEIGHT = 1;
	public static final int SURFACE_DIG_WEIGHT = 2;
	public static final int SURFACE_CAMPFIRE_WEIGHT = 3;
	public static final int SURFACE_MUSHROOM_RING_WEIGHT = 4;
	public static final int SURFACE_FLOWER_RING_WEIGHT = 4;
	public static final int SURFACE_STANDING_STONES_WEIGHT = 4;
	public static final int SURFACE_TRILITHON_WEIGHT = 2;
	public static final int SURFACE_TWIN_BOULDERS_WEIGHT = 3;
	/** Cave kind weights (total 23 with the later kinds below). */
	public static final int CAVE_LONE_WEIGHT = 4;
	public static final int CAVE_DIG_WEIGHT = 4;
	public static final int CAVE_CAMPFIRE_WEIGHT = 2;
	public static final int CAVE_MUSHROOM_RING_WEIGHT = 3;

	/** Hilltop: no ground this far out (8 compass points) is higher. */
	public static final int HILL_RADIUS = 5;
	/** Hilltop: the lowest of those points is at least this far below. */
	public static final int HILL_MIN_RISE = 2;
	/** Ledge: a neighbouring column drops at least this far. */
	public static final int LEDGE_DROP = 3;
	/** Dig pattern: the X's arm length (2 = a 5 by 5 X of 9 blocks). */
	public static final int DIG_ARM = 2;
	/** Caves: floors searched from this far under the surface down to the bottom of the world. */
	public static final int CAVE_MIN_DEPTH = 3;
	/** Cave mouth: open sky within this many blocks, at the floor's height. */
	public static final int MOUTH_REACH = 5;

	/** Fairy rings: the ring's radius (2 = 12 mushrooms or flowers around a 3 by 3 middle). */
	public static final int FAIRY_RING_RADIUS = 2;
	/** Surface fairy rings, standing stones and fallen stones: how far each one's ground may sit above or below the middle's (cave rings and boulders stand on flat ground). */
	public static final int GROUND_STEP = 1;
	/** Standing stones: the ring's radius (8 pillars) and the pillars' height range. */
	public static final int STONE_RING_RADIUS = 3;
	public static final int STONE_MIN_HEIGHT = 2;
	public static final int STONE_MAX_HEIGHT = 3;
	/** Trilithon: the pillars' height (3 leaves a doorway 2 high under a lintel between their tops). */
	public static final int TRILITHON_HEIGHT = 3;
	/** Trilithon: chance its fallen lintel is three slabs rather than three blocks. */
	public static final float TRILITHON_SLAB_CHANCE = 0.5F;

	/** The solve tune: note block notes (0 to 24, 12 = middle pitch) played as chimes, the last doubled by a bell. */
	public static final int[] SOLVE_TUNE = {12, 16, 19, 24};
	/** Ticks between the tune's notes. */
	public static final int SOLVE_NOTE_TICKS = 3;
	/** The tune's volume (1 = a note block's; heard about 16 blocks out at full volume). */
	public static final float SOLVE_VOLUME = 1.0F;
	/** The solve burst: green sparkles, then end rod and wax sparkles and the end rods' drift speed. */
	public static final int SOLVE_PARTICLES = 24;
	public static final int SOLVE_SPARKLES = 8;
	public static final double SOLVE_SPARKLE_SPEED = 0.05;
	/** Players within this many blocks of a solved site get its advancement credit. */
	public static final double SOLVE_CREDIT_RANGE = 16.0;

	/** Wandering trader spawn pool (out of 10): the vanilla Wandering Trader, then the Explorer, Apothecary and Drover. */
	public static final int POOL_TRADER_WEIGHT = 4;
	public static final int POOL_EXPLORER_WEIGHT = 2;
	public static final int POOL_APOTHECARY_WEIGHT = 2;
	public static final int POOL_DROVER_WEIGHT = 2;

	/** Wanderite trades each trader shows per visit, drawn without repeats from its rows. */
	public static final int WANDERITE_TRADES_PER_VISIT = 3;
	/** Wanderite prices. */
	public static final int PRICE_MUSIC_DISC = 4;
	public static final int PRICE_TRIM = 4;
	public static final int PRICE_SILENCE_TRIM = 6;
	public static final int PRICE_LUCK_POTION = 2;
	public static final int PRICE_ENCHANTED_GOLDEN_APPLE = 6;
	public static final int PRICE_EFFECT_GEM = 3;
	public static final int PRICE_SPECIAL_GEM = 4;
	public static final int PRICE_BLUE_AXOLOTL = 3;
	public static final int PRICE_SCREAMING_HORN = 2;
	public static final int PRICE_SNIFFER_EGG = 2;
	/** Uses per Wanderite trade. */
	public static final int USES_ONE_OF_A_KIND = 1;
	public static final int USES_SNIFFER_EGG = 2;
	public static final int USES_LUCK_POTION = 2;

	/** Water kind weights (out of 2): lily pad dive and surface stepping stones. */
	public static final int WATER_LILY_DIVE_WEIGHT = 1;
	public static final int WATER_STEPPING_STONES_WEIGHT = 1;
	/** Flower pots on a bench, complete the pattern (surface weights; the pattern also in caves), cave stepping stones, rune pattern (caves, with Totems & Artifacts). */
	public static final int SURFACE_FLOWER_POTS_WEIGHT = 1;
	public static final int SURFACE_PATTERN_WEIGHT = 2;
	public static final int CAVE_STEPPING_STONES_WEIGHT = 2;
	public static final int CAVE_PATTERN_WEIGHT = 3;
	public static final int CAVE_RUNE_PATTERN_WEIGHT = 2;

	/** Lily pad dive: the ring's radius (12 spots around 3 by 3 of open water), the middle's least water depth, and the deepest water the ring sits over. */
	public static final int LILY_RING_RADIUS = 2;
	public static final int LILY_MIN_DEPTH = 2;
	public static final int LILY_MAX_DEPTH = 8;
	/** Lily pad dive: chance each ring spot gets its pad, and the fewest pads a ring keeps (of 12). */
	public static final float LILY_PAD_CHANCE = 0.75F;
	public static final int LILY_MIN_PADS = 8;
	/** Lily pad dive: the least fall (blocks, vanilla's fall distance as the player enters the water) that counts as a dive. */
	public static final double LILY_MIN_FALL = 3.0;
	/** Lily pad dive: blocks of drop over the fall, so a player standing on the ground has room to jump in. */
	public static final int LILY_JUMP_MARGIN = 1;
	/** Lily pad dive: natural ground at least this many blocks above the water's surface (the fall plus the margin: 4)... */
	public static final int LILY_DIVE_HEIGHT = (int) Math.ceil(LILY_MIN_FALL) + LILY_JUMP_MARGIN;
	/** ...within this many blocks across of a ring spot: vanilla's sprint-jump reach on flat ground (a 4-block gap). */
	public static final int LILY_JUMP_REACH = 4;

	/** Stepping stones: water crossed (blocks between the banks; 7 gives 3 stones), how deep it may be, and a stone every this many blocks. */
	public static final int STEPPING_MIN_WIDTH = 7;
	public static final int STEPPING_MAX_WIDTH = 14;
	public static final int STEPPING_MAX_DEPTH = 5;
	public static final int STEPPING_SPACING = 2;

	/** Flower pots on a bench: how many pots (the bench's length), least and most. */
	public static final int BENCH_MIN_POTS = 3;
	public static final int BENCH_MAX_POTS = 4;
	/** Flower pots on a bench: chance the odd pot is empty rather than holding a different plant. */
	public static final float BENCH_EMPTY_CHANCE = 0.5F;

	/** Complete the pattern: the square the shape is laid in (5 = 5 by 5: a diamond of 8, or a plus of 9). */
	public static final int PATTERN_SIZE = 5;

	/** Cold campfires in caves: a room this many blocks across each way from the fire at its floor, and this tall over it. */
	public static final int CAVE_ROOM_REACH = 4;
	public static final int CAVE_ROOM_HEIGHT = 4;

	/** Rune pattern: a row of 4 to 6 runes, or a grid of 2 or 3 rows of 3; the pattern repeats every 2 or 3 runes. */
	public static final int RUNE_ROW_MIN = 4;
	public static final int RUNE_ROW_MAX = 6;
	public static final int RUNE_GRID_COLUMNS = 3;
	public static final int RUNE_GRID_MAX_ROWS = 3;
	public static final int RUNE_MIN_PERIOD = 2;
	public static final int RUNE_MAX_PERIOD = 3;
	/** Rune pattern: chance it's a grid rather than a row. */
	public static final float RUNE_GRID_CHANCE = 0.5F;
	/** Rune pattern: ticks the solved runes glow before they vanish, and the end rod puffs each one leaves. */
	public static final int RUNE_GLOW_TICKS = 40;
	public static final int RUNE_VANISH_PARTICLES = 3;


	/** Wishing well: the dry shaft's depth below the ring (water included) and the water at its bottom. */
	public static final int WELL_DEPTH = 10;
	public static final int WELL_WATER_DEPTH = 2;
	/** Wishing well: chance it still has its wooden frame (two posts and a beam). */
	public static final float WELL_FRAME_CHANCE = 0.7F;
	/** Wishing well: how far the footprint's ground may sit above or below the middle's. */
	public static final int WELL_GROUND_STEP = 1;
	/** Wishing well: the Wanderite's throw out of the mouth, sideways and up (blocks per tick). */
	public static final double WELL_SPIT_SIDEWAYS = 0.18;
	public static final double WELL_SPIT_UP = 0.42;
	/** Wishing well: the splash when an offering lands. */
	public static final int WELL_SPLASH_PARTICLES = 16;

	/** Flagpole: the pole's height range, in wall blocks. */
	public static final int FLAGPOLE_MIN_HEIGHT = 3;
	public static final int FLAGPOLE_MAX_HEIGHT = 5;
	/** Flagpole: its summit stands at least this high (sea level is 63). */
	public static final int FLAGPOLE_MIN_Y = 100;
	/** Flagpole: no ground within this many blocks is higher than its summit. */
	public static final int FLAGPOLE_SUMMIT_RADIUS = 24;
	/** Flagpole: the summit search climbs uphill from the start chunk's highest ground, this many blocks a step... */
	public static final int FLAGPOLE_CLIMB_STEP = 4;
	/** ...for at most this many steps (48 blocks, 3 chunks). */
	public static final int FLAGPOLE_CLIMB_STEPS = 12;
	/** Flagpole: chance a summit also gets a look-through down to a pumpkin in the valley. */
	public static final float FLAGPOLE_VIEW_CHANCE = 0.5F;
	/** Flagpole: chance of a resting dead lying near the pole (with Reworked Mobs). */
	public static final float FLAGPOLE_RESTING_DEAD_CHANCE = 0.75F;

	/** Look-through: the arch-to-pumpkin distance range, in blocks (the arch stays within 7 chunks of the pumpkin's chunk). */
	public static final int LOOK_MIN_DISTANCE = 100;
	public static final int LOOK_MAX_DISTANCE = 120;
	/** Look-through from a peak: its shorter range (the structure's pieces stay within 8 chunks of its summit). */
	public static final int PEAK_LOOK_MAX_DISTANCE = 120;
	/** Look-through from a peak: the pumpkin lies at least this far below the summit. */
	public static final int PEAK_LOOK_MIN_DROP = 15;
	/** Look-through from a peak: the frame stands this many blocks out from the pole, the nearest spot whose sightline is clear. */
	public static final int PEAK_FRAME_MIN_OUT = 3;
	public static final int PEAK_FRAME_MAX_OUT = 6;
	/** Look-through: each try takes the highest of this many pumpkin spots in the start chunk. */
	public static final int LOOK_PUMPKIN_SPOTS = 3;
	/** Look-through: arch spots every this many blocks along the heading's distance range; the highest few are tried, highest first. */
	public static final int LOOK_ARCH_STEP = 5;
	public static final int LOOK_ARCH_SPOTS = 2;
	/** Look-through: directions tried per structure attempt before giving up. */
	public static final int LOOK_TRIES = 12;
	/** Look-through: the sightline climbs or falls at most this much per block across. */
	public static final double LOOK_MAX_SLOPE = 0.6;
	/** Look-through: sightline checks every this many blocks, skipping this much at the arch end and the pumpkin end. */
	public static final int LOOK_LINE_STEP = 4;
	public static final int LOOK_LINE_SKIP_NEAR = 5;
	public static final int LOOK_LINE_SKIP_FAR = 4;
	/** Look-through: the sightline passes at least this far above the ground at every check. */
	public static final double LOOK_LINE_CLEARANCE = 1.0;
	/** Look-through: the arch's legs stand on ground within this much of the opening's. */
	public static final int ARCH_GROUND_STEP = 2;
	/** Look-through: the ground this many blocks behind the arch is dry and within a block of the arch's, so a player stands at the opening. */
	public static final int LOOK_BEHIND = 4;
	/** Look-through: the sightline runs at most this many degrees off the way the arch faces, so its sides don't block it. */
	public static final double LOOK_MAX_SKEW = 20.0;
	/** Look-through: chance an arch is the big one (3 wide) rather than the small one (1 wide). */
	public static final float ARCH_BIG_CHANCE = 0.65F;
	/** Look-through solve: the eye within this many blocks of the opening's middle. */
	public static final double LOOK_REACH = 7.0;
	/** Look-through solve: the eye-to-pumpkin line passes within this many blocks of the opening's middle. */
	public static final double LOOK_OPENING_RADIUS = 1.5;
	/** Look-through solve: the spyglass points within this many degrees of the pumpkin. */
	public static final double LOOK_ANGLE = 2.0;

	/** New site weights: offering pedestals, surface rune monoliths, hanging bells (rare above ground). */
	public static final int SURFACE_OFFERING_WEIGHT = 2;
	public static final int SURFACE_MONOLITH_WEIGHT = 1;
	public static final int SURFACE_BELL_WEIGHT = 1;
	public static final int CAVE_OFFERING_WEIGHT = 1;
	public static final int CAVE_BELL_WEIGHT = 2;

	/** Surface rune monoliths: height of each twin pillar and vertical band for runes. */
	public static final int MONOLITH_HEIGHT = 6;
	public static final int MONOLITH_RUNE_MIN_Y = 1;
	public static final int MONOLITH_RUNE_MAX_Y = 4;
	/** How far apart the two pillars stand, centre to centre (within the site's reach of 2 either side of its column). */
	public static final int MONOLITH_MIN_APART = 3;
	public static final int MONOLITH_MAX_APART = 4;

	/** Hanging bells: high-Y surface threshold and player payout search radius. */
	public static final int BELL_SURFACE_MIN_Y = 90;
	public static final double BELL_PLAYER_SEARCH = 32.0;
	/** Hanging bells: tallest cave roof searched, overhang search depth below a high surface, and flat-ground (flower/chair) chance. */
	public static final int BELL_CAVE_MAX_HEIGHT = 32;
	public static final int BELL_OVERHANG_DEPTH = 16;
	public static final float BELL_FLAT_CHANCE = 0.25F;
	/** Hanging bells: the clear 3x3 column depth under a bell, and the most chain links above it. */
	public static final int BELL_CLEAR_DEPTH = 10;
	public static final int BELL_CHAIN_MAX = 3;

	/** Glide-through arch and rare aerial ring course. */
	public static final int GLIDE_MIN_DROP = 8;
	/** Ring weathering: rim blocks crumbled away, chipped to stairs or slabs, and floating rims trailing rubble (up to this many blocks). */
	public static final float GLIDE_RING_CRUMBLE = 0.1F;
	public static final float GLIDE_RING_CHIP = 0.2F;
	public static final float GLIDE_RING_RUBBLE = 0.18F;
	public static final int GLIDE_RING_RUBBLE_MAX = 3;
	/** Share of a badlands ring's full blocks that are banded terracotta (the rest red sandstone). */
	public static final float GLIDE_RING_TERRACOTTA = 0.7F;
	/** Ring dressing: the share of rings bare, lightly and heavily overgrown (the rest heavy). */
	public static final float GLIDE_DRESS_BARE = 0.45F;
	public static final float GLIDE_DRESS_LIGHT = 0.35F;
	public static final double GLIDE_RING_RADIUS = 2.6;
	/** Glide rings: a pass crosses the ring's plane with the body's centre this close to the ring's (the opening's edge, 2.5, less half a player's width); the longest tick move counted (longer: a teleport). */
	public static final double GLIDE_PASS_RADIUS = 2.2;
	public static final double GLIDE_MAX_SWEEP = 8.0;
	/** Aerial courses: launch ground height and the drop ahead of it (within LOOK blocks), and how far behind the start chunk the launch may be. */
	public static final int GLIDE_COURSE_LAUNCH_MIN_Y = 100;
	public static final int GLIDE_COURSE_LAUNCH_DROP = 4;
	/** A launch or cliff ring slides up to GLIDE_LAUNCH_SLIDE blocks forward to stand where the ground over the GLIDE_LAUNCH_RUNWAY blocks behind it rises at most 1 per block. */
	public static final int GLIDE_LAUNCH_RUNWAY = 4;
	public static final int GLIDE_LAUNCH_SLIDE = 8;
	public static final int GLIDE_COURSE_LAUNCH_LOOK = 24;
	public static final int GLIDE_COURSE_LAUNCH_BACK_MIN = 40;
	public static final int GLIDE_COURSE_LAUNCH_BACK_MAX = 104;
	/** Aerial courses: ring count, launch ring included. */
	public static final int GLIDE_COURSE_MIN_RINGS = 6;
	public static final int GLIDE_COURSE_MAX_RINGS = 9;
	/** Maneuver weights: carve, straight, hairpin, vertical climb or drop, dive. */
	public static final int GLIDE_CARVE_WEIGHT = 4;
	public static final int GLIDE_STRAIGHT_WEIGHT = 1;
	public static final int GLIDE_HAIRPIN_WEIGHT = 1;
	public static final int GLIDE_VERTICAL_WEIGHT = 2;
	public static final int GLIDE_DIVE_WEIGHT = 2;
	public static final int GLIDE_CLIMB_WEIGHT = 1;
	/** Carves and straights: distance to the next ring, a carve's turn in degrees, and their height change either way. */
	public static final int GLIDE_LEG_MIN = 40;
	public static final int GLIDE_LEG_MAX = 60;
	public static final int GLIDE_CARVE_TURN_MIN = 30;
	public static final int GLIDE_CARVE_TURN_MAX = 75;
	public static final int GLIDE_LEG_DY = 12;
	/** Hairpins: each of its two rings' turn in degrees and distance. */
	public static final int GLIDE_HAIRPIN_TURN_MIN = 70;
	public static final int GLIDE_HAIRPIN_TURN_MAX = 90;
	public static final int GLIDE_HAIRPIN_LEG = 36;
	/** Verticals: two stacked rings, each this far up or down and this far forward; the middle one lies flat. */
	public static final int GLIDE_VERTICAL_RISE_MIN = 26;
	public static final int GLIDE_VERTICAL_RISE_MAX = 34;
	public static final int GLIDE_VERTICAL_FORWARD = 5;
	/** Dives: drop and distance. */
	public static final int GLIDE_DIVE_DROP_MIN = 17;
	public static final int GLIDE_DIVE_DROP_MAX = 26;
	public static final int GLIDE_DIVE_LEG = 24;
	/** A climb: two rings each this far forward and this much higher (35 to 50 degrees up, so the middle one tilts). */
	public static final int GLIDE_CLIMB_LEG = 24;
	public static final int GLIDE_CLIMB_RISE_MIN = 17;
	public static final int GLIDE_CLIMB_RISE_MAX = 28;
	/** Least distance between any two rings of a course, and the highest a ring may sit. */
	public static final int GLIDE_RING_GAP_MIN = 20;
	public static final int GLIDE_RING_MAX_Y = 300;
	/** Aerial courses: least clearance above the ground across a ring's width, and along the path between rings (rings lift to keep it). */
	public static final int GLIDE_COURSE_CLEARANCE = 6;
	public static final int GLIDE_COURSE_PATH_CLEARANCE = 4;
	public static final int GLIDE_COURSE_SEARCH_CHUNKS = 7;

	private WanderingsTuning() {
	}
}
