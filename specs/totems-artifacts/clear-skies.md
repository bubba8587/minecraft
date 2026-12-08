<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Clear Skies (`skies/ClearSkies`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Used in rain or a storm,** it ends the weather like `/weather clear` (`MinecraftServer.setWeatherParameters(RAIN_DELAY.sample, 0, false, false)`). It isn't used up and has no cooldown (owner: weather doesn't come back that fast). In clear weather nothing happens (PASS).
- **In a beacon or as a statue:** no rain, snow or lightning on the area's columns, sky to ground. No snow builds up and cauldrons don't fill; ice still forms in cold biomes. Beacon text: "Prevents rain, snow, and lightning in range".
  - Server: `TotemAreas.Kind.CLEAR_SKIES`, flattened each tick to column rectangles. Mixins on `Level.precipitationAt` (covers `isRainingAt`: lightning, wetness, rain putting out fire) and on `ServerLevel.tickPrecipitation`'s `isRaining` (snow layers, cauldrons).
  - Client: the rectangles are sent once a second, at once whenever they change (a statue placed or broken, a beacon area starting or ending), and to a player arriving in the level (joining or through a portal) (payload `bubbas_totems_artifacts:clear_skies`, with the dimension). `ClientLevelPrecipitationMixin` on `ClientLevel.getPrecipitationAt` stops rain drawing, splashes and sounds there. A copy older than 3 s, or from another dimension, is ignored.
- **Art:** calcite with a gold sun crown and a sky emblem (item and statue are builder art).
- Doesn't overlap a gem effect.
