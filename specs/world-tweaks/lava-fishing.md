<!-- dte:C8,B17 -->
# Lava fishing (spec)

**Status: built** (owner asked for it, 2026-12-04). A fishing rod with the right enchantment works in lava and Soulfire Lava as it does in water, and each lava has its own fish. Code: `fishing/LavaFishing` (tables, particles), `fishing/LavaFish` (the fish) and `mixin/FishingHookLavaMixin`. Player page: `player-docs/Projects/Bubba's World Tweaks/Lava Fishing.md`.

## The rod needs an enchantment (owner, 2026-12-04: "We need an enchant, if not two. Soulguard works for soulfire lava fishing")

| Lava | The rod needs | How you get it |
|---|---|---|
| Lava | **Fire Fishing** (`bubbas_world_tweaks:fire_fishing`) | The enchanting table (owner: "it can be a table enchant"), villagers and random loot books, like Lure |
| Soulfire Lava, with Reworked Mobs | **Soulguard** | A treasure book (Nether chests, 4 % each; `specs/soulfire.md`) put on the rod at an anvil |
| Soulfire Lava, without Reworked Mobs | Fire Fishing | (Soulguard doesn't exist without it) |

- Each lava wants its own: Fire Fishing alone can't fish Soulfire Lava, and Soulguard alone can't fish lava. One rod can carry both.
- **Fire Fishing** copies Lure's data: weight 2, enchanting cost 15 to 65, anvil cost 4, mainhand, `#minecraft:enchantable/fishing`, in `#minecraft:non_treasure` (so the table, villagers and random loot). One level. At a level 30 table, the rod enchantments are Lure 2, Luck of the Sea 2, Unbreaking 5 and Fire Fishing 2, so Fire Fishing is the first pick about 2 in 11 times (Lure was 2 in 9, now also 2 in 11), with extra picks on top.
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
| Cod (60) | Magma Cod | **Bonefish** | Magma Cod as cooked cod: 5 hunger, 6 saturation. Bonefish isn't food: it crafts into 3 bone meal, like a bone |
| Salmon (25) | Ember Salmon | Soul Salmon | As cooked salmon: 6 hunger, 9.6 saturation. Soul Salmon also drops 3 to 7 experience when eaten (`SOUL_SALMON_XP_MIN`/`MAX`; a fishing catch gives 1 to 6, a Bottle o' Enchanting 3 to 11) |
| Pufferfish (13) | Blaze Puffer | Ghost Puffer | 1 hunger like a pufferfish, with its Hunger III and Nausea for 15 s, but **burns instead of poisoning**: Blaze Puffer sets you on fire, Ghost Puffer sets you on Soulfire, for `PUFFER_BURN_SECONDS` (8 s) |

- **Soul Salmon gives experience** (owner, 2026-12-04: "soul salmon XP"). Souls are experience in vanilla too: a sculk catalyst turns a death's experience into soul particles. The consume effect `bubbas_world_tweaks:experience` (`ExperienceConsumeEffect`) drops the orbs at the eater. Not Fire Resistance (owner: "fire resistance shouldn't come from soul").
- **Nether food:** the lava fish are already cooked, so they feed you in the Nether with no fuel. Vanilla's only Nether food is hoglin meat (raw unless killed with fire) and mushroom stew (needs bowls). Per catch, lava fishing averages 4.0 hunger (Magma Cod and Ember Salmon) and Soulfire Lava 1.4 (Soul Salmon; Bonefish isn't food).
- **Puffers burn (owner, 2026-12-04: "inflict fire / soulfire for eating them vs poison").** Eating one is stepping into its fire (owner, 2026-12-04: "like you'd stepped in the fire"): vanilla's in-fire hit, `PUFFER_FIRE_HIT` 1 for a fire block and `PUFFER_SOUL_FIRE_HIT` 2 for a soul fire block, then burning for a fire block's 8 s (`BaseFireBlock.fireIgnite`). A custom consume effect, `bubbas_world_tweaks:ignite` (`IgniteConsumeEffect`), sits beside vanilla's own status effect list in the food's consumable. Fireproof eaters skip it.

| Eating one, no armour | Damage | Can it kill? | Counter |
|---|---|---|---|
| Vanilla pufferfish (Poison II 60 s) | up to 19.5 (stops at half a heart) | No | Milk |
| Blaze Puffer (1 hit, then fire 8 s) | ~9 (4.5 hearts) | Yes | Water, Fire Resistance, milk doesn't help |
| Ghost Puffer (Soulfire 8 s, with Reworked Mobs) | ~12 (6 hearts) to the living | Yes | Water, Soulguard; Fire Resistance stops the fire part |
| Ghost Puffer without Reworked Mobs | ~10, plain fire | Yes | As Blaze Puffer |

- **Tag `#bubbas_world_tweaks:lava_fishes`:** all six. A lava fish caught counts toward the "Fish Caught" stat, as vanilla's `#minecraft:fishes` do. They aren't in `#minecraft:fishes` itself, because dolphins chase and nautiluses eat what's in that tag.
- **Art:** 16x recoloured from vanilla's fish, 32x from Faithful 32x's (`tools-local/make_lava_fish_textures.py`). Each source colour region maps by brightness onto its own ramp: magma for lava bodies and soul fire for Soulfire Lava bodies, with basalt crust for salmon heads, and puffer fins and bellies bright. **Eyes are nearly white, in a dark socket** (owner, 2026-12-04: white-ish eyes, but pure white "doesn't seem right"): cream (#fff0c8) on lava fish and ice white (#d8fcfd) on Soulfire Lava fish, ringed by the body's darkest crust shade. They replace the source's black eye on cod and salmon and the pupils on the puffers (not the mouth, which is the lowest of the darkest pixels). Tried and dropped: pure white with no rim and a pale tint with no rim (both read as a stray highlight on bright bodies), and a cloudy grey (reads as a dot). Bonefish keeps its soul-cyan eye. Bonefish is drawn. The 16x uses vanilla's cod silhouette: a skull, the spine, every third rib, the tail rays and a soul-cyan eye. The 32x is drawn at 32x from rounded bone parts (skull with an eye socket and mouth, spine, four pairs of curved ribs, a four-ray tail), lit from the upper left like Faithful 32x's bone. The first 32x was the 16x method run at 32, and it came out flat and stick-like (owner, 2026-12-04: "not great").

## Loot (`data/bubbas_world_tweaks/loot_table/gameplay/fishing/`)

Both tables copy vanilla's `gameplay/fishing` shape. Junk has weight 10 and quality -2. Treasure has weight 5 and quality +2, and only rolls in open lava (vanilla's `in_open_water`). The fish have weight 85 and quality -1, so Luck of the Sea shifts the odds exactly as in water: with Luck of the Sea III, treasure is 11.3 % instead of 5 %. Weights are listed within each part.

| Part | Lava (`lava/*`) | Soulfire Lava (`soulfire_lava/*`) |
|---|---|---|
| Fish, 85 % | Magma Cod 60, Ember Salmon 25, Blaze Puffer 13 | Bonefish 60, Soul Salmon 25, Ghost Puffer 13 |
| Junk, 10 % | Charcoal 15, Coal 10, Netherrack 10, Basalt 10, Iron Nugget x1-3 10, Gold Nugget x1-3 10, Magma Cream 10, Blaze Powder 5; with Extra Recipes, Quartz Shard x1-3 10 | Bone 20, Bone Meal x1-3 15, Charcoal 10, Basalt 10; with Extra Recipes, Quartz Shard x1-3 10; with Reworked Mobs, Soul Blaze Powder 5 |
| Treasure, 5 % (open lava only) | Ghast Tear, Blaze Rod, Gold Ingot, Gilded Blackstone, a fire book (Fire Protection, Flame or Fire Aspect, random level), 1 each | Ghast Tear 2, Gold Ingot 1, Bottle o' Enchanting x2-4 2; with Reworked Mobs, a Soul Blaze Rod and a Soulguard, Soulflame and Soulfire Aspect book, 1 each |

- **Each lava has its own job** (owner, 2026-12-04: "soulfire lava should be bones XP and rare soul treasures, lava fishing feeds you and fire treasures"). Lava: cooked fish, fire treasure. Soulfire Lava: Bonefish and bones, experience (Soul Salmon, Bottles o' Enchanting; each bottle is 3 to 11 experience) and the soul treasure.
- **Soul things in one, fire things in the other; the rest in both** (owner, 2026-12-04: "soulfire should only have soul blaze powder (keep them separate for the most part)", meaning soul items in Soulfire Lava and fire items in lava). Fire only in lava: Blaze Powder, Blaze Rod, Magma Cream, the fire book, Coal. Soul only in Soulfire Lava: Bone, Bone Meal, Soul Blaze Powder, Bottles o' Enchanting, the soul books. In both: Charcoal, Basalt, Quartz Shards, Gold, Ghast Tears (twice as common in Soulfire Lava). Quartz comes only as shards ("junk can include quartz *shards*"; 4 make a Nether Quartz), added to both junk tables by Extra Recipes (`ModItems.initialize`, Fabric loot table modify), so without it there's no quartz. Soul Blaze Powder is added by Reworked Mobs (`Soulfire.initialize`, `SoulfireTuning.SOUL_LAVA_JUNK`), at blaze powder's weight in lava junk.
- **"Much more concentrated" Soulfire Lava** (owner, 2026-12-03, on Soulfire Lava): its treasure holds twice the Ghast Tears, and it is the only fishing source of Reworked Mobs' soul enchantments. Reworked Mobs adds the Soul Blaze Rod (owner, 2026-12-04: "put soul rods in the treasure") and the three books as extra entries in the table's one pool (`Soulfire.initialize`, `SoulfireTuning.SOUL_LAVA_TREASURE`), so each is 1/9 of Soulfire Lava treasure:

| One soul book (any of the three) | No luck | Luck of the Sea III |
|---|---|---|
| Per catch in open Soulfire Lava | 1 in 60 (1.7 %) | 1 in 26 (3.8 %) |
| Time, under the Nether roof, no Lure / Lure III | ~41 min / ~15 min | ~18 min / ~6.5 min |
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
  - `lavaEnchantmentsFitRods`: Fire Fishing goes on a rod at the table and isn't treasure; Soulguard goes on a rod, not as a primary item;
  - `lavaFishAreCookedFireproofAndUncookable`: all six are fireproof and in `#lava_fishes`, no smelting, smoking or campfire recipe takes them, cod and salmon feed 5 and 6, puffers carry the ignite effect (soul on the Ghost Puffer), Hunger and Nausea but no Poison, and eating one sets a player burning, and Bonefish isn't food;
  - with `-PwithMobs`, 400 treasure rolls contain all three soul books and a Soul Blaze Rod;
  - `soulSalmonGivesExperience`: eating one drops 3 to 7 experience;
  - `soulBlazePowderInSoulfireLavaJunk` (with `-PwithMobs`): Soul Blaze Powder in Soulfire Lava junk and not lava's, blaze powder the other way round;
  - every catch test also accepts the modded junk (quartz shard, soul blaze powder) when its mod is loaded.
- Written objective: with Extra Recipes, both junk tables give Quartz Shards x1-3 (no test run loads Extra Recipes with World Tweaks).
- **Client part `lavafishing`** (`LavaFishingClientGameTest`): lava-fishing-bob, -lure and -bite, the same three as soul-lava-fishing, and lava-fish-icons at 16x and 32x (the six fish beside a vanilla cod).
- Game test areas are boxed in barrier walls, so a test player has to stand inside the area. One standing outside made every catch bounce back into the pool.
- Written objective: a radius 4 natural Soulfire Lava pool counts as open lava at its center.
