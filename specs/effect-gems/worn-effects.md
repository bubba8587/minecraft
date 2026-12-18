<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: worn effects and caps

Part of the [Bubba's Infused Gems spec](README.md).

## Per-effect worn caps (owner: the perfect set "should feel much more impactful")

What the perfect armor set (12 perfect gems in netherite) reaches, as a share of the strongest vanilla level.

- Model: `WORN_CAP`, grouped as `WORN_COMBAT_CAP`, `WORN_FULL_CAP`, `WORN_DEFAULT_CAP` and the mobility constants; exported as each effect's `worn_cap`.
- **Mobs whose worn gems do nothing:** `GemTotals.ofArmor` returns no totals for an entity in `#bubbas_infused_gems:ignores_worn_gems` (empty here; Totems & Artifacts adds its Echo, which wears a copy of its carrier's socketed armor for the look). No worn effect, attribute or kept-on vanilla effect reaches it.
- `GemTotals.ofArmor` scales each armor total by worn_cap / 0.90, so every build keeps its share. It snaps a total within 1e-6 of its cap onto it, so "full" effects never miss by rounding.
- **Harmful effects in armor stay at 0.90** (they hurt the wearer). An undead wearer's swapped Healing reads at Harming's scale.
- **Effects measured as a share of their own best keep 0.90**, where the perfect set is already 100 %: Wind Burst, Weaving, Oozing, Silence, Saturation, Ender and Breeze, Hero of the Village (30 % cheaper at the cap).

| Effect | Worn cap | Perfect set | Strongest vanilla |
|---|---|---|---|
| Strength, Resistance, Turtle Master, Regeneration, Health Boost, Absorption | 1.00 | the full potion, permanently: +6 attack damage; damage taken -40 %; -80 % damage taken and -90 % speed; 0.8 HP/s; +8 max health; 16 HP shield | Strength II, Resistance II (beacon), strong Turtle Master, Regeneration II, Health Boost II, Absorption IV |
| Healing | 1.00 | 26.9 % of each survived hit back (its own curve: 25 % at 0.90) | (no worn vanilla equivalent) |
| Fire Resistance, Water Breathing | 1.00 | complete: the real vanilla effect, kept on (ambient, no particles) like Invisibility's | Fire Resistance, Water Breathing |
| Night Vision, Conduit Power, Invisibility | 1.00 | complete: full night-vision brightness; air never runs out in water, full underwater mining and sight; mobs notice the wearer at 7 % range plus real invisibility | the potion / the conduit |
| Luck | 1.20 | +1.2 luck | Luck I (+1) |
| Haste | 2.5 | mining x2.0, attack speed +50 % | Haste II (beacon): x1.4, +20 % |
| Speed | 1.875 | +75 % speed | Speed II: +40 % |
| Jump Boost | 2.19 (`WORN_JUMP_HEIGHT` 1.79) | jump about 4.5 blocks, safe fall +4.4 | Jump Boost II: about 2.5 blocks |
| Dolphin's Grace | 1.8 | water drag 0.976 (1.8x the potion's swim-speed gain) | drag 0.96 |
| Slow Falling | 1.8 | falls 1.8x slower than the potion (gravity 0.0056), no fall damage | gravity 0.01 |

With a vanilla effect of the same kind, the stronger-applies top-up still holds (a perfect Speed set adds only its part above Speed II).

**Base Power ladder in practice.** Reference full sets of 12 tier-3 gems from the strongest potion:

| Set | Total | Share of the cap |
|---|---|---|
| amethyst in iron | 0.31 | 35 % |
| quartz in gold | 0.42 | 47 % |
| diamond-base in diamond | 0.63 | 70 % |
| Base Power V in netherite | | 88 % of the perfect set |
| the perfect set | 0.90 | 100 % |

The model's early-game floors: weakest single gem 0.015, early kit band 0.08-0.30, early Healing kit 4.5 %.

## Worn effects

**Totals and caching.**

- Totals (`effect/GemTotals`) are recomputed only on `ServerEntityEvents.EQUIPMENT_CHANGE` for armor slots and cached on the entity (mixin field).
- Every hook reads `effect/GemValues`: the worn total after the undead swap (Healing and Harming trade places on undead), immunity (`canBeAffected` with the vanilla effect: undead and poison, wither skeletons and wither), and "the stronger applies" against a vanilla effect of the same kind, maxed with a gem effect a weapon put on the entity.
- Gear factor: an unknown (modded) armor piece with gems counts as iron in a run of 1 and breaks any matching run; an unknown weapon counts as iron.
- **Client totals:** the client keeps its own totals for the local player, recomputed only when an armor stack changes or when its Reworked Beacons receipts change or run out. Used for gravity, levitation, water drag, the Night Vision lightmap and Conduit Power's underwater sight (`LightmapMixin`), and the worn screen effects.

**Attribute effects.** Transient modifiers (`worn/<effect>/<i>`) set by `WornEffects.updateAttributes` on equipment change and on every effect change (see [gem and vanilla effect of the same kind](#gem-and-vanilla-effect-of-the-same-kind-q31)).

**Per tick, only for entities with gems:**

- Regeneration heal; Hunger exhaustion; Freezing chill; Poison and Wither every 10 ticks.
- Absorption refill (Absorption, below).
- Conduit Power's wet-only modifiers (`wet/conduit_power/<i>`, on only in water or rain). Armor and hit share them: the hit effect puts no modifiers of its own, and `WornEffects.wetTick` (run by the armor tick and by the hit effect's tick) sets them from the stronger of the two (`GemValues.whole`) against vanilla's effect, so a hit works on a target without the armor and a stronger hit never removes the wearer's own. Test: `BalanceReviewGameTest.conduitPowerHitWorksAndKeepsWornPower`.
- Kept-on vanilla effects: Glowing always (owner); Invisibility only at the perfect complete set (owner, Q33); Fire Resistance and Water Breathing at their perfect sets. Re-applied as ambient, particle-free effects for 100 ticks, checked every 20. A gear change that ends one removes it at once (told apart from a real potion's by being ambient, particle-free and at most 100 ticks long).

**Hooks, by effect:**

- **Resistance and Turtle Master:** at `getDamageAfterMagicAbsorb`, the strongest reduction of the two and a vanilla Resistance. Turtle Master's movement slowness shares the `worn/slowness` attribute path (`WornEffects.updateSlowness`), taking the stronger of Slowness gems, Turtle Master gems, and vanilla Slowness.
- **Fire Resistance:** same hook, on damage tagged `is_fire`.
- **Harming (worn):** same hook, on attacks and falls.
- **Freezing (worn):** the wearer is held at `frozen_share` (0.9) x s of the way to frozen (vanilla's frozen ticks, raised by up to 4 a tick and never past that share): slowed and shaking like someone in powder snow, but never frozen solid, so no freeze damage. Anything that stops vanilla freezing stops it (`canFreeze`: leather armor, being on fire, freeze-immune mobs, spectators).
- **Healing and Infested:** after damage (`ServerLivingEntityEvents.AFTER_DAMAGE`). Infested calls vanilla's `onMobHurt` with chance s.
- **Wind Charged, Weaving and Oozing at death:** `AFTER_DEATH`, vanilla's `onMobRemoved` with chance s, not on top of the real effect.
- **Slow Falling and Levitation:** at `getEffectiveGravity`. Slow Falling keeps the lower of vanilla's gravity (0.01 with the potion) and the gems'.
- **Levitation (owner, after playtest):** always rising, 0.16 blocks/s for any gem up to about 0.46 at the cap (`LEVITATION_MIN_RISE` 0.008, `LEVITATION_BEST_RISE` 0.0232 blocks/tick), about half of vanilla Levitation I's 0.9.
  - Below the rise speed the velocity goes straight to it: vanilla's 0.2-a-tick easing at these speeds stays under the 0.003 blocks/tick that `aiStep` rounds to 0, so it would barely move.
  - Above it (a jump) it eases down as vanilla does.
  - Worn Levitation doesn't negate falls: while falling, gravity is only x (1 - s/cap); the rise applies on the ground and once the fall has slowed.
  - Not in fluids or while gliding. Computed on the client for players, who move client-side. Tested on a server mob and a real client player in survival and creative.
- **Dolphin's Grace:** at `travelInWater`'s drag. With gems worn, vanilla's own "potion: drag 0.96" line is skipped and the hook takes the stronger of the potion's 0.96 and the gems' drag.
- **Saturation (owner):** restores food and saturation like the vanilla effect.
  - Food fills only up to round(6 + 14 r), with r = s / Saturation's cap (`SATURATION_FOOD_BASE`, `SATURATION_FOOD_SPAN`; `WornEffects.saturationFoodTarget`): a weak gem about 7, a mid build 13-14, only the perfect set 20. So only the perfect set feeds vanilla's fast regeneration and gives the vanilla effect's free food.
  - Saturation added scales by r too and stays at most the food level, as vanilla clamps it (`FoodData.eat(n, r)`, whole points as a per-player carry builds up).
  - Rate: 0.035 food points/s for the weakest gem up to 1.0 at the cap, geometric in between (`SATURATION_MIN_RATE`, `SATURATION_BEST_RATE`): a single weak gem about a point every 22 s, the best build about a point a second (vanilla: 20 a second).
  - The same on a hit target for the hit's few seconds.
- **Invisibility:** at `getVisibilityPercent` (stealth x (1 - 0.93 s)), plus `waypoint_transmit_range` -100 % from s 0.5.
- **Hero of the Village:** at `Villager.updateSpecialPrices`, the stronger of vanilla's and the gem's cut, at most 30 % at the cap. When the gem's cut is stronger, vanilla's is switched off and the gem's applied as floor(cut x cost): the gem alone has no 1-emerald floor (design), so a weak gem leaves 1-emerald trades at full price (`BalanceReviewGameTest.weakHeroGemHasNoEmeraldFloor`). With the Hero potion too, vanilla's floor stays: the potion's cut (30 % and up) wins over any gem (at most 30 %), so vanilla prices with its floor (`weakHeroGemWithThePotionKeepsTheEmeraldFloor`); if a balance change ever let the gem win there, `VillagerMixin` keeps the floor for potion holders. Trade prices only; villager gifts stay vanilla's.

**Absorption (owner, playtest).**

- A new or bigger gem shield fills at once on equip, joining or respawning. Within 30 s of that fill, putting on more Absorption gear fills only the share that is new since then (attachment `equip_fill_share`), so a set put on piece by piece fills piece by piece, and taking gear off and on again adds nothing. Equipping is not being hurt: it never starts the refill wait. Test: `BalanceReviewGameTest.absorptionPiecesPutOnOneByOneEachFill`.
- Then it refills 30 s (600 ticks) after the last damage.
- The refill (after damage and on equip) fills only up to the gems' own share, never a golden apple's part.
- The equip-fill throttle is game time and the share filled, saved on the wearer (attachments `last_equip_fill` and `equip_fill_share`, kept on death), so rejoining or respawning doesn't refill inside it.
- **The wait is shown (owner, B19):** on players, every armor piece carrying an Absorption gem (main or bonus) shares one item cooldown group (`effect/AbsorptionCooldown`, `mixin/ItemCooldownsMixin`). It is put on cooldown for the refill time on each damage, so vanilla's cooldown sweep (as on wind charges and ender pearls) runs over those pieces in the inventory and hotbar exactly while the shield waits. The sweep is display only: right-click equipping those pieces still works while it runs (`mixin/AbsorptionArmorUseMixin` server side, `client/mixin/ClientAbsorptionArmorUseMixin` client side, which skip vanilla's cooldown check for Absorption armor). Mobs are unchanged. Test: `GemsEverywhereGameTest.absorptionRefillWaitShowsAsItemCooldown`.
- A hit's Absorption fills the shield only when the effect is new.

**Worn screen effects (owner, after playtest).** Worn Darkness, Blindness and Nausea put no vanilla effect on the wearer. Instead the wearer's own client draws s of the effect's strongest look, steady, from its own gem totals. (A re-applied vanilla effect made the screen fully dark and blink as vanilla's pulse and fade restarted.)

- Darkness dims the lightmap (`LightmapMixin`: vanilla's darkness scale 0.45 x s, without its cosine pulse).
- Darkness and Blindness pull the fog in s of the way to vanilla's (15 and 5 blocks) and darken its color by (1 - s)^2 (`FogRendererMixin`).
- Darkness and Nausea raise `LivingEntity.getEffectBlendFactor` to s on the client, which drives Nausea's wobble and Darkness's brightness drop.
- One weak gem is a slight dim (7 %); the best build 90 % of vanilla's darkest. Nothing is re-applied, so nothing blinks. A real potion's effect, when present, draws itself as in vanilla.
- Blindness's other vanilla rules (no sprinting, no critical hits) are not applied by gems.
- On weapons the real effects are used; a refreshing hit updates the existing instance in place (vanilla's `MobEffectInstance.update`), so it doesn't restart the fade (vanilla Darkness still pulses as in vanilla).

## Gem and vanilla effect of the same kind (Q31)

Never added; the stronger applies, with no state of our own to go stale.

- **Worn attribute gems:** `updateAttributes` runs on equipment change and at the end of `onEffectAdded`, `onEffectUpdated` and `onEffectsRemoved`, which every source goes through (potions, splash and lingering clouds, tipped arrows, beacons, conduits, golden apples and totems, milk, expiry, death). It sets the gem modifier to exactly what makes the attribute equal the stronger of the two:
  - `add_value`: gem(s) - vanilla(f);
  - multiplied operations: (1 + gem(s)) / (1 + vanilla(f)) - 1;
  - removed when vanilla is at least as strong.
  - f is the vanilla level as a fraction of the 1.0 level (the model's `level_one` and `worn_amplifier`). The vanilla effect keeps its own modifier, timer and icon. Modifiers are transient, so nothing survives a save or a respawn; the next refresh restores the right value.
  - They also top up above a gem effect from a hit, never adding to it.
- **Worn hook gems** read the vanilla effect at call time, so they need no updates. Two kinds:
  - where the hook adds the gem's part to what vanilla does (regeneration, hunger, the death procs), only the part above the vanilla level: s - f (`GemValues.worn`, `value`); Resistance uses the combined reduction;
  - where vanilla's effect sets the result outright and the hook keeps the stronger of the two (Slow Falling's gravity, Dolphin's Grace's drag, Hero of the Village's price cut, Night Vision's and Conduit Power's brightness), the gems' whole strength against vanilla's result (`GemValues.whole`). Subtracting f there made a set past the potion (Slow Falling and Dolphin's Grace at 1.8) fall and swim at the potion's weaker speed once the potion was drunk. Test: `GemVsPotionGameTest.aGemStrongerThanThePotionKeepsWinningWithItOn`.
- **Gem effects on a target (from hits) and vanilla effects:** `LivingEntity.addEffect` checks the other kind first. If the one already there is at least as strong, the new one is refused; otherwise the weaker one is removed.
- A beneficial hit's potency never exceeds that effect's worn cap.
- Tested (`GemVsPotionGameTest`): a stronger potion running out (the gem takes over the same tick), a weaker potion (its timer runs, the total is the gem's), clearing every effect as milk does, beacon and conduit ambient effects, golden and enchanted apple Absorption, totem Fire Resistance, a tipped arrow (splash potions and clouds end in the same `addEffect` call), save and reload, gear taken off mid-potion (death is simulated as gear off plus clearing effects), and no gem modifier left behind.

## Gem effects look like vanilla's (owner: vanilla mechanics, never hand-drawn visuals; B17)

- Where vanilla decides a visual from "does the player have effect X", that one check also counts a gem of X (worn, from the client's own totals, or a gem effect from a hit; `client/GemLooks`):
  - the heart style (`Hud.HeartType.forPlayer`: poisoned and withered hearts);
  - Regeneration's heart wave and Hunger's green food bar (`Hud.extractPlayerHealth`, `Hud.extractFood`).
  - Vanilla draws them with its own textures.
- Elsewhere the gem already is the vanilla mechanic:
  - Absorption and Health Boost are the real attributes (vanilla's golden and extra hearts).
  - Effect particles and colors come from the gem effects carrying the vanilla effect's color and category; their icons are vanilla's sprites (`HudMixin`).
  - Glowing, Invisibility, Fire Resistance and Water Breathing (perfect sets) and the on/off hit effects are the real vanilla instance.
- A scaled hit stays a gem copy: its potency is in 1 % steps and rarely equals a vanilla amplifier.

## Perfect Invisibility hides the armor (owner)

The perfect set's wearer is fully invisible, armor included. Done by editing the worn items the vanilla way (the owner's choice over a render hook, to keep vanilla mechanics):

- While the set is complete on a living wearer (`HiddenArmor.active`: Invisibility's worn total at `full_at`), each worn piece's `minecraft:equippable` points at the mod's empty equipment asset `bubbas_infused_gems:empty`. Every other equippable field is kept, and the real asset id is kept in the item component `bubbas_infused_gems:hidden_asset`, the item it was hidden on in `bubbas_infused_gems:hidden_item`.
- `assets/bubbas_infused_gems/equipment/empty.json`: 26.3's codec needs a non-empty layer map, so it has a single pig-saddle layer, a layer type humanoid armor never draws.
- The armor, trim and elytra layers all draw nothing for it, on every client, from the item data alone. Held items still show (vanilla). The wearer's own inventory preview shows the armor hidden too (same item data).
- **Restored the moment the set stops hiding it:**
  - `WornEffects.refresh` (every armor change, including a gem removed or a piece off) restores all worn pieces.
  - A marked stack restores itself on its tick unless it is still worn by an entity with the set active (`ItemStack.inventoryTick`: inventory, hotbar, a piece taken off, a piece picked up from a chest).
  - On the ground, on its first tick (`ItemEntity.tick`; death drops).
  - Crafting, smithing, anvil and grindstone outputs are cleaned (`ResultContainer.setItem`). A result that is a different item (a smithing upgrade carries the input's components over: hidden diamond into netherite) gets its own item's equippable back, not the hidden asset. Test: `BalanceReviewGameTest.hiddenArmorUpgradedKeepsItsNewLook`.
- Tests: `TopEndGameTest` (set completes: all four hidden, other equippable fields kept; one piece off: all restore, and the removed piece restores in the inventory; back on: hidden again; a marked piece from a chest after pickup, on the ground and in an output container; a mob's guaranteed drops on death all visible). Client part `invisible` (a perfect-set zombie shows only its sword; a near-perfect set under a vanilla Invisibility potion shows its armor).
