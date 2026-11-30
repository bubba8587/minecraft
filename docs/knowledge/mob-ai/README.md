<!-- dte:A2,B17 -->
# Mob AI cores: SmartBrainLib, vanilla's Brain, and how mob mods build minds

**Scope:** what a mob "mind" should be built on: our goal-based vanilla mobs (creepers, drowned, spiders, endermen, camp undead) and our own classes (Boss Piglin `extends AbstractPiglin`, Wither Captain `extends WitherSkeleton`, giant and nest spiders `extends Spider`, golems `extends AbstractGolem`, woken undead). Compares `Phases`/`Attempts`/`Travel` (`gradle/shared-main/java/io/github/bubba8587/shared/ai/`, rules in `specs/mob-behavior.md`) with SmartBrainLib, vanilla 26.3's Brain and six mob mods.

**Written** 2026-11-30 from the 26.3 jar (`minecraft-common-deobf-26.3.jar` via `javap -c`; no decompiled tree was unpacked), SmartBrainLib `Main` at `deb0150` (2026-10-04) and its wiki, Modrinth's API, and shallow clones of the mods in section 3. `UNVERIFIED` marks what wasn't checked. Brain setup code: `../content/entities.md` "Goals vs Brain".

## What catches people out

- **A goal-based vanilla mob has an empty Brain.** `LivingEntity.makeBrain` returns `new Brain()` with no memories registered, and `setMemory`/`setMemoryWithExpiry` go through `getMemorySlotIfPresent`, so a write to an unregistered memory is silently dropped (src: javap `LivingEntity.makeBrain`, `Brain.setMemoryInternal`).
- **Nothing ticks a Brain for you.** `Mob.serverAiStep` runs sensing, the selectors, navigation, `customServerAiStep` and the controls; only brain mobs call `getBrain().tick` themselves. `Creeper`, `Drowned`, `Spider`, `IronGolem` and `AbstractPiglin` have no `Brain.tick` call (src: javap), so a memory registered on them never expires.
- **Vanilla doesn't promise that every state ends.** The Copper Golem's `TransportItemsBetweenContainers` overrides `timedOut` to always return false (src: javap), and SmartBrainLib's `noTimeout()` (`runFor(Integer.MAX_VALUE)`) asks for no reason. `Phases.start` is stricter than both.

## 1. SmartBrainLib

| Fact | Value | src |
|---|---|---|
| Fabric 26.3 build | **2.0.3**, published 2026-10-04 (2.0.2 on 2026-09-15). Its only game version is 26.3. `smartbrainlib-fabric-26.3-2.0.3.jar`, 518 KB, Modrinth version id `cwerutUM` | `api.modrinth.com/v2/project/smartbrainlib/version?loaders=["fabric"]&game_versions=["26.3"]` |
| Licence, reach | MPL-2.0, 7.1 M downloads. Modrinth lists it as client "unsupported", server "required" | `/v2/project/smartbrainlib` |
| Requires | Fabric API. Built on Loader 0.19.5, Fabric API 0.160.5+26.3, Java 25, and its `depends` are `>=` those, so our 0.20.1 and 0.166.2+26.3 qualify | `gradle/libs.versions.toml`, `fabric/src/main/resources/fabric.mod.json` |
| Maven | The wiki's Cloudsmith repo returned 404 for `smartbrainlib-fabric-26.3` metadata (UNVERIFIED under which name it publishes). Modrinth Maven works: `maven.modrinth:smartbrainlib:cwerutUM` | wiki `Getting-Started.md`; `api.modrinth.com/maven` |
| Mixins | Two. `LivingEntityMixin` (head of `makeBrain`) returns a `SmartBrain` only when `this instanceof SmartBrainOwner`; `MobMixin` ticks a `SmartBrain` right after `customServerAiStep`. Vanilla mobs are untouched. In dev runs (ours included) it also registers an example skeleton | `common/.../mixin/common/*.java`, `fabric/.../SmartBrainLib.java` |

