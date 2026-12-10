// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Unit tests: what counts as gliding through a ring (GlideRings.passesThrough). The ring at the origin faces +z unless named. */
class GlideRingsPassTest {
	private static final Vec3 RING = Vec3.ZERO;
	private static final Vec3 SOUTH = new Vec3(0.0, 0.0, 1.0);
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static boolean pass(double x0, double y0, double z0, double x1, double y1, double z1, Vec3 axis) {
		return GlideRings.passesThrough(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1), RING, axis);
	}

	@Test
	void straightThroughTheMiddleCountsEitherWay() {
		assertTrue(pass(0, 0, -1.5, 0, 0, 1.5, SOUTH));
		assertTrue(pass(0, 0, 1.5, 0, 0, -1.5, SOUTH));
	}

	@Test
	void atAnAngleThroughTheOpeningCounts() {
		assertTrue(pass(-1.5, 0.5, -1.0, 1.5, -0.5, 1.0, SOUTH));
	}

	@Test
	void crossingNearTheEdgeCountsOnlyWithTheWholeBodyInside() {
		assertTrue(pass(2.1, 0, -1, 2.1, 0, 1, SOUTH));
		assertFalse(pass(2.4, 0, -1, 2.4, 0, 1, SOUTH), "through a gap in the rim, half the body in the stone");
		assertFalse(pass(4.0, 0, -1, 4.0, 0, 1, SOUTH), "beside the ring");
	}

	@Test
	void diveInAndPullOutOnTheSameSideDoesNotCount() {
		assertFalse(pass(0, 0, -3.0, 0, 0, -0.2, SOUTH));
		assertFalse(pass(0, 0, -0.2, 0, 0, -3.0, SOUTH));
	}

	@Test
	void skimmingAlongTheFaceDoesNotCount() {
		assertFalse(pass(-3.0, 0, -0.5, 3.0, 0, -0.5, SOUTH));
		assertFalse(pass(-3.0, 0, 0.5, 3.0, 0, 0.5, SOUTH));
	}

	@Test
	void startingOnThePlaneOrStandingStillDoesNotCount() {
		assertFalse(pass(0, 0, 0, 0, 0, 0, SOUTH), "no move");
		assertFalse(pass(0, 0, 0, 0, 0, 1.5, SOUTH), "leaving the plane after a tick that ended on it counts no second time");
		assertTrue(pass(0, 0, -1.5, 0, 0, 0, SOUTH), "a tick ending on the plane");
	}

	@Test
	void aTeleportOrNoPlaneDoesNotCount() {
		assertFalse(pass(0, 0, -20, 0, 0, 20, SOUTH));
		assertFalse(pass(0, 0, -1.5, 0, 0, 1.5, null));
	}

	@Test
	void flatAndDiagonalRingsCountThroughTheirOwnPlane() {
		assertTrue(pass(0.3, 1.5, 0.2, -0.3, -1.5, -0.2, UP));
		assertFalse(pass(-3.0, 0.5, 0, 3.0, 0.5, 0, UP), "flying level over a flat ring");
		Vec3 diagonal = new Vec3(1.0, 0.0, 1.0).normalize();
		assertTrue(pass(-1, 0, -1, 1, 0, 1, diagonal));
		assertFalse(pass(-1.5, 0, 1.5, 1.5, 0, -1.5, diagonal), "along a diagonal ring's face");
	}
}
