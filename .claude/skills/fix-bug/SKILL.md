---
name: fix-bug
description: Fix a bug, a playtest report, a flaky test or a backlog line in any Bubba's mod by finding the cause and fixing every place it lives, not just the sentence that reported it. Use for any "X is broken", "X doesn't work", a failing or flaky test, or a backlog item describing wrong behaviour.
---

# Fix the class, not the line

The procedure is `docs/process/fixing.md`; this is the checklist.

1. **Reproduce fast:** a unit test, a report or trace (`python3 tools/report.py`), or one server test alone (`./gradlew :<mod>:runGameTest -PgametestFilter='<mod>-test:<id>*' -PrerunGametests`). A client boot only if the bug is how something looks. For a flaky test, loop it alone 20 times.
2. **Name the cause in one sentence** about the mechanism ("accepts the first spot vanilla offers, often at right angles"), not the symptom ("sidesteps").
3. **Find the siblings:** grep every mod for the same call, loop or assumption; `python3 tools/vanilla-lint.py` lists known hand-rolled shapes. Write the list down.
4. **Vanilla has it?** (`specs/vanilla-subsystems.md`) Then the fix is using it at every sibling.
5. **Fix where the cause lives:** the shared helper (`gradle/shared-main/`, `gradle/shared-gametest/`), the goal or mind every mob uses, the generator, the rule. A mob AI bug is usually a missing exit, check or beat: the `mob-behavior` skill.
6. **Catch the class:** a test or milestone objective that would have caught it, a lint rule, a report flag. A test checks the rule over every case, never one random roll.
7. **Smells you're patching the symptom:** a new magic retry count or delay, a special case for one mob or block, `if (stuck)` recovery, a loosened check, the same fix in a second mod this week.
8. **Close it:** delete the backlog line, say in the commit which siblings were fixed, and update the spec's description of how it works (not a history paragraph).
