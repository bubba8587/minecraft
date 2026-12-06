<!-- dte:C6,B15,B17 -->
# Totems & Artifacts: the Chisel and carved runes

Part of the [Bubba's Totems & Artifacts spec](README.md). Player page: `Chisel.md`. The rune puzzle in relic vaults: [relics](relics.md#the-rune-panel).

Owner's design (2026-12-06): one stick and one iron make a Chisel that overlays a rune on any block face; clicking again changes to the next rune. The runes are vanilla's enchanting-table letters. A carving is a darker pattern in the block's own colours, and glows brighter when triggered, not by coming near (owner, 2026-12-06).

## The item

- `bubbas_totems_artifacts:chisel`, stacks to 1, no durability. Shaped recipe: iron ingot over stick (`data/.../recipe/chisel.json`). In the Totems & Artifacts creative tab.
- **Use on a block face:** the face's rune goes to the next one: blank, a, b ... z, blank. **Sneaking:** the one before. The block's own hit sound plays. Works on any block, any face (the clicked face), in survival and creative; not where the player may not build (`Player.mayUseItemAt`, so adventure mode and spawn protection hold).
- **No new block (B15):** a carving is data on the chunk, not a block or block state, so every block can carry one and no block is added.

## Runes

- 26 runes: letters a to z of vanilla's `alt` font, the enchanting table's Standard Galactic letters (`textures/font/ascii_sga.png`). No rune art of our own; a resource pack that redraws the enchanting letters redraws the runes.
- Stored per chunk (`ModAttachments.RUNES`, a list of (pos, face, rune)), saved with the chunk and synced to every player who has it (Fabric data attachments, `AttachmentSyncPredicate.all()`).
- **Gone with its block:** when a block becomes a different block (mined, exploded, replaced, pushed) its runes are cleared (`LevelChunkRunesMixin`, at the end of `LevelChunk.setBlockState`, server only). A state change of the same block (a door opening, a furnace lighting) keeps them.

## How a rune is drawn (`client/chisel/RuneRenderer`)

- Fabric's `LevelRenderEvents.COLLECT_SUBMITS`: every carving within 64 blocks whose face isn't covered by a full block is a flat quad 0.004 off its face, sized to the block's shape (a slab's side gets a half-height rune), upright as seen from in front (top and bottom faces: north is up).
- **On the block's pixel grid (no mixels):** one font pixel is one pixel of a 16x block (1/16 block), so a letter is 7 pixels tall and its own width (1 to 5) wide, about 44 % of the face. Its corner snaps to the nearest 1/16 in world coordinates, so its pixels line up with the block texture's (and with a 32x pack's every other pixel).
- **Colour: the owner's art method** (clip the block's own texture to the rune, darken it slightly, lay it over the block as multiply at 95 %). Each set pixel of the letter (read from vanilla's `ascii_sga.png`) is its own 1/16 quad over the texel under it; its multiplier per channel is `1 - 0.95 + 0.95 x texel x darkening` (`RuneShade.multiplier`), so a rune keeps the texture's own light and dark, and its colour is the self-multiply's (deeper and a little more saturated, at 95 % slightly more neutral).
- **Even contrast:** a self-multiply darkens pale blocks barely and dark ones nearly to black, so the darkening is the one thing worked out per block (`RuneShade.carve`): the amount that puts the rune, on the block's average colour, a set CIELAB L* below it. Every block's runes differ from it by the same perceived amount.
- **Texel and block colour:** the model quad for the face under each rune pixel (same random seed as the chunk renderer), mapped through its corners to the sprite's pixel; textures are read once per loaded texture through the resource manager, so resource packs count (first frame; average over opaque pixels in linear light), times the quad's biome tint (grass, leaves). Steps are set for vanilla's north and south face shade (0.8, `REFERENCE_SHADE`).
- **Carved:** vanilla's block-crack blend (`RenderTypes.crumbling` over the font's white letter pixels: `DST_COLOR, SRC_COLOR`, block x 2 x vertex colour, unlit), so the block keeps its own light under the rune.
- **Lit:** the multiply eases to 1 and a second pass adds the block's hue at full value, scaled to a set L* above the block (`energySwirl` with no scroll: vanilla's charged-creeper aura pipeline, additive, full bright, marked EMISSIVE so shader packs can bloom it). Lit runes glow in the block's colour, at night too. Lighting up and going out take 0.5 s.
- **What lights a rune:** its block is redstone-powered (`hasNeighborSignal`, read on the client), or it is a cell of a solved rune panel (the carving's `lit` flag, set by `RunePanel.carved` for every cell when the panel is solved and cleared when it stops being). Distance doesn't.
- **Far off:** full strength to 48 blocks, eased to nothing by 64 (no pop).

Computed from vanilla 26.3 textures' average colours on a side face (`RuneShadeTest`, L* change from the block):

| Block | L* | Plain self-multiply | Carved | Lit |
|---|---|---|---|---|
| stone bricks | 42 | -25 | -14 | +22 |
| deepslate tiles | 19 | -16 | -14 | +22 |
| sandstone | 67 | -20 | -14 | +22 |
| red sandstone | 42 | -21 | -14 | +22 |
| oak planks | 47 | -25 | -14 | +22 |
| calcite | 73 | -17 | -14 | +22 |
| polished blackstone | 17 | -15 | -14 | +22 |
| obsidian | 4 | -4 | -4 (can't go darker) | +22 |
| lapis block | 24 | -19 | -14 | +22 |
| grass block (plains) | 35 | -24 | -14 | +22 |

Measured on screen (client part `runes`, south face at noon, `tools-local/rune_contrast.py` comparing the bare, carved and lit shots): carved -11.1 to -12.8 and lit +22.6 to +24.3 across all 12 wall blocks (the screen's daylight is a little dimmer than the reference, so the carving lands near -12). Colourfulness (CIELAB C*) of carved rune pixels against the bare block: red sandstone 46 vs 45.5, bricks 29 vs 21.5, lapis 38.5 vs 34.6, sandstone 26 vs 19; greys stay grey.

Numbers in `ChiselTuning` (RUNES, CARVE_LIGHTNESS, LIT_LIGHTNESS, REFERENCE_SHADE, CARVE_OPACITY, LIGHT_SECONDS, FADE_START, DRAW_RANGE, FACE_OFFSET, RUNE_PIXEL). Shader-pack behaviour (Iris) is untested.

## Not vanilla, and why

- Vanilla has no per-face decal. Text displays and item frames are entities: they don't follow a block when it breaks, can't fade by distance, and a carved wall would be hundreds of entities. Signs are blocks (B15) and only on some faces. So carvings are chunk data drawn by our renderer, on vanilla's font texture and render types.
- Prior art (`tools/prior-art.py "chisel rune carve symbol overlay on block face glow"`): nothing for 26.3.

## Tests

- Unit `chisel/RunesTest`: the click cycle (blank, 0 ... 25, blank; sneaking backward) and the distance fade (full to 48, gone at 64, never stronger going away).
- Unit `chisel/RuneShadeTest`: on 16 vanilla blocks' average colours, every carving (the owner's 95 % self-multiply with the darkening solved per block) is 14 L* darker and every lit rune 22 brighter (where the block leaves room), only darkening, channels kept in order; prints the table above.
- Core game test `chiselCyclesRunesAndBreakingClearsThem` (body in `ChiselGameTest`): clicks cycle one face through every rune and back to blank; two faces keep their own; replacing the block clears both.
- Client part `runes` (`RunesClientGameTest`): a wall of 12 blocks (bright, dark, plain, coloured) with 24 runes on its face and runes on top, a slab and a grass block. Shots bare, carved and lit from one spot (measured by `tools-local/rune_contrast.py`), then near, mid, far, lit near, at night (half powered) and from above.
- The solved panel lighting its runes, and going out when chiselled wrong again: in `RelicMapsGameTest.runePanelOpensVaults`.
