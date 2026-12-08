<!-- dte:A4 -->
# Quality: tick budget

Part of [Quality](../quality.md).

How much server time the whole set costs when many of its systems work at once. Lag spikes so far (2026-12-07) were vanilla first-use costs (the first pickup) made worse by our code stacking work on the same tick; nothing measured the set's server time per tick until this.

- **The busy scene** (`BusyScene` in Wander' gametest source set: its test game loads 7 of the 8 mods, every one but Reworked Mining, which has no per-tick code). 128 x 128 blocks built 9000 blocks from the test areas on forced chunks (`TickingChunks`), on a stone stage 14 deep, in its own environment `busy_night` (midnight; mob griefing off so creepers don't crater it; natural spawning off so every run has the same cast). In it: a medium skeleton camp with its roster spawned; 8 sleepers and a note block played every 1.5 s; 3 creepers watching a survival player who stands still behind a wall; a nest spider in a closed room; a drowned lurking in a pool's shallows; a Stoker (chest of raw iron, coal and beef, a furnace and a smoker), a Scuttler carrying a full barrel between sculk patches, a Tether cycling two lodestones with a pig on its lead, an Amethyst recording a note block; a Glimmer bound to the walker; 4 Warding statues closing a 20-block ward; a one-layer beacon holding a speed gem and one holding a Totem of Growth with saplings; Soulfire Lava; Wander sites; and a survival player sprinting a loop through all of it (unhurtable through Resistance V, still targeted). 100 ticks of warm-up, then 600 recorded.
- **Measuring** (`gradle/shared-gametest/.../TickRecorder.java`, mixins `TickCostMixin`, `BlockEntityTickCostMixin`, `ServerTickCostMixin`, inert unless a recorder runs): each server tick's wall time (the server's own tick times), its server thread CPU time and the stop-the-world garbage collection in it; entity ticks by type and block entity ticks by type; and with sampling on, the server thread's stack about every half millisecond, summed by our outermost frame (a class of ours, or a mixin handler merged into a game class).
- **Report:** `python3 tools/report.py wanderings busyScene` writes `busy-scene` (below) and `busy-scene-slow-ticks` (the 3 slowest ticks by CPU, and where the server thread was in each).
- **The budget:** milestone `BusySceneGameTest.busySceneStaysInBudget` fails if the 95th-percentile tick is over **25 ms** or the worst tick after warm-up over **75 ms**, both server thread CPU time. About 3x what was measured (3 runs on 2026-12-07 without sampling: p95 7.2, 8.1, 7.5 ms; worst 16, 20, 25 ms), so a change that adds a few ms to every tick or one stacked spike shows, and the machine's noise doesn't. 25 ms is half of vanilla's 50 ms tick; 75 ms is a tick and a half, a visible stutter. CPU time, not wall time: on a shared machine (4 cores, another build running) wall time measured the machine (p95 13 to 19 ms over the same runs) and one garbage collection pause a run (33 to 68 ms in a single tick), neither of them our code. 3 of 3 runs passed (14 s each).
- **What it found** (2026-12-07): no steady hot spot. Our code is about 3 ms of a 4 to 7 ms mean tick, spread thin: woken zombies about 0.18 ms each a tick against a vanilla skeleton's 0.1, statue pulses 0.15 ms a tick (each pulse searches the statue POIs round every statue of its group), each golem about 0.1 to 0.2 ms. The worst tick each run (16 to 34 ms CPU, 20 to 33 ticks into recording) is a first use: the Scuttler's first trip underground saves it to NBT (`ScuttlerTransit.send`), and the JVM's first entity save loads and links classes; it happens once a game, like vanilla's first pickup.

<!-- report:busy-scene -->
Every mod but Reworked Mining (no per-tick code) loaded, at night, 128 x 128 blocks far from the test areas: a medium skeleton camp with its roster, 8 sleepers and a note block, 3 watcher creepers on a stood-still player, a nest spider, a lurking drowned, Stoker, Scuttler, Tether and Amethyst golems at work, a Glimmer, 4 Warding statues closing a ward, a gem beacon and a Totem of Growth beacon, Soulfire Lava, Wander sites, and a survival player sprinting a loop through it all. 100 ticks of warm-up, then 600 ticks recorded (server tick time, the whole tick; the game test server runs flat out, so this is work, not waiting).

