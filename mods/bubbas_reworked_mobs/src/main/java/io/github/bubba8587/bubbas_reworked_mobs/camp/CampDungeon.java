// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * A camp's mini dungeon (specs/monster-camps/dungeons.md "Camps become mini dungeons"): the rooms under the camp, each a floor
 * below the last, joined by stair tunnels. Planned from the camp's dungeon random stream (so the surface layout keeps
 * its own stream), checked against reach, clearance, the world's floor and the ground's cover, then built per chunk.
 */
public final class CampDungeon {
	private CampDungeon() {
	}

	/** The ground heights the plan's cover check reads (null: deep flat ground everywhere). */
	public interface Ground {
		int minY();

		/** The top block of the ground column. */
		int top(int x, int z);

		/** Whether the block is solid ground (live-world builds only; worldgen can't read blocks at placement). */
		default boolean solid(int x, int y, int z) {
			return true;
		}
	}

	public enum Cell {
		DOOR, LANDING, STAIR, FLAT
	}

	/** One tunnel cell: its walking block (a stair or a full block) at y, four air above; {@code up} the way up. */
	public record Step(int x, int z, int y, Cell cell, Direction up) {
	}

	// --- the random draws -------------------------------------------------------------------------

	/** Every draw from the dungeon stream, made up front so the same seed always plans the same rooms. */
	static final class Draws {
		final int planned;
		final int room1Across;
		final int room1Toward;
		final int[] across = new int[4];
		final int[] toward = new int[4];
		final boolean[] side = new boolean[4];
		final boolean[] bannerPick = new boolean[4];
		final boolean[] chestPick = new boolean[4];
		final int[][] order = new int[4][];
		final long furnishSeed;

		Draws(long seed, CampTuning.Size size) {
			RandomSource r = RandomSource.create(RandomSupport.mixStafford13(seed ^ 0xD06E0FL));
			planned = size.floors(r.nextFloat() < CampTuning.MEDIUM_THIRD_FLOOR_CHANCE);
			room1Across = roll(r);
			room1Toward = roll(r);
			bannerPick[1] = r.nextBoolean();
			chestPick[1] = r.nextBoolean();
			for (int k = 2; k <= 3; k++) {
				across[k] = roll(r);
				toward[k] = roll(r);
				side[k] = r.nextBoolean();
				bannerPick[k] = r.nextBoolean();
				chestPick[k] = r.nextBoolean();
				List<Integer> options = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
				net.minecraft.util.Util.shuffle(options, r);
				order[k] = options.stream().mapToInt(Integer::intValue).toArray();
			}
			furnishSeed = r.nextLong();
		}

		/** -1, 0, +1 at 25 / 50 / 25 %. */
		private static int roll(RandomSource r) {
			int v = r.nextInt(4);
			return v == 0 ? -1 : v == 3 ? 1 : 0;
		}

		/** Room 1's half-width across its up doorway. */
		int room1HalfAcross(CampTuning.Size size) {
			return Math.clamp(baseHalfAcross(size) + room1Across, 1, 5);
		}

		/** Room 1's half-depth toward its up doorway: capped so the surface tunnel still comes out inside the clearing. */
		int room1HalfToward(CampTuning.Size size) {
			return Math.clamp((CampTuning.ROOM_BASE_DEPTH - 1) / 2 + room1Toward, 1, size == CampTuning.Size.LARGE ? 3 : 2);
		}
	}

	static int baseHalfAcross(CampTuning.Size size) {
		return (CampTuning.ROOM_BASE_WIDTH + size.widthStep - 1) / 2;
	}

	// --- rooms ------------------------------------------------------------------------------------

	/** One underground room: its inside (air) box, floor and height, its up wall, and the tunnel that comes down to it. */
	public static final class Room {
		public final int n;
		final int minX;
		final int minZ;
		final int maxX;
		final int maxZ;
		public final int floorY;
		public final int height;
		/** The up wall's outward normal (toward the surface tunnel or the room above). */
		public final Direction up;
		/** The up doorway's second lane, from the middle cell. */
		final Direction upSide;
		public final boolean hall;
		/** The tunnel down to this room from the one above (null for room 1). */
		final @Nullable List<Step> tunnel;
		/** The tunnel's air, row by row (null for room 1). */
		final @Nullable List<BoundingBox> tunnelAir;
		public final int option;
		/** The down doorway's wall and cells (null for the deepest room). */
		@Nullable Direction down;
		List<int[]> downCells = List.of();
		/** The deepest room built: the leader's hall (room 1 too, when it's the only one). */
		boolean deepest;
		// furnishing
		Direction bannerWall;
		BlockPos banner;
		BlockPos chest;
		final List<BlockPos> dais = new ArrayList<>();
		final List<int[]> pillars = new ArrayList<>();
		final List<int[]> bedrolls = new ArrayList<>();

		Room(int n, int minX, int minZ, int maxX, int maxZ, int floorY, int height, Direction up, Direction upSide, boolean hall,
				@Nullable List<Step> tunnel, @Nullable List<BoundingBox> tunnelAir, int option) {
			this.n = n;
			this.minX = minX;
			this.minZ = minZ;
			this.maxX = maxX;
			this.maxZ = maxZ;
			this.floorY = floorY;
			this.height = height;
			this.up = up;
			this.upSide = upSide;
			this.hall = hall;
			this.tunnel = tunnel;
			this.tunnelAir = tunnelAir;
			this.option = option;
		}

		/** The inside air. */
		public BoundingBox air() {
			return new BoundingBox(minX, floorY + 1, minZ, maxX, floorY + height, maxZ);
		}

