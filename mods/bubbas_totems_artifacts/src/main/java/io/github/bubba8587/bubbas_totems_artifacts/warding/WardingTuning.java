// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.Map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/** Numbers for Warding (specs/totems-artifacts/warding.md "Warding"). Starting values, owner to tune. One place for all of them. */
public final class WardingTuning {
	// --- the held Totem of Warding ---------------------------------------------------------------
	/** Ticks between pulses while held (10 s). Shown as vanilla's item cooldown sweep on the slot. */
	public static final int PULSE_INTERVAL_TICKS = 200;
	/** Monsters within this many blocks of the holder flee at each pulse. */
	public static final double PULSE_RADIUS = 8.0;
	/** How long they flee (ticks, about 5 s). */
	public static final int FLEE_TICKS = 100;
	/** A fleeing monster keeps running while closer than this to the holder (a cat scares creepers within 6). */
	public static final double FLEE_KEEP_AWAY = 12.0;
	/** Positions tried per pick: fleeing takes the farthest from the holder, leaving a ward the first that gets out. */
	public static final int FLEE_TRIES = 6;
	/** Flee speed (vanilla creeper-from-cat: 1.0 walking, 1.2 when the cat is within 7 blocks). */
	public static final double FLEE_WALK_SPEED = 1.0;
	public static final double FLEE_SPRINT_SPEED = 1.2;
	/** Sleepers within PULSE_RADIUS (Reworked Mobs) lose this many disturbance points at each pulse (the wake threshold is 100). */
	public static final float PULSE_CALM_POINTS = 40.0F;

	// --- wards (a Totem of Warding in a beacon) --------------------------------------------------
	/** Every this many ticks, monsters found inside a ward are sent out of it. */
	public static final int WARD_SWEEP_TICKS = 20;
	/** A monster inside a ward with no way out (an enclosed room) stops trying to leave, and isn't pushed, for this long, then looks again (10 s). */
	public static final int TRAPPED_RECHECK_TICKS = 200;
	/**
	 * A ward lasts this long after its source last refreshed it, so a ward whose beacon was unloaded or broken lapses.
	 * One beacon pulse (80 ticks) plus a second of slack.
	 */
	public static final int WARD_DEFAULT_LIFETIME_TICKS = 100;

	// --- Warding statue links (statues at the right spacing join into walls; a closed loop wards inside) ---
	/** Two Warding statues link when this far apart, measured flat (blocks, inclusive). */
	public static final int LINK_MIN_DISTANCE = 12;
	public static final int LINK_MAX_DISTANCE = 40;
	/** ... and no more than this far apart in height. */
	public static final int LINK_MAX_RISE = 12;
	/** A linked group's walls and inside reach this far below its lowest statue and above its highest. */
	public static final int LINK_DEPTH_BELOW = 24;
	public static final int LINK_HEIGHT_ABOVE = 24;
	/** At most this many statues are followed in one linked group. */
	public static final int LINK_MAX_GROUP = 16;
	/** Right-clicking a Warding statue shows its links and spacing guide this long (6 s), redrawn every LINK_SHOW_EVERY ticks. */
	public static final int LINK_SHOW_TICKS = 120;
	public static final int LINK_SHOW_EVERY = 10;
	/** Particle style of the shown links (WardLinks.Style ordinal). */
	public static final int LINK_STYLE = 0;

	// --- where the Totem of Warding is found (additive pools) ---
	/** Chance per roll of each table to add one Totem of Warding. Chests only. */
	public static final Map<ResourceKey<LootTable>, Float> LOOT = Map.of(
			BuiltInLootTables.WOODLAND_MANSION, 0.20F,
			BuiltInLootTables.ANCIENT_CITY, 0.12F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, 0.03F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, 0.06F,
			// Bubba's Reworked Mobs' noble crypts (specs/graveyards.md), keyed by id.
			ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
					net.minecraft.resources.Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "chests/crypt_noble")), 0.12F);

	/** Outward speed added each tick to a kept-out mob inside a ward (blocks per tick). */
	public static final double BARRIER_NUDGE = 0.06;
	/** How far outside the edge a pushed-back steered vehicle ends up. */
	public static final double BARRIER_EDGE_MARGIN = 0.6;
	/** Pyramid layers at which a Warding beacon's ward also keeps sleepers asleep. */
	public static final int BEACON_SLEEP_LEVELS = 4;

	private WardingTuning() {
	}
}
