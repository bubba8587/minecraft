// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.IntBinaryOperator;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Unit tests: aerial ring course plans on made-up terrain. */
class GlideCourseTest {
	private static final ChunkPos CHUNK = new ChunkPos(0, 0);

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Plans.Terrain dry(IntBinaryOperator height) {
		return new Plans.Terrain() {
			@Override
			public int surface(int x, int z) {
				return height.applyAsInt(x, z);
			}

			@Override
			public int floor(int x, int z) {
				return height.applyAsInt(x, z);
			}

			@Override
			public boolean open(int x, int y, int z) {
				return true;
			}
		};
	}

	/** A bowl: a valley floor at 70 within 30 blocks of (px, pz), the ground rising 1 per block beyond. */
	private static IntBinaryOperator bowl(int px, int pz) {
		return (x, z) -> 70 + Math.max(0, (int) Math.sqrt((double) (x - px) * (x - px) + (double) (z - pz) * (z - pz)) - 30);
	}

	@Test
	void octantsRoundTrip() {
		for (int o = 0; o < 8; o++) {
			var d = GlideCourse.dir(o);
			assertEquals(o, GlideCourse.octant(d.x, d.z));
		}
		assertEquals(0, GlideCourse.octant(0, 1), "south");
		assertEquals(6, GlideCourse.octant(1, 0), "east");
		assertEquals(5, GlideCourse.octant(1, -1), "north-east");
	}

	/**
	 * An elytra pitches only between straight down and straight up: round a steep leg (past 60 degrees), the level headings
	 * of the legs before, through and after it stay within 90 degrees, so no course asks the player to lean back over the top.
	 */
	@Test
	void noCourseAsksTheFlyerToLeanBackOverAClimbOrDive() {
		Plans.Terrain t = dry(bowl(8, 8));
		int steep = 0;
		java.util.List<String> bad = new java.util.ArrayList<>();
		for (int seed = 0; seed < 400; seed++) {
			List<BlockPos> rings = GlideCourse.plan(t, RandomSource.create(seed), CHUNK);
			if (rings == null) {
				continue;
			}
			int n = rings.size() - 1;
			double[] dx = new double[n];
			double[] dy = new double[n];
			double[] dz = new double[n];
			boolean[] isSteep = new boolean[n];
			for (int i = 0; i < n; i++) {
				dx[i] = rings.get(i + 1).getX() - rings.get(i).getX();
				dy[i] = rings.get(i + 1).getY() - rings.get(i).getY();
				dz[i] = rings.get(i + 1).getZ() - rings.get(i).getZ();
				isSteep[i] = Math.abs(dy[i]) > Math.sqrt(3) * Math.hypot(dx[i], dz[i]);
			}
			for (int i = 0; i < n; i++) {
				if (!isSteep[i] || i > 0 && isSteep[i - 1]) {
					continue;
				}
				steep++;
				int end = i;
				while (end + 1 < n && isSteep[end + 1]) {
					end++;
				}
				java.util.List<Integer> window = new java.util.ArrayList<>();
				for (int k = Math.max(0, i - 1); k <= Math.min(n - 1, end + 1); k++) {
					if (Math.hypot(dx[k], dz[k]) >= 1.0) {
						window.add(k);
					}
				}
				for (int a = 0; a < window.size(); a++) {
					for (int b = a + 1; b < window.size(); b++) {
						int ka = window.get(a);
						int kb = window.get(b);
						double cos = (dx[ka] * dx[kb] + dz[ka] * dz[kb]) / (Math.hypot(dx[ka], dz[ka]) * Math.hypot(dx[kb], dz[kb]));
						if (cos < -1.0E-9) {
							bad.add("seed " + seed + ": legs " + ka + " and " + kb + " round the steep leg " + i + " turn " + Math.round(Math.toDegrees(Math.acos(cos))) + " degrees");
						}
					}
				}
			}
		}
		assertTrue(steep > 0, "no course had a climb or dive steep enough to check");
		assertTrue(bad.isEmpty(), bad.size() + " lean-backs, e.g. " + bad.subList(0, Math.min(6, bad.size())));
	}

