# Store text drafts (2026-11-30)

Page lines for the owner to approve, reword or drop. Agents may not invent owner wording (`specs/copy-strings.md`): every Modrinth page leads with the owner's own strings, and every line an agent drafted is listed here until the owner says yes. Drafts are in the owner's casual list style (as in `mods/bubbas_extra_recipes/MODRINTH.md`). Nothing is uploaded: a page body only goes to Modrinth with a release (`specs/releasing.md`). Once picked, the approved lines stay on (or go onto) the page, the feature names join the project's Allowed list in `specs/copy-strings.md`, and this file is deleted.

## Awaiting the owner's yes

Not counted below: the section headings, and the stock lines every page shares ("Needs Fabric API", "Install it on the server and on every player's game", the **Bubba's Mods 32x** line, "Source and issues ... License: MIT"), which are the same as on the first four pages.

| Mod | On the page now, agent-drafted | Proposed, not on the page yet | Owner lines that are no longer accurate |
|---|---|---|---|
| World Tweaks | 2: the intro line and the "Lava bubbles and geysers need no new world generation" line (both replaced agent lines that had become false) | 9: the new-line table below (Parasitic, fortresses, golems, stone generators) | none |
| Extra Recipes | none | 3: the new-line table below (Quartz Shards, Quartz Shards pairing, Gunpowder) | 2: the Materials and Mod-only lines (owner's words, left on the page; replacements below) |
| Infused Gems | 7 (listed in its section) | none | 1: the intro says gems go in "armor and tools"; they go in armor and weapons, never tools. Left as written. |
| Reworked Mobs | 15 (listed in its section) | none | none |
| Totems & Artifacts | 7 (listed in its section, one of them a requirement note) | none | none |

- **[Coming in 26.4] lines are left off the pages** (Frostbites, the Freezing Gem): a page describes the version it ships with. They go on when 26.4 ships.
- The three new pages lead each section with the owner's Allowed strings word for word, and avoid every Not-allowed string in `specs/copy-strings.md` and anything close to one (so no `/gems` line, no stacking line, and no "one family at a time").

## World Tweaks (`mods/bubbas_world_tweaks/MODRINTH.md`)

The page's feature lines cover lava bubbles and geysers only. The mod also has Parasitic, deep-sea fortresses, three golems and stone generators; their lines wait below for the owner.

### Lines fixed on the page (agent wording, so fixed without waiting)

| Old line | New line on the page | Why the old one was false |
|---|---|---|
| "Small touches to the world itself. The first one makes the Nether's lava seas come alive." | "Small touches to the world itself: lava geysers, stone generators, a new enchantment, deep-sea fortresses and a few built golems." | "The first one" read as if lava were the only feature. |
| "No new world generation: the Nether already has magma all along its lava seas, so existing worlds bubble right away." | "Lava bubbles and geysers need no new world generation: the Nether already has magma all along its lava seas, so existing worlds bubble right away." | Deep-sea fortresses are new world generation (deep oceans, new chunks only). |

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

## Infused Gems (`mods/bubbas_infused_gems/MODRINTH.md`)

Owner lines used word for word: the intro, the four Gems lines in Allowed, and the beacon line (with its requirement note). Agent-drafted lines on the page, from `player-docs/Projects/Bubba's Infused Gems/`:

1. Brew a potion with a base gem at the brewing stand, enchant it at the enchanting table with lapis, then set it into your gear at a smithing table. No template needed.
2. Armor takes 3 gems a piece and weapons take 2. In armor a gem works on you; in a weapon it works on whatever you hit.
3. A grindstone takes your gems back out, and gems drop when gear breaks, so they're never lost.
4. Finished gems and gemmed armor turn up rarely in chests, fishing treasure and hero gifts, and on mobs that spawn in armor.
5. **Reworked Mobs**: the Potion of Soulguard brews a Soulguard gem, the dead in noble crypts wear gemmed armor, and Wither Captains drop shards that craft into nether stars.
6. **Totems & Artifacts**: relic vaults hold weapons and armor set with gems.
7. None of these is required.

Owner line to look at: the intro ends "installed in your armor and tools". Gems go in armor and weapons (swords, axes, spears, maces, tridents, bows, crossbows); tools, elytras and shields can't take them. A one-word fix would be "armor and weapons".

## Reworked Mobs (`mods/bubbas_reworked_mobs/MODRINTH.md`)

Owner lines used word for word: the intro (the spawning line) and the other eleven descriptive lines in Allowed. Agent-drafted lines on the page, from `player-docs/Projects/Bubba's Reworked Mobs/`:

1. Sneak and use wool to stay quiet. A Silk Touch pickaxe picks a sleeper up so you can place it again.
2. Woken undead are tougher and slower than vanilla's. Smite can finish one in a hit, arrows do little to skeletons, and headshots do double damage to zombies.
3. Monster Camps of skeletons, zombies, husks, strays or bogged, each with a leader. Break every banner to clear a camp for good, or light its fire to quiet it.
4. Armed camps send patrols out at night, and bigger camps keep mounts.
5. In the Nether, piglin outposts with hoglin pens; the bigger ones have a Boss Piglin on a throne.
6. Trader Posts: little market squares where the wandering trader sets up with its llamas penned.
7. They only explode when startled again and again. Stay calm, or crouch while one hisses, and it backs off. (under the owner's creeper line)
8. Rare Wither Captains lead fortress garrisons and summon blue Soulfire Blazes. They drop Nether Star Shards: four craft a nether star.
9. Soul fire now burns as Soulfire, which hurts more and gets partly through Fire Resistance. Soulguard, a potion and a treasure enchantment, protects fully.
10. Needs Fabric API and Stormie's Spiders (for spiders on walls and ceilings).
11. Only this mod's own undead change: zombies and skeletons from spawners and other mods behave as usual.
12. Game rules set how many monsters spawn naturally, and can turn watcher creepers and cairn endermen off.
13. **Totems & Artifacts**: the Grave Talisman senses sleeping undead and the Totem of Warding keeps them asleep.
14. **Infused Gems**: the dead in noble crypts wear gemmed armor, and Soulguard potions brew a Soulguard gem.
15. Neither is required.

Left off: the Frostbites line ([Coming in 26.4]), anything about the art, and the not-allowed subtitles and blurbs.

## Totems & Artifacts (`mods/bubbas_totems_artifacts/MODRINTH.md`)

Owner lines used word for word: the intro, all twelve totem and talisman lines, and the Relic Map line (with their requirement notes). Agent-drafted lines on the page, from `player-docs/Projects/Bubba's Totems & Artifacts/`:

1. The requirement note "[Requires Reworked Mobs]" after the Totem of the Beginning line: the totem only works with Reworked Mobs (the "requirement note" rule in `specs/copy-strings.md`, All projects).
2. Sneak and use a totem on a block to set it down as a statue, which gives a small version of its effect around it. Mine the statue to get the totem back.
3. Cartographers sell shreds too, and whole maps at master level. Every world has one vault per relic.
4. **Reworked Beacons**: a totem in a beacon works across the beacon's whole area (the Totem of Undying excepted).
5. **Reworked Mobs**: the Grave Talisman also senses sleeping undead, crypts often have a Totem of Warding statue standing guard, and the Totem of the Beginning needs it.
6. **Infused Gems**: relic vault weapons, guards and chests carry gems.
7. None of these is required.

## What carries each new mod over Modrinth's generative-AI bar (B14)

Modrinth's rule (`docs/knowledge/publishing/licenses-and-content-rules.md`): a project can't be "entirely or primarily" generative-AI output, the "Contains AI-generated content" disclosure is on (the code, the art and the page drafts are agent-made), and no AI-made icon, gallery or page image. For all three the code and the art are agent-made, so what a person made is the design, the words, and the icon still to come. The owner confirms each before the first Modrinth release (`specs/releasing.md`).

| | Infused Gems | Reworked Mobs | Totems & Artifacts |
|---|---|---|---|
| Owner's design | The whole idea: potions brewed into gems, enchanted and socketed for a permanent weaker effect; the perfect 12-gem Nether Star netherite build; found-only gems; gems in beacons. Balance set by the owner's answers (2026-11-14). | Every family's idea: sleeping undead woken by sound and robbed, watcher creepers, enderman cairns and trading, shore drowned, cocooning and giant spiders, camps in place of random spawning, graveyards and crypts, Ancient Fabricators, will-o'-wisps. | The totem list and what each one does, statues, relic maps and vaults, totems in beacons. |
| Owner's own words | The page's intro and five feature lines. | The page's intro and eleven feature lines. | The page's intro and thirteen feature lines. |
| Shaped in play | Gem look tuned in the owner's playtests (`docs/art-todo.md`); the balance answers. | Many owner playtest rounds (creepers, spiders, drowned, camps). | The owner set the totems' precious-material look (2026-11-23). |
| Still to make, by a person | Mod icon (the current one is a script placeholder and must be replaced). | Mod icon. | Mod icon. |
| Would make the case stronger | Person-made gem textures. | Person-made sleeper body art (already planned before release, `specs/STATUS.md`) or the Eye of the Soul icon the owner plans to redo. | The totem statues, which the owner has said he will design (`docs/art-todo.md`). |
| Gallery | Plain in-game screenshots (real screenshots are fine; no generated images). | Same. | Same. |

Reworked Mobs is the largest and most code-heavy of the three, so its case rests most on the design and the owner's words; one person-made art piece would help it most.
