// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.ThroneDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * One registered camp or pillager outpost and its state, saved with the level
 * (specs/monster-camps/commands-and-code.md).
 */
public final class CampSite {
	public static final Codec<CampSite> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("id").forGetter(s -> s.id),
			Codec.STRING.optionalFieldOf("kind").forGetter(s -> Optional.ofNullable(s.kind).map(CampKind::id)),
			BoundingBox.CODEC.fieldOf("box").forGetter(s -> s.box),
			BlockPos.CODEC.fieldOf("centre").forGetter(s -> s.centre),
			Codec.INT.optionalFieldOf("size", 0).forGetter(s -> s.size == null ? 0 : s.size.ordinal()),
			BlockPos.CODEC.listOf().optionalFieldOf("towers", List.of()).forGetter(s -> s.towers),
			BlockPos.CODEC.listOf().optionalFieldOf("ground", List.of()).forGetter(s -> s.ground),
			BlockPos.CODEC.listOf().optionalFieldOf("shade", List.of()).forGetter(s -> s.shade),
			BlockPos.CODEC.listOf().optionalFieldOf("pens", List.of()).forGetter(s -> s.pens),
			Codec.BOOL.optionalFieldOf("stable", false).forGetter(s -> s.stable),
			Codec.BOOL.optionalFieldOf("spawned", false).forGetter(s -> s.spawned),
			Codec.BOOL.optionalFieldOf("armed", true).forGetter(s -> s.armed),
			Codec.BOOL.optionalFieldOf("rearmed", false).forGetter(s -> s.rearmed),
			Codec.BOOL.optionalFieldOf("quiet", false).forGetter(s -> s.quiet),
			UUIDUtil.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(s -> s.members),
			Extras.MAP_CODEC.forGetter(Extras::of)).apply(i, CampSite::new));

	/** One floor of a camp's mini dungeon: its room's air, its up tunnel's air (row by row), its middle spot and its banner. */
	public record Floor(BoundingBox room, List<BoundingBox> tunnel, BlockPos spot, BlockPos banner) {
		public static final Codec<Floor> CODEC = RecordCodecBuilder.create(i -> i.group(
				BoundingBox.CODEC.fieldOf("room").forGetter(Floor::room),
				BoundingBox.CODEC.listOf().optionalFieldOf("tunnel", List.of()).forGetter(Floor::tunnel),
				BlockPos.CODEC.fieldOf("spot").forGetter(Floor::spot),
				BlockPos.CODEC.fieldOf("banner").forGetter(Floor::banner)).apply(i, Floor::new));
	}

	/** A camp's last patrol: its members and the game time it appeared. */
	public record Patrol(List<UUID> members, long spawnedAt) {
		public static final Codec<Patrol> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.listOf().fieldOf("members").forGetter(Patrol::members),
				Codec.LONG.fieldOf("spawned_at").forGetter(Patrol::spawnedAt)).apply(i, Patrol::new));
	}

	/** The fields past the first fifteen (a record codec holds sixteen), saved at the same level. */
	private record Extras(Optional<Throne> throne, List<Floor> floors, int planned, Optional<BlockPos> leader, boolean tidied, Optional<Patrol> patrol,
			List<List<BlockPos>> shelters, Optional<Boss> boss, Optional<BoundingBox> tower, boolean haunted, List<Key> keys, boolean bossSlain) {
		static final com.mojang.serialization.MapCodec<Extras> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Throne.CODEC.optionalFieldOf("throne").forGetter(Extras::throne),
				Floor.CODEC.listOf().optionalFieldOf("floors", List.of()).forGetter(Extras::floors),
				Codec.INT.optionalFieldOf("planned", 0).forGetter(Extras::planned),
				BlockPos.CODEC.optionalFieldOf("leader").forGetter(Extras::leader),
				Codec.BOOL.optionalFieldOf("tidied", false).forGetter(Extras::tidied),
				Patrol.CODEC.optionalFieldOf("patrol").forGetter(Extras::patrol),
				BlockPos.CODEC.listOf().listOf().optionalFieldOf("shelters", List.of()).forGetter(Extras::shelters),
				Boss.CODEC.optionalFieldOf("boss").forGetter(Extras::boss),
				BoundingBox.CODEC.optionalFieldOf("tower").forGetter(Extras::tower),
				Codec.BOOL.optionalFieldOf("haunted", false).forGetter(Extras::haunted),
				Key.CODEC.listOf().optionalFieldOf("keys", List.of()).forGetter(Extras::keys),
				Codec.BOOL.optionalFieldOf("boss_slain", false).forGetter(Extras::bossSlain)).apply(i, Extras::new));

		static Extras of(CampSite s) {
			return new Extras(Optional.ofNullable(s.throne), s.floors, s.planned, Optional.ofNullable(s.leader), s.tidied, Optional.ofNullable(s.patrol), s.shelters,
					Optional.ofNullable(s.boss), Optional.ofNullable(s.tower), s.haunted, s.keys, s.bossSlain);
		}
	}

	/** A spot where one of the camp's key banners stood, and the banner block as it stood (its rotation or facing). */
	public record Key(BlockPos pos, BlockState state) {
		public static final Codec<Key> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Key::pos),
				BlockState.CODEC.fieldOf("state").forGetter(Key::state)).apply(i, Key::new));
	}

	/** A Nether outpost's living boss: who he is and where he was last loaded. */
	public record Boss(UUID id, BlockPos at) {
		public static final Codec<Boss> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Boss::id),
				BlockPos.CODEC.fieldOf("at").forGetter(Boss::at)).apply(i, Boss::new));
	}

	/** A Nether outpost's throne: its front-left floor cell, which way it faces, and the portal cell its boss escapes by. */
	public record Throne(BlockPos anchor, Direction facing, Optional<BlockPos> portal) {
		public static final Codec<Throne> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("anchor").forGetter(Throne::anchor),
				Direction.CODEC.fieldOf("facing").forGetter(Throne::facing),
				BlockPos.CODEC.optionalFieldOf("portal").forGetter(Throne::portal)).apply(i, Throne::new));

		/** Where the seated boss's feet go. */
		public Vec3 seat() {
			return Vec3.atLowerCornerOf(anchor).add(ThroneDesign.seat(facing));
		}
	}

	final long id;
	final @Nullable CampKind kind;
	final BoundingBox box;
	final BlockPos centre;
	final CampTuning.@Nullable Size size;
	/** Archer spots on the towers (with height). */
	final List<BlockPos> towers;
	/** Spots on the ground (columns; height from the world when the roster appears). */
	final List<BlockPos> ground;
	/** Shade spots (heights approximate except the room's; camp/CampShade resolves them). */
	final List<BlockPos> shade;
	/** Tether posts: hoglin pens' (Nether outposts) and the stable's. */
	final List<BlockPos> pens;
	/** Whether it has a stable of tethered mounts. */
	final boolean stable;
	boolean spawned;
	boolean armed;
	/** A banner was put back after the camp was cleared of them: the next reset check is sure to reset. */
	boolean rearmed;
	/** A lit campfire burns in the camp (as last seen while a player was near): no roster, no reset. */
	boolean quiet;
	final List<UUID> members;
	/** A Nether outpost's throne, or null. */
	final @Nullable Throne throne;
	/** The mini dungeon's floors built (room 1 first; empty: a single room or none). */
	final List<Floor> floors;
	/** Underground floors planned (the roster's split; 0 for a single-room camp). */
	final int planned;
	/** Where the leader waits (the hall's spot), or null: by the fire. */
	final @Nullable BlockPos leader;
	/** Day posts on the surface: each tower's and the skull rock's standing cells (empty for older camps). */
	final List<List<BlockPos>> shelters;
	/** Its rooms and tunnels have had their first-visit tidy. */
	boolean tidied;
	/** Its last patrol, or null: none yet (old saves too). */
	@Nullable Patrol patrol;
	/** Its boss while he lives, or null: none made yet, or dead (old saves too). */
	@Nullable Boss boss;
	/** A pillager outpost's watchtower (its tallest piece), or null: not read yet (old saves) or none. */
	@Nullable BoundingBox tower;
	/** It has turned haunted (after Finality; for good). */
	boolean haunted;
	/** Its boss has been slain (or lost) at least once: a boss seated after it turned haunted comes back ghostly. */
	boolean bossSlain;
	/** Where its key banners have stood, as seen while a player was near (haunting puts banners back there). */
	final List<Key> keys;

	private CampSite(long id, Optional<String> kind, BoundingBox box, BlockPos centre, int size, List<BlockPos> towers, List<BlockPos> ground,
			List<BlockPos> shade, List<BlockPos> pens, boolean stable, boolean spawned, boolean armed, boolean rearmed, boolean quiet, List<UUID> members,
			Extras extras) {
		this.id = id;
		this.kind = kind.map(k -> CampKind.valueOf(k.toUpperCase(java.util.Locale.ROOT))).orElse(null);
		this.box = box;
		this.centre = centre;
		this.size = this.kind == null ? null : CampTuning.Size.values()[Math.floorMod(size, CampTuning.Size.values().length)];
		this.towers = List.copyOf(towers);
		this.ground = List.copyOf(ground);
		this.shade = List.copyOf(shade);
		this.pens = List.copyOf(pens);
		this.stable = stable;
		this.spawned = spawned;
		this.armed = armed;
		this.rearmed = rearmed;
		this.quiet = quiet;
		this.members = new ArrayList<>(members);
		this.throne = extras.throne().orElse(null);
		this.floors = List.copyOf(extras.floors());
		this.planned = extras.planned();
		this.leader = extras.leader().orElse(null);
		this.shelters = extras.shelters().stream().map(List::copyOf).toList();
		this.tidied = extras.tidied();
		this.patrol = extras.patrol().orElse(null);
		this.boss = extras.boss().orElse(null);
		this.tower = extras.tower().orElse(null);
		this.haunted = extras.haunted();
		this.keys = new ArrayList<>(extras.keys());
		this.bossSlain = extras.bossSlain();
	}

	/** A camp, from its piece. */
	static CampSite camp(long id, CampPiece piece, List<BlockPos> towers, List<BlockPos> ground) {
		return new CampSite(id, Optional.of(piece.kind().id()), piece.getBoundingBox(), piece.centre(), piece.size().ordinal(), towers, ground,
				piece.shadeSpots(), piece.tetherPosts(), piece.hasStable(), false, true,
				false, false, List.of(), new Extras(Optional.ofNullable(piece.throne()), floorsOf(piece), piece.layout() >= 2 && !piece.kind().nether() ? piece.floorsPlanned() : 0,
						piece.floors().isEmpty() ? Optional.empty() : Optional.of(piece.floors().getLast().leaderSpot()), false, Optional.empty(),
						piece.shelters(), Optional.empty(), Optional.empty(), false, List.of(), false));
	}

	private static List<Floor> floorsOf(CampPiece piece) {
		List<Floor> out = new ArrayList<>();
		for (CampDungeon.Room room : piece.floors()) {
			out.add(new Floor(room.air(), room.n == 1 ? piece.surfaceTunnelAir() : room.tunnelAir(), room.spot(), room.banner()));
		}
		return out;
	}

	/** A pillager outpost: its box and its watchtower's (null: none known). */
	static CampSite outpost(long id, BoundingBox box, @Nullable BoundingBox tower) {
		return new CampSite(id, Optional.empty(), box, box.getCenter(), 0, List.of(), List.of(), List.of(), List.of(), false, false, true, false, false, List.of(),
				new Extras(Optional.empty(), List.of(), 0, Optional.empty(), false, Optional.empty(), List.of(), Optional.empty(), Optional.ofNullable(tower), false,
						List.of(), false));
	}

	public long id() {
		return id;
	}

	/** The camp's kind, or null for a pillager outpost. */
	public @Nullable CampKind kind() {
		return kind;
	}

	public boolean isOutpost() {
		return kind == null;
	}

	public BoundingBox box() {
		return box;
	}

	public BlockPos centre() {
		return centre;
	}

	public CampTuning.@Nullable Size size() {
		return size;
	}

	/** Whether one of its banners stands (as last seen while a player was near). */
	public boolean armed() {
		return armed;
	}

	/** Whether a lit campfire burns in it (it's quiet: no roster, no reset). */
	public boolean quiet() {
		return quiet;
	}

	/** Whether its fire quiets it now: a lit campfire burns and it isn't haunted (a haunted camp ignores its fire). */
	public boolean quieted() {
		return HauntedCampRules.quieted(quiet, haunted);
	}

	/** Whether its boss has been slain (or lost) at least once. */
	public boolean bossSlain() {
		return bossSlain;
	}

	/** Whether it has turned haunted. */
	public boolean haunted() {
		return haunted;
	}

	/** Where its key banners have stood. */
	public List<Key> keys() {
		return List.copyOf(keys);
	}

	/** Whether its roster has appeared since it last reset. */
	public boolean spawned() {
		return spawned;
	}

	/** Whether it has a stable (mounted patrols can ride out of it). */
	public boolean hasStable() {
		return stable;
	}

	/** Its tether posts: hoglin pens' and the stable's. */
	public List<BlockPos> pens() {
		return pens;
	}

	/** Its shade spots. */
	public List<BlockPos> shade() {
		return shade;
	}

	/** Its throne (medium and large Nether outposts), or null. */
	public @Nullable Throne throne() {
		return throne;
	}

	/** The mini dungeon's floors built (room 1 first); empty for a single-room camp. */
	public List<Floor> floors() {
		return floors;
	}

	/** How many tower spots it has (archers man them first). */
	public int towerCount() {
		return towers.size();
	}

	/** Underground floors planned (0: a single-room camp, its roster as before). */
	public int planned() {
		return planned;
	}

	/** Day posts: each tower's and the skull rock's standing cells. */
	public List<List<BlockPos>> shelters() {
		return shelters;
	}

	/** Where the leader waits, or null (by the fire). */
	public @Nullable BlockPos leader() {
		return leader;
	}

	/** Its roster still alive (UUIDs). */
	public List<UUID> members() {
		return List.copyOf(members);
	}

	/** Its last patrol, or null. */
	public @Nullable Patrol patrol() {
		return patrol;
	}

	/** A pillager outpost's watchtower box, or null. */
	public @Nullable BoundingBox tower() {
		return tower;
	}

	/** How far a pillager outpost's members may roam from its centre: the box's larger half-width. */
	int outpostRadius() {
		return Math.max(box.getXSpan(), box.getZSpan()) / 2;
	}

	/** Its living boss as last known, or null. */
	public @Nullable Boss boss() {
		return boss;
	}
}
