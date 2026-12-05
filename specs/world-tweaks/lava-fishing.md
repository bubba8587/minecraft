<!-- dte:C8,B17 -->
# Lava fishing (spec)

**Status: built** (owner asked for it, 2026-12-04). A fishing rod with the right enchantment works in lava and Soulfire Lava as it does in water, and each lava has its own fish. Code: `fishing/LavaFishing` (tables, particles), `fishing/LavaFish` (the fish) and `mixin/FishingHookLavaMixin`. Player page: `player-docs/Projects/Bubba's World Tweaks/Lava Fishing.md`.

## The rod needs an enchantment (owner, 2026-12-04: "We need an enchant, if not two. Soulguard works for soulfire lava fishing")

| Lava | The rod needs | How you get it |
|---|---|---|
| Lava | **Fire Fishing** (`bubbas_world_tweaks:fire_fishing`) | Treasure only, found in the Nether as vanilla's Soul Speed is: piglin bartering and bastion and fortress chests (owner, 2026-12-04: "make fire fishing a treasure only. we do want to lock it behind progression") |
| Soulfire Lava, with Reworked Mobs | **Soulguard** | A treasure book put on the rod at an anvil, or a Soulguard fishing rod found whole (Nether chests, 4 % each; `specs/soulfire.md`) |
| Soulfire Lava, without Reworked Mobs | Fire Fishing | (Soulguard doesn't exist without it) |

- Each lava wants its own: Fire Fishing alone can't fish Soulfire Lava, and Soulguard alone can't fish lava. One rod can carry both.
- **Fire Fishing** copies Lure's data (weight 2, enchanting cost 15 to 65, anvil cost 4, mainhand, `#minecraft:enchantable/fishing`), one level, and is in `#minecraft:treasure` only, so never from the table, villagers or random loot (it was a table enchantment at first, and the owner moved it behind Nether progression). Where it's found (`fishing/LavaFishingLoot`, `WorldTweaksTuning.FIRE_FISHING_*`, `NETHER_CHESTS`):

| Source | Fire Fishing | Vanilla's Soul Speed, for comparison |
|---|---|---|
| Piglin bartering, per gold ingot | Book 5 and rod 8 of 482 weight: 2.7 %, about 1 in 37 ingots | Book 5 and iron boots 8 of 469 |
| Bastion chests (all four), Nether fortress chests and Reworked Mobs' Nether outpost room | A book in 8 % (`FIRE_FISHING_BOOK_CHANCE`) | Bastion chests only |
| Lava fishing treasure | In the fire book's options (a spare for a second rod) | |
- **Soulguard on a rod:** Reworked Mobs' `supported_items` is now `#bubbas_reworked_mobs:enchantable/soulguard` (armour and the fishing rod), with armour still its `primary_items`. It stays treasure, so it's anvil-only on a rod as on armour. Its protection only counts in armour slots, so holding the rod doesn't protect you.
- **A rod without it:** the line burns up as it touches the lava, with a fizz and a puff of smoke, and the hook is gone. Vanilla's hook just sinks in lava and never bites.
- Which rod: the owner's main hand rod, else the off hand's, as vanilla's own "still holding a rod" check (`LavaFishing.canFish`, `needs`).

## What the player sees

- **The bobber floats on lava.** Any lava counts, of either kind and in any dimension. Vanilla's hook checks `#minecraft:water` in three places: the buoyancy, the gravity, and the open-water test. Each of those checks now accepts `#minecraft:lava` too, so the bob, the dip and the "open water" rule are all vanilla's own. Before this change, a hook in lava sank to the bottom and never bit.
- **The bobber doesn't burn.** Vanilla sets a hook in lava on fire, which hides the bobber behind flames, so the fire is cleared each tick while the hook is in lava. The hook takes no damage in lava either way.
- **Lava's own particles and sound**, swapped in for vanilla's water ones while the hook is in lava:

| Vanilla, in water | In lava | In Soulfire Lava |
|---|---|---|
| Fishing wake (the trail of a fish coming in, and the bite) | Flame | Soul fire flame |
| Bubble (on the trail, and the bite) | Lava ember | Soul |
| Splash (the teases while waiting) | Lava ember | Lava ember |
| Bobber splash sound on the bite | Lava pop, twice as loud | Lava pop, twice as loud |

- **The catch clears the lava.** Caught items start at the top of the surface block instead of inside the lava, with `LAVA_CATCH_LIFT` (0.1) more upward speed than vanilla's throw. Without the start height, every non-fireproof catch burned in its first tick. Vanilla's throw lands short of a player standing closer than about 6 blocks, which is harmless in water, where the catch floats ashore. With the lift, a catch reaches the player from 3 to 24 blocks away, arriving 0.5 to 2.9 blocks above their feet (vanilla: 0.4 below to 1.9 above).

## Timing (vanilla's, unchanged)

The wait uses vanilla's numbers: 100 to 600 ticks to lure, then 20 to 80 for the fish to come in, with Lure taking 100 ticks off per level. Rain doesn't speed up lava fishing in the Nether, since it never rains there. Without open sky, there is a 1 in 2 chance each tick that the wait stands still, which halves the speed. Under the Nether roof that is always the case.

| Average wait for one catch | No Lure | Lure III |
|---|---|---|
| Open sky (vanilla water; Overworld lava lakes) | 20 s | 7 s |
| No sky (vanilla water in a cave; every Nether lava sea) | 40 s | 14 s |

## Lava fish (owner, 2026-12-04)

Owner: "recolored and renamed vanilla fish as the actual catches. they should be uncookable." Each lava has its own three fish, one each for vanilla's cod, salmon and pufferfish, at vanilla's own catch weights. There is no tropical fish twin (owner, 2026-12-04: "ditch the tropical fish"). They are already cooked by the lava, so they feed like their cooked vanilla twins and no furnace, smoker or campfire takes them (they have no recipe). They are fireproof (`fireResistant`, like netherite), so a dropped fish never burns.

| Vanilla fish (weight) | Lava fish | Soulfire Lava fish | Food |
|---|---|---|---|
| Cod (60) | Magma Cod | **Bonefish** | Magma Cod as cooked cod: 5 hunger, 6 saturation. Bonefish crafts into 3 bone meal, like a bone. It can be eaten at any time for 0 hunger and 0 saturation and hurts `BONEFISH_EAT_DAMAGE` 2 (one heart, past armour, its own damage type `bubbas_world_tweaks:bonefish`: "choked on a Bonefish"; a cactus prick is 1) through `BoneChokeConsumeEffect`, which earns the hidden advancement You Can't Eat That |
| Salmon (25) | Ember Salmon | Soul Salmon | As cooked salmon: 6 hunger, 9.6 saturation. Soul Salmon also drops 3 to 7 experience when eaten (`SOUL_SALMON_XP_MIN`/`MAX`; a fishing catch gives 1 to 6, a Bottle o' Enchanting 3 to 11) |
| Pufferfish (13) | Blaze Puffer | Ghost Puffer | 1 hunger like a pufferfish, no Poison. Blaze Puffer keeps Hunger III and Nausea for 15 s, sets you on fire for `PUFFER_BURN_SECONDS` (8 s) and brews Fire Resistance. Ghost Puffer has no Hunger or Nausea: it starts 3 s of Phasing with Reworked Mobs, which already burns you with Soulfire while it lasts |

- **Soulfire Lava catches give double experience** (owner, 2026-12-04: "you can buff xp"): vanilla's 1 to 6 for any catch comes out `SOULFIRE_LAVA_CATCH_XP_MULTIPLIER` (2) times, as extra orbs of the same size (`FishingHookLavaMixin`, on the orb `retrieve` adds). Per catch, on average: lava 3.5; Soulfire Lava 7, plus 1.1 from Soul Salmon (when eaten) and 0.2 to 0.4 from treasure bottles, about 8.5, so 2.4 times lava's. Under the Nether roof with no Lure that's about 750 experience an hour (level 30 from nothing is 1,395).
- **Soul Salmon gives experience** (owner, 2026-12-04: "soul salmon XP"). Souls are experience in vanilla too: a sculk catalyst turns a death's experience into soul particles. The consume effect `bubbas_world_tweaks:experience` (`ExperienceConsumeEffect`) drops the orbs at the eater. Not Fire Resistance (owner: "fire resistance shouldn't come from soul").
- **Nether food:** the lava fish are already cooked, so they feed you in the Nether with no fuel. Vanilla's only Nether food is hoglin meat (raw unless killed with fire) and mushroom stew (needs bowls). Per catch, lava fishing averages 4.0 hunger (Magma Cod and Ember Salmon) and Soulfire Lava 1.4 (Soul Salmon; Bonefish isn't food).
- **Puffers have a use, like the pufferfish** (owner, 2026-12-04). **Blaze Puffer brews Fire Resistance** from an awkward potion, as magma cream does (and the pufferfish brews Water Breathing): `recipe/brewing/{potion,splash_potion,lingering_potion}_awkward_blaze_puffer.json`, copies of vanilla's magma cream recipes (26.3 brewing is data-driven). **Ghost Puffer starts Phasing** ("a small duration of Phasing + soul fire, like the Soul Eye, just shorter, still hurts you"): Reworked Mobs' own Phasing for `GHOST_PUFFER_PHASING_TICKS` (60, 3 s; the Eye of the Soul gives 10 s), through the consume effect `bubbas_world_tweaks:phasing` (`PhasingConsumeEffect`, `SoulfireHook.startPhasing`). Phasing burns with Soulfire as the Eye's does, and that is the Ghost Puffer's only drawback (no Hunger or Nausea, no separate fire). Ending inside a block suffocates you. A puffer can only be eaten when hungry, so there's no cooldown. Without Reworked Mobs there's no Phasing, so a Ghost Puffer only feeds 1 hunger.
- **Blaze Puffer burns (owner, 2026-12-04: "inflict fire / soulfire for eating them vs poison").** Eating one is stepping into fire (owner, 2026-12-04: "like you'd stepped in the fire"): vanilla's in-fire hit, `PUFFER_FIRE_HIT` 1 as a fire block's, then burning for a fire block's 8 s (`BaseFireBlock.fireIgnite`). A custom consume effect, `bubbas_world_tweaks:ignite` (`IgniteConsumeEffect`), sits beside vanilla's own status effect list in the food's consumable. Fireproof eaters skip it.

| Eating one, no armour | Damage | Can it kill? | Counter |
|---|---|---|---|
| Vanilla pufferfish (Poison II 60 s) | up to 19.5 (stops at half a heart) | No | Milk |
| Blaze Puffer (1 hit, then fire 8 s) | ~9 (4.5 hearts) | Yes | Water, Fire Resistance, milk doesn't help |
| Ghost Puffer (3 s of Phasing's Soulfire, with Reworked Mobs) | ~4.5 (2 hearts) to the living, plus suffocation if it ends inside a block | Yes | Soulguard; water doesn't put Phasing's fire out |
| Ghost Puffer without Reworked Mobs | none | No | |

- **Lava fish in Nether chests** (owner, 2026-12-04: "regular lava fish into nether chests as somewhat common loot, with soul fish/bonefish as rarer ones"): the same Nether chests as Fire Fishing books (`NETHER_CHESTS`) get a fish pool at `CHEST_FISH_CHANCE` (40 %), one stack of:

| Fish | Weight (`CHEST_*_WEIGHT`) | Stack | Chance per chest |
|---|---|---|---|
| Magma Cod | 10 | 1-4 | 18 % |
| Ember Salmon | 6 | 1-3 | 11 % |
| Blaze Puffer | 2 | 1-2 | 3.6 % |
| Bonefish | 2 | 1-2 | 3.6 % |
| Soul Salmon | 1 | 1-2 | 1.8 % |
| Ghost Puffer | 1 | 1 | 1.8 % |
| Any lava fish / any soul fish | | | 33 % / 7 % |

  For comparison, a vanilla bastion "other" chest has cooked porkchop about one time in four, and fortress chests hold no food at all.
- **Tag `#bubbas_world_tweaks:lava_fishes`:** all six. A lava fish caught counts toward the "Fish Caught" stat, as vanilla's `#minecraft:fishes` do. They aren't in `#minecraft:fishes` itself, because dolphins chase and nautiluses eat what's in that tag.
- **Art:** 16x recoloured from vanilla's fish, 32x from Faithful 32x's (`tools-local/make_lava_fish_textures.py`). Each source colour region maps by brightness onto its own ramp: magma for lava bodies and soul fire for Soulfire Lava bodies, with basalt crust for salmon heads, and puffer fins and bellies bright. **Eyes are nearly white, in a dark socket** (owner, 2026-12-04: white-ish eyes, but pure white "doesn't seem right"): cream (#fff0c8) on lava fish and ice white (#d8fcfd) on Soulfire Lava fish, ringed by the body's darkest crust shade. They replace the source's black eye on cod and salmon and the pupils on the puffers (not the mouth, which is the lowest of the darkest pixels). Tried and dropped: pure white with no rim and a pale tint with no rim (both read as a stray highlight on bright bodies), and a cloudy grey (reads as a dot). Bonefish keeps its soul-cyan eye. Bonefish is drawn. The 16x uses vanilla's cod silhouette: a skull, the spine, every third rib, the tail rays and a soul-cyan eye. The 32x is drawn at 32x from rounded bone parts (skull with an eye socket and mouth, spine, four pairs of curved ribs, a four-ray tail), lit from the upper left like Faithful 32x's bone. The first 32x was the 16x method run at 32, and it came out flat and stick-like (owner, 2026-12-04: "not great").

## Loot (`data/bubbas_world_tweaks/loot_table/gameplay/fishing/`)

Both tables copy vanilla's `gameplay/fishing` shape. Junk has weight 10 and quality -2. Treasure has weight 5 and quality +2, and only rolls in open lava (vanilla's `in_open_water`). The fish have weight 85 and quality -1, so Luck of the Sea shifts the odds exactly as in water: with Luck of the Sea III, treasure is 11.3 % instead of 5 %. Weights are listed within each part.

| Part | Lava (`lava/*`) | Soulfire Lava (`soulfire_lava/*`) |
|---|---|---|
| Fish, 85 % | Magma Cod 60, Ember Salmon 25, Blaze Puffer 13 | Bonefish 60, Soul Salmon 25, Ghost Puffer 13 |
| Junk, 10 % | Charcoal 15, Coal 10, Netherrack 10, Basalt 10, Iron Nugget x1-3 10, Gold Nugget x1-3 10, Magma Cream 10, Blaze Powder 5; with Extra Recipes, Quartz Shard x1-3 10 | Bone 20, Bone Meal x1-3 15, Charcoal 10, Basalt 10; with Extra Recipes, Quartz Shard x1-3 10; with Reworked Mobs, Soul Blaze Powder 5 |
| Treasure, 5 % (open lava only) | Ghast Tear, Blaze Rod, Gold Ingot, Gilded Blackstone, a fire book (Fire Protection, Flame, Fire Aspect or Fire Fishing, random level), a Flame bow, an enchanted fishing rod, 1 each; with Reworked Mining, a piece of quartz gear 2; with Infused Gems, an 8 % extra roll for a Fire Resistance or Strength gem | Ghast Tear 2, Gold Ingot 1, Bottle o' Enchanting x2-4 2, an enchanted fishing rod 1; with Reworked Mobs, a Soul Blaze Rod, a Soulguard fishing rod, and a Soulguard, Soulflame and Soulfire Aspect book, 1 each; with Reworked Mining, a piece of quartz gear 2 |

- **Each lava has its own job** (owner, 2026-12-04: "soulfire lava should be bones XP and rare soul treasures, lava fishing feeds you and fire treasures"). Lava: cooked fish, fire treasure. Soulfire Lava: Bonefish and bones, experience (Soul Salmon, Bottles o' Enchanting; each bottle is 3 to 11 experience) and the soul treasure.
- **Soul things in one, fire things in the other; the rest in both** (owner, 2026-12-04: "soulfire should only have soul blaze powder (keep them separate for the most part)", meaning soul items in Soulfire Lava and fire items in lava). Fire only in lava: Blaze Powder, Blaze Rod, Magma Cream, the fire book, Coal. Soul only in Soulfire Lava: Bone, Bone Meal, Soul Blaze Powder, Bottles o' Enchanting, the soul books. In both: Charcoal, Basalt, Quartz Shards, Gold, Ghast Tears (twice as common in Soulfire Lava). Quartz comes only as shards ("junk can include quartz *shards*"; 4 make a Nether Quartz), added to both junk tables by Extra Recipes (`ModItems.initialize`, Fabric loot table modify), so without it there's no quartz. Soul Blaze Powder is added by Reworked Mobs (`Soulfire.initialize`, `SoulfireTuning.SOUL_LAVA_JUNK`), at blaze powder's weight in lava junk.
- **Enchanted gear** (owner, 2026-12-04: "add some enchanted gear, quartz gear especially"), made as vanilla's fishing treasure bow and rod are: 0 to 25 % worn, enchanted as at a level 30 table (`enchant_with_levels` 30, `#on_random_loot`). The bow is fire treasure, so lava only, and always has Flame on top. The rod is neutral, so both. **Quartz gear** is Reworked Mining's (any of its 5 tools and 4 armour pieces, equally likely), neutral, so both, at weight 2: Reworked Mining adds it as an inline nested table (`MiningLoot`, `MiningTuning.LAVA_FISHING_TREASURE`, `LAVA_FISHING_QUARTZ_GEAR_WEIGHT`).
- **"Much more concentrated" Soulfire Lava** (owner, 2026-12-03, on Soulfire Lava): its treasure holds twice the Ghast Tears, and it is the only fishing source of Reworked Mobs' soul enchantments. Reworked Mobs adds the Soul Blaze Rod (owner, 2026-12-04: "put soul rods in the treasure") and the three books as extra entries in the table's one pool (`Soulfire.initialize`, `SoulfireTuning.SOUL_LAVA_TREASURE`), so each is 1/11 of Soulfire Lava treasure (1/13 with Reworked Mining's quartz gear too):

| One soul book (any of the three), with Reworked Mobs (with Mining too) | No luck | Luck of the Sea III |
|---|---|---|
| Per catch in open Soulfire Lava | 1 in 73 (1 in 87) | 1 in 32 (1 in 38) |
| Time, under the Nether roof, no Lure / Lure III | ~50 / ~18 min (~59 / ~21) | ~22 / ~8 min (~26 / ~9) |
| For comparison: each Nether book chest | 4 % per book, 11.5 % for any of the three | |

- **Nothing a generator or a structure already owns:** no soul sand or soul soil (the blue-ice generator makes those, `generators.md`), no netherite scrap (it stays non-renewable as in vanilla). Soul Blaze Rods were left out at first, as the Soulfire Blaze's drop, until the owner asked for them: a Soulfire Blaze drops 0-1 a kill, so fishing is the slow way.
- Without Reworked Mobs, the book entries are simply absent, and the tables only name vanilla items and our fish.

## Open lava in the wild

Vanilla's open-water rule needs a 5x5 area two blocks deep around the hook, with air above. Nether lava seas and most Overworld lava lakes pass it easily. Soulfire Lava pools (`SoulfireLavaPoolFeature`, radius 2 to 4) were mostly too shallow, so a radius 4 pool, a third of them, now has a 5x5 core two blocks deep. Smaller pools still give the catch and the junk, just never treasure.

## Not vanilla, and why

- The hook's lava handling wraps vanilla's own checks (`FluidState.is`, the splash block test, `sendParticles`, `playSound`, the loot table lookup, `addFreshEntity`) and changes none of its rules. Vanilla has no lava fishing to reuse.

## Tests

- **Core** `BubbasWorldTweaksCoreGameTest.hookFloatsAndCatchesInLava`: a real hook from a mock player's Fire Fishing rod in a walled 7x7, 2-deep lava pool, with the player on the rim. The hook floats in the surface block (a bite dips it), counts as open lava, and bites. The catch is all from the lava tables, and 2 s later none of it has burned or landed back in the lava. Taking out the start height or the lift fails it.
- **Milestone** `LavaFishingGameTest`:
  - the same in Soulfire Lava, against its own table, with the rod it needs (Soulguard with `-PwithMobs`);
  - `lineBurnsWithoutTheRightEnchantment`: a bare rod's hook is gone in lava within 2 s; with `-PwithMobs`, so is a Fire Fishing rod's in Soulfire Lava;
  - `lavaEnchantmentsFitRods`: Fire Fishing goes on a rod, is treasure only, and comes out of piglin bartering (book and rod) and fortress chests (book); Soulguard goes on a rod, not as a primary item;
  - `lavaFishAreCookedFireproofAndUncookable`: all six are fireproof and in `#lava_fishes`, no smelting, smoking or campfire recipe takes them, cod and salmon feed 5 and 6, puffers carry the ignite effect (soul on the Ghost Puffer), Hunger and Nausea but no Poison, and eating one sets a player burning, and Bonefish isn't food;
  - with `-PwithMobs`, 400 treasure rolls contain all three soul books, a Soul Blaze Rod and a Soulguard fishing rod;
  - `lavaFishInNetherChests`: of 1,000 fortress chests, lava fish in over 200, soul fish in over 20 and under a third as many;
  - `blazePufferBrewsFireResistance`; the puffer checks: a Blaze Puffer burns, a Ghost Puffer has no ignite of its own and starts Phasing with `-PwithMobs`;
  - `lavaTreasureHasEnchantedGear`: a Flame bow and an enchanted rod in lava, an enchanted rod and never the bow in Soulfire Lava;
  - `moddedLavaFishingLoot`: with `-PwithMining`, enchanted quartz gear in both treasures; with `-PwithRecipes`, quartz shards in both junks; neither without;
  - the catch tests count the experience orbs: 1 in lava, 2 in Soulfire Lava;
  - `soulSalmonGivesExperience`: eating one drops 3 to 7 experience;
  - `soulBlazePowderInSoulfireLavaJunk` (with `-PwithMobs`): Soul Blaze Powder in Soulfire Lava junk and not lava's, blaze powder the other way round;
  - every catch test also accepts the modded junk (quartz shard, soul blaze powder) when its mod is loaded.
- **Client part `lavafishing`** (`LavaFishingClientGameTest`): lava-fishing-bob, -lure and -bite, the same three as soul-lava-fishing, and lava-fish-icons at 16x and 32x (the six fish beside a vanilla cod).
- `-PwithMining` and `-PwithRecipes` put Reworked Mining and Extra Recipes on World Tweaks' test runtime, as `-PwithMobs` does Reworked Mobs (`mods/bubbas_world_tweaks/build.gradle`). The full run: `-PwithMobs -PwithMining -PwithRecipes`.
- Game test areas are boxed in barrier walls, so a test player has to stand inside the area. One standing outside made every catch bounce back into the pool.
- Written objective: a radius 4 natural Soulfire Lava pool counts as open lava at its center.
