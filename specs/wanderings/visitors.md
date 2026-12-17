<!-- dte:B15,B16,B22 -->
<!-- covers: tools/wanderer-textures.py -->
# Bubba's Wander: Wandering Visitors and Wanderite trades

Part of the [Bubba's Wander spec](README.md).

## Wandering Visitors

Three roaming specialists that share the vanilla Wandering Trader's spawn pool and visit Reworked Mobs' trader posts.

- **Shared spawn pool:** whenever a Wandering Trader spawns naturally (`mixin/WanderingTraderSpawnerMixin`, a `@WrapOperation` on the `EntityType.spawn` call in `WanderingTraderSpawner.spawn`), the pool rolls **40%** vanilla Wandering Trader, **20% Wandering Explorer**, **20% Wandering Apothecary**, **20% Wandering Drover** (`WanderingsTuning.POOL_*_WEIGHT`, out of 10). Vanilla then spawns two animals for whichever came: trader llamas for the Wandering Trader and the Apothecary; the **Explorer** brings **two chested mules** and the **Drover** **a goat and a frog** (owner, 2026-12-10; `wanderer/WandererCompanions`, through `WanderingTraderSpawnerMixin` at vanilla's `tryToSpawnLlamaFor`, and at trader posts through Reworked Mobs' `TraderPostArrivals.COMPANION` hook). Trader post arrivals ask the same pool ([Compatibility](README.md#compatibility)).
- **Companions leave like trader llamas:** each carries a stay (`ModAttachments.COMPANION_STAY`, 47,999 ticks) counted down every AI step (`CompanionStayMixin` at the end of `Mob.aiStep`, where `TraderLlama` counts its own): on its wanderer's lead it keeps pace with the wanderer's own stay, at a trader post's pen it counts down on its own, and once a player leads it away or ties it up elsewhere it stays for good (vanilla's rule for trader llamas). A goat or frog that leaps far enough to snap its lead counts down its own stay and leaves on its own. The mules' chests are empty. Test: `WanderersMilestoneGameTest.wanderersBringTheirOwnAnimals`; client part `wanderersherd` (each wanderer with its animals).
- **Wandering Explorer** (forest-green and gold): buys 2 of empty maps, filled maps, banners (white, black, red, blue) and compasses; sells one vanilla explorer map (monument, mansion, trial chambers or buried treasure: the first kind, in random order, with a structure in reach) and 3 of spyglass, compass, clock, bundle, lead, name tag, recovery compass and a Relic Map Shred (Totems & Artifacts).
- **Wandering Apothecary** (plum and brass): buys 2 kinds of reagent; sells 2 rare brewing ingredients (dragon's breath, glistering melon, magma cream, turtle scute, pufferfish, honeycomb, a brewing stand) and 2 ready-made splash or lingering potions.
- **Wandering Drover** (ochre and cream): buys 2 kinds of farm goods; sells 3 of lead, saddle, name tag, shears, axolotl and tadpole buckets, armadillo scutes, sniffer egg and sweet berries.
- **Prices (owner):** a Wanderer never pays more or charges less than a villager or the vanilla Wandering Trader does for the same thing, and rarer goods cost more.

| Trade | Wanderer | Vanilla |
|---|---|---|
| Buys wool | 18 for 1 emerald | Shepherd 18 for 1 |
| Buys leather | 6 for 1 | Leatherworker 6 for 1 |
| Buys feathers | 24 for 1 | Fletcher 24 for 1 |
| Buys rabbit's foot | 2 for 1 | Cleric 2 for 1 |
| Buys compass | 1 for 1 | Cartographer 1 for 1 |
| Buys a banner | 1 for 1 (6 wool and a stick) | Shepherd, 6 wool: a third of an emerald |
| Buys a filled map | 1 for 3 | none |
| Sells lead | 6 emeralds | Wandering Trader 6 |
| Sells name tag | 20 | Librarian 20 |
| Sells clock | 5 | Librarian 5 |
| Sells saddle | 8 | Leatherworker 6 |
| Sells shears | 3 | Shepherd 2 |
| Sells explorer map | 12 to 16 and a compass | Cartographer 12 to 14 and a compass |
| Sells Relic Map Shred | 9 | Cartographer (Totems) 4 to 6 |

Goods no villager trades (honeycomb 4 for 1, hay bales 3 for 1, eggs 16 for 1, spider eyes 12 for 1, glow ink 6 for 1, slime 6 for 1, blaze powder 4 for 1, fermented spider eyes 3 for 1, phantom membranes 2 for 1, ghast tear 1 for 2) each pay 1 emerald a trade, the ghast tear 2.

- **Code:** `wanderer/`: `Wanderers` (registration, spawn eggs after the Wandering Trader's, the pool), `WandererNpc` (base: its own `updateTrades`), `WanderingExplorer`, `WanderingApothecary`, `WanderingDrover`. Client: `client/wanderer/WandererRenderer` (vanilla's renderer, reskinned). Skins and eggs: `tools/wanderer-textures.py` recolours the vanilla Wandering Trader (16x) and Faithful 32x's (32x).
- **Ids:** `bubbas_wanderings:wandering_explorer`, `wandering_apothecary`, `wandering_drover` and their `_spawn_egg`s.

## Wanderite trades

Each trader shows **3 Wanderite trades per visit** (`WANDERITE_TRADES_PER_VISIT`), drawn without repeats from its rows (each disc, trim or horn is its own row, so a trader can show three different discs), after its normal emerald trades, which are untouched. The goods are rare or impossible to get any other way, and nice rather than powerful. Nothing already common in chests (diamond horse armor, Heart of the Sea, pottery sherds) and no finished Relic Maps.

<!-- numbers: WanderingsTuning PRICE_*, USES_*, WANDERITE_TRADES_PER_VISIT -->
| Trader | Sells for Wanderite | Price | Uses | Normal way to get it |
|---|---|---|---|---|
| Wandering Trader | A rare music disc: Pigstep, Otherside, Relic, 5, Precipice, Creator or Creator (Music Box) (7 rows) | 4 | 1 | Bastion chests, dungeons, trail ruin brushing, ancient city fragments, trial vaults |
| Explorer | A rare armor trim template: Silence, Ward, Eye, Vex, Wild, Coast, Spire or Wayfinder (8 rows) | 4 (Silence 6) | 1 | Silence is about 1 in 80 ancient city chests |
| Apothecary | Potion of Luck | 2 | 2 | Cannot be brewed in survival |
| Apothecary | Enchanted Golden Apple | 6 | 1 | Chests only; uncraftable |
| Apothecary | A rare effect gem (Infused Gems) | 3 | 1 | Gem loot |
| Apothecary | A traveler's, fortune, or volatile gem (3 rows, Infused Gems) | 4 | 1 | Gem loot |
| Drover | A blue axolotl in a bucket | 3 | 1 | 1 in 1,200 axolotl breeds |
| Drover | A screaming goat's horn: Admire, Call, Yearn or Dream (4 rows) | 2 | 1 | Only from screaming goats (2% of goats) ramming a tree or ore |
| Drover | A sniffer egg | 2 | 2 | Brushing warm ocean ruins |

Next to vanilla: the vanilla Wandering Trader's own sets are 2 buying, 2 uncommon and 5 common trades (9), 1 to 5 uses each; ours add 3, so a vanilla trader shows 12. One Wanderite is roughly 5 to 10 minutes of exploring on foot (a guess, judged in play), so a disc is about 20 to 40 minutes and Silence 30 to 60. The same goods for emeralds elsewhere: the Drover's sniffer egg costs 28 emeralds and its plain axolotl bucket 9; the tier keeps the rule that rarer costs more (Silence and the golden apple cost the most).

- **Vanilla's trade data.** Every row is a vanilla `villager_trade` (`data/bubbas_wanderings/villager_trade/wanderite/<row>.json`), each trader's rows a `villager_trade` tag (`tags/villager_trade/wanderite/<trader>.json`), and each trader a vanilla `trade_set` (`trade_set/wanderite/<entity namespace>/<entity path>.json`: amount 3, no duplicates, its own random sequence), the shape of vanilla's `trade_set/wandering_trader/*`. A datapack can change any row, price or count.
- **One hook for all four traders:** `mixin/AbstractVillagerMixin`, right after `AbstractVillager.getOffers` first fills a trader's offers (`updateTrades`), adds the trade set named after the trader's entity type, through vanilla's own `addOffersFromTradeSet`. It runs for any `WanderingTrader` (the Visitors fill their emerald trades in their own `updateTrades`, so a hook in `WanderingTrader.updateTrades` would miss them); a type with no set gets nothing (vanilla logs a debug line). Any modded wandering trader gets a tier by adding `trade_set/wanderite/<its namespace>/<its path>.json`.
- **Numbers from one place:** the JSON is written by datagen (`trade/WanderiteTradeData`, `./gradlew :bubbas_wanderings:runDatagen`, about 40 s) from `trade/WanderiteTrades` and `WanderingsTuning` into `src/main/generated` (committed). Change a number in `WanderingsTuning`, run datagen, commit both.
- **Components:** the Luck potion is `minecraft:potion` with `potion_contents` `minecraft:luck`; the axolotl bucket carries `minecraft:axolotl/variant` `blue` (vanilla applies it when the bucket is emptied); goat horns carry `minecraft:instrument` `minecraft:admire_goat_horn` and so on (26.3's sound variants 4 to 7, the screaming ones).
- **The effect gems:** `effect_gem.json` (3 Wanderite, rare roll), `traveler_gem.json` (4 Wanderite, Speed/Jump Boost/Slow Falling/Water Breathing/Dolphin's Grace/Night Vision), `fortune_gem.json` (4 Wanderite, Luck/Hero of the Village/Haste), and `volatile_gem.json` (4 Wanderite, volatile variant) give `bubbas_infused_gems:gem` through its `random_gem` modifier. Datagen writes them as plain JSON (Infused Gems isn't on this mod's compile classpath), price and uses still from `WanderingsTuning`. The Apothecary's tag lists them with `required: false` only because datagen's own registry check can't see trades written as plain JSON; in play the files are always there.