### How it builds a mind (paths under `common/src/main/java/net/tslat/smartbrainlib/api/`)

| Piece | What it does | src |
|---|---|---|
| `ExtendedBehaviour` | Extends vanilla `Behavior`. `runFor(ticks)`, `runFor(min, max)` (drawn on each start) or a function; the default is 60 ticks; `noTimeout()` removes the limit. `cooldownFor(...)` defaults to 0 and is kept in a field, `cooldownFinishedAt`: set in `stop`, checked in `canStart`, not saved with the entity. Also `startCondition`, `stopIf`, `whenStarting`/`whenStopping`, `shouldKeepRunning` (default false) and `tryExpire` (a graceful hand-over when the activity changes) | `core/behaviour/base/ExtendedBehaviour.java` |
| Timed shapes | `DelayedBehaviour(delay)`: starts, then acts after the delay (wind-ups). `HeldBehaviour`: `onTick` each tick until it returns false | `core/behaviour/base/` |
| Groups | `FirstApplicableBehaviour` runs the first child that can start. `OneRandomBehaviour` picks a weighted child and tries another if that one can't start. `SequentialBehaviour` runs its children in order and restarts after the last. Also `AllApplicableBehaviours` and `RepeatingBehaviour` (`repeatNTimes`, `repeatingWhen`). `GroupBehaviour` replaces vanilla `GateBehavior` "due to the very poor way it is implemented" | same |
| Sensors | `ExtendedSensor`: `scanRate` defaults to 20 ticks (or a function), plus `onlyScanIf` and `afterScanning`. 2.0.3 added random sensor offsets "to mimic Vanilla". About 25 sensors ship, including `UnreachableTargetSensor` (target walled off, or towered up) and `NearbyBlocksSensor` | `core/sensor/ExtendedSensor.java`, `CHANGELOG.md` |
| Memories | Vanilla's memories. `BrainUtil.setForgettableMemory(entity, type, value, ticks)` wraps `setMemoryWithExpiry` | `../util/BrainUtil.java:395` |
| Activities | Each tick the first activity in `getActivityActivationPriority()` (default FIGHT, IDLE) whose memory conditions hold becomes active. `ActivityBuilder` offers `addMemoryRequirements`, `clearMemoriesWhenFinished` and `requireAndClearMemoriesOnUse`. Schedules are optional | `SmartBrainOwner.java`, `core/ActivityBuilder.java`, `internal/SmartBrain.java:470` |
| Built-ins | About 45 behaviours (attack, look, move, path, target, misc), e.g. `AnimatableMeleeAttack(delay)`, `LeapAtTarget`, `FleeTarget`, `StrafeTarget`, `ReactToUnreachableTarget` | `core/behaviour/custom/*` |

### Can it drive a vanilla mob that runs on goals?

Only if the vanilla class becomes a `SmartBrainOwner`. The brain's type is `SmartBrain<BO extends LivingEntity & SmartBrainOwner<BO>>`, and the `makeBrain` hook tests `instanceof` (src: `internal/SmartBrain.java:44`, `LivingEntityMixin`). For a creeper, that means a mixin that adds the interface to `Creeper` itself, so every creeper in the world, and every other mod's `Creeper` subclass, gets an SBL brain. Its goals keep running beside the brain (the brain ticks after `customServerAiStep`), and both would drive navigation and the look and move controls. SBL's own example empties `registerGoals()` (`example/SBLSkeleton.java:47`): it is built to replace goals, not to sit next to them. The wiki doesn't discuss vanilla mobs (`Brains-vs-Goals.md`, `Getting-Started.md`). Our own subclasses (`GiantSpider`, `NestSpider`, `WitherCaptain`) *can* implement `SmartBrainOwner` without touching vanilla spiders or skeletons.

### What adopting it costs

