<!-- dte:A4 -->
# Fixing the class, not the line

A backlog line or a bug report names a **symptom**: "the patrol walked on the sea floor", "the zombie sidestepped instead of fleeing", "the creeper stopped short". Patching that exact sentence (a special case, a retry count, a timer) makes the line true and leaves the cause alive in every sibling. This repo's history has the same few causes fixed one mob at a time: hand-rolled positions and searches replaced with vanilla's a week apart in different mobs, one random roll asserted in a test and "fixed" with a magic retry count in two places, a giant spider's wandering rewritten five times in an hour. The fix is aimed at the cause, and the cause is usually shared.

## The procedure

1. **Reproduce it with the fastest tool that shows it** (`specs/quality.md`, "Which test"): a unit test, a report, or one server game test with `-PgametestFilter`. For a mob, a trace report shows what it did tick by tick (`specs/mob-behavior.md`, "Tracing").
2. **Name the cause in one sentence**, in terms of the mechanism, not the symptom: "the flee goal accepts the first position vanilla offers, which is often at right angles", not "the zombie sidesteps".
3. **Find the siblings.** Grep every mod for the same mechanism: the same vanilla call, the same hand-rolled loop, the same assumption. `python3 tools/vanilla-lint.py` lists known hand-rolled shapes. List what you found.
4. **Check vanilla first** (`specs/vanilla-subsystems.md`): if vanilla has a system for this job, the fix is to use it everywhere the siblings are, not to repair our copy.
5. **Fix it where the cause lives**: a shared helper, the goal every mob uses, the generator, the spec rule. One fix, many call sites. If the cause is in a helper only one mod has, move the helper where every mod can reach it.
6. **Add the check that catches the class**: a unit test on the shared helper, a lint rule in `tools/vanilla-lint.py`, a report flag, a test that checks the rule rather than one roll. A bug fix always ships with a test or a written milestone objective that would have caught it (`specs/quality.md`).
7. **Record it once**: the spec says how the system works now; the commit message says what was wrong and which siblings were fixed ("fixed in creepers, camps, warding").

The backlog line is closed when the cause is fixed, even if the fix looks nothing like the line's wording. If the line asked for something the cause analysis shows is wrong, say so and fix the cause.

## Smells that mean you're patching a symptom

- A new magic number whose only job is to make one case pass (a retry count, a tick delay, a distance fudge).
- A special case for one mob, block or biome inside general code.
- `if (stuck) ...` recovery code instead of finding why it got stuck.
- A test that passes "most of the time", or a check loosened until it passes.
- The same fix landing in a second mod within a week.
- A second rewrite of the same function in one session.

## Flaky tests

A flaky test is a real bug until proven otherwise: in the mod, in the test, or in test isolation. When one flakes:

1. Run it alone, 20 times (`-PgametestFilter=<id> -PrerunGametests` in a loop), and with its batch.
   - **Fails alone or with its own class:** a real bug in the mod or the test; chase it (steps 2-4).
   - **Fails only in a big suite** (owner, 2026-12-10): tests in a big run keep breaking each other, so this is low priority: log it in `specs/quality.md`, "Flaky tests", and don't loop the full suite hunting it. When it recurs or gets in the way, bisect instead of guessing: `python3 tools/bisect-flake.py <mod> <test id>` runs it beside halves of the mod's test classes until one class is left, then fix the leak between that pair (usually test isolation, step 3).
2. Find the cause. The usual ones here: a tick limit on work that waits for other threads (world generation, chunk loading, lighting: the test server spins through ticks as fast as it can meanwhile, so ticks there measure nothing; keep such waits out of core tests and give them generous limits); a test asserting one random outcome instead of the rule (the enderman spawn ring: check every roll lands in the rule's range); shared clock or weather between tests; another test's entities or players nearby; chunk loading order.
3. Fix the cause in the shared place (test isolation lives in `gradle/shared-gametest/`, so every mod gets it).
4. If you can't find it within the task, record what you tried in `specs/quality.md`, "Flaky tests". Never `maxAttempts`, never loosen the check, never skip it.
