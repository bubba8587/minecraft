<!-- dte:C8,C1,B15,B16,B17 -->
# World Tweaks: Soulfire Lava (owner's design)

Part of the [Bubba's World Tweaks spec](README.md).

A Nether-only glowing cyan lava found in Soul Sand Valleys, built around the repo's [Soulfire](../soulfire.md) rules (fire + soul element) and World Tweaks' lava/generator systems. Lives in **Bubba's World Tweaks** and hooks softly into **Bubba's Reworked Mobs** by registry/attachment ID when both are loaded (no compile dependency).

## Dimension rule (owner)

- **Nether-only:** placing a **Soulfire Lava Bucket** outside the Nether (Overworld or End) evaporates it into cyan soul wisps (`soul` + `soul_fire_flame` particles + soul escape/extinguish sound) and empties the bucket, mirroring water in the Nether.
- **Cauldron exception:** just like water in a Nether cauldron, a Soulfire Lava Bucket **can** be poured into an empty cauldron in any dimension to make a **Soulfire Lava Cauldron** (and scooped back out with an empty bucket). Pick block on it gives a cauldron, as on vanilla's filled cauldrons (`Item.BY_BLOCK` alias).

## Lava to vanilla

- **Soulfire Lava is in `#minecraft:lava`**, so every vanilla lava check sees it: entities are in lava (swim and move slowly as in lava, lava current, fire-immune mobs float), mobs won't path into it (`LiquidBlock.isPathfindable`), striders walk and warm up on it, items float on it, magma cubes and ghasts treat it as lava, and the camera under it gets lava's thick fog, coloured **0x006167** instead of lava's 0x991900 (same OKLab lightness ratio to the pool's mean colour, `SOUL_LAVA_FOG_RGB`; client `SoulfireLavaFogMixin`). Before, none of this applied: players fell through it like air and mobs walked in.
- Our rules that mean ordinary lava ask for it explicitly (`SoulfireLava.isRegularLava`): the three generators below, lava geysers (only in ordinary lava), and Soulfire Lava's own spread. Vanilla lava's own reactions (water to obsidian or cobble, blue ice to basalt) are skipped for Soulfire Lava; its own blue ice rule is below.

## Fire + Soulfire element (owner)