| Cost | Detail |
|---|---|
| Dependency | Either jar-in-jar it with `include` (518 KB; MPL-2.0 allows shipping the unmodified jar as long as we say where its source is) or make players install it. Either way it goes in `fabric.mod.json` `depends` and on the Modrinth version (B9). |
| Compatibility | It touches only `SmartBrainOwner` entities, so mods that change vanilla creepers or drowned are unaffected, unless we mix the interface into a vanilla class (`specs/compat.md` lists no other mob-AI mod). |
| Performance | Per the wiki, brains are at core "less efficient than the goal system", SBL closes most of the gap, and shared sensor results beat per-goal scans for complex AI (`Brains-vs-Goals.md`, "Efficiency"). Not measured (UNVERIFIED); for a few rare mobs of our own, noise. |
| Our tooling | Traces would need the running behaviours (`SmartBrain.getBehaviours().getRunningBehaviours()`), and rule 1 a check on `noTimeout()`. |

## 2. Vanilla 26.3: how the newer mobs end states, cool down and switch

Mechanics (src: javap of each class named):

- **`Behavior(entryCondition, min, max)`**: each `tryStart` draws the length `min + nextInt(max + 1 - min)`; `tickOrStop` stops at `now > endTimestamp` or `!canStillUse` (default false, so one tick). `DEFAULT_DURATION` 60.
- **Memories**: `Brain.tick` runs `forgetOutdatedMemories` (each `MemorySlot` counts `timeToLive` down and clears at 0), `tickSensors`, `startEachNonRunningBehavior`, `tickEachRunningBehavior`.
- **Sensors**: `scanRate` default 20, with `randomlyDelayStart` (`nextInt(scanRate)`) so mobs don't scan on the same tick.
- **Activities**: `ActivityData(activity, behaviours by priority, memory conditions, memories erased on stop)`; each `*Ai.updateActivity` calls `setActiveActivityToFirstValid(list)` every tick.
- **Goals** have none of this, but `Mob.serverAiStep` starts and stops goals only every other tick, offset by `(tickCount + id) % 2` (`tickRunningGoals(false)` between), and `Goal.reducedTickDelay(n)` is `ceil(n / 2)` to match.

| Mob | Every state ends | Cooldowns | Transitions |
|---|---|---|---|
| Warden (`WardenAi`, `ai/behavior/warden/*`) | Each special activity is one behaviour as long as its animation: emerge 134 ticks, roar 84, dig 100, sniff 84. `SonicBoom` lasts a fixed 60, with its sound at tick 34 | `SonicBoom.stop` sets `SONIC_BOOM_COOLDOWN` for 40 with `setMemoryWithExpiry`; `DIG_COOLDOWN` 1200; `MeleeAttack.create(18)` (`ATTACK_COOLING_DOWN`) | First valid of EMERGE, DIG, ROAR, FIGHT, INVESTIGATE, SNIFF, IDLE. ROAR needs `ROAR_TARGET` and erases it when it stops; a disturbance is forgotten after 100 ticks |
| Breeze (`breeze/Shoot`, `LongJump`) | `Shoot` lasts at most 19 (charge 15 + recover 4). `LongJump` is capped at 200 as a safety limit, with a 10-tick inhale | Sub-phases are expiring memories: `BREEZE_SHOOT_CHARGING` 15, `_RECOVERING` 4, `_COOLDOWN` 10. `BREEZE_JUMP_COOLDOWN` is 10, **2 when hurt** | A seen target is remembered for 100 ticks |
| Sniffer (`SnifferAi$*`) | Digging 160-180, Sniffing and Scenting 40-80 (drawn at random), FinishedDigging 40 | Sniffing cooldown 9600 | |
| Armadillo (`ArmadilloAi$ArmadilloBallUp`) | Rolled up for at most 6000 ticks (safety cap); in practice it ends when danger is gone, and it peeks every 100-400 (random) | `DANGER_DETECTED_RECENTLY` | IDLE or SCARED |
| Creaking (`CreakingAi`) | Drops a target it can't reach (`isAttackTargetStillReachable`) | melee 40 | FIGHT while `ATTACK_TARGET` is present |
| Copper Golem (`TransportItemsBetweenContainers`) | One behaviour with its own internal state machine; `timedOut` is always false. It stops on a cooldown memory, panic or leash | `TRANSPORT_ITEMS_COOLDOWN_TICKS` 140 when nothing matches. Visited containers (cap 10) and unreachable ones (cap 50) are forgotten after 6000 | |

