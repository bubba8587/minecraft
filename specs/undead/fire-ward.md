<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: fire as a weak ward

Part of the [Reworked Mobs: undead spec](README.md).

- A **lit campfire or soul campfire, fire or soul fire** keeps hostile mobs that fear fire about **6 blocks away** (counted along the ground's grid, up to 3 up or down): an idle zombie, skeleton, creeper or spider that comes near walks off again. An unlit campfire does nothing.
- It's a **weak ward**, a deterrent and not a wall, like a small, soft version of the Totem of Warding (`specs/totems-artifacts/warding.md`).
- **Only mobs that would fear fire** (owner): goal-driven hostile mobs that fire hurts. **Never** fire-immune mobs (blazes, ghasts, magma cubes, wither skeletons, zombified piglins and the like), never the Nether natives that fire would hurt (piglins, piglin brutes, hoglins, zoglins), and not the warden.
- *Builder's choice:* **a mob already hunting someone pushes straight through.** Only mobs with nothing to fight keep off.
- **A mob whose mind is at work ignores it until it is idle again:** a hissing or watching creeper (and its pillar disguise), a spider walking to, climbing, resting in or coming down from its web, a caretaker enderman at a job or a cairn trade, a bogged walking to or crouched in its hiding spot. The ward steers only idle and wandering mobs (vanilla strolls, patrols, picking up loot, drifting to a horde), so it never breaks off something a player can see happening (a hiss that can't be defused, a disguise that shatters, a spider dropped out of its web).
- Camps generate with an unlit campfire, so they don't ward themselves (and a lit fire also quiets a camp).
- Light already makes sleepers harder to wake ([calming sleepers](calming-and-api.md)), so a campfire also helps keep a crypt asleep.

| What | Value | Where |
|---|---|---|
| Keep-away distance | 6 (Manhattan, across) | `UndeadTuning.FIRE_WARD_RADIUS` |
| Up and down | 3 | `UndeadTuning.FIRE_WARD_VERTICAL` |
| Checked | every half second per mob (spread by entity id) | `FireWard.canUse` |
| Walks off to | a spot up to 9 away from the fire, at 1.1x speed | vanilla `DefaultRandomPos.getPosAway` |

Code:
- Built the way vanilla piglins and hoglins avoid their repellents (`specs/vanilla-subsystems.md`):
  - block tag `#bubbas_reworked_mobs:undead_repellents` (campfire, soul campfire, fire, soul fire);
  - a campfire counts only while lit (`CampfireBlock.isLitCampfire`, as `PiglinSpecificSensor.isValidRepellent`);
  - the nearest is found with `findBlocksInBoxByManhattanDistance(pos, 6, 3).filterState(FireWard::repels).findFirst()` (as `HoglinSpecificSensor`);
  - the mob walks to `DefaultRandomPos.getPosAway` from it.
- `undead/FireWard` is a goal (priority 1, MOVE flag), added in `Mob`'s constructor by `mixin/FireWardMixin` to every server-side mob for which `FireWard.fearsFire` holds: `Enemy`, `PathfinderMob`, not `fireImmune()`, not in entity tag `#bubbas_reworked_mobs:unafraid_of_fire` (piglin, piglin brute, hoglin, zoglin, warden, and the Boss Piglin: a piglin, whose outpost has its fire; Totems & Artifacts adds its Echo from its own data, as Echoes ignore every ward, [echoes](../totems-artifacts/echoes.md)). A mob of ours that the ward must not touch joins this tag rather than declaring its goals at work. Runs only with no target and no mind at work.
- **Minds at work:** a goal (or the mob itself, through a mixin) implementing `FireWard.MindAtWork` says when its mind is doing something; `FireWard.atWork` asks every goal of the mob and the mob, in `canUse` and again each tick in `canContinueToUse`, so a mind that starts work while the ward walks the mob off takes over at once. Implemented by `CreeperFuseGoal` (HISS), `CreeperWatchGoal` (watching states, or a pillar job), `WebSettleGoal` (any state but IDLE), `EndermanJobGoal` (`EndermanMind.acting()`, which covers cairn trades) and the bogged (`mixin/BoggedMindMixin`: TRAVEL or LURK). Priority-0 minds (drowned lurk, the giant spider's busy goal) outrank the ward anyway. `CreeperFuseGoal.stop` sets the swell back to shrinking, so a hiss whose goal is ever interrupted can't run on to a blast nobody can defuse.
- A goal and not a brain sensor because the mobs it covers (zombies, skeletons, creepers, spiders...) are goal-driven. Brain-driven hostile mobs (breeze, creaking and the like) don't get it; worth an owner call if any of those should.
- The tag is named `undead_repellents` although it repels every fire-fearing hostile mob, not only undead.

Tests (milestone, `FireWardGameTest`):
- `idleMobsKeepAwayFromALitCampfire`: an idle zombie 2 blocks from a lit campfire walks off to 4+ blocks.
- `onlyLitFireRepels`: lit campfire, lit soul campfire, fire and soul fire repel; an unlit campfire doesn't.
- `onlyFireFearingMobs`: zombie, skeleton, creeper, spider yes; blaze, wither skeleton, piglin, hoglin, zombified piglin, magma cube, warden, cow no.
- `aHissingCreeperByAFireCanStillBeDefused`: a creeper set hissing a block from a lit campfire still defuses when its player sneaks, and doesn't explode.
- `aLurkingBoggedHoldsOffTheWard`: an idle bogged's mind isn't at work; lurking, it is.
- `everyMindGoalTellsTheWardWhenItIsAtWork`: every fire-fearing mob in the registry: each of our goals holding MOVE below the ward's priority implements `MindAtWork`, unless it is idle-time movement (`RandomStrollGoal`s, `GrabLootGoal`, `DriftToHordeGoal`) or a vanilla-goal wrapper (`ChargedOnlyGoal`, `VanillaOnlyGoal`). A new mind goal fails it until it is classed.
