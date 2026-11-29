# Camp sun AI: docs report (2026-11-29)

Builder report for merging into `specs/monster-camps.md` and the player docs. Governs: C1 (owner).

## Owner decision

Sun avoidance is a when-not-fighting behaviour. Camp members shelter while idle; once they have a target they chase into the sun (and burn).

## Player-facing change (player-docs, Monster Camps page, near line 100)

Suggested text after "By day they keep to the shade ...":

> Once they've spotted you, though, they come after you, sun or no sun: chase a camp's monsters out of their room by day and they follow you up the stairs and burn for it. When they lose you, they head back for the shade.

## Spec facts (specs/monster-camps.md)

Replace the "Taking cover is vanilla's own behaviour" bullets, and mark the "Sun AI more like vanilla" plan as built (2026-11-29):

- **Sun AI (built 2026-11-29):** camp members (`CampTuning.CAMP_TAG`; zombies and the skeleton family that burn in daylight, `CampSunGoals.applies`) get `camp/CampSunGoals`: `Shelter` (vanilla's `RestrictSunGoal`, priority 2) and `Flee` (vanilla's `FleeSunGoal`, priority 3, speed 1.0). Both run only while the mob has no live target (`CampSunGoals.fighting`: `getTarget()` non-null and alive).
  - `Shelter` adds one condition to `canUse` (no live target). Its `canContinueToUse` is `canUse`, so when a target appears the goal stops at the next full goal tick, and vanilla's `stop()` turns `GroundPathNavigation.setAvoidSun` off. The goal selector's cleanup pass runs before its start pass, and the target selector runs before the goal selector, so the attack goal that starts in the same tick paths with sun avoidance already off. When the target is gone, `Shelter` starts again and turns `avoidSun` back on.
  - `Flee` adds the same condition to `canContinueToUse` (vanilla's `canUse` already refuses to start with a target), so a target cuts a run for shade short.
  - The skeleton family's vanilla `RestrictSunGoal` and `FleeSunGoal` are removed (`GoalSelector.removeAllGoals`, matching the exact vanilla classes so subclasses aren't touched; it stops a running one first, which turns `avoidSun` off) and the camp ones added. Zombies have no vanilla sun goals, so they just get the camp ones. This happens once per mob instance (`CampMemberMixin`'s `WeakHashMap` set), on the first server AI step. Goals aren't saved, so a reloaded mob gets them again.
  - Patrols (not on the roster, no `CAMP_TAG`) and world mobs keep vanilla behaviour.
  - Vanilla's helmet rule still applies: a helmeted mob skips both goals.
- **Why it mattered:** while `RestrictSunGoal` runs, `GroundPathNavigation.trimPath` cuts every path at its first sunlit node, chase or no chase (only when the mob itself stands in shade). The room's stair tunnel is open to the sky from its first step, so by day a mob chasing the player up it stopped at the bottom step.
- **Interactions checked:**
  - *Camp leash:* while a mob walks home, the leash clears its target every tick, so `Shelter` is on. A mob already in the sun isn't affected, since `trimPath` doesn't trim while the mob stands in sunlight. A mob in shade outside its home range has its path home cut at the shade edge and waits in the shade until dusk. That's how it was before this change too, since vanilla's goal was on all day. If a target is picked up again for a tick on the way home, `avoidSun` goes off for that tick, which does no harm.
  - *Undead fire ward:* `FireWard` (priority 1, MOVE) also runs only without a target, so it follows the same rule. No conflict.
  - *Roster by day (`CampRoster`, `CampShade`):* unchanged. The roster appears in shade, idle, so `Shelter` keeps it there. `exposedCampMobsSeekShade` still passes.
- **Spec line to fix:** the milestone objectives list says `exposedCampMobsSeekShade` puts "a skeleton" in the sun. The test uses a bare-headed camp zombie.
- **Mixins line (spec ~269):** `CampMemberMixin` now installs `CampSunGoals` for every camp zombie and skeleton-family member, replacing "gives camp zombies vanilla's `RestrictSunGoal` and `FleeSunGoal` once".

## FleeSunGoal choice

Camp members keep vanilla's flee-the-sun behaviour, made a when-not-fighting behaviour like sheltering. Vanilla's `FleeSunGoal.canUse` already refuses to start while the mob has a target. The only gap is a run already under way when a target appears: vanilla keeps running to its shade spot (up to about 10 blocks) before fighting. For skeletons that's because flee (3) outranks the bow (4). For camp zombies it's because flee and `ZombieAttackGoal` share priority 3, so the attack can't interrupt (in 26.3 the zombie's attack goal is 3; the spear goal is 2). `Flee` closes that gap with one extra condition. Everything else is vanilla: when to flee, where to, speed and priority.

## Milestone test objectives (CampsGameTest)

- `campMobsChaseIntoTheSun` (camp_noon): in a roofed stone shelter open on one side, a bare-headed camp zombie and a camp skeleton with a bow have the camp sun goals once and no vanilla ones. Idle, a path from each to a sunlit spot 11 blocks out has no sunlit nodes. Given a survival player standing there as a target, the skeleton's path reaches sunlit nodes and the zombie walks out into the sun. With the player gone and its target cleared, the skeleton's path stops at the shade again. The test waits for the light to settle (polls the sky light until the roof shades and the open ground is lit). It was checked to fail with the old behaviour (shelter regardless of target).
- Objective, no test yet: a burning camp skeleton running for shade stops running the moment it gets a target (`Flee` cut short), and fights.

## Numbers

- `Shelter` priority 2, `Flee` priority 3 at speed 1.0 (vanilla's values).
