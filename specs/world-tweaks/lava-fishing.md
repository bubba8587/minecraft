<!-- dte:C8,B17 -->
# Lava fishing (spec)

**Status: built** (owner asked for it, 2026-12-04). A fishing rod works in lava and Soulfire Lava as it does in water. Each lava has its own catch. Code: `fishing/LavaFishing` (tables, particles) and `mixin/FishingHookLavaMixin`. Player page: `player-docs/Projects/Bubba's World Tweaks/Lava Fishing.md`.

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

- **The catch clears the lava.** Caught items start at the top of the surface block instead of inside the lava, so they fly to the player as usual instead of burning on the spot. Without this, every non-fireproof catch burned in its first tick.

## Timing (vanilla's, unchanged)

The wait uses vanilla's numbers: 100 to 600 ticks to lure, then 20 to 80 for the fish to come in, with Lure taking 100 ticks off per level. Rain doesn't speed up lava fishing in the Nether, since it never rains there. Without open sky, there is a 1 in 2 chance each tick that the wait stands still, which halves the speed. Under the Nether roof that is always the case.

| Average wait for one catch | No Lure | Lure III |
|---|---|---|
| Open sky (vanilla water; Overworld lava lakes) | 20 s | 7 s |
| No sky (vanilla water in a cave; every Nether lava sea) | 40 s | 14 s |

## Loot (`data/bubbas_world_tweaks/loot_table/gameplay/fishing/`)

Both tables copy vanilla's `gameplay/fishing` shape. Junk has weight 10 and quality -2. Treasure has weight 5 and quality +2, and only rolls in open lava (vanilla's `in_open_water`). The catch has weight 85 and quality -1, so Luck of the Sea shifts the odds exactly as in water: with Luck of the Sea III, treasure is 11.3 % instead of 5 %. Weights are listed within each part.

| Part | Lava (`lava/*`) | Soulfire Lava (`soulfire_lava/*`) |
|---|---|---|
| Catch, 85 % | Magma Cream 35, Gold Nugget x1-3 30, Nether Quartz 25, Blaze Powder 10 | Bone 35, Nether Quartz 25, Magma Cream 20, Blaze Powder 15, Ghast Tear 5 |
| Junk, 10 % | Charcoal 15, Bone 15, Coal 10, Netherrack 10, Basalt 10, Iron Nugget x1-3 10 | Bone 25, Bone Meal x1-3 15, Charcoal 10, Basalt 10 |
| Treasure, 5 % (open lava only) | Ghast Tear, Blaze Rod, Gold Ingot, Gilded Blackstone, a fire book (Fire Protection, Flame or Fire Aspect, random level), 1 each | Ghast Tear 2, Blaze Rod 1, Gold Ingot 1, a fire book 1; with Reworked Mobs, a Soulguard, Soulflame and Soulfire Aspect book, 1 each |

- **"Much more concentrated" Soulfire Lava** (owner, 2026-12-03, on Soulfire Lava): its catch is where Ghast Tears turn up outside treasure, and it is the only fishing source of Reworked Mobs' soul enchantments. Reworked Mobs adds the three books as extra entries in the table's one pool (`Soulfire.initialize`, `SoulfireTuning.SOUL_LAVA_TREASURE`), so each book is 1/8 of Soulfire Lava treasure:

| One soul book (any of the three) | No luck | Luck of the Sea III |
|---|---|---|
| Per catch in open Soulfire Lava | 1 in 53 (1.9 %) | 1 in 24 (4.2 %) |
| Time, under the Nether roof, no Lure / Lure III | ~36 min / ~13 min | ~16 min / ~6 min |
| For comparison: each Nether book chest | 4 % per book, 11.5 % for any of the three | |

- **Nothing a generator or a structure already owns:** no soul sand or soul soil (the blue-ice generator makes those, `generators.md`), no netherite scrap (it stays non-renewable as in vanilla), and no soul blaze rods (only Soulfire Blazes drop them).
- Without Reworked Mobs, the book entries are simply absent, and the tables only name vanilla items.

## Open lava in the wild

Vanilla's open-water rule needs a 5x5 area two blocks deep around the hook, with air above. Nether lava seas and most Overworld lava lakes pass it easily. Soulfire Lava pools (`SoulfireLavaPoolFeature`, radius 2 to 4) were mostly too shallow, so a radius 4 pool, a third of them, now has a 5x5 core two blocks deep. Smaller pools still give the catch and the junk, just never treasure.

## Not vanilla, and why

- The hook's lava handling wraps vanilla's own checks (`FluidState.is`, the splash block test, `sendParticles`, `playSound`, the loot table lookup, `addFreshEntity`) and changes none of its rules. Vanilla has no lava fishing to reuse.

## Tests

- **Core** `BubbasWorldTweaksCoreGameTest.hookFloatsAndCatchesInLava`: a real hook from a mock player's rod in a 7x7, 2-deep lava pool. It floats in the surface block (a bite dips it), counts as open lava, and bites. The catch is all from the lava tables and none of it burns or lands back in the lava within 2 s.
- **Milestone** `LavaFishingGameTest`: the same in Soulfire Lava against its own table; with `-PwithMobs`, 400 treasure rolls contain all three soul books. Taking the item lift out fails both catch tests ("the catch burned in the lava").
- **Client part `lavafishing`** (`LavaFishingClientGameTest`): lava-fishing-bob, -lure and -bite, then the same three with soul-lava-fishing.
- Written objective: a radius 4 natural Soulfire Lava pool counts as open lava at its center.
