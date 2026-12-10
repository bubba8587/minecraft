// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Aerial ring course plans: a launch on a mountainside, then maneuvers (carves, hairpins, verticals, dives), a ring at each node. */
public final class GlideCourse {
	/** The facing of a ring that lies flat, flown up or down through. */
	public static final int VERTICAL = 8;
	/** Tries for a maneuver that keeps in reach and clear of earlier rings, before the course ends. */
	private static final int TRIES = 8;

	private enum Move {
		CARVE, STRAIGHT, HAIRPIN, VERTICAL, DIVE, CLIMB
	}

	private GlideCourse() {
	}

	/** The first tilted facing: TILTED + 2 * octant, plus 1 tilted down (flown through climbing or diving at 45 degrees). */
	public static final int TILTED = 9;

	/** A tilted facing: octant {@code octant}, tipped 45 degrees up or {@code down}. */
	public static int tilted(int octant, boolean down) {
		return TILTED + 2 * octant + (down ? 1 : 0);
	}

	/** Whether a facing is tilted (and, for one, which octant it leans toward and whether down). */
	public static boolean isTilted(int facing) {
		return facing >= TILTED;
	}

	/** A facing as a unit vector: octants 0 to 7 (0 south, clockwise seen from above), VERTICAL (up), or tilted 45 degrees. */
	public static Vec3 dir(int facing) {
		if (facing == VERTICAL) {
			return new Vec3(0, 1, 0);
		}
		if (isTilted(facing)) {
			Vec3 h = dir((facing - TILTED) / 2);
			double c = Math.sqrt(0.5);
			return new Vec3(h.x * c, (facing - TILTED) % 2 == 1 ? -c : c, h.z * c);
		}
		double yaw = Math.toRadians(facing * 45.0);
		return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
	}

