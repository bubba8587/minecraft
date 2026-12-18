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

	@Test
	void totemPoleMatchesSanctuaryWithoutUnending() throws Exception {
		com.google.gson.JsonObject adv;
		try (var in = BeginningPlinthsTest.class.getResourceAsStream("/data/bubbas_totems_artifacts/advancement/all_totems.json")) {
			org.junit.jupiter.api.Assertions.assertNotNull(in, "all_totems.json missing");
			adv = com.google.gson.JsonParser.parseReader(
					new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
		}
		com.google.gson.JsonObject criteria = adv.getAsJsonObject("criteria");
		Set<String> actual = new HashSet<>();
		for (String name : criteria.keySet()) {
			var item = criteria.getAsJsonObject(name)
					.getAsJsonObject("conditions")
					.getAsJsonArray("items").get(0).getAsJsonObject()
					.get("items").getAsString();
			actual.add(item);
		}
		Set<String> required = new HashSet<>();
		for (var el : adv.getAsJsonArray("requirements")) {
			var group = el.getAsJsonArray();
			assertEquals(1, group.size(), "each totem should be required individually");
			required.add(group.get(0).getAsString());
		}
		assertEquals(criteria.keySet(), required, "all_totems must require every criterion");

		Set<String> expected = new HashSet<>();
		for (var p : BeginningSanctuaryBuilder.PLINTHS) {
			if (p.type() != TotemType.SIFTING) {
				expected.add(itemId(p.type()));
			}
		}
		expected.add(itemId(TotemType.BEGINNING));

		assertEquals(12, expected.size());
		assertEquals(expected, actual);
		assertTrue(!actual.contains("bubbas_totems_artifacts:totem_of_unending"), "all_totems must exclude Unending");
		assertTrue(!actual.contains("bubbas_totems_artifacts:totem_of_sifting"), "all_totems must exclude Sifting");
	}

	private static String itemId(TotemType type) {
		return switch (type) {
			case UNDYING -> "minecraft:totem_of_undying";
			case BEGINNING -> "bubbas_totems_artifacts:totem_of_the_beginning";
			case END -> "bubbas_totems_artifacts:totem_of_the_end";
			default -> "bubbas_totems_artifacts:totem_of_" + type.getSerializedName();
		};
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
