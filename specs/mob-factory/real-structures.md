<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: Fabricators as real structures (designed, not built)

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

- **Owner:** "fabricators are supposed to be real structures, it would be neat if they were near ancient cities but its not a requirement." So: a Fabricator structure with **its own placement grid**; being near an ancient city is a nice-to-have, not a rule. Then vanilla explorer maps, `/locate` and the Totem of Seeking point straight at it, and the map trade could go back to vanilla's `exploration_map` (it now uses `bubbas_reworked_mobs:fabricator_map`, which already marks the Fabricator itself).
- **Builder's proposed shape:**
  - a `Structure` type `ancient_fabricator` with a random-spread structure set (spacing about the ancient cities' 24, its own salt) and biomes `#minecraft:has_structure/ancient_city` (deep dark), so they still tend to sit near cities;
  - its piece builds today's `FactoryDesign`; when a city happens to be within reach (`findNearestMapStructure` on ancient cities at generation), the tunnel heads to it, else the Fabricator stands alone;
  - `FabricatorSites` (cell-from-city computation, saved states, the locate command, the tick) moves to the structure starts, as camps did (`specs/vanilla-subsystems.md`: structure references round players, saved state per start).
- **Owner call:** worlds already generated keep their old Fabricators only if the old feature stays registered for them.
- **For the map X:** vanilla explorer maps and `/locate` mark a random-spread structure's **placement chunk** plus one fixed `locate_offset`, so the Fabricator piece must start at (or a fixed offset from) its own placement chunk for the X to land on it.
