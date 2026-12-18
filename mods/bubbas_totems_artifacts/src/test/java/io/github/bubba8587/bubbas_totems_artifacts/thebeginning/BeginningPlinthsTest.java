// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The sanctuary ring: 12 plinths, three per quadrant, mirror-symmetric round the bridges. */
class BeginningPlinthsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void twelvePlinthsOnePerTotem() {
		assertEquals(12, BeginningSanctuaryBuilder.PLINTHS.size());
		Set<TotemType> types = EnumSet.noneOf(TotemType.class);
		for (var p : BeginningSanctuaryBuilder.PLINTHS) {
			assertTrue(types.add(p.type()), "two plinths for " + p.type());
		}
		assertTrue(types.contains(TotemType.SIFTING));
		assertTrue(!types.contains(TotemType.BEGINNING) && !types.contains(TotemType.UNENDING), "altar and Finality totems have no ring plinth");
		assertEquals(TotemType.SIFTING, BeginningSanctuaryBuilder.siftingPlinth().type());
	}

	@Test
	void threePerQuadrantAndMirrorSymmetric() {
		int[] quadrant = new int[4];
		Set<Long> spots = new HashSet<>();
		for (var p : BeginningSanctuaryBuilder.PLINTHS) {
			int x = p.plinthPos().getX();
			int z = p.plinthPos().getZ();
			assertTrue(Math.abs(x) > 1 && Math.abs(z) > 1, "plinth on a bridge line: " + p);
			double r = Math.hypot(x, z);
			assertTrue(r > 8.0 && r < 9.0, "plinth off the ring: " + p + " at " + r);
			quadrant[(x > 0 ? 1 : 0) + (z > 0 ? 2 : 0)]++;
			spots.add(key(x, z));
			assertEquals(p.plinthPos().above(), p.statuePos());
		}
		for (int q : quadrant) {
			assertEquals(3, q);
		}
		for (long s : Set.copyOf(spots)) {
			int x = (int) (s >> 32);
			int z = (int) s;
			assertTrue(spots.contains(key(-x, z)), "no mirror across the north-south bridge for " + x + "," + z);
			assertTrue(spots.contains(key(x, -z)), "no mirror across the east-west bridge for " + x + "," + z);
		}
	}

	@Test
	void threeGatesNoSouth() {
		assertEquals(3, BeginningSanctuaryBuilder.GATES.size());
		for (var g : BeginningSanctuaryBuilder.GATES) {
			assertTrue(g.cardinal() != net.minecraft.core.Direction.SOUTH, "a gate stands in the dissolving south");
			assertTrue(BeginningPatterns.isLinkableDimension(g.dimensionId()));
		}
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
