<!-- dte:C1,B15,B17,B18 -->
# Spiders: Stormie's Spiders, rear-first reel, fall fix

Part of the [Reworked Mobs: spiders spec](README.md).

- **Fall-damage fix:** the released spider takes no fall damage (fall distance reset on the thread and at release); checked in `aMissTurnsItIntoAVanillaSpider` (the released spider lands at full health).
- **Stormie's Spiders is wired in.**
  - Reworked Mobs declares `"depends": {"stormiespiders": ">=3.3.1"}`, and the build compiles against it.
  - `gradle/stormies-spiders.gradle` is pinned to the Modrinth version ID `jTOAPFV5`. Pinning matters because `3.3.1-fabric` is also the version number of a 1.21.1 build, and Modrinth's maven serves that one.
  - Dev runs need a workaround. The jar carries a root `log4j2.xml`, so on the runtime classpath Fabric Loader treats it as a game library and then reports "needs fabricloader, which is missing". So the script keeps it off the classpath and loads it with `-Dfabric.addMods`.
  - The script is applied by `gradle/bubbas-deps.gradle` to Reworked Mobs and every mod that requires it, and by `testworldshots`.
  - A normal mods folder doesn't need any of this.
- **Nest sleepers stay ours until they turn vanilla.** NestSpider overrides Stormie's climber methods to report upright with no attachment, so Stormie's doesn't move or rotate them. Checked in screenshots: they hang still and upside down, and the drop, dangle, latch and reel are unchanged.
- **Hitbox note:** with Stormie's loaded, a spider's hitbox is narrower, 0.95 wide and 0.85 tall instead of 1.4 by 0.9 (its model is still drawn at vanilla size). So drops are a bit harder to land. Stormie's sets that size when the entity is made; vanilla's `refreshDimensions` (a pose or scale change) writes the vanilla size back after Stormie's hook runs, so a spider whose pose or scale changes is 1.4 wide again. Nothing changes a nest spider's pose or scale.
- **Rear-first reel (owner):**
  - The nest spider stays head-down for its whole time off the ceiling. The thread leaves its abdomen, and the victim hangs below its head. Checked in screenshots.
  - A giant hauling a catch up a trunk is posed the same way, with a pixel thread to the web. Its task and larder are synced to the client.
  - A client mixin into Stormie's `ClientEventHandlers.storeClimberDataForRenderState` skips Stormie's pose during that climb only.
- **Strands slow you like a cobweb block (owner):** exactly vanilla's `WebBlock` multiplier, including the Weaving effect case.
