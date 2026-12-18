// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import net.minecraft.util.RandomSource;

/** Numbers for monster camps (specs/monster-camps/README.md). Builder's starting values, for the owner to playtest. */
public final class CampTuning {
	/**
	 * Camp sizes: clearing radius, single-room roster (Nether outposts and camps saved before the mini dungeons; not
	 * counting the leader), most towers, banners, outcrops, largest single-room half-width, chance of each; then the mini
	 * dungeon's room width step and reach.
	 */
	public enum Size {
		SMALL(6, 3, 1, 1, 1, 2, 0.45F, -2, 16),
		MEDIUM(8, 5, 2, 2, 2, 3, 0.35F, 0, 19),
		LARGE(11, 7, 3, 3, 3, 4, 0.20F, 2, 21);

		public final int radius;
		public final int roster;
		public final int maxTowers;
		public final int banners;
		public final int outcrops;
		public final int maxRoomHalf;
		final float weight;
		/** Added to ROOM_BASE_WIDTH for this size's dungeon rooms. */
		public final int widthStep;
		/** Every dungeon shell block lies within this of the fire on each axis. */
		public final int dungeonReach;

		Size(int radius, int roster, int maxTowers, int banners, int outcrops, int maxRoomHalf, float weight, int widthStep, int dungeonReach) {
			this.radius = radius;
			this.roster = roster;
			this.maxTowers = maxTowers;
			this.maxRoomHalf = maxRoomHalf;
			this.banners = banners;
			this.outcrops = outcrops;
			this.weight = weight;
			this.widthStep = widthStep;
			this.dungeonReach = dungeonReach;
		}

		/** Underground floors planned: small 2, medium 2 or 3, large 3. */
		public int floors(boolean third) {
			return switch (this) {
				case SMALL -> 2;
				case MEDIUM -> third ? 3 : 2;
				case LARGE -> 3;
			};
		}

