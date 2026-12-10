<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: tuning: stats, combat, walk animations

Part of the [Reworked Mobs: undead spec](README.md).

The early game is meant to be quite a bit tougher: high health and armor-shredding hits, balanced by undead being slow and easy to escape. (Bubba's Reworked Mining slows bare tools: `specs/reworked-mining.md`.)

All values are **starting values, owner to tune**, in `UndeadTuning`. Code: `undead/UndeadCombat`, `undead/entity/DriftToHordeGoal`, client `client/undead/UndeadGaits`. Everything is scoped to our woken undead (`#bubbas_reworked_mobs:woken_undead` or our own entity/renderer classes); vanilla mobs are unchanged.

## Stats

Our entity types' default attributes (`FabricDefaultAttributeRegistry.register`):

| | Health | Speed | Fist damage |
|---|---|---|---|
| Woken skeleton (and stray) | 40 (owner, 2026-11-29) | 0.15 | 1 |
| Woken zombie (and husk) | 40 (owner, 2026-11-29: "too much health relative to normal spawns") | 0.13 | 1 |
| Vanilla, for comparison | 20 | 0.25 skeleton / 0.23 zombie | 2-3 |

Zombies get no reinforcements and don't turn into vanilla drowned. Woken undead stay ours in powder snow too: a woken stray never freezes (vanilla's stray doesn't either), and a woken skeleton freezing in powder snow turns into a woken stray, not a vanilla one (vanilla's freeze timing: 7 s in the snow, then 15 s shaking; `mixin/SkeletonFreezeMixin`, the woken stray type is `immuneTo(#stray_immune_to)` like vanilla's).

## Combat

- **Fists shred armor only in a streak (owner's change).** One fist hit does almost nothing; an undead that traps the player and keeps hitting tears their armor apart.
  - Each undead keeps its own streak against its current victim (several undead on one target each count separately). A hit within 3 s (60 ticks) of its last keeps the streak; a longer gap or a new victim restarts it.
  - Extra armor durability per hit by streak: 1st 0, 2nd 1, 3rd 3, 4th and later 6, spread over the worn armor pieces (head first gets any remainder). This is on top of vanilla's own wear (players only: max(1, damage/4) per piece).
  - Only bare-handed melee (empty main hand), only unblocked hits.
  - Applied in Fabric's `ServerLivingEntityEvents.AFTER_DAMAGE`; streaks live in a weak map keyed by the attacker (no NBT, they lapse on unload).
- **Smite kills outright by chance:** any undead (`#minecraft:undead`) but a boss (`#c:bosses`: the Wither), 1 % per level (Smite V = 5 %; was 4 % on woken undead only). Expected hits with netherite Smite V: vanilla 20-health undead 1 (unchanged), woken undead 1.95 (2 without), Wither Captain 5.6 (6 without); with soul-fire and soul particles and the zombie-villager cure sound (pitch 1.4).
  - Added as a `post_attack` effect on Smite through Fabric's `EnchantmentEvents.MODIFY_WITH_LOOKUP` (composes with datapacks that change Smite; `smite.json` is not overridden). Requirements: `entity_properties` on `#minecraft:undead`, not `#c:bosses`, plus `random_chance` with `enchantment_level` linear 0.01.
  - The kill is 10000 damage of `bubbas_reworked_mobs:purged` (in `#bypasses_armor`, `#bypasses_cooldown`, `#bypasses_enchantments`, `#bypasses_resistance`, `#bypasses_effects`, `#no_knockback`; the death message reuses vanilla's "magic"), credited to the player for loot and XP.
- **Bows:** our skeletons take 25 % of arrow damage (any `AbstractArrow`); our zombies take 2x from headshots.
  - A headshot is an arrow whose position, when it hurts, is in the top quarter of the hitbox (adult zombie: above 1.46 of 1.95 blocks, matching the 0.5-block head cube). Vanilla moves the arrow to the hit point on the (0.3-inflated) hitbox before calling hurt, so no mixin is needed.
  - Both are applied in our entity classes' `hurtServer`, before armor.

## Walk animations

- Owner's brief, in place of a generic stagger. Our own model subclasses (body and armor, so armor follows) in our own renderers; no mixin into the shared humanoid model, so vanilla mobs can't be affected. GeckoLib not needed.
- Skeletons walk with vanilla's legs and vanilla zombie arms (both reaching straight out, raised higher when aggressive), except while drawing a bow.
- Baby zombies keep vanilla's model and vanilla movement.

## Zombie shamble

**LOCKED: owner-approved in play ("the zombie animation looks AWESOME"); change it only on the owner's word.** A heavy, limp drag, then a fall onto the good leg. Owner's direction: "drag that back leg up, then push forward in a faster motion with a stiff-ish front leg", "more like a longer drag then a 'hop' with that front leg", but not "too lurchy".

Two phases per cycle, and the zombie's real movement pulses with them, gently: the jerk comes from the timing (long drag, quicker step), not from violent speeds. Code `undead/ZombieGait`; numbers in `UndeadTuning` and `UndeadGaits`.

- **Cycle:** 30 ticks.
- **DRAG** (the first 75 %): the body keeps creeping forward at 0.9x the average speed.
  - The stiff right leg is planted, in front at the start and behind at the end, sweeping back as far as the body moves (-0.45 to +0.4 rad).
  - The bad left leg is dragged up from behind (+0.55 rad) to under the hip (eased in and out, toe turned out, scraping, faster than the body).
- **STEP** (the last 25 %; called the lurch in code): speed `0.9 + k sin²`, with k chosen so the cycle averages exactly 1x (1.3x on average over the step, peak 1.7x). After the body's momentum the server measures 0.9x through the drag and about 1.5x at the peak, so escape difficulty is unchanged.
  - The body falls onto the good leg: the right leg swings through stiff (eased) and lands in front.
  - The torso pitches forward (+0.10 rad) and slowly rights itself through the drag; a slight dip (0.6/16 block) on landing, no bounce.
  - The now-planted left leg sweeps back by exactly the body's distance through the step.
- **Dead weight and overlap:**
  - The arms hang and swing like pendulums a beat behind the body, forward with the fall (up to 0.35 rad, never backward), drifting back to hanging through the drag; the left a little later and smaller.
  - The torso rocks onto the bad side as the good leg swings through, and back over the good leg through the drag (0.05 rad either way).
  - The head lolls after the torso and nods a little after the fall.
- **Server:** `WokenZombie.setSpeed` multiplies the speed the move control sets every walking tick by `sqrt(velocity factor)` (mobs accelerate by speed squared: the speed and the forward input both carry it). No attribute modifier, so nothing is synced. It applies whenever the move control walks the zombie, chasing included (that's the escape case). A zombie standing still (idle, or hitting at arm's reach) moves nothing and stands. Not for babies or in water.
- **Phase:** `(gameTime + murmurHash(entity id) mod 30) mod 30`, the same on client and server with no packets. Each zombie has its own offset, so a horde doesn't lurch in step.
- **Client:**
  - The renderer reads the same phase **4 ticks behind** (`WokenZombieRenderer.CLIENT_LAG_TICKS`): the body's momentum and the client's interpolated position put the visible motion 3-4 ticks behind the server's phase. `UndeadGaitClientGameTest` measures and prints it as `[gait-lag]`.
  - How much it shambles eases in over a few ticks once it moves and out once it stands (`WokenZombie.gaitWalk`, client only).
  - Spread straight legs lift the hips, so the body drops until the lower foot touches the ground.
  - The client sees positions every 3 ticks (vanilla zombie update interval), so the step shows as 2-3 steps of motion.
- **Tests:**
  - `ZombieGaitGameTest`: chasing with its own AI against a vanilla zombie of the same speed: same average within 15 %, slower drag ticks for most of the cycle, ticks over 1.25x in the step.
  - `UndeadGaitClientGameTest` screenshots one full cycle from the side (`gait-side-0..9`, 3 ticks apart from the start of a drag, so frames 0-7 are the drag and 8-9 the step), the front, and the whole file.

## Zombies drift into groups

- A goal at priority 6 (after attacking and grabbing loot, before strolling).
- Every 200 ticks (each zombie on its own random offset), a woken zombie with no target makes one entity query for other woken zombies within 24 blocks (6 up/down). It takes the nearest one and the zombies within 8 blocks of it as the group, and walks to the group's centre at normal speed, stopping within 3 blocks.
- A target always wins: the attack goals hold the move flag, and the goal stops when a target appears.
