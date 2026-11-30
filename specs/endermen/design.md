<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: the owner's design

Part of the [Reworked Mobs: endermen spec](README.md).

## Two jobs

1. **Repair:** they pick up and put back blocks so the land drifts back toward how it was first generated. The game can work out from the world seed what block originally generated at any position, so endermen know what "right" looks like without tracking every block anyone placed.
   - Example (owner): they deliberately jump on **farmland** and break it **back to dirt** if the original block there was dirt.
2. **Build:** they complete **enderman cairns**: strange structures whose full design is fixed when the world generates (deterministic templates), so endermen always know what to build. They bring in **End blocks** for them (end stone, purpur, etc.).
   - Endermen choose between the two jobs.
   - **Look (owner):** strange, twisty, **chorus-plant-like** structures rather than stacked stones. The original "chorus" look (purpur pillar trunks that step sideways as they climb, branches ending in end-rod "flowers", an end stone brick footing) is one of seven forms ([cairn forms](cairns.md#cairn-forms-built-2026-11-22-agent-2-owner-sure-add-as-much-variety-as-you-like)).
   - **Cairns point to the stronghold** (owner): the tallest end rod tilts toward the nearest stronghold, so observant players can follow cairns there.

## The target world (owner)

- Endermen's **ideal world is fixed at world generation: natural terrain plus every cairn** (cairns decided at worldgen, offerings included), maybe plus a few other deliberate things later. It is computed from the seed, never stored. That keeps it cheap and deterministic: an enderman only ever compares one block (what's here) with another (what the target says).
- **How they work:** an enderman either **spawns already carrying a block** whose destination is known and delivers it, or **spawns empty, picks up a block that doesn't match the target, and carries it to a spot that needs that block**. If it finds no such spot, it **vanishes with the block when it despawns**.
- So there are no exemptions in the design: a cairn's offering flower is "correct", a stray flower elsewhere gets moved (but see builder's choice 1).

## Cairn look (owner ideas)

- **Overworld meets End:** End blocks with end-city touches (purpur stairs and slabs as branch knuckles, stained glass), plus **offerings** at the foot taken from what endermen carry in vanilla (`#minecraft:enderman_holdable`: small flowers, dirt, grass, moss, mud, sand, red sand, gravel, clay, mushrooms, pumpkins, melons, cactus and its flower, crimson/warped fungus, roots and nylium, TNT), varying by biome. Rare **TNT** offerings are allowed (owner: yes).
- **Variety (owner: "sure add as much variety as you like"):** shapes, sizes, branch layouts and more, as much as the builder likes, all deterministic from the seed.
- **No banners** (owner: skip them; the preview's banner looked bad).
- **Stronghold pointer:** only the tallest end rod points; other pointer ideas were dropped.

## Cairns as their home (D2: deliberate spawning)

- Endermen spawn near cairns instead of randomly. At a finished cairn they stand in a circle around it and stare at it (owner).
- Building is slow and speeds up as the cairn fills in: the more of it stands, the more endermen come to finish it (owner).
- **Left alone, they snowball:** more endermen spawn, faster, and they finish their work faster. Interfering (killing them, taking the cairns apart) slows or stops it.

## Owner answers

- **Water:** endermen keep their vanilla weakness to water.
- **E1 what they touch:** no record of placed blocks. Endermen cheaply sort each spot by **"does this block generate naturally"**:
  - natural block types (dirt, stone, grass, sand...) are freely reverted toward the original, **including air where ground used to be** (dig out an area and they slowly fill it back; they might eventually bury a house);
  - **unnatural** blocks (planks, glass, bricks, anything crafted) have only a **much smaller chance** of being touched. As built, builds are left alone except where they stand in a cairn's footprint ([caretakers leave builds alone](how-its-built.md#caretakers-leave-builds-alone-owner)). **Confirmed (owner, 2026-11-24):** players can decorate and build around a cairn (stands for the endermen and such); only blocks literally in the cairn's way are cleared.
- **E2 protection, both:** cairn sites are fixed at worldgen and act as a **nexus**: a higher enderman spawn rate there, **significantly higher once the cairn is complete**. Killing endermen thins them but doesn't stop the flow from a nexus. **Wards definitely work**: a Totem of Warding area keeps endermen and their work out.
- **E3 shutting a nexus down:**
  - (a) **Tearing a cairn down** drops its site back to the lower, unfinished rate, and endermen start rebuilding it. It works in reverse too: a player who repairs a cairn they broke brings the higher rate back ("complete" = matches its template).
  - Cairns are made **only of blocks that don't generate naturally in the overworld** (end stone, end stone bricks, purpur, end rods...), so the repair job never treats a cairn as terrain. **Never obsidian or crying obsidian** (owner): both generate naturally, and a cairn would become a free obsidian source.
  - (b) A **ward over a site** stops it producing.
- **E4 hostility:** vanilla rules (eye contact angers them), plus they turn hostile if a player breaks their cairn or attacks one of them nearby. **An enderman busy on a job (repairing or building) ignores eye contact.**
- **Explosions** breaking a cairn don't anger endermen (owner: no). Only a player breaking it or attacking nearby does.
- **Nether and End endermen** stay vanilla for now.
- **No reward for completing a cairn** (owner): the Totem of the End's cairn completion gift was removed because it was farmable (break one block of a finished cairn and put it back). The End is found only in the End and in relic vaults. Totem of the Beginning offerings come from 0.30 of cairns.
