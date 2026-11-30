<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: milestone test objectives

Part of the [Bubba's Infused Gems spec](README.md).

Test-lite policy (`specs/quality.md`, Test suites): `InfusedGemsCoreGameTest` runs on every build and push; the rest is the milestone suite (release tags, manual CI dispatch, `-PmilestoneTests`). What each class proves:

- Core (`InfusedGemsCoreGameTest`, 8): balance.json loads and the Java math matches the model's check numbers; a potion and a base gem brew an Infused Gem; the enchanting table finishes a gem; the smithing table sockets up to the limit (armor and one weapon); worn effects match the JSON; melee weapon gems hit the target; `/gems` lists combined effects; every listed loot table keeps its loot and gems turn up.
- `BalanceGameTest` (milestone part): the model's example builds (best build included) come out the same from real items.
- `BrewingGameTest` (milestone part): every brewable source and variant brews, suspicious stews brew by their effect, nothing raises an Infused Gem's form, a real brewing stand accepts and brews.
- `GemNameGameTest` (milestone): gems made at every effect, variant and tier read back the Infusion and Enchant levels they were made with, and an inverted gem's Enchant drops one.
- `EnchantingGameTest` (milestone part): the form and the bookshelves cap the tiers (item-sourced gems reach tier 3), fixed seeds follow the model and its rarity weights (common effects about 4 to 1 over rare ones), rolls keep their kind and never the direct opposite.
- `SocketingGameTest` (milestone part): every weapon kind takes two gems, tools and elytras none; the grindstone returns all gems; broken armor drops its gems.
- `GemEffectsGameTest` (milestone part): bows tip arrows while pickup stays plain; gem Poison never kills but Wither can.
- `GemsCommandGameTest` (milestone part): `/gems kit` gives a perfect set.
- `GemsEverywhereGameTest`: every gem does something worn and on hit through real paths (player swings, mob hits, thrown tridents, arrows across a save), the perfect Fire Resistance and Water Breathing sets keep the real effect on, undead inversion, the Absorption refill wait shows as an item cooldown, Levitation lifts, mobility sets beat the potion, Invisibility's threshold and full set, Turtle Master's parts and the turtle helmet, the weakest gems still act, Saturation and Hunger, Conduit Power only in water. (Ender and Breeze have their own tests below.)
- `GemVsPotionGameTest`: a gem and a vanilla effect of the same kind: the stronger applies (potion running out, weaker potion, beacons and conduits, golden apples and totems, a tipped arrow, clearing effects, reload), no modifier left behind.
- `BeyondPotionsGameTest`: Wind Burst goes past the mace cap, Weaving webs only into air, Oozing kills split off owned neutral slimes up to the cap (only slimes near the owner count, and they are never saved), Silence keeps a sculk sensor quiet.
- `GemInversionGameTest`: a brewing stand inverts and reverts gems; a drawback-only gem inverts to a weak main.
- `BalanceReviewGameTest`: each bug found in the balance review stays fixed (falls, Harming cooldown, hit stacking, the Absorption equip-fill throttle and refill share, Hero floor, Ender and harmless projectiles, weak and mid Saturation stops and fast regeneration).
- `LootGameTest` (milestone part): level tables make weak rare gems, found-only gems have sources, spawn gear and raid rates, mobs in gemmed armor get its effects, dropped mob armor keeps its gems. Objective, no test yet: a vindicator placed by a structure template during chunk generation (woodland mansion) gets gem gear without touching the level's random (crashed the game, 2026-11-25).
- `BreezeMeasureGameTest`: the perfect Breeze set deflects every dispenser and skeleton arrow (30 of each).
- `TopEndGameTest`: perfect Ender always blinks, perfect Invisibility hides armor and every exit restores it, hidden armor drops visible. (The caps and the 88 % netherite Base Power V build are checked by `tools/gem-balance.py`.)
- Client (`GemsClientGameTest` parts via `ClientTests`; screenshots): the gems in the inventory, colors, enchanting, smithing, worn and hit views, gemmed mobs, invisible perfect sets (and the wearer's own inventory), gem effects looking like vanilla (`looks`: poisoned hearts, green food bar).
- `StrengthAnswersGameTest`: a perfect Levitation hit lifts a pig 2-4.5 blocks in 2 s, a perfect Ender weapon blinks about 40 % of targets, worn Breeze lets wind charges through and a Breeze hit veers shots x12, a perfect Weaving hit drops 2-3 webs.
- Client part `dials`: a perfect Levitation hit lifting a pig, a perfect Weaving hit's webs around a pig.
- `GemBeaconGameTest` (passes trivially without Reworked Beacons; real with `-PwithBeacons -PmilestoneTests`): a perfect Speed gem pulsed from a 4-layer sky beacon gives a pig and a player in range 0.5 x Speed's worn cap and makes the pig faster; a 1-layer pyramid caps it to Base Power I (x 0.40); the payload switches the standalone payments off.
- Objectives without code yet:
  - Ender hits: a piglin (brain-driven) blinked by an Ender hit has no attack-target memory for 20 ticks with an enemy in reach, then attacks again; a zombie targeting a player and blinked has no target for 20 ticks, even with the player in reach, then targets again; a blinked player keeps control.
  - Beacons: with both mods installed an amethyst shard no longer fits the beacon slot; leaving the area ends the effect after the effect time; a beacon and armor of the same effect give the stronger, not the sum; a harmful gem beacon hurts its builder; the beacon screen shows the gem's tooltip lines and the cap line.
  - Breeze hits: a Breeze-hit witch's potions and a Breeze-hit shulker's bullets miss a still target more often than unaffected ones; a Breeze-hit skeleton's arrows mostly miss a target 10 blocks away; a Breeze-hit blaze's fireballs spread.
  - A Nausea hit on a player lasts 4 / 6 / 10 s by build; a weak worn Wind Burst landing bounces at least 0.25.
  - (Confident changes, test-lite) `/gems kit <effect> <material> <power>` gives tier 3 gems at that Base Power's factor and names it; a boxed-in perfect Ender wearer (no safe spot in 16 tries) is hit; `/gems` and tooltip lines carry no "of max" or "drawback" words; gem Wither shows withered hearts and gem Regeneration the heart wave, like Poison and Hunger in the `looks` part.

## Tests

Server: 75 `@GameTest` methods; classes and what they prove are listed above. The tuning values themselves are checked by `tools/gem-balance.py --check`, so tests compare the Java against the model's exported numbers instead of pinning them.

- `GemsEverywhereGameTest`: every gem worn (with its worn description) and on hit through real paths, both at the cap and as the weakest legal gem, which still does something; a player's own sword swing poisons and the poison ticks; the weakest Poison and Wither tick past the cooldown and the weakest Regeneration heals a heart; thrown trident; arrow gems survive a save; undead in armor and as targets; Invisibility's threshold and full set; Turtle Master's two parts; the turtle helmet takes no gems; Conduit Power only in water.
- `BreezeMeasureGameTest`: a survival player in the perfect `/gems kit breeze` netherite set is shot by 30 real dispenser arrows and 30 skeleton arrows through vanilla's arrow tick; every one that reaches the wearer is deflected.
- `LootGameTest`:
  - core: every place is hooked into its table, and 8 fixed-seed rolls each keep vanilla loot, with gems turning up;
  - milestone: every listed vanilla table rolled 400 times with fixed seeds (gems at about the model's chance, vanilla loot still there); each level table's Base Power, tier, gear and effect pool, never a perfect craftable gem; every found-only gem from its places, and Mining Fatigue only from player-killed elder guardians; spawn gear rates through the real spawn-equipment method (zombie and piglin armor; skeleton bows, drowned tridents, piglin and vindicator weapons); a raid vindicator's axe at the hard-area 7 % (a test can't register a structure start, so the structure row is checked through the generated data); the trial chamber equipment tables (armor and weapons); gemmed weapons in each level, mostly harmful; ominous perfect gems always tier 3 at full strength, about 1 in 20 clean; a zombie in gemmed armor gets Speed and Glowing, a piglin regenerates and an undead skeleton doesn't; dropped mob armor keeps its gems.

Client: `GemsClientGameTest` parts `beyond`, `colors`, `dials`, `enchanting`, `hits`, `inventory`, `invisible`, `jump`, `levitation`, `looks`, `mobs` (a zombie in gemmed iron armor glowing, two angles; a hard-place loot tooltip), `screen`, `smithing`, `weaving`, `worn` (`-PclientTests=`).
