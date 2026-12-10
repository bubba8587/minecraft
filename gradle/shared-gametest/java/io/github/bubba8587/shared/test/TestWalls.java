package io.github.bubba8587.shared.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.phys.AABB;

/** A test's own area, inside the barrier walls vanilla puts round it, and the check that a build stays there (specs/quality/test-isolation.md). */
public final class TestWalls {
	private TestWalls() {
	}

	/** The test's area, inside its walls. */
	public static BoundingBox area(GameTestHelper helper) {
		AABB a = helper.getBounds();
		return new BoundingBox((int) a.minX, (int) a.minY, (int) a.minZ, (int) a.maxX - 1, (int) a.maxY - 1, (int) a.maxZ - 1);
	}

	/** Fails the test unless {@code box} stays inside the test's walls in x and z, where no neighbouring test can be reached. */
	public static void assertInside(GameTestHelper helper, BoundingBox box, String what) {
		BoundingBox area = area(helper);
		helper.assertTrue(fits(area, box), what + "'s box " + box + " pokes past the test's walls " + area + " toward its neighbours");
	}

	/** For a scene built away from the test grid: throws unless {@code box} stays inside the scene's own square {@code area} in x and z. */
	public static <T extends StructurePiece> T inside(BoundingBox area, T piece) {
		if (!fits(area, piece.getBoundingBox())) {
			throw new IllegalStateException("a " + piece.getClass().getSimpleName() + "'s box " + piece.getBoundingBox() + " leaves the scene " + area);
		}
		return piece;
	}

	private static boolean fits(BoundingBox area, BoundingBox box) {
		return box.minX() >= area.minX() && box.maxX() <= area.maxX() && box.minZ() >= area.minZ() && box.maxZ() <= area.maxZ();
	}

	/** A piece a test just built, checked to stay inside the test's walls. */
	public static <T extends StructurePiece> T inside(GameTestHelper helper, T piece) {
		assertInside(helper, piece.getBoundingBox(), "a " + piece.getClass().getSimpleName());
		return piece;
	}
}
