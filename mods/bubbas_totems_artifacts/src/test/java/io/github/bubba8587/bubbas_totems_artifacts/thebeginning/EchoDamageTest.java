// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The owner's Echo Sword rules (specs/totems-artifacts/echoes.md, "The Echo Sword"). */
class EchoDamageTest {
	private static final float DIAMOND_SWORD = 7.0F;
	private static final float NETHERITE_SWORD = 8.0F;

	@Test
	void theEchoIsAThirdOfTheHit() {
		assertEquals(7.0F / 3.0F, EchoDamage.strike(DIAMOND_SWORD), 1.0E-5F);
		assertEquals(3.5F, EchoDamage.strike(10.5F), 1.0E-5F);
	}

	@Test
	void echoesTakeAThirdOfPhysicalAndTripleOfAnEcho() {
		assertEquals(DIAMOND_SWORD / 3.0F, EchoDamage.echoTakes(DIAMOND_SWORD, EchoDamage.Kind.PHYSICAL), 1.0E-5F);
		assertEquals(DIAMOND_SWORD, EchoDamage.echoTakes(EchoDamage.strike(DIAMOND_SWORD), EchoDamage.Kind.ECHO_STRIKE), 1.0E-5F);
		assertEquals(5.0F, EchoDamage.echoTakes(5.0F, EchoDamage.Kind.OTHER), 1.0E-5F);
	}

	@Test
	void againstAnEchoTheEchoOutweighsTheHit() {
		float hit = EchoDamage.echoTakes(DIAMOND_SWORD, EchoDamage.Kind.PHYSICAL);
		float echo = EchoDamage.echoTakes(EchoDamage.strike(DIAMOND_SWORD), EchoDamage.Kind.ECHO_STRIKE);
		assertEquals(3.0F, echo / hit, 1.0E-4F, "on an Echo the echo is worth three hits");
	}

	@Test
	void hitsToKillABareEcho() {
		assertEquals(13, EchoDamage.hitsToKill(EchoTuning.HEALTH, DIAMOND_SWORD, DIAMOND_SWORD, true, false));
		assertEquals(12, EchoDamage.hitsToKill(EchoTuning.HEALTH, NETHERITE_SWORD, NETHERITE_SWORD, true, false));
		assertEquals(7, EchoDamage.hitsToKill(EchoTuning.HEALTH, DIAMOND_SWORD, DIAMOND_SWORD, true, true));
		// On a zombie (20 health) the Echo Sword is a diamond sword plus a third
		assertEquals(3, EchoDamage.hitsToKill(20.0, DIAMOND_SWORD, DIAMOND_SWORD, false, false));
		assertEquals(3, EchoDamage.hitsToKill(20.0, DIAMOND_SWORD, DIAMOND_SWORD, false, true));
	}

	@Test
	void theEchoLandsBeforeTheNextFullSwing() {
		assertTrue(EchoTuning.STRIKE_DELAY_TICKS >= 8 && EchoTuning.STRIKE_DELAY_TICKS <= 12);
		assertTrue(EchoTuning.STRIKE_DELAY_TICKS < 20.0 / 1.6, "a sword swings at 1.6 a second, 12.5 ticks");
	}
}
