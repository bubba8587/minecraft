<!-- dte:C2 -->
<!-- covers: datapacks/bubbas_extra_recipes/*, resourcepacks/bubbas_extra_recipes/* -->
# Bubba's Extra Recipes (spec)

**Status: built** (datapack 1.1.0, 15 recipes). The core recipe datapack: the owner's own recipe set, on 26.3. Player pages: `player-docs/Projects/Bubba's Extra Recipes/` (overview, Recipe List, The Glider, Synthetic Diamond Ore, Extra Recipes Companion Mod), updated whenever a recipe changes.

## Rules

- **Own namespace,** `bubbas_extra_recipes`, so it never replaces a vanilla recipe by file name.
- **No saddle recipe:** vanilla has its own (since 1.21.6), and the owner chose vanilla's.
- **No elytra recipe:** that recipe makes the Glider in the companion mod (`specs/extra-recipes-mod.md`).
- **New recipes only:** every recipe was checked against vanilla 26.3 data; none has a vanilla recipe of the same type.
- **Names and lore** on results (`minecraft:item_name`, `minecraft:lore`) are plain-string text components.
- **Pack format:** `pack.mcmeta` targets data pack format 121 (26.3). Bump with each Minecraft release.

## Recipes

Block blasting recipes use 200 ticks and 0.1 XP unless the table says otherwise. What unlocks each one in the recipe book: `specs/build.md`, "Recipe book unlocks".

| File | Type | Ingredients | Result | Time, XP | Notes |
|---|---|---|---|---|---|
| `bamboo_paper` | shaped | 3 bamboo in a row | 2 paper named "Bamboo Paper", green tint | | see Bamboo Paper below |
| `blackdye` | shapeless | 1 coal or charcoal | 1 black dye | | |
| `calcite2gunpowder` | shapeless | 1 calcite + 2 coal or charcoal + 2 sulfur spikes | 6 gunpowder | | see Gunpowder below |
| `charcoal_block` | shapeless | 9 charcoal | 1 coal block named "Charcoal Block" | | owner: keeps its name |
| `mud2clay` | shapeless | 1 mud + 1 sand or red sand | 4 clay balls | | see below |
| `sand2redsand` | shaped | 8 sand around 1 iron nugget | 8 red sand | | shaped like dyeing |
| `trident` | shaped | 3 prismarine shards on top; prismarine crystal, stick, crystal on each of the two rows below | 1 trident | | owner: kept, tridents are too rare otherwise |
| `blast2sand` | blasting | gravel or glass | sand | 200, 0 | |
| `cobble2gravel` | blasting | cobblestone | gravel | 200, 0 | |
| `ironnugget` | blasting | stone | iron nugget | 500, 0.1 | |
| `bone2calcite` | blasting | bone block | calcite | 200, 0.1 | |
| `deepslate2tuff` | blasting | cobbled deepslate | tuff | 200, 0.1 | vanilla's cobbled deepslate → deepslate is smelting, so the two never compete |
| `basalt2smooth` | blasting | basalt | smooth basalt | 200, 0.1 | vanilla already smelts this in a furnace; this adds the blast furnace route |
| `blast2diamond` | blasting | coal block | deepslate diamond ore named "Synthetic Diamond Ore" | 4000, 5 | see Synthetic Diamond Ore below |
| `orgglo` | smoking | glow berries, glow lichen or glow ink sac | glowstone dust named "Organic Glowstone Dust" | 200, 0.1 | |
| `rotleather` | smoking | rotten flesh | leather, lore "Cured zombie flesh. Gross..." | 300, 0.1 | owner: 0.1 XP, lore kept |

**Quartz from stone moved to the companion mod (owner, 2026-11-24):** the datapack's `blast_quartz` (andesite, diorite or granite → 1 nether quartz) is gone: with vanilla's diorite, andesite and granite recipes it made an endless quartz loop from a few blocks (owner, 2026-11-30). The mod blasts it into Quartz Shards instead, 4 to a quartz, as many as the stone cost in quartz (`specs/extra-recipes-mod.md`). Datapack-only players have no stone-to-quartz recipe.

Owner: Organic Glowstone Dust, black dye, sand, gravel and iron nugget stay as originally written.

### Clay, red sand, calcite, tuff, smooth basalt

Recipes for blocks that are otherwise scarce or non-renewable (owner's additions in 1.1.0).

- **What counts as renewable** (owner, 2026-11-24): trades and barters don't count.
- **Renewable is welcome when it takes sensible effort and inputs** (owner, 2026-11-30): a lava generator that has to be mined is fine; a loop that runs by itself on a handful of blocks (autocrafters and blast furnaces) and makes something from nothing is not. So no crafting loop may gain: every crafted stone blasts back into exactly the quartz it cost, and any change to the shard recipes keeps each loop at break-even or a loss. Quartz (and with it diorite, andesite and granite) is renewable through netherrack, which comes from World Tweaks' generator.
- **Left non-renewable on purpose** (owner, 2026-11-30, "closes renewability for now"): lapis, gilded blackstone, sponge, horse armor, bells, and structure loot (elytra, heart of the sea, heavy core, echo shards, loot-only discs, patterns and sherds).

- `mud2clay` is generous on purpose (4 balls, a full clay block's worth): clay is already renewable in vanilla (mud dries over pointed dripstone), and sand is renewable through `blast2sand`.
- Its sand choice is an explicit list, not `#minecraft:sand`, because that tag includes suspicious sand.

### Gunpowder

A renewable route to gunpowder that needs no creepers (owner, 2026-11-30), since Reworked Mobs turns random creeper spawns off (`specs/creepers/README.md`). Real gunpowder is saltpeter, charcoal and sulfur; calcite stands in for the saltpeter, so bones go through the blast furnace first (`bone2calcite`).

- Coal or charcoal, in any mix, as in vanilla's fire charge.
- Numbers next to vanilla's:
  - 1 calcite is 1 bone block, which is 3 bones: 0.5 bone per gunpowder. A creeper drops 0 to 2 (average 1).
  - 3 gunpowder per sulfur spike, and spikes are the limit. In vanilla 26.3 a spike hanging under a sulfur block regrows about once every 5 in-game days (`SpeleothemBlock` `AVERAGE_DAYS_PER_GROWTH`; sulfur spikes grow to 2 long, no water needed), so a 30-column spike farm makes about 54 gunpowder an hour while a player is nearby. A vanilla creeper farm makes far more.
  - One craft is 18 rockets (1 gunpowder + 1 paper makes 3) or 1.2 TNT.

### Bamboo Paper

- Keeps its own name (owner) and carries a green tint in `custom_model_data.colors[0]` (0xD8F0C0).
- The companion resource pack `resourcepacks/bubbas_extra_recipes` overrides vanilla's paper item definition with a `custom_model_data` tint whose default is white. So:
  - ordinary paper is unchanged;
  - the tint works on top of any paper texture (16x or 32x);
  - players without the resource pack just see paper.
- No new texture files.

### Synthetic Diamond Ore

- The `blast2diamond` result carries `minecraft:block_state {synthetic:"true"}`.
- With the companion mod, placed ore uses its own loot table: 25 % one diamond, no Fortune, no XP (`specs/extra-recipes-mod.md`).
- Without the mod the component is ignored and the ore mines like natural ore.

## Tests

- Loads clean in `tools/packload.py`.
- PackTest functions in `data/bubbas_extra_recipes/test/` run the five 1.1.0 block recipes and gunpowder end to end: a powered crafter for the crafting ones (gunpowder with charcoal, and with coal and charcoal mixed), a fuelled blast furnace for the blasting ones, and suspicious sand refused for clay.
- `mods/packcheck` game tests look up, match and assemble each recipe, with a client screenshot of the results (`specs/pack-testing.md`).
