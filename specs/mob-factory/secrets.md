<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: secrets and the lower city

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

The owner asked for "additional secrets and complexity (not to main mechanic, but to the generated area)": a reject pit, an intake chamber, buried chests, real ancient-city detail below the deck (it had been "3 large square platforms and some stairs"), and "a more dynamic Office, more stairs". The machine is unchanged.

- **Reject pit:** one chiseled deepslate tile off the deck's chiseled pattern (the tell) over a ladder into a sealed vault under the deck: bone blocks, soul soil, heads of the site's mob (zombie or creeper heads, else skeleton skulls; cobwebs at spider sites, obsidian at enderman sites) and a rejects chest.
- **Heads face the open:** every standing head (the office loft, the buried chest's wool post, the rejects' chest, the pit's bone piles) has its face out of the wall: set by direction through `world/Skulls`, and a random one that would face a solid block turns (`FactoryDesign.headsFaceOut`). Test `MobFactoryGameTest.skullsFaceOpenAir`.
- **Intake chamber:** over the dripper's root, inside the roof mass: a floor of soul soil, soul sand, sculk and bone; warped-stem roots running in to a teal hyphae knot right over the hidden spawner (still wrapped on all six sides); bone heaps, a sculk catalyst, one soul fire. Reached by twisting vines up a throat from the chain that runs closest under the roof near the dripper.
- **Lower city:**
  - a 5-wide causeway on piers from the tunnel's mouth to the deck's front gap;
  - a west terrace 4 below the deck (a ruined arch with a soul lantern, a broken wall with candles, a wool corner);
  - a small ruined hut;
  - a broken arch behind the face wall;
  - broken pillars, rubble, sculk veins;
  - stair flights of different widths;
  - three chests buried to their lids.
- **Split-level office:** see the Warden's tower in [the look](look.md#parts).

**How it's built:**
- Passes in `design()`: `lowerCity()` (causeway, terrace, hut, behind the face wall, ruined pillars, rubble, `flights`, veins) and `rejectPit()` after `tower()`; `intake()` after `beams()`. All are hash-based (no draws from the design's random), so the sculk patch spots don't shift.
- Positions (local):
  - reject vault x 2..7, z -8..-2, floor y -7, interior y -6..-3; the tell at (3, -1, -5) with the ladder below it; reject chest at (6, -6, -3);
  - intake floor = spawner y + 1 (the knot is the top of the wrap); chamber radius about 6.5 (wobbled), 2-5 high, kept 4.2 from the beam column;
  - throat: the chain block 4.5-9 from the dripper with the smallest gap to the roof; vines run from it to the chamber floor (+1);
  - terrace top y -5, x -19..-14, z -6..7.
- Accessors: `rejectTell()`, `rejectChests()`, `buriedChests()`, `throat()`, `intakeFloor()`, `hut()`.
- **Loot** (`FabricatorLoot.REJECTS`, `FabricatorLoot.BURIED`; 26.3 `modifier` format):
  - `loot_table/chests/fabricator_rejects.json`: rotten flesh, bones, bone meal, string, spider eyes, gunpowder, arrows, an ender pearl, sculk; 1-2 damaged iron, chain or leather pieces, an iron sword or bow. Rare roll: nothing (4), heads, a name tag, golden apples, diamonds, enchanted damaged iron gear and bow, a worn diamond sword.
  - `loot_table/chests/fabricator_buried.json`: coal, bones, candles, soul torches, amethyst, glow berries, sculk, iron, echo shards, disc fragment 5, experience bottles; plus diamonds, emeralds, gold; then one of nothing (3), Swift Sneak book (3), level 20-30 book (2), enchanted damaged iron leggings (2), diamond leggings (1), golden apple (2), ward trim (1), disc 13 (1).

**Builder's choices (owner may change):**
1. **The tell is subtle:** one off-pattern chiseled tile. Grown sculk can creep near it but never replaces chiseled deepslate. If it's too hidden, a crack of sculk veins pointing at it would help.
2. **The causeway** turns the deck from "drop in, pillar out" into a walk-in. Easy to break it in the middle if the owner wants the jump back.
3. **Intake access is by chain and vines;** sneaking matters (the Warden's roof zone is unchanged).
4. **The reject and buried loot tables are provisional**, kept apart (`fabricator_rejects`, `fabricator_buried`) so they can be swapped once the owner decides what a Fabricator rewards.
5. **Prize spots,** if the owner wants one: the intake chamber (hardest to reach: chain climb, Warden-sensitive, right over the spawner), then the reject vault (secret), then the office loft (a lectern, nothing on it yet).
