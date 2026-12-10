<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: weapons, arrows, and what strength does on a hit

Part of the [Bubba's Infused Gems spec](README.md).

## Weapons and arrows

- **Hook:** `EnchantmentHelper.doPostAttackEffectsWithItemSourceOnBreak`, which every vanilla post-attack path reaches with the weapon that hit: a player's melee and stab attacks (they call the item-source variant directly, so a hook on `doPostAttackEffects` would miss them), mobs' melee, sweeps, and thrown tridents. Bows and crossbows are skipped there (their arrows carry the gems).
- **Scaled effects** apply gem mob effects `bubbas_infused_gems:gem_<effect>` (Turtle Master: its own effect). Amplifier = potency in 1 % steps; vanilla icon via `HudMixin` (Turtle Master shows Resistance's); "Poison 46%" in the inventory.
  - Potency: (s / 0.90)^0.5 of the strongest potion's level, so the perfect weapon matches it on the target (Poison II, Slowness IV...).
  - Duration: `GemHits.duration`, at most 8 s, floors from the JSON (Q15).
- **On/off harmful effects** apply the vanilla effect for s/cap of 8 s, floored (Nausea and Glowing: their dials below). Freezing is one: the hit gives vanilla's Freezing effect, which leather armor, fire and freeze-immune mobs (vanilla's `immune_to_freezing` tag: every undead, polar bears, snow golems) shrug off as in vanilla.
- **Healing and Harming** strike every hit (`GemHits.strike`), resetting the target's damage cooldown first so the hit's own cooldown doesn't swallow the strike. Harming's strike uses its own damage type `bubbas_infused_gems:gem_strike` (indirect magic, in `#bypasses_cooldown` and `#bypasses_armor`) and restores the target's hit cooldown and `lastHurt` after, so clicks during the cooldown land nothing and trigger no gems.
- A target immune to the vanilla effect gets nothing.
- **Drawbacks** go on the target for 3 s (`DRAWBACK_HIT_S`), refreshed by each hit.
- **Hunger hit (owner):** drains twice Hunger III's rate for at least 4 s, and a player target loses at least one food point's worth (4.0 exhaustion) per hit: what the effect won't drain in time is added at the hit.
- **Arrows:** the `AbstractArrow` constructor that takes the firing weapon (vanilla's `firedFromWeapon`, which every arrow item's `createArrow` passes: plain, tipped and spectral arrows from bows, crossbows and skeletons) gives the arrow the weapon's hit plan beside its pickup stack (so the pickup stays plain). Thrown tridents are left out (they hit through the weapon hook above); dispensers pass no weapon. A plain `Arrow` also takes the trail color of its first non-drawback gem, any hit kind (the effect's own color, `GemText.holder`; test `GemEffectsGameTest.bowsTipArrowsAndPickupStaysPlain`). The plan is saved with the arrow (`bubbas_infused_gems:gem_hit`) and applied in `AbstractArrow.onHitEntity` right after the arrow type's own hit effects (`doPostHurtEffects`: a spectral arrow's glowing, a tipped arrow's potion). A vanilla tipped effect of the same effect competes with the gem's (the stronger level wins, under rule `gem_vs_potion` "stronger"; with any other value both apply, as everywhere else); different effects both apply.

## What strength does on a hit: one dial per effect (owner's answers to `docs/research/effect-gems-strength-proposal.md`)

Dials set per build are `HIT_CURVES` in the model: (weak, mid, perfect) at the reference weapons' strength shares (the model's Early and Mid weapons, 9 % and 43 %, and the perfect weapon), straight lines between, flat below weak. Exported as each effect's `hit_curve` and read by `Balance.hitCurve`.

- **Potency hits** (Poison, Wither, Slowness, Weakness, Mining Fatigue, Hunger; Q1/Q2): strength is potency; they last at least 4 s, up to 8 s at perfect. Wither stays at the skull's Wither II (Q3). Hunger and Mining Fatigue do nothing to mobs, as in vanilla (Q4/Q5).
- **Screen effects** keep strength in duration: Blindness and Darkness by the general rule; **Nausea 4 / 6 / 10 s** (Q11); **Glowing 10 / 30 / 60 s** (Q12); Infested vanilla (Q13).
- **Levitation** (Q6, hit kind `control`): both the rise speed (**0.3 / 0.6 / 1.8 blocks/s**) and the time (**3 / 4 / 6 s**) scale. The hit is the gem effect `gem_levitation` at the strength share; `WornEffects.gravity` runs vanilla's own levitation step (move 0.2 of the way to the rise speed each tick) at that speed, mobs and players alike, with no air-time limit (Q7). Slow Falling on a target is vanilla's (Q8).
- **Wind Burst** (Q9): any hit throws at least 0.35 up; any worn landing bounce is at least 0.25.
- **Weaving** (Q14): chance **10 / 25 / 50 %** per hit, no cooldown. Below perfect: one web at the feet (only into air). The perfect weapon: 2-3 webs around the target by vanilla Weaving's placement rule (air spots on a sturdy floor). Webs stay (Q15).
- **Ender** (Q18/Q19, an action): chance **10 / 25 / 40 %** per hit to blink the target with vanilla's `TeleportRandomlyConsumeEffect` (diameter 16, chorus fruit's own landing rules, sound and game event), players included.
  - A blinked **mob** is briefly confused (owner): it drops its target (`Mob.setTarget(null)` and the brain's attack-target memory) and takes no new one for `ENDER_CONFUSED_TICKS` 20 (1 s), then behaves normally. `EnderConfusionMixin` holds off `Mob.setTarget`, which every target goal goes through, and for brain-driven mobs (piglins, hoglins, wardens) erases the brain's attack-target memory before and after each AI step. Players only teleport.
  - No boss exemptions: vanilla has no teleport immunity to match, so the Wither, Ender Dragon and Warden can be moved; the owner decides whether to exempt them (Open).
- **Breeze** (Q22, hit kind `control`): the target carries the Breeze gem effect (lasts 4-8 s like a potency hit) and **every projectile it launches veers** (owner: one rule for every projectile-launching mob).
  - The uncertainty vanilla passes to `Projectile.shoot` is multiplied **x3 / x6 / x12** (from at least 1) (`BreezeVeerMixin`). That covers every shot and throw, `shootFromRotation` and `spawnProjectileUsingShoot` included: arrows, bolts, fireworks, tridents, snowballs, witch potions, llama spit, wind charges. Base spread: vanilla's 0.0172275 per unit of uncertainty.
  - Powered projectiles built with a shooter (fireballs, wither and dragon skulls) get the same spread on their direction (`BreezeVeerFireballMixin`).
  - Shulker bullets home, so each new heading they pick is wobbled by the same spread (`BreezeVeerShulkerMixin`).
  - Not covered: evoker fangs and vexes (not projectiles) and fishing hooks (they set their own velocity; players only). Zombies hold bows but never fire them in vanilla, so a Breeze hit changes nothing for them.
- Silence on a weapon is unchanged (Q20/Q21 backlogged).