	/**
	 * On a terraced mountain (shelves 6 deep, risers 5 high) a launch ring slides forward onto a shelf where the slope behind
	 * it doesn't climb into its opening (at most 1 up per block over the 4 blocks behind its foot), without losing courses.
	 */
	@Test
	void launchRingsHaveRoomBehindThem() {
		IntBinaryOperator h = (x, z) -> 70 + 5 * (Math.max(0, (int) Math.sqrt((double) (x - 8) * (x - 8) + (double) (z - 8) * (z - 8)) - 30) / 6);
		Plans.Terrain t = dry(h);
		int courses = 0;
		int blocked = 0;
		for (int seed = 0; seed < 400; seed++) {
			List<BlockPos> rings = GlideCourse.plan(t, RandomSource.create(seed), CHUNK);
			if (rings == null) {
				continue;
			}
			courses++;
			BlockPos launch = rings.getFirst();
			BlockPos next = rings.get(1);
			double dx = next.getX() - launch.getX();
			double dz = next.getZ() - launch.getZ();
			double len = Math.hypot(dx, dz);
			int foot = launch.getY() - 3;
			for (int k = 1; k <= WanderingsTuning.GLIDE_LAUNCH_RUNWAY; k++) {
				if (h.applyAsInt((int) Math.floor(launch.getX() + 0.5 - dx / len * k), (int) Math.floor(launch.getZ() + 0.5 - dz / len * k)) > foot + k) {
					blocked++;
					break;
				}
			}
		}
		System.out.println("[launch-runway] " + courses + " courses, " + blocked + " with the slope behind climbing into the ring");
		assertTrue(courses > 20, "courses " + courses);
		assertTrue(blocked * 10 <= courses, blocked + " of " + courses + " launch rings have the mountain in their back");
	}

	/** Across many courses every kind of ring is flown: level square and diagonal, tilted up and down (square and diagonal), and flat. */
	@Test
	void coursesFlyEveryKindOfRing() {
		Plans.Terrain t = dry(bowl(8, 8));
		java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
		for (int seed = 0; seed < 400; seed++) {
			List<BlockPos> rings = GlideCourse.plan(t, RandomSource.create(seed), CHUNK);
			if (rings == null) {
				continue;
			}
			for (int i = 0; i < rings.size(); i++) {
				int o = GlideCourse.axis(rings, i);
				String kind;
				if (o == GlideCourse.VERTICAL) {
					kind = "flat";
				} else if (GlideCourse.isTilted(o)) {
					int oct = (o - GlideCourse.TILTED) / 2;
					kind = "tilted " + ((o - GlideCourse.TILTED) % 2 == 1 ? "down" : "up") + (oct % 2 == 1 ? " diagonal" : " square");
				} else {
					kind = "level" + (o % 2 == 1 ? " diagonal" : " square");
				}
				kinds.merge(kind, 1, Integer::sum);
			}
		}
		System.out.println("[ring-kinds] " + kinds);
		for (String kind : List.of("level square", "level diagonal", "tilted up square", "tilted up diagonal", "tilted down square", "tilted down diagonal", "flat")) {
			assertTrue(kinds.getOrDefault(kind, 0) > 0, "no " + kind + " ring in 400 courses: " + kinds);
		}
	}

	@Test
	void flatLowlandHasNoLaunch() {
		for (int seed = 0; seed < 50; seed++) {
			assertNull(GlideCourse.plan(dry((x, z) -> 70), RandomSource.create(seed), CHUNK));
		}
	}

