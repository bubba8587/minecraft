<!-- dte:C1,B17,B18,B19,D2 -->
<!-- covers: tools/creeper-biome-textures.py -->
# Creepers: biome skins

Part of the [Reworked Mobs: creepers spec](README.md).

Look only: every creeper wears a skin from the biome it first appeared in, recoloured from vanilla's creeper. Tree biomes take their trunk's bark colours, treeless biomes their ground block's colours. No behaviour change and no new mob. Goal (owner): near-perfect camouflage against the biome's trunk or ground, with a readable face.

## Skins

| Skin id | Palette source | Biomes |
|---|---|---|
| oak | oak log | forest, flower forest, swamp |
| birch | birch log | birch forest, old growth birch forest |
| spruce | spruce log | all taigas, grove, windswept forest |
| jungle | jungle log | all jungles |
| acacia | acacia log | all savannas |
| dark_oak | dark oak log | dark forest |
| mangrove | mangrove log | mangrove swamp |
| cherry | cherry log | cherry grove |
| pale_oak | pale oak log | pale garden |
| poplar | poplar log | dappled forest |
| plains | `grass_block_top`, colormap 0.8/0.4 | plains, sunflower plains |
| meadow | `grass_block_top`, colormap 0.5/0.8 | meadow |
| sand | sand | desert, beach |
| red_sand | red sand | all badlands |
| snow | snow | snowy plains, ice spikes, snowy slopes, snowy beach, frozen peaks, jagged peaks, frozen river |
| stone | stone | stony peaks, stony shore, windswept hills, windswept gravelly hills |
| mushroom_stem | `mushroom_stem` | mushroom fields (owner: mooshroom island creepers are mushroom stems) |
| dripstone | `dripstone_block` | dripstone caves |
| deepslate | `deepslate` | underground on deepslate-family ground or below y 0 (stone is the other underground skin) |
| sulfur | sulfur | sulfur caves |

Everywhere else (rivers, oceans, the Nether, the End, modded biomes) a creeper keeps the vanilla look; underground in the overworld it gets stone or deepslate (lush caves and deep dark included), except dripstone and sulfur caves. Snow creepers come out almost plain white (the snow texture's own colours). Charged creepers keep the normal charge overlay on top of their skin.

## How it's built

- The skin is the attachment `bubbas_reworked_mobs:creeper_skin` (an Identifier) on the creeper: a persistent Fabric data attachment, saved with the entity and synced to all clients (`AttachmentSyncPredicate.all()`). The value `bubbas_reworked_mobs:vanilla` means the vanilla look. A creeper keeps its skin for life, even in another biome.
- Picked in `ServerEntityEvents.ENTITY_LOAD` when the creeper has no skin yet, from the biome at its block position. That covers every spawn path (natural, spawner, egg, command with or without NBT, structure, conversion), because `finalizeSpawn` always runs before the entity is added, and creepers from old saves get a skin the first time they load. No mixin on `finalizeSpawn`.
- Mapping: biome tags `data/<ns>/tags/worldgen/biome/creeper_skin/<skin>.json`. A biome in several such tags takes the first by tag id (alphabetical). Skin id = tag namespace + the path after `creeper_skin/`. Packs extend it: add biomes to `bubbas_reworked_mobs:creeper_skin/<skin>`, or add a tag `<ns>:creeper_skin/<name>` plus a texture `<ns>:textures/entity/creeper/biome/<name>.png` for a new skin.
- Client: `CreeperRendererSkinMixin` stores the texture in the render state (`CreeperRenderStateSkinMixin`) at extract time and swaps `getTextureLocation`'s result only while it is still vanilla's `creeper.png`, so another mod that changes the creeper texture wins. `CreeperPowerLayer` (charged overlay) is untouched.
- Code: `creeper/look/CreeperSkins.java` (main), `client/creeper/CreeperSkinState.java`, `client/mixin/CreeperRenderer{,State}SkinMixin.java`, one line in the `BubbasReworkedMobs` init.

## Art method (`tools/creeper-biome-textures.py`)

- Skins are vanilla's creeper recoloured pixel for pixel, no redraw (owner). Rerun the script with `--base16`/`--base32` for a new base creeper. Inputs: `--base16`, `--base32` (base creepers), `--mcsrc` (vanilla assets; default: the client jar through `tools/vanilla_jar.py`), `--faithful32` (Faithful 32x zip or folder; default: `tools/faithful32.py` at its pinned commit), `--sheet` (contact sheet).
- Palettes: the log side texture for tree biomes; the ground block for treeless ones (sand, red_sand, snow, stone, dripstone_block, sulfur); `grass_block_top` tinted by the grass colormap for plains (0.8/0.4) and meadow (0.5/0.8) (owner, 2026-11-25: creepers there will usually find real cover); mushroom stem for mushroom fields.
- Distribution match by OKLch lightness (owner asked for a better match, 2026-11-25): each creeper colour's rank among the body's pixels (dark to light, pixel-weighted, mid-rank) picks the source colour at the same rank among the source texture's pixels. So each source colour turns up on the creeper about as often as in the source (birch mostly white with few dark marks).
- Exact colours only (owner): every output pixel is a colour that exists in the source texture (after the grass tint for plains and meadow), except on the face (owner, 2026-11-24): the base's **black** face pixels stay black, and its **noticeably darker** face pixels are ranked among themselves by lightness, take the source colour at that rank of the source's distribution, and are blended 50 % toward black (`FACE_BLEND`), so they keep vanilla's dark-to-less-dark variety instead of one flat colour (owner, 2026-11-25). The rest of the face maps like any other pixel. The face is left out of the range statistics.
- Face pixels, found by value on the head front (UV 8..16, 8..16): black below OKLab L 0.05 (`BLACK`); noticeably darker from 0.05 to 0.5 (`DARK16`, `DARK32`; owner, 2026-11-25: the eyes' top corners and the mouth's top-left, vanilla L 0.42, count too; the next lightest face pixel is 0.58).
  - 16x vanilla: black (10,11) (13,11) (11,13) (12,13) (10..13,14), the inner bottom of each eye and the middle of the mouth; darker (9,10) (10,10) (13,10) (14,10) (9,11) (14,11) (11,12) (12,12) (10,13) (13,13) (10,15) (13,15).
  - 32x Faithful 32x: its black eye and mouth centres stay black; the darker pixels round them (Faithful 32x's eye and mouth rims, L 0.31-0.42) are blended.
- 32x (owner): the same recolour run on Faithful 32x's own creeper (128x64) with Faithful 32x's own log and ground textures (through `tools/faithful32.py`, pinned; `--faithful32` overrides), sulfur included. The 16x set stays vanilla creeper plus vanilla textures.
- Credit: `mods/bubbas_reworked_mobs/CREDITS.md` and `resourcepacks/bubbas_32x/CREDITS.md`. Before release, the Reworked Mobs Modrinth listing and player docs page need the Faithful 32x credit and links too (`specs/textures.md` Credit).
- Checked in game: a birch creeper peeking from behind a birch trunk, and a sand creeper against a sand wall.

## Builder's choices (biome skins; owner to review)

1. Poplar (new in 26.3, dappled forest) is on the trunk list.
2. Plains and meadow get separate grass skins (different grass tints).
3. Mixed biomes: windswept hills -> stone (mostly grass and stone, few trees); windswept forest -> spruce; swamp -> oak; wooded badlands -> red sand; frozen river -> snow; lush caves and deep dark stay vanilla.
4. `ENTITY_LOAD` instead of a `finalizeSpawn` mixin (same result, also covers old saves and NBT summons).
