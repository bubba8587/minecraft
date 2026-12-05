<!-- dte:C1,B15,B17 -->
# Reworked Mobs: Wandering Visitors (built)

Three roaming specialists that share the vanilla Wandering Trader spawn pool and visit [Trader Posts](monster-camps/trader-posts.md).

**Design (owner, 2026-12-04):**

- **Shared spawn pool:** whenever a Wandering Trader spawns naturally (`WanderingTraderSpawnerMixin`) or arrives at a Trader Post (`TraderPosts.arrive`), the pool rolls **40%** vanilla Wandering Trader, **20% Wandering Explorer**, **20% Wandering Apothecary**, and **20% Wandering Drover**.
- **Wandering Explorer** (forest-green and gold): buys 2 of maps, banners and compasses; sells one vanilla explorer map (monument 14 emeralds, mansion 16, trial chambers 14, buried treasure 12, plus a compass; a vanilla Cartographer asks 13 or 14) and 3 of spyglass, compass, clock, bundle, leads, name tag, recovery compass and, with Totems & Artifacts installed, a Relic Map Shred for 9 emeralds (the Cartographer's is 4 to 6). The shred is rolled by Totems' loot table `gameplay/trader_relic_shred`, so it carries its pieces like any other. Only one structure is searched for per Explorer: the kinds are tried in a random order until one is in reach.
- **Wandering Apothecary** (plum and brass): buys 2 kinds of reagent; sells 2 rare brewing ingredients and 2 ready-made splash or lingering potions.
- **Wandering Drover** (ochre and cream): buys 2 kinds of farm goods (12 wool for 2 emeralds; a vanilla Shepherd gives 1 for 18); sells 3 of leads, saddle, name tag, shears, axolotl and tadpole buckets, armadillo scutes, sniffer egg and sweet berries.

**As built:**

- Package `io.github.bubba8587.bubbas_reworked_mobs.wanderer`: `Wanderers`, `WanderingExplorer`, `WanderingApothecary`, `WanderingDrover` (subclasses of `WanderingTrader`), wired into `WanderingTraderSpawnerMixin` and `TraderPosts`.
- Client: `client/wanderer/WandererRenderers`, skins and spawn eggs recoloured from the vanilla Wandering Trader (16x) and the Faithful 32x one (32x) by `tools/wanderer-textures.py`.
- Tests: `WandererGameTest` (2/2), `WanderersClientGameTest` (`-PclientTests=wanderers`).
