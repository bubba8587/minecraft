// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoMind.Senses;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoMind.State;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The Echo's mind and its sums (specs/totems-artifacts/echoes.md, "The mind"). */
class EchoMindTest {
	/** A body that records what it was told and finds a spot behind when allowed. */
	static final class FakeBody implements EchoMind.Body {
		int vanished;
		int dissolved;
		int removed;
		boolean spotFree = true;
		int spotAsks;

		@Override
		public void vanish() {
			vanished++;
		}

		@Override
		public boolean reappearBehind() {
			spotAsks++;
			return spotFree;
		}

		@Override
		public void dissolve() {
			dissolved++;
		}

		@Override
		public void remove() {
			removed++;
		}
	}

	private static Senses with(boolean stared, boolean hurt, boolean inReach) {
		return new Senses(true, stared, hurt, inReach, false, false);
	}

	/** Ticks until the mind is in {@code state}, failing after {@code max}. */
	private static int until(EchoMind mind, Senses senses, State state, int max) {
		for (int i = 1; i <= max; i++) {
			mind.tick(senses);
			if (mind.is(state)) {
				return i;
			}
		}
		throw new AssertionError("not " + state + " within " + max + " ticks: " + mind.state());
	}

	private static void run(EchoMind mind, Senses senses, int ticks) {
		for (int i = 0; i < ticks; i++) {
			mind.tick(senses);
		}
	}

	@Test
	void staredAtItVanishesThenComesBackBehindAndFights() {
		FakeBody body = new FakeBody();
		EchoMind mind = new EchoMind(body, new SplittableRandom(1), null, false);
		assertEquals(State.STALK, mind.state());
		mind.tick(with(true, false, false));
		assertEquals(State.SEEN, mind.state());
		assertTrue(mind.settling(), "the stare starts with a beat");
		run(mind, Senses.quiet(), EchoTuning.SEEN_TICKS);
		assertEquals(State.HIDDEN, mind.state());
		assertEquals(1, body.vanished);
		run(mind, Senses.quiet(), EchoTuning.HIDDEN_MOMENT_MIN_TICKS - 2);
		assertEquals(State.HIDDEN, mind.state(), "it stays gone for a moment first");
		assertEquals(0, body.spotAsks);
		until(mind, Senses.quiet(), State.REAPPEAR, EchoTuning.HIDDEN_MOMENT_MAX_TICKS);
		assertTrue(mind.settling(), "back, it stands a moment before it moves");
		assertEquals(EchoTuning.REAPPEAR_TICKS, until(mind, Senses.quiet(), State.ATTACK, EchoTuning.REAPPEAR_TICKS));
	}

