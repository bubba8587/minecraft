# Reworked Mining: "won't drop" clarity, built (docs report, 2026-11-29)

Builder's report for the docs merge. Design: `docs/reports/mining-nodrop-design-2026-11-29.md` (main checkout, uncommitted). The owner replaced the design's 30 s floor mid-build with "vanilla but tuned down" (below). Choices marked **(builder)** are mine, for the owner to confirm.

## For the player page (`player-docs/`, Reworked Mining)

- A pickaxe too weak for a block (copper on gold ore, stone on diamond ore, wood or gold on deepslate) still breaks it, but **twice as slowly as in vanilla**, and the block drops nothing. A copper pickaxe on a gold block takes about 6 s.
- While you hold it on that block, the pick **skips off with a high metallic tink and a few sparks** where you're hitting: first after a moment, then once a second. Bare hands and non-tools don't get it.
- Efficiency, Haste and mining-speed gems still speed it up.

## For `specs/reworked-mining.md`

Replace the "Planned: make 'won't drop' easy to tell from 'slow'" section with a built section. Also fix its numbers: copper on a gold block was **3.0 s** on our curve, not 15 s (vanilla keeps the tier's speed and only divides by 100 instead of 30; 15 s is a bare hand).

### Speed rule (owner, 2026-11-29: "30s floor is too much. sometimes people need to get a block removed. get closer to 'vanilla but tuned down'")

- Applies when the held item has a tool component, is the right **type** for the block (its own speed on the block is above 1) and the block needs a better tool to drop (`state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)`, vanilla's harvest check on synced data, so client and server agree).
- Speed = (vanilla tool speed + vanilla's flat Efficiency bonus) x `MiningTuning.NO_DROP_FACTOR` (0.5), and never below a bare hand on that block (fist speed 1 x our fist factor). Vanilla's incorrect-tool divisor (100) applies as usual, so it takes **twice vanilla's time**.
- Our tier curve (stone/deepslate/other factors) and our Efficiency multiplier are **not** used on those blocks: the rule is vanilla times 0.5. That includes wood and gold on `#harsh_deepslate` (now 15 s and 2.5 s, see below).
- Wrong tool types (axe, shovel, hoe, sword, shears on stone) keep vanilla's speed 1, unchanged. Fists and non-tools are unchanged (fist curve).
- Haste, Mining Fatigue, `minecraft:block_break_speed` (Infused Gems), water and air apply afterwards in `Player.getDestroySpeed`, as before.
- Works for other mods' tools too (any tool component; no list of our items).
- Drop cells, wear and copper's harvest level are unchanged.
- Code: `MiningCurve.speed` (no-drop branch before the tier lookup), `MiningCurve.wontDrop`, `PlayerMixin` (passes vanilla's flat Efficiency in and takes it back out of the attribute add so it isn't counted twice).

### Break times, before and after (seconds on the ground, no Haste, no Efficiency)

"Before" is today's curve (the design doc's table 1), "after" is the built rule. Only no-drop cells (x) change; drop cells are identical and listed once. Fist cells don't change (shown for the bare-hand comparison).

| Block (hardness) | Fist | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| stone (1.5) | 46.9 x | 3.5 | 0.3 | 0.8 | 0.5 | 0.4 | 0.4 | 0.3 | 0.2 |
| deepslate (3) | 93.8 x | **22.8 -> 15.0 x** | **3.8 -> 2.5 x** | 9.0 | 2.2 | 1.9 | 1.9 | 0.6 | 0.5 |
| cobbled deepslate (3.5) | 109 x | **26.6 -> 17.5 x** | **4.5 -> 3.0 x** | 10.5 | 2.6 | 2.2 | 2.2 | 0.7 | 0.5 |
| iron ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | 1.7 | 0.9 | 0.8 | 0.8 | 0.6 | 0.5 |
| gold ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate gold ore (4.5) | 141 x | **34.1 -> 22.5 x** | **5.7 -> 3.8 x** | **45.0 -> 11.3 x** | **11.2 -> 9.0 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| diamond ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate diamond ore (4.5) | 141 x | **34.1 -> 22.5 x** | **5.7 -> 3.8 x** | **45.0 -> 11.3 x** | **11.2 -> 9.0 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| redstone ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| obsidian (50) | 385 x | **179 -> 250 x** | **20.9 -> 41.7 x** | **83.3 -> 125 x** | **50.0 -> 100 x** | **41.7 -> 83.4 x** | **41.7 -> 83.4 x** | 9.4 | 7.6 |
| gold block (3) | 23.1 x | **10.8 -> 15.0 x** | **1.2 -> 2.5 x** | **5.0 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| iron block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | 2.5 | 1.5 | 1.2 | 1.2 | 0.9 | 0.8 |
| diamond block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | **8.3 -> 12.5 x** | **5.0 -> 10.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| raw gold block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | **8.3 -> 12.5 x** | **5.0 -> 10.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| ancient debris (30) | 231 x | **107 -> 150 x** | **12.5 -> 25.0 x** | **50.0 -> 75.0 x** | **30.0 -> 60.0 x** | **25.0 -> 50.0 x** | **25.0 -> 50.0 x** | 5.7 | 4.5 |

Things the owner should know about the new numbers:
- **Some no-drop cells get faster than today**, because today's curve slowed wood and stone more than vanilla x2 does: wood on stone-type ores and deepslate 22.8 -> 15 s; wood on deepslate ores 34.1 -> 22.5 s; gold on deepslate 3.8 -> 2.5 s and on deepslate ores 5.7 -> 3.8 s; **stone on deepslate gold/diamond ore 45 -> 11.3 s**; copper on deepslate ores 11.2 -> 9 s.
- **Wood and gold on deepslate** (the owner asked): wood 15.0 s (was 22.8), gold 2.5 s (was 3.8); cobbled deepslate 17.5 s and 3.0 s. Gold on deepslate (2.5 s, nothing) is still much quicker than stone on deepslate (9 s, drops), so for gold the tink and sparks carry the signal, not the speed.
- The bare-hand limit no longer bites on any cell of this table (x0.5 never drops a vanilla tool below a fist here); it only matters for slow modded tools (tested with a speed-1.2 pickaxe on a gold block: 23.1 s, the bare-hand time).
- Obsidian and ancient debris below diamond double: iron on obsidian 41.7 -> 83.4 s.

With Efficiency, Haste, gems:
- Efficiency counts as vanilla's flat bonus, then x0.5 **(builder)**: Efficiency V copper on gold ore 1.0 s (vanilla 0.5 s); Efficiency V iron on obsidian 15.7 s (vanilla 7.85 s). The owner said "Efficiency DOES apply again, as in vanilla"; I read that as vanilla's flat bonus inside the x0.5, so every no-drop cell is exactly twice vanilla. The alternative (our Efficiency multiplier) would make Efficiency V copper on gold ore 1.45 s.
- Haste II x1.4: copper on gold ore 4.3 s. A +50% `block_break_speed` gem: 4.0 s.

### The cue (cue A, "tink and sparks")

- When: the block needs a better tool to drop, the main-hand item has a tool component (fists and non-tools: no cue), the player is mining it (not creative or spectator), the block's hardness is above 0. Plays on tick 4 of holding (0.2 s), then every 20 ticks (1 s). Any tool type gets it, including an axe on stone (design's edge-case table).
- Sound: `minecraft:block.iron.hit` (`SoundEvents.IRON_HIT`), `SoundSource.BLOCKS`, volume 0.3, pitch 1.6-1.8 random. Subtitle "Block breaking".
- Particles: 3 x `minecraft:electric_spark`, each sent on its own (count 0) so it flies outward: placed where the player's aim meets the hit face **(builder; the design said face centre)**, scattered up to 0.12 blocks across the face, 0.03 out from it; velocity = face normal + up to 0.8 sideways + 0.25 up, x 0.5 (the particle scales it by 0.25 again). They live 2-3 ticks and brighten over their life (vanilla `GlowParticle` adds block emission by age), so in the dark they're dim on their first frame and bright on the next.
- Server-sent (vanilla sound and particle packets; everyone within range sees and hears it), from a `ServerPlayerGameMode.tick` mixin at the `levelEvent` call in the "is destroying a block" branch, next to vanilla's own repeating hit effects.
- Tuning in `MiningTuning`: `NO_DROP_CUE_FIRST_TICK` 4, `NO_DROP_CUE_INTERVAL` 20, `NO_DROP_CUE_VOLUME` 0.3, `NO_DROP_CUE_PITCH_MIN/MAX` 1.6/1.8, `NO_DROP_SPARKS` 3, `NO_DROP_SPARK_SPREAD` 0.12, `NO_DROP_SPARK_SPEED` 0.5.
- Code: `curve/NoDropCue` (`shouldCue`, `applies`, `play`, a `played()` counter for tests), `mixin/ServerPlayerGameModeMixin`.

### Client test part

`nodrop` (`-PclientTests=nodrop`, class `NoDropClientGameTest`): a stone wall with gold ore at eye height, the player 2.5 blocks away in survival. Holds attack with a copper pickaxe and screenshots the first spark burst on two consecutive ticks, in daylight and sealed in a dark stone box at midnight, at 16x and 32x; then an iron pickaxe (no sparks, asserts the cue never played); then one shot with the HUD and subtitles on. Sound check: a `SoundEventListener` on the client `SoundManager` must hear `minecraft:block.iron.hit` above pitch 1.5 with copper and never with iron (skipped with a log line if the sound engine heard nothing at all, as on a headless CI box).

### Milestone test objectives (one line per class)

- `BubbasReworkedMiningCoreGameTest.wrongTierTakesTwiceVanilla` (core): copper on gold ore and on a gold block 120 ticks; iron on obsidian 1667; stone on deepslate unchanged at 180; `shouldCue` true for copper on gold ore at ticks 4 and 24, false at 5, false for iron and for an empty hand.
- `MiningMilestoneGameTest.noDropTable`: every cell of the "after" table above, drop and no-drop, including whether it drops.
- `MiningMilestoneGameTest.noDropWithEfficiencyHasteAndGems`: Efficiency V copper on gold ore 20 ticks, Efficiency V iron on obsidian 313; Haste II copper on gold ore 86; +50% `block_break_speed` 80.
- `MiningMilestoneGameTest.noDropOnlyForTheRightToolType`: iron axe on stone 150 ticks (speed 1), iron pickaxe on a log 60 (vanilla); an untagged pickaxe (hand-built tool component, speed 6, can't harvest iron-level) with Efficiency V: gold ore 19 ticks (Efficiency counted once), iron ore 3 (vanilla); an untagged speed-1.2 pickaxe on a gold block 462 (bare hand).
- `MiningMilestoneGameTest.noDropCueTiming`: no cue in creative, on dirt, or on a block the tool harvests; an axe on stone does cue; a survival player starting to mine gold ore with copper and ticking 45 times plays the cue exactly 3 times (ticks 4, 24, 44).

## Builder's choices to confirm

- Efficiency on no-drop blocks is vanilla's flat bonus inside the x0.5 (see above).
- Sparks spawn at the aimed point on the face, not the face centre.
- Sparks fly outward with a slight upward lift (0.25), each sent as its own particle.
- The design's "30 s floor" constant `NO_DROP_FLOOR_TICKS` was never shipped; `NO_DROP_FACTOR` replaced it.
