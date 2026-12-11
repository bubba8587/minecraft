<!-- dte:C8,B17 -->
# World Tweaks: biome bands (`biome/BiomeBands`, `mixin/OverworldBiomeBuilderBandsMixin`)

Part of the [Bubba's World Tweaks spec](README.md).

**Owner (2026-12-11):** fewer of the biomes they dislike, by rank: savanna most, then jungle, then ice spikes and frozen oceans; badlands much less, desert fine (rarer acceptable). The owner's numbers (savanna 90 % less, jungle and the frozen ones 50 % less) are a guideline, not a goal: the ranking is what matters.

## How

- Overworld biomes have no weights: each owns a box of climate values (temperature, humidity, continentalness, erosion, weirdness), and a spot gets the biome whose box its climate falls in. A biome's share of the world is how often the climate lands in its box.
- The disliked biomes sit at the ends of the **temperature** map: savanna and jungle are the dry and wet ends of the **warm band**; ice spikes and frozen oceans are in the **frozen band**; desert and badlands are the **hot band**, left alone.
- So the band edges move (`WorldTweaksTuning`): the warm band's cool edge goes from 0.2 to 0.34 (`WARM_EDGE`; temperate biomes take the rest), the frozen band's warm edge from -0.45 to -0.58 (`FROZEN_EDGE`; cold biomes take the rest), and inside the warm band the dry biomes' wet edge from -0.1 to -0.35 (`WARM_DRY_EDGE`; the middle biome, forest, takes the rest). Each vanilla range's ends are moved along straight lines between the edges, so the table still tiles.
- **Windswept savanna** comes from windswept ground in any temperate, warm or hot climate that isn't very wet, so moving bands can't reach it; it now stays only where savanna itself grows (warm band, the two driest steps), and other windswept ground keeps the biome it would have had.
- Where: `OverworldBiomeBuilder.addSurfaceBiome`, the one place vanilla adds every surface biome, and `maybePickWindsweptSavannaBiome`. The table is built when a world loads, so every new chunk follows it.
- Each biome keeps vanilla's size and look; the warm-band and frozen ones just turn up less often.

## Numbers (report `biomeBands`, `python3 tools/report.py bubbas_world_tweaks biomeBands`, 22 s)

Surface biome shares over 4 seeds, a 24.6 km square each (94,864 samples), ours (vanilla, x ratio):

| Family | Share % |
|---|---|
| savanna, savanna plateau, windswept savanna | 0.46 (4.53, x0.1) |
| jungle, sparse jungle, bamboo jungle | 2.15 (4.3, x0.5) |
| ice spikes, frozen ocean, deep frozen ocean | 1.92 (3.81, x0.5) |
| desert and badlands | 5.29 (5.25, x1.01) |

Side effects, from the same report: lukewarm oceans x0.47, mangrove swamp x0.61, snowy plains, snowy taiga, frozen river and snowy beach about x0.5, stony peaks x0.6; temperate biomes grow (forest and plains x1.2, birch, dark forest, meadow, cherry grove and flower forest about x1.3), oceans x1.3 to x1.4 in the middle temperatures. The report also searches for the edges that hit the targets, so a new target is one run.

## Not vanilla, and why

Vanilla has no biome weights to change. Prior art (`tools/prior-art.py`): Biome Replacer swaps a biome out entirely and has no 26.4 build; TerraBlender (regions) has no 26.4 build either. The band edit is a small change to vanilla's own table.

## Limits

- Existing worlds: chunks already generated keep their biomes; new chunks follow the new bands, so old and new terrain can meet at a hard edge. A fresh world is cleanest.
- Terralith, if enabled, replaces the whole overworld table with its own, so these bands don't apply under it. Tectonic changes terrain noise but not temperature or humidity; untested with it (it is disabled in the owner's profile on 26.4).

## Tests

- Core and milestone `BiomeBandsGameTest.biomeSharesHitTheOwnersTargets`: on two seeds, savanna x0.1, jungle and frozen x0.5 (each within 0.07), desert and badlands within 0.1 of vanilla; and the live normal-world biome source agrees with the banded table at every checked point.
