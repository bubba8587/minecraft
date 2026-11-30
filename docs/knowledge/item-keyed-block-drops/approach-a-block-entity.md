<!-- dte:A2,B15 -->

# A. Blocks with a block entity: pure datapack (works)

Part of [Item-keyed block drops](README.md): scope, sources and the other parts are there.

## Verified claims

- `BlockItem#place` calls `blockEntity.applyComponentsFromItemStack(stack)` (src: common `world/item/BlockItem.java:111`). `BlockEntity#applyComponents` lets the block entity consume what it understands (`applyImplicitComponents`; `custom_name` for containers) and keeps **every other component of the stack's patch** (`item_name`, `custom_data`, `lore`, mod components, ...) in its `components` map, minus `block_entity_data` and `block_state` (src: common `world/level/block/entity/BlockEntity.java:279-296`). It is saved as `"components"` (same file `:100-102`, `:140`).
- `BlockEntity#collectComponents()` returns the kept map plus the implicit ones the block entity re-exports (`custom_name` for containers) (src: `BlockEntity.java:305-310`).
- The loot condition **`minecraft:match_block`** takes a full `BlockPredicate`: `blocks`, `state`, `nbt`, `components` (exact) and `predicates` (partial). With `components`/`predicates`/`nbt` it reads the **`BLOCK_ENTITY` loot parameter**, not the world (src: common `world/level/storage/loot/predicates/MatchBlock.java`, `advancements/predicates/BlockPredicate.java:85-97`, `DataComponentMatchers.java`). `block_state_property` no longer exists (`LootItemConditionTypes.java`).
- `location_check` with a `block` predicate reads the **world** at the origin. On a player break the block is already gone: `ServerPlayerGameMode#destroyBlock` captures the block entity, calls `level.removeBlock`, and only then `playerDestroy` → loot (src: common `server/level/ServerPlayerGameMode.java:286-326`). So `location_check` sees air there. Explosions run the loot with the block still present (`BlockBehaviour.java:167-185`), so `location_check` would behave differently by cause. **Use `match_block`.**
- The `BLOCK_ENTITY` parameter is supplied on player breaks (`Block#getDrops`, `Block.java:357-375`), explosions (`BlockBehaviour#onExplosionHit`) and `/loot ... mine`.
- Tested (packcheck, `mods/packcheck/src/gametest/.../ItemKeyedDropsGameTest.java`, all pass; refpack file `datapacks/refpack/data/minecraft/loot_table/blocks/barrel.json`):
  - `namedBarrelUsesItsOwnDrop`: a barrel placed by a survival player from an item named "Marked Barrel" has the name in `collectComponents()`, and mining it drops one diamond.
  - `customDataBarrelUsesItsOwnDropAndLocationCheckSeesAir`: an item with `custom_data {refpack_marker:1b}` keeps it in the block entity's `components()`; mining drops an emerald, **not** the gold ingot of the `location_check` branch listed first.
  - `unmarkedBarrelsKeepVanillaDrops`: a plain barrel drops a plain barrel; a barrel named "Some Other Name" drops a barrel with that name (vanilla `copy_components` kept).
  - `tools/packload.py refpack` loads the override clean on the vanilla server.

## JSON (refpack's barrel, the pattern to copy)

One pool, one `alternatives` entry: the first child whose condition passes wins; the last child is the vanilla entry unchanged.
```json
{
  "type": "minecraft:block",
  "pools": [ {
    "rolls": 1,
    "condition": { "type": "minecraft:survives_explosion" },
    "entries": [ { "type": "minecraft:alternatives", "children": [
      { "type": "minecraft:item", "name": "minecraft:diamond",
        "condition": { "type": "minecraft:match_block", "blocks": "minecraft:barrel",
                       "components": { "minecraft:custom_name": "Marked Barrel" } } },
      { "type": "minecraft:item", "name": "minecraft:emerald",
        "condition": { "type": "minecraft:match_block", "blocks": "minecraft:barrel",
                       "predicates": { "minecraft:custom_data": "{refpack_marker:1b}" } } },
      { "type": "minecraft:item", "name": "minecraft:barrel",
        "modifier": { "type": "minecraft:copy_components", "source": "block_entity", "include": [ "minecraft:custom_name" ] } }
    ] } ]
  } ],
  "random_sequence": "minecraft:blocks/barrel"
}
```
For a recipe-made item with a name, match its `item_name`: `"components": { "minecraft:item_name": "Synthetic Thing" }`. To branch to a whole table, use a child `{ "type": "minecraft:loot_table", "value": "<ns>:blocks/<name>", "condition": {...} }`; it counts as matched even if that table drops nothing.

## Gotchas

- **`custom_name` is forgeable**: any survival player can rename a plain item in an anvil. Key on `item_name` (only recipes, loot or commands set it) or `custom_data` for anything that matters.
- `components` is an **exact** match on the value: a name with colour or italics is a different text component. `predicates.custom_data` is a partial NBT match (extra keys are fine).
- Containers still spill their contents through their own code; the loot table only decides the block's own drop.
- Keep the vanilla entry last and unchanged, and re-check it on each Minecraft update (B10): an override replaces vanilla's file completely.
- Overriding a vanilla loot table clashes with any other pack that overrides the same file (the higher pack wins). Fabric mods can instead add to it with `LootTableEvents.MODIFY` (`fapi:fabric-loot-api-v3`).

## Vanilla blocks with a block entity (26.3)

From `BlockEntityTypes` (src: common `world/level/block/entity/BlockEntityTypes.java`): furnace, blast furnace, smoker, chest (and copper chests), trapped chest, ender chest, barrel, shulker boxes, hopper, dispenser, dropper, crafter, brewing stand, beacon, conduit, jukebox, lectern, chiseled bookshelf, shelf, enchanting table, all signs and hanging signs, banners, skulls/heads, bell, campfire/soul campfire, beehive/bee nest, decorated pot, suspicious sand/gravel (brushable), sculk sensor, calibrated sculk sensor, sculk catalyst, sculk shrieker, daylight detector, comparator, creaking heart, copper golem statue, potent sulfur, vault, trial spawner, spawner, end portal, end gateway, piston head (moving), command/structure/jigsaw/test blocks. Every other block (ores, stone, logs, planks, glass, wool, and in 26.3 also beds) has none: use C.
