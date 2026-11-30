<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: how it's built: senses, startle meter, fuse, cost

Part of the [Reworked Mobs: creepers spec](README.md).

**No new entity type.** `mixin/CreeperMixin` gives every vanilla `Creeper` the behavior (natural spawns, eggs, commands).
- **Except spawner creepers:** creepers from spawners and trial spawners stay vanilla (owner: "spawners should spawn vanilla mobs, for now"). `MobFinalizeSpawnMixin` unwraps the hunting goals and drops the watcher's; saved as `bubbas_reworked_mobs:vanilla`.
- Vanilla's hunting goals (both target goals, `MeleeAttackGoal`, `SwellGoal`) are wrapped in `ChargedOnlyGoal`, so they run only while the creeper is charged. A charged creeper's goal list is exactly vanilla's.
- Uncharged creepers get `CreeperFuseGoal` (priority 2, vanilla SwellGoal's slot) and `CreeperWatchGoal` (priority 4, the melee slot).
- Floating, cat/ocelot avoidance, strolling and looking around stay vanilla (they run when it has nothing to watch).
- Code: `creeper/` package; all numbers in `CreeperTuning`.

**Senses (`CreeperMind`, one per creeper, server only, not saved).** Ticked from `Creeper.tick`.
- Every 4 ticks (phase spread by entity id): one box query of 24 blocks (`WATCH_RANGE`) for living things. Speed = distance moved since the last scan / 4 (horizontal, plus vertical at half weight).
- Every 2 ticks: a box query of 8 blocks for moving projectiles.
- *Watching:* moving things (>= 0.03 blocks/tick) in its 120-degree field of view and in line of sight catch its eye; players first (nearest), else the nearest other mob. A player is watched while within 24 blocks, whatever they do (C2); anything else for 15 s, then it may pick something new. Never other creepers, spectators or invisible things.
- *Startle meter:* 0-100, drains 0.25 a tick (5/s; owner 2026-11-29) when nothing startles it; frozen while hissing.
  - Running from a player (`CreeperWatchGoal` FLEE while its flee spot isn't reached, or backing away with no spot): `CreeperMind.chased` adds 1 a tick up to `CHASE_CAP` (60) and the meter doesn't drain (nor for `CHASE_GRACE_TICKS`, 2, after). The chaser becomes the startler (the fuse target). So a chase alone never lights it, and one hit (+40) during or within about 8 s after does. A sneaking approach (HIDE) doesn't count. No visible tell below full (owner, 2026-11-29: no).
  - An attack (any damage with an attacking entity: hits, arrows, thrown things): +40 (Fabric `ServerLivingEntityEvents.AFTER_DAMAGE`). Falls, cactus and fire don't startle it (vanilla's own fall-swell still shows).
  - Anything living moving faster than 0.24 blocks/tick within 6 blocks and in line of sight (field of view not needed): +8 per scan, per mover. Covers sprinting, gliding, riding, panicking or hopping animals, running mobs and being knocked back (B18, one rule). A rider counts through its mount, once.
  - A projectile whose path passes within 2 blocks of its middle: +25, once per projectile (near-misses, C4).
- *Full meter:* the hiss is vanilla's swell (30 ticks, primed sound, swelling). It stands still and stares at whoever startled it last.
  - It defuses (meter drops to 60, swell runs back down) when nothing has hit it since the hiss began and that one sneaks (shift held), is beyond 7 blocks (vanilla SwellGoal's range) or is gone (C1).
  - A hit during the hiss means sneaking no longer saves the player.
  - Flint and steel lights any creeper the vanilla way.

**Blindness:** a creeper with the vanilla Blindness effect senses nothing: the meter only drains, it watches nothing, it ignores hits, and a hiss in progress defuses. Infused Gems' Blindness gems reach it only when they apply the vanilla effect (no gem-specific code; nothing to do when that mod is absent).

**Charged:** vanilla in every way (vanilla's goals run; our meter stays empty).

**Visible meter (owner):** with the game rule `bubbas_reworked_mobs:show_meters` on (default off), the startle meter shows as a red 20-mark bar above the creeper (`meter/Meters`, shared with the drowned's grip bars; synced only while the rule is on and the value changes). See `specs/drowned.md`.

**Cost.**
- Per creeper: one 24-block entity box query every 4 ticks, one 8-block projectile query every 2 ticks (class-filtered), line-of-sight checks only for things that move.
- Cover search: at most once a second while it has no spot; the sweep's 32 rays + 2 per edge, a few block lookups per cell, and the raycast tests (mostly 2 rays per reject).
- Creeping closer: a try every 5-8 s, up to 4 path searches and 7 rays each. Flee and leave searches run once when those start.
- Leaving: up to 3 rays per nearby player once a second, only while leaving.
- Pillars: one 13 x 13 column scan (a few block lookups each) per try, at most every 30 s (5 min after a build); during a job, one path per walk.
- Spawner: every 10 s per player, one entity lookup for nearby watchers, at most 16 column probes and a few raycasts.
