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
		Plans.Look look = Plans.look(dry((x, z) -> 70), RandomSource.create(1), 8, 8, SEA);
		assertNotNull(look);
		double d = Math.sqrt(look.arch().distSqr(look.pumpkin().atY(look.arch().getY())));
		assertTrue(d >= WanderingsTuning.LOOK_MIN_DISTANCE && d <= WanderingsTuning.LOOK_MAX_DISTANCE, "distance " + d);
		int dx = look.pumpkin().getX() - look.arch().getX();
		int dz = look.pumpkin().getZ() - look.arch().getZ();
		assertTrue(dx * look.facing().getStepX() + dz * look.facing().getStepZ() > 0, "the arch faces the pumpkin");
		double skew = Math.toDegrees(Math.atan2(Math.min(Math.abs(dx), Math.abs(dz)), Math.max(Math.abs(dx), Math.abs(dz))));
		assertTrue(skew <= WanderingsTuning.LOOK_MAX_SKEW, "the sightline runs " + skew + " degrees off the arch's facing");
		assertEquals(72, look.pumpkin().getY(), "the pumpkin sits on a boulder two up");
		assertTrue(Math.abs(look.arch().getX() >> 4) <= 8 && Math.abs(look.pumpkin().getX() >> 4) <= 8, "both ends within 8 chunks of the middle");
	}

	@Test
	void noLookAcrossARidge() {
		assertNull(Plans.look(dry((x, z) -> Math.abs(x - 8) < 30 && Math.abs(z - 8) < 30 ? 90 : 70), RandomSource.create(1), 8, 8, SEA));
	}

	@Test
	void lookOutToSeaPutsThePumpkinOnAnIslet() {
		Plans.Terrain coast = terrain((x, z) -> x < 0 ? SEA + 2 - x / 4 : SEA + 1, (x, z) -> x < 0 ? SEA + 2 - x / 4 : 50);
		Plans.Look look = null;
		for (int seed = 0; seed < 40 && (look == null || !look.islet()); seed++) {
			look = Plans.look(coast, RandomSource.create(seed), 8, 8, SEA);
		}
		assertNotNull(look);
		assertTrue(look.islet(), "a pumpkin out at sea");
		assertEquals(SEA + 3, look.pumpkin().getY(), "two above the water's first free block");
		assertEquals(50, look.pumpkinFloor());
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
