<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: dormant undead are real blocks

Part of the [Reworked Mobs: undead spec](README.md).

Dormant undead ("sleepers") are real blocks, not entities or display-entity pseudo-blocks. They can be mined into items (see [robbing, mining and placing](robbing-and-mining.md)), cost nothing to tick in large numbers, and never count against mob caps. Waking one replaces the block with a real mob. This is a technical choice, so it lives here rather than in the tree; B15 fewNewBlocks is satisfied because the owner gave the reason for these blocks.

- **Model:** vanilla's copper golem statue: block + block entity, **no ticker**.
  - Blockstate: `facing`, `pose`, `waterlogged` (plus `resting`, see `specs/graveyards.md` "The resting dead").
  - Block entity: the gear as the vanilla `minecraft:container` component, a lazy gear loot table (rolled on first interaction or wake), a wake cooldown and who woke it.
- Lying sleepers are one block with an overhanging model (collision stays one block).
- **Code layout:** one block class, one block entity type and one renderer serve every variant. A variant is one `UndeadVariant` entry (block + item `<name>_sleeper`, entity `woken_<name>`) plus one entry in the renderer's client table.

## Rendering

- **Now (placeholder art):** the block entity renderer draws the whole sleeper with the vanilla mob model and texture, one baked model per pose.
  - Gear uses vanilla's own `HumanoidArmorLayer` and `ItemInHandLayer` (they only need a `RenderLayerParent`), so armor, trims, dye and glint come free.
  - Poses are part rotations applied after the vanilla model's `setupAnim` (`SleeperPoses`, the pose table), so armor models pose identically.
  - The block's own model is particle-only.
- **Planned before release (hybrid):**
  - The body becomes a baked block model per pose (part of the chunk mesh, free per frame; 26.3 block models allow free per-element rotation), with our own 16x/32x body textures.
  - A block entity renderer draws only armor and held items, only when the sleeper has gear and is within 32 blocks.
  - Pose models and renderer poses are generated from one Java pose table by datagen so they never drift apart.
  - Armor in the renderer needs one client accessor mixin for the equipment asset manager.
- **Item icons (owner):** vanilla's own mob head item models: `minecraft:special` with the `minecraft:head` model, base `item/template_skull` and vanilla's skull transform, generated in `ModDataGenerator`.
  - Skeleton and zombie use their own head kinds.
  - Husk: the zombie head with texture override `minecraft:zombie/husk`. Stray: the skeleton head with `minecraft:skeleton/stray`. Drowned: the zombie head with the drowned texture. The override resolves to `textures/entity/<path>.png`.
  - No texture of our own, so nothing for `docs/art-todo.md`.
- **Outer layers:** `PosedHumanoid` takes an optional outer layer (model layer and texture), posed like the body: drowned `ModelLayers.DROWNED_OUTER_LAYER` + `drowned_outer_layer.png` (seaweed hair and rags), stray `STRAY_OUTER_LAYER` + `stray_overlay.png` (ragged clothes).
