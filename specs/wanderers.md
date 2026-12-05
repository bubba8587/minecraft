<!-- dte:C1,B15,B17 -->
# Reworked Mobs: Wandering Visitors (built)

Three roaming specialists that share the vanilla Wandering Trader spawn pool and visit [Trader Posts](monster-camps/trader-posts.md).

**Design (owner, 2026-12-04):**

- **Shared spawn pool:** whenever a Wandering Trader spawns naturally (`WanderingTraderSpawnerMixin`) or arrives at a Trader Post (`TraderPosts.arrive`), the pool rolls **40%** vanilla Wandering Trader, **20% Wandering Explorer**, **20% Wandering Apothecary**, and **20% Wandering Drover**.
- **Wandering Explorer** (forest-green and gold): buys 2 of maps, banners and compasses; sells one vanilla explorer map and 3 of spyglass, compass, clock, bundle, lead, name tag, recovery compass and, with Totems & Artifacts installed, a Relic Map Shred. The shred is rolled by Totems' loot table `gameplay/trader_relic_shred`, so it carries its pieces like any other. Only one structure is searched for per Explorer: the kinds are tried in a random order until one is in reach.
- **Wandering Apothecary** (plum and brass): buys 2 kinds of reagent; sells 2 rare brewing ingredients and 2 ready-made splash or lingering potions.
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
| Sells lead | 6 emeralds | Wandering Trader 6 |
| Sells name tag | 20 | Librarian 20 |
| Sells clock | 5 | Librarian 5 |
| Sells saddle | 8 | Leatherworker 6 |
| Sells shears | 3 | Shepherd 2 |
| Sells explorer map | 12 to 16 and a compass | Cartographer 12 to 14 and a compass |
| Sells Relic Map Shred | 9 | Cartographer (Totems) 4 to 6 |

Goods no villager trades (honeycomb 4 for 1, hay bales 3 for 1, eggs 16 for 1, spider eyes 12 for 1, glow ink 6 for 1, slime 6 for 1, blaze powder 4 for 1, fermented spider eyes 3 for 1, phantom membranes 2 for 1, ghast tear 1 for 2) each pay 1 emerald a trade, the ghast tear 2.

**As built:**

- Package `io.github.bubba8587.bubbas_reworked_mobs.wanderer`: `Wanderers`, `WanderingExplorer`, `WanderingApothecary`, `WanderingDrover` (subclasses of `WanderingTrader`), wired into `WanderingTraderSpawnerMixin` and `TraderPosts`.
- Client: `client/wanderer/WandererRenderers`, skins and spawn eggs recoloured from the vanilla Wandering Trader (16x) and the Faithful 32x one (32x) by `tools/wanderer-textures.py`.
- Tests: `WandererGameTest` (2/2), `WanderersClientGameTest` (`-PclientTests=wanderers`).