		/** Walls, floor and ceiling round the air. */
		public BoundingBox shell() {
			return new BoundingBox(minX - 1, floorY, minZ - 1, maxX + 1, floorY + height + 1, maxZ + 1);
		}

		/** The middle floor cell (standing height). */
		public BlockPos spot() {
			return new BlockPos((minX + maxX) / 2, floorY + 1, (minZ + maxZ) / 2);
		}

		/** Where the leader waits: one in front of the middle, toward the banner. */
		public BlockPos leaderSpot() {
			return spot().relative(bannerWall);
		}

		public BlockPos banner() {
			return banner;
		}

		/** Whether it's the leader's hall: the deepest room built. */
		public boolean leaderHall() {
			return deepest;
		}

		public BlockPos chest() {
			return chest;
		}

		public Direction bannerWall() {
			return bannerWall;
		}

		/** The cell on the floor in front of the banner (one out from the wall row). */
		public BlockPos bannerFront() {
			return banner.atY(floorY + 1).relative(bannerWall.getOpposite());
		}

		/** The tunnel down to this room (empty for room 1). */
		public List<Step> tunnel() {
			return tunnel == null ? List.of() : tunnel;
		}

		/** The down doorway's wall, or null for the deepest room. */
		public @Nullable Direction down() {
			return down;
		}

		public @Nullable List<BoundingBox> tunnelAir() {
			return tunnelAir;
		}

		/** The tunnel's mid landing cell (first lane), or null for room 1. */
		public @Nullable BlockPos midLanding() {
			if (tunnel == null) {
				return null;
			}
			for (Step s : tunnel) {
				if (s.cell == Cell.LANDING && s.y < tunnel.getFirst().y) {
					return new BlockPos(s.x, s.y + 1, s.z);
				}
			}
			return null;
		}

		boolean inside(int x, int z) {
			return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
		}

		int width(Direction along) {
			return along.getAxis() == Direction.Axis.X ? maxX - minX + 1 : maxZ - minZ + 1;
		}

		/** The wall cell in the middle of wall {@code w} (on the wall line). */
		int[] wallMiddle(Direction w) {
			if (w.getAxis() == Direction.Axis.X) {
				return new int[] { w.getStepX() > 0 ? maxX + 1 : minX - 1, (minZ + maxZ) / 2 };
			}
			return new int[] { (minX + maxX) / 2, w.getStepZ() > 0 ? maxZ + 1 : minZ - 1 };
		}

		/** The up doorway's two cells on the wall line. */
		List<int[]> upCells() {
			int[] m = wallMiddle(up);
			return List.of(m, new int[] { m[0] + upSide.getStepX(), m[1] + upSide.getStepZ() });
		}

		/** Whether a cell lies in the row along the banner wall. */
		public boolean inBannerRow(BlockPos p) {
			return inRow(bannerWall, p.getX(), p.getZ());
		}

		/** The inside cells along wall {@code w}, in order along it. */
		List<int[]> row(Direction w) {
			List<int[]> cells = new ArrayList<>();
			if (w.getAxis() == Direction.Axis.X) {
				int x = w.getStepX() > 0 ? maxX : minX;
				for (int z = minZ; z <= maxZ; z++) {
					cells.add(new int[] { x, z });
				}
			} else {
				int z = w.getStepZ() > 0 ? maxZ : minZ;
				for (int x = minX; x <= maxX; x++) {
					cells.add(new int[] { x, z });
				}
			}
			return cells;
		}

		/** Inside cells right in front of a doorway (the door cell moved one in). */
		List<int[]> doorFronts() {
			List<int[]> out = new ArrayList<>();
			for (int[] c : upCells()) {
				out.add(new int[] { c[0] - up.getStepX(), c[1] - up.getStepZ() });
			}
			if (down != null) {
				for (int[] c : downCells) {
					out.add(new int[] { c[0] - down.getStepX(), c[1] - down.getStepZ() });
				}
			}
			return out;
		}

		/** Whether the cell is in the row along the up wall or the down wall. */
		boolean byDoorWall(int x, int z) {
			return inRow(up, x, z) || down != null && inRow(down, x, z);
		}

		boolean inRow(Direction w, int x, int z) {
			return switch (w) {
				case EAST -> x == maxX;
				case WEST -> x == minX;
				case SOUTH -> z == maxZ;
				case NORTH -> z == minZ;
				default -> false;
			};
		}

		boolean edge(int x, int z) {
			return x == minX || x == maxX || z == minZ || z == maxZ;
		}

		boolean corner(int x, int z) {
			return (x == minX || x == maxX) && (z == minZ || z == maxZ);
		}
	}

	/** The plan: the rooms built (room 1 first), how many floors were planned, and the option picked per floor. */
	public record Layout(List<Room> rooms, int planned, int[] options) {
		public static final Layout NONE = new Layout(List.of(), 0, new int[] { -1, -1, -1 });

		public @Nullable Room hall() {
			return rooms.isEmpty() ? null : rooms.getLast();
		}
	}

	/** A shell box and who owns it, for the clearance check. */
	private record Part(BoundingBox box, String owner) {
	}

