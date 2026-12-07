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

	/** Surface kind weights: lone block, dig pattern, cold campfire. */
	public static final int SURFACE_LONE_WEIGHT = 4;
	public static final int SURFACE_DIG_WEIGHT = 3;
	public static final int SURFACE_CAMPFIRE_WEIGHT = 3;
	/** Cave kind weights: lone block, dig pattern, cold campfire (cave mouths only). */
	public static final int CAVE_LONE_WEIGHT = 4;
	public static final int CAVE_DIG_WEIGHT = 4;
	public static final int CAVE_CAMPFIRE_WEIGHT = 2;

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

	/** The solve flourish: sound volume and pitch, sparkle count. */
	public static final float SOLVE_VOLUME = 0.7F;
	public static final float SOLVE_PITCH = 1.5F;
	public static final int SOLVE_PARTICLES = 24;

	private WanderingsTuning() {
	}
}
