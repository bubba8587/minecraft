<!-- dte:C6,B15,B17 -->
# Totems & Artifacts: the Chisel and carved runes

Part of the [Bubba's Totems & Artifacts spec](README.md). Player page: `Chisel.md`. The rune puzzle in relic vaults: [relics](relics.md#the-rune-panel).

Owner's design (2026-12-06): one stick and one iron make a Chisel that overlays a rune on any block face; clicking again changes to the next rune. The runes are vanilla's enchanting-table letters. A carving is a darker pattern in the block's own colours, and glows brighter when triggered, not by coming near (owner, 2026-12-06).

## The item

- `bubbas_totems_artifacts:chisel`, stacks to 1, no durability. Shaped recipe: iron ingot over stick (`data/.../recipe/chisel.json`). In the Totems & Artifacts creative tab.
- **Use on a block face, cycling (the default):** the face's rune goes to the next one: blank, a, b ... z, blank. **Sneaking:** the one before. **With a picked rune:** one click carves it, and a click on a face that already has it blanks it (`Runes.click`). **With None picked:** every click blanks the face (a blank one stays blank), for clearing one rune without stepping through the cycle or toggling a picked one off. The block's own hit sound plays. Works on any face (the clicked face) of a full block (`Runes.carvable`: a full-cube shape, so not slabs, stairs, fences, panes or plants), in survival and creative; not where the player may not build (`Player.mayUseItemAt`, so adventure mode and spawn protection hold).
- **The rune picker:** sneak-use the Chisel in the air (`ChiselItem.use`, `UseItemCallback` on the client) opens `client/chisel/RunePickerScreen`: the 26 runes as glyph buttons in the `alt` font, two rows of 13, and Cycle and None buttons side by side below; the current choice is framed in white. A pick goes to the server as `ChiselPick.Payload` (hand, rune; `ChiselPick.CYCLE` -2 for Cycle, `NONE` -1 for None) and is stored on the stack as the synced component `ModComponents.CHISEL_RUNE` (-1 for None, 0 to 25 a rune, `Codec.intRange(-1, 25)`: saves from before None, 0 to 25, still load; absent means cycling). The screen doesn't pause the game. No tooltip (owner, 2026-12-14): the slot icon shows a picked rune.
- **Pick-block rune copy (`client/mixin/ChiselPickBlockMixin`):** middle-clicking (pick block, without sneaking) a carved face while holding the Chisel (main hand, or off hand while the main hand holds no block item, so building hands still pick blocks) sends `ChiselPick.Payload` to set the Chisel directly to that face's rune (leaving sneak-pick untouched for Reworked Mobs' `LayItemPickMixin`).
- **The slot overlay (`client/mixin/ChiselRuneSlotMixin`):** a Chisel with a picked rune draws that rune's glyph (the `alt` font, white, shadowed) at its slot's bottom right, where a stack count goes (`GuiGraphicsExtractor.itemDecorations`); cycling and None draw nothing. Client part `runes` shot `runes-hotbar`.
- **No new block (B15):** a carving is data on the chunk, not a block or block state, so every block can carry one and no block is added.

## Runes

- 26 runes: letters a to z of vanilla's `alt` font, the enchanting table's Standard Galactic letters (`textures/font/ascii_sga.png`). No rune art of our own; a resource pack that redraws the enchanting letters redraws the runes.
- Stored per chunk (`ModAttachments.RUNES`, a list of (pos, face, rune)), saved with the chunk and synced to every player who has it (Fabric data attachments, `AttachmentSyncPredicate.all()`).
- **Blank faces downstream:** a cleared face has no carving (`Runes.at` gives -1, `Runes.BLANK`), and every reader treats it as matching nothing: a rune panel's code is runes 0 to 25 only, so a blanked cell unsolves it and its runes go out (`RunePanel.carved`, fired after every Chisel click, None included); a Wander rune pattern needs its ref cell's rune (`RuneLink.solved`: target >= 0), so a blank never pays.
- **Gone with its block:** when a block becomes a different block (mined, exploded, replaced, pushed) its runes are cleared (`LevelChunkRunesMixin`, at the end of `LevelChunk.setBlockState`, server only), and any rune panel watching it goes out if no longer solved. A state change of the same block (a door opening, a piston extending, a furnace lighting) keeps them: while the block isn't a full cube its runes aren't drawn, and they show again when it is.

## How a rune is drawn (`client/chisel/RuneRenderer`)