	/**
	 * Plans the floors below room 1. {@code saved} (option per floor, from the piece's NBT) rebuilds a plan made
	 * earlier without any check; otherwise every option is checked against {@code ground}.
	 */
	static Layout plan(BlockPos centre, CampTuning.Size size, Draws draws, Room room1, List<BoundingBox> surfaceShell, @Nullable BoundingBox skull,
			@Nullable Ground ground, int @Nullable [] saved) {
		int[] options = { 0, -1, -1 };
		List<Room> rooms = new ArrayList<>();
		if (saved != null) {
			if (saved.length < 1 || saved[0] < 0) {
				return Layout.NONE;
			}
			int built = 1;
			while (built < 3 && built < saved.length && saved[built] >= 0) {
				built++;
			}
			rooms.add(room1);
			for (int k = 2; k <= built; k++) {
				options[k - 1] = saved[k - 1];
				rooms.add(candidate(rooms.get(k - 2), k, saved[k - 1], k == built, draws, size));
			}
			return finish(rooms, draws.planned, options, draws);
		}
		if (ground != null && room1.floorY < ground.minY() + CampTuning.MIN_FLOOR_ABOVE_BOTTOM) {
			return Layout.NONE;
		}
		List<List<Part>> parts = new ArrayList<>();
		List<Part> top = new ArrayList<>();
		top.add(new Part(room1.shell(), "room1"));
		for (BoundingBox box : surfaceShell) {
			top.add(new Part(box, "tunnel1"));
		}
		if (skull != null) {
			top.add(new Part(skull, "skull"));
		}
		parts.add(top);
		rooms.add(room1);
		List<Room> mids = new ArrayList<>();
		mids.add(room1);
		for (int k = 2; k <= draws.planned; k++) {
			Room from = mids.get(k - 2);
			int picked = pick(from, k, k == draws.planned, false, draws, size, centre, parts, ground);
			if (picked < 0) {
				break;
			}
			options[k - 1] = picked;
			Room hall = candidate(from, k, picked, true, draws, size);
			Room mid = candidate(from, k, picked, false, draws, size);
			parts.add(parts(hall, mid, k));
			rooms.add(hall);
			mids.add(mid);
		}
		// the hall's tunnel always turns: re-pick (or drop) a deepest floor whose tunnel runs straight
		while (rooms.size() >= 2) {
			int k = rooms.size();
			if (options[k - 1] % 3 != 0) {
				break;
			}
			parts.removeLast();
			rooms.removeLast();
			options[k - 1] = -1;
			int picked = pick(mids.get(k - 2), k, true, true, draws, size, centre, parts, ground);
			if (picked >= 0) {
				options[k - 1] = picked;
				break;
			}
		}
		List<Room> built = new ArrayList<>();
		built.add(room1);
		for (int k = 2; k <= 3 && options[k - 1] >= 0; k++) {
			boolean deepest = k == 3 || options[k] < 0;
			built.add(candidate(built.get(k - 2), k, options[k - 1], deepest, draws, size));
		}
		return finish(built, draws.planned, options, draws);
	}

	private static List<Part> parts(Room hall, @Nullable Room mid, int k) {
		List<Part> out = new ArrayList<>();
		for (Room r : mid == null ? List.of(hall) : List.of(hall, mid)) {
			out.add(new Part(r.shell(), "room" + k));
			for (Step s : r.tunnel) {
				if (s.cell != Cell.DOOR) {
					out.add(new Part(stepShell(s), "tunnel" + k));
				}
			}
		}
		return out;
	}

	private static BoundingBox stepShell(Step s) {
		return new BoundingBox(s.x - 1, s.y - 1, s.z - 1, s.x + 1, s.y + 5, s.z + 1);
	}

	/** The first option in the floor's shuffled order that passes every check (turning ones only for the hall), or -1. */
	private static int pick(Room from, int k, boolean last, boolean turnOnly, Draws draws, CampTuning.Size size, BlockPos centre, List<List<Part>> parts,
			@Nullable Ground ground) {
		for (int o : draws.order[k]) {
			if ((last || turnOnly) && o % 3 == 0) {
				continue;
			}
			Room hall = candidate(from, k, o, true, draws, size);
			if (!fits(hall, k, centre, size, parts, ground)) {
				continue;
			}
			if (!last && !fits(candidate(from, k, o, false, draws, size), k, centre, size, parts, ground)) {
				continue;
			}
			return o;
		}
		return -1;
	}

	private static boolean fits(Room r, int k, BlockPos centre, CampTuning.Size size, List<List<Part>> earlier, @Nullable Ground ground) {
		int reach = size.dungeonReach;
		List<Part> own = parts(r, null, k);
		for (Part p : own) {
			if (Math.abs(p.box.minX() - centre.getX()) > reach || Math.abs(p.box.maxX() - centre.getX()) > reach
					|| Math.abs(p.box.minZ() - centre.getZ()) > reach || Math.abs(p.box.maxZ() - centre.getZ()) > reach) {
				return false;
			}
		}
		String joined = "room" + (k - 1);
		for (List<Part> floor : earlier) {
			for (Part e : floor) {
				for (Part p : own) {
					if (p.owner.startsWith("tunnel") && e.owner.equals(joined)) {
						continue;
					}
					if (p.box.inflatedBy(1).intersects(e.box)) {
						return false;
					}
				}
			}
		}
		if (ground == null) {
			return true;
		}
		if (r.floorY < ground.minY() + CampTuning.MIN_FLOOR_ABOVE_BOTTOM) {
			return false;
		}
		BoundingBox shell = r.shell();
		int[][] samples = { { shell.minX(), shell.minZ() }, { shell.maxX(), shell.minZ() }, { shell.minX(), shell.maxZ() }, { shell.maxX(), shell.maxZ() },
				{ (shell.minX() + shell.maxX()) / 2, (shell.minZ() + shell.maxZ()) / 2 } };
		for (int[] s : samples) {
			if (shell.maxY() > ground.top(s[0], s[1]) - CampTuning.DUNGEON_COVER || !ground.solid(s[0], shell.minY(), s[1])) {
				return false;
			}
		}
		BlockPos landing = r.midLanding();
		if (landing != null && landing.getY() + 4 > ground.top(landing.getX(), landing.getZ()) - CampTuning.DUNGEON_COVER) {
			return false;
		}
		return true;
	}

