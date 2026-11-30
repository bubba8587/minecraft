<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: fire as a weak ward

Part of the [Reworked Mobs: undead spec](README.md).

- A **lit campfire or soul campfire, fire or soul fire** keeps hostile mobs that fear fire about **6 blocks away** (counted along the ground's grid, up to 3 up or down): an idle zombie, skeleton, creeper or spider that comes near walks off again. An unlit campfire does nothing.
- It's a **weak ward**, a deterrent and not a wall, like a small, soft version of the Totem of Warding (`specs/totems-artifacts/warding.md`).
- **Only mobs that would fear fire** (owner): goal-driven hostile mobs that fire hurts. **Never** fire-immune mobs (blazes, ghasts, magma cubes, wither skeletons, zombified piglins and the like), never the Nether natives that fire would hurt (piglins, piglin brutes, hoglins, zoglins), and not the warden.
- *Builder's choice:* **a mob already hunting someone pushes straight through.** Only mobs with nothing to fight keep off.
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
- `undead/FireWard` is a goal (priority 1, MOVE flag), added in `Mob`'s constructor by `mixin/FireWardMixin` to every server-side mob for which `FireWard.fearsFire` holds: `Enemy`, `PathfinderMob`, not `fireImmune()`, not in entity tag `#bubbas_reworked_mobs:unafraid_of_fire` (piglin, piglin brute, hoglin, zoglin, warden, and the Boss Piglin: a piglin, whose outpost has its fire). Runs only with no target.
- A goal and not a brain sensor because the mobs it covers (zombies, skeletons, creepers, spiders...) are goal-driven. Brain-driven hostile mobs (breeze, creaking and the like) don't get it; worth an owner call if any of those should.
- The tag is named `undead_repellents` although it repels every fire-fearing hostile mob, not only undead.

Tests (milestone, `FireWardGameTest`):
- `idleMobsKeepAwayFromALitCampfire`: an idle zombie 2 blocks from a lit campfire walks off to 4+ blocks.
- `onlyLitFireRepels`: lit campfire, lit soul campfire, fire and soul fire repel; an unlit campfire doesn't.
- `onlyFireFearingMobs`: zombie, skeleton, creeper, spider yes; blaze, wither skeleton, piglin, hoglin, zombified piglin, magma cube, warden, cow no.
