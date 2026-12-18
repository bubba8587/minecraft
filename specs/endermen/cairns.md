<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: cairn sites, designs and forms

Part of the [Reworked Mobs: endermen spec](README.md).

## Cairn sites (`CairnSites`, `CairnSite`; E2, D2)

- Fixed from the seed like structure placement: the overworld is cut into 24 x 24-chunk regions (384 blocks). Each has one candidate spot at least 4 chunks from its edges (so sites are at least 128 blocks apart).
- The candidate is a site when the ground there is dry (above sea level, no water on it) and fairly flat (8 points 4 blocks out within 2 of the centre).
- Worked out on demand off the main thread and cached per region.
- In seed 20261116: 8 sites within 1500 blocks of spawn (about 1 per km²).
- **Hand-placed sites are saved** with the level: `cairn here` stores origin and seed in a persistent Fabric attachment on the `ServerLevel` (`bubbas_reworked_mobs:cairn_sites`), loaded the first time a level's sites are asked for. Without it a placed cairn would be forgotten on reload, and its blocks would become stray unnatural blocks. Game tests' `CairnSites.addSite` stays in memory only.

## Cairn designs (`CairnDesign`)

A pure function of the site seed, the biome at its centre and the stronghold direction. Seven forms ("Cairn forms" below); the chorus form is described here, and the parts shared by all forms are marked.
- **Footing:** end stone bricks (some end stone) sunk into the ground, radius 1 or 2; worn slabs (purpur or end stone brick) around the rim.
- **Chorus trunks:** 1-3 chorus-like trunks: purpur pillar runs of 2-3 that step sideways at purpur-block knuckles with upside-down purpur stairs. Main trunk 8-14 tall, others 40-75 % of it, staying within 2 of their start.
- **Chorus branches:** out of knuckles (60 % above the third block): an arm of 1-2 ending in a purpur block, rising 0-2, topped with an end rod "flower". One stained glass pane may hang under a branch.
- **The pointer (all forms):** the tallest end rod lies on its side at the very top, pointing toward the nearest stronghold (4 directions; from the seed's stronghold ring positions; seed-picked when the world has none). Nothing else is as tall.
- **Offerings (all forms):** 3-6, 2.6-4 blocks out (or beyond the form's reach), by biome:
  - temperate: flowers, pumpkins, carved pumpkins facing out, a clay patch;
  - flowery biomes: allium, lily of the valley, tulips...;
  - jungle: melons, orchids, poppies, dandelions;
  - swamp: orchids, clay and mud patches;
  - desert and beach: cactus with cactus flowers, sand, gravel patches;
  - badlands: red sand, cactus;
  - snowy: gravel and clay patches, carved pumpkins, white flowers;
  - taiga: mushrooms on podzol, lily of the valley, pumpkins;
  - dark forest, pale garden: eyeblossoms, lily of the valley, pumpkins;
  - mushroom fields: mushrooms on mycelium.
  - **Flush with the ground, in the biome's own ground** (owner playtest, 2026-12-04: moss under the flowers gave sites away): nothing stands on a raised block. Every plant's soil and every patch replaces the top ground block under it, and it is a block that biome's surface or its vanilla patches use (grass; podzol in taigas; mycelium; sand, red sand; clay, mud, gravel patches). The soil is part of the design, so a plant survives wherever the site is. Mushrooms only appear where vanilla gives them a soil that holds them in daylight (podzol, mycelium), so plains and swamps have none. Checked in `EndermanGameTest.cairnOfferingsSitFlushInTheBiomesGround`.
  - **TNT** replaces one offering in 16 % of cairns (34 % in deserts and badlands).
- **Blocks (all forms):** the structure is only End blocks that never generate in the overworld (no obsidian, E3). Offerings are vanilla holdable blocks by design (the target includes them, so a cairn's poppy is "correct").
- **The trade pad** ([trading at cairns](trading.md)) is added last.

## What a site looks like before endermen arrive (owner: nothing unnatural a player could already notice)

- A worldgen feature (`CairnFootingFeature`, `bubbas_reworked_mobs:cairn_footing`, every overworld biome) places only the site's **natural offerings** when its chunk generates: flowers, mushrooms, cactus, melons and plain pumpkins standing on the ground, and their soil or a sand, clay, mud or gravel patch sunk into it (`CairnSite.isStubBlock`: enderman-holdable, natural, not TNT; carved pumpkins don't count as natural). A ground block that already is the designed one (the biome's own grass, sand...) is left as generated.
- No End blocks: endermen bring every one, footing first (empty-handed ones dig the grass out where the footing sinks in; builders set the end stone).
- So a site starts as a slightly-too-neat patch of nature (a ring, cluster or line of plants of the biome's kinds), and the first unnatural sign is end stone appearing in the grass.
- Chunks generated before the mod was installed get no stub.

## Cairn forms (built 2026-11-22, agent 2; owner: "sure add as much variety as you like")

Seven forms picked by seed: chorus, grove, spire, arch, canopy, henge, leaning (player page `Endermen.md`).

### How it's built

- `enderman/CairnDesign`: `Form` enum (CHORUS, GROVE, SPIRE, ARCH, CANOPY, HENGE, LEANING), picked by the design's first random roll with cumulative weights 26/14/14/12/12/11/11 %. `formOf(seed)` for tests and previews. Still a pure function of (seed, offerings, pointer, groundAt).
- Structural blocks besides the chorus set (none generate in the overworld; `TerrainKinds.isNatural` false): end stone brick stairs (spire footing), end stone brick walls (henge posts), magenta, purple and pink stained glass. Purpur slabs are also branches (canopy) and post caps (henge).
- `growTrunk` takes `wander` (how far a trunk may step from its start: 1 grove and henge, 2 chorus, 4 leaning) and an optional `lean` direction (tried first 70 % of the time).
- `placePointer(top, pointer)` is shared by every form: the rod on its side beside the top block facing the stronghold, else on top. Afterwards every other rod at or above the pointer's height is removed.
- `reach` (the structure's farthest block) sets how far out offerings go; if no offering spot is free, one is placed just beyond the reach on the first free side.
- Forms don't affect site placement, growth and completeness (complete = matches the design), offerings by biome, the TNT chance, the worldgen stub, or the offering gift.
- `cairn here` sites in saved worlds keep their seed but get the new forms' design. Blocks of an old design that the new one doesn't want count as stray.
- Seeds: the design uses `new LegacyRandomSource(seed)`, whose first roll barely changes between nearby seeds, so small hand-picked seeds tend to get the same form (11, 22, 33 and 44 are all canopies). Natural sites use full random seeds, so they're fine. For the test world, use large or mixed seeds to get variety. Left as is, because mixing the seed would redesign every existing cairn.

### Numbers (2000 designs, measured when the seven forms were made)

Not reprinted by any test or report now (`EndermanGameTest.cairnDesignsVaryAndUseOnlyEndBlocks` checks blocks and variety, not shares), so these may have drifted with later design changes.

| Form | Share | End blocks, average | At most |
|---|---|---|---|
| Chorus | 25 % | 41 | 78 |
| Grove | 14 % | 60 | 99 |
| Spire | 15 % | 50 | 72 |
| Arch | 11 % | 56 | 88 |
| Canopy | 12 % | 82 | 106 |
| Henge | 11 % | 49 | 71 |
| Leaning | 12 % | 42 | 67 |

0.026 ms a design (worked out once per site, off the main thread). The spawn check's pass over the design grows with the block count (about 40-110 reads every 5 s per active site): negligible.

### Builder's choices (owner may change)

1. **Seven forms with these shares.** Chorus is the most common.
2. **Some cairns are bigger** (canopy about 82 End blocks on average, at most 106), so they take longer to finish: by the pace model (`tools/cairn-pace.py`, ~0.5 nights a block late on) a canopy takes roughly 40 nights against 14-30 for the smaller ones. Say if building time should be capped (e.g. shorter canopies).
3. **Hand-placed test-world cairns changed shape** with the forms (same seed, new design).
4. **Offering lines** point in a random direction, not toward the stronghold (the rod is the only pointer).
