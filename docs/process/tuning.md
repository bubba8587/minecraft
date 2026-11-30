<!-- dte:A3 -->
# Tuning numbers: read the owner, then check against vanilla

Most rework loops in this repo were numbers: a mining curve rewritten five times in an hour, lava bubbles made invisible, an Amethyst Golem that sat silent because "day-clock beats" was read as one note per in-game hour. In each the agent built the owner's words literally, never looked at what the result came to, and showed the owner a game to play instead of numbers to check. The bare-hand mining curve came out 300x slower than vanilla and the agent asked whether that was too extreme. It was obvious from the number, and the number was never printed.

## Before you change a number

1. **Write the owner's rule back in one or two sentences**, as numbers a player would feel: "diamond stays vanilla; everything below iron takes about 1.3x vanilla's time on dirt, 1.6x on stone, 3x on deepslate". If you can't, you don't understand it yet: re-read what the owner said, then ask (`deciding.md`).
2. **Turn the rules into a test first** (`MiningMilestoneGameTest.curveFollowsTheOwnersRules` is the model): each rule the owner stated is one check over every case. Then the numbers can change freely and can't break a rule.
3. **Change the numbers in the `*Tuning` class**, the one place they live.
4. **Print them next to vanilla's** with a report (`python3 tools/report.py <mod> <report>`; `specs/quality.md`, "Reports"): our value, vanilla's, and the multiple, for every case a player meets (every tool on every block kind, every mob, every biome, per minute and per hour). Write the report if the tuning class has none yet.
5. **Read the multiples and the flags.** Anything far from vanilla needs a reason the owner gave. Then show the owner the table, not just "it's done, try it".

## Sanity bounds

Unless the owner asked for that size of change in so many words, a result outside these is a misreading. Fix it before anyone sees it.

| Kind of number | Normal range vs vanilla's |
|---|---|
| Time to do something (mine, craft, travel, wait) | 0.5x to 3x |
| How often something happens (spawns, eruptions, sounds, particles) | something a player notices within a minute or two of looking for it; never so rare it looks broken |
| Damage, health, speed | 0.67x to 1.5x for a rework, unless the mob or item is meant to be a boss |
| Drop and loot chances | a find a player meets in their first hours if it's meant to be found; "rare" means once or twice a session, not once a month |
| Anything compounding (a multiplier applied per step, per level or per tier) | check the last step: compounding 1.5x over six steps is 11x |

## The owner's words

How the owner's words have meant numbers here. When a word has a meaning below, use it; when the owner says otherwise, they win.

- **"smooth"**: a continuous curve without jumps between neighbours. It never means compounding or exponential. Each step a similar size; the ends stay sensible.
- **"a bit", "slightly"**: 10-30 %. **"a lot", "much"**: 1.5x to 3x. **"hit harder"** (deepslate vs stone): noticeably more than the step before, not an order of magnitude.
- **"akin to vanilla", "like vanilla"**: vanilla's numbers and ratios unless there's a stated reason to move them.
- **"don't change relative strength"**: keep vanilla's ratios between the things named (check which things: "pre-iron tools relative to iron" is not "every tool").
- **"rare"**: findable in normal play; see the table above.
- **"not hit any particular target number; sensibility and feel are priority"**: the owner wants your judgment, checked against vanilla. It is not permission to ignore the table above.
- A number the owner gave is a rule: keep it exactly unless they change it.

## Timings in mob behaviour and the world

Times are where literal readings go wrong most: per-hour vs per-day vs per-tick, game time vs real time. Print them in real seconds and in "how often a player standing here sees it" before building on them: 20 ticks is one second, an in-game day is 20 real minutes, an in-game hour is 50 real seconds.