### What our goal-based minds can use directly

- **No:** cooldown memories (`setMemoryWithExpiry`), `Behavior` timeouts, `CountDownCooldownTicks`. The memory isn't registered (writes are dropped) and the brain never ticks (nothing expires or runs). Making it work takes a `makeBrain` mixin plus a brain tick per mob class: a Brain in all but name, on every creeper.
- **Yes:** `Goal.reducedTickDelay`/`adjustedTickDelay` and the goal stagger (already how goals keep time); `UniformInt` and `TimeUtil.rangeOfSeconds` for random lengths; and the ideas (random min-max lengths, a cooldown after a stop, sub-phases as expiring flags, a priority list), copied into `Phases`/`Attempts` (section 4c).
- Our own entity classes can register a `Brain.Provider` and tick it themselves.

**Finding, worth a game test:** `BossPiglin` registers memories, `AVOID_TARGET` among them, for vanilla piglin interop, but never ticks or reads its brain (`BossPiglin.java:97-105`; `specs/boss-piglin.md` "AI"). `TotemOfWardingItem.scare` (`bubbas_totems_artifacts/.../warding/TotemOfWardingItem.java:87`) takes the brain branch whenever `AVOID_TARGET` is `REGISTERED`. So on the Boss Piglin, the flee goes into a memory that nothing reads and that never expires: he probably ignores warding (UNVERIFIED in game).

## 3. How big mob mods structure their AI

**Friends & Foes**: `fabric-5.0.5+mc26.3` (2026-11-16), CC-BY-NC-ND-4.0, read only (`github.com/Faboslav/friends-and-foes`, `master`). Its own mobs run on vanilla's Brain, not SBL. `common/src/main/java/com/faboslav/friendsandfoes/common/entity/ai/brain/WildfireBrain.java` builds CORE, IDLE, FIGHT and AVOID activities (priority FIGHT, AVOID, IDLE). Each attack (`task/wildfire/*Task`) is a `Behavior` with a maximum length (barrage 180), gated on its cooldown memory being absent; cooldowns are Integer memories counted down by vanilla `CountDownCooldownTicks`, each drawn from a `UniformInt` (barrage and shockwave 150-300, summon 600-1200). The attack target expires after 200 ticks, the avoid target after 5-20 s. Every task checks alive, creative and spectator both on start and in `canStillUse`. The Mauler stays on goals. **Lift:** a random cooldown per attack, drawn on each use; the creative and spectator check in "keep going", not only in "start".

**Twilight Forest**: 4.11 for 26.3 (NeoForge, branch `latest`, 2026-11-29), code LGPL-2.1. Bosses run on goals with hand-written state machines. In `src/main/java/twilightforest/entity/boss/HydraHeadContainer.java`, every value of `enum State` carries a duration (IDLE 10, BITE_BEGINNING 40, BITE_READY 80, BITING 7, BITE_ENDING 40, FLAMING 100, ATTACK_COOLDOWN 80...), and a static `NEXT_STATE` map steps each head from wind-up to the act, recovery, cooldown and idle; `advanceHeadState` moves on when `ticksProgress` reaches the duration. `entity/ai/goal/NagaMovementPattern.java` is one goal with a `MovementState` whose counter is drawn again on each entry (daze 60-99, circle 10-19, crumble 20-39), and an INTIMIDATE beat (a rattle and a stare) comes before each charge. `YetiRampageGoal(yeti, 10, 180)` ends by tiring the Alpha Yeti, and `YetiTiredGoal(100)` is the window to hit him (`boss/AlphaYeti.java:62`). `AttemptToGoHomeGoal` walks home in 16-block hops (`DefaultRandomPos.getPosTowards`), ending when navigation is done. **Lift:** each state names its length and next state (a `Phases` limit and fallback already is one, but in the Hydra "next" is the plan, not a rescue); a tired state after a big move; going home in hops.

