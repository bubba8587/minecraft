// dte:C8
package io.github.bubba8587.bubbas_world_tweaks;

import io.github.bubba8587.bubbas_world_tweaks.biome.BiomeBands;

/** Every number the owner tunes by playing. */
public final class WorldTweaksTuning {
	private WorldTweaksTuning() {
	}

	/** Seconds a Blaze Puffer sets its eater burning: a vanilla fire block's. */
	public static final float PUFFER_BURN_SECONDS = 8.0F;
	/** Nether chests that can hold a Fire Fishing book and lava fish: the bastion's (where Soul Speed books are), the fortress's, and Reworked Mobs' Nether outpost room. */
	public static final java.util.List<net.minecraft.resources.Identifier> NETHER_CHESTS = java.util.List.of(
			net.minecraft.resources.Identifier.withDefaultNamespace("chests/bastion_treasure"),
			net.minecraft.resources.Identifier.withDefaultNamespace("chests/bastion_other"),
			net.minecraft.resources.Identifier.withDefaultNamespace("chests/bastion_bridge"),
			net.minecraft.resources.Identifier.withDefaultNamespace("chests/bastion_hoglin_stable"),
			net.minecraft.resources.Identifier.withDefaultNamespace("chests/nether_bridge"),
			net.minecraft.resources.Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "chests/nether_outpost_room"));
	/** Chance one of those chests holds lava fish, and the weights of each fish: lava fish common, soul fish rare. */
	public static final float CHEST_FISH_CHANCE = 0.4F;
	public static final int CHEST_MAGMA_COD_WEIGHT = 10;
	public static final int CHEST_EMBER_SALMON_WEIGHT = 6;
	public static final int CHEST_BLAZE_PUFFER_WEIGHT = 2;
	public static final int CHEST_BONEFISH_WEIGHT = 2;
	/** Damage from eating a Bonefish, which feeds nothing (a cactus prick or a sweet berry bush: 1). */
	public static final float BONEFISH_EAT_DAMAGE = 2.0F;
	public static final int CHEST_SOUL_SALMON_WEIGHT = 1;
	public static final int CHEST_GHOST_PUFFER_WEIGHT = 1;
	/** Chance one of those chests holds a Fire Fishing book. */
	public static final float FIRE_FISHING_BOOK_CHANCE = 0.08F;
	public static final net.minecraft.resources.Identifier PIGLIN_BARTERING = net.minecraft.resources.Identifier.withDefaultNamespace("gameplay/piglin_bartering");
	/** Piglin bartering weights for a Fire Fishing book and rod: vanilla's for a Soul Speed book (5) and boots (8), out of 469. */
	public static final int FIRE_FISHING_BARTER_BOOK_WEIGHT = 5;
	public static final int FIRE_FISHING_BARTER_ROD_WEIGHT = 8;
	/** A Soulfire Lava catch's experience, as a multiple of vanilla's 1 to 6 for any catch. */
	public static final int SOULFIRE_LAVA_CATCH_XP_MULTIPLIER = 2;
	/** Experience from eating a Soul Salmon, min to max (a fishing catch gives 1 to 6, a Bottle o' Enchanting 3 to 11). */
	public static final int SOUL_SALMON_XP_MIN = 3;
	public static final int SOUL_SALMON_XP_MAX = 7;
	/** Phasing from eating a Ghost Puffer, with Reworked Mobs (an Eye of the Soul gives 200). */
	public static final int GHOST_PUFFER_PHASING_TICKS = 60;
	/** The in-fire hit on eating a Blaze Puffer: a vanilla fire block's. */
	public static final float PUFFER_FIRE_HIT = 1.0F;

	/** Extra upward speed for a catch thrown out of lava (specs/world-tweaks/lava-fishing.md). */
	public static final double LAVA_CATCH_LIFT = 0.1;

	/** How deep under a lava surface a magma block still makes it bubble. */
	public static final int MAGMA_DEPTH = 4;
	/** Chance per lava display tick that a bubble rises. */
	public static final float BUBBLE_CHANCE = 0.06F;
	/** A bubble swells for this many ticks (plus up to BUBBLE_LIFE_SPREAD more), then pops over POP_TICKS. */
	public static final int BUBBLE_SWELL_TICKS = 50;
	public static final int BUBBLE_LIFE_SPREAD = 30;
	public static final int BUBBLE_POP_TICKS = 6;
	/** The plop. */
	public static final float PLOP_PITCH = 0.5F;
	public static final float PLOP_VOLUME = 0.55F;

	/** Eruption checks: how often, and how far around each player. */
	public static final int GEYSER_CHECK_TICKS = 40;
	public static final int GEYSER_SEARCH_RADIUS = 64;
	/** Every magma block under lava is a vent. Rhythm, in seconds: quiet for QUIET_BASE + up to QUIET_SPREAD (fixed per vent) + QUIET_PER_DEPTH per extra lava block. */
	public static final int VENT_QUIET_BASE = 80;
	public static final int VENT_QUIET_SPREAD = 100;
	public static final int VENT_QUIET_PER_DEPTH = 5;
	public static final long VENT_SALT = 0x6C617661L;
	/** An eruption lasts this long. */
	public static final int GEYSER_DURATION_TICKS = 60;
	/** The column that lifts. */
	public static final double GEYSER_HEIGHT = 14.0;
	public static final double GEYSER_RADIUS = 0.8;
	/** Riding the Thermals: climb this far in one ride, off the ground or out of liquid (past the column's top). */
	public static final double GEYSER_CLIMB_ADVANCEMENT = 15.0;
	/** Advancements for a world event (a generator, a golem's work) go to players this close. */
	public static final double ADVANCEMENT_WITNESS_RADIUS = 16.0;

	/** Lava geysers push up like vanilla's sulfur geysers. */
	public static final double LIFT_PUSH = 0.2;
	public static final double LIFT_MAX_RISE = 0.9;
	/** The speed boost (both geysers). */
	public static final double BOOST_FACTOR = 1.06;
	public static final double BOOST_MAX = 1.4;
	/** How far down a player looks for an erupting sulfur geyser under them. */
	public static final int SULFUR_SEARCH_DEPTH = 16;

	// --- Parasitic (the per-level health and repair caps are in the enchantment's data file) ---
	/** After a bite, the next can't come for this many ticks (plus up to PARASITIC_COOLDOWN_SPREAD more). */
	public static final int PARASITIC_COOLDOWN_TICKS = 600;
	public static final int PARASITIC_COOLDOWN_SPREAD = 1200;
	/** Once the cooldown is over, the chance each second that it bites (about 20 s on average). */
	public static final float PARASITIC_BITE_CHANCE = 0.05F;
	/** A bite takes this share of the level's caps at least (up to all of them), health and repair alike. */
	public static final float PARASITIC_MIN_SHARE = 0.25F;

	// --- All golems ---
	/** Hit: it stops and looks at the attacker this long, then runs (vanilla's panic, at the copper golem's speed) until this long has passed. */
	public static final int GOLEM_STARTLE_BEAT_TICKS = 8;
	public static final int GOLEM_STARTLED_TICKS = 60;
	public static final double GOLEM_PANIC_SPEED = 1.5;

	// --- Amethyst Golem ---
	/** A walk to its jukebox gives up after this long; a jukebox it can't path to this many times is let go and skipped this long. */
	public static final int GOLEM_WALK_TICKS = 400;
	public static final int GOLEM_PATH_TRIES = 4;
	public static final int GOLEM_UNREACHABLE_TICKS = 1200;
	/** Longest recording, in ticks (5 minutes), and the most notes it keeps. */
	public static final int GOLEM_RECORD_CAP_TICKS = 6000;
	public static final int GOLEM_MAX_NOTES = 4096;
	/** Songs start only when the day clock is a multiple of this (1 second). */
	public static final int GOLEM_BEAT_TICKS = 20;
	/** Wind chime: vibrations at or above this vanilla frequency (1-15) chime; how far it feels them (the sculk sensor's 8). */
	public static final int GOLEM_CHIME_FLOOR = 2;
	public static final int GOLEM_CHIME_RADIUS = 8;
	/** How far it looks for a free jukebox, and how often (ticks). */
	public static final int GOLEM_JUKEBOX_RADIUS = 16;
	public static final int GOLEM_JUKEBOX_CHECK_TICKS = 100;
	/** Loudness of its chimes (1 = heard 16 blocks away). */
	public static final float GOLEM_CHIME_VOLUME = 1.0F;

	// --- Scuttler Golem ---
	/** Underground travel time: ticks per block of straight-line distance (about walking pace), and the shortest trip. */
	public static final int SCUTTLER_TICKS_PER_BLOCK = 5;
	public static final int SCUTTLER_MIN_TRIP_TICKS = 40;
	/** How long sinking into and rising out of the ground take. */
	public static final int SCUTTLER_SINK_TICKS = 30;
	public static final int SCUTTLER_SURFACE_TICKS = 30;
	/** The beat it stands still between surfacing, setting down, picking up and sinking. */
	public static final int SCUTTLER_PAUSE_TICKS = 25;
	/** How far from a 2x2 sculk patch (across, and up or down) its barrel stations may sit. */
	public static final int SCUTTLER_STATION_RADIUS = 5;
	/** Ceiling rune height above a barrel's floor spot (min 2 = 1 air block above barrel; max 5 = 4 air blocks). */
	public static final int SCUTTLER_CEILING_MIN = 2;
	public static final int SCUTTLER_CEILING_MAX = 5;
	/** Maximum barrel stations managed per 2x2 sculk patch. */
	public static final int SCUTTLER_MAX_BARRELS = 8;
	/** How long a freshly carved ceiling rune glows to confirm registration (ticks). */
	public static final int SCUTTLER_CARVE_GLOW_TICKS = 40;
	/** Strict 1-to-1 pairing: at most two 2x2 sculk patches may share an address; a third is reassigned after this grace delay (ticks). */
	public static final int SCUTTLER_MAX_PATCHES_PER_ADDRESS = 2;
	public static final int SCUTTLER_CONFLICT_DELAY_TICKS = 25;
	/** How often patch and ceiling rune glows are re-checked against what the network knows (ticks). */
	public static final int SCUTTLER_GLOW_SWEEP_TICKS = 100;
	/** How long it waits with a barrel (at a blocked drop-off, for a patch, to put it back) before bringing it back or setting it down beside itself. */
	public static final int SCUTTLER_RETURN_TICKS = 400;
	public static final int SCUTTLER_PATCH_HEIGHT = 2;
	/** How close to its barrel spot it must stand to lift or set it down. */
	public static final double SCUTTLER_REACH = 2.5;
	/** How often it checks its stations, a blocked drop-off, and an unloaded arrival chunk (ticks). */
	public static final int SCUTTLER_CHECK_TICKS = 10;
	public static final int SCUTTLER_UNLOADED_RECHECK_TICKS = 20;
	/** Underground with no clear patch by its destination this long (loaded ticks), it comes up beside the dead patch. */
	public static final int SCUTTLER_STRANDED_TICKS = 400;
	/** A walk gives up after this long; a patch or station it can't path to this many times is skipped this long. */
	public static final int SCUTTLER_WALK_TICKS = 400;
	public static final int SCUTTLER_WALK_FAILS = 4;
	public static final int SCUTTLER_BAD_PATCH_TICKS = 1200;
	// --- Stoker Golem ---
	/** How far it looks for chests and furnaces (the copper golem's 32 across, 8 up and down). */
	public static final int STOKER_SEARCH_RADIUS = 32;
	public static final int STOKER_SEARCH_HEIGHT = 8;
	/** How close it must be to a chest or furnace to work it (vanilla's transport reach once a path is done). */
	public static final double STOKER_REACH = 1.0;
	/** Most items it carries from a chest to a furnace (the copper golem's 16). */
	public static final int STOKER_CARRY = 16;
	/** Ticks it works at a chest or furnace before the items move. */
	public static final int STOKER_WORK_TICKS = 20;
	/** Ticks between looks for work when there is none; shorter while a furnace near it is burning. */
	public static final int STOKER_IDLE_COOLDOWN = 140;
	public static final int STOKER_BUSY_COOLDOWN = 40;
	/** It glows this long after it last loaded, fuelled or emptied a furnace. */
	public static final int STOKER_LIT_TICKS = 600;
	/** It empties a furnace still cooking once this much output is waiting. */
	public static final int STOKER_OUTPUT_BATCH = 8;
	/**
	 * A place it couldn't path to this many times is skipped this long (vanilla's transport: once, 6000); a trip gives up after
	 * STOKER_TRIP_TICKS; giving up, it stands and looks at the spot STOKER_GIVE_UP_TICKS.
	 */
	public static final int STOKER_PATH_TRIES = 1;
	public static final int STOKER_UNREACHABLE_TICKS = 6000;
	public static final int STOKER_TRIP_TICKS = 600;
	public static final int STOKER_GIVE_UP_TICKS = 15;
	/** How many cooking steps it follows to spot an item that cooks back into itself. */
	public static final int STOKER_CHAIN_DEPTH = 8;
	/** How far it strays from the furnace it last worked (or where it was built). */
	public static final int STOKER_HOME_RADIUS = 6;

	// --- Soulfire Lava ---
	/** Pointed dripstone conversion chance per random tick (~2x vanilla lava dripstone rate). */
	public static final float SOUL_LAVA_DRIP_CHANCE = 0.1171875F;
	/** How hard Soulfire Lava's current pushes entities: vanilla lava's in the Nether (0.007; overworld lava 0.0023, water 0.014). */
	public static final double SOUL_LAVA_FLOW_SCALE = 0.007;
	/** How deep under a Soulfire Lava surface Soul Sand still makes it bubble (same chance and timing as lava over magma). */
	public static final int SOUL_BUBBLE_DEPTH = 4;

	/** Fog colour with the camera in Soulfire Lava (vanilla lava fog 0x991900). */
	public static final int SOUL_LAVA_FOG_RGB = 0x006167;

	// --- Tether Golem (cave diver) ---
	/** Hover distance from the followed player, how far the hover spot may drift before the golem moves, and max range before waiting. */
	public static final double TETHER_FOLLOW_DISTANCE = 2.4;
	public static final double TETHER_FOLLOW_SLACK = 2.6;
	public static final double TETHER_MAX_FOLLOW_RANGE = 48.0;
	/** Base glide speed (blocks/tick) and catch-up speed when the player pulls ahead. */
	public static final double TETHER_GLIDE_SPEED = 0.24;
	public static final double TETHER_CATCHUP_SPEED = 0.36;
	public static final double TETHER_CATCHUP_DISTANCE = 10.0;
	/** Waypoint spacing, backtrack prune radius, corner-straightening reach, and node cap. */
	public static final double TETHER_NODE_SPACING = 2.5;
	public static final double TETHER_PRUNE_RADIUS = 4.0;
	public static final double TETHER_MAX_SEGMENT = 8.0;
	public static final int TETHER_MAX_NODES = 512;
	/** Ticks between guideline particle emissions, view distance, and dot spacing along segments. */
	public static final int TETHER_PARTICLE_INTERVAL = 10;
	public static final double TETHER_PARTICLE_RANGE = 48.0;
	public static final double TETHER_PARTICLE_SPACING = 2.0;
	/** Search radius when sneak-right-clicking to add a Lodestone station. */
	public static final int TETHER_REBIND_RADIUS = 4;
	/** Pause before reeling/shuttling when leashed, and transit glide speed. */
	public static final int TETHER_REEL_PAUSE_TICKS = 60;
	public static final double TETHER_REEL_SPEED = 0.22;
	/** How close to its current Lodestone the golem counts as parked there (leashing then shuttles to the next one). */
	public static final double TETHER_STATION_RADIUS = 5.0;
	/** The length of lead a carried player hangs and swings on (blocks). */
	public static final double TETHER_PLAYER_SLACK = 3.2;
	/** Cargo farther than this makes the golem wait; waiting longer than the tick limit ends the trip. */
	public static final double TETHER_CARGO_WAIT_DISTANCE = 8.5;
	public static final int TETHER_CARGO_WAIT_TICKS = 100;
	/** How far round the golem leashed cargo is looked for (blocks; a lead snaps at 12, a reeling golem's own at 18). */
	public static final double TETHER_CARGO_SEARCH_RADIUS = 20.0;
	/** Reeling: wedged against blocks this long (ticks), it gives the trip up. */
	public static final int TETHER_STUCK_TICKS = 40;
	/** Arrived, it keeps towing a player still in the air for at most this long before the trip ends (ticks; its wait before leaving is 60 too). */
	public static final int TETHER_ARRIVE_HOLD_TICKS = 60;
	/** A trip's rescue limit (ticks): 5 minutes, a 1300-block path at reel speed. */
	public static final int TETHER_REEL_MAX_TICKS = 6000;
	/** Hit while carrying: it stops, cargo still hanging, this long (ticks), then carries on. */
	public static final int TETHER_FLINCH_TICKS = 10;
	/** Giving a trip up: it holds still this long with the low lock sound before it parks (ticks; the Stoker's is 15). */
	public static final int TETHER_GIVE_UP_TICKS = 15;
	/** Beats (ticks): turning to its player when told to follow; turning to the lead's holder as the countdown starts. */
	public static final int TETHER_FOLLOW_BEAT_TICKS = 5;
	public static final int TETHER_COUNTDOWN_BEAT_TICKS = 10;
	/** Startled, after its beat: it backs away from the attacker at this speed (blocks a tick) for this long (ticks). */
	public static final double TETHER_STARTLE_SPEED = 0.2;
	public static final int TETHER_STARTLE_DRIFT_TICKS = 10;
	/** Most it turns in a tick (degrees; vanilla's look control default is 10, a 180 here takes half a second). */
	public static final float TETHER_TURN_DEGREES = 18.0F;
	/** Its hum sounds about this often (ticks; an iron golem has no idle sound, an allay's is 80). */
	public static final int TETHER_AMBIENT_SOUND_TICKS = 160;
	/** Carrying something, its lead creaks this often (ticks). */
	public static final int TETHER_WINCH_SOUND_TICKS = 20;
	/** A rope counts as swung on once its holder is carried by it this fast sideways (blocks a tick; walking is 0.216). */
	public static final double ROPE_SWING_ADVANCEMENT_SPEED = 0.15;
	/** And has been for this many ticks since taking hold, so a grab at a run is not yet a swing. */
	public static final int ROPE_SWING_ADVANCEMENT_TICKS = 15;
	/** Maximum Lodestone stations a single Tether Golem remembers in its cycle. */
	public static final int TETHER_MAX_STATIONS = 4;

	// --- Rope & Swinging Vines ---
	/** Hanging blocks per Rope or Swinging Vine item, and max total length on one anchor. */
	public static final int ROPE_SEGMENT_LENGTH = 8;
	public static final int ROPE_MAX_LENGTH = 64;
	/** Loom conversion outputs: 1 Wool -> 2 Rope, 1 Vine -> 1 Swinging Vine. */
	public static final int ROPE_LOOM_OUTPUT = 2;
	public static final int SWINGING_VINE_LOOM_OUTPUT = 1;
	/** Ticks spent airborne swinging before a break-tagged natural Swinging Vine rolls to snap. */
	public static final int VINE_BREAK_DELAY_TICKS = 18;
	/** Tangential WASD pump acceleration while swinging, and the upward speed a jump off the rope adds to the swing's own (a vanilla jump is 0.42). */
	public static final double ROPE_SWING_PUMP = 0.01;
	public static final double ROPE_RELEASE_LIFT = 0.42;
	/** Let go, a rope sways back to vertical. One sway takes this many ticks times the square root of its length, as a pendulum's does. */
	public static final double ROPE_SWAY_TICKS_PER_ROOT_BLOCK = 8.0;
	/** How many sways it takes to come to rest, and the longest that may take (ticks). */
	public static final double ROPE_SETTLE_SWAYS = 3.5;
	public static final int ROPE_SETTLE_MAX_TICKS = 200;
	/** Turned back into blocks, the drawn rope stays over them this long while the blocks appear (ticks). */
	public static final int ROPE_HANG_OVERLAP_TICKS = 4;
	/** The least sideways offset that sways at all (blocks). */
	public static final double ROPE_SETTLE_MIN_SWAY = 0.75;

	/** Ticks for one sway of a let-go rope of this length. */
	public static double ropeSwayTicks(int length) {
		return ROPE_SWAY_TICKS_PER_ROOT_BLOCK * Math.sqrt(Math.max(1, length));
	}

	/** Ticks a let-go rope of this length takes to come to rest. */
	public static int ropeSettleTicks(int length) {
		return (int) Math.min(ROPE_SETTLE_MAX_TICKS, Math.round(ROPE_SETTLE_SWAYS * ropeSwayTicks(length)));
	}
	/** How far past the rope's length its end slips from the hand (blocks). */
	public static final double ROPE_LET_GO_DISTANCE = 8.0;
	/** A rope can be taken with your hands up to this far past its length, and draws you in to it; from further off it is not taken (blocks). */
	public static final double ROPE_GRAB_REACH = 1.5;
	/** The loose rope below the hands (looks only): speed kept each tick, and its fall each tick (a player's gravity: 0.08). */
	public static final double ROPE_TAIL_DRAG = 0.95;
	public static final double ROPE_TAIL_GRAVITY = 0.08;
	/** After leaping off, a client ignores the rope for this long while the server catches up (ticks). */
	public static final int ROPE_LOCAL_RELEASE_TICKS = 20;
	/** Share of your speed lost grabbing a rope in the air right at its anchor; none at its very end, in proportion between. */
	public static final double ROPE_GRAB_DAMPING = 0.3;
	/** Hanging within this of the grip length counts as the rope carrying you (blocks). */
	public static final double ROPE_TAUT_TOLERANCE = 0.3;
	/** Climbing a held rope, blocks a tick (a ladder: 0.2 up, 0.15 down). */
	public static final double ROPE_CLIMB_UP = 0.12;
	public static final double ROPE_CLIMB_DOWN = 0.5;
	/** Sideways speed kept each tick while hanging on a taut rope (vanilla air keeps 0.91). */
	public static final double ROPE_SWING_DRAG = 0.985;
	/** A push counts as with the swing once you move that way faster than this (blocks a tick). */
	public static final double ROPE_PUMP_MIN_SPEED = 0.03;
	/** Hanging closer to straight down than this (sine of the angle), a push can start a swing from rest. */
	public static final double ROPE_PUMP_START_LEAN = 0.2;
	/** Taken off a push against the swing, cancelling vanilla's air steering (0.02 blocks a tick). */
	public static final double ROPE_AIR_STEER_CANCEL = 0.02;
	/** The shortest grip on a rope: grabbed nearer the anchor than this, you hang this far below it (blocks). */
	public static final double ROPE_MIN_GRIP = 2.0;
	/** The shortest a held rope is ever drawn, however short and high its anchor (blocks). */
	public static final double ROPE_MIN_HELD_LENGTH = 1.0;
	/** How often a rope stopped short by a block checks whether it can drop further (ticks). */
	public static final int ROPE_DROP_CHECK_TICKS = 10;
	/** A span's sag below the straight line at its middle: base, plus per block across, at most max (blocks). */
	public static final float ROPE_SPAN_BASE_SAG = 0.40F;
	public static final float ROPE_SPAN_SAG_PER_BLOCK = 0.15F;
	public static final float ROPE_SPAN_MAX_SAG = 2.6F;
	/** A vine span's leaf curtain hangs this far under the vine at its ends, this much more at its middle (blocks; each strip varies -15% to +10%). */
	public static final float VINE_CURTAIN_END_DEPTH = 0.38F;
	public static final float VINE_CURTAIN_MIDDLE_EXTRA = 0.55F;
	/** A rope counts as carrying its holder for this long after it last went taut in the air (ticks). */
	public static final int ROPE_TAUT_MEMORY_TICKS = 6;

	// --- The Glimmer (yellow light-settling Allay) ---
	/** Ticks between each of the 3 settle brightening stages (5 -> 10 -> 15 light). */
	public static final int GLIMMER_STAGE_TICKS = 15;
	/** Radius around the owner to search for open dark settle spots, and re-follow threshold. */
	public static final int GLIMMER_SEARCH_RADIUS = 6;
	/** Ticks between an owned Glimmer's chirps, at least (vanilla's Allay: 80, a chirp every few seconds). */
	public static final int GLIMMER_AMBIENT_INTERVAL_TICKS = 400;
	/** Its sounds' volume (vanilla mobs: 1.0). */
	public static final float GLIMMER_SOUND_VOLUME = 0.5F;
	/** A wild Glimmer rests on a spot 30 to 60 s, then drifts to another. */
	public static final int WILD_GLIMMER_REST_MIN_TICKS = 600;
	public static final int WILD_GLIMMER_REST_MAX_TICKS = 1200;
	/** How far from its home a drifting wild Glimmer looks (blocks). */
	public static final double WILD_GLIMMER_WANDER_MIN = 3.0;
	public static final double WILD_GLIMMER_WANDER_MAX = 8.0;
	public static final double GLIMMER_REFOLLOW_DISTANCE = 12.0;
	/** No Glimmer picks a spot within this of another Glimmer's (blocks). */
	public static final double GLIMMER_SPOT_SPACING = 4.0;
	/** Within this of a lit Glimmer the place counts as dark for the others: light 15 is gone 15 blocks away. */
	public static final double GLIMMER_LIGHT_REACH = 15.0;
	/** Following: starts moving past this distance from its owner, stops within this, catches up past this (blocks). */
	public static final double GLIMMER_FOLLOW_START = 4.0;
	public static final double GLIMMER_FOLLOW_STOP = 2.0;
	public static final double GLIMMER_CATCHUP_DISTANCE = 8.0;
	/** Flight speed modifiers on the Allay's 0.1 flying speed (vanilla Allay: 1.75 following a player, 2.25 fetching). */
	public static final double GLIMMER_FOLLOW_SPEED = 1.75;
	public static final double GLIMMER_CATCHUP_SPEED = 2.25;
	public static final double GLIMMER_FLIT_SPEED = 1.2;
	public static final double GLIMMER_SETTLE_SPEED = 1.0;
	public static final int GLIMMER_REPATH_TICKS = 10;
	/** Settling: its owner counts as stopped after this long moving under this many blocks a tick, in light at most this. */
	public static final int GLIMMER_OWNER_STILL_TICKS = 40;
	public static final double GLIMMER_OWNER_STILL_SPEED = 0.03;
	public static final int GLIMMER_DARK_LIGHT = 7;
	public static final int GLIMMER_SEARCH_GAP_TICKS = 20;
	/** Searching: how long it flits round its spot before settling, how far out, and how long each hop lasts at least. */
	/** Longest it flies toward a chosen spot before giving it up (ticks). */
	public static final int GLIMMER_APPROACH_MAX_TICKS = 160;
	/** Within this of its spot, in clear sight, it steers straight to it without a path (blocks). */
	public static final double GLIMMER_DIRECT_DISTANCE = 1.5;
	public static final int GLIMMER_FLIT_MIN_TICKS = 50;
	public static final int GLIMMER_FLIT_MAX_TICKS = 80;
	public static final double GLIMMER_FLIT_RADIUS = 1.6;
	public static final int GLIMMER_FLIT_HOP_TICKS = 9;
	/** Settled: how long it looks at the nearest player, how far it notices one, and the wait between looks. */
	public static final int GLIMMER_LOOK_TICKS = 50;
	public static final double GLIMMER_LOOK_RANGE = 10.0;
	public static final int GLIMMER_LOOK_GAP_MIN_TICKS = 80;
	public static final int GLIMMER_LOOK_GAP_MAX_TICKS = 200;

	// --- Deep-sea fortresses ---
	/** Share of shipwreck map chests that hold a deep-sea fortress map. */
	public static final float FORTRESS_SHIPWRECK_MAP_SHARE = 0.25F;

	// --- Biome bands (biome/BiomeBands) ---
	/** Share of jungle land kept (owner: half), of savanna land (owner: a tenth; the most disliked), of ice spikes and frozen ocean land (owner: half). Desert and badlands: vanilla. */
	public static final double JUNGLE_KEEP = 0.5;
	public static final double SAVANNA_KEEP = 0.1;
	public static final double FROZEN_KEEP = 0.5;
	/** The band edges that give those shares (vanilla -0.45, 0.2, -0.1), measured by report biomeBands. */
	public static final float FROZEN_EDGE = -0.58F;
	public static final float WARM_EDGE = 0.34F;
	public static final float WARM_DRY_EDGE = -0.35F;
	public static final BiomeBands.Edges BIOME_EDGES = BiomeBands.edges(FROZEN_EDGE, WARM_EDGE, WARM_DRY_EDGE);

	/** Extra rows of player inventory above vanilla's 3 (9 slots each). */
	public static final int INVENTORY_EXTRA_ROWS = 2;
}
