<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Relic maps and relic vaults

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's design (C6 detail, spec not leaf): torn **relic map shreds** turn up in loot; shreds of one relic combine into a real filled map; each map leads to that relic's one **relic vault**, a sealed treasure room buried under the world. Player pages: `Relic Maps.md` and `Relic Vaults.md`.

**Prior art (B9):** `tools/prior-art.py` found nothing for "map fragments", "treasure map pieces", "buried vault structure" (it may have been offline). Known: Quark's Pathfinder's Quills (maps to biomes), Explorer's Compass / Nature's Compass (locate structures), vanilla explorer and buried-treasure maps, YUNG's structure mods. None splits a map into named shreds that lead to one fixed seeded site per name; ours adds the collect-and-combine loop and the one-place-per-name rule.
- Hand-rolled: no library places structures at seed-derived fixed sites, and vanilla's placements are a grid (random_spread) or rings, neither of which gives "exactly one site per name". Code-built pieces match the crypts.
- Vanilla subsystems used: structure / structure set / `StructurePlacement` registry, `StructurePiece`, `CustomRecipe` + `RecipeSerializer`, `LootItemConditionalFunction`, `MapItem`/`MapItemSavedData` explorer-map decorations, Cushion and armour stand entities, chest loot tables.

## The shred item

- One item, `bubbas_totems_artifacts:relic_map_shred`, stacks to 16, uncommon. Data component `bubbas_totems_artifacts:relic_shred` = `{name, size, count}` (name like `wondrous_crab`, size 4 or 9, count 1..size).
- Item name "<Name> Relic Map (<count>/<size>)", e.g. "Wondrous Crab Relic Map (1/9)". No tooltip (owner: no lore or hint lines; the name already has the count).
- **Names:** 8 adjectives x 8 nouns = 64 names; with the two sizes, 128 maps per world.
  - Adjectives: Wondrous, Egregious, Forgotten, Gilded, Sunken, Whispering, Crooked, Radiant.
  - Nouns: Crab, Zealot, Lantern, Serpent, Crown, Owl, Anvil, Bell.