**L_Ender's Cataclysm**: 3.31 (Forge 1.20.1; 1.21.1 NeoForge on Modrinth), CC-BY-NC-ND-4.0, read only (`github.com/lender544/new1.20.1`). In `entity/InternalAnimationMonster/Internal_Animation_Monster.java`, one synced int, `ATTACK_STATE`, names the running move (the client plays its animation); `setAttackState` resets `attackTicks`, which counts up while the state is above 0. Each move is an `AI/InternalAttackGoal` or `InternalStateGoal`(fromState, state, endState, maxTick, seeTick, range): it starts from fromState, keeps going only while `attackTicks <= maxTick`, and `stop()` sets endState, chaining a combo or returning to 0. Until `seeTick` the boss turns to follow the target, then locks its yaw, so the strike commits and can be dodged. Each move has its own cooldown int on the boss (Ancient Remnant: ROAR 500, MONOLITH2 200, EARTHQUAKE 160). **Lift:** a commit tick (aim until then, then lock); a synced state id for the animation; moves chained by naming their end state.

**Alex's Caves**: 2.0.2 (Forge 1.20.1, released 2024-10-26, repo `main` 2025-12-21), LGPL-3.0 per Modrinth. Goals plus Citadel animations. `server/entity/living/TremorsaurusEntity.java` declares an `Animation.create(ticks)` per move (BITE 15, SHAKE_PREY 40, ROAR 55). `server/entity/ai/TremorsaurusMeleeGoal.java` starts an animation only when none is playing, and deals bite damage only in animation ticks 10-12, and then only if line of sight and distance still hold. The roar cooldown is 200 + `nextInt(200)`. The animation's length is the action's time limit. **Lift:** take an action's length from its animation; make the hit a short window that re-checks the target at that moment.

**Creeper Overhaul** (`1.21.x`, 2026-03-02) and **Enderman Overhaul** (`1.21.x`, 2026-02-21): no 26.3 builds, All Rights Reserved, read only (`github.com/bonsaistudi0s/*`). Both replace the vanilla mob with their own subclass (`common/entity/ReplacedCreeper.java`, `common/entities/ReplacedEnderman.java`) on goals. Creeper Overhaul times melee with an `adjustedTickDelay` override plus a per-type number (`type.melee()`), and a synced `DATA_IS_ATTACKING` flag drives the animation; `BaseEnderman` copies vanilla's goals and gates idle actions on per-tick chances. **Lift:** little; per-type numbers in data and a goal-set synced flag for the pose. Replacing the vanilla entity is the compatibility-heavy route we avoid.

Not surveyed: Mowzie's Mobs (`github.com/BobMowzie/MowziesMobs` asked for credentials, so it is private or moved: UNVERIFIED); Naturalist (no public source, `../reference-mods/mods-blocks-machines-entities.md`); Born in Chaos (ARR, no source found).

## 4. Recommendation

**(a) Keep `Phases` for goal-based vanilla mobs.** B9 reason: no library does this for goal-driven vanilla mobs without replacing their AI. SBL drives only `SmartBrainOwner` entities, and vanilla's `Behavior` and expiring-memory timing only work on a registered, ticked Brain, which creepers, drowned, spiders and golems don't have. Either route would swap the AI of every such mob in the world, a design and compatibility cost, to replace about 200 lines. Keep `Attempts` and `Travel` too: vanilla's nearest match, the Copper Golem's visited and unreachable memories, lives inside one brain behaviour and isn't reusable on its own.

