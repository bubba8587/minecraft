<!-- dte:C1,B15,B17,B21 -->
# Monster camps: shade and the underground room (owner)

Part of the [Reworked Mobs: monster camps spec](README.md).

The owner asked for guaranteed shade spots and one small-to-medium underground room the mobs can go in; otherwise they burn. Camp mobs burn in daylight like any others. Every camp has:
- a **lean-to:** open toward the fire, 3 wide and 2 deep, the roof four blocks up (three blocks of headroom; the owner asked for it taller after mobs got stuck), fence posts, a plank back wall, bedrolls;
- **roofed towers:** lookouts on the platform and mobs under it are shaded;
- **one underground room** under the fire: 3 high, dark, rock walls, a beamed plank ceiling, cobwebs in the corners, a few bones, and a small chest (`chests/camp_room`; [chest tiers](chest-tiers.md)). Its size varies ([layout](layout.md#variety-owner-varying-numbers-of-every-element)); overworld camps have more floors below it ([mini dungeons](dungeons.md)). It is reached by a 2-wide stair tunnel, and skipped where the world isn't deep enough (superflat).

**Taking cover is vanilla's own behaviour, only when not fighting** (owner: don't reinvent it; owner 2026-11-29: sun avoidance is a when-not-fighting behaviour):
- camp members (`CAMP_TAG`; zombies and the skeleton family that burn in daylight, `CampSunGoals.applies`) get `camp/CampSunGoals`: `Shelter` (vanilla's `RestrictSunGoal`, priority 2) and `Flee` (vanilla's `FleeSunGoal`, priority 3, speed 1.0), both only while the mob has no live target (`CampSunGoals.fighting`). So they shelter while idle, and once they have a target they chase it into the sun and burn;
  - `Shelter` adds the no-target check to `canUse`; when a target appears it stops and vanilla's `stop()` turns `GroundPathNavigation.setAvoidSun` off (the target selector runs before the goal selector, and stops run before starts, so the attack that starts that tick already paths into the sun); target gone, it starts again;
  - `Flee` adds it to `canContinueToUse` (vanilla's `canUse` already won't start with a target), so a target cuts a run for shade short (vanilla skeletons' flee, 3, outranks their bow, 4; zombies' attack shares priority 3);
  - the skeleton family's vanilla pair is removed (`GoalSelector.removeAllGoals`, exact vanilla classes) and the camp pair added, once per mob (`CampMemberMixin`); zombies have no vanilla sun goals. Patrols and world mobs stay vanilla;
  - why: while `RestrictSunGoal` runs, `trimPath` cuts every path at its first sunlit node (when the mob stands in shade), chase or not, and the stair tunnel is open to the sky from its first step, so by day a chasing mob stopped at the bottom step;
  - leash: walking home clears the target, so `Shelter` is on; a mob in shade outside its home range gets no closer, so it gives up for 30 s and waits in the shade, then tries again ([camp member minds](minds.md)). The fire ward also runs only without a target;
- husks don't burn; a helmet keeps the sun off, as in vanilla;
- a roster that appears by day appears in the shade (the room first).

**Shade code:**
- `camp/CampShade` only answers where the shade is: `sunBurns` (vanilla's rule: `isBrightOutside` and the `monsters_burn` environment attribute), `resolve` (the standable, covered height at a spot, with three blocks of headroom, since leaders are 1.25x), `covered` (blocks overhead, not sky light). Carpet (the lean-to bedrolls) counts as open.
- `CampPiece.shadeSpots()` (saved on the site as `shade`), `tunnelStep(i)`, `leanToSpot()`.
