<!-- dte:C7 -->
<!-- covers: mods/bubbas_reworked_mining/*, docs/research/mining-nodrop-* -->
# Bubba's Reworked Mining (spec)

**Status: built** (mod 0.1.0, not released): the curve for every vanilla tool, stronger Efficiency and Unbreaking, rare finds, True Unbreaking, the quartz set. Numbers are first-pass, for the owner to tune by playing. Every number is in `MiningTuning`. **(builder)** marks the builder's own choices; the owner may change any of them.

Mod id `bubbas_reworked_mining`. Owner's design: "really just establishing a curve here and making enchantments (& gems) very worthwhile, such that you can go from 'tough' to 'highly powered machine' and get a real sense of progression." Slow the early game **a bit**, and the midgame **a lot**, through deepslate.

## Prior art

Nothing on 26.3 does this. The nearest mods go the other way (Deepslate Tweaks: deepslate as fast as stone) or rework tool tiers with new materials (Spelunkery, Harry's Armor and Tools, First Steps; none on 26.3). Nothing to build on, so it's built here, mostly from data (tool components, enchantment JSON, loot modifiers) where 26.3 allows.

## The curve (owner, 2026-11-29)

The curve is **derived from the owner's rules below**, not tuned cell by cell. Each rule says which numbers it fixes; what's left are four feel numbers (the plateaus and iron's share), the only things to tune by playing. `MiningMilestoneGameTest.curveFollowsTheOwnersRules` checks the rules on every table block, so a change to the numbers can't break them.

**Owner's rules** (each was restated after an agent broke it; keep all of them):
1. **Diamond mines at vanilla speed on every block**, deepslate included. (2026-11-22 targets; 2026-11-29: "diamond and netherite weren't supposed to slow down".)
2. **Netherite is faster than vanilla**: 1.2x on stone and deepslate, 1.1x elsewhere (the 2026-11-22 numbers).
3. **Everything below iron keeps vanilla's strength relative to iron and to each other** ("don't change vanilla relative strength" means the pre-iron tools relative to iron, 2026-11-29). So wood, gold, stone, copper, a bare hand, a non-tool item and a tool on a block it isn't made for all take the same multiple of vanilla's time on a given block: the **plateau**. Gold keeps its vanilla speed bump over its peers ("akin to but not exactly vanilla" is satisfied by keeping vanilla's ratio).
4. **Iron sits between the plateau and diamond**: it takes a share of the plateau's extra time.
5. **Drops follow vanilla's harvest rules**, whatever the speed, and a tool too weak to harvest a block gets the same multiplier as everything else on its rung; vanilla's own /100 for a too-weak tool stays. So vanilla's ordering always holds: a wrong or weaker tool is never faster, and "drops nothing" is never quicker than "drops". No floors or special cases.
6. **Slow the game down and separate out deepslate** ("take vanilla, slow it down, in a smooth fashion, with deepslate smoothly hit harder... not hit any particular target number. Sensibility and feel are priority"): the plateau is a little over 1 on soft blocks, more on the stone layer, much more on deepslate; and not extreme at the bottom (2026-11-29: an exponential ramp that made bare hands and wood on deepslate take minutes was "definitely too extreme").
7. Efficiency and Unbreaking are stronger (2026-11-22). Extra durability wear on deepslate (2026-11-29), how it falls on materials left to the builder.

**The four feel numbers** (`MiningTuning`; builder's values, the owner's to tune):

| Plateau: times vanilla's time below iron | Value | Iron (75 % of the extra) |
|---|---|---|
| Soft blocks: dirt, wood, crafted stone, obsidian, the Nether (`SOFT_PLATEAU`) | 1.3 | 1.225 |
| Stone layer and its ores, `harsh_stone` (`STONE_PLATEAU`) | 1.6 | 1.45 |
| Deepslate and its ores, `harsh_deepslate` (`DEEPSLATE_PLATEAU`) | 3.2 | 2.65 |

Iron's share `IRON.share` 0.75 (quartz the same). Formula: time = vanilla time x (1 + (plateau - 1) x share); share 1 below iron, 0.75 iron, 0 diamond; netherite 0 then its bonus.

- **What it comes to:** generated from the code by `python3 tools/report.py mining curve` (about 20 s), which rewrites the block below. Run it after any change to `MiningTuning` or the tags, and read the "times vanilla's time" table before showing the owner anything.

<!-- report:mining-curve -->
Seconds per block on the ground, no Efficiency or Haste; vanilla's in brackets. "no drop": the block drops nothing, as in vanilla.

| Block | Hand | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| Dirt | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) | 1 (0.75) |
| Oak Log | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) | 3.9 (3) |
| Stone | 12.05 (7.5) no drop | 1.8 (1.15) | 0.3 (0.2) | 0.9 (0.6) | 0.75 (0.45) | 0.55 (0.4) | 0.55 (0.4) | 0.3 (0.3) | 0.25 (0.25) |
| Cobblestone | 16 (10) no drop | 2.4 (1.5) | 0.4 (0.25) | 1.2 (0.75) | 1 (0.6) | 0.75 (0.5) | 0.75 (0.5) | 0.4 (0.4) | 0.3 (0.35) |
| Deepslate | 48.05 (15) no drop | 7.2 (2.25) | 1.2 (0.4) | 3.6 (1.15) | 2.9 (0.9) | 2 (0.75) | 2 (0.75) | 0.6 (0.6) | 0.45 (0.5) |
| Cobbled Deepslate | 56 (17.5) no drop | 8.4 (2.65) | 1.45 (0.45) | 4.2 (1.35) | 3.4 (1.05) | 2.35 (0.9) | 2.35 (0.9) | 0.7 (0.7) | 0.5 (0.6) |
| Iron Ore | 24.05 (15) no drop | 12.05 (7.5) no drop | 2 (1.25) no drop | 1.8 (1.15) | 1.45 (0.9) | 1.1 (0.75) | 1.1 (0.75) | 0.6 (0.6) | 0.45 (0.5) |
| Deepslate Iron Ore | 72 (22.5) no drop | 36 (11.25) no drop | 6.05 (1.9) no drop | 5.4 (1.7) | 4.35 (1.35) | 3 (1.15) | 3 (1.15) | 0.85 (0.85) | 0.65 (0.75) |
| Gold Ore | 24.05 (15) no drop | 12.05 (7.5) no drop | 2 (1.25) no drop | 6.05 (3.75) no drop | 4.85 (3.05) no drop | 1.1 (0.75) | 1.1 (0.75) | 0.6 (0.6) | 0.45 (0.5) |
| Deepslate Gold Ore | 72 (22.5) no drop | 36 (11.25) no drop | 6.05 (1.9) no drop | 18 (5.65) no drop | 14.45 (4.5) no drop | 3 (1.15) | 3 (1.15) | 0.85 (0.85) | 0.65 (0.75) |
| Diamond Ore | 24.05 (15) no drop | 12.05 (7.5) no drop | 2 (1.25) no drop | 6.05 (3.75) no drop | 4.85 (3.05) no drop | 1.1 (0.75) | 1.1 (0.75) | 0.6 (0.6) | 0.45 (0.5) |
| Deepslate Diamond Ore | 72 (22.5) no drop | 36 (11.25) no drop | 6.05 (1.9) no drop | 18 (5.65) no drop | 14.45 (4.5) no drop | 3 (1.15) | 3 (1.15) | 0.85 (0.85) | 0.65 (0.75) |
| Redstone Ore | 24.05 (15) no drop | 12.05 (7.5) no drop | 2 (1.25) no drop | 6.05 (3.75) no drop | 4.85 (3.05) no drop | 1.1 (0.75) | 1.1 (0.75) | 0.6 (0.6) | 0.45 (0.5) |
| Netherrack | 2.6 (2) no drop | 0.4 (0.3) | 0.1 (0.05) | 0.2 (0.15) | 0.2 (0.15) | 0.1 (0.1) | 0.15 (0.1) | 0.1 (0.1) | 0.1 (0.1) |
| Obsidian | 325 (250) no drop | 162.5 (125) no drop | 27.1 (20.85) no drop | 81.25 (62.5) no drop | 65 (50) no drop | 51.05 (41.7) no drop | 51.05 (41.7) no drop | 9.4 (9.4) | 7.6 (8.35) |
| Block of Iron | 32.5 (25) no drop | 16.25 (12.5) no drop | 2.75 (2.1) no drop | 2.45 (1.9) | 1.95 (1.5) | 1.55 (1.25) | 1.55 (1.25) | 0.95 (0.95) | 0.8 (0.85) |
| Ancient Debris | 195.05 (150) no drop | 97.55 (75) no drop | 16.25 (12.5) no drop | 48.8 (37.5) no drop | 39 (30) no drop | 30.65 (25) no drop | 30.65 (25) no drop | 5.65 (5.65) | 4.55 (5) |

Times vanilla's time (x1 = vanilla, above 1 = slower).

| Block | Hand | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| Dirt | x1.33 | x1.33 | x1.33 | x1.33 | x1.33 | x1.33 | x1.33 | x1.33 | x1.33 |
| Oak Log | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 |
| Stone | x1.61 | x1.57 | x1.5 | x1.5 | x1.67 | x1.38 | x1.38 | x1 | x1 |
| Cobblestone | x1.6 | x1.6 | x1.6 | x1.6 | x1.67 | x1.5 | x1.5 | x1 | x0.86 |
| Deepslate | x3.2 | x3.2 | x3 | x3.13 | x3.22 | x2.67 | x2.67 | x1 | x0.9 |
| Cobbled Deepslate | x3.2 | x3.17 | x3.22 | x3.11 | x3.24 | x2.61 | x2.61 | x1 | x0.83 |
| Iron Ore | x1.6 | x1.61 | x1.6 | x1.57 | x1.61 | x1.47 | x1.47 | x1 | x0.9 |
| Deepslate Iron Ore | x3.2 | x3.2 | x3.18 | x3.18 | x3.22 | x2.61 | x2.61 | x1 | x0.87 |
| Gold Ore | x1.6 | x1.61 | x1.6 | x1.61 | x1.59 | x1.47 | x1.47 | x1 | x0.9 |
| Deepslate Gold Ore | x3.2 | x3.2 | x3.18 | x3.19 | x3.21 | x2.61 | x2.61 | x1 | x0.87 |
| Diamond Ore | x1.6 | x1.61 | x1.6 | x1.61 | x1.59 | x1.47 | x1.47 | x1 | x0.9 |
| Deepslate Diamond Ore | x3.2 | x3.2 | x3.18 | x3.19 | x3.21 | x2.61 | x2.61 | x1 | x0.87 |
| Redstone Ore | x1.6 | x1.61 | x1.6 | x1.61 | x1.59 | x1.47 | x1.47 | x1 | x0.9 |
| Netherrack | x1.3 | x1.33 | x2 | x1.33 | x1.33 | x1 | x1.5 | x1 | x1 |
| Obsidian | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.22 | x1.22 | x1 | x0.91 |
| Block of Iron | x1.3 | x1.3 | x1.31 | x1.29 | x1.3 | x1.24 | x1.24 | x1 | x0.94 |
| Ancient Debris | x1.3 | x1.3 | x1.3 | x1.3 | x1.3 | x1.23 | x1.23 | x1 | x0.91 |

Efficiency: seconds per block, vanilla's in brackets.

| Tool on block | None | Eff 1 | Eff 2 | Eff 3 | Eff 4 | Eff 5 |
|---|---|---|---|---|---|---|
| Iron Pickaxe on Stone | 0.55 (0.4) | 0.35 (0.3) | 0.25 (0.25) | 0.2 (0.15) | 0.15 (0.1) | 0.1 (0.1) |
| Iron Pickaxe on Deepslate | 2 (0.75) | 1.25 (0.6) | 0.9 (0.45) | 0.65 (0.3) | 0.5 (0.2) | 0.35 (0.15) |
| Diamond Pickaxe on Stone | 0.3 (0.3) | 0.2 (0.25) | 0.15 (0.2) | 0.1 (0.15) | 0.1 (0.1) | 0.05 (0.1) |
| Diamond Pickaxe on Deepslate | 0.6 (0.6) | 0.4 (0.45) | 0.25 (0.35) | 0.2 (0.25) | 0.15 (0.2) | 0.1 (0.15) |
| Netherite Pickaxe on Stone | 0.25 (0.25) | 0.15 (0.25) | 0.1 (0.2) | 0.1 (0.15) | 0.05 (0.1) | 0.05 (0.1) |
| Netherite Pickaxe on Deepslate | 0.45 (0.5) | 0.3 (0.45) | 0.2 (0.35) | 0.15 (0.25) | 0.1 (0.2) | 0.1 (0.15) |
<!-- /report:mining-curve -->

- **Wear:** 1 per stone block (vanilla); per deepslate block 2 for every tier below diamond, 1 for diamond and netherite.
- **Efficiency** multiplies a tiered tool's speed (x1.6, 2.3, 3.2, 4.3, 5.75 at I-V) instead of vanilla's flat bonus. **Quartz** is iron on the curve, plus 1.6x on Nether blocks.
- **Bare hands** are on the plateau (rule 3): logs and dirt 1.3x vanilla's time, stone 1.6x, deepslate 3.2x (all no-drop where vanilla is).
- Tools in no tier tag (other mods') stay exactly vanilla.
- **History:** 2026-11-22 hand-tuned per-material factors (wood 0.33/0.10, stone 0.67/0.125, iron 1/0.40, netherite 1.2) and per-material wear; 2026-11-29: a "vanilla x0.5" no-drop rule (dropped: no-drop came out quicker than drops in deepslate), a same-for-every-material slowdown (reverted: slowed diamond and netherite), an exponential rank ramp (too extreme at the bottom), an additive ramp (still too extreme for hand and wood), then this plateau curve.

## Rare finds in plain stone (owner, 2026-11-22)

- **Stone-type blocks** (stone, granite, diorite, andesite, tuff) sometimes drop a find at very low odds: iron or gold nuggets (1-3) most of the time, rarely lapis, very rarely an emerald.
- **Deepslate:** slightly better odds, with a tiny chance of a diamond.
- **Placed blocks count the same as natural ones** (owner). So placing and re-mining stone farms finds at the tuned odds (0.5 % bare, 4 % with Fortune III); the owner accepted that.
- **Fortune raises the odds gently** (owner): each level doubles the chance (vanilla's `table_bonus` loot condition, as gravel's flint uses), so Fortune III makes finds noticeable but still rare.
- Silk Touch gives the block, never a find.
- **(builder)** Explosions can give finds, at the no-Fortune odds.

Numbers (`MiningTuning`):

- Find chance per block at Fortune 0/I/II/III: stone-type 0.5 %, 1 %, 2 %, 4 %; deepslate 0.8 %, 1.6 %, 3.2 %, 6.4 %.
- Find weights, stone-type: iron nugget 60, gold nugget 30, lapis 7, emerald 3.
- Find weights, deepslate: iron nugget 50, gold nugget 35, lapis 10, emerald 4, diamond 1. A bare pickaxe finds a diamond about once per 12,500 deepslate blocks.

## True Unbreaking (owner, 2026-11-22)

- A new enchantment, max level I: **the item never loses durability**.
- Works on anything with durability (tools, weapons, armor, elytra, the Glider, shields). Applied at an anvil.
- Can't combine with Mending (pointless together), nor with World Tweaks' Parasitic (an undamageable item never bites). Plain Unbreaking stays, stronger, as the everyday route.
- **Found only, rare:** as an enchanted book in chest loot. Never from the enchanting table or villagers, and never as a random enchantment on loot. Shows as a normal enchantment name.
- Book chance per chest:

| Chest | Chance |
|---|---|
| Ancient city | 4 % |
| End city treasure | 3 % |
| Bastion treasure | 5 % |
| Ominous trial vault, rare pool (`trial_chambers/reward_ominous_rare`) | 5 % |
| Reworked Mobs' noble crypt (`chests/crypt_noble`) | 20 % (owner: its main source) |

- Anvil cost 8, weight 1.

## Quartz tools and armor (owner, 2026-11-22)

Owner: a full quartz set "for use in the nether". These are new items (B15 only limits new blocks).

- **Quartz Sword, Shovel, Pickaxe, Axe, Hoe, Helmet, Chestplate, Leggings and Boots.**
- **Crafting (builder):** vanilla's iron shapes with **nether quartz** where the iron ingots go (sticks as usual), so a pickaxe costs 3 quartz (owner, 2026-11-24: blocks of quartz didn't feel right). Repaired at an anvil with nether quartz. Tag `bubbas_reworked_mining:quartz_tool_materials` (crafting and repair).
- **Iron level** (owner: "roughly iron/copper level"):
  - They harvest what iron harvests (so they mine diamond ore) and mine deepslate like iron: slow, with heavy wear.
  - **Ancient debris needs diamond** (owner), so quartz doesn't skip netherite progression.
  - Damage and attack speed are iron's. Armor protects like iron, lasts a little less, and sounds like iron when put on.
- **Faster on the Nether's natural blocks** (owner), 1.6x **(builder)**. Tag `bubbas_reworked_mining:nether_blocks` **(builder)**: netherrack, nether bricks (plain, cracked, chiseled, red) and the nether brick fence, slab, stairs and wall, basalt (plain, polished, smooth), blackstone and gilded blackstone, soul sand and soil, both nyliums, magma, both wart blocks, glowstone, shroomlight, nether quartz and gold ore, crimson and warped stems and hyphae (stripped too), bone blocks. Ancient debris and obsidian are left out.
- **Lava fishing treasure:** with World Tweaks, one piece of quartz gear (any of the nine, 0 to 25 % worn, enchanted as at a level 30 table) is a weight-2 entry in both lava treasure tables (`MiningLoot`, `LAVA_FISHING_TREASURE`, `LAVA_FISHING_QUARTZ_GEAR_*` in `MiningTuning`; World Tweaks `specs/world-tweaks/lava-fishing.md`).
- **Look** (owner: "a sick white look"): bright quartz white with faint rose-grey veins, vanilla-styled, at 16x and 32x (B16; 32x recoloured from Faithful 32x's iron gear, shipped in the combined "Bubba's Mods 32x" pack). Agent-made until a person redoes it (`docs/art-todo.md`).
- **Creative tabs:** the tools right after the iron tools, the armor right after the iron boots.
- No new tooltip lines.
- **Prior art:** Quartz Tools (fatlard1993, MIT, on 26.3) has smooth-quartz tools but no armor and no Nether bonus. Ours is built here because quartz has to sit on this mod's curve; its code can be read, and reused with credit since it's MIT.

### Quartz numbers (MiningTuning)

- `QUARTZ` tier: stone 1.0, deepslate 0.40, other 1.0, **Nether 1.6**, wear 1 on stone and 3 on deepslate (iron's).
- Tools **(builder):** durability 220 (copper 190, iron 250), speed 6 and damage bonus +2 (iron's), enchantability 14 (iron's). Per-tool damage and attack speed are iron's.
- Armor **(builder):** durability multiplier 13 (copper 11, iron 15), so helmet 143, chestplate 208, leggings 195, boots 169. Protection 2/6/5/2 (iron's), toughness 0, enchantability 9 (iron's).

## Builder's choices (owner may want to look)

- **Efficiency is a multiplier** (x5.75 at V) instead of vanilla's flat +26: a flat bonus would erase the slowdown at every level. It applies to every tiered tool on every block it's meant for, harvesting or not.
- **Which blocks are "stone" and "deepslate"** (block tags `bubbas_reworked_mining:harsh_stone` / `harsh_deepslate`):
  - stone: stone, cobblestone, mossy cobblestone, granite, diorite, andesite, tuff, infested stone and cobblestone, and the 8 stone ores;
  - deepslate: deepslate, cobbled deepslate, infested deepslate and the 8 deepslate ores;
  - crafted variants (bricks, polished, tiles, slabs) use the gentle "other" factor.
- **Which blocks give finds:** stone, granite, diorite, andesite, tuff and deepslate. Not cobblestone, calcite or the ores.
- **Which tools are on the curve:** the vanilla pickaxe, axe, shovel, hoe and sword of each tier, through item tags `bubbas_reworked_mining:tier/<wood|stone|copper|iron|gold|diamond|netherite|quartz>`. Other mods' tools stay vanilla unless a datapack adds them to a tier tag. Swords keep vanilla wear (2 per block); spears, shears and maces aren't on the curve.
- **Unbreaking on armor** gets the same extra roll as tools (the owner said Unbreaking is stronger; armor wasn't singled out).
- **True Unbreaking chest list and odds** (table above; the noble crypt 20 % is the owner's). Fabricator offices don't have it.
- **Explosions give finds** at no-Fortune odds.
- **Quartz:** the recipe, Nether speed 1.6x and block list, durability between copper and iron.
- **No armor trims on quartz armor:** none on the item icons (vanilla needs a per-item trim model) and none when worn (the armor isn't in `#minecraft:trimmable_armor`). Easy to add if the owner wants it.
- **Quartz art:** vanilla iron's silhouettes and shading bands, recoloured to quartz white with veins; the armor icons get a second marbling step after the recolour so they show the same veins as the worn layers (script `mods/bubbas_reworked_mining/tools-local/make_quartz_textures.py`, listed in `docs/art-todo.md`). For the tools, the script maps iron's near-black outline and dark inner edge to a soft warm grey outline (132,122,121) and the quartz shadow tone (190,179,174) at 16x and 32x, so the heads read white beside iron's.

## How it's built

- **Speed:** a mixin on `Player.getDestroySpeed` divides the held item's speed by its slowdown on the block (`MiningCurve.speed`, `slowdown(share, state)`; a bare hand, non-tool or wrong tool uses `HAND_SHARE`), multiplies a tiered tool's by the Efficiency multiplier and netherite's or quartz's bonus, and takes vanilla's flat Efficiency modifier (`minecraft:enchantment.efficiency/mainhand` on `mining_efficiency`) back out for tiered tools.
  - Haste, Mining Fatigue, `block_break_speed` (gems), water and air apply after it, as in vanilla.
  - It runs on both sides, and both sides read only synced data (tags, components).
  - Like vanilla's Efficiency, the curve leaves the speed alone when the tool isn't meant for the block (speed 1, the hand's).
- **Wear:** a mixin on `Item.mineBlock` replaces a tiered tool's damage-per-block (when it is 1) with `STONE_WEAR` / the tier's `deepslateWear` on harsh blocks. It still goes through `hurtAndBreak`, so Unbreaking rolls for every point.
- **Harvest rules are vanilla's:** the mod adds nothing to any `incorrect_for_*` tag.
- **Stronger Unbreaking:** Fabric `EnchantmentEvents.MODIFY_WITH_LOOKUP` appends a second `remove_binomial` item-damage effect to vanilla Unbreaking. Vanilla's file is untouched.
- **True Unbreaking:** data, `data/bubbas_reworked_mining/enchantment/true_unbreaking.json` (`minecraft:set` item damage to 0, `exclusive_set` `#bubbas_reworked_mining:exclusive_set/true_unbreaking`: Mending and World Tweaks' Parasitic; in no other enchantment tag).
- **Finds and books:** `LootTableEvents.MODIFY` adds one pool per table (skipped when a datapack replaced the table). The find pool's conditions: not `minecraft:tool/can_silk_touch`, `survives_explosion`, and a `table_bonus` on Fortune.
- **No block states changed**, so the mod changes no vanilla block. The quartz items still make Fabric's registry sync require the mod on both sides.

## Tests

- **Core** (`BubbasReworkedMiningCoreGameTest`, every build):
  - `curveSlowsDeepslateAndEfficiencyMultiplies`: the curve (iron's deepslate/stone ratio, wood vs diamond on stone and planks = the plateau, diamond exactly vanilla on stone and deepslate, a bare hand on a log and a stick on stone on the plateau) and the Efficiency V multiplier reach `Player.getDestroySpeed`. A wooden axe beats a fist on a log, and short grass still breaks instantly by hand (`getDestroyProgress >= 1`).
  - `findsFromStoneButNotWithSilkTouch`: 500 breaks with Fortune III give finds; Silk Touch gives none.
  - `unbreakingStrongerAndTrueUnbreakingIsTotal`: Unbreaking III takes clearly less damage than vanilla's quarter. True Unbreaking takes zero damage on an elytra, is incompatible with Mending and Parasitic, and is in none of the enchanting table, tradeable or random-loot tags.
  - `quartzIsIronLevelAndFasterInTheNether`: quartz on netherrack is `QUARTZ_NETHER_SPEED` x iron; on deepslate it equals iron; no ancient debris; harvests diamond ore; in `#pickaxes` and `#chest_armor`.
- **Milestone** (`MiningMilestoneGameTest`): `deepslateWearsToolsAndHarvestRulesAreVanilla`: iron wear on deepslate and on stone; wood and gold harvest deepslate, copper doesn't harvest gold ore (all vanilla). `trueUnbreakingInChests`: every loaded `TRUE_UNBREAKING_LOOT` table holds a True Unbreaking book entry at its tuned chance (structure, no rolling); True Unbreaking takes zero damage on armor.
- **Client part `quartz`** (`-PclientTests=quartz`), each at 16x and 32x:
  - two armor stands (quartz next to iron) with pickaxes;
  - the quartz pickaxe and sword held in first person, with the whole set in the hotbar;
  - the player wearing the set in third person.

  Checked by eye: textures load (no missing-texture checkerboard), the quartz armor is clearly whiter than iron with soft veins, the tool heads read white beside iron's, and the 32x pack switches on. Items held by armor stands render dark for iron and quartz alike (lighting, not the texture).

## Milestone test objectives

- Every tier's speed and wear on stone, deepslate and "other" match `MiningTuning` (the core test covers iron, wood and the wood axe).
- Efficiency and Unbreaking levels give the stronger values, including Unbreaking I and II and the armor odds.
- Finds drop from stone and deepslate (placed or natural) at the tuned odds, with the deepslate diamond weight, never with Silk Touch; explosions give them only at no-Fortune odds.
- Haste and gem `block_break_speed` stack on top.
- Bare hands on deepslate and a Nether block are on the plateau; Haste and gem `block_break_speed` stack on fists.
- True Unbreaking stops all durability loss, isn't offered by the enchanting table or villagers, and can't combine with Mending (core); books in Reworked Mobs' noble crypts at about 20 %.
- Every quartz recipe crafts; repairing with nether quartz works; quartz on each Nether block is 1.6x; quartz armor protection values.

## "Won't drop" reads clearly (owner, 2026-11-29; built 2026-11-29)

Owner playtest: it wasn't clear which tool/block pairs just mine slowly and which never drop. A copper pickaxe on a gold block (vanilla: copper harvests like stone) took **3 s** and gave nothing (26.3 keeps a too-low tier's speed and only divides by 100 instead of 30), quicker than slow mining that does drop (stone pickaxe on deepslate, 9 s). **Copper is not buffed (owner).** The fix is **a mix of speed and a hit cue (owner)**. The design (`docs/research/mining-nodrop-design-2026-11-29.md`) proposed a 30 s floor; the owner turned it down ("sometimes people need to get a block removed"), so the rule is **vanilla, tuned down**. Builder's choices are marked **(builder)**.

#### Speed (superseded the same day)

The first build gave a too-weak pickaxe vanilla's speed x0.5; that made some no-drop cells quicker than drops in deepslate. Now a too-weak pickaxe just gets its rung's slowdown on top of vanilla's /100 (The curve, rule 5). Tests: core `wrongTierTakesVanillaTimesItsSlowdown` (copper on gold ore 96 ticks, on a gold block 78, iron on obsidian 1021, stone pickaxe on deepslate 72); milestone `curveFollowsTheOwnersRules` (every rule on every table block; the numbers themselves are the `mining-curve` report), `noDropWithEfficiencyHasteAndGems` (Efficiency V copper on gold ore 23 ticks, Efficiency V iron on obsidian 241, Haste II copper on gold ore 69, +50% gem 64), `noDropOnlyForTheRightToolType` (iron axe on stone 240 and iron pickaxe on a log 78, both on the plateau like a hand; another mod's pickaxe stays vanilla: Efficiency V speed-6 on gold ore 10, iron ore 3, speed-1.2 on a gold block 250).

#### The cue (tink and a particle)

- When: the block needs a better tool to drop, the main-hand item has a tool component (fists and non-tools: no cue), the player is mining it (not creative or spectator), the block's hardness is above 0. Plays on tick 4 of holding (0.2 s), then every 20 ticks (1 s). Any tool type gets it, including an axe on stone (design's edge-case table).
- Sound: `minecraft:block.iron.hit` (`SoundEvents.IRON.hitSound()`), `SoundSource.BLOCKS`, volume 0.3, pitch 1.6-1.8 random. Subtitle "Block breaking".
- **Particle (owner, 2026-11-29: the sparks "aren't good", use a vanilla "bad" particle):** `MiningTuning.NO_DROP_PARTICLE`, now one `minecraft:angry_villager` cloud (the storm cloud of a hurt villager) at the hit point, pending the owner's pick between it, `poof`, and the cloud plus `smoke` (failed-taming smoke alone was too faint: tiny black wisps, invisible in the dark). Screenshots of each at t1, t2 and t10. The sparks it replaced: 3 x `minecraft:electric_spark`, each sent on its own (count 0) so it flies outward: placed where the player's aim meets the hit face **(builder; the design said face centre)**, scattered up to 0.12 blocks across the face, 0.03 out from it; velocity = face normal + up to 0.8 sideways + 0.25 up, x 0.5 (the particle scales it by 0.25 again). They live 2-3 ticks and brighten over their life (vanilla `GlowParticle` adds block emission by age), so in the dark they're dim on their first frame and bright on the next.
- Server-sent (vanilla sound and particle packets; everyone within range sees and hears it), from a `ServerPlayerGameMode.tick` mixin at the `levelEvent` call in the "is destroying a block" branch, next to vanilla's own repeating hit effects.
- Tuning in `MiningTuning`: `NO_DROP_CUE_FIRST_TICK` 4, `NO_DROP_CUE_INTERVAL` 20, `NO_DROP_CUE_VOLUME` 0.3, `NO_DROP_CUE_PITCH_MIN/MAX` 1.6/1.8, `NO_DROP_PARTICLE` angry_villager, `NO_DROP_SPARKS` (count) 1, `NO_DROP_SPARK_SPREAD` 0, `NO_DROP_SPARK_SPEED` 0.08.
- Code: `curve/NoDropCue` (`shouldCue`, `applies`, `play`, a `played()` counter for tests), `mixin/ServerPlayerGameModeMixin`.

#### Client test part

`nodrop` (`-PclientTests=nodrop`, class `NoDropClientGameTest`): a stone wall with gold ore at eye height, the player 2.5 blocks away in survival. Holds attack with a copper pickaxe and screenshots the cue on two consecutive ticks and 10 ticks in, in daylight and sealed in a dark stone box at midnight, at 16x and 32x; then an iron pickaxe (no sparks, asserts the cue never played); then one shot with the HUD and subtitles on. Sound check: a `SoundEventListener` on the client `SoundManager` must hear `minecraft:block.iron.hit` above pitch 1.5 with copper and never with iron (skipped with a log line if the sound engine heard nothing at all, as on a headless CI box).

#### Builder's choices (owner may want to look)

- **(builder)** Sparks spawn where the player aims on the face (not its centre), fly outward with a slight lift, each sent as its own particle.
- **(builder)** Any tool type cues on a block it can't harvest (an axe on stone), though only the right type gets the speed rule.

## Open (owner)

- Exact numbers: speeds, wear, Efficiency and Unbreaking curves, find odds, book odds (tune by playing; all in `MiningTuning`).
- How progress shows to the player (tooltips stay minimal, per the owner; today there are no new tooltip lines).
- Builder's calls to review (see "Builder's choices"):
  - the plateaus 1.3 / 1.6 / 3.2, iron's share 0.75, and deepslate wear 2 below diamond;
  - Efficiency as a multiplier (x5.75 at V) on every tiered tool and block;
  - which blocks count as stone or deepslate, and which give finds;
  - swords, spears, shears and maces off the curve; other mods' tools vanilla;
  - Unbreaking's extra roll on armor;
  - explosions give finds;
  - the quartz recipe (3 quartz per pickaxe), Nether speed 1.6x and block list, quartz durability 220 and armor multiplier 13;
  - no armor trims on quartz armor.

- **Fists "weaker" (owner, 2026-11-24):** the poster's "slower and weaker" means mining only; fist attack damage stays vanilla.
