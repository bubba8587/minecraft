# Wanderings docs report: the Wandering Visitors move in, and the Wanderite trade tier (2026-12-07)

For the orchestrator to merge into `specs/wanderings/README.md` and the player docs, then delete. Code landed in the same branch.

## Spec: header and Owner's rules

- Status line: replace "Wanderite is a currency for a top trade tier at the Wandering Trader and the three Wandering Visitors (the old Wandering Visitors link). That tier isn't built yet." with "Wanderite buys a top trade tier at the Wandering Trader and the three Wandering Visitors, who live in this mod ([Wandering Visitors](#wandering-visitors))."
- Owner's rules, add: **The Wandering Visitors live here** (owner, 2026-12-07): the Wandering Explorer, Apothecary and Drover moved from Reworked Mobs into Wanderings, so all four traders and their Wanderite trades are one mod. Reworked Mobs keeps trader posts and never depends on Wanderings.
- `specs/wanderers.md` is now a one-line pointer to this spec (the README's old link to it still resolves). Once the README links `#wandering-visitors` instead, the pointer file can go (drop it from `docs/README.md` line 43 too).

## Spec: new section "Wandering Visitors" (moved from specs/wanderers.md, as built)

Three roaming specialists that share the vanilla Wandering Trader's spawn pool and, with Reworked Mobs installed, visit its trader posts.

- **Shared spawn pool:** whenever a Wandering Trader spawns naturally (`mixin/WanderingTraderSpawnerMixin`, a `@WrapOperation` on the `EntityType.spawn` call in `WanderingTraderSpawner.spawn`), the pool rolls **40%** vanilla Wandering Trader, **20% Wandering Explorer**, **20% Wandering Apothecary**, **20% Wandering Drover** (`WanderingsTuning.POOL_*_WEIGHT`, out of 10). With Reworked Mobs, a trader post arrival asks the same pool through Reworked Mobs' public hook `api/TraderPostArrivals.CHOOSE_TYPE` (`compat/ReworkedMobsTraderPosts`, registered only when that mod is loaded).
- **Wandering Explorer** (forest-green and gold): buys 2 of maps, banners and compasses; sells one vanilla explorer map (the first kind, in random order, with a structure in reach) and 3 of spyglass, compass, clock, bundle, lead, name tag, recovery compass and, with Totems & Artifacts installed, a Relic Map Shred (rolled by Totems' loot table `gameplay/trader_relic_shred`, an empty table without that mod).
- **Wandering Apothecary** (plum and brass): buys 2 kinds of reagent; sells 2 rare brewing ingredients and 2 ready-made splash or lingering potions.
- **Wandering Drover** (ochre and cream): buys 2 kinds of farm goods; sells 3 of lead, saddle, name tag, shears, axolotl and tadpole buckets, armadillo scutes, sniffer egg and sweet berries.
- **Prices (owner):** a Wanderer never pays more or charges less than a villager or the vanilla Wandering Trader does for the same thing, and rarer goods cost more. (Copy the emerald price table from the old `specs/wanderers.md`, git `66075cd2:specs/wanderers.md`, unchanged: the emerald trades didn't change.)
- **Advancement:** "Fellow Travelers" (goal, `bubbas_wanderings:fellow_travelers`, under vanilla's "What a Deal!" in the Adventure tab): trade with an Explorer, an Apothecary and a Drover. Reworked Mobs' "Open for Business" (trade at a trader post) counts any entity in `#bubbas_reworked_mobs:trader_post_traders`; Reworked Mobs lists the vanilla trader, Wanderings adds its three to that tag from its own jar.
- **Code:** `wanderer/`: `Wanderers` (registration, eggs, pool), `WandererNpc` (base: its own `updateTrades`), `WanderingExplorer`, `WanderingApothecary`, `WanderingDrover`. Client: `client/wanderer/WandererRenderer` (vanilla's renderer, reskinned). Skins and eggs: `tools/wanderer-textures.py` recolours the vanilla Wandering Trader (16x) and Faithful 32x's (32x), now writing into this mod.
- **Ids:** every id moved from `bubbas_reworked_mobs:` to `bubbas_wanderings:` (`wandering_explorer`, `wandering_apothecary`, `wandering_drover` and their `_spawn_egg`s). Reworked Mobs is unreleased, so no id migration or datafixer is needed.

## Spec: replace section "Wanderite trades" (as built)

Agreed in shape by the owner, built 2026-12-07. Each trader shows **3 Wanderite trades per visit**, drawn without repeats from its rows (each disc, trim or horn is its own row, so a trader can show three different discs), on top of its normal emerald trades, which are untouched. The goods are rare or impossible to get any other way, and nice rather than powerful. Nothing already common in chests (diamond horse armor, Heart of the Sea, pottery sherds) and no finished Relic Maps. A trader with fewer than 3 rows shows what it has: the Apothecary without Infused Gems shows its 2.

<!-- numbers: WanderingsTuning PRICE_*, USES_*, WANDERITE_TRADES_PER_VISIT -->
| Trader | Sells for Wanderite | Price | Uses | Normal way to get it |
|---|---|---|---|---|
| Wandering Trader | A rare music disc: Pigstep, Otherside, Relic, 5, Precipice, Creator or Creator (Music Box) (7 rows) | 4 | 1 | Bastion chests, dungeons, trail ruin brushing, ancient city fragments, trial vaults |
| Explorer | A rare armor trim template: Silence, Ward, Eye, Vex, Wild, Coast, Spire or Wayfinder (8 rows) | 4 (Silence 6) | 1 | Silence is about 1 in 80 ancient city chests |
| Apothecary | Potion of Luck | 2 | 2 | Cannot be brewed in survival |
| Apothecary | Enchanted Golden Apple | 6 | 1 | Chests only; uncraftable |
| Apothecary | An effect gem (Infused Gems installed) | 3 | 1 | Gem loot |
| Drover | A blue axolotl in a bucket | 3 | 1 | 1 in 1,200 axolotl breeds |
| Drover | A screaming goat's horn: Admire, Call, Yearn or Dream (4 rows) | 2 | 1 | Only from screaming goats (2% of goats) ramming a tree or ore |
| Drover | A sniffer egg | 2 | 2 | Brushing warm ocean ruins |

Next to vanilla: the vanilla Wandering Trader's own sets are 2 buying, 2 uncommon and 5 common trades (9), 1 to 5 uses each; ours add 3, so a vanilla trader shows 12. One Wanderite is roughly 5 to 10 minutes of exploring on foot (a guess, judged in play), so a disc is about 20 to 40 minutes and Silence 30 to 60. The same goods for emeralds elsewhere: the Drover's sniffer egg costs 28 emeralds and its plain axolotl bucket 9 (Reworked Mobs pricing rule: rarer costs more, which the Wanderite tier keeps: Silence and the golden apple cost the most).

**How it works:**

- **Vanilla's trade data.** Every row is a vanilla `villager_trade` (`data/bubbas_wanderings/villager_trade/wanderite/<row>.json`), each trader's rows a `villager_trade` tag (`tags/villager_trade/wanderite/<trader>.json`), and each trader a vanilla `trade_set` (`trade_set/wanderite/<entity namespace>/<entity path>.json`: amount 3, no duplicates, its own random sequence), exactly the shape of vanilla's `trade_set/wandering_trader/*`. A datapack can change any row, price or count.
- **One hook for all four traders:** `mixin/AbstractVillagerMixin`, right after `AbstractVillager.getOffers` first fills a trader's offers (`updateTrades`), adds the trade set named after the trader's entity type, through vanilla's own `addOffersFromTradeSet`. It runs for any `WanderingTrader` (the Visitors fill their emerald trades in their own `updateTrades`, so a hook in `WanderingTrader.updateTrades` would miss them); a type with no set just gets nothing (vanilla logs a debug line). Any modded wandering trader gets a tier by adding `trade_set/wanderite/<its namespace>/<its path>.json`.
- **Numbers from one place:** the JSON is written by datagen (`trade/WanderiteTradeData`, `./gradlew :bubbas_wanderings:runDatagen`, about 40 s) from `trade/WanderiteTrades` and `WanderingsTuning` into `src/main/generated` (committed). Change a number in `WanderingsTuning`, run datagen, commit both.
- **Components:** the Luck potion is `minecraft:potion` with `potion_contents` `minecraft:luck`; the axolotl bucket carries `minecraft:axolotl/variant` `blue` (vanilla applies it when the bucket is emptied); goat horns carry `minecraft:instrument` `minecraft:admire_goat_horn` and so on (26.3's sound variants 4 to 7, the screaming ones).
- **The effect gem** (Infused Gems optional): `villager_trade/wanderite/effect_gem.json` gives `bubbas_infused_gems:gem` through its `random_gem` loot function with the "rare" loot level's roll (Base Power I to III, tier I or II, normal variant), and carries `fabric:load_conditions` `all_mods_loaded` `bubbas_infused_gems`; the Apothecary's tag lists it as optional. Without Infused Gems the file is skipped silently and the tag entry dropped. Datagen writes it as plain JSON (Infused Gems isn't on this mod's classpath), price and uses still from `WanderingsTuning`.

**Builder's choices (add to the section):**

- Uses: 1 for one-of-a-kind goods (a disc, a trim, which smithing duplicates, a horn, the golden apple, a gem, the blue axolotl, which breeds true half the time); 2 for the sniffer egg (two make a breeding pair) and for Luck (one bottle is 5 minutes). Wandering traders never restock, so this is per visit.
- The Wanderite tier comes last in the list, after the emerald trades, as higher villager levels do.
- The effect gem is a rare-loot gem (Infused Gems' `loot_table/gems/rare` roll), not hard or ominous: 3 Wanderite shouldn't beat ancient city loot.
- Trade XP 1 and no reputation discount (wandering traders have no gossip).

**Not vanilla, and why (add):**

- **`AbstractVillagerMixin` on `getOffers`:** vanilla offers no hook between a wandering trader's offers being filled and shown, and Fabric's `TradeOfferHelper` only covers villager professions and the vanilla trader's own sets, not the Visitors (subclasses with their own `updateTrades`). The trades themselves are vanilla's data types, loaded and rolled by vanilla code.
- **The spawn pool's `WanderingTraderSpawnerMixin`** (moved from Reworked Mobs, now a `@WrapOperation` so other mods can wrap the same call): vanilla's spawner spawns one hard-coded type.

## Spec: Milestone test objectives (add)

- Core (`BubbasWanderingsCoreGameTest.vanillaTraderShowsThreeWanderiteTrades`, body in `TradesGameTest`): a vanilla Wandering Trader gets exactly 3 Wanderite offers, all different discs from its rows at the tuned price and uses; its 9 emerald offers are all there; emeralds don't buy a Wanderite trade, Wanderite does (64 becomes 60), and the trade is then out of stock.
- Milestone (`WanderersMilestoneGameTest`): the Explorer shows 3 different trims, the Drover 3 different rows (a blue axolotl bucket, screaming horns only), the Apothecary 2 (3 with Infused Gems), each with its emerald trades intact; with `-PwithMobs`, Reworked Mobs' `TraderPostArrivals.chooseType` draws all four traders (without it the test has nothing to check and passes). `WandererGameTest` (moved): the pool draws all four, the vanilla trader near 40%, and each Visitor has its emerald trades.
- Run both ways: `./gradlew :bubbas_wanderings:runGameTest -PmilestoneTests -PrerunGametests` (19 passed) and the same with `-PwithMobs -PwithGems` (19 passed, Infused Gems' gem row loaded, trader posts drawing Visitors).
- Client parts: `wanderers` (the four side by side), `wanderitetrades` (each trader's trade screen scrolled to its Wanderite trades, the last one hovered; the vanilla trader's at 16x and 32x).

## Status (specs/STATUS.md, already edited in the branch)

- built: the Wandering Visitors in Wanderings; the Wanderite trade tier. Reworked Mobs' trader post line now says its visitors come from Wanderings through the hook.

## Player docs

**Move** `player-docs/Projects/Bubba's Reworked Mobs/Wandering Visitors.md` to `player-docs/Projects/Bubba's Wanderings/Wandering Visitors.md` (not moved in the branch: the docs agent owns that folder now), with this text (the old trade lists named goods they never sold, such as torches and nether wart):

```markdown
# Wandering Visitors

*Part of [[Bubba's Wanderings]].*

> [!infobox] Wandering Visitors
> | | |
> |---|---|
> | **Type** | Passive trading mobs |
> | **Mod** | [[Bubba's Wanderings]] |
> | **Visitors** | Wandering Explorer, Wandering Apothecary, Wandering Drover |
> | **Spawning** | Share the vanilla Wandering Trader's spawns; with [[Bubba's Reworked Mobs]], its [[Trader Posts]] too |
> | **Spawn eggs** | Yes |

Three specialist travelers share the vanilla **Wandering Trader**'s spawn schedule. With [[Bubba's Reworked Mobs]] installed they also visit its [[Trader Posts]] with their llamas.

## Spawn pool

Whenever a wandering trader would arrive, the game rolls between four visitors:

- **40%**: the vanilla **Wandering Trader**
- **20%**: the **Wandering Explorer**
- **20%**: the **Wandering Apothecary**
- **20%**: the **Wandering Drover**

## The three specialists

- **Wandering Explorer** *(forest-green and gold cloak):* buys maps, banners and compasses; sells one explorer map (to a monument, mansion, trial chambers or buried treasure nearby) and scouting gear: spyglass, compass, clock, bundle, lead, name tag, recovery compass, and with [[Bubba's Totems & Artifacts]] a Relic Map Shred.
- **Wandering Apothecary** *(plum and brass robes):* buys brewing reagents; sells rare brewing ingredients (dragon's breath, glistering melon, magma cream, turtle scute and more) and ready-made splash and lingering potions.
- **Wandering Drover** *(ochre and cream cloak):* buys farm goods; sells leads, saddles, name tags, shears, axolotl and tadpole buckets, armadillo scutes, sniffer eggs and sweet berries.

## Wanderite trades

Every wandering trader, the vanilla one included, also sells three rare goods for Wanderite, different each visit. See [[Bubba's Wanderings#Wanderite trades|Wanderite trades]].

## Advancements

- **Fellow Travelers:** trade with a Wandering Explorer, a Wandering Apothecary and a Wandering Drover.

## See also

- [[Bubba's Wanderings]]
- [[Trader Posts]]
- [[Explorer Maps]]
```

**Add to `Bubba's Wanderings.md`**, a section after "Wanderite":

```markdown
## Wanderite trades

Every wandering trader sells three rare goods for Wanderite, on top of its usual trades. Which three changes from visit to visit, and each is a one-off (sniffer eggs and Potions of Luck: two).

| Trader | Sells for Wanderite | Price |
|---|---|---|
| Wandering Trader | A rare music disc: Pigstep, otherside, Relic, 5, Precipice, Creator or Creator (Music Box) | 4 |
| Wandering Explorer | A rare armor trim template: Ward, Eye, Vex, Wild, Coast, Spire or Wayfinder; Silence | 4; 6 |
| Wandering Apothecary | Potion of Luck; Enchanted Golden Apple; with [[Bubba's Infused Gems]], a gem | 2; 6; 3 |
| Wandering Drover | A blue axolotl in a bucket; a screaming goat horn (Admire, Call, Yearn or Dream); a sniffer egg | 3; 2; 2 |

The Explorer, Apothecary and Drover are the [[Wandering Visitors]].
```

and in its feature list: "- Three new wandering traders, the [[Wandering Visitors]], and a Wanderite trade tier at all four." Optional mods line: "Works alone. With [[Bubba's Reworked Mobs]] the Visitors also come to its trader posts; with [[Bubba's Infused Gems]] the Apothecary also sells a gem."

**Reworked Mobs pages:**

- `Bubba's Reworked Mobs.md` line 156-161: heading "## Trader posts"; main article `[[Trader Posts]]`; the bullet: "The wandering trader arrives behind the counter of a nearby post, with llamas tied up in the pens. With [[Bubba's Wanderings]] installed, its [[Wandering Visitors]] come too."
- `Trader Posts.md` line 41: "The wandering trader (and, with [[Bubba's Wanderings]], its [[Wandering Visitors]]) comes to the post on vanilla's timing and odds: a check every 20 minutes, with a growing chance each time."
- `Home.md` line 28: "...[[Trader Posts]] visited by the wandering trader, and..."; line 61-62 (Wanderings): add "- The [[Wandering Visitors]] and a Wanderite trade tier at every wandering trader."

## Moved files (git sees them as deletes plus adds)

From `mods/bubbas_reworked_mobs/` to `mods/bubbas_wanderings/` (package `bubbas_reworked_mobs.wanderer` to `bubbas_wanderings.wanderer`, ids to `bubbas_wanderings:`):

- `src/main/java/.../wanderer/{Wanderers,WandererNpc,WanderingExplorer,WanderingApothecary,WanderingDrover}.java`
- `src/client/java/.../client/wanderer/WandererRenderer.java`
- `src/gametest/java/.../test/{WandererGameTest,WanderersClientGameTest}.java`
- `src/main/resources/assets/<ns>/items/wandering_{explorer,apothecary,drover}_spawn_egg.json`, `models/item/` the same three
- `src/main/resources/assets/<ns>/textures/item/wandering_*_spawn_egg.png` (3), `textures/entity/wanderer/wandering_*.png` (3), and the same six in the 32x pack
- `advancement/wild/wanderers.json` (deleted; now `bubbas_wanderings:fellow_travelers`, from `mods/bubbas_wanderings/advancements.json`)
- Lang lines (entities, eggs, advancement) out of Reworked Mobs' generated lang, into Wanderings' lang.
- `WanderingTraderSpawnerMixin`: the pool roll moved to Wanderings; Reworked Mobs keeps only its trader post injection.