		public static Size pick(RandomSource random) {
			float r = random.nextFloat();
			for (Size size : values()) {
				if ((r -= size.weight) < 0.0F) {
					return size;
				}
			}
			return LARGE;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The roster appears when a survival player comes within this many blocks of the camp's centre... */
	public static final double TRIGGER_RANGE = 48.0;
	/** ...and a cleared camp may reset only while nobody is within this many blocks. */
	public static final double AWAY_RANGE = 96.0;
	/** Strike the Colors and Peacekeeping go to players within this many blocks of the camp's box. */
	public static final double ADVANCEMENT_MARGIN = 8.0;
	/** Chance a day that a camp with its roster dead and a banner standing resets (about 1 in 3, owner). */
	public static final float RESET_CHANCE = 1.0F / 3.0F;
	/** Chase distance from home before a camp mob walks back. */
	public static final double LEASH_RANGE = 32.0;
	/** Staring at the leash: how long it watches (ticks, drawn per stare; vanilla LookAtPlayerGoal 40-79) and its beat. */
	public static final int STARE_MIN_TICKS = 40;
	public static final int STARE_MAX_TICKS = 80;
	public static final int STARE_BEAT = 10;
	/** Staring: a player this far back inside the leash is chased again (blocks); one unseen this long is let go (ticks). */
	public static final double STARE_COME_BACK = 4.0;
	public static final int STARE_UNSEEN = 20;
	/** Walking home: the beat on letting go (ticks), the longest walk, and the walk's speed. */
	public static final int LET_GO_BEAT = 10;
	public static final int WALK_HOME_TICKS = 1200;
	public static final double WALK_HOME_SPEED = 1.1;
	/** Walking home: its path is renewed this often (ticks); a renewal this much closer to home is progress... */
	public static final int WALK_HOME_REPATH = 20;
	public static final double WALK_HOME_PROGRESS = 1.0;
	/** ...and this many renewals in a row without progress, or without a path, give up (5 s). */
	public static final int WALK_HOME_TRIES = 5;
	/** Given up on home: it stays where it is this long, then tries again (ticks). */
	public static final int STRANDED_TICKS = 600;
	/** Fighting back when hit away from home: the beat (stop, turn, groan) and the longest fight (ticks). */
	public static final int FIGHT_BACK_BEAT = 10;
	public static final int FIGHT_BACK_TICKS = 200;
	/** An attacker out of sight this long is let go (vanilla TargetGoal 60). */
	public static final int FIGHT_BACK_UNSEEN = 60;
	/** Floor guards and the leader chase this far past their floor's walk area (blocks), then let go and walk back. */
	public static final double CHASE_LEASH = 10.0;
	/** After letting go at the leash, a guard won't take up the chase again for this long unless hit within it (ticks). */
	public static final int LET_GO_HOLD_TICKS = 200;
	/** A floor guard hit from beyond its floor looks at the attacker this long (ticks). */
	public static final int GLARE_TICKS = 20;
	/** Players are checked for nearby camps this often (ticks). */
	public static final int CHECK_TICKS = 20;
	/** Camps and outposts are looked for this many chunks round each player. */
	public static final int DISCOVER_CHUNKS = 4;

	/** The leader: this much larger (vanilla scale attribute)... */
	public static final double LEADER_SCALE = 1.25;
	/** ...this many times the health... */
	public static final double LEADER_HEALTH = 2.5;
	/** ...this much more attack damage (melee kinds)... */
	public static final double LEADER_DAMAGE = 3.0;
	/** ...and this knockback resistance. */
	public static final double LEADER_KNOCKBACK_RESISTANCE = 0.5;
	/** Chance the leader drops its weapon, and each piece of armour. */
	public static final float LEADER_WEAPON_DROP = 0.5F;
	public static final float LEADER_ARMOR_DROP = 0.2F;
	/** Chance a roster member holds a stone weapon (melee kinds). */
	public static final float MEMBER_WEAPON = 0.4F;
	/** The cue when a camp's last banner goes: sound volume (heard about 16 blocks per 1.0) and souls rising at its centre in a ring this wide. */
	public static final float CLEARED_VOLUME = 3.0F;
	public static final int CLEARED_SOULS = 30;
	public static final double CLEARED_RING = 2.0;
	/** Haunted camps: the cue when a camp turns haunted (volume, white glints rising at its centre). */
	public static final float HAUNT_VOLUME = 3.0F;
	public static final int HAUNT_GLINTS = 40;
	/** Haunted camps: the chance per check (one second) a camp whispers. */
	public static final float HAUNT_WHISPER_CHANCE = 1.0F / 12.0F;
	public static final float HAUNT_WHISPER_VOLUME = 1.5F;
	/** Haunted members: max health x1.5 (a zombie 20 to 30), +2 attack damage (3 to 5 on Normal), x1.1 speed. Look and toughness only, no new moves. */
	public static final double HAUNTED_HEALTH = 0.5;
	public static final double HAUNTED_DAMAGE = 2.0;
	public static final double HAUNTED_SPEED = 0.1;
	/** Haunted camps: banner spots remembered per camp (the most any camp has is 8, an outpost's tower). */
	public static final int HAUNT_KEY_SPOTS = 16;
	/** Pillager outposts: pillagers on the roster besides the captain, and how many of them keep watch on the tower top. */
	public static final int OUTPOST_ROSTER = 6;
	public static final int OUTPOST_LOOKOUTS = 2;
	/** Pillager outposts: tries at a standable ground spot per pillager before it stands at the tower's foot. */
	static final int OUTPOST_SPOT_TRIES = 24;
	/** Pillager outposts: a watchtower floor counts as the top when a roof is within this many blocks over it. */
	static final int OUTPOST_ROOF_REACH = 6;
	/** Nether outposts: hoglins per pen by size (small, medium, large). */
	static final int[] OUTPOST_HOGLINS = { 1, 2, 3 };
	/** Stables: every large camp has one, a medium camp this often (from its plan seed). */
	public static final float MEDIUM_STABLE_CHANCE = 0.5F;
	/** Mounts per stable: at least one, up to this many. */
	public static final int STABLE_MOUNTS_MAX = 2;
	/** Chance each stable mount is the kind's undead mount; otherwise a captive horse or donkey. */
	public static final float STABLE_UNDEAD = 0.5F;
	/** Of the captive ones, the share that are donkeys. */
	public static final float STABLE_DONKEY = 0.3F;

	/** Entity tag on every camp mob; a second tag {@code CAMP_TAG + ":" + id} says which camp. */
	public static final String CAMP_TAG = "bubbas_reworked_mobs.camp";
	/** Entity tag {@code SHELTER_TAG + ":" + i}: a surface member posted by day to the camp's i-th shelter (a tower or the skull rock). */
	public static final String SHELTER_TAG = CAMP_TAG + ".shelter";
	/** Entity tag {@code FLOOR_TAG + ":" + n}: the member's post, 0 the surface, n the dungeon floor. */
	public static final String FLOOR_TAG = CAMP_TAG + ".floor";
	/** Entity tag on a tower lookout (its home stays its platform). */
	public static final String LOOKOUT_TAG = CAMP_TAG + ".lookout";
	/** Watchtower lookout engagement and firing range (blocks; vanilla pillager crossbow is 8, skeleton bow 15). */
	public static final double LOOKOUT_RANGE = 24.0;

	// --- mini dungeons (specs/monster-camps/dungeons.md "Camps become mini dungeons") ---

	/** Saved camp layout: 1 the single room (camps generated before the mini dungeons), 2 the mini dungeon. */
	public static final int LAYOUT = 2;
	/** Base room inside: wide (across the up doorway), deep (toward it), high (air). */
	public static final int ROOM_BASE_WIDTH = 7;
	public static final int ROOM_BASE_DEPTH = 5;
	public static final int ROOM_BASE_HEIGHT = 3;
	/** Blocks from one floor to the next; one more into the leader's hall. */
	public static final int FLOOR_DEPTH = 7;
	public static final int HALL_EXTRA_DEPTH = 1;
	/** The hall: this much deeper (toward its up doorway) and higher than its base. */
	public static final int HALL_EXTRA_ROOM_DEPTH = 2;
	public static final int HALL_EXTRA_HEIGHT = 1;
	/** Stairs in a tunnel's upper flight. */
	public static final int FLIGHT_A = 4;
	/** Rows of the mid landing where the tunnel turns into the hall (2 elsewhere): one more hides the hall from the last stair above. */
	public static final int HALL_TURN_LANDING = 3;
	/** Medium camps: chance of three floors (else two). */
	public static final float MEDIUM_THIRD_FLOOR_CHANCE = 0.5F;
	/** Ground over a lower room or a mid landing: its shell top at least this far below the lowest ground sample. */
	public static final int DUNGEON_COVER = 3;
	/** A room's floor block at least this far above the world's lowest block. */
	public static final int MIN_FLOOR_ABOVE_BOTTOM = 4;
	/** Lava within this many blocks of a carved cell becomes rock. */
	public static final int LAVA_SEAL = 2;
	/** Caves, ravines and holes round the rooms and tunnels are sealed with a rock shell (false: only fluids, falling ground and spawners). */
	public static final boolean SEAL_CAVES = true;

	/**
	 * Roster posts, leader not counted (it waits in the hall): surface, floor 1, floor 2, floor 3, by size and floors
	 * planned. Guards of a floor that wasn't built go to the deepest floor that was, or to the surface.
	 */
	public static int[] posts(Size size, int floorsPlanned) {
		return switch (size) {
			case SMALL -> new int[] { 2, 2, 1, 0 };
			case MEDIUM -> floorsPlanned >= 3 ? new int[] { 2, 2, 2, 1 } : new int[] { 3, 2, 2, 0 };
			case LARGE -> new int[] { 3, 2, 2, 2 };
		};
	}

	/** Members (leader included) of a camp with this many floors planned. */
	public static int rosterTotal(Size size, int floorsPlanned) {
		int total = 1;
		for (int n : posts(size, floorsPlanned)) {
			total += n;
		}
		return total;
	}

	// --- patrols (specs/monster-camps/patrols.md "Camp patrols") ---

	/** An armed camp's territory: the land within this many blocks of its centre. */
	public static final int PATROL_TERRITORY = 320;
	/** Each player is checked this often (ticks)... */
	public static final int PATROL_CHECK_TICKS = 600;
	/** ...with this chance of a patrol. */
	public static final float PATROL_CHANCE = 0.1F;
	/** Ticks after a camp's patrol appears before it may send another. */
	public static final int PATROL_COOLDOWN = 6000;
	/** Chance a patrol leader drops its camp map. */
	public static final float PATROL_MAP_CHANCE = 0.25F;
	/** A patrol's offset from the player on each axis, min inclusive, max exclusive (vanilla PatrolSpawner's 24 + nextInt(24))... */
	public static final int PATROL_MIN_DISTANCE = 24;
	public static final int PATROL_MAX_DISTANCE = 48;
	/** ...or for the command. */
	public static final int PATROL_COMMAND_MIN_DISTANCE = 8;
	public static final int PATROL_COMMAND_MAX_DISTANCE = 15;
	/** Spots tried per patrol (an unseen one wins). */
	public static final int PATROL_SPOT_TRIES = 10;
	/** Most block light at a patrol's spawn spot (vanilla's patrol rule). */
	public static final int PATROL_MAX_BLOCK_LIGHT = 8;
	/** Patrol size, leader included: the smallest (small camp; +1 per size step) and the spread. */
	public static final int PATROL_SIZE_MIN = 2;
	public static final int PATROL_SIZE_SPREAD = 2;
	/** Camps with a stable: chance a patrol is mounted, and each follower's chance to ride (the leader always does). */
	public static final float PATROL_MOUNTED_CHANCE = 0.5F;
	public static final float PATROL_RIDER_SHARE = 0.5F;
	/** Chance a zombie or husk rider carries an iron spear. */
	public static final float PATROL_SPEAR_CHANCE = 0.5F;
	/** The leader's next point: at least MIN off, at most MAX along each axis (vanilla's square)... */
	public static final int PATROL_LEG_MIN = 32;
	public static final int PATROL_LEG_MAX = 64;
	/** ...picked again within this of it (vanilla 10)... */
	public static final double PATROL_ARRIVE = 10.0;
	/** ...walked to in steps of this length (vanilla 10). */
	public static final double PATROL_STEP = 10.0;
	/** A follower within this of the leader's step waits there for the next one. */
	public static final double PATROL_FOLLOWER_ARRIVE = 3.0;
	/** A step whose surface is more than this above or below the mob stays at the mob's height (overhangs, roofs). */
	public static final int PATROL_OVERHANG = 4;
	/** Companions within this of a member keep the patrol going (vanilla 16). */
	public static final double PATROL_COMPANION_RANGE = 16.0;
	/** Walking speed of followers and the (slower) leader. */
	public static final double PATROL_SPEED = 1.0;
	public static final double PATROL_LEADER_SPEED = 0.85;
	/** Ticks a member waits after a path fails (vanilla 200). */
	public static final int PATROL_STUCK_COOLDOWN = 200;
	/** Ticks a member with no companion near waits before it looks for its patrol again. */
	public static final int PATROL_ALONE_TICKS = 400;
	/** A follower with no step walks back to its leader when farther than this... */
	public static final double PATROL_REGROUP_DISTANCE = 6.0;
	/** ...looking for it this far away... */
	public static final double PATROL_REGROUP_RANGE = 48.0;
	/** ...once every this many ticks. */
	public static final int PATROL_REGROUP_SCAN = 20;

	/** Entity tag on every patrol member; a second tag {@code PATROL_TAG + ":" + id} says which camp. */
	public static final String PATROL_TAG = "bubbas_reworked_mobs.patrol";
	/** Entity tag on a patrol's leader (the banner carrier). */
	public static final String PATROL_LEADER_TAG = PATROL_TAG + ".leader";
	/** Entity tag on a patrol's mounts (they despawn like the riders). */
	public static final String PATROL_MOUNT_TAG = PATROL_TAG + ".mount";

	private CampTuning() {
	}
}
