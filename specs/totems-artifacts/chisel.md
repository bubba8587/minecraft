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
- **Carved:** one layer in vanilla's block-crack blend (`RenderTypes.crumbling`: `DST_COLOR, SRC_COLOR`, so the result is the block's colour times twice the rune's shade, unlit and unshaded). Shade 0.5 leaves the block as it is; a carved rune at 0.32 makes those pixels 64 % as bright **in the block's own colours** (brown on sandstone, dark grey on stone), never a neutral grey laid over it. It follows the world's light because the block under it does.
- **Lit:** the shade eases to 0.85 (the block's own colours at 1.7x) and a second layer adds light on top (`energySwirl` with no scroll: vanilla's charged-creeper aura pipeline, additive, full bright, marked EMISSIVE so shader packs can bloom it), so lit runes glow on dark blocks and at night too. Lighting up and going out take 0.5 s.
- **What lights a rune:** its block is redstone-powered (`hasNeighborSignal`, read on the client), or it is a cell of a solved rune panel (the carving's `lit` flag, set by `RunePanel.carved` for every cell when the panel is solved and cleared when it stops being). Distance doesn't.

| | Shade (0.5 = block as is) | Added light |
|---|---|---|
| Carved | 0.32 (64 % bright) | none |
| Lit | 0.85 (170 % bright) | 0.3 |
| 32-64 blocks | eases to 0.5 (gone by 64) | eases to none |

Numbers in `ChiselTuning` (RUNES, CARVED_SHADE, LIT_SHADE, LIT_GLOW, LIGHT_SECONDS, FADE_START, DRAW_RANGE, FACE_OFFSET, RUNE_PIXEL). Shader-pack behaviour (Iris) is untested.

## Not vanilla, and why

- Vanilla has no per-face decal. Text displays and item frames are entities: they don't follow a block when it breaks, can't fade by distance, and a carved wall would be hundreds of entities. Signs are blocks (B15) and only on some faces. So carvings are chunk data drawn by our renderer, on vanilla's font texture and render types.
- Prior art (`tools/prior-art.py "chisel rune carve symbol overlay on block face glow"`): nothing for 26.3.

## Tests

- Unit `chisel/RunesTest`: the click cycle (blank, 0 ... 25, blank; sneaking backward) and the fade (full inside 8, never brighter going away, 45 % at 64).
- Core game test `chiselCyclesRunesAndBreakingClearsThem` (body in `ChiselGameTest`): clicks cycle one face through every rune and back to blank; two faces keep their own; replacing the block clears both.
- Client part `runes` (`RunesClientGameTest`): a wall of six materials with 24 runes on its face, runes on top, on a slab's top and side, from 4, 14 and 30 blocks, at night and from above.
