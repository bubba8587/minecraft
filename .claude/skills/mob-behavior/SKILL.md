---
name: mob-behavior
description: Design, build, fix or debug a mob's AI in any Bubba's mod (creepers, endermen, drowned, spiders, undead, camp mobs, bosses, golems, warded mobs). Use for any change to a goal, a mob "mind", a mob mixin that changes what a mob does, or a playtest report like "it got stuck", "it froze", "it ignored me", "it twitches".
---

# Mob behavior

The rules are `specs/mob-behavior.md`; read it once per session before touching a mind. The short version: every state has a way out (`Phases`), every acting state re-checks the world each tick, being hit gets a response, can't-get-there uses `Attempts`, reactive changes have a beat, turning is gradual, vanilla first.

## Designing or changing a behaviour

1. **Player-action table first**, in the mob's spec: a row per state, a column per player action (walks away, stands still a minute, sneaks, hides, hits it, shoots it, dies or logs out, goes creative, leashes or boats it, walls off its target, a second player, day/night). Fill every cell with what the mob does next. Decide the cells yourself in the spirit of the spec and vanilla (`docs/process/deciding.md`); ask only for a cell that changes what the mob is for.
2. **Write the `Phases`** from the table: `Phases.of("drowned", State.class).random(new SplittableRandom(mob.getRandom().nextLong())).limit(TRAVEL, 400, 600, IDLE).beat(LUNGE, 10).then(LUNGE, 40, RECOVER).cooldown(LUNGE, 100, 160).onExit(DRAG, r -> releaseVictim()).openEnded(IDLE, "waits for a player")...start(IDLE).track(mob)`; searches on `new Every(20, new SplittableRandom(mob.getRandom().nextLong()))`. In code it's `io.github.bubba8587.<modid>.shared.ai.Phases` (source: `gradle/shared-main/`). Call `tick()` once per mob tick; check `settling()` before acting.
3. **See how others did it first:** `docs/knowledge/mob-ai/README.md` (SmartBrainLib, vanilla's brain mobs, the big mob mods: attack shapes, cooldowns, phase machines) and `docs/knowledge/reference-mods/`. **Vanilla first** for moving, finding and targeting (`specs/vanilla-subsystems.md`): goals, `PathNavigation`, `LandRandomPos`, `TargetingConditions.forCombat()`, `getNearbyPlayers`. Anything hand-rolled goes in the spec's "Not vanilla, and why".
4. **Check by text, not screenshots:** a trace report (`MobTrace.start(helper, "name", "scene", mob, player, 10)` then `.at(tick, "player hides", () -> ...)` and `.write()`) in `<Mod>Reports`, run with `python3 tools/report.py <mod> <method>`. It prints the mind's state, position, target and distance every N ticks. Run it before and after a change.
5. **Action tests:** milestone game tests that put the mob in each acting state, apply each action, and assert it leaves within its limit plus a second. One smoke test per mechanic goes in core.
6. `python3 tools/vanilla-lint.py --check` passes; if you fixed old hits, `--baseline` and commit the lower baseline. Move the mind into the "Minds that follow these rules" table in `specs/mob-behavior.md`.
7. Visible change (a pose, an animation, a tell)? One client part and look at the PNG (the `look` skill).

## Debugging "it got stuck"

Reproduce it as a trace with the player's actions scripted, read where the timeline stops changing, and name the missing exit (which cell of the table was blank). Fix that by adding the limit, check or beat the rules ask for, in the shared shape, and grep the other minds for the same gap (`docs/process/fixing.md`). A failing game test also prints every tracked mind near it in its failure context.