	/**
	 * Floor k's room and its tunnel down from {@code from}, by option (wall: far, left, right of {@code from}'s up wall;
	 * then straight on, or turning left or right at the mid landing), at hall size or not.
	 */
	static Room candidate(Room from, int k, int option, boolean hall, Draws draws, CampTuning.Size size) {
		Direction u = from.up;
		Direction d = switch (option / 3) {
			case 0 -> u.getOpposite();
			case 1 -> u.getCounterClockWise();
			default -> u.getClockWise();
		};
		Direction l = draws.side[k] ? d.getClockWise() : d.getCounterClockWise();
		int[] o = from.wallMiddle(d);
		int f = from.floorY;
		int m = f - CampTuning.FLIGHT_A;
		int nextFloor = f - CampTuning.FLOOR_DEPTH - (hall ? CampTuning.HALL_EXTRA_DEPTH : 0);
		int flightB = CampTuning.FLOOR_DEPTH + CampTuning.HALL_EXTRA_DEPTH - CampTuning.FLIGHT_A;
		List<Step> steps = new ArrayList<>();
		List<BoundingBox> air = new ArrayList<>();
		Direction upD = d.getOpposite();
		// the doorway, top landing and upper flight, straight out from the wall
		for (int j = 0; j <= 1 + CampTuning.FLIGHT_A; j++) {
			Cell cell = j == 0 ? Cell.DOOR : j == 1 ? Cell.LANDING : Cell.STAIR;
			int y = j <= 1 ? f : f - (j - 2);
			row(steps, air, cellAt(o, d, l, j, 0), cellAt(o, d, l, j, 1), y, cell, upD);
		}
		// the mid landing, 2 x 2 (2 x 3 where it turns into the hall, so the last stair above can't see round the corner)
		int turn = option % 3;
		int landingRows = hall && turn != 0 ? CampTuning.HALL_TURN_LANDING : 2;
		int jm = 2 + CampTuning.FLIGHT_A;
		for (int r = 0; r < landingRows; r++) {
			row(steps, air, cellAt(o, d, l, jm + r, 0), cellAt(o, d, l, jm + r, 1), m, Cell.LANDING, upD);
		}
		jm += landingRows - 2;
		Direction dir;
		int[] doorMid;
		Direction roomSide;
		if (turn == 0) {
			for (int b = 0; b < flightB; b++) {
				Cell cell = b < CampTuning.FLOOR_DEPTH - CampTuning.FLIGHT_A || hall ? Cell.STAIR : Cell.FLAT;
				row(steps, air, cellAt(o, d, l, jm + 2 + b, 0), cellAt(o, d, l, jm + 2 + b, 1), m - b, cell, upD);
			}
			int jd = jm + 2 + flightB;
			row(steps, air, cellAt(o, d, l, jd, 0), cellAt(o, d, l, jd, 1), nextFloor, Cell.DOOR, upD);
			dir = d;
			doorMid = cellAt(o, d, l, jd, 0);
			roomSide = l;
		} else {
			Direction t = turn == 1 ? d.getCounterClockWise() : d.getClockWise();
			int s = t == l ? 1 : -1;
			int w0 = s > 0 ? 2 : -1;
			Direction upT = t.getOpposite();
			for (int b = 0; b < flightB; b++) {
				Cell cell = b < CampTuning.FLOOR_DEPTH - CampTuning.FLIGHT_A || hall ? Cell.STAIR : Cell.FLAT;
				row(steps, air, cellAt(o, d, l, jm, w0 + s * b), cellAt(o, d, l, jm + 1, w0 + s * b), m - b, cell, upT);
			}
			int wd = w0 + s * flightB;
			row(steps, air, cellAt(o, d, l, jm, wd), cellAt(o, d, l, jm + 1, wd), nextFloor, Cell.DOOR, upT);
			dir = t;
			doorMid = cellAt(o, d, l, jm, wd);
			roomSide = d;
		}
		int across = Math.clamp(baseHalfAcross(size) + draws.across[k], 1, 5);
		int toward = Math.max(1, (CampTuning.ROOM_BASE_DEPTH - 1) / 2 + draws.toward[k]);
		if (hall) {
			across = Math.max(2, across);
			toward += CampTuning.HALL_EXTRA_ROOM_DEPTH / 2;
		}
		int depth = 2 * toward + 1;
		Direction perp = dir.getClockWise();
		int ax = doorMid[0] + dir.getStepX() - perp.getStepX() * across;
		int az = doorMid[1] + dir.getStepZ() - perp.getStepZ() * across;
		int bx = doorMid[0] + dir.getStepX() * depth + perp.getStepX() * across;
		int bz = doorMid[1] + dir.getStepZ() * depth + perp.getStepZ() * across;
		int height = CampTuning.ROOM_BASE_HEIGHT + (hall ? CampTuning.HALL_EXTRA_HEIGHT : 0);
		return new Room(k, Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz), nextFloor, height, dir.getOpposite(), roomSide, hall,
				List.copyOf(steps), List.copyOf(air), option);
	}

	private static int[] cellAt(int[] o, Direction d, Direction l, int j, int w) {
		return new int[] { o[0] + d.getStepX() * j + l.getStepX() * w, o[1] + d.getStepZ() * j + l.getStepZ() * w };
	}

	private static void row(List<Step> steps, List<BoundingBox> air, int[] a, int[] b, int y, Cell cell, Direction up) {
		steps.add(new Step(a[0], a[1], y, cell, up));
		steps.add(new Step(b[0], b[1], y, cell, up));
		air.add(new BoundingBox(Math.min(a[0], b[0]), y, Math.min(a[1], b[1]), Math.max(a[0], b[0]), y + 4, Math.max(a[1], b[1])));
	}

	/** Down doorways, banner walls, chests, the hall's dais and pillars, room 1's bedrolls. */
	private static Layout finish(List<Room> rooms, int planned, int[] options, Draws draws) {
		for (int i = 0; i < rooms.size(); i++) {
			Room r = rooms.get(i);
			Room next = i + 1 < rooms.size() ? rooms.get(i + 1) : null;
			if (next != null) {
				Step first = next.tunnel.getFirst();
				r.down = first.up.getOpposite();
				r.downCells = List.of(new int[] { first.x, first.z }, new int[] { next.tunnel.get(1).x, next.tunnel.get(1).z });
			}
			r.deepest = next == null;
			furnish(r, next == null, draws);
		}
		return new Layout(List.copyOf(rooms), planned, options);
	}

	private static boolean contains(List<int[]> cells, int x, int z) {
		for (int[] c : cells) {
			if (c[0] == x && c[1] == z) {
				return true;
			}
		}
		return false;
	}

	private static void furnish(Room r, boolean deepest, Draws draws) {
		Direction far = r.up.getOpposite();
		if (deepest || r.down != far) {
			r.bannerWall = far;
		} else {
			r.bannerWall = draws.bannerPick[r.n] ? r.up.getClockWise() : r.up.getCounterClockWise();
		}
		List<int[]> wallRow = r.row(r.bannerWall);
		int[] mid = wallRow.get(wallRow.size() / 2);
		r.banner = new BlockPos(mid[0], r.floorY + r.height, mid[1]);
		List<int[]> fronts = r.doorFronts();
		boolean dais = deepest && wallRow.size() >= 5 && r.width(r.bannerWall) >= 5;
		if (dais) {
			for (int i = -1; i <= 1; i++) {
				int[] c = wallRow.get(wallRow.size() / 2 + i);
				r.dais.add(new BlockPos(c[0], r.floorY + 1, c[1]));
			}
		}
		// the chest: a corner of the banner wall, the one farther from the down doorway (either in the hall)
		List<int[]> candidates = new ArrayList<>();
		int[] a = wallRow.getFirst();
		int[] b = wallRow.getLast();
		boolean firstA;
		if (r.down == null) {
			firstA = draws.chestPick[r.n];
		} else {
			int[] dm = r.downCells.getFirst();
			firstA = sq(a[0] - dm[0]) + sq(a[1] - dm[1]) >= sq(b[0] - dm[0]) + sq(b[1] - dm[1]);
		}
		candidates.add(firstA ? a : b);
		candidates.add(firstA ? b : a);
		for (int i = 1; i < wallRow.size() - 1; i++) {
			candidates.add(wallRow.get(i));
		}
		for (int[] c : candidates) {
			boolean free = !contains(fronts, c[0], c[1]) && !(c[0] == mid[0] && c[1] == mid[1]);
			for (BlockPos p : r.dais) {
				free &= p.getX() != c[0] || p.getZ() != c[1];
			}
			if (free) {
				r.chest = new BlockPos(c[0], r.floorY + 1, c[1]);
				break;
			}
		}
		if (r.chest == null) {
			r.chest = new BlockPos(a[0], r.floorY + 1, a[1]);
		}
		if (deepest && Math.min(r.maxX - r.minX, r.maxZ - r.minZ) >= 4) {
			int[][] corners = { { r.minX, r.minZ }, { r.maxX, r.minZ }, { r.minX, r.maxZ }, { r.maxX, r.maxZ } };
			for (int[] c : corners) {
				if ((c[0] != r.chest.getX() || c[1] != r.chest.getZ()) && !contains(fronts, c[0], c[1])) {
					r.pillars.add(c);
				}
			}
		}
		if (r.n == 1) {
			bedrolls(r, fronts, draws);
		}
	}

	private static int sq(int v) {
		return v * v;
	}

	/** Room 1's bedrolls: one or two two-carpet rolls along a side wall without a doorway or the banner. */
	private static void bedrolls(Room r, List<int[]> fronts, Draws draws) {
		RandomSource random = RandomSource.create(draws.furnishSeed);
		int count = 1 + random.nextInt(2);
		for (Direction w : new Direction[] { r.up.getClockWise(), r.up.getCounterClockWise() }) {
			if (w == r.down || w == r.bannerWall) {
				continue;
			}
			List<int[]> row = r.row(w);
			for (int i = 0; i + 1 < row.size() && count > 0; i++) {
				int[] c0 = row.get(i);
				int[] c1 = row.get(i + 1);
				if (usable(r, fronts, c0) && usable(r, fronts, c1)) {
					r.bedrolls.add(c0);
					r.bedrolls.add(c1);
					count--;
					i += 2;
				}
			}
			return;
		}
	}

	private static boolean usable(Room r, List<int[]> fronts, int[] c) {
		return !contains(fronts, c[0], c[1]) && !r.byDoorWall(c[0], c[1]) && (c[0] != r.chest.getX() || c[1] != r.chest.getZ())
				&& !(c[0] == r.banner.getX() && c[1] == r.banner.getZ()) && !r.bannerFront().equals(new BlockPos(c[0], r.floorY + 1, c[1]));
	}

	// --- building ---------------------------------------------------------------------------------

	/** Every carved (air) cell of the dungeon and its tunnels, with the floor it belongs to (0: the surface tunnel); built once per piece. */
	static Long2IntOpenHashMap carved(Layout layout, List<BlockPos> surfaceAir) {
		Long2IntOpenHashMap out = new Long2IntOpenHashMap();
		out.defaultReturnValue(-1);
		for (BlockPos p : surfaceAir) {
			out.put(p.asLong(), 0);
		}
		for (Room r : layout.rooms) {
			for (int x = r.minX; x <= r.maxX; x++) {
				for (int z = r.minZ; z <= r.maxZ; z++) {
					for (int y = r.floorY + 1; y <= r.floorY + r.height; y++) {
						out.put(BlockPos.asLong(x, y, z), r.n);
					}
				}
			}
			if (r.tunnel != null) {
				for (Step s : r.tunnel) {
					for (int y = s.y + 1; y <= s.y + 4; y++) {
						out.put(BlockPos.asLong(s.x, y, s.z), r.n);
					}
				}
			}
		}
		return out;
	}

	private static float roll(long seed, int x, int y, int z, long salt) {
		return RandomSource.create(RandomSupport.mixStafford13(seed) ^ (x * 73428767L) ^ (z * 912931L) ^ (y * 2147483647L) ^ salt).nextFloat();
	}

	/** A wall block of floor n's room (n 1: the camp's rock). */
	private static BlockState wall(CampKind kind, Room r, float roll, int y) {
		if (r.n == 1) {
			return kind.rock(roll);
		}
		if (r.hall) {
			BlockState band = kind.hallBand();
			return band != null && y == r.floorY + 2 ? band : kind.ancientRock(roll);
		}
		return kind.oldRock(roll);
	}

	private static BlockState sealRock(CampKind kind, @Nullable Room r, float roll) {
		if (r == null || r.n == 1) {
			return kind.rock(roll);
		}
		BlockState state = r.hall ? kind.ancientRock(roll) : kind.oldRock(roll);
		return state.is(Blocks.BONE_BLOCK) ? kind.rock(roll) : state;
	}

	/** Builds this chunk's part of the rooms (room 1 too) and the lower tunnels; the surface tunnel is the piece's. */
	static void buildRooms(ClippedBuild b, Layout layout, CampKind kind, long seed) {
		for (Room r : layout.rooms) {
			room(b, r, kind, seed);
		}
	}

	/** The tunnels below room 1, then the seal round every carved cell, then each room's furnishing. */
	static void buildRest(ClippedBuild b, Layout layout, CampKind kind, long seed, Long2IntOpenHashMap carved, List<BlockPos> surfaceSteps, int sealTop) {
		for (Room r : layout.rooms) {
			if (r.tunnel != null) {
				tunnel(b, r, kind, seed);
			}
		}
		seal(b, layout, kind, seed, carved, surfaceSteps, sealTop);
		for (Room r : layout.rooms) {
			furnishings(b, r, kind, seed, r == layout.hall());
		}
	}

	private static void room(ClippedBuild b, Room r, CampKind kind, long seed) {
		Direction.Axis upAxis = r.up.getAxis();
		Direction.Axis beams = upAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		int cx = (r.minX + r.maxX) / 2;
		int cz = (r.minZ + r.maxZ) / 2;
		int ceiling = r.floorY + r.height + 1;
		for (int x = r.minX - 1; x <= r.maxX + 1; x++) {
			for (int z = r.minZ - 1; z <= r.maxZ + 1; z++) {
				if (!b.inside(x, r.floorY, z) && !b.inside(x, ceiling, z)) {
					continue;
				}
				boolean wall = !r.inside(x, z);
				float rollA = roll(seed, x, r.n, z, 0x900DL);
				float rollB = roll(seed, x, r.n, z, 0x900EL);
				BlockState floor = r.n == 1 ? fullBlock(kind.trodden(rollA)) : kind.deepFloor(rollA, r.hall);
				b.put(x, r.floorY, z, wall ? wall(kind, r, rollA, r.floorY) : floor);
				for (int y = r.floorY + 1; y < ceiling; y++) {
					b.put(x, y, z, wall ? wall(kind, r, roll(seed, x, y, z, 0x900FL), y) : Blocks.AIR.defaultBlockState());
				}
				BlockState top;
				int along = upAxis == Direction.Axis.X ? x - cx : z - cz;
				if (wall) {
					top = wall(kind, r, rollB, ceiling);
				} else if (r.n == 1) {
					top = Math.floorMod(along, 2) == 0 ? kind.log().trySetValue(RotatedPillarBlock.AXIS, beams) : kind.planks();
				} else if (!r.hall && Math.floorMod(along, 3) == 0) {
					top = kind.log().trySetValue(RotatedPillarBlock.AXIS, beams);
				} else {
					top = sealRock(kind, r, rollB);
				}
				b.put(x, ceiling, z, top);
			}
		}
	}

	/** A floor block mobs can't sink into: mud becomes packed mud. */
	static BlockState fullBlock(BlockState state) {
		return state.is(Blocks.MUD) ? Blocks.PACKED_MUD.defaultBlockState() : state;
	}

	private static void tunnel(ClippedBuild b, Room r, CampKind kind, long seed) {
		BlockState stairs = r.hall ? kind.hallStairs() : kind.stairs();
		for (Step s : r.tunnel) {
			if (s.cell == Cell.STAIR) {
				b.put(s.x, s.y, s.z, stairs.setValue(StairBlock.FACING, s.up));
			} else {
				BlockState floor = kind.deepFloor(roll(seed, s.x, s.y, s.z, 0x7E11L), r.hall);
				b.put(s.x, s.y, s.z, floor.getBlock() instanceof net.minecraft.world.level.block.FallingBlock ? sealRock(kind, r, 0.1F) : floor);
			}
			for (int y = s.y + 1; y <= s.y + 4; y++) {
				b.put(s.x, y, s.z, Blocks.AIR.defaultBlockState());
			}
		}
	}

	/**
	 * The rock shell: every cell next to a carved cell (and under every tunnel step and room floor) that isn't solid
	 * ground becomes rock (caves, water, plants, falling ground over air, spawners, light); lava near any carved cell too.
	 */
	private static void seal(ClippedBuild b, Layout layout, CampKind kind, long seed, Long2IntOpenHashMap carved, List<BlockPos> surfaceSteps, int sealTop) {
		LongOpenHashSet steps = new LongOpenHashSet();
		for (BlockPos p : surfaceSteps) {
			steps.add(p.asLong());
		}
		List<long[]> under = new ArrayList<>();
		for (Room r : layout.rooms) {
			if (r.tunnel != null) {
				for (Step s : r.tunnel) {
					steps.add(BlockPos.asLong(s.x, s.y, s.z));
					under.add(new long[] { BlockPos.asLong(s.x, s.y - 1, s.z), r.n });
				}
			}
			for (int x = r.minX; x <= r.maxX; x++) {
				for (int z = r.minZ; z <= r.maxZ; z++) {
					under.add(new long[] { BlockPos.asLong(x, r.floorY - 1, z), r.n });
				}
			}
		}
		for (BlockPos p : surfaceSteps) {
			if (p.getY() <= sealTop) {
				under.add(new long[] { p.below().asLong(), 1 });
			}
		}
		net.minecraft.world.level.WorldGenLevel level = b.level();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		var it = carved.long2IntEntrySet().fastIterator();
		while (it.hasNext()) {
			var e = it.next();
			long pos = e.getLongKey();
			int x = BlockPos.getX(pos);
			int y = BlockPos.getY(pos);
			int z = BlockPos.getZ(pos);
			int s = CampTuning.LAVA_SEAL;
			if (y > sealTop && e.getIntValue() == 0 || !b.inside(x - s, y, z - s) && !b.inside(x + s, y, z + s) && !b.inside(x - s, y, z + s) && !b.inside(x + s, y, z - s)) {
				continue; // the surface tunnel's open top, or too far from this chunk
			}
			Room room = room(layout, e.getIntValue());
			boolean boundary = false;
			for (Direction d : Direction.values()) {
				int nx = x + d.getStepX();
				int ny = y + d.getStepY();
				int nz = z + d.getStepZ();
				long n = BlockPos.asLong(nx, ny, nz);
				if (carved.containsKey(n)) {
					continue;
				}
				boundary = true;
				if (!b.inside(nx, ny, nz) || steps.contains(n)) {
					continue;
				}
				BlockState state = level.getBlockState(at.set(nx, ny, nz));
				if (leaky(state, d == Direction.UP)) {
					b.put(nx, ny, nz, sealRock(kind, room, roll(seed, nx, ny, nz, 0x5EA1L)));
				}
			}
			if (!boundary) {
				continue;
			}
			// lava a little further out
			for (int dx = -CampTuning.LAVA_SEAL; dx <= CampTuning.LAVA_SEAL; dx++) {
				for (int dy = -CampTuning.LAVA_SEAL; dy <= CampTuning.LAVA_SEAL; dy++) {
					for (int dz = -CampTuning.LAVA_SEAL; dz <= CampTuning.LAVA_SEAL; dz++) {
						if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= 1) {
							continue;
						}
						int nx = x + dx;
						int ny = y + dy;
						int nz = z + dz;
						if (!b.inside(nx, ny, nz)) {
							continue;
						}
						long n = BlockPos.asLong(nx, ny, nz);
						if (carved.containsKey(n) || steps.contains(n)) {
							continue;
						}
						if (level.getFluidState(at.set(nx, ny, nz)).is(net.minecraft.tags.FluidTags.LAVA)) {
							b.put(nx, ny, nz, sealRock(kind, room, 0.2F));
						}
					}
				}
			}
		}
		for (long[] u : under) {
			long pos = u[0];
			int x = BlockPos.getX(pos);
			int y = BlockPos.getY(pos);
			int z = BlockPos.getZ(pos);
			if (!b.inside(x, y, z) || carved.containsKey(pos) || steps.contains(pos)) {
				continue;
			}
			BlockState state = level.getBlockState(at.set(x, y, z));
			if (leaky(state, false)) {
				b.put(x, y, z, sealRock(kind, room(layout, (int) u[1]), roll(seed, x, y, z, 0x5EA2L)));
			}
		}
	}

	private static @Nullable Room room(Layout layout, int n) {
		for (Room r : layout.rooms) {
			if (r.n == n) {
				return r;
			}
		}
		return null;
	}

	/** Whether a shell cell lets something in: not solid (caves, plants), fluid, light, a spawner, or falling ground over air. */
	private static boolean leaky(BlockState state, boolean overAir) {
		if (state.isAir() || !state.getFluidState().isEmpty() || state.getLightEmission() > 0 || state.is(Blocks.SPAWNER)
				|| state.getBlock() instanceof net.minecraft.world.level.block.PointedDripstoneBlock) {
			return true;
		}
		if (overAir && state.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
			return true;
		}
		return CampTuning.SEAL_CAVES && !state.isSolid();
	}

	/** Cobwebs, bones, chains, roots and carpets; the banner, the chest, the hall's dais and pillars, room 1's bedrolls. */
	private static void furnishings(ClippedBuild b, Room r, CampKind kind, long seed, boolean deepest) {
		List<int[]> fronts = r.doorFronts();
		int top = r.floorY + r.height;
		BlockPos bannerFloor = r.banner.atY(r.floorY + 1);
		BlockPos bannerFront = r.bannerFront();
		java.util.Set<Long> kept = new java.util.HashSet<>();
		kept.add(r.chest.asLong());
		kept.add(bannerFloor.asLong());
		kept.add(bannerFront.asLong());
		for (BlockPos p : r.dais) {
			kept.add(p.asLong());
			kept.add(p.relative(r.bannerWall.getOpposite()).asLong());
		}
		for (int[] c : r.pillars) {
			kept.add(BlockPos.asLong(c[0], r.floorY + 1, c[1]));
		}
		for (int[] c : r.bedrolls) {
			kept.add(BlockPos.asLong(c[0], r.floorY + 1, c[1]));
		}
		for (int[] c : fronts) {
			kept.add(BlockPos.asLong(c[0], r.floorY + 1, c[1]));
		}
		kept.add(r.spot().asLong());
		if (deepest) {
			kept.add(r.leaderSpot().asLong());
		}
		float bones = r.n == 1 ? 0.06F : r.hall ? 0.06F : 0.08F;
		int chains = r.n >= 2 && !r.hall ? 1 + (int) (roll(seed, r.n, 0, 0, 0xC4A1L) * 2.0F) : 0;
		for (int x = r.minX; x <= r.maxX; x++) {
			for (int z = r.minZ; z <= r.maxZ; z++) {
				float roll = roll(seed, x, r.n, z, 0xC1A7L);
				float roll2 = roll(seed, x, r.n, z, 0xC1A8L);
				boolean pillar = contains(r.pillars, x, z);
				boolean doorColumn = contains(fronts, x, z);
				boolean bannerColumn = x == r.banner.getX() && z == r.banner.getZ();
				// the top air row: cobwebs and roots
				if (!pillar && !bannerColumn && !doorColumn) {
					if (r.corner(x, z) && !r.hall && roll < 0.7F || r.edge(x, z) && r.n >= 2 && roll2 < 0.1F) {
						b.put(x, top, z, Blocks.COBWEB.defaultBlockState());
					} else if (kind.roots() && r.n >= 2 && roll2 > 0.88F) {
						b.put(x, top, z, Blocks.HANGING_ROOTS.defaultBlockState());
					}
				}
				// the floor: bones along the walls, chains, moss
				long cell = BlockPos.asLong(x, r.floorY + 1, z);
				if (kept.contains(cell) || pillar) {
					continue;
				}
				if (r.edge(x, z) && !r.byDoorWall(x, z) && !r.corner(x, z) && roll < bones) {
					b.put(x, r.floorY + 1, z, Blocks.BONE_BLOCK.defaultBlockState());
				} else if (chains > 0 && r.edge(x, z) && !r.byDoorWall(x, z) && roll > 0.85F
						&& Math.floorMod(r.up.getAxis() == Direction.Axis.X ? x - (r.minX + r.maxX) / 2 : z - (r.minZ + r.maxZ) / 2, 3) == 0) {
					BlockState chain = Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
					b.put(x, top, z, chain);
					if (roll2 < 0.5F) {
						b.put(x, top - 1, z, chain);
					}
					chains--;
				} else if (kind == CampKind.BOGGED && r.n >= 2 && !r.hall && roll2 < 0.1F) {
					b.put(x, r.floorY + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
				}
			}
		}
		for (int[] c : r.pillars) {
			for (int y = r.floorY + 1; y <= top; y++) {
				b.put(c[0], y, c[1], Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
			}
		}
		boolean grey = roll(seed, r.n, 1, 1, 0xBEDL) < 0.5F;
		for (int[] c : r.bedrolls) {
			b.put(c[0], r.floorY + 1, c[1], Blocks.CARPET.pick(grey ? net.minecraft.world.item.DyeColor.GRAY : net.minecraft.world.item.DyeColor.BROWN).defaultBlockState());
		}
		Direction into = r.bannerWall.getOpposite();
		int skullRotation = RotationSegment.convertToSegment(into);
		if (!r.dais.isEmpty()) {
			for (int i = 0; i < r.dais.size(); i++) {
				BlockPos p = r.dais.get(i);
				b.put(p.getX(), p.getY(), p.getZ(), kind.hallSlab().setValue(SlabBlock.TYPE, i == 1 ? SlabType.DOUBLE : SlabType.BOTTOM));
			}
			BlockPos middle = r.dais.get(1).above();
			b.put(middle.getX(), middle.getY(), middle.getZ(), kind.skull().setValue(SkullBlock.ROTATION, skullRotation));
		} else if (r.n >= 2 || deepest) {
			b.put(bannerFloor.getX(), bannerFloor.getY(), bannerFloor.getZ(), kind.skull().setValue(SkullBlock.ROTATION, skullRotation));
		}
		// the banner on its wall, the chest in its corner
		if (b.inside(r.banner.getX(), r.banner.getY(), r.banner.getZ())) {
			b.put(r.banner.getX(), r.banner.getY(), r.banner.getZ(), CampBanners.wall(kind).defaultBlockState().setValue(WallBannerBlock.FACING, into));
			if (b.level() instanceof net.minecraft.world.level.WorldGenLevel level) {
				CampBanners.paint(level.getBlockEntity(r.banner), kind, level.registryAccess());
			}
		}
		if (b.inside(r.chest.getX(), r.chest.getY(), r.chest.getZ())) {
			b.put(r.chest.getX(), r.chest.getY(), r.chest.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, into));
			RandomizableContainer.setBlockEntityLootTable(b.level(), RandomSource.create(RandomSupport.mixStafford13(seed) ^ 0x500DL ^ r.n), r.chest,
					kind.floorLoot(r.n, deepest));
		}
	}
}
