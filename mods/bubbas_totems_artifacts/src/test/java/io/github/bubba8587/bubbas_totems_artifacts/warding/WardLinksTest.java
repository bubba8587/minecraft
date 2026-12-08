// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Unit tests: which Warding statues link, and what their walls and loops cover. */
class WardLinksTest {
	/** Reworked Mobs' medium camp: surface box and dungeon reach from the fire (specs/monster-camps/layout.md, dungeons.md). */
	private static final int MEDIUM_CAMP_SURFACE = 13;
	private static final int MEDIUM_CAMP_DUNGEON_REACH = 19;
	private static final int MEDIUM_CAMP_DUNGEON_DEPTH = 22;
	private static final int MEDIUM_CAMP_HEIGHT = 22;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static List<BlockPos> sorted(BlockPos... statues) {
		List<BlockPos> list = new java.util.ArrayList<>(List.of(statues));
		list.sort(java.util.Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
		return List.copyOf(list);
	}

	@Test
	void statuesLinkOnlyAtTheRightSpacing() {
		BlockPos a = new BlockPos(0, 64, 0);
		assertFalse(WardLinks.links(a, new BlockPos(11, 64, 0)), "too close");
		assertTrue(WardLinks.links(a, new BlockPos(12, 64, 0)), "nearest link");
		assertTrue(WardLinks.links(a, new BlockPos(40, 64, 0)), "farthest link");
		assertFalse(WardLinks.links(a, new BlockPos(41, 64, 0)), "too far");
		assertTrue(WardLinks.links(a, new BlockPos(20, 76, 0)), "12 higher links");
		assertFalse(WardLinks.links(a, new BlockPos(20, 77, 0)), "13 higher doesn't");
		assertFalse(WardLinks.links(a, new BlockPos(40, 64, 40)), "a square's diagonal (57) doesn't link");
	}

	@Test
	void fourStatuesWardAMediumCampWholeDungeonIncluded() {
		int r = MEDIUM_CAMP_DUNGEON_REACH + 1;
		List<BlockPos> square = sorted(new BlockPos(-r, 70, -r), new BlockPos(r, 70, -r), new BlockPos(r, 70, r), new BlockPos(-r, 70, r));
		assertTrue(WardLinks.closed(square), "the square closes");
		ColumnShape shape = WardLinks.shape(square);
		for (int x = -MEDIUM_CAMP_DUNGEON_REACH; x <= MEDIUM_CAMP_DUNGEON_REACH; x++) {
			for (int z = -MEDIUM_CAMP_DUNGEON_REACH; z <= MEDIUM_CAMP_DUNGEON_REACH; z++) {
				assertTrue(shape.contains(x + 0.5, 70 - MEDIUM_CAMP_DUNGEON_DEPTH, z + 0.5), "deepest room at " + x + "," + z);
				assertTrue(shape.contains(x + 0.5, 70 + MEDIUM_CAMP_HEIGHT, z + 0.5), "top of the camp at " + x + "," + z);
			}
		}
		assertEquals(41 * 41, shape.columns(), "a 40-side square covers 41 x 41 columns");
		assertFalse(shape.contains(r + 1.5, 70, 0.5), "outside the east wall");
		assertTrue(MEDIUM_CAMP_SURFACE < MEDIUM_CAMP_DUNGEON_REACH, "the dungeon is the wider part");
	}

	@Test
	void anOpenChainIsOnlyWalls() {
		List<BlockPos> chain = sorted(new BlockPos(0, 64, 0), new BlockPos(30, 64, 0), new BlockPos(30, 64, 30));
		assertFalse(WardLinks.closed(chain), "an L of two links has no inside");
		ColumnShape shape = WardLinks.shape(chain);
		assertTrue(shape.contains(15.5, 64, 0.5), "on the first wall");
		assertFalse(shape.contains(15.5, 64, 15.5), "inside the L's corner isn't warded");
	}

	@Test
	void aConcaveLoopKeepsItsNotchOutside() {
		// An L-shaped base whose inner notch corners are > 40 apart (30,30 to 60,30 and 30,60 -> diagonal 42.4) so they don't link across the notch.
		List<BlockPos> ell = sorted(new BlockPos(0, 64, 0), new BlockPos(30, 64, 0), new BlockPos(60, 64, 0), new BlockPos(60, 64, 30),
				new BlockPos(30, 64, 30), new BlockPos(30, 64, 60), new BlockPos(0, 64, 60), new BlockPos(0, 64, 30));
		assertTrue(WardLinks.closed(ell));
		ColumnShape shape = WardLinks.shape(ell);
		assertTrue(shape.contains(15.5, 64, 45.5), "in the L's leg");
		assertTrue(shape.contains(45.5, 64, 15.5), "in the L's foot");
		assertFalse(shape.contains(45.5, 64, 45.5), "the concave notch stays outside");
		assertEquals(Vec3.ZERO, shape.exitNormal(new Vec3(45.5, 64, 45.5), false), "far outside a diagonal/notch has no barrier normal");
	}

	@Test
	void denseOctagonAndThinTriangleStillCountAsClosed() {
		List<BlockPos> octagon = sorted(
				new BlockPos(0, 64, 17), new BlockPos(12, 64, 12), new BlockPos(17, 64, 0), new BlockPos(12, 64, -12),
				new BlockPos(0, 64, -17), new BlockPos(-12, 64, -12), new BlockPos(-17, 64, 0), new BlockPos(-12, 64, 12));
		assertTrue(WardLinks.closed(octagon), "an 8-statue octagon with crossing chords is still closed");
		List<BlockPos> triangle = sorted(new BlockPos(0, 64, 0), new BlockPos(15, 64, 0), new BlockPos(30, 64, 4));
		assertTrue(WardLinks.closed(triangle), "a thin closed triangle is still closed");
	}

	@Test
	void aMonsterOnAWallIsPushedBackTheWayItCame() {
		ColumnShape wall = ColumnShape.of(new int[][] { { 0, 0, 0, 30 } }, false, 60, 90);
		Vec3 out = wall.exitNormal(new Vec3(0.2, 64, 10.5), false);
		assertEquals(-1.0, out.x, 1e-9, "came in from the west side");
		assertEquals(0.2, wall.depth(new Vec3(0.2, 64, 10.5), out), 1e-9);
		Vec3 facing = wall.exitNormal(new Vec3(-0.4, 64, 10.5), false);
		assertEquals(-1.0, facing.x, 1e-9, "outside, the face it would cross");
		assertEquals(Vec3.ZERO, wall.exitNormal(new Vec3(-2.5, 64, 10.5), false), "two blocks away has no barrier normal");
	}

	@Test
	void justAboveOrBelowAColumnTheNormalPointsAwayFromIt() {
		ColumnShape wall = ColumnShape.of(new int[][] { { 0, 0, 0, 30 } }, false, 60, 90);
		assertEquals(new Vec3(0, -1, 0), wall.exitNormal(new Vec3(0.5, 59.5, 10.5), true), "below: down, away from the ward");
		assertEquals(new Vec3(0, 1, 0), wall.exitNormal(new Vec3(0.5, 90.5, 10.5), true), "above: up, away from the ward");
	}

	@Test
	void aMobFallingOntoTheRoofIsPutOutTheSideNotHeldUp() {
		ColumnShape box = ColumnShape.of(new int[][] { { 0, 0, 20, 0 }, { 20, 0, 20, 20 }, { 20, 20, 0, 20 }, { 0, 20, 0, 0 } }, true, 60, 90);
		Vec3 above = new Vec3(2.5, 90.3, 10.5);
		Vec3 fellIn = new Vec3(2.5, 89.6, 10.5);
		Vec3 side = box.exitNormal(fellIn, false);
		Vec3 gravity = WardBarrier.putBack(box, fellIn, above, side, false);
		assertFalse(box.contains(gravity), "still kept out");
		assertTrue(gravity.y < 90, "not put back on the roof");
		assertEquals(-1.0, side.x, 1e-9, "out through the nearest side");
		assertEquals(above, WardBarrier.putBack(box, fellIn, above, box.exitNormal(fellIn, true), true), "a flier goes back where it was");
		Vec3 west = new Vec3(-0.2, 64, 10.5);
		assertEquals(west, WardBarrier.putBack(box, new Vec3(0.3, 64, 10.5), west, side, false), "a walker crossing a side goes back to it");
	}

	@Test
	void aShotIsStoppedOnlyCrossingIn() {
		ColumnShape box = ColumnShape.of(new int[][] { { 0, 0, 20, 0 }, { 20, 0, 20, 20 }, { 20, 20, 0, 20 }, { 0, 20, 0, 0 } }, true, 60, 90);
		assertTrue(WardLinks.entering(box, new Vec3(-2, 64, 10), new Vec3(3, 0, 0)), "an arrow flying in");
		assertFalse(WardLinks.entering(box, new Vec3(-8, 64, 10), new Vec3(3, 0, 0)), "still far off");
		assertFalse(WardLinks.entering(box, new Vec3(10, 64, 10), new Vec3(3, 0, 0)), "shot from inside");
	}

	@Test
	void theWardTiltsWithItsStatues() {
		// A square on a slope: the west pair at 64, the east pair 12 higher.
		List<BlockPos> slope = sorted(new BlockPos(0, 64, 0), new BlockPos(0, 64, 30), new BlockPos(30, 76, 0), new BlockPos(30, 76, 30));
		ColumnShape shape = WardLinks.shape(slope);
		assertTrue(shape.contains(1.5, 64 - 24, 15.5), "24 under the low side");
		assertFalse(shape.contains(29.5, 64 - 24, 15.5), "the high side doesn't reach as deep");
		assertTrue(shape.contains(29.5, 76 + 24, 15.5), "24 over the high side");
		assertFalse(shape.contains(1.5, 76 + 24, 15.5), "the low side doesn't reach as high");
		int[] middle = shape.span(15, 15);
		assertEquals(70 - 24, middle[0], "half way across, half way up");
	}

	@Test
	void aChainUpAHillIsNotOneTallSlab() {
		// Five statues 20 apart, each 12 higher: 48 from bottom to top.
		List<BlockPos> chain = sorted(new BlockPos(0, 64, 0), new BlockPos(20, 76, 0), new BlockPos(40, 88, 0), new BlockPos(60, 100, 0), new BlockPos(80, 112, 0));
		ColumnShape shape = WardLinks.shape(chain);
		int[] bottom = shape.span(0, 0);
		int[] top = shape.span(80, 0);
		assertEquals(64 - 24, bottom[0]);
		assertEquals(64 + 25, bottom[1], "the bottom statue's wall stops 24 over it, not 24 over the top statue");
		assertEquals(112 - 24, top[0], "the top statue's wall doesn't reach down to the bottom's depth");
	}
}
