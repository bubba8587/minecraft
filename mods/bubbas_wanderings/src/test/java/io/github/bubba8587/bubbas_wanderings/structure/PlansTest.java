// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntBinaryOperator;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Unit tests: where flagpoles and look-throughs plan to go, on made-up terrain. */
class PlansTest {
	private static final int SEA = 63;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Plans.Terrain terrain(IntBinaryOperator height, IntBinaryOperator floor) {
		return new Plans.Terrain() {
			@Override
			public int surface(int x, int z) {
				return height.applyAsInt(x, z);
			}

			@Override
			public int floor(int x, int z) {
				return floor.applyAsInt(x, z);
			}

			@Override
			public boolean open(int x, int y, int z) {
				return true;
			}
		};
	}

	private static Plans.Terrain dry(IntBinaryOperator height) {
		return terrain(height, height);
	}

	/** A cone peaking at (px, pz). */
	private static IntBinaryOperator cone(int px, int pz, int top) {
		return (x, z) -> top - (int) Math.sqrt((double) (x - px) * (x - px) + (double) (z - pz) * (z - pz));
	}

	@Test
	void summitIsTheConesTop() {
		BlockPos s = Plans.summit(dry(cone(7, 9, 140)), 0, 0, WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS);
		assertNotNull(s);
		assertEquals(new BlockPos(7, 140, 9), s);
	}

	@Test
	void noSummitBelowTheMinimumHeight() {
		assertNull(Plans.summit(dry(cone(7, 9, WanderingsTuning.FLAGPOLE_MIN_Y - 1)), 0, 0, WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS));
	}

	@Test
	void summitClimbsToTheHigherTopNearby() {
		IntBinaryOperator a = cone(7, 9, 140);
		IntBinaryOperator b = cone(7 + WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS - 4, 9, 160);
		assertEquals(new BlockPos(27, 160, 9), Plans.summit(dry((x, z) -> Math.max(a.applyAsInt(x, z), b.applyAsInt(x, z))), 0, 0,
				WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS));
	}

	@Test
	void summitIsFoundFromTheMountainsFlank() {
		assertEquals(new BlockPos(45, 150, -20), Plans.summit(dry(cone(45, -20, 150)), 0, 0, WanderingsTuning.FLAGPOLE_MIN_Y,
				WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS));
	}

	@Test
	void noSummitPastTheClimb() {
		int far = WanderingsTuning.FLAGPOLE_CLIMB_STEP * WanderingsTuning.FLAGPOLE_CLIMB_STEPS + 40;
		assertNull(Plans.summit(dry(cone(far, 8, 150)), 0, 0, WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS));
	}

	@Test
	void noSummitUnderWater() {
		assertNull(Plans.summit(terrain(cone(7, 9, 140), cone(7, 9, 137)), 0, 0, WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS));
	}

	@Test
	void lookOnFlatLandSpansTheRangeAndFacesThePumpkin() {
		Plans.Look look = Plans.look(dry((x, z) -> 70), RandomSource.create(1), 0, 0, SEA);
		assertNotNull(look);
		double d = Math.sqrt(look.arch().distSqr(look.pumpkin().atY(look.arch().getY())));
		assertTrue(d >= WanderingsTuning.LOOK_MIN_DISTANCE && d <= WanderingsTuning.LOOK_MAX_DISTANCE, "distance " + d);
		int dx = look.pumpkin().getX() - look.arch().getX();
		int dz = look.pumpkin().getZ() - look.arch().getZ();
		assertTrue(dx * look.facing().getStepX() + dz * look.facing().getStepZ() > 0, "the arch faces the pumpkin");
		double skew = Math.toDegrees(Math.atan2(Math.min(Math.abs(dx), Math.abs(dz)), Math.max(Math.abs(dx), Math.abs(dz))));
		assertTrue(skew <= WanderingsTuning.LOOK_MAX_SKEW, "the sightline runs " + skew + " degrees off the arch's facing");
		assertEquals(72, look.pumpkin().getY(), "the pumpkin sits on a boulder two up");
	}

	/** Ground rising gently away from the pumpkin: the arch takes the high end of its range, looking down. */
	@Test
	void archTakesTheHighGroundAlongItsHeading() {
		Plans.Terrain ramp = dry((x, z) -> 70 + (int) Math.max(0, Math.sqrt((double) (x - 8) * (x - 8) + (double) (z - 8) * (z - 8)) - 90) / 5);
		for (int seed = 0; seed < 50; seed++) {
			Plans.Look look = Plans.look(ramp, RandomSource.create(seed), 0, 0, SEA);
			assertNotNull(look, "seed " + seed);
			double d = Math.sqrt(look.arch().distSqr(look.pumpkin().atY(look.arch().getY())));
			assertTrue(d > WanderingsTuning.LOOK_MIN_DISTANCE + WanderingsTuning.LOOK_ARCH_STEP, "seed " + seed + ": arch only " + d + " out");
		}
	}

