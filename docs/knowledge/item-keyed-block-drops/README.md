<!-- dte:A2,B15 -->
# Item-keyed block drops without a new block (26.3)

Scope: making a **placed vanilla block** use its own drops depending on the **item it was placed from** (a name such as "Synthetic Diamond Ore", `custom_data`, other components), while the same block placed or generated normally keeps vanilla drops. No new block is registered (B15 fewNewBlocks). Minecraft 26.3, Fabric API 0.166.2+26.3, data pack format 121. Verified 2026-11-14 against the decompiled source (`common`/`vanilla` = `build/mcsrc/26.3/<x>/`), Fabric API's `26.3` branch (`fapi:<module>`) and the game tests named below. Related: `../no-new-blocks/README.md` (B15 toolbox), `../datapacks/README.md` (loot JSON shape in 26.3), `../mixins/README.md`, `../systems/networking.md`.

## Parts

- [approach-a-block-entity.md](approach-a-block-entity.md): Approach A: blocks with a block entity, pure datapack (works): verified claims, the JSON to copy, gotchas, which vanilla blocks have one.
- [approach-b-data-only.md](approach-b-data-only.md): Approach B: blocks without a block entity, data only (does not work, and why).
- [approach-c-added-property.md](approach-c-added-property.md): Approach C: a tiny mod adds a state property to the vanilla block (works): how, verified claims, network and registry implications, tests, Java, JSON, gotchas, and the exact files for bubbas_extra_recipes.
- [approach-d-position-memory.md](approach-d-position-memory.md): Approach D: position memory, the fallback.

## Summary and decision table

| Block has a block entity? | Mod allowed? | Approach | Status |
|---|---|---|---|
| yes (barrel, chest, furnace, sign, pot, ...; list below) | either | **A**: datapack only. The item's components are kept on the placed block entity; the block's loot table branches with `match_block` + `components`/`predicates` | works, tested |
| no (ores, stone, logs, most blocks) | no | **B**: nothing reliable exists in data alone | does not work, tested |
| no | yes | **C**: a tiny mod adds a boolean property (e.g. `synthetic`) to that vanilla block; then data does the rest (item `block_state` component, `match_block` on `state`) | works, tested |
| no, and the marker must be arbitrary data, or the block's states must not change | yes | **D**: per-position chunk attachment + code at break time | proven storage only (refmod 17b); fallback |

**Recommendation for Synthetic Diamond Ore:** approach C. Deepslate diamond ore has no block entity and no properties, so the item's name has nowhere to go once placed (B, proven). Adding `synthetic` to the ore's state is one small mixin; the recipe, the loot tables and the "drop nothing" rule stay in the datapack. The mark is part of the block state, so it survives pistons, `/clone`, structures, silk touch and chunk saves with no extra code, and old worlds load unchanged.

**General rule:** block entity → A (key on `item_name` or `custom_data`, not `custom_name`). No block entity → C if a mod is fine. D only when C can't express it.

---

**Reopen if** (owner, 2026-11-14): Minecraft adds more data-driven blocks, or lets blocks without a block entity carry data from their item. Then every use of approach C (an added property on a vanilla block) should move to the pure-data version, merging back toward vanilla, and the tiny mod parts and their mod-required-on-both-sides cost go away. Current uses: Synthetic Diamond Ore (`specs/extra-recipes-mod.md`). Check on every Minecraft release (CLAUDE.md, New Minecraft release).

## Where to look

- Loot: common `world/level/storage/loot/predicates/{MatchBlock,LocationCheck,LootItemConditionTypes}.java`, `advancements/predicates/{BlockPredicate,DataComponentMatchers,StatePropertiesPredicate,LocationPredicate}.java`, `world/level/storage/loot/entries/NestedLootTable.java`.
- Placement and block entity components: `world/item/BlockItem.java`, `world/item/component/BlockItemStateProperties.java`, `world/level/block/entity/BlockEntity.java`.
- Breaking: `server/level/ServerPlayerGameMode.java#destroyBlock`, `world/level/block/Block.java#getDrops/dropResources`, `DropExperienceBlock.java`.
- States: `world/level/block/Block.java` (constructor), `state/StateDefinition.java`, `state/StateHolder.java#codec`, `state/BlockState.java`, `nbt/NbtUtils.java#readBlockState`.
- Sync: `fapi:fabric-registry-sync-v0` `StateIdTracker`, `RegistrySyncManager#configureClient`; `fapi:fabric-networking-api-v1` `ServerConfigurationConnectionEvents`, `ServerConfigurationNetworking`.
- Proof: `datapacks/refpack/data/minecraft/loot_table/blocks/barrel.json`, `mods/packcheck/src/gametest/java/io/github/bubba8587/packcheck/test/ItemKeyedDropsGameTest.java`, `mods/refmod/src/main/java/io/github/bubba8587/refmod/{blockstate,mixin,network}/`, `mods/refmod/src/main/resources/data/`, `mods/refmod/src/gametest/java/io/github/bubba8587/refmod/test/SyntheticOreGameTest.java`.
