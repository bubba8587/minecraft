<!-- dte:C7 -->
# Bubba's Reworked Mining (spec)

**Status: built** (mod 0.1.0, not released): the curve for every vanilla tool, stronger Efficiency and Unbreaking, rare finds, True Unbreaking, the quartz set. Numbers are first-pass, for the owner to tune by playing. Every number is in `MiningTuning`. **(builder)** marks the builder's own choices; the owner may change any of them.

Mod id `bubbas_reworked_mining`. Owner's design: "really just establishing a curve here and making enchantments (& gems) very worthwhile, such that you can go from 'tough' to 'highly powered machine' and get a real sense of progression." Slow the early game **a bit**, and the midgame **a lot**, through deepslate.

## Prior art

Nothing on 26.3 does this. The nearest mods go the other way (Deepslate Tweaks: deepslate as fast as stone) or rework tool tiers with new materials (Spelunkery, Harry's Armor and Tools, First Steps; none on 26.3). Nothing to build on, so it's built here, mostly from data (tool components, enchantment JSON, loot modifiers) where 26.3 allows.

## The curve (draft numbers, owner to tune by playing)

**Drops follow vanilla's rules (owner, 2026-11-29):** the rework makes mining *slower*, but whether a tool/block pair drops anything is exactly vanilla's harvest rule, whatever the speed. No harvest changes: wood and gold pickaxes drop deepslate as in vanilla (the old `incorrect_for_wooden_tool` / `incorrect_for_gold_tool` additions are gone), copper still can't drop gold ore (vanilla). Our own quartz tools use iron's vanilla rules.

### Owner's targets

| Tool | Stone | Deepslate | Wear on deepslate |
|---|---|---|---|
| Wood | very slow (~3x) and wears out fast; "barely does anything" (owner) | about 10x slower (owner 2026-11-29: drops as in vanilla, was "can't mine it") | heavy |
| Stone | a bit slower (~1.5x) | "incredibly slow" (owner, ~8x) | heavy |
| Copper / iron | about vanilla | slow (~2-3x) | "significant" (owner): ~3-5 durability per block |
| Diamond | about vanilla | "about normal/vanilla" (owner) | 1 per block |
| Netherite | faster than vanilla | faster than vanilla | 1 per block |

- **Efficiency is stronger** (owner): a steeper per-level curve. Target: Efficiency V iron mines deepslate about like bare diamond; Efficiency V diamond is the "machine".
- **Unbreaking is stronger** (owner). Target: Unbreaking III cancels most of the extra deepslate wear, so an enchanted iron pick is a real midgame tool.
- **Haste gems** (Bubba's Infused Gems) stack on top as the next step. No hard dependency.
- **Axes, shovels, hoes and swords: the same idea, gentler** (owner). Bare wood and stone tools feel weak on everything, and Efficiency matters on every tool, but chopping wood and digging dirt slow down far less than stone and deepslate. Target: wood and stone tools ~1.3-1.5x slower on their blocks, iron and up about vanilla.

### What players get

- **Pickaxes on stone and deepslate:**
  - Wood is very slow on stone and wears out fast. On deepslate it is slower still (about 22 s a block) but drops it, as in vanilla.
  - Stone is a bit slower on stone and incredibly slow on deepslate, with heavy wear there.
  - Copper and iron are about vanilla on stone, and slow on deepslate with heavy wear.
  - Diamond is vanilla. Netherite is faster than vanilla.
- **Other tools** (axes, shovels, hoes, and pickaxes on non-stone blocks): wood and stone are a little slower, iron and up are vanilla, netherite a little faster.
- **Efficiency multiplies the tool's own speed**, so it matters on every tier. An Efficiency V iron pickaxe mines deepslate a little faster than a bare diamond one; Efficiency V diamond is as fast as in vanilla.
- **Unbreaking:** at level III a tool loses about 1 durability in 7 (vanilla 1 in 4). Armor gets the same extra protection on top of its vanilla odds.
- **Bare hands** mine slower than vanilla, a step below wooden tools: soft blocks (logs, planks, dirt, sand, gravel, leaves) about 1.5x slower, stone and deepslate very slow (and still no drops, as in vanilla). Blocks that break instantly in vanilla still do. Holding a non-tool item counts as bare hands.
- **Haste** (potion, beacon) and Infused Gems' Haste gems still multiply on top of all of this.
- No new tooltip lines (owner's minimal-tooltips preference).

### Numbers (MiningTuning)

Speed factor multiplies the tool's vanilla speed (0.5 = takes twice as long). Wear is the total durability lost per block (vanilla 1).

| Tier | Stone factor | Deepslate factor | Other factor | Wear on stone | Wear on deepslate |
|---|---|---|---|---|---|
| Wood | 0.33 (~3x slower) | 0.10 (~10x) | 0.70 | 2 | 3 |
| Stone | 0.67 (~1.5x) | 0.125 (~8x) | 0.75 | 1 | 3 |
| Copper | 1.0 | 0.40 (~2.5x) | 1.0 | 1 | 4 |
| Iron | 1.0 | 0.40 (~2.5x) | 1.0 | 1 | 3 |
| Gold **(builder)** | 0.67 | 0.125 (~8x, like stone) | 1.0 | 1 | 3 |
| Diamond | 1.0 | 1.0 | 1.0 | 1 | 1 |
| Netherite | 1.2 | 1.2 | 1.1 | 1 | 1 |
| Fist **(builder)** | 0.16 | 0.16 | 0.65 | none | none |

- In seconds (on the ground, no Haste): iron on deepslate about 1.9 s per block (vanilla 0.75 s); stone pickaxe on deepslate about 9 s; gold on deepslate 3.0 s (vanilla 0.375 s); wood on deepslate 22.5 s (vanilla 2.25 s); wood on stone about 3.4 s (vanilla 1.15 s).
- Fists (`MiningTuning.FIST`; Nether blocks use "other"), on the ground, no Haste, vanilla -> now: oak log or planks (hardness 2) 3.0 s -> 4.65 s (60 -> 93 ticks; our wooden axe takes 2.15 s, vanilla 1.5 s); dirt, sand 0.75 s -> 1.2 s; gravel 0.9 s -> 1.4 s; leaves 0.3 s -> 0.5 s; stone (not harvestable by hand) 7.5 s -> about 47 s; deepslate 15 s -> about 94 s. Hardness-0 blocks stay instant (vanilla's progress is speed / hardness).
- An iron pickaxe lasts about 83 deepslate blocks bare, about 580 with Unbreaking III.
- Efficiency multiplier by level 0-V: 1.0, 1.5, 2.1, 2.8, 3.5, 4.25. Higher levels (commands, other mods) keep adding 0.75 per level.
- Extra Unbreaking cancel chance at I/II/III: 0.333, 0.40, 0.43. Tools then keep a point with odds 1/3, 1/5, 1/7.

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
- Can't combine with Mending (pointless together). Plain Unbreaking stays, stronger, as the everyday route.
- **Found only, rare:** as an enchanted book in chest loot. Never from the enchanting table or villagers, and never as a random enchantment on loot. Shows as a normal enchantment name.
- Book chance per chest:

| Chest | Chance |
|---|---|
| Ancient city | 4 % |
| End city treasure | 3 % |
| Bastion treasure | 5 % |
| Ominous trial vault, rare pool (`trial_chambers/reward_ominous_rare`) | 5 % |
| Reworked Mobs' noble crypt (`chests/crypt_noble`, only when that mod is installed) | 20 % (owner: its main source when both mods are installed) |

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
- **Look** (owner: "a sick white look"): bright quartz white with faint rose-grey veins, vanilla-styled, at 16x and 32x (B16; 32x recoloured from Classic Faithful 32x Jappa's iron gear, shipped in the combined "Bubba's Mods 32x" pack). Agent-made until a person redoes it (`docs/art-todo.md`).
- **Creative tabs:** the tools right after the iron tools, the armor right after the iron boots.
- No new tooltip lines.
- **Prior art:** Quartz Tools (fatlard1993, MIT, on 26.3) has smooth-quartz tools but no armor and no Nether bonus. Ours is built here because quartz has to sit on this mod's curve; its code can be read, and reused with credit since it's MIT.

### Quartz numbers (MiningTuning)

- `QUARTZ` tier: stone 1.0, deepslate 0.40, other 1.0, **Nether 1.6**, wear 1 on stone and 3 on deepslate (iron's).
- Tools **(builder):** durability 220 (copper 190, iron 250), speed 6 and damage bonus +2 (iron's), enchantability 14 (iron's). Per-tool damage and attack speed are iron's.
- Armor **(builder):** durability multiplier 13 (copper 11, iron 15), so helmet 143, chestplate 208, leggings 195, boots 169. Protection 2/6/5/2 (iron's), toughness 0, enchantability 9 (iron's).

## Builder's choices (owner may want to look)

- **Efficiency is a multiplier, capped at vanilla for Efficiency V diamond.** Vanilla Efficiency adds a flat +26 speed at level V; on a slowed curve that would erase the curve (an Efficiency V stone pickaxe would out-mine a bare diamond one on deepslate). So it multiplies the tool's own speed, tuned to "Efficiency V iron about like bare diamond on deepslate". Low-tier tools gain less from Efficiency than in vanilla in absolute terms, and the curve keeps its shape. If "stronger" should mean faster than vanilla at the top, raise the last entries of `EFFICIENCY_MULTIPLIER`.
- **Gold tools** harvest like wood (vanilla). They keep some speed on stone (0.67 of vanilla gold's 12); on deepslate 0.125 like stone (3.0 s a block, between stone's 9 s and copper's 2.2 s; set 2026-11-29 when deepslate drops went back to vanilla, since 0.33 made gold 1.2 s and wood 6.9 s, faster than stone).
- **Which blocks are "stone" and "deepslate"** (block tags `bubbas_reworked_mining:harsh_stone` / `harsh_deepslate`):
  - stone: stone, cobblestone, mossy cobblestone, granite, diorite, andesite, tuff, infested stone and cobblestone, and the 8 stone ores;
  - deepslate: deepslate, cobbled deepslate, infested deepslate and the 8 deepslate ores;
  - crafted variants (bricks, polished, tiles, slabs) use the gentle "other" factor.
- **Which blocks give finds:** stone, granite, diorite, andesite, tuff and deepslate. Not cobblestone, calcite or the ores.
- **Which tools are on the curve:** the vanilla pickaxe, axe, shovel, hoe and sword of each tier, through item tags `bubbas_reworked_mining:tier/<wood|stone|copper|iron|gold|diamond|netherite|quartz>`.
  - Other mods' tools stay vanilla unless a datapack adds them to a tier tag.
  - Swords keep vanilla wear (2 per block).
  - Spears, shears and maces aren't on the curve.
- **Fist factors:** each is wood's factor times the wood/stone ratio on that kind of block, so fists sit one step below wood the way wood sits below stone. Stone: 0.33 x (0.33 / 0.67) ~ 0.16. Other: 0.70 x (0.70 / 0.75) ~ 0.65. Deepslate copies stone.
- **What counts as a fist:** an empty hand or any item without a `minecraft:tool` component. A tool on a block it isn't meant for (a pickaxe on a log) keeps vanilla's speed 1, so it is a little faster than a fist there.
- **Wood wears 3 per deepslate block**, so mining deepslate with wood is a bad deal.
- **Unbreaking on armor** gets the same extra roll as tools (the owner said Unbreaking is stronger; armor wasn't singled out).
- **True Unbreaking chest list and odds** (table above; the noble crypt 20 % is the owner's). Fabricator offices don't have it.
- **Explosions give finds** at no-Fortune odds.
- **Quartz:** the recipe, Nether speed 1.6x and block list, durability between copper and iron.
- **No armor trims on quartz armor:** none on the item icons (vanilla needs a per-item trim model) and none when worn (the armor isn't in `#minecraft:trimmable_armor`). Easy to add if the owner wants it.
- **Quartz art:** vanilla iron's silhouettes and shading bands, recoloured to quartz white with veins (script `mods/bubbas_reworked_mining/tools-local/make_quartz_textures.py`, listed in `docs/art-todo.md`). For the tools, the script maps iron's near-black outline and dark inner edge to a soft warm grey outline (132,122,121) and the quartz shadow tone (190,179,174) at 16x and 32x, so the heads read white beside iron's.

## How it's built

- **Speed:** a mixin on `Player.getDestroySpeed` multiplies the held tool's speed by its tier factor and Efficiency multiplier, and takes vanilla's flat Efficiency modifier (`minecraft:enchantment.efficiency/mainhand` on `mining_efficiency`) back out for tools on the curve.
  - Haste, Mining Fatigue, `block_break_speed` (gems), water and air apply after it, as in vanilla.
  - It runs on both sides, and both sides read only synced data (tags, components).
  - Like vanilla's Efficiency, the curve leaves the speed alone when the tool isn't meant for the block (speed 1, the hand's). A tool in no tier tag stays exactly vanilla.
  - Fists: when `MiningCurve.isFist(stack)`, `MiningCurve.speed` multiplies the held item's speed by `MiningTuning.FIST`'s factor for the block kind, in the same mixin.
- **Wear:** a mixin on `Item.mineBlock` replaces the Tool component's damage-per-block on harsh blocks. It still goes through `hurtAndBreak`, so Unbreaking rolls for every point.
- **Harvest rules are vanilla's:** the mod adds nothing to any `incorrect_for_*` tag.
- **Stronger Unbreaking:** Fabric `EnchantmentEvents.MODIFY_WITH_LOOKUP` appends a second `remove_binomial` item-damage effect to vanilla Unbreaking. Vanilla's file is untouched.
- **True Unbreaking:** data, `data/bubbas_reworked_mining/enchantment/true_unbreaking.json` (`minecraft:set` item damage to 0, `exclusive_set` Mending, in no enchantment tag).
- **Finds and books:** `LootTableEvents.MODIFY` adds one pool per table (skipped when a datapack replaced the table). The find pool's conditions: not `minecraft:tool/can_silk_touch`, `survives_explosion`, and a `table_bonus` on Fortune.
- **No block states changed**, so the mod changes no vanilla block. The quartz items still make Fabric's registry sync require the mod on both sides.

## Tests

- **Core** (`BubbasReworkedMiningCoreGameTest`, every build):
  - `curveSlowsDeepslateAndEfficiencyMultiplies`: tier factors and the Efficiency V multiplier reach `Player.getDestroySpeed`. Fists: an empty hand on an oak log gets `FIST.other()`, a stick on stone `FIST.stone()`, a wooden axe beats a fist on a log, and short grass still breaks instantly by hand (`getDestroyProgress >= 1`).
  - `deepslateWearsToolsAndHarvestRulesAreVanilla`: iron wear on deepslate and on stone; wood and gold harvest deepslate, copper doesn't harvest gold ore (all vanilla).
  - `findsFromStoneButNotWithSilkTouch`: 3000 rolls with Fortune III give about the tuned rate; Silk Touch gives zero.
  - `unbreakingStrongerAndTrueUnbreakingIsTotal`: Unbreaking III keeps about 1/7. True Unbreaking takes zero damage on an elytra, is incompatible with Mending, and is in none of the enchanting table, tradeable or random-loot tags.
  - `quartzIsIronLevelAndFasterInTheNether`: quartz on netherrack is 1.6x iron; on deepslate it equals iron; no ancient debris; harvests diamond ore; in `#pickaxes` and `#chest_armor`.
- **Milestone** (`MiningMilestoneGameTest`): `trueUnbreakingInChests`: 2000 bastion treasure rolls give about 5 % books; True Unbreaking takes zero damage on armor.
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
- Fist factors on deepslate and a Nether block match `MiningTuning.FIST`; Haste and gem `block_break_speed` stack on fists.
- True Unbreaking stops all durability loss, isn't offered by the enchanting table or villagers, and can't combine with Mending (core); books in noble crypts at about 20 % with Reworked Mobs.
- Every quartz recipe crafts; repairing with nether quartz works; quartz on each Nether block is 1.6x; quartz armor protection values.

## "Won't drop" reads clearly (owner, 2026-11-29; built 2026-11-29)

Owner playtest: it wasn't clear which tool/block pairs just mine slowly and which never drop. A copper pickaxe on a gold block (vanilla: copper harvests like stone) took **3 s** and gave nothing (26.3 keeps a too-low tier's speed and only divides by 100 instead of 30), quicker than slow mining that does drop (stone pickaxe on deepslate, 9 s). **Copper is not buffed (owner).** The fix is **a mix of speed and a hit cue (owner)**. The design (`docs/reports/mining-nodrop-design-2026-11-29.md`) proposed a 30 s floor; the owner turned it down ("sometimes people need to get a block removed"), so the rule is **vanilla, tuned down**. Builder's choices are marked **(builder)**.

#### Speed rule (owner, 2026-11-29: "30s floor is too much. sometimes people need to get a block removed. get closer to 'vanilla but tuned down'")

- Applies when the held item has a tool component, is the right **type** for the block (its own speed on the block is above 1) and the block needs a better tool to drop (`state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)`, vanilla's harvest check on synced data, so client and server agree).
- Speed = (vanilla tool speed + vanilla's flat Efficiency bonus) x `MiningTuning.NO_DROP_FACTOR` (0.5), and never below a bare hand on that block (fist speed 1 x our fist factor). Vanilla's incorrect-tool divisor (100) applies as usual, so it takes **twice vanilla's time**.
- Our tier curve (stone/deepslate/other factors) and our Efficiency multiplier are **not** used on those blocks: the rule is vanilla times 0.5. (Wood and gold on deepslate were in this group until the owner put drops back to vanilla the same day; they now drop and use the curve.)
- Wrong tool types (axe, shovel, hoe, sword, shears on stone) keep vanilla's speed 1, unchanged. Fists and non-tools are unchanged (fist curve).
- Haste, Mining Fatigue, `minecraft:block_break_speed` (Infused Gems), water and air apply afterwards in `Player.getDestroySpeed`, as before.
- Works for other mods' tools too (any tool component; no list of our items).
- Drop cells, wear and copper's harvest level are unchanged.
- Code: `MiningCurve.speed` (no-drop branch before the tier lookup), `MiningCurve.wontDrop`, `PlayerMixin` (passes vanilla's flat Efficiency in and takes it back out of the attribute add so it isn't counted twice).

#### Break times, before and after (seconds on the ground, no Haste, no Efficiency)

"Before" is today's curve (the design doc's table 1), "after" is the built rule. Only no-drop cells (x) change; drop cells are identical and listed once. Fist cells don't change (shown for the bare-hand comparison).

| Block (hardness) | Fist | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| stone (1.5) | 46.9 x | 3.5 | 0.3 | 0.8 | 0.5 | 0.4 | 0.4 | 0.3 | 0.2 |
| deepslate (3) | 93.8 x | **22.8 x -> 22.5, drops** | **3.8 x -> 3.0, drops** | 9.0 | 2.2 | 1.9 | 1.9 | 0.6 | 0.5 |
| cobbled deepslate (3.5) | 109 x | **26.6 x -> 26.25, drops** | **4.5 x -> 3.5, drops** | 10.5 | 2.6 | 2.2 | 2.2 | 0.7 | 0.5 |
| iron ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | 1.7 | 0.9 | 0.8 | 0.8 | 0.6 | 0.5 |
| gold ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate gold ore (4.5) | 141 x | **34.1 -> 22.5 x** | **5.7 -> 3.8 x** | **45.0 -> 11.3 x** | **11.2 -> 9.0 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| diamond ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate diamond ore (4.5) | 141 x | **34.1 -> 22.5 x** | **5.7 -> 3.8 x** | **45.0 -> 11.3 x** | **11.2 -> 9.0 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| redstone ore (3) | 93.8 x | **22.8 -> 15.0 x** | **1.9 -> 2.5 x** | **5.6 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| obsidian (50) | 385 x | **179 -> 250 x** | **20.9 -> 41.7 x** | **83.3 -> 125 x** | **50.0 -> 100 x** | **41.7 -> 83.4 x** | **41.7 -> 83.4 x** | 9.4 | 7.6 |
| gold block (3) | 23.1 x | **10.8 -> 15.0 x** | **1.2 -> 2.5 x** | **5.0 -> 7.5 x** | **3.0 -> 6.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| iron block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | 2.5 | 1.5 | 1.2 | 1.2 | 0.9 | 0.8 |
| diamond block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | **8.3 -> 12.5 x** | **5.0 -> 10.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| raw gold block (5) | 38.5 x | **17.9 -> 25.0 x** | **2.1 -> 4.2 x** | **8.3 -> 12.5 x** | **5.0 -> 10.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| ancient debris (30) | 231 x | **107 -> 150 x** | **12.5 -> 25.0 x** | **50.0 -> 75.0 x** | **30.0 -> 60.0 x** | **25.0 -> 50.0 x** | **25.0 -> 50.0 x** | 5.7 | 4.5 |

Things the owner should know about the new numbers:
- **Some no-drop cells get faster than today**, because today's curve slowed wood and stone more than vanilla x2 does: wood on stone-type ores and deepslate 22.8 -> 15 s; wood on deepslate ores 34.1 -> 22.5 s; gold on deepslate 3.8 -> 2.5 s and on deepslate ores 5.7 -> 3.8 s; **stone on deepslate gold/diamond ore 45 -> 11.3 s**; copper on deepslate ores 11.2 -> 9 s.
- **Wood and gold on deepslate:** superseded the same day: drops are vanilla again (wood and gold drop deepslate), on the curve at 22.5 s and 3.0 s (The curve).
- The bare-hand limit no longer bites on any cell of this table (x0.5 never drops a vanilla tool below a fist here); it only matters for slow modded tools (tested with a speed-1.2 pickaxe on a gold block: 23.1 s, the bare-hand time).
- Obsidian and ancient debris below diamond double: iron on obsidian 41.7 -> 83.4 s.

With Efficiency, Haste, gems:
- Efficiency counts as vanilla's flat bonus, then x0.5 **(builder)**: Efficiency V copper on gold ore 1.0 s (vanilla 0.5 s); Efficiency V iron on obsidian 15.7 s (vanilla 7.85 s). The owner said "Efficiency DOES apply again, as in vanilla"; I read that as vanilla's flat bonus inside the x0.5, so every no-drop cell is exactly twice vanilla. The alternative (our Efficiency multiplier) would make Efficiency V copper on gold ore 1.45 s.
- Haste II x1.4: copper on gold ore 4.3 s. A +50% `block_break_speed` gem: 4.0 s.

#### The cue (tink and a particle)

- When: the block needs a better tool to drop, the main-hand item has a tool component (fists and non-tools: no cue), the player is mining it (not creative or spectator), the block's hardness is above 0. Plays on tick 4 of holding (0.2 s), then every 20 ticks (1 s). Any tool type gets it, including an axe on stone (design's edge-case table).
- Sound: `minecraft:block.iron.hit` (`SoundEvents.IRON_HIT`), `SoundSource.BLOCKS`, volume 0.3, pitch 1.6-1.8 random. Subtitle "Block breaking".
- **Particle (owner, 2026-11-29: the sparks "aren't good", use a vanilla "bad" particle):** `MiningTuning.NO_DROP_PARTICLE`, now one `minecraft:angry_villager` cloud (the storm cloud of a hurt villager) at the hit point, pending the owner's pick between it, `poof`, and the cloud plus `smoke` (failed-taming smoke alone was too faint: tiny black wisps, invisible in the dark). Screenshots of each at t1, t2 and t10. The sparks it replaced: 3 x `minecraft:electric_spark`, each sent on its own (count 0) so it flies outward: placed where the player's aim meets the hit face **(builder; the design said face centre)**, scattered up to 0.12 blocks across the face, 0.03 out from it; velocity = face normal + up to 0.8 sideways + 0.25 up, x 0.5 (the particle scales it by 0.25 again). They live 2-3 ticks and brighten over their life (vanilla `GlowParticle` adds block emission by age), so in the dark they're dim on their first frame and bright on the next.
- Server-sent (vanilla sound and particle packets; everyone within range sees and hears it), from a `ServerPlayerGameMode.tick` mixin at the `levelEvent` call in the "is destroying a block" branch, next to vanilla's own repeating hit effects.
- Tuning in `MiningTuning`: `NO_DROP_CUE_FIRST_TICK` 4, `NO_DROP_CUE_INTERVAL` 20, `NO_DROP_CUE_VOLUME` 0.3, `NO_DROP_CUE_PITCH_MIN/MAX` 1.6/1.8, `NO_DROP_PARTICLE` angry_villager, `NO_DROP_SPARKS` (count) 1, `NO_DROP_SPARK_SPREAD` 0, `NO_DROP_SPARK_SPEED` 0.08.
- Code: `curve/NoDropCue` (`shouldCue`, `applies`, `play`, a `played()` counter for tests), `mixin/ServerPlayerGameModeMixin`.

#### Client test part

`nodrop` (`-PclientTests=nodrop`, class `NoDropClientGameTest`): a stone wall with gold ore at eye height, the player 2.5 blocks away in survival. Holds attack with a copper pickaxe and screenshots the cue on two consecutive ticks and 10 ticks in, in daylight and sealed in a dark stone box at midnight, at 16x and 32x; then an iron pickaxe (no sparks, asserts the cue never played); then one shot with the HUD and subtitles on. Sound check: a `SoundEventListener` on the client `SoundManager` must hear `minecraft:block.iron.hit` above pitch 1.5 with copper and never with iron (skipped with a log line if the sound engine heard nothing at all, as on a headless CI box).

#### Milestone test objectives (one line per class)

- `BubbasReworkedMiningCoreGameTest.wrongTierTakesTwiceVanilla` (core): copper on gold ore and on a gold block 120 ticks; iron on obsidian 1667; stone on deepslate unchanged at 180; `shouldCue` true for copper on gold ore at ticks 4 and 24, false at 5, false for iron and for an empty hand.
- `MiningMilestoneGameTest.noDropTable`: every cell of the "after" table above, drop and no-drop, including whether it drops.
- `MiningMilestoneGameTest.noDropWithEfficiencyHasteAndGems`: Efficiency V copper on gold ore 20 ticks, Efficiency V iron on obsidian 313; Haste II copper on gold ore 86; +50% `block_break_speed` 80.
- `MiningMilestoneGameTest.noDropOnlyForTheRightToolType`: iron axe on stone 150 ticks (speed 1), iron pickaxe on a log 60 (vanilla); an untagged pickaxe (hand-built tool component, speed 6, can't harvest iron-level) with Efficiency V: gold ore 19 ticks (Efficiency counted once), iron ore 3 (vanilla); an untagged speed-1.2 pickaxe on a gold block 462 (bare hand).
- `MiningMilestoneGameTest.noDropCueTiming`: no cue in creative, on dirt, or on a block the tool harvests; an axe on stone does cue; a survival player starting to mine gold ore with copper and ticking 45 times plays the cue exactly 3 times (ticks 4, 24, 44).

#### Builder's choices (owner may want to look)

- **(builder)** Efficiency on no-drop blocks is vanilla's flat bonus inside the x0.5 (each no-drop cell exactly twice vanilla).
- **(builder)** Sparks spawn where the player aims on the face (not its centre), fly outward with a slight lift, each sent as its own particle.
- **(builder)** Any tool type cues on a block it can't harvest (an axe on stone), though only the right type gets the speed rule.

## Open (owner)

- Exact numbers: speeds, wear, Efficiency and Unbreaking curves, find odds, book odds (tune by playing; all in `MiningTuning`).
- How progress shows to the player (tooltips stay minimal, per the owner; today there are no new tooltip lines).
- Builder's calls to review (see "Builder's choices"):
  - Efficiency as a multiplier capped at vanilla for Efficiency V diamond (raise it if "stronger" should beat vanilla at the top);
  - gold's deepslate factor 0.125 (3.0 s a block);
  - which blocks count as stone or deepslate, and which give finds;
  - swords, spears, shears and maces off the curve;
  - fist factors (0.65 soft, 0.16 stone and deepslate), and whether a tool on the wrong block (pickaxe on a log) should count as a fist;
  - Unbreaking's extra roll on armor;
  - explosions give finds;
  - the quartz recipe (3 quartz per pickaxe), Nether speed 1.6x and block list, quartz durability 220 and armor multiplier 13;
  - no armor trims on quartz armor.

- **Fists "weaker" (owner, 2026-11-24):** the poster's "slower and weaker" means mining only; fist attack damage stays vanilla.
