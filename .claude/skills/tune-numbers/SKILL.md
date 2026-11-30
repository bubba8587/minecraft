---
name: tune-numbers
description: Change or check a gameplay number (mining speed, spawn rate, loot odds, damage, a timing, a rarity) in any Bubba's mod, and show it next to vanilla's before anyone plays it. Use whenever the owner asks to make something faster, slower, rarer, stronger, "smooth", "a bit", "a lot", or asks what a number comes to.
---

# Tune numbers

Numbers are where most of this repo's rework loops came from: the owner's words built literally, the result never printed, the owner left to find out by playing. A round here takes about a minute and ends with a table, not a guess.

1. **Read the owner's rules** for the thing in its spec (the project's spec under `specs/`, often a "rules" or "The curve" list) and `docs/process/tuning.md` ("The owner's words": "smooth" is never compounding; "a bit" is 10-30 %). Write the new rule back in one sentence of player-felt numbers. If it can't be written, ask (with a recommended answer), don't build.
2. **Find the numbers:** every tunable lives in the mod's `*Tuning` class (`grep -rl "class .*Tuning" mods/*/src/main`). Change them there and nowhere else.
3. **If the owner gave rules, they're a test:** add a check per rule in the mod's milestone tests (`MiningMilestoneGameTest.curveFollowsTheOwnersRules` is the model), so later tweaks can't break them.
4. **Print the result:** `python3 tools/report.py --list` shows the reports; `python3 tools/report.py <mod> <report>` runs one (about 20 s, no client) and pastes it into the spec's `<!-- report:... -->` block. No report for this tuning yet? Write one: a method in `<Mod>Reports` (`mods/bubbas_reworked_mining/src/gametest/.../MiningReports.java` is the model), listed under `"bubba-report-gametest"` in the test mod's `fabric.mod.json`. Use `Report.vs(ours, vanilla)` so every cell has vanilla's number and the multiple, and `report.flag(...)` for anything outside the sanity bounds.
5. **Read the multiples and the "Check these" flags** against the sanity table in `docs/process/tuning.md`. Anything far from vanilla needs a reason the owner gave in so many words; otherwise it's your misreading: fix it and print again. Never ask the owner whether an extreme number is too extreme.
6. **Pure maths with no world** (a curve formula, a weighting) gets a JUnit test in `mods/<mod>/src/test/java` (`./gradlew :<mod>:test`, a few seconds; `MiningTuningTest` is the model).
7. **Tell the owner** the rule as you understood it and the key rows of the table ("bare hand on stone: 12 s, vanilla 7.5, x1.6"), in the end-of-task message. The spec now shows the full table.