- Fabric's `LevelRenderEvents.COLLECT_SUBMITS`: every carving within 64 blocks on a full block whose face isn't covered by a full block is drawn 0.004 off its face, upright as seen from in front (top and bottom faces: north is up).
- **On the block's pixel grid (no mixels):** one font pixel is one pixel of a 16x block (1/16 block), so a letter is 7 pixels tall and its own width (1 to 5) wide, about 44 % of the face. Its corner snaps to the nearest 1/16 in world coordinates, so its pixels line up with the block texture's (and with a 32x pack's every other pixel).
- **Colour: the owner's Krita layer stack**, reproduced exactly. A group in multiply mode at 60 % holding, in normal mode, bottom to top: a black rune; the block's own texture clipped to it (inherit alpha) at 95 %; an HSL Lightness -20 filter (HSL lightness times 0.8, hue and HSL saturation kept). Each set pixel of the letter (read from vanilla's `ascii_sga.png`) is its own 1/16 quad over the texel under it, and its multiplier is that group's colour for that texel (`RuneShade.multiplier`): `1 - 0.6 + 0.6 x lightness80%(0.95 x texel)`. The filter is what darkens near-white blocks (a multiply alone barely touches white) and keeps the shadow from going saturated (red runes are a deep brown-red, less colourful than the block).
- **Texel and block colour:** the model quad for the face under each rune pixel (same random seed as the chunk renderer), mapped through its corners to the sprite's pixel; textures are read once per loaded texture through the resource manager, so resource packs count (first frame; average over opaque pixels in linear light, for the lit light), times the quad's biome tint (grass, leaves). The lit step is set for vanilla's north and south face shade (0.8, `REFERENCE_SHADE`).
- **Carved:** vanilla's block-crack blend (`RenderTypes.crumbling` over the font's white letter pixels: `DST_COLOR, SRC_COLOR`, block x 2 x vertex colour, unlit), so the block keeps its own light under the rune.
- **Groove lip:** the uncut pixels just below, right and below-right of a stroke (`RuneGroove.lip`) are the block brightened by 8 % (`LIP`, a multiply of 1.08 in the same pass), the far wall of the cut catching vanilla's top-left light, so a rune reads as cut in rather than painted on. The lip fades out as the rune lights. Real depth (a normal map) only means anything under a shader pack: see the backlog's shader-pack item.
- **Lit:** a white layer over the rune at 45 % in normal blend, glowing (`LIT_OPACITY`), plus a soft 1-pixel white halo on surrounding pixels (14 % on cardinal neighbours `LIT_HALO_OPACITY`, 6 % on diagonal-only corners `LIT_HALO_CORNER_OPACITY`, clipped to the block face and only drawn while lit): the multiply eases to 1 (the block's own colour) and a second pass lays white over it (`RenderTypes.eyes`: vanilla's spider and enderman eyes pipeline, normal blend, full bright, marked EMISSIVE so shader packs can bloom it; a common vanilla pipeline, so a shader pack has it compiled before a rune first lights, where the charged-creeper `energySwirl` it replaced cost a hitch under Complementary). The white pass is submitted at order 1 so it draws after the multiply (drawn first, the white would be multiplied down to grey). Lit runes are a soft white with a gentle bloom and the block's colour showing through, at night a gentle glow. Lighting up and going out take 0.5 s. Inside The Beginning the white layer is 85 % (`BEGINNING_LIT_OPACITY`) so its always-lit runes read as white glyphs ([the-beginning.md](the-beginning.md)).
- **What lights a rune:** its block is redstone-powered (`hasNeighborSignal`, read on the client), or it is a cell of a solved rune panel (the carving's `lit` flag, set by `RunePanel.carved` for every cell when the panel is solved and cleared when it stops being). Distance doesn't, except for a Weathered Ruined Gate's runes (`Carving.glowsNear`, set only by the gate's worldgen): they light by the camera's distance, unlit beyond 24 blocks and full within 8 (`ChiselTuning.gateGlow`, [the-beginning.md](the-beginning.md)).
- **Glyphs to the vault:** a solved panel's lit runes each carry their panel's nearest vault (`Carving.toward`, set by `RunePanel.light`), with `Carving.intoBlock` set: glyphs fly only while a block stands there, so a broken vault draws none. A target without `intoBlock` is a spot, air by design (Wander' rune patterns aim at where the Wanderite pops out), and draws glyphs regardless. `Carving.glyphsTo(level)` is that rule in one place, read by the client and by tests (`RuneCarvings.glyphsTo`); saves from before the flag read it as set. On the client (`client/chisel/RuneParticles`, each tick, runes within 32 blocks, `PARTICLE_RANGE`) each sends vanilla's enchanting glyph (`ParticleTypes.ENCHANT`) on 1 tick in 8 (`PARTICLE_CHANCE`; a bookshelf to an enchanting table is 1 in 16), from a random spot over the rune to the vault's middle: aimed 1.2 above it, where vanilla's glyph ends its flight. A 3 x 3 panel sends about one a tick, like a full enchanting setup; a 2 x 2 about half that. Redstone-lit runes send none.
- **Far off:** full strength to 48 blocks, eased to nothing by 64 (no pop).

Computed from vanilla 26.3 textures' average colours on a side face (`RuneShadeTest`, L* change from the block):

| Block | L* | Carved | Lit |
|---|---|---|---|
| stone bricks | 42 | -16 | +27 |
| deepslate tiles | 19 | -11 | +39 |
| sandstone | 67 | -13 | +15 |
| red sandstone | 42 | -14 | +26 |
| oak planks | 47 | -16 | +25 |
| calcite | 73 | -13 | +12 |
| white wool | 77 | -12 | +11 |
| polished blackstone | 17 | -10 | +40 |
| obsidian | 4 | -2 | +47 |
| lapis block | 24 | -12 | +36 |
| gold block | 70 | -10 | +13 |
| grass block (plains) | 35 | -15 | +31 |

Measured on screen (client part `runes`, south face at noon, `tools-local/rune_contrast.py` comparing the bare, carved and lit shots): carved -12.5 to -13.6 on stone bricks, oak, bricks, spruce, tuff and red sandstone, -10 to -11 on deepslate, sandstone, calcite, lapis and wool, -9 on blackstone; lit +16 to +19 on calcite, wool and sandstone, +28 to +34 on mid-tone blocks, +39 to +42 on deepslate, lapis and blackstone (white at a fixed opacity lifts dark blocks most).

Numbers in `ChiselTuning` (RUNES, TEXTURE_OPACITY, LIGHTNESS_FILTER, GROUP_OPACITY, LIP, LIT_OPACITY, PARTICLE_CHANCE, PARTICLE_RANGE, REFERENCE_SHADE, LIGHT_SECONDS, FADE_START, DRAW_RANGE, FACE_OFFSET, RUNE_PIXEL). Shader-pack behaviour (Iris) is untested.

## For other mods

`api/RuneCarvings` (stable: add, don't change), used by [Bubba's Wander](../wanderings/README.md)' rune patterns: `at` (a face's rune, -1 blank), `carvable`, `carve` (on a chunk in worldgen, or a level; -1 clears), `light` / `lightAll` (lit, with an optional block its glyphs fly into), `lightAllToSpot` (the same, the glyphs flying to the spot itself, air or not), `lightFacesToSpot` / `clearFaces` (the same for faces on any sides, such as a monolith's columns: one write and one sync per chunk for the lot), `clearAll` (one face's panel), `glyphsTo` (where a face's glyphs fly now, or null), `near` (every carving in a box round a block, across chunks), and the Fabric event `CARVED`, fired on the server after each Chisel carving (after the rune panel check).

## Not vanilla, and why

- Vanilla has no per-face decal. Text displays and item frames are entities: they don't follow a block when it breaks, can't fade by distance, and a carved wall would be hundreds of entities. Signs are blocks (B15) and only on some faces. So carvings are chunk data drawn by our renderer, on vanilla's font texture and render types.
- Prior art (`tools/prior-art.py "chisel rune carve symbol overlay on block face glow"`): nothing for 26.3.

## Tests

- Unit `chisel/RunesTest`: the click cycle (blank, 0 ... 25, blank; sneaking backward), a picked rune (carves in one click from any rune, blanks on the next, sneaking or not), None (blanks every rune and blank, sneaking or not), the groove lip (below and right of a stroke, never on it) and the distance fade (full to 48, gone at 64, never stronger going away).
- Unit `chisel/RuneShadeTest`: the Krita stack on 16 vanilla blocks' average colours: carvings only darken and keep the block's hue, black gives black at the group's opacity, white is darkened by the filter, the lightness filter keeps hue, and every lit rune is brighter than its block; a Beginning rune is L* 85 or more on all 16; prints the table above.
- Core game test `chiselCyclesRunesAndBreakingClearsThem` (body in `ChiselGameTest`): clicks cycle one face through every rune and back to blank; a picked rune carves in one click and blanks on the second, and Cycle cycles again; None clears a carved face, leaves a blank one blank and leaves other faces alone; the saved pick round-trips for None and every rune and refuses 26 and -2; a two-cell rune panel lights when solved and None on one cell puts the other out; two faces keep their own; replacing the block clears both; a slab, stair and fence take no rune.
- Client part `runes` (`RunesClientGameTest`): a wall of 12 blocks (bright, dark, plain, coloured) with 24 runes on its face and runes on top, a slab (runes in its data, none drawn) and a grass block; six floating cubes (grass, oak log, glass, exposed copper, mossy cobblestone, crafting table) with a rune on every face, each from the front and from above a corner, then all from below and behind. A rune can vanish into a texture's own dark lines (the crafting table's front strip, a log's bark). Shots bare, carved and lit from one spot (measured by `tools-local/rune_contrast.py`), then near, mid, far, lit near, at night (half powered) and from above. Last, the rune picker: sneak-use in the air opens it (shot `runes-picker`), a mouse click on the fourth rune closes it and the server's Chisel holds rune 3.
- The solved panel lighting its runes, and going out when chiselled wrong again: in `RelicMapsGameTest.runePanelOpensVaults`.
