// dte:A4
package io.github.bubba8587.shared.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PhasesTest {
	enum S { IDLE, CHASE, LUNGE, REST }

	private static Phases<S> mind() {
		return Phases.of("test", S.class)
				.openEnded(S.IDLE, "waits for a player")
				.limit(S.CHASE, 100, S.IDLE)
				.limit(S.LUNGE, 20, S.REST)
				.limit(S.REST, 30, S.IDLE)
				.beat(S.LUNGE, 8)
				.start(S.IDLE);
	}

	@Test
	void everyStateNeedsALimitOrAReason() {
		IllegalStateException e = assertThrows(IllegalStateException.class,
				() -> Phases.of("half", S.class).openEnded(S.IDLE, "x").limit(S.CHASE, 10, S.IDLE).start(S.IDLE));
		assertTrue(e.getMessage().contains("LUNGE") && e.getMessage().contains("REST"), e.getMessage());
		assertThrows(IllegalArgumentException.class, () -> Phases.of("x", S.class).openEnded(S.IDLE, " "));
		assertThrows(IllegalArgumentException.class, () -> Phases.of("x", S.class).limit(S.CHASE, 10, S.CHASE));
	}

	@Test
	void aStateEndsAtItsLimitAndFallsBack() {
		Phases<S> p = mind();
		p.go(S.CHASE, "saw a player");
		for (int i = 0; i < 99; i++) {
			p.tick();
		}
		assertTrue(p.is(S.CHASE));
		p.tick();
		assertTrue(p.is(S.IDLE));
		assertTrue(p.history().getLast().reason().contains("timed out"));
	}

	@Test
	void chainedFallbacksAlwaysReachARestingState() {
		Phases<S> p = mind();
		p.go(S.LUNGE, "in reach");
		for (int i = 0; i < 20 + 30; i++) {
			p.tick();
		}
		assertTrue(p.is(S.IDLE), p.get());
	}

	@Test
	void enteringABeatStateSettlesFirst() {
		Phases<S> p = mind();
		p.go(S.LUNGE, "in reach");
		assertTrue(p.settling());
		for (int i = 0; i < 8; i++) {
			p.tick();
		}
		assertFalse(p.settling());
	}

	@Test
	void historyKeepsTheLastTransitions() {
		Phases<S> p = mind();
		for (int i = 0; i < Phases.HISTORY + 5; i++) {
			p.go(i % 2 == 0 ? S.CHASE : S.IDLE, "flip " + i);
		}
		assertEquals(Phases.HISTORY, p.history().size());
		assertTrue(p.get().contains("flip " + (Phases.HISTORY + 4)));
	}

	@Test
	void attemptsGiveUpThenSkipTheTargetForAWhile() {
		Attempts<String> a = new Attempts<>(3, 100);
		assertFalse(a.fail("cover", 0));
		assertFalse(a.fail("cover", 1));
		assertTrue(a.fail("cover", 2));
		assertTrue(a.skipped("cover", 50));
		assertFalse(a.skipped("cover", 102));
	}

	@Test
	void giveUpSkipsAtOnce() {
		Attempts<String> a = new Attempts<>(3, 100);
		assertFalse(a.fail("spot", 0));
		a.giveUp("spot", 10);
		assertEquals(0, a.failures());
		assertTrue(a.skipped("spot", 20));
		assertFalse(a.skipped("spot", 111));
	}
}
