// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.totems;

import java.util.Map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/** Totem numbers. */
public final class TotemsTuning {
	/** Held: dropped items within this many blocks fly to the holder. */
	public static final double GATHER_RADIUS = 8.0;
	/** Held: how fast pulled items fly. */
	public static final double GATHER_SPEED = 0.3;
	/** Held: at most this many items are pulled per tick. */
	public static final int GATHER_MAX_ITEMS_PER_TICK = 64;
	/** Beacon ring: radius and height above the beacon's base. */
	public static final double RING_RADIUS = 1.25;
	public static final double RING_HEIGHT = 1.05;
	/** Gathering statue ring: radius (over the blocks beside the statue) and height above the statue's base. */
	public static final double STATUE_RING_RADIUS = 1.0;
	public static final double STATUE_RING_HEIGHT = 1.1;
	/** Ticks per turn of the ring. */
	public static final int RING_PERIOD_TICKS = 100;
	/** Ring join speed and size limit. */
	public static final double RING_FLY_SPEED = 0.4;
	public static final int RING_MAX_MEMBERS = 48;
	/** Ticks between ring collection checks. */
	public static final int RING_COLLECT_TICKS = 10;
	/** XP release distance to a player. */
	public static final double RING_XP_RELEASE_DISTANCE = 2.5;
	/** Held: blocks within this many blocks of the holder are not broken by explosions. */
	public static final double FORTIFY_RADIUS = 8.0;
	/** Held: the box whose crops and saplings grow faster. */
	public static final int GROWTH_RADIUS = 8;
	/** Held: extra random ticks, as a multiple of vanilla's rate. */
	public static final int GROWTH_HELD_EXTRA = 2;
	/** Beacon: extra random ticks per pyramid layer. */
	public static final int GROWTH_BEACON_EXTRA_PER_LAYER = 1;
	/** Upper bound on extra random-tick samples per area per tick. */
	public static final int GROWTH_MAX_SAMPLES_PER_TICK = 2048;
	/** Growth planting: check interval, chance, reach. */
	public static final int PLANT_CHECK_TICKS = 40;
	public static final float PLANT_CHANCE = 0.35F;
	public static final int PLANT_REACH = 3;
	/** How often a held Totem of Seeking asks for its target. */
	public static final int SEEK_UPDATE_TICKS = 20;
	/** Targets are picked at least this far and at most this far from where the last one was found (horizontal blocks). */
	public static final int SEEK_MIN_DISTANCE = 128;
	public static final int SEEK_REACH = 2000;
	/** Recorded finds kept per totem; a search skips these spots (a structure's within this many blocks, a biome's within that many). */
	public static final int SEEK_MEMORY = 32;
	public static final int SEEK_SKIP_STRUCTURE = 64;
	public static final int SEEK_SKIP_BIOME = 384;
	/** Biome search sample spacing, across and up. */
	public static final int SEEK_BIOME_STEP = 64;
	public static final int SEEK_BIOME_STEP_Y = 64;
	/** Biome search: a hit is checked down its column from the ground at this spacing (never counted in the air). */
	public static final int SEEK_BIOME_STEP_GROUND = 16;
	/** Arrival: within this many blocks of a structure's spot, or inside one of its pieces within the next; in a biome within the last of its spot (or within the first of it with the biome anywhere in that column). */
	public static final int SEEK_ARRIVE = 24;
	public static final int SEEK_ARRIVE_INSIDE = 160;
	public static final int SEEK_ARRIVE_BIOME = 48;
	/** Search time per server tick, all searches together. */
	public static final long SEEK_BUDGET_NANOS = 2_000_000L;
	/** Cached results kept. */
	public static final int SEEK_CACHE_SIZE = 512;
	/** Used: teleports to the block aimed at within this many blocks of the eyes. */
	public static final double END_RANGE = 32.0;
	/** Used: the cooldown after a teleport, shown with the item cooldown sweep. */
	public static final int END_COOLDOWN_TICKS = 80;
	/** Held in water: damage per hit, as an enderman's. */
	public static final float END_WATER_DAMAGE = 1.0F;
	/** Held in water: random teleport reach and tries, as an enderman's. */
	public static final int END_WATER_TELEPORT_RADIUS = 32;
	public static final int END_WATER_TELEPORT_TRIES = 64;
	/** Pasture: range of a herder who can lead livestock out. */
	public static final double HERD_LEAD_OUT_RANGE = 10.0;
	/** Statue area radius, every statue type but Herding. */
	public static final int STATUE_RADIUS = 5;
	/** Herding statue: its pasture reaches this far across and this far up and down. */
	public static final int HERDING_STATUE_RADIUS = 12;
	public static final int HERDING_STATUE_HEIGHT = 6;
	/** Herding whistle: the bound mount answers within this many blocks across (and up or down); within the walk range it walks, farther it jumps behind the player first. */
	public static final double WHISTLE_RANGE = 128.0;
	public static final double WHISTLE_RANGE_Y = 64.0;
	public static final double WHISTLE_WALK_RANGE = 24.0;
	/** Herding whistle: cooldown after the mount answered, and after a whistle nothing answered. */
	public static final int WHISTLE_COOLDOWN_TICKS = 80;
	public static final int WHISTLE_MISS_COOLDOWN_TICKS = 20;
	/** Herding whistle: the tune (flute notes, 0-24, and the tick each plays on) and the tick the mount answers. */
	public static final int[] WHISTLE_NOTES = {18, 25, 20};
	public static final int[] WHISTLE_NOTE_TICKS = {0, 3, 8};
	public static final int WHISTLE_ARRIVE_TICK = 14;
	/** Herding whistle: the one low note played when nothing will come. */
	public static final int WHISTLE_FAIL_NOTE = 6;
	/** Herding whistle: a jumping mount lands this far behind the player (blocks, in order tried), within this angle of straight behind. */
	public static final int[] WHISTLE_DISTANCES = {10, 8, 12, 6, 4};
	public static final int WHISTLE_MAX_ANGLE = 75;
	/** Whistled mount: the heed beat, the coming limit, and arrival (blocks from the player, past half its width). */
	public static final int WHISTLE_HEED_TICKS = 10;
	public static final int WHISTLE_COME_TICKS = 300;
	public static final double WHISTLE_ARRIVE = 2.5;
	/** Whistled mount: speed modifiers (a horse strolls at 0.7, is tempted at 1.25, panics at 1.2), trotting within this many blocks. */
	public static final double WHISTLE_RUN_SPEED = 1.6;
	public static final double WHISTLE_TROT_SPEED = 1.0;
	public static final double WHISTLE_TROT_WITHIN = 8.0;
	/** Whistled brain mounts (camels, nautiluses): walk target speed per goal speed (a camel strolls at 2.0, is tempted at 2.5). */
	public static final float WHISTLE_BRAIN_SPEED_SCALE = 2.0F;
	/** Whistled mount: path tries, pause between them, re-path interval to a moving player, and a brain mount's can't-reach wait. */
	public static final int WHISTLE_TRIES = 3;
	public static final int WHISTLE_RETRY_PAUSE = 10;
	public static final int WHISTLE_REPATH_TICKS = 20;
	public static final int WHISTLE_STALL_TICKS = 40;
	/** Whistled swimmer (a nautilus) with its player out of the water: it meets them at the nearest water within this many blocks (Manhattan; and this far up or down), arriving within this many blocks of it. */
	public static final int WHISTLE_SHORE_RANGE = 10;
	public static final int WHISTLE_SHORE_RANGE_Y = 4;
	public static final double WHISTLE_SHORE_ARRIVE = 2.0;
	/** Whistled mount's hold goal priority: above every mount goal (FloatGoal 0 holds only JUMP), below a ward's -1. */
	public static final int WHISTLE_GOAL_PRIORITY = 0;
	/** Clear Skies in a beacon: chance per pyramid layer, each 4-second pulse, to end a storm (10 minutes on average per layer, shared). */
	public static final float CLEAR_SKIES_BEACON_CHANCE = 1.0F / 150.0F;
	/** Statue pulse interval. */
	public static final int STATUE_PULSE_TICKS = 20;
	/** Growth statue extra random ticks. */
	public static final int GROWTH_STATUE_EXTRA = 1;
	/** A beacon's Fortification or Growth area lasts this long after its last pulse. */
	public static final int AREA_LIFETIME_TICKS = 100;
	/** Trial chamber vaults: each of the seven everyday totems (not Warding or North Wind, which have their own odds; not Beginning or End). */
	public static final float TRIAL_CHANCE = 0.007F;
	public static final float TRIAL_CHANCE_OMINOUS = 0.014F;
	/** Evokers: a Totem of Keeping beside their Totem of Undying. */
	public static final float EVOKER_KEEPING = 0.25F;
	public static final ResourceKey<LootTable> EVOKER = ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
			net.minecraft.resources.Identifier.withDefaultNamespace("entities/evoker"));
	/** Totem of Herding loot. */
	public static final Map<ResourceKey<LootTable>, Float> HERDING_LOOT = Map.of(
			BuiltInLootTables.VILLAGE_SHEPHERD, 0.12F,
			BuiltInLootTables.VILLAGE_BUTCHER, 0.08F,
			BuiltInLootTables.VILLAGE_TANNERY, 0.08F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of Clear Skies loot. */
	public static final Map<ResourceKey<LootTable>, Float> CLEAR_SKIES_LOOT = Map.of(
			BuiltInLootTables.IGLOO_CHEST, 0.12F,
			BuiltInLootTables.VILLAGE_DESERT_HOUSE, 0.06F,
			BuiltInLootTables.SHIPWRECK_SUPPLY, 0.05F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of the North Wind loot: trial chamber vaults (normal and ominous). */
	public static final Map<ResourceKey<LootTable>, Float> NORTH_WIND_LOOT = Map.of(
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, 0.12F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, 0.24F);
	/** Totem of Keeping: rare and deep, and evokers (renewable through raids, as Undying is). */
	public static final Map<ResourceKey<LootTable>, Float> KEEPING_LOOT = Map.of(
			BuiltInLootTables.ANCIENT_CITY, 0.06F,
			BuiltInLootTables.END_CITY_TREASURE, 0.08F,
			BuiltInLootTables.STRONGHOLD_LIBRARY, 0.10F,
			BuiltInLootTables.WOODLAND_MANSION, 0.08F,
			EVOKER, EVOKER_KEEPING,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of Gathering: the collectors' haunts. */
	public static final Map<ResourceKey<LootTable>, Float> GATHERING_LOOT = Map.of(
			BuiltInLootTables.ABANDONED_MINESHAFT, 0.04F,
			BuiltInLootTables.SIMPLE_DUNGEON, 0.08F,
			BuiltInLootTables.PILLAGER_OUTPOST, 0.12F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of Fortification: places built against blasts. */
	public static final Map<ResourceKey<LootTable>, Float> FORTIFICATION_LOOT = Map.of(
			BuiltInLootTables.DESERT_PYRAMID, 0.15F,
			BuiltInLootTables.BASTION_OTHER, 0.08F,
			BuiltInLootTables.STRONGHOLD_CROSSING, 0.08F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of Growth: overgrown places and ships' stores of seed. */
	public static final Map<ResourceKey<LootTable>, Float> GROWTH_LOOT = Map.of(
			BuiltInLootTables.JUNGLE_TEMPLE, 0.20F,
			BuiltInLootTables.SHIPWRECK_SUPPLY, 0.06F,
			BuiltInLootTables.IGLOO_CHEST, 0.15F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of Seeking: the map-makers' chests. */
	public static final Map<ResourceKey<LootTable>, Float> SEEKING_LOOT = Map.of(
			BuiltInLootTables.SHIPWRECK_MAP, 0.12F,
			BuiltInLootTables.BURIED_TREASURE, 0.10F,
			BuiltInLootTables.UNDERWATER_RUIN_BIG, 0.08F,
			BuiltInLootTables.VILLAGE_CARTOGRAPHER, 0.10F,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD, TRIAL_CHANCE,
			BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, TRIAL_CHANCE_OMINOUS);
	/** Totem of the End loot. */
	public static final Map<ResourceKey<LootTable>, Float> END_LOOT = Map.of(
			BuiltInLootTables.END_CITY_TREASURE, 0.05F);

	/** Grave Talisman in Bubba's Reworked Mobs' crypts. */
	public static final Map<ResourceKey<LootTable>, Float> TALISMAN_LOOT = Map.of(
			ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
					net.minecraft.resources.Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "chests/crypt_family")), 0.15F,
			ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
					net.minecraft.resources.Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "chests/crypt_noble")), 0.25F);

	// --- Grave Talisman ---
	/** How far the talisman senses undead (blocks, straight-line distance from the holder's eyes). */
	public static final double TALISMAN_RANGE = 40.0;
	/** Closest undead within this distance: brightest; within the next: bright; else faint. */
	public static final double TALISMAN_BRIGHTEST_WITHIN = 12.0;
	public static final double TALISMAN_BRIGHT_WITHIN = 24.0;
	/** The client searches this often (ticks). */
	public static final int TALISMAN_SEARCH_INTERVAL_TICKS = 5;

	// --- Totem of the Beginning pulse --------------------------------------------------------------------
	/** Pulse: ground within this many blocks (a cylinder, as far up and down). */
	public static final int BEGINNING_PULSE_RADIUS = 8;
	/** Pulse: the ripple spreads one block every this many ticks (8 blocks in about 3 s). */
	public static final int BEGINNING_PULSE_TICKS_PER_BLOCK = 7;
	/** Pulse: cooldown after a use, shown with the item cooldown sweep. */
	public static final int BEGINNING_PULSE_COOLDOWN_TICKS = 1200;
	/** Pulse: chance each eligible block goes back. */
	public static final float BEGINNING_PULSE_CHANCE = 0.12F;
	/** Pulse: chance a mined-out ore spot gets its ore back (a tenth of terrain's). */
	public static final float BEGINNING_PULSE_ORE_CHANCE = 0.012F;
	/** Beacon and statue: a Beginning area pulses once every this many ticks (60 s, the held totem's cooldown). */
	public static final int BEGINNING_AREA_PULSE_TICKS = 1200;
	/** Beacon and statue: the area pulse spreads one block every this many ticks. */
	public static final int BEGINNING_AREA_TICKS_PER_BLOCK = 2;

	// --- Totem of the North Wind ------------------------------------------------------------------------
	/** Used while gliding: the cooldown after a gust, shown with the item cooldown sweep. */
	public static final int NORTH_WIND_COOLDOWN_TICKS = 100;
	/** Beacon and statue areas: a glider's cooldown between gusts (the same cooldown group as the item). */
	public static final int NORTH_WIND_AREA_COOLDOWN_TICKS = 100;
	/** A gust's flight duration, as a firework rocket's (1 = a plain crafted rocket with one gunpowder). */
	public static final int NORTH_WIND_FLIGHT = 1;

	private TotemsTuning() {
	}
}
