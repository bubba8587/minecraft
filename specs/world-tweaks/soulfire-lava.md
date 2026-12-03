<!-- dte:C8,C1,B15,B16,B17 -->
# World Tweaks: Soulfire Lava (owner's design)

Part of the [Bubba's World Tweaks spec](README.md).

A Nether-only glowing cyan lava found in Soul Sand Valleys, built around the repo's [Soulfire](../soulfire.md) rules (fire + soul element) and World Tweaks' lava/generator systems. Lives in **Bubba's World Tweaks** and hooks softly into **Bubba's Reworked Mobs** by registry/attachment ID when both are loaded (no compile dependency).

## Dimension rule (owner)

- **Nether-only:** placing a **Soulfire Lava Bucket** outside the Nether (Overworld or End) evaporates it into cyan soul wisps (`soul` + `soul_fire_flame` particles + soul escape/extinguish sound) and empties the bucket, mirroring water in the Nether.
- **Cauldron exception:** just like water in a Nether cauldron, a Soulfire Lava Bucket **can** be poured into an empty cauldron in any dimension to make a **Soulfire Lava Cauldron** (and scooped back out with an empty bucket).

## Fire + Soulfire element (owner)

- **Light:** level **10** (same as vanilla soul fire, dimmer and moodier than orange lava's 15). The fluid's own surface renders full-bright (vanilla's `emissiveRendering`, as magma blocks use), so the pool glows while lighting its surroundings at 10.
- **Items:** burns dropped items just like vanilla lava (fireproof / Netherite items survive).
- **Fire spread:** spreads fire to nearby air/flammable blocks like vanilla lava using `BaseFireBlock.getState` (blue **soul fire** on soul sand/soil, normal fire on flammables).
- **Entities:**
  - Applies vanilla lava contact + fire damage **and** Soulfire burning (when Reworked Mobs is loaded: living take the soul bonus, undead ignore the soul part, Fire Resistance blocks the fire/lava half, Soulguard blocks the soul half, **both** = safe swim; Soulfire death bypasses totems without Soulguard). Without Reworked Mobs, burns like lava.
  - **Repels Piglins & Hoglins:** in `#minecraft:piglin_repellents` and `#minecraft:hoglin_repellents` (both fluid block and cauldron).
  - **Arrows:** arrows passing through Soulfire Lava (and vanilla Soul Fire in Reworked Mobs) catch blue Soulfire and inflict Soulfire burning on hit.
  - **Blaze transformation:** a regular **Blaze** touching Soulfire Lava transforms into a **Soulfire Blaze** (when Reworked Mobs is loaded) with a cyan soul burst.

## Fuel (owner)

- **Soulfire Lava Bucket** (`bubbas_world_tweaks:soulfire_lava_bucket`): furnace fuel for **40,000 ticks (200 items)** — exact 2× of vanilla Lava Bucket (20,000 ticks / 100 items), matching Soul Blaze Rod (24 items) vs Blaze Rod (12 items). Uses 26.3's `cooking_fuel` component; leaves an empty bucket; Stoker Golems use it like any lava bucket.

## Worldgen & dripstone renewal (owner)

- **Natural pools:** small glowing cyan pools generating in **Soul Sand Valleys** (placed feature in `minecraft:soul_sand_valley`, nestled into soul sand/soul soil hollows).
- **Dripstone conversion:** Pointed Dripstone under a Soulfire Lava source drips cyan droplets; when it drips into an **already-full vanilla Lava Cauldron**, each drip has a chance (~2× vanilla lava dripstone's per-random-tick fill rate, ~9–10 min average) to convert the whole cauldron into a **Soulfire Lava Cauldron**. Dripping into an empty cauldron does nothing.

## Rising solid blobby bubble geysers (owner)

- **Trigger:** **Soul Sand** under Soulfire Lava (up to `SOUL_SAND_DEPTH` = 4 blocks deep, air above) emits a steady stream of large, solid-top blobby cyan bubbles (`bubbas_world_tweaks:soul_bubble` entity).
  - Natural Soul Sand Valley pools sit on soul sand, so they naturally emit rising bubble streams.
- **Look:** a self-lit stepped octagonal dome, 22 px wide and 16 tall (`SoulBubbleModel`, `entityTranslucentEmissive` with an opaque texture, shading baked in).
- **Motion & life:** bubbles (~1.4 wide × 1.0 tall, solid top collision box) rise slowly upward (`~0.09` blocks/tick ≈ 1.8 blocks/s, with a gentle organic wobble), climb up to `SOUL_BUBBLE_MAX_RISE` (24 blocks) or until hitting a solid ceiling, then pop in a burst of cyan soul droplets and a low blobby plop.
- **Column lighting (efficient, no dynamic-light shaders):** while rising, each bubble keeps a single invisible `minecraft:light[level=10]` block at its current air cell, moving/removing it only when crossing block boundaries and always clearing it on pop/discard.
- **Riding:** players and mobs can stand on top of a bubble and ride upward like a Nether elevator (no glider boost). Standing on a bubble deals **soul-only contact heat** — **Soulguard alone** lets you ride safely without taking damage (unlike swimming in the pool itself, which needs Soulguard + Fire Resistance).

## Block generators (owner)

Replaces World Tweaks' Overworld `water + lava source on soul sand → crying obsidian` rule (see [generators.md](generators.md)):

| Fluids meeting | Result |
|---|---|
| Regular lava meeting a **Soulfire Lava source** | **Crying Obsidian** (consumes the Soulfire Lava source) |
| Soulfire Lava meeting a **regular Lava source** | **Obsidian** (consumes the regular Lava source) |
| **Flowing Soulfire Lava + flowing regular Lava** | **Magma Block** |

*(Soulfire Lava + Blue Ice is left undecided for later; vanilla water+lava and World Tweaks' bedrock/deepslate, End stone, and regular lava + blue ice rules are unchanged.)*

## Open / deferred

- **Soulfire Lava + Blue Ice** generator (revisit later).
- **Lava fishing** (including Soulfire Lava pools; revisit after Soulfire Lava lands).

## Milestone test objectives

- **Core:** `soulfireLavaNetherOnlyAndCauldron` (bucket evaporates in Overworld, places in Nether, pours into Overworld cauldron, fuels 40,000 ticks).
- **Milestone (`SoulfireLavaGameTest`):**
  - `soulfireLavaGenerators`: regular lava → Soulfire Lava source makes Crying Obsidian; Soulfire Lava → regular Lava source makes Obsidian; flowing + flowing makes Magma Block;
  - `dripstoneConvertsFullLavaCauldron`: dripstone under Soulfire Lava converts a full Lava Cauldron to a Soulfire Lava Cauldron and leaves an empty cauldron alone;
  - `soulSandSpawnsRideableRisingBubble`: Soul Sand under Soulfire Lava spawns a rising `SoulBubble` that lifts a rider, places/cleans up its `minecraft:light` block, and pops cleanly;
  - `blazeTransformsAndSoulfireBurns` (with `-PwithMobs`): regular Blaze in Soulfire Lava becomes a Soulfire Blaze; living entity takes Soulfire burning; arrow through Soulfire Lava catches Soulfire.
- **Client part `soullava`:** 16x and 32x screenshots of a Soul Sand Valley pool with rising glowing blobby bubbles, a Soulfire Lava Cauldron, and the bucket in hand.