	/**
	 * Over many rolls in a mountain bowl: every course launches on the ground up high, keeps its rings apart, in reach and
	 * clear of the ground; across them some rings face diagonals, some lie flat (verticals), some sit higher than the one
	 * before and some courses turn round past 120 degrees.
	 */
	@Test
	void coursesFlyOffAMountainside() {
		IntBinaryOperator h = bowl(8, 8);
		Plans.Terrain t = dry(h);
		int courses = 0;
		boolean diagonal = false;
		boolean vertical = false;
		boolean higher = false;
		boolean turned = false;
		for (int seed = 0; seed < 400; seed++) {
			List<BlockPos> rings = GlideCourse.plan(t, RandomSource.create(seed), CHUNK);
			if (rings == null) {
				continue;
			}
			courses++;
			assertTrue(rings.size() >= WanderingsTuning.GLIDE_COURSE_MIN_RINGS && rings.size() <= WanderingsTuning.GLIDE_COURSE_MAX_RINGS, "rings " + rings.size());
			BlockPos launch = rings.getFirst();
			assertTrue(launch.getY() - 3 >= WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y, "launch at " + launch);
			assertEquals(launch.getY() - 3, h.applyAsInt(launch.getX(), launch.getZ()), "the launch ring stands on the ground");
			for (int i = 1; i < rings.size(); i++) {
				BlockPos b = rings.get(i);
				for (int k = 0; k < i; k++) {
					assertTrue(Math.sqrt(rings.get(k).distSqr(b)) >= WanderingsTuning.GLIDE_RING_GAP_MIN, "rings " + k + " and " + i + " too close");
				}
				assertTrue(Math.sqrt(rings.get(i - 1).distSqr(b)) <= 90, "ring " + i + " too far from the last");
				assertTrue(b.getY() - 3 - h.applyAsInt(b.getX(), b.getZ()) >= WanderingsTuning.GLIDE_COURSE_CLEARANCE, "ring " + i + " clears the ground");
				assertTrue(b.getY() <= WanderingsTuning.GLIDE_RING_MAX_Y, "ring " + i + " under the cap");
				assertTrue(Math.abs((b.getX() >> 4) - CHUNK.x()) <= WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS
						&& Math.abs((b.getZ() >> 4) - CHUNK.z()) <= WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS, "ring " + i + " in reach");
				higher |= b.getY() > rings.get(i - 1).getY();
			}
			for (int i = 0; i < rings.size(); i++) {
				int o = GlideCourse.axis(rings, i);
				diagonal |= o < GlideCourse.VERTICAL && o % 2 == 1;
				vertical |= o == GlideCourse.VERTICAL;
			}
			BlockPos a = rings.get(1);
			BlockPos z = rings.getLast();
			BlockPos a0 = rings.getFirst();
			BlockPos zp = rings.get(rings.size() - 2);
			double start = Math.atan2(a.getZ() - a0.getZ(), a.getX() - a0.getX());
			double end = Math.atan2(z.getZ() - zp.getZ(), z.getX() - zp.getX());
			turned |= Math.abs(Math.toDegrees(Math.atan2(Math.sin(end - start), Math.cos(end - start)))) > 120;
		}
		assertTrue(courses >= 100, "courses in the bowl: " + courses + " of 400");
		assertTrue(diagonal, "some rings face a diagonal");
		assertTrue(vertical, "some rings lie flat");
		assertTrue(higher, "some rings sit higher than the one before");
		assertTrue(turned, "some courses turn round");
	}

	@Test
	void aStackedRingLiesFlat() {
		List<BlockPos> rings = List.of(new BlockPos(0, 100, 0), new BlockPos(5, 130, 0), new BlockPos(10, 160, 0));
		assertEquals(GlideCourse.VERTICAL, GlideCourse.axis(rings, 1));
		assertEquals(6, GlideCourse.axis(List.of(new BlockPos(0, 100, 0), new BlockPos(40, 110, 0), new BlockPos(80, 100, 0)), 1), "a gentle rise faces east");
	}
}
