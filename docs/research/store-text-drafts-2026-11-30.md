# Store text drafts (2026-11-30)

Drafts for the owner to approve, reword or drop. Agents may not invent owner wording (`specs/copy-strings.md`), so nothing here is on a Modrinth page yet. Each draft is written in the owner's casual list style (as in `mods/bubbas_extra_recipes/MODRINTH.md`). Once picked, the approved lines go into the project's `MODRINTH.md` and its Allowed list in `specs/copy-strings.md`, and this file is deleted.

## World Tweaks (`mods/bubbas_world_tweaks/MODRINTH.md`)

The page covers lava bubbles and geysers only. The mod now also has Parasitic, deep-sea fortresses, three golems and stone generators.

### Lines now false

| Current line | Why it's false |
|---|---|
| "No new world generation: the Nether already has magma all along its lava seas, so existing worlds bubble right away." | Deep-sea fortresses are new world generation (deep oceans, new chunks only). Proposed: "Lava bubbles and geysers need no new world generation: the Nether already has magma all along its lava seas, so existing worlds bubble right away." |
| "Small touches to the world itself. The first one makes the Nether's lava seas come alive." | "The first one" reads as if lava is the only feature. Proposed: "Small touches to the world itself: lava geysers, stone generators, a new enchantment, deep-sea fortresses and a few built golems." |

### New lines

| Feature | Current line | Proposed line | Why |
|---|---|---|---|
| Parasitic | none | Parasitic: a new enchantment like Mending, but it feeds on your health instead of XP. It can kill you! | `specs/world-tweaks/parasitic.md`: mends from the wearer's health, no health floor, exclusive with Mending. |
| Parasitic (detail, optional) | none | Found at the enchanting table, in villager trades and on loot, like any normal enchantment. Can't go on with Mending. | Same spec: in `#minecraft:non_treasure`, `exclusive_set: minecraft:mending`. |
| Deep-sea fortresses | none | New Deep-Sea Fortresses: flooded fortresses on the floor of deep oceans, guarded by drowned and a guardian spawner, with barrels of ocean loot. | `specs/world-tweaks/deepsea-fortresses.md`: Nether fortress layout in stone bricks and prismarine, drowned-only spawns, guardian spawner, ocean loot in barrels. |
| Deep-sea fortresses (detail, optional) | none | Place a conduit in the courtyard shrine, ride bubble lifts between floors, and follow dolphins or shipwreck maps to find one. | Same spec, round 2: conduit frame, bubble-column lifts, `#minecraft:dolphin_located`, shipwreck explorer maps. |
| Amethyst Golem | none | Amethyst Golem: a carved pumpkin on an amethyst block. It records note block tunes and sings them back in amethyst from its jukebox. | `specs/world-tweaks/amethyst-golem.md`: built from one amethyst block, records note blocks, sings with the amethyst sound, jukebox is its spot, golems with the same song sing in step. |
| Scuttler Golem | none | Scuttler Golem: a carved pumpkin and two sculk blocks laid flat like an ant. It carries a whole barrel, contents and all, underground from a pickup to a drop-off, however far. | `specs/world-tweaks/scuttler-golem.md`: pattern pumpkin + two sculk in a line on the ground; sinks and surfaces through 2x2 sculk patches; travels as data, so distance and unloaded chunks don't matter. |
| Stoker Golem | none | Stoker Golem: a carved pumpkin on chiseled polished blackstone. It works your furnaces, smokers and blast furnaces from nearby chests, like the copper golem sorts chests. | `specs/world-tweaks/stoker-golem.md`: loads inputs, fuels with what can't be cooked, empties output into chests; logs become charcoal, never fuel. |
| Golems (group, optional) | none | Golems: small built helpers. Never spawn naturally. | `specs/world-tweaks/README.md` § Golems and each golem spec: built only. |
| Stone generators | none | Stone generators: the block under your lava generator picks the stone: deepslate on bedrock, end stone in the End, crying obsidian on soul sand, and lava + blue ice makes netherrack, or blackstone on magma. | `specs/world-tweaks/generators.md`, rule table: bedrock floor gives (cobbled) deepslate, the End gives end stone, soul sand floor turns obsidian into crying obsidian, blue ice gives netherrack, or blackstone over magma. Vanilla generators are unchanged on any other floor. |

Feature names to add to the Allowed list if approved: Parasitic, Deep-Sea Fortresses, Amethyst Golem, Scuttler Golem, Stoker Golem, Stone Generators.

## Extra Recipes (`mods/bubbas_extra_recipes/MODRINTH.md`)

### Lines now false

| Current line | Proposed line | Why |
|---|---|---|
| "Materials: Diorite & co. blast to Quartz, stone blasts to iron nuggets, smoke Glow Berries for Glowstone Dust, and blast Coal or Charcoal Blocks for a long time for a chance at Diamonds via Synthetic Diamond Ore." | "Materials: stone blasts to iron nuggets, smoke Glow Berries for Glowstone Dust, blast Coal or Charcoal Blocks for a long time for a chance at Diamonds via Synthetic Diamond Ore, and craft Gunpowder from calcite, coal and sulfur spikes." | The datapack's stone-to-quartz recipe is gone (`specs/extra-recipes.md`: it made an endless quartz loop); quartz moved to the mod as Quartz Shards (next row). Gunpowder is new in the datapack. |
| "Mod-only: most of Extra Recipes works with just the datapack. The companion Fabric mod is required for the Glider and for Synthetic Diamond Ore to work properly." | "Mod-only: most of Extra Recipes works with just the datapack. The companion Fabric mod is required for the Glider, Quartz Shards and for Synthetic Diamond Ore to work properly." | Quartz Shards are mod only (`specs/extra-recipes-mod.md` § Quartz Shard); datapack-only players have no stone-to-quartz recipe. |

### New lines

| Feature | Current line | Proposed line | Why |
|---|---|---|---|
| Quartz Shards | "Diorite & co. blast to Quartz" (inside the Materials line) | Quartz Shards (mod only): blast andesite, diorite, granite or netherrack into 2, 4, 8 or 1 Quartz Shards, and craft 4 shards into a quartz. Exactly what the stone cost, so no endless quartz loops. | `specs/extra-recipes-mod.md` § Quartz Shard: blasting gives 2 / 4 / 8 / 1 shards, a 2x2 of shards makes 1 nether quartz, each stone breaks even with the quartz it costs to craft. |
| Quartz Shards (pairing, optional) | none | Pairs with the netherrack generator from **Bubba's World Tweaks** for renewable quartz. Not required. | Same spec: netherrack from World Tweaks' blue-ice generator makes quartz renewable; fits the page's existing "Pairs well with ..." line for the Glider. |
| Gunpowder | none | Gunpowder: craft 1 calcite, 2 coal or charcoal and 2 sulfur spikes into 6 gunpowder, no creepers needed. | `specs/extra-recipes.md` § Gunpowder, recipe `calcite2gunpowder` (shapeless, datapack). Matters with Reworked Mobs, which turns random creeper spawns off. |

Feature names to add to the Allowed list if approved: Quartz Shards.
