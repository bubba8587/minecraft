<!-- dte:A2,B15 -->

# D. Position memory (fallback)

Part of [Item-keyed block drops](README.md): scope, sources and the other parts are there.

Store "synthetic" per position in a chunk attachment when the item is placed (`../no-new-blocks/data-on-existing-blocks.md#where-to-store-per-block-data`, proven by refmod `barrelTallyLivesInChunkAttachmentAndSurvivesChunkSaveLoad` and `barrelTallyClearedWhenBarrelRemoved`), then change drops in code (`LootTableEvents.MODIFY_DROPS` checking the attachment at the loot origin, or a mixin) and clean up on removal (`../no-new-blocks/data-on-existing-blocks.md#cleaning-up-when-the-block-goes`).
- Works for any block and any data (a whole component map, an owner, a timestamp), with no state change and no client requirement: vanilla clients can join if nothing else needs the mod there.
- Costs: more code (placement hook, drop hook, cleanup, validate-on-read). The mark is **lost when the block moves**: pistons (ores are pushable), `/clone`, structure blocks, WorldEdit-style tools, falling blocks. Explosions and non-player removals need the `affectNeighborsAfterRemoval` mixin pattern, and removals without neighbour updates leave stale entries (validate on read). Silk touch must be handled in code to give the marked item back.
- Use it when C can't express the data or the block's states must stay untouched. For Synthetic Diamond Ore, C is simpler and more robust.