	@Test
	void staringWhileItFightsChangesNothing() {
		EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(2), null, false);
		mind.tick(with(false, false, true));
		assertEquals(State.ATTACK, mind.state());
		run(mind, new Senses(true, true, false, true, true, false), 100);
		assertEquals(State.ATTACK, mind.state());
	}

	@Test
	void hitWhileStalkingItVanishes() {
		EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(3), null, false);
		mind.tick(with(false, true, false));
		assertEquals(State.SEEN, mind.state());
	}

	@Test
	void noSpotBehindItFadesAndLeaves() {
		FakeBody body = new FakeBody();
		body.spotFree = false;
		EchoMind mind = new EchoMind(body, new SplittableRandom(4), null, false);
		mind.tick(with(true, false, false));
		run(mind, Senses.quiet(), EchoTuning.SEEN_TICKS + EchoTuning.HIDDEN_MAX_TICKS);
		assertEquals(State.FADE, mind.state());
		assertEquals(1, body.dissolved);
		run(mind, Senses.quiet(), EchoTuning.FADE_TICKS);
		assertEquals(State.GONE, mind.state());
		assertEquals(1, body.removed);
	}

	@Test
	void neverSeenItComesForYouAnyway() {
		EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(5), null, false);
		int ticks = until(mind, Senses.quiet(), State.SEEN, EchoTuning.STALK_MAX_TICKS);
		assertTrue(ticks >= EchoTuning.STALK_MIN_TICKS, "it stalks its full time first: " + ticks);
	}

	@Test
	void outOfReachInTheFightItVanishesAgainThenFades() {
		FakeBody body = new FakeBody();
		EchoMind mind = new EchoMind(body, new SplittableRandom(6), null, false);
		mind.tick(with(true, false, false));
		until(mind, Senses.quiet(), State.ATTACK, EchoTuning.SEEN_TICKS + EchoTuning.HIDDEN_MAX_TICKS);
		// Landing hits keeps it fighting
		run(mind, new Senses(true, false, false, true, true, false), 60);
		assertEquals(State.ATTACK, mind.state());
		// No contact: it vanishes again, but not before its last vanish has cooled down
		int ticks = until(mind, Senses.quiet(), State.SEEN, EchoTuning.NO_CONTACT_TICKS + EchoTuning.VANISH_COOLDOWN_MAX_TICKS);
		assertTrue(ticks >= EchoTuning.NO_CONTACT_TICKS, "only after a long spell with no contact: " + ticks);
		until(mind, Senses.quiet(), State.ATTACK, EchoTuning.SEEN_TICKS + EchoTuning.HIDDEN_MAX_TICKS);
		run(mind, Senses.quiet(), EchoTuning.NO_CONTACT_TICKS);
		assertEquals(State.FADE, mind.state(), "out of reach after its last vanish, it fades");
		assertEquals(EchoTuning.MAX_VANISHES, body.vanished);
	}

	@Test
	void outOfReachAfterItsLastVanishItFadesInsteadOfLooping() {
		FakeBody body = new FakeBody();
		EchoMind mind = new EchoMind(body, new SplittableRandom(14), null, false);
		mind.tick(with(true, false, false));
		Senses landing = new Senses(true, false, false, true, true, false);
		for (int vanish = 1; vanish <= EchoTuning.MAX_VANISHES; vanish++) {
			until(mind, Senses.quiet(), State.ATTACK, EchoTuning.SEEN_TICKS + EchoTuning.HIDDEN_MAX_TICKS);
			assertEquals(vanish, mind.vanishes());
			// Fighting long enough for the vanish to cool down keeps it in ATTACK
			run(mind, landing, EchoTuning.VANISH_COOLDOWN_MAX_TICKS);
			assertEquals(State.ATTACK, mind.state());
			if (vanish < EchoTuning.MAX_VANISHES) {
				until(mind, Senses.quiet(), State.SEEN, EchoTuning.NO_CONTACT_TICKS + 1);
			}
		}
		int ticks = until(mind, Senses.quiet(), State.FADE, EchoTuning.NO_CONTACT_TICKS + 1);
		assertEquals(EchoTuning.NO_CONTACT_TICKS, ticks, "out of reach after its last vanish, it fades");
		assertEquals(EchoTuning.MAX_VANISHES, body.vanished);
		until(mind, Senses.quiet(), State.GONE, EchoTuning.FADE_TICKS);
	}

	@Test
	void everyStateFadesWhenTheCarrierIsGone() {
		Senses gone = new Senses(false, false, false, false, false, false);
		for (boolean waiting : new boolean[] {false, true}) {
			EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(7), null, waiting);
			mind.tick(gone);
			assertEquals(State.FADE, mind.state());
		}
		EchoMind fighting = new EchoMind(new FakeBody(), new SplittableRandom(8), null, false);
		fighting.tick(with(false, false, true));
		fighting.tick(gone);
		assertEquals(State.FADE, fighting.state());
	}

	@Test
	void aWardDoesNothing() {
		for (boolean waiting : new boolean[] {false, true}) {
			EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(9), null, waiting);
			mind.tick(Senses.quiet());
			assertTrue(mind.state() != State.FADE, "nothing in its senses is a ward: " + mind.state());
		}
	}

	@Test
	void theFinalityEchoWaitsThroughStaresUntilTheCarrierLeaves() {
		EchoMind mind = new EchoMind(new FakeBody(), new SplittableRandom(10), null, true);
		assertEquals(State.WAIT, mind.state());
		run(mind, with(true, false, true), 200);
		assertEquals(State.WAIT, mind.state(), "stares and closeness don't end the wait");
		mind.tick(new Senses(true, false, false, false, false, true));
		assertEquals(State.ATTACK, mind.state());
	}

	@Test
	void theFinalityEchoAttacksWhenHitOrWhenItsPatienceEnds() {
		EchoMind hit = new EchoMind(new FakeBody(), new SplittableRandom(11), null, true);
		hit.tick(with(false, true, false));
		assertEquals(State.ATTACK, hit.state());
		EchoMind patient = new EchoMind(new FakeBody(), new SplittableRandom(12), null, true);
		run(patient, Senses.quiet(), EchoTuning.WAIT_MAX_TICKS);
		assertEquals(State.ATTACK, patient.state());
	}

	@Test
	void theFinalityEchoNeverLeavesTheFightButStepsBackInWhenStuck() {
		FakeBody body = new FakeBody();
		EchoMind mind = new EchoMind(body, new SplittableRandom(13), null, true);
		mind.tick(new Senses(true, false, false, false, false, true));
		assertEquals(State.ATTACK, mind.state());
		run(mind, Senses.quiet(), EchoTuning.ATTACK_BEAT);
		// Long past a hunting Echo's fight limit and with no contact, it stays fighting and keeps re-closing
		run(mind, Senses.quiet(), EchoTuning.ATTACK_MAX_TICKS * 2);
		assertEquals(State.ATTACK, mind.state());
		assertTrue(body.spotAsks > 2, "out of reach it repositions: " + body.spotAsks);
		assertEquals(0, body.vanished, "it never vanishes");
		// It still fades when its carrier leaves
		mind.tick(new Senses(false, false, false, false, false, false));
		assertEquals(State.FADE, mind.state());
	}

	@Test
	void spotsBehindStartStraightBehindAtThreeBlocks() {
		// Facing south (yaw 0) at the origin: straight behind is north (negative z)
		List<BlockPos> spots = EchoMind.behind(new Vec3(0.5, 64.0, 0.5), 0.0F);
		assertEquals(new BlockPos(0, 64, -3), spots.getFirst());
		for (BlockPos pos : spots) {
			assertTrue(pos.getZ() <= 1, "every spot is behind or beside, never in front: " + pos);
		}
		// Facing east (yaw -90): behind is west
		assertEquals(new BlockPos(-3, 64, 0), EchoMind.behind(new Vec3(0.5, 64.0, 0.5), -90.0F).getFirst());
	}

	@Test
	void theFinalityEchoTriesBehindFirstThenAllRoundTheCarrier() {
		Vec3 feet = new Vec3(0.5, 64.0, 0.5);
		List<BlockPos> behind = EchoMind.behind(feet, 0.0F);
		List<BlockPos> all = EchoMind.anywhereNear(feet, 0.0F);
		assertEquals(behind, all.subList(0, behind.size()), "every spot behind comes first, in the same order");
		assertTrue(all.contains(new BlockPos(0, 64, 3)), "straight in front is tried last of all");
		assertTrue(all.contains(new BlockPos(3, 64, 0)) && all.contains(new BlockPos(-3, 64, 0)), "both sides are tried");
	}

	@Test
	void theStareConeIsTightAndNarrowsWithDistance() {
		double near = EchoMind.stareHalfAngleDegrees(4.0);
		double mid = EchoMind.stareHalfAngleDegrees(8.0);
		double far = EchoMind.stareHalfAngleDegrees(16.0);
		assertTrue(near > mid && mid > far);
		assertTrue(near < 12.0 && far > 4.0, near + " / " + far);
		// Wider than the Enderman's (0.025) at every distance, so a glance at its body counts
		assertTrue(EchoTuning.STARE_CONE > 0.025);
	}
}
