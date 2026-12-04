// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind.Stare;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind.State;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import org.junit.jupiter.api.Test;

/** Unit tests: the camp member's states and its stare at the leash (specs/monster-camps/minds.md), with no server. */
class CampMemberMindTest {
	@Test
	void aStareLastsTwoToFourSecondsThenWalksHome() {
		int shortest = Integer.MAX_VALUE;
		int longest = 0;
		for (long seed = 0; seed < 200; seed++) {
			Phases<State> p = CampMemberMind.phases(new SplittableRandom(seed));
			p.go(State.STARING, "let go at the leash");
			assertTrue(p.settling(), "a stare starts with its beat");
			int ticks = 0;
			while (p.is(State.STARING)) {
				p.tick();
				ticks++;
				if (ticks == CampTuning.STARE_BEAT) {
					assertFalse(p.settling(), "the beat ends after " + CampTuning.STARE_BEAT + " ticks");
				}
				assertTrue(ticks <= CampTuning.STARE_MAX_TICKS, "a stare outlasted its limit");
			}
			assertEquals(State.WALKING_HOME, p.state(), "a stare ends walking home");
			assertEquals("finished", p.history().get(p.history().size() - 1).reason(), "a planned step, not a rescue");
			shortest = Math.min(shortest, ticks);
			longest = Math.max(longest, ticks);
		}
		assertEquals(CampTuning.STARE_MIN_TICKS, shortest, "shortest stare");
		assertTrue(longest >= CampTuning.STARE_MAX_TICKS - 2, "longest stare " + longest);
	}

	@Test
	void everyStateEndsOrRestsAtHome() {
		Phases<State> p = CampMemberMind.phases(new SplittableRandom(1));
		for (State s : State.values()) {
			if (s == State.HOME) {
				continue;
			}
			p.go(s, "test");
			for (int i = 0; i < 5000 && !p.is(State.HOME); i++) {
				p.tick();
			}
			assertEquals(State.HOME, p.state(), s + " never leads back home");
		}
	}

	@Test
	void aHitDuringAStareIsAnsweredEvenInItsBeat() {
		assertEquals(Stare.FIGHT, stare(false, true, false, false, true, 0, false, false), "a surface member fights back");
		assertEquals(Stare.CHASE_HITTER, stare(true, true, true, false, true, 0, false, false), "a guard hit from within its leash chases");
		assertEquals(Stare.WATCH_HITTER, stare(true, true, false, false, false, 0, false, false), "a guard hit from past its leash watches the hitter");
		assertEquals(Stare.FIGHT, stare(false, true, false, true, false, 0, false, false), "a hit outranks the watched player leaving");
	}

	@Test
	void theWatchedPlayerGoneEndsTheStare() {
		for (boolean guard : new boolean[] {false, true}) {
			assertEquals(Stare.WALK_HOME, stare(guard, false, false, true, true, 0, false, false), "dead, gone or creative, even in the beat");
		}
	}

	@Test
	void afterTheBeatItWatchesUntilThePlayerLeavesSightRangeOrComesBack() {
		for (boolean guard : new boolean[] {false, true}) {
			assertEquals(Stare.WATCH, stare(guard, false, false, false, false, 0, false, false), "a player standing past the leash is watched");
			assertEquals(Stare.WATCH, stare(guard, false, false, false, true, 0, false, true), "the beat: no chase on the tick it decides");
			assertEquals(Stare.CHASE, stare(guard, false, false, false, false, 0, false, true), "back inside the leash: chased again");
			assertEquals(Stare.WATCH, stare(guard, false, false, false, false, 1, false, true), "back but just out of sight: not chased");
			assertEquals(Stare.WATCH, stare(guard, false, false, false, false, CampTuning.STARE_UNSEEN - 1, false, false), "a moment behind a tree");
			assertEquals(Stare.WALK_HOME, stare(guard, false, false, false, false, CampTuning.STARE_UNSEEN, false, false), "out of sight a second");
			assertEquals(Stare.WALK_HOME, stare(guard, false, false, false, false, 0, true, false), "past its follow range");
		}
	}

	@Test
	void theComeBackLineSitsInsideTheLeash() {
		assertTrue(CampTuning.STARE_COME_BACK > 0 && CampTuning.STARE_COME_BACK < CampTuning.CHASE_LEASH, "a margin inside both leashes");
		assertTrue(CampTuning.STARE_BEAT < CampTuning.STARE_MIN_TICKS, "the beat ends before the shortest stare");
	}

	@Test
	void burningEndsAStareAfterItsBriefBeat() {
		assertEquals(Stare.WATCH, CampMemberMind.stare(false, false, false, false, true, true, 0, false, false), "brief stare during the beat even while burning");
		assertEquals(Stare.WALK_HOME, CampMemberMind.stare(false, false, false, false, false, true, 0, false, false), "burning ends the stare once the beat is done");
		assertEquals(Stare.FIGHT, CampMemberMind.stare(false, true, false, false, false, true, 0, false, false), "a hit still outranks burning");
	}

	private static Stare stare(boolean guard, boolean hit, boolean hitInReach, boolean gone, boolean settling, int unseen, boolean farAway, boolean cameBack) {
		return CampMemberMind.stare(guard, hit, hitInReach, gone, settling, false, unseen, farAway, cameBack);
	}
}