- **Look:** the `custom_model_data` string picks the texture: `4` (a big torn corner), `9` (a small scrap, older paper), `whole`.
- **Combining:** recipe type `bubbas_totems_artifacts:relic_shreds` (special recipe, `data/.../recipe/relic_shreds.json`), shapeless: 2+ shreds of the same name and size whose counts add up to at most the whole, in any grid (2x2, crafting table, crafter). The result is a combined shred.
- **Becoming a map:** a whole shred becomes the filled map when it ticks in a player's inventory (recipes have no level to make a map in). A whole shred out of a crafter becomes a map once picked up.
- **The finished map:** vanilla filled map, scale 2 (like explorer maps), biome preview (water outlines), red X decoration on the vault's door, item name "<Name> Relic Map". It keeps the `relic_shred` component.
- **Creative tab (owner: generic):** one unnamed shred per size (`RelicShred` with an empty name, shown as "Relic Map Shred (1/4)"). In a player's inventory it picks a random relic name on its first tick (`RelicMapShredItem.inventoryTick`); an unnamed shred never combines. A stack of unnamed shreds splits: each item picks its own name (extras go into the inventory, or drop at the player's feet if it's full). Checked in `completeMapPointsAtVault` and `cartographerSellsRelicMaps`.
- **Loot function** `bubbas_totems_artifacts:random_relic_shred`: a random name of the 64; /9 35 %, else /4; 1 piece 80 %, 2 pieces 15 %, 3 pieces 5 % (never a whole map). Optional `"unnamed": true` keeps the size and piece roll but leaves the name empty, for the carrier's inventory to pick.
- **Loot function** `bubbas_totems_artifacts:random_relic_map` (optional `size`, 4 or 9, default 4): the finished map (`RelicMaps.map`) of a random one of the 64 names, made on the spot like a vanilla explorer map (needs the loot context's level; the Overworld is used whatever level runs it).

Shred odds per chest (one roll each, `RelicTuning`; Reworked Mobs and World Tweaks tables keyed by id through `LootTableEvents.MODIFY`):

| Table | Chance |
|---|---|
| simple_dungeon | 30 % |
| abandoned_mineshaft | 20 % |
| shipwreck_map / treasure / supply | 40 % / 30 % / 15 % |
| buried_treasure | 40 % |
| desert_pyramid, jungle_temple, igloo_chest | 30 % |
| stronghold corridor / crossing / library | 25 % / 25 % / 40 % |
| woodland_mansion | 30 % |
| pillager_outpost, ancient_city | 25 % |
| ruined_portal | 15 % |
| underwater_ruin big / small | 30 % / 15 % |
| village cartographer / temple / weaponsmith, toolsmith / houses | 30 % / 15 % / 10 % / 8 % |
| trial_chambers/corridor, bastion_other | 10 % |
| Reworked Mobs crypt noble / family / pauper | 50 % / 35 % / 15 % |
| Reworked Mobs monster_camp, camp_room, camp_hall, camp_tower, camp_skull | 30 % |
| Reworked Mobs camp_hoard, camp_hoard_lesser (a dungeon's bottom hall) | 40 % (owner, 2026-11-30: the better defended, the likelier) |
| Reworked Mobs fabricator_office (+ `_with_gems`) | 25 % |
| Reworked Mobs nether_outpost / nether_outpost_room | 30 % / 35 % |
| Reworked Mobs gameplay/enderman_trade (cairn trades: the shred drops on the pad beside the answer) | 10 % |
| World Tweaks deepsea_fortress | 35 % |

## Cartographers sell relic maps (owner, 2026-11-25)

Two villager trades (`data/bubbas_totems_artifacts/villager_trade/cartographer/`), added to vanilla's trade tags with `replace: false` like Reworked Mobs' map trades. Vanilla's `trade_set/cartographer/level_N` picks 2 different trades from the level's tag at equal odds; an offer that comes back empty (failed predicate, no map) is dropped and another picked.
- **Apprentice (`#minecraft:cartographer/level_2`), `relic_map_shred`:** one relic map shred for 4-6 emeralds (uniform, rolled per offer), 8 uses, 5 xp, reputation discount 0.05. The item modifier is `random_relic_shred` with `unnamed: true`: the offer's shred has a size (/9 35 %) and piece count (1, sometimes 2-3) but no relic yet, and **every piece bought picks its own random relic** once in the buyer's inventory. Without that, an offer would sell the same relic every time and 4 purchases would finish a /4 map, undercutting the master trade and every other shred source. Vanilla skips a level-2 trade a villager's biome type can't offer (seven of its eight apprentice trades are type-specific maps) and draws again, so a given apprentice really picks 2 from 3-4 vanilla trades plus ours: about 40-50 % of apprentice cartographers offer it, about 30 % with Reworked Mobs' graveyard and camp maps in the draw. The owner keeps this rate (2026-11-30).
- **Master (`#minecraft:cartographer/level_5`), `relic_map`:** a finished /4 relic map for 20-24 emeralds and a compass, 1 use, 30 xp, reputation discount 0.2. `merchant_predicate` random chance 0.2 makes it rarer: level 5 holds 3 trades (vanilla's globe banner pattern and woodland mansion map, this), so about 13 % of master cartographers offer it (1/3 x 0.2 + 2/3 x 1/2 x 0.2); a master who doesn't still gets vanilla's two. Item modifier `random_relic_map` (size 4) then vanilla's `filtered` map_id check (discard on failure, as the explorer maps do).
- The map is made when the villager reaches master and stays that one relic's map: it leads to that /4 name's fixed vault like any combined map (one vault per name per world, so it may already be emptied). Restocks sell the same map again.
- Milestone test `RelicMapsGameTest.cartographerSellsRelicMaps`: both tags hold their trade (and vanilla's apprentice trades are still there), the shred offer costs 4-6 emeralds and sells an unnamed shred that names each of 3 bought pieces separately, and the map offer sells a whole /4 map with its X on that relic's site for 20-24 emeralds and a compass.

## Where the named vaults are (seeded at world start)

- **Sites** (`RelicSites`): from the world seed alone (Xoroshiro random, seed xor a fixed salt), every (name, size) pair in a fixed order gets one chunk at a random angle and distance from the world's middle: /4 between 400 and 2400 blocks, /9 between 1600 and 4800. A candidate within 20 chunks of an earlier site is re-rolled (up to 48 tries). Same seed, same sites, always; nothing is generated or stored when a map is made. The layout is cached per seed and forgotten when the server stops (the next world may share the seed but not its biomes).
- **Never under an ocean (owner):** site picking skips a candidate chunk whose middle has an ocean biome (`#minecraft:is_ocean`) at sea level: one biome lookup, via `BiomeSource.createUncachedResolver(randomState)`. The rule is passed in as `RelicSites.Land` (`Land.of(level)` for maps; `notOcean(...)` from the generation context and, through `StructureStateAccessor`, the placement); tests use `Land.ANY`. If all 48 tries land in ocean, the last try is used.
- **Real worldgen structures:** a custom structure placement `bubbas_totems_artifacts:relic_sites` (structure set `relic_vaults`) says "this chunk" for exactly those 128 chunks, so the vaults are built when their chunk generates. Structure `bubbas_totems_artifacts:relic_vault`, Overworld biomes, step `underground_structures`.
- **Depth:** the vault's door is at the chunk's middle, floor 12 below the **lowest** ground over the vault's whole footprint (stair and room, sampled every 4 blocks; owner: 5 for a crypt floor plus the 7-step stair, so the stair's top sits where a crypt's floor would). Never lower than 12 above the world's bottom.
- **One vault per name and size:** once emptied, other maps of that name and size lead to an empty room.
- **Not findable with vanilla `/locate` (owner: skip; maps are the way).** Vanilla `/locate structure` and explorer-map searches only know random-spread and ring placements, so they don't find these. The maps and `/bubbas_totems_artifacts relic_map` do. No own locate command and no Totem of Seeking target.

## Relic vaults: the room (`RelicVaultPiece`, code-built like crypts)

| | /4 (small) | /9 (grand) | Crypt vault |
|---|---|---|---|
| Room inside (w x l x h) | 9 x 9 x 4 | 13 x 11 x 4 | 7 x 7 x 4 |
| Floor depth | 12 under ground | 12 under ground | 12 under ground (7 under the crypt floor) |
| Vaults or chests (back corners) | 1 vault | 2 vaults | 1 chest |
| Rune panel (back wall) | 2 x 2 (corners of a 3 x 3) | 3 x 3 | none |
| Armour stands (front corners) | 1 (iron or gold set) | 2 (iron, diamond or gold) | 1 (chain) |
| Tables with cushioned chairs | 1 | 2 | 1 |
| Pedestal: statue | any totem except the Beginning and the End | any totem, the Beginning and the End included | as small |
| Pedestal: weapon | diamond sword or axe, enchanted 20-30 | netherite sword or axe, enchanted 30-39 | diamond sword or axe, enchanted 15-25 |
| Sitting guard (Reworked Mobs) | iron set | diamond set | none |
| Loot table | chests/relic_vault_small | chests/relic_vault_grand | chests/relic_vault_crypt |

- **Stair:** 3 wide, stone bricks (cracked and mossy), 7 steps from the door's landing; a soul lantern at its foot. Named vaults: a stone wall after the top landing (no way in from the surface). Crypt vaults: the top landing is just south of the noble crypt's far wall, at the crypt's floor height.
- **Room:** deepslate tile walls with polished deepslate pillars, polished deepslate border and smooth quartz / polished diorite checker floor, sea lanterns set in the ceiling every 3 blocks, two pearlescent froglights in the floor beside the chiseled quartz pedestal, a red carpet runner, an iron door with a lever inside (nothing outside opens it).
- **Pedestal prize** (owner: a totem item lying on the pedestal isn't cool): `RelicVaultPiece.prime()` (STATUE or WEAPON, `RelicTuning.PRIME_STATUE_CHANCE` 0.5) and `primeStatue()` come from the vault's seed alone (their own random), so tests and commands can tell what a vault holds before it's built. So does the weapon (`primeWeapon(level)`, its own random from the seed), rolled only by the chunk that places it, so it is the same whichever chunk that is (milestone `vaultWeaponSameAcrossChunkSplitsTest`).
  - Statue: `TotemStatueBlock.stateFor(type)` facing north (toward the door), on the pedestal's top cell. Breaking it gives the totem; left standing it works as a statue.
  - Weapon: loot tables `loot_table/relic_vault/prime_weapon_<small|grand|crypt>.json` (`enchant_with_levels`, options `#minecraft:on_random_loot`, levels as in the table above). The weapon carries Infused Gems gems (`socket_random_gems`, gear weapon, `prefer_harmful` 0.75; two gems on a grand vault's weapon, one otherwise).
  - Weapon display: planted point-down as a stuck loot display (`api/Crypts.placeStuckDisplay(level, pos, facing, stack)`, through `SleeperHook.placeStuckDisplay`), placed by the chunk holding the pedestal.
  - If the display can't be placed, a glow item frame on the north face of the pedestal block holds the weapon instead (`pedestal().below().north()`).
- **Guard:** a sitting skeleton sleeper (`api/Crypts.placeSittingSleeper`); its chestplate and sword are gemmed (`loot_table/relic_vault/guard_gear.json`).
- **Cushions:** vanilla 26.3 Cushion entities on the stair chairs (one colour per table: red, cyan, purple or orange).

## The rune panel

Owner's design (2026-12-06): a named vault's treasure is opened by carving its relic's runes, read off the finished map, into a panel on the vault's wall with the [Chisel](chisel.md). The pedestal's prize stays free to take.

- **The code** (`RelicRunes.of(worldSeed, name, size)`): 4 or 9 different runes of the 26, from the world seed, the relic's name and its size alone (its own Xoroshiro random), read left to right, top row first. Same seed, same code; the map and the vault never disagree.
- **On the map:** `RelicMaps.map` stamps the code on the finished map (component `bubbas_totems_artifacts:relic_runes`). Held in first person it shows as a 2 x 2 or 3 x 3 grid of enchanting letters in faded ink (56 % opaque, the map shows through) in the map's top-left corner (`RelicMapRunesMixin` at the end of `FirstPersonHandsAndItemsRenderer.submitMap`, drawn with vanilla's `alt` font). Not in item frames.
- **The panel:** polished tuff blocks set in the back wall behind the pedestal (centred on it; the 3 x 3 reaches from 1 to 3 above the floor, the 2 x 2 takes the four corners of that 3 x 3 with deepslate tiles between, so it sits centred too), facing the room. Seen from the room it reads like the map. Some cells start with their right rune already carved, rolled from the vault's seed: 0 to 3 on a 2 x 2, 2 to 5 on a 3 x 3 (`SMALL_PRECARVED_*`, `GRAND_PRECARVED_*`), so at least one is always left to carve.
- **The lock is vanilla's vault block.** Named vaults have `minecraft:vault` blocks where the crypt vault has chests, each with the vault's chest loot table and, as its key, a Rune Seal (a structure void named "Rune Seal", which no survival player has). Activation range 12 (`RelicTuning.VAULT_ACTIVATION_RANGE`), so they wake for anyone in the room.
- **Opening:** when a chisel click makes every cell of a panel right (`RunePanel.carved`), the panel's runes light up (they stay lit while it stays solved) and each of its vaults runs vanilla's `VaultBlockEntity.Server.tryInsertKey` for the carver with a Rune Seal: vanilla's unlock, sounds and ejection, and the vault remembers the player. Each player can open each vault once, as with a trial vault: while the panel stays solved, any player who uses a vault (right-click, any hand item; Fabric `UseBlockCallback`, `RunePanel.used`) runs the same `tryInsertKey` for themselves, and vanilla turns away one it already rewarded or a vault still ejecting (milestone `aSolvedVaultOpensOnceForEachPlayerWhoUsesIt`).
- **Lighting:** the panel's runes light or go out together (`Runes.lightAll`): one write of each chunk's rune list, so one sync packet per chunk to watching players, where it was one per rune (4 or 9).
- **What an unlock costs** (measured, `RelicMapsGameTest.puzzleEndToEnd*` and client part `relics`, 2026-12-07): on the server, the solving click takes 2.7-12 ms in a cold test JVM (vanilla's `tryInsertKey` with its loot roll 0.5-4.6 ms per vault, the GENERATE_LOOT trigger 0.03-2.9 ms, lighting the runes 0.03-0.9 ms; the rest is JIT warm-up), well inside one 50 ms tick. Block updates: one per vault (vanilla's UNLOCKING), plus a wake to ACTIVE for a vault the player was too far from (its light 6 to 12, the only light change; ACTIVE to UNLOCKING keeps 12). Particles: about 35-75 glyphs and vault particles alive a second after, 80-170 at two to three seconds (vanilla's vault ejection), small next to vanilla's 16,384 cap. On the client (software Vulkan, no shaders) the 60 ticks after the unlock are no slower than the 20 before (worst 72-95 ms against a 52-58 ms median and a 63-113 ms worst before). The client test prints these as `[relic unlock timing]`.
  - Picking up the ejected loot is vanilla's cost, on later ticks than the unlock (the vault ejects one item at a time after unlocking): 0.3-10.7 ms per item on the server (cold; an item type's first pickup runs vanilla's inventory_changed and recipe-unlock checks, an iron ingot the dearest), printed by `puzzleEndToEnd*` as `pickups`. Our own work (the rune lighting, the vault's wake, the GENERATE_LOOT grant) all lands on the unlock tick, never on a pickup tick.
- **Stored:** the panel (its cells, face, code and vaults) is kept on every chunk holding one of its cells (`ModAttachments.RUNE_PANELS`), written at generation; pre-carved runes go into the generating chunk's rune list.
- **Breaking in:** vault blocks are vanilla's (strength 50, drop nothing, hold nothing); mining one gains nothing. Breaking a panel block clears its rune, like any carving. The panel is its positions, not its blocks: any full block put back in a cell takes the rune and counts (a slab there takes no rune, so the panel stays unsolved; checked by a one-off test with planks, diamond, glass and sandstone). Another relic's code, or the same relic's other-size code, never opens it (one-off test, three other relics).
- **Open (owner, 2026-12-06):** whether shreds show runes too, and how, needs thought; until then shreds show none and only the whole map has the code.

What a vault is for (owner): one great prize, then a bit of other goodies and armour; the place you go for new totems or great gems, not a treasure room. The prize is the pedestal (a totem statue or a top weapon, 50/50); the chests add a fair totem chance, a loose gem with Infused Gems, and a few goodies. No armour or weapons in the chests: the stands and the pedestal carry those.

Vault loot, per vault (named vaults) or chest (crypt vaults) (tables written by `mods/bubbas_totems_artifacts/tools-local/make_relic_loot.py`, which also writes the six prime weapon tables and the three gem tables):

| | Treasure rolls | Shred rolls | Totem chance | Rare chance | Gem chance (Infused Gems) |
|---|---|---|---|---|---|
| Grand | 4-6 (diamonds 1-2, books enchanted 25-39) | 0-1 | 30 % | 25 % | 50 %, infusion 3-4, tier 2-3 |
| Small | 3-5 (diamond 1, books enchanted 15-30) | 0-1 | 25 % | 10 % | 75 %, infusion 2-3, tier 1-2 |
| Crypt | 2-4 | 0-1 | 15 % | none | 50 %, infusion 2-3, tier 1-2 |

Treasure pool: gold 1-4, iron 2-5, emerald 1-4, diamond, lapis 2-8, bottles o' enchanting 1-3, a golden apple, a name tag, an enchanted book. Whole vault (expected, all chests, pedestal included) next to vanilla, from the tables:

| | Item stacks | Diamonds | Gold | Iron | Emeralds | Totems (chest + pedestal) | Gems | Shreds |
|---|---|---|---|---|---|---|---|---|
| Grand vault (2 chests) | 12 | 1.8 | 4.5 | 5.3 | 3.8 | 0.6 + 0.5 | 1.0 | 1 |
| Small vault (1 chest) | 5 | 0.3 | 1.9 | 2.2 | 1.6 | 0.25 + 0.5 | 0.75 | 0.5 |
| Crypt vault (1 chest) | 4 | 0.2 | 1.4 | 1.7 | 1.2 | 0.15 + 0.5 | 0.5 | 0.5 |
| Vanilla End City (2 chests) | 8 | 2.0 | 6.1 | 5.4 | 0.7 | | | |
| Vanilla desert pyramid (4 chests) | 28 | 0.5 | 3.3 | 2.2 | 1.5 | | | |
| Vanilla buried treasure | 13 | 1.0 | 4.6 | 9.3 | 4.0 | | | |

- **Totem weights** (the same in every vault kind): Keeping, Gathering, Fortification, Growth, Seeking, Herding, Clear Skies 3 each; North Wind, Warding and Grave Talisman 2; the Beginning and the End 1 (out of 29).
- **Rare:** enchanted golden apple, a netherite scrap, totem of undying, Pigstep, heart of the sea.
- **Infused Gems:** `loot_table/relic_vault/gem_<kind>.json` (one loose gem by `random_gem`) rolled into each vault's or vault chest's drops at open time (`LootTableEvents.MODIFY_DROPS`, `RelicLoot.vaultGem`).

## Noble crypt vaults (no hard dependency either way)

- Reworked Mobs has `api/Crypts` (stable, add-don't-change): `setNobleAttachment(...)`, `attachments(piece)`, `placeDisplay`, `placeStuckDisplay`, `placeSittingSleeper`. `CryptYardStructure` and `GraveyardCommand.build` add whatever the attachment returns; nothing is registered unless Totems & Artifacts is loaded. `CryptYardPiece` has `seed()` and `nobleFarWall()`.
- Totems & Artifacts registers the attachment through its `SleeperHook` (only when Reworked Mobs is loaded): 35 % of noble crypts (rolled from the crypt's seed) get a crypt vault, its stair starting just behind the crypt's far wall, between the two family chests.
- Crypt vaults are **unnamed** (owner, 2026-12-18: fine as is): no map leads there, so each name keeps exactly one place, and with no map to read a code from they have no rune panel; their chests are plain chests, free to loot.

## Entering a vault: Dig Here

- Advancement `relic_vault` ("Dig Here") is vanilla's `minecraft:location` trigger (once a second per player) with the player condition `bubbas_totems_artifacts:in_relic_vault` (`relic/InRelicVault`, a loot condition): the player stands in the room of a `RelicVaultPiece` (`RelicVaultPiece.room()`, past the door), found through the structures referenced by the player's chunk, the way vanilla's structure predicate reads them. So it counts a named vault and a crypt vault alike; a crypt vault is a piece of Reworked Mobs' `crypt_yard`, which a `structures` predicate on `relic_vault` never matched.
- Not vanilla, and why: vanilla's location predicate matches a structure, not one piece of it; the condition reads vanilla's own structure references.
- Tests: `puzzleEndToEnd*` (a named vault built as worldgen builds it, the start and references recorded) and `nobleCryptGetsVaultBehindItsWall` (the stair top doesn't count, the room does).

## Commands (op)

- `/bubbas_totems_artifacts relic_map <name> <4|9>`: the finished map for that relic.
- `/bubbas_totems_artifacts relic_shred <name> <4|9> <count>`: a shred.
- `/bubbas_totems_artifacts relic_vault <small|grand|crypt>`: builds a vault with its door at the player's feet (room to the south), recorded as a `relic_vault` structure (`BuiltStructures.record`), so advancements and structure lookups see it as they see a generated one.

## Code

Package `relic/`: `RelicNames`, `RelicRunes`, `RunePanel`, `RelicShred` (component), `RelicMapShredItem`, `RelicMaps`, `RelicShredRecipe`, `RelicShredFunction`, `RelicMapFunction`, `RelicSites`, `RelicVaultPlacement`, `RelicVaultStructure`, `RelicVaultPiece`, `RelicLoot`, `RelicTuning`, `RelicCommand`, `Relics` (wiring). All numbers in `RelicTuning` (and the loot script).
