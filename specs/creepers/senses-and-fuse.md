<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: how it's built: senses, startle meter, fuse, cost

Part of the [Reworked Mobs: creepers spec](README.md). The mind's states: [minds](minds.md).

**No new entity type.** `mixin/CreeperMixin` gives every vanilla `Creeper` the behavior (natural spawns, eggs, commands).
- **Except spawner creepers:** creepers from spawners and trial spawners stay vanilla (owner: "spawners should spawn vanilla mobs, for now"). `world/SpawnerMobs.stayVanilla` unwraps the hunting goals and drops the watcher's; saved as `bubbas_reworked_mobs:vanilla`. It runs from `MobFinalizeSpawnMixin` and, because vanilla spawns spawn data with custom fields (a name, `PersistenceRequired`, gear) without calling `finalizeSpawn`, from `SpawnerLoadMixin` on `EntityType.loadEntityRecursive` for the spawner and trial spawner reasons (passengers too). The same hook keeps spawner endermen, drowned and bogged vanilla.
- Vanilla's hunting goals (both target goals, `MeleeAttackGoal`, `SwellGoal`) are wrapped in `ChargedOnlyGoal`, so they run only while the creeper is charged. A charged creeper's goal list is exactly vanilla's, and it paths vanilla's 16 blocks.
- Uncharged creepers get `CreeperFuseGoal` (priority 2, vanilla SwellGoal's slot) and `CreeperWatchGoal` (priority 4, the melee slot).
- Floating, cat/ocelot avoidance (priority 3, so a cat within 6 blocks sends a watching creeper off, as in vanilla), strolling and looking around stay vanilla (they run when it has nothing to watch).
- Code: `creeper/` package; all numbers in `CreeperTuning`.

**Senses (`CreeperMind`, one per creeper, server only, not saved).** Ticked from `Creeper.tick`. Charged, blinded (Blindness) and switched-off creepers (an Ancient Fabricator's deactivated mob, `FabricatorMobs.isDeactivated`) sense nothing: their mind sits in IDLE, the meter only drains, and hits don't count, so a Fabricator creeper wakes calm.
- Every 4 ticks (phase spread by entity id): one query of 24 blocks (`WATCH_RANGE`) for living things it notices: `ServerLevel.getNearbyEntities` with vanilla's non-combat `TargetingConditions` (no spectators; vanilla's visibility: a sneaking player is noticed at 80 % of the range, an invisible one only within about 2 blocks, more with armour, a player in a creeper head at half), never another creeper. Speed = distance moved since the last scan / 4.
- Every 2 ticks: a box query of 8 blocks for moving projectiles.
- *Watching:* moving things (>= 0.03 blocks/tick, horizontal plus vertical at half weight) in its 120-degree field of view and in line of sight catch its eye; players first (nearest), else the nearest other mob. A player is watched while within 24 blocks, whatever they do (C2; kept by the same test over 30 blocks, so a sneaking player stays watched to 24). A hit turns it to the attacker only by that same keep test (`CreeperMind.inWatch`): a shot from beyond 24 startles it but doesn't make it drop the player it watches; anything else for 15 s, then it may pick something new. Never other creepers or spectators.
- *Startle meter:* 0-100, drains 0.25 a tick (5/s; owner 2026-11-29) when nothing startles it; frozen while hissing.
  - Running from a player (FLEE, after its beat): `CreeperMind.chased` adds 1 a tick up to `CHASE_CAP` (60) and the meter doesn't drain (nor for `CHASE_GRACE_TICKS`, 2, after). The chaser becomes the startler (the fuse target). So a chase alone never lights it, and one hit (+40) during or within about 8 s after does. A sneaking approach (HIDE) doesn't count. No visible tell below full (owner, 2026-11-29: no).
  - An attack (any damage with an attacking entity: hits, arrows, thrown things): +40 (Fabric `ServerLivingEntityEvents.AFTER_DAMAGE`). Falls, cactus and fire don't startle it (vanilla's own fall-swell still shows). An attacker that is a creeper (another creeper's blast) doesn't count. A projectile counts once: one that struck after counting as a near-miss adds only the rest of the hit's 40.
  - Anything living within 6 blocks and in line of sight (field of view not needed) moving faster than its own walk: horizontally faster than 0.24 blocks/tick (walk 0.216, sprint 0.28), that cutoff raised 20 % per level of the mover's Speed effect (Speed I walks 0.259 under a cutoff of 0.288, sprints 0.337 over it), or vertically faster than 0.5 (falling or launched; a jump averages under 0.3 over a scan): +8 per scan, per mover. Covers sprinting, gliding, riding, panicking or hopping animals, running mobs and being knocked back (B18, one rule); a walking jump or a walk with Speed doesn't count. A rider counts through its mount, once.
  - A projectile whose path passes within 2 blocks of its middle: +25, once per projectile (near-misses, C4). Never a creeper's own.
- *Full meter:* the mind's HISS: vanilla's swell (30 ticks, primed sound, swelling). It stands still and stares at whoever set it off. That one is fixed for the hiss: whatever startles it during the hiss doesn't change it.
  - It defuses (meter drops to 60, swell runs back down, back to WATCH) on vanilla `SwellGoal`'s exits, hit or not: that one is beyond 7 blocks, out of its line of sight, a spectator or gone. It also defuses when that one sneaks (shift held), unless something hit it since the hiss began (C1; the owner, 2026-12-17: "the expectation was vanilla's ability to stop the hiss, mostly").
  - The hiss is `CreeperFuseGoal` (priority 2, in vanilla's `SwellGoal` slot). The undead fire ward waits while it hisses (`FireWard.MindAtWork`, `specs/undead/fire-ward.md`), and if the goal is ever stopped mid-hiss its `stop()` sets the swell shrinking again, so no hiss runs on to a blast the player can't defuse.
  - A hit during the hiss means sneaking no longer saves the player; backing off or ducking out of sight still does, as in vanilla (knockback from that hit can carry it out of range). The hit that lights it doesn't count: however it was lit (chase then a hit, three hits, an arrow), the player who hears the hiss and crouches is safe.
  - A hiss still going after 60 ticks calms down (its time limit).
  - Flint and steel lights any creeper the vanilla way.

**Blindness:** a creeper with the vanilla Blindness effect senses nothing: the meter only drains, it watches nothing, it ignores hits, and a hiss in progress defuses. Infused Gems' Blindness gems reach it only when they apply the vanilla effect (no gem-specific code; nothing to do when that mod is absent).

**Charged:** vanilla in every way (vanilla's goals run; our meter stays empty).

**Visible meter (owner):** with the game rule `bubbas_reworked_mobs:show_meters` on (default off), the startle meter shows as a red 20-mark bar above the creeper (`meter/Meters`, shared with the drowned's grip bars; synced only while the rule is on and the value changes). See `specs/drowned/grip-and-poses.md`.

**Cost.**
- Per creeper: one 24-block entity query every 4 ticks, one 8-block projectile query every 2 ticks (class-filtered), line-of-sight checks only for things that move.
- Cover search: at most once a second while it has no spot; the sweep's 32 rays + 2 per edge, a few block lookups per cell, and the raycast tests (mostly 2 rays per reject).
- Creeping closer: a try every 5-8 s, up to 4 path searches and 7 rays each. Flee and leave searches run once a second while they have no spot.
- Leaving: up to 3 rays per nearby player once a second, only while leaving.
- Pillars: one 13 x 13 column scan (a few block lookups each) per try, at most every 30 s when none is found (5 min after a build); during a job, one path per try.
- Spawner: every 10 s per player, one entity lookup for nearby watchers, at most 16 column probes and a few raycasts.
