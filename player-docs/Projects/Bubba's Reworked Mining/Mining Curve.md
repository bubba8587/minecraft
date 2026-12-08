# Mining Curve

*Part of [[Bubba's Reworked Mining]].*

The **mining curve** controls how much slower than vanilla each tool mines in [[Bubba's Reworked Mining]], and how quickly tools wear out.

- **Diamond mines at vanilla speed, and netherite mines slightly faster.**
- Every tool below iron (and bare hands) is slowed by the same factor, keeping vanilla's relative ordering between wood, gold, stone, copper, and iron. Iron is slowed slightly less.
- Stone is moderately slower; deepslate is much slower below diamond.
- Harvest tiers and drops match vanilla.

## Seconds per block

| Pickaxe | Stone (vanilla) | Deepslate (vanilla) | Wear per deepslate block |
|---|---|---|---|
| Bare hand | 12, drops nothing (7.5) | 48, drops nothing (15) | - |
| Wood | 1.8 (1.15) | 7.2 (2.25) | 2 |
| Gold | 0.3 (0.2) | 1.2 (0.4) | 2 |
| Stone | 0.9 (0.6) | 3.6 (1.15) | 2 |
| Copper | 0.75 (0.45) | 2.9 (0.9) | 2 |
| Iron | 0.55 (0.4) | 2.0 (0.75) | 2 |
| Diamond | 0.3 (0.3) | 0.6 (0.6) | 1 |
| Netherite | 0.25 (0.25) | 0.45 (0.5) | 1 |

- Stone blocks (and their ores) cost 1 durability per block, as in vanilla.
- "Stone" covers stone, cobblestone, mossy cobblestone, granite, diorite, andesite, tuff, their infested versions, and stone ores; "deepslate" covers deepslate, cobbled deepslate, infested deepslate, and deepslate ores.
- Other blocks (dirt, wood, crafted stone, obsidian, Nether blocks) are about 1.3x slower below iron.
- Using a tool on the wrong block type (such as a pickaxe on a log or an axe on stone) mines at bare-hand speed. Tools from other mods stay vanilla.

## Pickaxes too weak for a block

- A pickaxe too weak for a block (matching vanilla: copper or stone on gold, diamond, or redstone ore; iron on obsidian) still breaks it—at vanilla's slow no-drop speed plus the tier's slowdown—and the block drops nothing. A copper pickaxe on gold ore takes about 4.8 seconds.
- While mining a block that will not drop, the pickaxe bounces off with a metallic tink and angry-villager puffs: first after 4 ticks, then once per second. Bare hands and non-tools do not trigger this cue.

## Bare hands

- Bare hands share the pre-iron slowdown: logs, planks, and dirt are about 1.3x slower than vanilla, stone 1.6x, and deepslate 3.2x (stone and deepslate drop nothing by hand, as in vanilla).
- Holding a non-tool item (such as a stick, block, or food) mines at bare-hand speed, as in vanilla.
- Blocks that break instantly in vanilla (grass, flowers, torches, crops, saplings, and similar) still break instantly.

## Enchantments and Haste

- **Efficiency** multiplies tool speed instead of adding a flat bonus: x1.6, x2.3, x3.2, x4.3, and x5.75 at levels I–V.
- **Unbreaking** reduces durability loss odds to 1 in 3, 1 in 5, and 1 in 7 at levels I–III (compared to vanilla's 1 in 2, 1 in 3, and 1 in 4). Armor receives the same extra protection.
- **[[True Unbreaking]]**, found only in rare chests, stops all durability loss.
- **Haste**, from potions, beacons, or [[Bubba's Infused Gems]] Haste gems, multiplies on top.

## See also

- [[Rare Finds]]
- [[Quartz Tools and Armor]]
