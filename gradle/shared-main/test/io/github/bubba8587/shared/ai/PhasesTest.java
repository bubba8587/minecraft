// dte:A4
package io.github.bubba8587.shared.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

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
	void aResumedStateKeepsItsTimeBeatAndLimit() {
		Phases<S> p = mind();
		p.resume(S.LUNGE, 5, "loaded");
		assertEquals(S.LUNGE, p.state());
		assertEquals(5, p.ticksIn());
		assertTrue(p.settling());
		for (int i = 0; i < 3; i++) {
			p.tick();
		}
		assertFalse(p.settling());
		for (int i = 0; i < 11; i++) {
			p.tick();
		}
		assertEquals(S.LUNGE, p.state());
		p.tick();
		assertEquals(S.REST, p.state());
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

	enum A { IDLE, TELL, STRIKE, RECOVER }

	@Test
	void rangedLimitsVaryButStayInRange() {
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (long seed = 0; seed < 40; seed++) {
			Phases<S> p = Phases.of("r", S.class).random(new java.util.SplittableRandom(seed))
					.openEnded(S.IDLE, "waits").limit(S.CHASE, 50, 100, S.IDLE).limit(S.LUNGE, 5, S.IDLE).limit(S.REST, 5, S.IDLE).start(S.IDLE);
			p.go(S.CHASE, "go");
			int n = 0;
			while (p.is(S.CHASE)) {
				p.tick();
				n++;
			}
			assertTrue(n >= 50 && n <= 100, "lasted " + n);
			seen.add(n);
		}
		assertTrue(seen.size() > 5, "ranged limits should vary: " + seen);
	}

	@Test
	void plannedStepsFinishAndHooksRunOnEveryExit() {
		java.util.List<String> log = new java.util.ArrayList<>();
		Phases<A> p = Phases.of("attack", A.class)
				.openEnded(A.IDLE, "waits for a target")
				.then(A.TELL, 10, A.STRIKE).then(A.STRIKE, 3, A.RECOVER).limit(A.RECOVER, 20, A.IDLE)
				.cooldown(A.TELL, 100, 100)
				.onExit(A.STRIKE, r -> log.add("strike over: " + r))
				.onEnter(A.RECOVER, r -> log.add("recover: " + r))
				.start(A.IDLE);
		assertTrue(p.go(A.TELL, "target in reach"));
		for (int i = 0; i < 13; i++) {
			p.tick();
		}
		assertTrue(p.is(A.RECOVER), p.get());
		assertEquals(List.of("strike over: finished", "recover: finished"), log);
		assertTrue(p.history().get(1).to() == A.STRIKE && p.history().get(1).reason().equals("finished"));
		for (int i = 0; i < 20; i++) {
			p.tick();
		}
		assertTrue(p.is(A.IDLE));
		assertTrue(p.history().getLast().reason().startsWith("timed out"));
		assertFalse(p.ready(A.TELL));
		assertFalse(p.go(A.TELL, "again too soon"));
		for (int i = 0; i < 100; i++) {
			p.tick();
		}
		assertTrue(p.go(A.TELL, "cooled down"));
	}

	@Test
	void everySpreadsScansAcrossTicks() {
		java.util.Set<Long> firsts = new java.util.HashSet<>();
		for (long seed = 0; seed < 20; seed++) {
			Every e = new Every(20, new java.util.SplittableRandom(seed));
			int due = 0;
			long first = -1;
			for (long t = 0; t < 200; t++) {
				if (e.due(t)) {
					due++;
					if (first < 0) {
						first = t;
					}
				}
			}
			assertTrue(due >= 9 && due <= 10, "fired " + due);
			firsts.add(first);
		}
		assertTrue(firsts.size() > 5, "offsets should differ: " + firsts);
	}

	@Test
	void everyStillFiresWhenAskedOnlyEveryOtherTick() {
		for (long seed = 0; seed < 20; seed++) {
			Every e = new Every(20, new java.util.SplittableRandom(seed));
			int due = 0;
			for (long t = 0; t < 400; t += 2) {
				if (e.due(t)) {
					due++;
				}
			}
			assertTrue(due >= 19 && due <= 20, "seed " + seed + " fired " + due + " times in 400 ticks asked every other tick");
		}
	}

	@Test
	void everyDoesNotDoubleFireAfterAPause() {
		Every e = new Every(20, new java.util.SplittableRandom(7));
		assertTrue(e.due(0) || e.due(20));
		assertTrue(e.due(200));
		assertFalse(e.due(201), "should wait a full period after a pause");
		assertFalse(e.due(219));
		assertTrue(e.due(220));
	}

	@Test
	void resumeSetsElapsedTicksBeforeRunningOnEnter() {
		int[] seenTicks = { -1 };
		boolean[] seenSettling = { true };
		Phases<S>[] box = new Phases[1];
		box[0] = Phases.of("r", S.class)
				.openEnded(S.IDLE, "waits")
				.limit(S.CHASE, 100, S.IDLE)
				.limit(S.LUNGE, 20, S.REST)
				.limit(S.REST, 30, S.IDLE)
				.beat(S.LUNGE, 8)
				.onEnter(S.LUNGE, r -> {
					seenTicks[0] = box[0].ticksIn();
					seenSettling[0] = box[0].settling();
				})
				.start(S.IDLE);
		box[0].resume(S.LUNGE, 10, "loaded");
		assertEquals(10, seenTicks[0]);
		assertFalse(seenSettling[0]);
	}

	@Test
	void trackedMindDescribesLiveMindAndClearAllEmpties() {
		Object mob = new Object();
		Phases<S> p = mind().track(mob);
		assertTrue(Phases.describe(mob).contains("test IDLE"));
		Phases.clearAll();
		assertEquals("", Phases.describe(mob));
	}

	@Test
	void trackingFromManyThreadsLosesNoMindAndServerStopForgetsThem() throws Exception {
		int threads = 8;
		int each = 2000;
		Object[][] mobs = new Object[threads][each];
		Object[][] minds = new Object[threads][each];
		java.util.concurrent.CountDownLatch go = new java.util.concurrent.CountDownLatch(1);
		java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
		List<java.util.concurrent.Future<?>> done = new java.util.ArrayList<>();
		for (int t = 0; t < threads; t++) {
			Object[] mine = mobs[t];
			Object[] held = minds[t];
			done.add(pool.submit(() -> {
				go.await();
				for (int i = 0; i < each; i++) {
					mine[i] = new Object();
					held[i] = mind().track(mine[i]);
					Phases.describe(mine[i / 2]);
				}
				return null;
			}));
		}
		go.countDown();
		for (java.util.concurrent.Future<?> f : done) {
			f.get(30, java.util.concurrent.TimeUnit.SECONDS);
		}
		pool.shutdown();
		int lost = 0;
		for (Object[] row : mobs) {
			for (Object mob : row) {
				lost += Phases.describe(mob).contains("test IDLE") ? 0 : 1;
			}
		}
		assertEquals(0, lost, "minds tracked from worldgen threads must all be findable");
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(null);
		assertEquals("", Phases.describe(mobs[0][0]), "server stop forgets every tracked mind");
	}

	@Test
	void attemptsRememberABoundedNumberOfTargets() {
		Attempts<Integer> a = new Attempts<>(1, 1000);
		for (int i = 0; i < Attempts.MAX_REMEMBERED + 10; i++) {
			a.fail(i, i);
		}
		assertTrue(a.skipped(Attempts.MAX_REMEMBERED + 9, 50));
		assertFalse(a.skipped(0, 50));
	}
}