	/** Every plan over many seeds and start chunks: the pumpkin in the start chunk, the arch within 7 chunks, the distance in range. */
	@Test
	void pumpkinStaysInItsStartChunkAndTheArchWithinReach() {
		Plans.Terrain flat = dry((x, z) -> 70);
		int found = 0;
		for (int seed = 0; seed < 400; seed++) {
			int cx = seed % 23 - 11;
			int cz = seed / 23 - 9;
			Plans.Look look = Plans.look(flat, RandomSource.create(seed), cx, cz, SEA);
			if (look == null) {
				continue;
			}
			found++;
			assertEquals(cx, look.pumpkin().getX() >> 4, "seed " + seed + ": the pumpkin's chunk x");
			assertEquals(cz, look.pumpkin().getZ() >> 4, "seed " + seed + ": the pumpkin's chunk z");
			int reach = Math.max(Math.abs((look.arch().getX() >> 4) - cx), Math.abs((look.arch().getZ() >> 4) - cz));
			assertTrue(reach <= 7, "seed " + seed + ": the arch is " + reach + " chunks out");
			double d = Math.sqrt(look.arch().distSqr(look.pumpkin().atY(look.arch().getY())));
			assertTrue(d >= WanderingsTuning.LOOK_MIN_DISTANCE && d <= WanderingsTuning.LOOK_MAX_DISTANCE, "seed " + seed + ": distance " + d);
		}
		assertEquals(400, found, "flat dry land always fits a look-through");
	}

	/**
	 * Two neighbouring placement cells start at least the separation apart (vanilla random_spread), so with each pumpkin in its
	 * own start chunk the pumpkins are at least that far apart too.
	 */
	@Test
	void neighbouringCellsPumpkinsKeepTheSeparation() {
		int separation = lookThroughSeparation();
		Plans.Terrain flat = dry((x, z) -> 70);
		for (int seed = 0; seed < 100; seed++) {
			Plans.Look a = Plans.look(flat, RandomSource.create(seed), 0, 0, SEA);
			Plans.Look b = Plans.look(flat, RandomSource.create(seed + 1000), separation, 0, SEA);
			assertNotNull(a);
			assertNotNull(b);
			int gap = Math.max(Math.abs((b.pumpkin().getX() >> 4) - (a.pumpkin().getX() >> 4)), Math.abs((b.pumpkin().getZ() >> 4) - (a.pumpkin().getZ() >> 4)));
			assertTrue(gap >= separation, "seed " + seed + ": pumpkins " + gap + " chunks apart");
		}
	}

	/** The look-through structure set's separation, read from its shipped JSON. */
	private static int lookThroughSeparation() {
		try (var in = PlansTest.class.getResourceAsStream("/data/bubbas_wanderings/worldgen/structure_set/look_throughs.json")) {
			assertNotNull(in, "look_throughs.json on the test classpath");
			var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
			return json.getAsJsonObject("placement").get("separation").getAsInt();
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	@Test
	void noLookAcrossARidge() {
		assertNull(Plans.look(dry((x, z) -> Math.abs(x - 8) < 30 && Math.abs(z - 8) < 30 ? 90 : 70), RandomSource.create(1), 0, 0, SEA));
	}

	@Test
	void neverAPumpkinOutAtSea() {
		Plans.Terrain coast = terrain((x, z) -> x < 0 ? SEA + 2 - x / 4 : SEA + 1, (x, z) -> x < 0 ? SEA + 2 - x / 4 : 50);
		int onLand = 0;
		for (int seed = 0; seed < 40; seed++) {
			assertNull(Plans.look(coast, RandomSource.create(seed), 1, 0, SEA), "seed " + seed + ": a start chunk out at sea plans no pumpkin");
			if (Plans.look(coast, RandomSource.create(seed), -2, 0, SEA) != null) {
				onLand++;
			}
		}
		assertTrue(onLand > 0, "a start chunk on land plans a look-through");
	}

	@Test
	void peakLooksDownIntoTheValley() {
		BlockPos summit = new BlockPos(8, 140, 8);
		IntBinaryOperator peak = (x, z) -> 140 - (int) (60 * (1 - Math.exp(-Math.max(0, Math.sqrt((x - 8) * (x - 8) + (z - 8) * (z - 8)) - 10) / 40.0)));
		Plans.Look look = null;
		for (int seed = 0; seed < 20 && look == null; seed++) {
			look = Plans.fromPeak(dry(peak), RandomSource.create(seed), summit, SEA);
		}
		assertNotNull(look);
		assertTrue(look.pumpkin().getY() <= summit.getY() - WanderingsTuning.PEAK_LOOK_MIN_DROP, "the pumpkin lies well below");
		assertTrue(Math.sqrt(look.arch().distSqr(summit.atY(look.arch().getY()))) <= WanderingsTuning.PEAK_FRAME_MAX_OUT + 1, "the frame stands by the pole");
	}
}
