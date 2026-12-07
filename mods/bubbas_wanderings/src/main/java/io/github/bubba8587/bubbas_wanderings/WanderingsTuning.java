// dte:B15
package io.github.bubba8587.bubbas_wanderings;

/** Every number the owner tunes by playing (specs/wanderings/README.md, "Numbers"). */
public final class WanderingsTuning {
	/** Chance a chunk tries for a surface site: 1 in 25. */
	public static final float SURFACE_CHUNK_CHANCE = 1F / 25F;
	/** Chance a chunk tries for a cave site: 1 in 25. */
	public static final float CAVE_CHUNK_CHANCE = 1F / 25F;
	/** Columns a chunk tries for its site's kind before falling back to the next kind. */
	public static final int COLUMN_TRIES = 12;

	/**
	 * Surface kind weights (out of 16): lone block, dig pattern, cold campfire, mushroom ring, flower ring, standing stones,
	 * trilithon, twin boulders. A kind that finds no spot falls back to the others.
	 */
	public static final int SURFACE_LONE_WEIGHT = 3;
	public static final int SURFACE_DIG_WEIGHT = 2;
	public static final int SURFACE_CAMPFIRE_WEIGHT = 2;
	public static final int SURFACE_MUSHROOM_RING_WEIGHT = 2;
	public static final int SURFACE_FLOWER_RING_WEIGHT = 2;
	public static final int SURFACE_STANDING_STONES_WEIGHT = 2;
	public static final int SURFACE_TRILITHON_WEIGHT = 1;
	public static final int SURFACE_TWIN_BOULDERS_WEIGHT = 2;
	/** Cave kind weights (out of 13): lone block, dig pattern, cold campfire (cave mouths only), mushroom ring. */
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
	/** Standing stones and fallen stones: how far each one's ground may sit above or below the middle's (rings and boulders stand on flat ground). */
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
	public static final int PRICE_BLUE_AXOLOTL = 3;
	public static final int PRICE_SCREAMING_HORN = 2;
	public static final int PRICE_SNIFFER_EGG = 2;
	/** Uses per Wanderite trade. */
	public static final int USES_ONE_OF_A_KIND = 1;
	public static final int USES_SNIFFER_EGG = 2;
	public static final int USES_LUCK_POTION = 2;

	/** Lily pad dive, stepping stones, flower pots on a bench, complete the pattern (surface weights; the last two also in caves), rune pattern (caves, with Totems & Artifacts). */
	public static final int SURFACE_LILY_DIVE_WEIGHT = 2;
	public static final int SURFACE_STEPPING_STONES_WEIGHT = 2;
	public static final int SURFACE_FLOWER_POTS_WEIGHT = 2;
	public static final int SURFACE_PATTERN_WEIGHT = 2;
	public static final int CAVE_STEPPING_STONES_WEIGHT = 2;
	public static final int CAVE_PATTERN_WEIGHT = 3;
	public static final int CAVE_RUNE_PATTERN_WEIGHT = 2;

	/** Lily pad dive: the ring's radius (12 pads around 3 by 3 of open water), the middle's least water depth. */
	public static final int LILY_RING_RADIUS = 2;
	public static final int LILY_MIN_DEPTH = 2;
	/** Lily pad dive: a bank, cliff or tree top at least this high over the water, within this many blocks of the middle. */
	public static final int LILY_JUMP_HEIGHT = 4;
	public static final int LILY_JUMP_REACH = 7;
	/** Lily pad dive: the least fall (blocks, vanilla's fall distance as the player enters the water) that counts as a dive. */
	public static final double LILY_MIN_FALL = 3.0;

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

	/** Complete the pattern: the pattern's size (4 = 4 by 4), and the chance its odd cell is a hole rather than the wrong block. */
	public static final int PATTERN_SIZE = 4;
	public static final float PATTERN_HOLE_CHANCE = 0.5F;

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

	private WanderingsTuning() {
	}
}
