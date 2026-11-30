<!-- dte:A2,B15 -->

# B. Blocks without a block entity, data only (does not work)

Part of [Item-keyed block drops](README.md): scope, sources and the other parts are there.

- An ore keeps nothing of the item but its block state. The only placement component that reaches a plain block is `minecraft:block_state`, and `BlockItemStateProperties#apply` silently **skips property names the block doesn't have** (src: common `world/item/component/BlockItemStateProperties.java:48-63`). Deepslate diamond ore has no properties, so there is nothing to set.
- No loot condition can see where the item came from: `match_block` sees the state (and block entity, none here); `location_check` sees air (A above).
- Tested (packcheck `ItemKeyedDropsGameTest.syntheticOreFromBlastingPlacesPlainOre`): bubbas_extra_recipes' `blast2diamond` result ("Synthetic Diamond Ore", an `item_name`) placed by a survival player and mined with an iron pickaxe drops one diamond, like natural ore. The same with `block_state {synthetic:"true"}` added (no mod loaded) also drops a diamond.
- The only data-only workaround would be a hack: a `placed_block` advancement trigger on the named item, a function that finds the placed position and summons a marker entity there, and a tick function that deletes diamonds dropped next to a marker whose block is gone. It misses pistons, explosions and many edge cases, costs a tick function, and was not tried. Not recommended (UNVERIFIED).
