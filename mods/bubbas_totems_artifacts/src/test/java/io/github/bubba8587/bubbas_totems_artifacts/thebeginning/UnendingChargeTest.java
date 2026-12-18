// dte:C6,B19
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Unending charge's sums (specs/totems-artifacts/echoes.md, "The Unending charge"). */
class UnendingChargeTest {
	@Test
	void chargeStaysWithinTheBar() {
		assertEquals(0, UnendingCharge.clamp(-5));
		assertEquals(EchoTuning.CHARGE_CAPACITY, UnendingCharge.clamp(EchoTuning.CHARGE_CAPACITY + 100));
		assertEquals(37, UnendingCharge.clamp(37));
	}

	@Test
	void theBarIsEmptyOnlyAtZeroAndFullOnlyAtCapacity() {
		assertEquals(0, UnendingCharge.barWidth(0));
		assertEquals(1, UnendingCharge.barWidth(1));
		assertEquals(12, UnendingCharge.barWidth(EchoTuning.CHARGE_CAPACITY - 1));
		assertEquals(13, UnendingCharge.barWidth(EchoTuning.CHARGE_CAPACITY));
		int last = 0;
		for (int c = 0; c <= EchoTuning.CHARGE_CAPACITY; c++) {
			int w = UnendingCharge.barWidth(c);
			assertTrue(w >= last, "the bar never shrinks as charge grows");
			last = w;
		}
	}

	@Test
	void anEchoIsWorthMoreThanACampMobAndAFullBarIsNineStacks() {
		assertTrue(EchoTuning.CHARGE_PER_ECHO > EchoTuning.CHARGE_PER_CAMP_MOB);
		assertEquals(9 * 64, EchoTuning.CHARGE_CAPACITY);
		assertEquals(36, EchoTuning.CHARGE_CAPACITY / EchoTuning.CHARGE_PER_ECHO, "Echoes to fill the bar");
		assertEquals(144, EchoTuning.CHARGE_CAPACITY / EchoTuning.CHARGE_PER_CAMP_MOB, "camp mobs to fill the bar");
	}
}