- **Light:** level **10** (same as vanilla soul fire, dimmer and moodier than orange lava's 15). The fluid's own surface renders full-bright (vanilla's `emissiveRendering`, as magma blocks use), so the pool glows while lighting its surroundings at 10.
- **Items:** burns dropped items just like vanilla lava (fireproof / Netherite items survive).
- **Fire spread:** spreads fire to nearby air/flammable blocks like vanilla lava using `BaseFireBlock.getState` (blue **soul fire** on soul sand/soil, normal fire on flammables).
- **Entities:**
  - Sets Soulfire burning and deals its own contact damage in place of vanilla lava's (`SoulfireHook.lavaHurt` to Reworked Mobs' `SoulBurning.hurtBySoulLava`, type `bubbas_reworked_mobs:soul_lava`; vanilla skips the burn tick while an entity is in lava, so the soul part has to ride on the contact hit). Every half second: the living take 6 (lava's 4 x `SOUL_BONUS` 1.5), undead take vanilla lava's 4, and under Fire Resistance the living still take the soul part, 2, as `soul_sear` (vanilla lava: 4, and 0 under Fire Resistance). So: living take the soul bonus, undead ignore the soul part, Fire Resistance blocks the fire/lava half; **Soulguard makes it harmless** (owner, 2026-12-03): no lava ignite, lava damage or Soulfire, from the fluid or its cauldron (`SoulfireLava.entityInside`); Soulfire death bypasses totems without Soulguard). Without Reworked Mobs, burns like lava.
  - **Repels Piglins & Hoglins:** in `#minecraft:piglin_repellents` and `#minecraft:hoglin_repellents` (both fluid block and cauldron).
  - **Arrows:** arrows passing through Soulfire Lava (and vanilla Soul Fire in Reworked Mobs) catch blue Soulfire and inflict Soulfire burning on hit.
  - **Blaze transformation:** a regular **Blaze** touching Soulfire Lava transforms into a **Soulfire Blaze** (when Reworked Mobs is loaded) with a cyan soul burst.

## Fuel (owner)

- **Soulfire Lava Bucket** (`bubbas_world_tweaks:soulfire_lava_bucket`): furnace fuel for **40,000 ticks (200 items)** — exact 2× of vanilla Lava Bucket (20,000 ticks / 100 items), matching Soul Blaze Rod (24 items) vs Blaze Rod (12 items). Uses 26.3's `cooking_fuel` component; leaves an empty bucket; Stoker Golems use it like any lava bucket.

## Worldgen & dripstone renewal (owner)

- **Natural pools:** small glowing cyan pools generating in **Soul Sand Valleys** (placed feature in `minecraft:soul_sand_valley`, nestled into soul sand/soul soil hollows). Radius 2 to 4, two deep in the middle; a radius 4 pool has a 5x5 core two deep, so it counts as open lava for fishing treasure (`lava-fishing.md`).
- **Dripstone conversion:** Pointed Dripstone under a Soulfire Lava source drips cyan droplets; when it drips into an **already-full vanilla Lava Cauldron**, each drip has a chance (~2× vanilla lava dripstone's per-random-tick fill rate, ~9–10 min average) to convert the whole cauldron into a **Soulfire Lava Cauldron**. Dripping into an empty cauldron does nothing.

## Soul lava bubbles (owner)

- **Trigger:** Soul Sand under Soulfire Lava (up to `SOUL_BUBBLE_DEPTH` = 4 blocks down through Soulfire Lava, air above) makes the surface bubble, the soul sibling of lava bubbling over magma: same chance per display tick (`BUBBLE_CHANCE`), swell and pop timing, and plop. Natural Soul Sand Valley pools sit on soul sand, so they bubble.
- **Pop:** each bubble pops into one vanilla `soul` particle, the rising face that dissolves into cyan, as Soul Sand Valleys already show.
- **Particles only, client-side** (`soul_lava_bubble`, drawn by `LavaBubbleParticle` with `Provider::soul`, spawned from `SoulfireLavaFluid.animateTick`). No entity, no riding: the owner dropped the rideable bubble elevator on 2026-12-03 because a 3D bubble didn't look good.
- **Look:** our lava bubble frames recoloured onto the soul ramp, a little brighter than the pool (OKLab mean L 0.626 vs the pool's 0.610, as orange bubbles 0.616 sit on vanilla lava 0.617).

## Block generators (owner)

Replaces World Tweaks' Overworld `water + lava source on soul sand → crying obsidian` rule (see [generators.md](generators.md)):

| Fluids meeting | Result |
|---|---|
| Regular lava meeting a **Soulfire Lava source** | **Crying Obsidian** (consumes the Soulfire Lava source) |
| Soulfire Lava meeting a **regular Lava source** | **Obsidian** (consumes the regular Lava source) |
| **Flowing Soulfire Lava + flowing regular Lava** | **Magma Block** |

| Soulfire Lava meeting **Blue Ice** (owner, 2026-12-03) | **Soul Sand** over a soul sand floor, **Soul Soil** over any other (the Soulfire Lava becomes it) |

*(Vanilla water+lava and World Tweaks' bedrock/deepslate, End stone, and regular lava + blue ice rules are unchanged. Vanilla lava's own reactions are skipped for Soulfire Lava; water and Soulfire Lava can't meet.)*

## Open / deferred

- Fishing in Soulfire Lava: `lava-fishing.md` (its own table; the biggest natural pools have open lava).

## Milestone test objectives

- `soulfireLavaIsLavaToVanilla`: in `#minecraft:lava`, not pathfindable, a strider in it is in lava.
- `soulfireLavaMeetsBlueIce`: soul sand over soul sand, soul soil over stone, source and flowing.
- **Core:** `soulfireLavaNetherOnlyAndCauldron` (bucket evaporates in Overworld, places in Nether, pours into Overworld cauldron, fuels 40,000 ticks).
- **Milestone (`SoulfireLavaGameTest`):**
  - `soulfireLavaGenerators`: regular lava → Soulfire Lava source makes Crying Obsidian; Soulfire Lava → regular Lava source makes Obsidian; flowing + flowing makes Magma Block;
  - `dripstoneConvertsFullLavaCauldron`: dripstone under Soulfire Lava converts a full Lava Cauldron to a Soulfire Lava Cauldron and leaves an empty cauldron alone;
  - `blazeTransformsIntoSoulfireBlaze`: regular Blaze in Soulfire Lava becomes a Soulfire Blaze;
  - `soulguardSwimsInSoulfireLava`: a pig with Soulguard boots sits 60 ticks in Soulfire Lava at full health and not burning; a bare pig beside it is hurt.
- **Client part `soullava`:** 16x and 32x screenshots of a pool bubbling over soul sand, a Soulfire Lava Cauldron, and the bucket in hand; soulfire-lava-under and -under-spectator show the soul fog from inside a pool.
