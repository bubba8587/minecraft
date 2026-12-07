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

	@Test
	void flatLowlandHasNoLaunch() {
		for (int seed = 0; seed < 50; seed++) {
			assertNull(GlideCourse.plan(dry((x, z) -> 70), RandomSource.create(seed), CHUNK));
		}
	}

	/** Over many rolls in a mountain bowl: every course launches high, spaces its rings along the path, faces them along it, keeps clear of the ground and stays in reach. */
	@Test
	void coursesFlyOffAMountainside() {
		IntBinaryOperator h = bowl(8, 8);
		Plans.Terrain t = dry(h);
		int courses = 0;
		boolean diagonal = false;
		boolean higher = false;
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
				BlockPos a = rings.get(i - 1);
				BlockPos b = rings.get(i);
				double flat = Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
				assertTrue(flat >= WanderingsTuning.GLIDE_COURSE_SPACING_MIN * 0.8 && flat <= WanderingsTuning.GLIDE_COURSE_SPACING_MAX + 2, "gap " + flat + " at ring " + i);
				assertTrue(b.getY() - 3 - h.applyAsInt(b.getX(), b.getZ()) >= WanderingsTuning.GLIDE_COURSE_CLEARANCE, "ring " + i + " clears the ground");
				assertTrue(Math.abs((b.getX() >> 4) - CHUNK.x()) <= WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS
						&& Math.abs((b.getZ() >> 4) - CHUNK.z()) <= WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS, "ring " + i + " in reach");
				higher |= b.getY() > a.getY();
			}
			for (int i = 0; i < rings.size(); i++) {
				int o = GlideCourse.axis(rings, i);
				BlockPos a = rings.get(Math.max(0, i - 1));
				BlockPos b = rings.get(Math.min(rings.size() - 1, i + 1));
				var d = GlideCourse.dir(o);
				double along = (d.x * (b.getX() - a.getX()) + d.z * (b.getZ() - a.getZ())) / Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
				assertTrue(along >= Math.cos(Math.toRadians(22.6)), "ring " + i + " faces the path");
				diagonal |= o % 2 == 1;
			}
		}
		assertTrue(courses >= 100, "courses in the bowl: " + courses + " of 400");
		assertTrue(diagonal, "some rings face a diagonal");
		assertTrue(higher, "some rings sit higher than the one before");
	}
}
