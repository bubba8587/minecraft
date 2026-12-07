// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Aerial ring course plans: a launch on a mountainside, a spline out into open air, rings along it facing the path. */
public final class GlideCourse {
	/** Spline samples per course. */
	private static final int SAMPLES = 400;

	private GlideCourse() {
	}

	/** Octant 0 to 7 as a horizontal unit vector: 0 south, then clockwise seen from above (yaw order: south, south-west, west...). */
	public static Vec3 dir(int octant) {
		double yaw = Math.toRadians(octant * 45.0);
		return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
	}

	/** The octant nearest a horizontal direction. */
	public static int octant(double dx, double dz) {
		return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0), 8);
	}

	/** A course ring's facing octant: the path's direction through it, read from its neighbours. */
	public static int axis(List<BlockPos> rings, int i) {
		BlockPos a = rings.get(Math.max(0, i - 1));
		BlockPos b = rings.get(Math.min(rings.size() - 1, i + 1));
		return octant(b.getX() - a.getX(), b.getZ() - a.getZ());
	}

	/** The facing octant of the course ring centred at {@code ring}, or -1 if it isn't one of {@code rings}. */
	public static int axis(List<BlockPos> rings, BlockPos ring) {
		int i = rings.indexOf(ring);
		return i < 0 ? -1 : axis(rings, i);
	}

	/** A course for the start chunk: ring centres, launch first, or null with no launch or too few rings (specs/wanderings). */
	public static @Nullable List<BlockPos> plan(Plans.Terrain t, RandomSource random, ChunkPos chunk) {
		Vec3 h = dir(random.nextInt(8));
		int midX = chunk.getMiddleBlockX();
		int midZ = chunk.getMiddleBlockZ();
		BlockPos launch = null;
		for (int back = WanderingsTuning.GLIDE_COURSE_LAUNCH_BACK_MIN; back <= WanderingsTuning.GLIDE_COURSE_LAUNCH_BACK_MAX && launch == null; back += 8) {
			int x = (int) Math.floor(midX - h.x * back);
			int z = (int) Math.floor(midZ - h.z * back);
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
		int count = WanderingsTuning.GLIDE_COURSE_MIN_RINGS + random.nextInt(WanderingsTuning.GLIDE_COURSE_MAX_RINGS - WanderingsTuning.GLIDE_COURSE_MIN_RINGS + 1);
		int spacing = WanderingsTuning.GLIDE_COURSE_SPACING_MIN + random.nextInt(WanderingsTuning.GLIDE_COURSE_SPACING_MAX - WanderingsTuning.GLIDE_COURSE_SPACING_MIN + 1);
		double bend = Math.toRadians(random.nextInt(2 * WanderingsTuning.GLIDE_COURSE_BEND_MAX + 1) - WanderingsTuning.GLIDE_COURSE_BEND_MAX);
		double wiggle = Math.toRadians(random.nextInt(2 * WanderingsTuning.GLIDE_COURSE_WIGGLE_MAX + 1) - WanderingsTuning.GLIDE_COURSE_WIGGLE_MAX);
		double rise = random.nextInt(2 * WanderingsTuning.GLIDE_COURSE_RISE_MAX + 1) - WanderingsTuning.GLIDE_COURSE_RISE_MAX;
		double bump = random.nextInt(2 * WanderingsTuning.GLIDE_COURSE_BUMP_MAX + 1) - WanderingsTuning.GLIDE_COURSE_BUMP_MAX;
		double length = spacing * (count - 1);
		// Cubic Bezier: leaves along h (turned by the wiggle), arrives turned by the bend.
		Vec3 p0 = new Vec3(launch.getX() + 0.5, 0, launch.getZ() + 0.5);
		Vec3 p1 = p0.add(turn(h, wiggle).scale(length / 3));
		Vec3 p3 = p0.add(turn(h, bend / 2).scale(length * 0.9));
		Vec3 p2 = p3.subtract(turn(h, bend).scale(length / 3));
		List<BlockPos> rings = new ArrayList<>();
		rings.add(launch);
		Vec3 prev = p0;
		double arc = 0;
		double nextCheck = WanderingsTuning.GLIDE_COURSE_LAUNCH_LOOK;
		int lift = 0;
		for (int n = 1; n <= SAMPLES && rings.size() < count; n++) {
			double f = n / (double) SAMPLES;
			Vec3 p = bezier(p0, p1, p2, p3, f);
			Vec3 tangent = p.subtract(prev);
			arc += tangent.length();
			prev = p;
			double y = launch.getY() + rise * f * f * (3 - 2 * f) + bump * Math.sin(Math.PI * f);
			if (arc >= nextCheck) {
				nextCheck += 4;
				lift = Math.max(lift, t.surface((int) Math.floor(p.x), (int) Math.floor(p.z)) + WanderingsTuning.GLIDE_COURSE_PATH_CLEARANCE - (int) Math.floor(y));
			}
			if (arc < spacing * rings.size()) {
				continue;
			}
			Vec3 side = dir(octant(tangent.x, tangent.z)).yRot((float) (Math.PI / 2));
			int ground = 0;
			for (int s = -3; s <= 3; s += 3) {
				ground = Math.max(ground, t.surface((int) Math.floor(p.x + side.x * s), (int) Math.floor(p.z + side.z * s)));
			}
			BlockPos ring = BlockPos.containing(p.x, Math.max(Math.floor(y) + Math.max(0, lift), ground + 3 + WanderingsTuning.GLIDE_COURSE_CLEARANCE), p.z);
			if (Math.abs((ring.getX() >> 4) - chunk.x()) > WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS
					|| Math.abs((ring.getZ() >> 4) - chunk.z()) > WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS) {
				break;
			}
			rings.add(ring);
			lift = 0;
		}
		return rings.size() < WanderingsTuning.GLIDE_COURSE_MIN_RINGS ? null : List.copyOf(rings);
	}

	private static Vec3 turn(Vec3 v, double radians) {
		return v.yRot((float) radians);
	}

	private static Vec3 bezier(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
		double u = 1 - t;
		return p0.scale(u * u * u).add(p1.scale(3 * u * u * t)).add(p2.scale(3 * u * t * t)).add(p3.scale(t * t * t));
	}
}