**(b) Our own entity classes, ranked:**

1. **Giant and nest spiders: try SBL the next time their minds are rewritten.** They head the "still on their own state handling" list (`specs/mob-behavior.md`), so the rewrite is due anyway, and as our own `Spider` subclasses they can implement `SmartBrainOwner` without touching vanilla spiders. *Buys:* ready behaviours (`LeapAtTarget`, `AnimatableMeleeAttack`, `FleeTarget`, `ReactToUnreachableTarget` with `UnreachableTargetSensor`), `runFor`/`cooldownFor` ranges, sensors on scan rates. *Costs:* a 518 KB jar-in-jar (or required install) in `depends` and on Modrinth; two ways to write a mind in one repo; SBL wording for rules 1 and 9 (every behaviour has `runFor`, `noTimeout` only with a reason in the spec, running behaviours in traces).
2. **Boss Piglin, Wither Captain: not now.** They work on `Phases` with action tests; move them only if the spider pilot reads better in traces and tests.
3. **Golems: no.** Their minds are job sequences; vanilla's Copper Golem puts its whole job in one `Behavior` with an internal state machine and no timeout, so a brain buys little over `Phases` + `Travel`.
4. **Woken undead: no.** They are vanilla zombies and drowned plus extras.

**(c) Patterns worth adding, ranked:**

1. **Random limits:** `limit(state, min, max, fallback)`, drawn from the mob's random on each entry. This stops camp members and groups of drowned from acting in lockstep. From vanilla `Behavior.tryStart`, SBL `runFor(min, max)`, Twilight Forest's Naga and Friends & Foes' `UniformInt`.
2. **Cooldowns between entries:** `cooldown(state, min, max)` plus `ready(state)`, so a state can't be entered again for N ticks after it ends, whichever way it ended. It replaces fields like `BossPiglin.slapCooldown`. From the Warden's `SONIC_BOOM_COOLDOWN`, the Breeze, Cataclysm's per-move ints, SBL `cooldownFor` and Friends & Foes. Under rule 3, add the Breeze's hurt rule (jump cooldown 2 instead of 10 when hurt) as a spec line.
3. **Enter and exit hooks:** `onEnter(state, fn)` and `onExit(state, fn)`, fired from `go`, so a timeout's fallback runs the same cleanup (stop navigation, clear the synced flag) as a planned exit. From vanilla `Behavior.start`/`stop` and SBL `whenStarting`/`whenStopping`. Today `BossPiglin.customServerAiStep` compares states before and after `tick` by hand (`BossPiglin.java:517-523`).
4. **Planned steps apart from rescues:** `then(state, ticks, next)`. It works like `limit`, but its trace line says "finished" rather than "timed out", so a trace tells a combo's planned step from a stuck state being rescued. From the Hydra's `NEXT_STATE`, Cataclysm's end states and the Breeze's charge and recover. With it, rule 6 can name an attack's shape: tell (the beat); commit tick (aim until then, then lock: Cataclysm's `seeTick`); a hit window that re-checks the target at that moment (Alex's Caves, ticks 10-12); recovery; cooldown.
5. **Scans on an interval, with a per-mob offset:** a small `Every(period)` with a random start, used for entity and block searches, while rule 2's cheap checks (alive, creative, same level) stay per tick. From vanilla `Sensor` (`scanRate` 20, `randomlyDelayStart`), SBL `scanRate` (random offsets since 2.0.3) and the goal stagger. The audit list: about 34 `getEntitiesOfClass`/`getNearestPlayer`-style calls in the creeper, drowned, spider, enderman, camp and golem code (rough grep count).
6. **Capped, expiring memory:** give `Attempts` a size cap (vanilla caps unreachable containers at 50 and visited ones at 10, with a 6000-tick expiry), and use the same expiring entry for "lost the target" (Friends & Foes lets its attack target expire after 200). Goal mobs can't use Brain memories (section 2), so this stays ours.
