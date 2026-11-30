<!-- dte:B17,A4 -->
# Mob behaviour (spec: every mob mind, every mod)

How every mob AI in our mods is designed, built and checked: Reworked Mobs' creepers, endermen, drowned, spiders, undead, camps and bosses, World Tweaks' golems, Totems & Artifacts' warded mobs. Read it before writing or changing any goal, mind or mob mixin. The mob's own spec says what it does; this spec says what every mob mind must get right.

A mob is only as good as its worst moment with a player. The audit of 2026-11-30 found twelve hand-rolled state machines built five different ways, and the same three faults in most of them: a state with no way out (a camp mob walking home that ignores being hit, a drowned swimming forever to a spot it can't reach, a patrol member that stops patrolling for life after one bad check), reactive changes with no pause (a drowned turning 180° in one tick, a creeper zig-zagging between fresh flee spots), and vanilla systems rebuilt by hand. Each was found by a flaky test or an owner playtest and patched one mob at a time. These rules make the faults hard to write.

## The rules

1. **Every state has a way out.** A mind's states live in a `Phases` (`gradle/shared-main/.../shared/ai/Phases.java`, in each mod as `io.github.bubba8587.<modid>.shared.ai.Phases`). Every state has a time limit and a fallback state, or is declared open-ended with a reason (resting states only: idle, asleep, standing guard). `Phases.start` refuses to build otherwise. Fallbacks lead to a resting state. Limits can be a random range (`limit(state, min, max, fallback)`) so a group doesn't act in lockstep; a planned step that ends on time uses `then(state, ticks, next)` and traces as "finished", a rescue as "timed out". Cleanup that must run however a state ends (stop navigation, clear a synced flag) goes in `onExit`, never in a before/after comparison.
2. **Check what can change every tick, before acting.** Each acting state re-checks, in this order: the target is still valid (alive, same level, in range, and for hostile acts `TargetingConditions.forCombat()`, which drops creative and spectator players); a held or grabbed player is still grabbable by the same test; the mob itself can still do it (hurt, leashed, riding, in water or lava, on fire, in a boat); the path still works (`Attempts`, rule 4). A failed check leaves the state with a reason. Cheap checks (alive, creative, same level) run every tick; entity and block searches run on an interval with a per-mob offset (`Every`, `shared/ai/Every.java`, as vanilla's sensors do).
3. **Being hit gets a response.** A mob a player attacks reacts within a second: fights back, flees, or plays a visible reaction its spec names. No state ignores damage; a state that must finish first (a creeper mid-pillar, a boss on his throne) says in its player-action table what being hit does.
4. **Can't get there: one mechanism.** A target the mob can't path to is tried a few times and then skipped for a while with `Attempts` (`shared/ai/Attempts.java`), and the mind falls back. No per-mob skip maps, no re-pathing every tick to the same unreachable spot, no magic retry counts.
5. **Nothing is decided for a mob's whole life.** No `done` flag, set, or map that switches a behaviour off until the world reloads; use a timed state.
6. **Reactive changes have a beat.** Noticing, starting an attack, letting go, giving up, being startled: entering the new state starts with a pause (`Phases.Builder.beat`, 5-20 ticks) in which the mob stops, turns toward what changed and plays its tell (a sound, a look, an animation). Scripted sequences pause between steps the same way. A mob never acts on the tick it decides. An attack has the shape tell (the beat), commit (aim until then, then lock), a hit window that re-checks the target at that moment, recovery, then a cooldown before it can start again (`cooldown(state, min, max)`, `ready(state)`); being hurt may shorten a cooldown, never lengthen it.
7. **Turning is gradual.** Bodies and heads turn through vanilla's controls (`getLookControl().setLookAt`, `getMoveControl`, `Mth.approachDegrees` with a per-tick cap; 26.3 has no `Mth.rotateTowards`), never by writing `setYRot`/`setYHeadRot` to the final angle, except for a mob hanging on a thread or held by physics, and then the spec says so.
8. **Vanilla first.** Movement, searches, targets and random spots come from vanilla (`vanilla-subsystems.md`): goals and `PathNavigation`, `LandRandomPos`/`DefaultRandomPos`, `TargetingConditions`, `EntitySelector`, POI and block searches. Vanilla's Brain `Behavior` already has min and max durations; our mobs run on vanilla's goals (zombies, creepers, drowned and spiders do), which have none, so `Phases` gives goal-based minds the same guarantee. Direct velocity or position writes are for physics vanilla has no system for (threads, grabs, climbing a web), named in the mob's spec.
9. **Minds are tracked.** Every `Phases` calls `track(mob)` when it's made, so failure logs and traces show the mind's state and its last transitions.

`python3 tools/vanilla-lint.py` flags code that breaks rules 1, 5, 7 and 8 by shape; rules 2, 3, 4 and 6 are missing code no regex can see, which is what the player-action table and the trace are for.

## Not a library, and why (B9 libsOverHandroll)

Survey: `docs/knowledge/mob-ai/README.md` (SmartBrainLib, vanilla's brain-based mobs, Alex's Mobs and Caves, Cataclysm, Twilight Forest, Friends & Foes, Creeper Overhaul). `Phases`, `Attempts`, `Travel` and `Every` stay for minds on vanilla mobs that run on goals (creepers, drowned, zombies and skeletons in camps, endermen, spiders): SmartBrainLib drives only its own `SmartBrainOwner` entities and vanilla's timed behaviours and expiring memories only work on a ticked Brain, which those mobs don't have, so either would replace the AI of every such mob in the world. Our own entity classes may move to SmartBrainLib (2.0.3, Fabric 26.3, MPL-2.0) where it reads better in traces and tests; the nest and giant spiders are the pilot (`BACKLOG.md`, Agent work).

## Before building: the player-action table

Every mob spec has a table, written before the code and kept up to date: one row per state, one column per player action, each cell what the mob does and which state it goes to. A blank cell is a bug. The columns, at least:

| | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns |
|---|---|---|---|---|---|---|---|---|---|---|---|---|

Add the mob's own columns (a creeper: "looks at it"; a sleeper: "makes noise"). Under the table, per state: its time limit and fallback, its beat, and what it re-checks each tick. That list is the `Phases` builder, written in words.

Walk the table as the player would: start where a player first meets the mob, and for each cell ask what the player sees next. Most stuck states show up as a cell whose answer is "keeps doing what it was doing".

## Tracing: what a mob did, as text

A trace is a report (`specs/quality.md`, "Reports") that plays a scene and prints the mob's timeline instead of screenshots: every N ticks the tick, its minds' states (from `Phases.track`), position, target, distance to the player and whether its path is done, plus a line for every scripted player action. `MobTrace` (`gradle/shared-gametest/.../shared/test/MobTrace.java`) does the bookkeeping; a trace test in `<Mod>Reports` sets up the mob and a mock player, scripts the actions with `helper.runAtTickTime`, and writes the timeline. Run it with `python3 tools/report.py mobs <trace>`, about 20 s.

Use a trace to see a behaviour before and after a change, and to reproduce a playtest report ("it froze when I hid behind a tree"). A failing game test also prints every tracked mind of the mobs near it in its failure context.

## Checking: the action tests

Each mob mind has milestone game tests that walk its table: for each acting state, put the mob in it, apply each player action, and assert it leaves the state within its limit plus a second. One test method per action, looping over the states, keeps it short. These are milestone tests (`specs/quality.md`, test-lite); the core suite keeps one smoke test per mechanic.

## Minds that follow these rules

| Mind | Mod | Phases | Table | Action tests |
|---|---|---|---|---|
| Camp member: at home, walking home, fighting back, stranded (`CampMemberMind`) | Reworked Mobs | `camp member` | [camp member minds](monster-camps/minds.md) | `CampMindsGameTest.hitWhileWalkingHomeFightsBack`, `walledOffFromHomeGivesUp`; trace `MobsReports.walkingHome` |
| Camp patrol member: patrolling, stuck, alone (`CampPatrolGoal`) | Reworked Mobs | `camp patrol` | [patrols](monster-camps/patrols.md#the-patrol-mind) | `CampMindsGameTest.aLonePatrolMemberPatrolsAgainLater` |
| Boss Piglin: seated, fighting, returning, fleeing, warded (`BossPiglin`) | Reworked Mobs | `boss piglin` | [boss piglin](boss-piglin.md#player-action-table) | `BossPiglinGameTest.hitOnHisThroneHeStandsAndFights`, `standsWhenHisRosterIsOnlyInUnloadedChunks`, `wardedOffHeLeavesEveryStateThenSitsAgain` |
| Scuttler Golem (`ScuttlerGolem`) | World Tweaks | yes | [Scuttler Golem, Mind](world-tweaks/scuttler-golem.md#mind) | `GolemActionGameTest`, `ScuttlerRouteGameTest`; trace `scuttlerSculkBroken` |
| Stoker Golem (`StokerGolem`) | World Tweaks | yes | [Stoker Golem, Mind](world-tweaks/stoker-golem.md#mind) | `GolemActionGameTest` |
| Amethyst Golem (`AmethystGolem`) | World Tweaks | yes | [Amethyst Golem, Mind](world-tweaks/amethyst-golem.md#mind) | `GolemActionGameTest` |
| Drowned (`DrownedMind`) | Reworked Mobs | `drowned`; `Travel` for spots, `Attempts` for victims | [drowned.md](drowned.md#player-actions) | `DrownedGameTest.givesUpAnUnreachableSpotAndPicksAnother`, `lungeAtAFencedPlayerEndsInTime`, `heldPlayerGoingCreativeIsLetGo`; trace `DrownedReports.unreachableSpot` |
| Bogged (`BoggedLurk`) | Reworked Mobs | `bogged`; `Travel` for spots | [undead/variants.md](undead/variants.md#bogged-player-actions) | `UndeadVariantsGameTest.boggedGivesUpASpotItCantReach` |
| Creeper watcher: watching, seeking and creeping to cover, running off, hiding, the open, leaving, the hiss (`CreeperMind`, `CreeperWatchGoal`, `CreeperFuseGoal`) | Reworked Mobs | `creeper`; `Travel` for spots and steps | [creepers/minds.md](creepers/minds.md#player-action-table-the-watcher) | `CreeperMindsGameTest.everyStateLetsGoOfAPlayerWhoLogsOut`, `everyStateLetsGoOfASpectator`, `everyStateLetsGoOfAPlayerWhoWalksAway`, `backsOffInTheOpenWithoutZigZagging`; trace `MobsReports.creeperInTheOpen` |
| Creeper pillar builder (`CreeperPillar`) | Reworked Mobs | `creeper pillar`; `Travel` for blocks, `Attempts` for sites | [creepers/minds.md](creepers/minds.md#player-action-table-the-pillar-builder) | `CreeperMindsGameTest.hitMidBuildPutsTheBlockBack`, `caughtMidBuildFreezesThenDropsTheBlockAndBacksOff` |
| Giant spider: roaming, hauling, climbing, waiting, coming down, prowling, fighting, walking back, climbing back, feeding (`GiantSpider`) | Reworked Mobs | `giant spider`; `Travel` for its perch and stroll spots, `Attempts` for its cocoon | [giants](spiders/giants.md#the-giants-mind) | `GiantSpiderGameTest.walledOffFromItsPerchGivesUp`, `wandersAtItsWebWithoutSpinning`, `restsInItsWebByDay`, `aBrokenGripDropsTheAnimal`; report `MobsReports.giantTurning`, trace `giantCocoon` |
| Nest spider: asleep, dropping, reeling, dangling, waiting, feeding (`NestSpider`) | Reworked Mobs | `nest spider` | [nests](spiders/nests.md#the-nest-spiders-mind) | `SpiderGameTest.heldPlayerGoingCreativeIsLetGo`, `cocoonedPlayerGoingCreativeIsLetOut`, `hitsBreakTheGrip`, `aMissTurnsItIntoAVanillaSpider` |
| Spider web rest: settlers and the giant's day rest (`WebSettleGoal`) | Reworked Mobs | `web settle`, `giant web rest`; `Travel` to its web | [territories](spiders/territories.md#the-web-rest-mind) | `SpiderTerritoryGameTest.aSpiderSettlesByASubsidiaryWeb`, `GiantSpiderGameTest.restsInItsWebByDay` |
| Caretaker enderman: idle, take, trample, deliver, set down, hold, vigil, leave, trade stare (`EndermanMind`, `EndermanJobGoal`) | Reworked Mobs | `enderman`; `Travel` for job spots | [endermen/minds.md](endermen/minds.md#player-actions); the trade: [endermen/trading.md](endermen/trading.md#player-actions) | `EndermanMindsGameTest.builderWithNowhereToPutItsBlockLeaves`, `builderWalledOffFromItsSpotGivesUp`, `playerStandingWhereTheBlockGoesIsSkipped`; `CairnTradeGameTest.hittingTheStaringEndermanCallsTheTradeOff`; trace `MobsReports.endermanWalledOff` |

`Travel` (`shared/ai/Travel.java`) is `Attempts` for pathing to a place: one path per try, partial paths only while they get closer, a stalled path counts as a failed try, a pause between tries, the place skipped once the tries run out. Failed tries count across places until an arrival (`restart`); a place picked afresh gets tries of its own with `startNew` (the creeper's steps and spots), and `follow` starts the first try along a path the mind already compared. A mind that walks or swims to a spot uses it rather than its own re-path loop.

Every mind of the 2026-11-30 audit is on `Phases` now; a new mind goes into the table above.
