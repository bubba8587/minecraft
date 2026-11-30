<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Growth (working name; `growth/Growth`, `TotemOfGrowthItem`, `compat/GrowthBeaconPayload`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

The owner wanted a verb-like name; still open. The Harvest idea was folded into Growth's planting (owner).

## Faster growth

- **What grows faster:** block tag `bubbas_totems_artifacts:growth_totem_boosts` (datapack-editable): `#minecraft:bee_growables` (crops, sweet berries, glow berry vines), `#minecraft:saplings`, sugar cane, cactus, bamboo (and its shoot), cocoa, nether wart, kelp, twisting and weeping vines, chorus flower.
- **How (B17):** extra **random ticks**, vanilla's own growth step, so light, farmland, room for a tree and so on stay vanilla's. Extra ticks are a multiple of vanilla's rate and follow the `random_tick_speed` rule. Sampling is vanilla's (random positions per chunk section, skipping sections with nothing that ticks and chunks vanilla isn't ticking).
- **Held:** a box 8 blocks each way from the holder (17x17x17, `GROWTH_RADIUS`), **+2x vanilla's rate (grows about 3x as fast;** `GROWTH_HELD_EXTRA`). Cost: a few hundred block lookups a tick at most.
- **In a beacon:** the beacon's whole area, **+1x per pyramid layer** (`GROWTH_BEACON_EXTRA_PER_LAYER`; 1 layer: 2x as fast ... 4 layers: 5x), every tick while the area lives; at most 2048 samples per area per tick (`GROWTH_MAX_SAMPLES_PER_TICK`; a 4-layer sky beacon wants about 2,700, a paired beacon up to about 13,000). Over the cap every ticking section of the area is thinned by the same fraction, so the whole area grows at the same reduced rate (milestone `growthOverCapReachesFarCorner`).
- **As a statue:** +1x (`GROWTH_STATUE_EXTRA`; twice as fast) within the statue radius.
- A plant that grows from an extra tick puffs two bone-meal sparkles.
- Screen line: "Crops and saplings grow Nx as fast".

## Planting dropped seeds

- Held, in a beacon or as a statue: every 2 s (`PLANT_CHECK_TICKS` 40), with a 35 % chance (`PLANT_CHANCE`), one random dropped plantable item in range is planted within 3 blocks (`PLANT_REACH`) of where it lies, **but never outside the area it was picked up from** (owner, 2026-11-24). So a statue plants within 5, held within 8, a beacon within its area. Test: `growthPlantsOnlyInsideItsArea` (milestone). Plantable = any item whose block is in `growth_totem_boosts` (seeds, carrots, potatoes, saplings, berries, nether wart...). Items circling a Gathering ring count.
- `Growth.plant`: 32 tries of `BlockPos.randomBetweenClosed`, y -3..+1, air plus `canSurvive`.
- **It needs room (owner):** a seed is planted only where vanilla's survival rules pass against the real neighbours (`canSurvive`), the spot above is open, and no wall face, log or (for non-crops) other plant is beside it, so what Growth plants can grow. Crops may sit in rows.
- **Never on top of another plant** (owner: it stacked sugar cane on sugar cane, and would do the same to bamboo and cactus): the block below must not be a plant (`Growth.isPlant`: the `growth_totem_boosts` tag, `#minecraft:flowers`, or any vanilla `VegetationBlock`).
- Never sweeps, harvests or gathers.

**Prior art:** growth accelerators and twerk mods (Crop Growth Modifier, Twerk Crop Growth, Sprinklerz); nothing on 26.3 as an item or beacon; hand-rolled (no library).
