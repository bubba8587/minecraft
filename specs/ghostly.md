<!-- dte:C1,C6,B16 -->
<!-- covers: mods/bubbas_reworked_mobs/src/main/java/io/github/bubba8587/bubbas_reworked_mobs/api/Ghostly.java, mods/bubbas_reworked_mobs/src/client/java/io/github/bubba8587/bubbas_reworked_mobs/client/ghostly/*, mods/bubbas_reworked_mobs/src/client/java/io/github/bubba8587/bubbas_reworked_mobs/client/mixin/GhostlyRenderMixin.java -->
# The ghostly white look (shared, Reworked Mobs)

One look for every ghost in our mods: Totems & Artifacts' [Echoes](totems-artifacts/echoes.md) and the haunted camps' mobs. It lives in Reworked Mobs because both mods reach it there (Totems & Artifacts compiles against Reworked Mobs' API; Reworked Mobs never compiles against Totems & Artifacts, `totems-artifacts/independence.md`).

## The API (`io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly`; stable: add, don't change)

- `Ghostly.mark(Entity)` / `Ghostly.clear(Entity)` / `Ghostly.isGhostly(Entity)`: the mark is the attachment `bubbas_reworked_mobs:ghostly` (a boolean, saved with the entity, synced to every client tracking it). Mark on the server, before or after the entity is added; works on any living entity, vanilla or ours.
- `Ghostly.burst(ServerLevel, Entity)`: the death burst (30 end rods, 40 white ash, 16 souls rising from the body's middle, a soul-escape sound at pitch 1.3). It plays by itself for every marked entity that dies (`ServerLivingEntityEvents.AFTER_DEATH`); call it yourself for a ghost that leaves without dying.
- From Totems & Artifacts, through `compat/SleeperHook` (`markGhostly`, `isGhostly`, `ghostlyBurst`).

## What a marked entity looks like (client, `client/ghostly/GhostlyRendering`, `GhostlyRenderMixin`)

- **Lit from within:** its render state's light is set to full bright, so the body, armour, held items and every other layer draw at full light, by day and in the dark.
- **Pale, see-through and glowing:** the body (the model itself, not its layers) draws twice: with vanilla's `entityTranslucentEmissive` render type tinted `GhostlyRendering.TINT` = pale blue-white (214, 228, 255) at alpha 150 of 255, then again with vanilla's additive `eyes` render type tinted `GhostlyRendering.GLOW` (120, 132, 150), which pushes it toward white like light from within. Armour, held items and other layers stay solid, so gear reads clearly on a ghostly body.
- **Motes:** on each client tick, each visible ghostly living entity has a 1 in 3 chance of shedding a mote at a random point in its box: white ash (3 in 4) or a slow end rod (1 in 4), drifting up.
- How: a mixin on `LivingEntityRenderer` (vanilla has no render hook for a per-entity tint or render type) puts the mark on the render state (Fabric's `RenderStateDataKey` `GhostlyRendering.GHOSTLY`), sets the light, swaps the body's render type, and at the one `submitModel` call tints the body and adds the glow pass. Any renderer that extends `LivingEntityRenderer` gets it, so vanilla camp mobs need nothing more than the mark. A renderer that overrides `submit` wholesale would need the same three steps.

## Checking

Client part `echo` in Totems & Artifacts shows a marked vanilla zombie beside two Echoes, by day and at night.
