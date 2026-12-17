<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Clear Skies (`skies/ClearSkies`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's rule (2026-12-16): ending a storm costs the holder a lightning strike; a statue takes the strike instead; a beacon may do it for free. All three end the weather for the whole world, like `/weather clear` (`MinecraftServer.setWeatherParameters(RAIN_DELAY.sample, 0, false, false)`). Code: `skies/StormEnding`.

- **Used from the hand,** it ends the storm and lightning hits the player: vanilla's `thunderHit`, 5 damage, reduced by armor. Not used up and no cooldown (owner: weather doesn't come back that fast).
- **Right-clicking the statue** (anything in hand, not sneaking with a block) ends the storm and lightning hits the statue; nothing is hurt and the statue stays.
- **In a beacon,** each 4-second pulse has a 1 in 150 chance per pyramid layer (`TotemsTuning.CLEAR_SKIES_BEACON_CHANCE`) to end the storm, with no lightning: 10 / 5 / 3.3 / 2.5 minutes on average for 1 to 4 layers, against vanilla's 10-20 minutes of rain *(numbers: agent's choice)*. Beacon text: "Can end storms, sooner with more layers".
- **The bolt is harmless by itself** (`setVisualOnly`) *(agent's choice)*: no ground fire, so it can be used indoors or in a base, and no pets, villagers or creepers are hit.
- In clear weather nothing happens (PASS). While the rain fades out (about 4 s) the storm counts as over, so a second click never strikes again.
- **In a beacon or as a statue:** no rain, snow or lightning on the area's columns, sky to ground. No snow builds up and cauldrons don't fill; ice still forms in cold biomes. Beacon text: "Prevents rain, snow, and lightning in range".
  - Server: `TotemAreas.Kind.CLEAR_SKIES`, flattened each tick to column rectangles. Mixins on `Level.precipitationAt` (covers `isRainingAt`: lightning, wetness, rain putting out fire) and on `ServerLevel.tickPrecipitation`'s `isRaining` (snow layers, cauldrons).
  - Client: the rectangles are sent once a second, at once whenever they change (a statue placed or broken, a beacon area starting or ending), and to a player arriving in the level (joining or through a portal) (payload `bubbas_totems_artifacts:clear_skies`, with the dimension). `ClientLevelPrecipitationMixin` on `ClientLevel.getPrecipitationAt` stops rain drawing, splashes and sounds there. A copy older than 3 s, or from another dimension, is ignored.
- **Art:** calcite with a gold sun crown and a sky emblem (item and statue are builder art).
- Doesn't overlap a gem effect.
