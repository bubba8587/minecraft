// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Echo Armour's sums (specs/totems-artifacts/echo-armor.md, "Numbers"). */
class EchoReturnTest {
	@Test
	void aFullSetEchoesAThirdAndEachPieceAQuarterOfThat() {
		assertEquals(1.0 / 3.0, EchoReturn.share(4), 1e-9);
		assertEquals(1.0 / 12.0, EchoReturn.share(1), 1e-9);
		assertEquals(0.0, EchoReturn.share(0), 1e-9);
		for (int n = 0; n <= 4; n++) {
			assertEquals(n * EchoReturn.share(1), EchoReturn.share(n), 1e-9, "pieces add, they don't compound");
			assertEquals(n * EchoReturn.extraKnockback(1), EchoReturn.extraKnockback(n), 1e-9);
		}
		assertEquals(EchoReturn.share(4), EchoReturn.share(9), 1e-9, "never more than a full set");
	}

	@Test
	void anEchoHitOnAFullSetComesBackAsAThird() {
		assertEquals(3.0F, EchoReturn.returned((float) EchoTuning.ATTACK_DAMAGE, 4, true), 1e-5F);
		assertEquals(0.75F, EchoReturn.returned((float) EchoTuning.ATTACK_DAMAGE, 1, true), 1e-5F);
		assertEquals(0.0F, EchoReturn.returned(9.0F, 0, true), 1e-5F);
		assertEquals(0.0F, EchoReturn.returned(-2.0F, 4, true), 1e-5F);
	}

	@Test
	void bigHitsAreCappedAndAnEchoWearersEchoIsSmall() {
		assertEquals((float) EchoArmorTuning.MAX_RETURN, EchoReturn.returned(50.0F, 4, true), 1e-5F);
		assertEquals((float) EchoArmorTuning.MAX_RETURN_NON_PLAYER, EchoReturn.returned(16.5F, 4, false), 1e-5F);
		assertTrue(EchoArmorTuning.MAX_RETURN_NON_PLAYER < EchoArmorTuning.MAX_RETURN);
	}

	@Test
	void aFullSetPushesBetweenKnockbackOneAndTwo() {
		// a standing target's push: vanilla's 0.4, then a Knockback sword's extra halves it and adds 0.5 a level
		double total = 0.4 + EchoReturn.extraKnockback(4);
		assertTrue(total > 0.2 + 0.5 && total < 0.2 + 1.0, "between a Knockback I hit (0.7) and a Knockback II hit (1.2): " + total);
	}
}