| Tick | Server time (ms) | Share of vanilla's 50 ms tick | Server thread CPU (ms) |
|---|---|---|---|
| Median | 4.5 | 9.01% | 3.31 |
| 95th percentile | 13.14 | 26.28% | 6.94 |
| Worst | 46.79 | 93.58% | 16.81 |
| Mean | 5.74 | 11.49% | 3.76 |
| Entity ticks (mean) | 3.5 | 7.01% |  |
| Block entity ticks (mean) | 0.11 | 0.22% |  |

Garbage collection (the JVM's stop-the-world pauses, counted in the tick they fell in): 47 ms over 2 ticks. Server time is wall time: it also counts collections and the machine's other work; CPU time is the server thread's own work.
Entities in the scene at the end: 32 (skeleton 8, bubbas_reworked_mobs:woken_skeleton 4, bubbas_reworked_mobs:woken_zombie 4, creeper 3, player 2, bubbas_reworked_mobs:nest_spider 1, bubbas_reworked_mobs:spider_nest 1, bubbas_world_tweaks:amethyst_golem 1, bubbas_world_tweaks:glimmer 1, bubbas_world_tweaks:scuttler_golem 1, bubbas_world_tweaks:stoker_golem 1, bubbas_world_tweaks:tether_golem 1, drowned 1, horse 1, leash_knot 1, pig 1).
Packets sent to the two players: 5.4 a tick.
Scene: camp roster 8; 3 of 5 Wander sites placed.

**Entity ticks by type** (mean ms a tick; our minds and mixins run inside these):

| Type | ms a tick | Ticks of it a tick |
|---|---|---|
| skeleton | 0.73 | 8.01 |
| bubbas_reworked_mobs:woken_zombie | 0.56 | 4.01 |
| creeper | 0.43 | 3.01 |
| bubbas_reworked_mobs:woken_skeleton | 0.34 | 4 |
| drowned | 0.23 | 1 |
| horse | 0.21 | 1 |
| bubbas_reworked_mobs:nest_spider | 0.18 | 1 |
| bubbas_world_tweaks:glimmer | 0.18 | 1 |
| pig | 0.17 | 1 |
| bubbas_world_tweaks:stoker_golem | 0.16 | 1 |

**Block entity ticks by type:**

| Type | ms a tick | Ticks of it a tick |
|---|---|---|
| beacon | 0.05 | 2 |
| furnace | 0.04 | 1 |
| campfire | 0.01 | 1 |
| smoker | 0.01 | 1 |

**Our code** (the outermost frame of one of our mods in 2710 stack samples of the server thread, about one each half millisecond; ms a tick is the share of samples times the mean tick):

| Entry point | Share of samples | ms a tick |
|---|---|---|
| bubbas_reworked_mobs: WokenZombie.tick | 10.63% | 0.61 |
| bubbas_reworked_mobs: WokenSkeleton.tick | 5.54% | 0.32 |
| bubbas_reworked_mobs: NestSpider.tick | 3.25% | 0.19 |
| bubbas_reworked_mobs: CreeperWatchGoal.tick | 2.62% | 0.15 |
| bubbas_world_tweaks: GlimmerEntity.tick | 2.51% | 0.14 |
| bubbas_totems_artifacts: TotemStatueBlock.tick | 2.36% | 0.14 |
| bubbas_world_tweaks: StokerGolem.tick | 2.25% | 0.13 |
| bubbas_world_tweaks: ScuttlerGolem.tick | 1.51% | 0.09 |
| bubbas_reworked_mobs: Creeper.handler$zje000$bubbas_reworked_mobs$brm$senses | 1.37% | 0.08 |
| bubbas_totems_artifacts: Growth.lambda$initialize$0 | 1.33% | 0.08 |
| bubbas_world_tweaks: TetherGolem.tick | 1.25% | 0.07 |
| bubbas_world_tweaks: AmethystGolem.tick | 1.22% | 0.07 |
| All our code | 43.06% | 2.47 |

The slowest ticks' stacks: build/reports/bubba/busy-scene-slow-ticks.md (printed by the same run).
<!-- /report:busy-scene -->