	/** The octant nearest a horizontal direction. */
	public static int octant(double dx, double dz) {
		return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0), 8);
	}

	/** A course ring's facing: the path's direction through it, from its neighbours; tilted from 22.5 degrees of pitch, VERTICAL past 67.5. */
	public static int axis(List<BlockPos> rings, int i) {
		BlockPos a = rings.get(Math.max(0, i - 1));
		BlockPos b = rings.get(Math.min(rings.size() - 1, i + 1));
		double dx = b.getX() - a.getX();
		double dy = b.getY() - a.getY();
		double dz = b.getZ() - a.getZ();
		double pitch = Math.toDegrees(Math.atan2(Math.abs(dy), Math.hypot(dx, dz)));
		return pitch > 67.5 ? VERTICAL : pitch > 22.5 ? tilted(octant(dx, dz), dy < 0) : octant(dx, dz);
	}

	/** The facing of the course ring centred at {@code ring}, or -1 if it isn't one of {@code rings}. */
	public static int axis(List<BlockPos> rings, BlockPos ring) {
		int i = rings.indexOf(ring);
		return i < 0 ? -1 : axis(rings, i);
	}

	/** A course for the start chunk: ring centres, launch first, or null with no launch or too few rings (specs/wanderings/structures.md). */
	public static @Nullable List<BlockPos> plan(Plans.Terrain t, RandomSource random, ChunkPos chunk) {
		Course course = planCourse(t, random, chunk);
		return course == null ? null : course.rings();
	}

	/** A planned course: its rings, launch first, and where the launch stood before it slid ({@link #slide}). */
	public record Course(List<BlockPos> rings, BlockPos firstSpot) {
	}

	/** {@link #plan}, keeping where the launch ring was first found. */
	public static @Nullable Course planCourse(Plans.Terrain t, RandomSource random, ChunkPos chunk) {
		Vec3 h = dir(random.nextInt(8));
		int midX = chunk.getMiddleBlockX();
		int midZ = chunk.getMiddleBlockZ();
		BlockPos launch = null;
		for (int back = WanderingsTuning.GLIDE_COURSE_LAUNCH_BACK_MIN; back <= WanderingsTuning.GLIDE_COURSE_LAUNCH_BACK_MAX && launch == null; back += 8) {
			int x = (int) Math.floor(midX - h.x * back);
			int z = (int) Math.floor(midZ - h.z * back);
			if (t.rough(x, z) + WanderingsTuning.ROUGH_SLACK < WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y) {
				continue;
			}
			int y = t.surface(x, z);
			if (y < WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y || t.floor(x, z) < y) {
				continue;
			}
			int look = WanderingsTuning.GLIDE_COURSE_LAUNCH_LOOK;
			if (y - t.surface((int) Math.floor(x + h.x * look), (int) Math.floor(z + h.z * look)) >= WanderingsTuning.GLIDE_COURSE_LAUNCH_DROP) {
				launch = new BlockPos(x, y + 3, z);
			}
		}
		if (launch == null) {
			return null;
		}
		BlockPos firstSpot = launch;
		launch = slide(t, launch, h.x, h.z, (x, y, z) -> y >= WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y && t.floor(x, z) >= y
				&& y - t.surface((int) Math.floor(x + h.x * WanderingsTuning.GLIDE_COURSE_LAUNCH_LOOK), (int) Math.floor(z + h.z * WanderingsTuning.GLIDE_COURSE_LAUNCH_LOOK))
				>= WanderingsTuning.GLIDE_COURSE_LAUNCH_DROP);
		int count = between(random, WanderingsTuning.GLIDE_COURSE_MIN_RINGS, WanderingsTuning.GLIDE_COURSE_MAX_RINGS);
		List<BlockPos> rings = new ArrayList<>();
		rings.add(launch);
		double yaw = Math.atan2(h.z, h.x);
		// Off the mountainside first: straight out, level.
		IntBinaryOperator rough = t::rough;
		BlockPos first = fit(rough, rings, step(Vec3.atCenterOf(launch), yaw, WanderingsTuning.GLIDE_LEG_MIN, 0), chunk);
		if (first == null) {
			return null;
		}
		rings.add(first);
		while (rings.size() < count) {
			List<BlockPos> placed = null;
			double newYaw = yaw;
			for (int tryNo = 0; tryNo < TRIES && placed == null; tryNo++) {
				Vec3 p = Vec3.atCenterOf(rings.getLast());
				newYaw = tryNo < TRIES / 2 ? yaw : towardCentre(p, midX, midZ, random);
				List<Vec3> legs = new ArrayList<>();
				switch (move(random)) {
					case CARVE -> {
						newYaw += sign(random) * Math.toRadians(between(random, WanderingsTuning.GLIDE_CARVE_TURN_MIN, WanderingsTuning.GLIDE_CARVE_TURN_MAX));
						legs.add(step(p, newYaw, between(random, WanderingsTuning.GLIDE_LEG_MIN, WanderingsTuning.GLIDE_LEG_MAX),
								between(random, -WanderingsTuning.GLIDE_LEG_DY, WanderingsTuning.GLIDE_LEG_DY)));
					}
					case STRAIGHT -> legs.add(step(p, newYaw, between(random, WanderingsTuning.GLIDE_LEG_MIN, WanderingsTuning.GLIDE_LEG_MAX),
							between(random, -WanderingsTuning.GLIDE_LEG_DY / 2, WanderingsTuning.GLIDE_LEG_DY / 2)));
					case HAIRPIN -> {
						double turn = sign(random);
						for (int k = 0; k < 2; k++) {
							newYaw += turn * Math.toRadians(between(random, WanderingsTuning.GLIDE_HAIRPIN_TURN_MIN, WanderingsTuning.GLIDE_HAIRPIN_TURN_MAX));
							p = step(p, newYaw, WanderingsTuning.GLIDE_HAIRPIN_LEG, 0);
							legs.add(p);
						}
					}
					case VERTICAL -> {
						double up = sign(random);
						for (int k = 0; k < 2; k++) {
							p = step(p, newYaw, WanderingsTuning.GLIDE_VERTICAL_FORWARD,
									up * between(random, WanderingsTuning.GLIDE_VERTICAL_RISE_MIN, WanderingsTuning.GLIDE_VERTICAL_RISE_MAX));
							legs.add(p);
						}
					}
					case DIVE -> {
						for (int k = 0; k < 2; k++) {
							p = step(p, newYaw, WanderingsTuning.GLIDE_DIVE_LEG,
									-between(random, WanderingsTuning.GLIDE_DIVE_DROP_MIN, WanderingsTuning.GLIDE_DIVE_DROP_MAX));
							legs.add(p);
						}
					}
					case CLIMB -> {
						for (int k = 0; k < 2; k++) {
							p = step(p, newYaw, WanderingsTuning.GLIDE_CLIMB_LEG,
									between(random, WanderingsTuning.GLIDE_CLIMB_RISE_MIN, WanderingsTuning.GLIDE_CLIMB_RISE_MAX));
							legs.add(p);
						}
					}
				}
				placed = new ArrayList<>(rings);
				for (Vec3 leg : legs) {
					BlockPos ring = fit(rough, placed, leg, chunk);
					if (ring == null) {
						placed = null;
						break;
					}
					placed.add(ring);
				}
				if (placed != null && !flyable(placed)) {
					placed = null;
				}
			}
			if (placed == null) {
				break;
			}
			rings.clear();
			rings.addAll(placed);
			yaw = newYaw;
		}
		while (rings.size() > count) {
			rings.removeLast();
		}
		if (rings.size() < WanderingsTuning.GLIDE_COURSE_MIN_RINGS) {
			return null;
		}
		// Settle on exact ground
		List<BlockPos> settled = new ArrayList<>();
		settled.add(launch);
		for (int i = 1; i < rings.size(); i++) {
			BlockPos ring = fit(t::surface, settled, Vec3.atCenterOf(rings.get(i)), chunk);
			if (ring == null) {
				break;
			}
			settled.add(ring);
			if (!flyable(settled)) {
				settled.removeLast();
				break;
			}
		}
		return settled.size() < WanderingsTuning.GLIDE_COURSE_MIN_RINGS ? null : new Course(List.copyOf(settled), firstSpot);
	}

	/** A spot test for a slid ring: its column and surface height. */
	public interface Footing {
		boolean ok(int x, int y, int z);
	}

	/** A grounded ring slid forward along (fx, fz) to the first spot still {@code ok} with a {@link #runway}, else where it was. */
	public static BlockPos slide(Plans.Terrain t, BlockPos ring, double fx, double fz, Footing ok) {
		double len = Math.hypot(fx, fz);
		double ux = fx / len;
		double uz = fz / len;
		for (int s = 0; s <= WanderingsTuning.GLIDE_LAUNCH_SLIDE; s++) {
			int x = (int) Math.floor(ring.getX() + 0.5 + ux * s);
			int z = (int) Math.floor(ring.getZ() + 0.5 + uz * s);
			int y = t.surface(x, z);
			if ((s == 0 || ok.ok(x, y, z)) && runway(t, x, y, z, ux, uz)) {
				return s == 0 ? ring : new BlockPos(x, y + 3, z);
			}
		}
		return ring;
	}

	/** Whether the ground over the GLIDE_LAUNCH_RUNWAY blocks behind a ring footed at y rises at most 1 per block. */
	public static boolean runway(Plans.Terrain t, int x, int y, int z, double ux, double uz) {
		for (int k = 1; k <= WanderingsTuning.GLIDE_LAUNCH_RUNWAY; k++) {
			if (t.surface((int) Math.floor(x + 0.5 - ux * k), (int) Math.floor(z + 0.5 - uz * k)) > y + k) {
				return false;
			}
		}
		return true;
	}

	/** Whether an elytra can fly the rings in order: round steep legs, no level heading turns past 90 degrees (specs/wanderings/structures.md). */
	static boolean flyable(List<BlockPos> rings) {
		int n = rings.size() - 1;
		for (int i = 0; i < n; i++) {
			if (!steep(rings, i) || i > 0 && steep(rings, i - 1)) {
				continue;
			}
			int end = i;
			while (end + 1 < n && steep(rings, end + 1)) {
				end++;
			}
			for (int a = Math.max(0, i - 1); a <= Math.min(n - 1, end + 1); a++) {
				for (int b = a + 1; b <= Math.min(n - 1, end + 1); b++) {
					BlockPos a0 = rings.get(a);
					BlockPos a1 = rings.get(a + 1);
					BlockPos b0 = rings.get(b);
					BlockPos b1 = rings.get(b + 1);
					double ax = a1.getX() - a0.getX();
					double az = a1.getZ() - a0.getZ();
					double bx = b1.getX() - b0.getX();
					double bz = b1.getZ() - b0.getZ();
					if (Math.hypot(ax, az) >= 1.0 && Math.hypot(bx, bz) >= 1.0 && ax * bx + az * bz < 0.0) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** Whether the leg from ring {@code i} to the next climbs or dives past 60 degrees. */
	private static boolean steep(List<BlockPos> rings, int i) {
		BlockPos a = rings.get(i);
		BlockPos b = rings.get(i + 1);
		return Math.abs(b.getY() - a.getY()) > Math.sqrt(3) * Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
	}

	/**
	 * A ring at this spot lifted clear of the ground under it and the path to it ({@code ground} heights), or null out of reach, too
	 * high or too near another ring.
	 */
	private static @Nullable BlockPos fit(IntBinaryOperator groundAt, List<BlockPos> rings, Vec3 at, ChunkPos chunk) {
		Vec3 from = Vec3.atCenterOf(rings.getLast());
		double lift = 0;
		int steps = Math.max(1, (int) Math.ceil(from.distanceTo(at) / 4));
		for (int n = 1; n <= steps; n++) {
			Vec3 p = from.lerp(at, n / (double) steps);
			lift = Math.max(lift, groundAt.applyAsInt((int) Math.floor(p.x), (int) Math.floor(p.z)) + WanderingsTuning.GLIDE_COURSE_PATH_CLEARANCE - p.y);
		}
		int ground = Integer.MIN_VALUE;
		for (int dx = -3; dx <= 3; dx += 3) {
			for (int dz = -3; dz <= 3; dz += 3) {
				ground = Math.max(ground, groundAt.applyAsInt((int) Math.floor(at.x) + dx, (int) Math.floor(at.z) + dz));
			}
		}
		BlockPos ring = BlockPos.containing(at.x, Math.max(at.y + lift, ground + 3 + WanderingsTuning.GLIDE_COURSE_CLEARANCE), at.z);
		if (ring.getY() > WanderingsTuning.GLIDE_RING_MAX_Y
				|| Math.abs((ring.getX() >> 4) - chunk.x()) > WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS
				|| Math.abs((ring.getZ() >> 4) - chunk.z()) > WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS) {
			return null;
		}
		for (BlockPos other : rings) {
			if (other.distSqr(ring) < WanderingsTuning.GLIDE_RING_GAP_MIN * WanderingsTuning.GLIDE_RING_GAP_MIN) {
				return null;
			}
		}
		return ring;
	}

	private static Move move(RandomSource random) {
		int[] w = {WanderingsTuning.GLIDE_CARVE_WEIGHT, WanderingsTuning.GLIDE_STRAIGHT_WEIGHT, WanderingsTuning.GLIDE_HAIRPIN_WEIGHT,
				WanderingsTuning.GLIDE_VERTICAL_WEIGHT, WanderingsTuning.GLIDE_DIVE_WEIGHT, WanderingsTuning.GLIDE_CLIMB_WEIGHT};
		int roll = random.nextInt(java.util.Arrays.stream(w).sum());
		for (int i = 0; i < w.length; i++) {
			roll -= w[i];
			if (roll < 0) {
				return Move.values()[i];
			}
		}
		return Move.CARVE;
	}

	/** A yaw from here toward the start chunk's middle, give or take 30 degrees. */
	private static double towardCentre(Vec3 p, int midX, int midZ, RandomSource random) {
		return Math.atan2(midZ - p.z, midX - p.x) + Math.toRadians(between(random, -30, 30));
	}

	private static Vec3 step(Vec3 p, double yaw, double forward, double dy) {
		return p.add(Math.cos(yaw) * forward, dy, Math.sin(yaw) * forward);
	}

	private static int between(RandomSource random, int min, int max) {
		return min + random.nextInt(max - min + 1);
	}

	private static double sign(RandomSource random) {
		return random.nextBoolean() ? 1 : -1;
	}
}
