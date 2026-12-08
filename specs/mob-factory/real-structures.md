<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: Fabricators as real structures (built)

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

- **Owner:** "fabricators are supposed to be real structures, it would be neat if they were near ancient cities but its not a requirement."
- **How it works:**
  - `Structure` type `bubbas_reworked_mobs:ancient_fabricator` (`FabricatorStructure`, `FabricatorPiece`), `step: underground_decoration`, biomes `#minecraft:has_structure/ancient_city` (deep dark).
  - Structure set `bubbas_reworked_mobs:ancient_fabricators`: random spread, spacing 24, separation 8, salt `20261203`, `locate_offset: [8, 0, 8]`, `exclusion_zone` against `minecraft:ancient_cities` (`chunk_count: 8`).
  - At `STRUCTURE_STARTS`, `FabricatorStructure` checks the underground biome at `y = -27` and looks at surrounding ancient-city cells: each candidate city is checked the way vanilla's `/locate` checks one (`Structure.findValidGenerationPoint`, as `StructureCheck.canCreateStructure`: the city's centre piece placed and its biome at that centre), so a cell whose city would fail at the deep dark's edge links nothing, and distances are to the city's real centre; if a city is closer than 128 blocks, the spot is skipped; if a city is 128–195 blocks away, the Fabricator turns to face it and digs its tunnel straight into the city's outer ring (tunnel end stays within the 8-chunk structure reference radius); otherwise it stands alone with its winding entrance tunnel.
  - `FabricatorPiece` uses a cheap conservative `BoundingBox` so `/locate`, explorer maps, and the Totem of Seeking never compute `FactoryDesign` during `STRUCTURE_STARTS`; `postProcess` places each chunk's slice lazily.
  - `FabricatorSites` reads loaded structure starts (and hand-placed saved sites); `ancient_fabricator locate` loads `STRUCTURE_STARTS` within 3000 blocks.
  - Cartographer `fabricator_map` trade uses vanilla `minecraft:exploration_map` targeting `#bubbas_reworked_mobs:on_fabricator_maps`; `locate_offset: [8, 0, 8]` puts the X directly on the Fabricator's origin.
  - Legacy `FabricatorFeature` codec stays registered so older worlds load cleanly, but it is no longer injected into biomes.
