<!-- dte:A2,B15 -->
# Block-like features without new blocks (26.3)

B15 fewNewBlocks says: build from custom items, variants of existing blocks and deeper existing systems; custom textures and models on existing blocks are fine; a new registered block needs a reason given to the owner first. This note is the toolbox for that. It covers MC 26.3 and Fabric API 0.166.2+26.3. It was verified 2026-11-14 against the decompiled 26.3 source (`common`/`client`/`vanilla` below mean `build/mcsrc/26.3/<x>/`), Fabric API's `26.3` branch (`fapi:<module>`), Polymer `dev/26.3` (commit 2843277) and Filament `main` (eca6292, `minecraft_version=26.3`).

Two patterns are proven in `mods/refmod` (spec `specs/reference-projects.md` requirement 17), and their game tests pass:
- **Display-entity pseudo-block**: `pseudoblock/CharmPseudoBlock.java`, `item/LanternCharmItem.java`. Tests: `lanternCharmPlacesDisplayAndHitboxAndPicksUp`, `lanternCharmConsumesItemAndNeedsFreeSpace`, `lanternCharmEntitiesSaveAndLoad`, plus the client screenshot `refmod-lantern-charm`.
- **Per-position data on a vanilla block**: `blockdata/BarrelTallies.java`, `blockdata/BarrelTallyEvents.java`, `mixin/BarrelBlockMixin.java`. Tests: `barrelTallyLivesInChunkAttachmentAndSurvivesChunkSaveLoad`, `barrelTallyClearedWhenBarrelRemoved`.

Drops that depend on the item a vanilla block was placed from (a named or `custom_data` variant, "Synthetic Diamond Ore"): `../item-keyed-block-drops/README.md`, with tested datapack and mod recipes (refmod requirement 18, packcheck `ItemKeyedDropsGameTest`).

Related notes (not repeated here): `../client/README.md#models` (blockstate/model/item-definition JSON, Model Loading API, FRAPI), `../resourcepacks/README.md` (pack formats), `../systems/persistence.md` (attachment API), `../systems/events.md` (event signatures), `../content/README.md#items-and-blocks` (items, components, block transformers), `../systems/resources-config-serverside.md#server-side-only-mods-vanilla-clients-can-join` (what vanilla clients tolerate), `../libraries/README.md` (Polymer modules), `../reference-mods/mods-server-commands-inventory.md#server-side-only-mods-polymer` (Polymer-based mods), `../mixins/README.md`.

## Parts

- [display-entities.md](display-entities.md): Display and interaction entities as pseudo-blocks: the entities, spawning from Java, clicks, persistence, limits, how others do it, the datapack equivalent.
- [retextures.md](retextures.md): New looks on existing blocks and items through resource packs: how blockstate files combine, per-instance looks for items and placed blocks.
- [borrowed-states.md](borrowed-states.md): Borrowing unused or redundant vanilla blockstates: candidates, Polymer's pool, the pure reuse approach.
- [data-on-existing-blocks.md](data-on-existing-blocks.md): Data and behaviour on existing blocks: where to store per-block data, behaviour, cleanup when the block goes, ticking without a block entity.
- [variants.md](variants.md): Variants of existing blocks: vanilla items with components, your own item that places a vanilla block, new interactions through data-driven systems.

## Decision guide

| I want... | Recommended without a new block |
|---|---|
| A new look for a vanilla block everywhere | Resource-pack retexture or remodel (`retextures.md#how-blockstate-files-combine-verified`). |
| A few look variants of a vanilla block | Its existing properties, or a variant item that sets `block_state` (`variants.md#a-vanilla-item-with-components-is-already-a-variant-datapack-only-verified-from-source`). If the block has no spare properties, look at `borrowed-states.md#the-pure-reuse-approach-no-registration-at-all`, then at a display entity. |
| Furniture, decorations, a lamp, a statue | Display entity + interaction (`display-entities.md`). Add a vanilla `barrier` for collision or a `light` block for light (one per space, `display-entities.md#what-a-pseudo-block-does-not-do-each-fix-uses-an-existing-block-so-b15-holds`). Polymer virtual entities if the mod already uses Polymer. |
| A variant item of a vanilla block that drops differently once placed | `../item-keyed-block-drops/README.md`: datapack only if the block has a block entity, else a property added by a small mod. |
| A "special" version of a vanilla container or workstation | The vanilla block plus components on the item (`variants.md#a-vanilla-item-with-components-is-already-a-variant-datapack-only-verified-from-source`), data on its block entity (`data-on-existing-blocks.md#where-to-store-per-block-data`), and events (`data-on-existing-blocks.md#behaviour-on-existing-blocks`). |
| Per-block counters, ownership, upgrades, timers | Attachment: on the block entity if there is one, otherwise on the chunk keyed by position (`data-on-existing-blocks.md#where-to-store-per-block-data`), with cleanup (`data-on-existing-blocks.md#cleaning-up-when-the-block-goes`) and validate on read. |
| Block-like logic that ticks | An index plus `END_LEVEL_TICK` (`data-on-existing-blocks.md#ticking-without-a-block-entity`), or a display entity with its own logic. |
| New item-on-block behaviour | `block_transformer` JSON or `UseBlockCallback` (`variants.md#new-interactions-through-data-driven-systems`, `data-on-existing-blocks.md#behaviour-on-existing-blocks`). |
| New wall art | `painting_variant` (datapack + resource pack). |
| A per-instance custom look on a block | Display entity, or a player head with a `profile.texture` (`retextures.md#per-instance-looks-for-placed-blocks-no-new-block`). |
| Something players place by the thousand (building blocks, terrain) | A retexture of existing states. If it must be a genuinely new material, a real block is the honest answer (below). |

### When a real block is the better choice (say this to the owner, per B15)

- **It has to be part of the terrain**: placed in large numbers, generated in worldgen, mined with normal mining time and tool tiers, burned by fire, pushed by pistons, part of the chunk mesh for performance. Display entities don't scale to that, and borrowed states (`borrowed-states.md`) break vanilla and clash between mods.
- **It needs real block physics**: collision with a custom shape (a barrier is only a full cube), being climbable by shape, fluids interacting with its shape, redstone power and comparator output tied to its own state, light emission that varies with its own state.
- **It needs to be reliable against everyday commands and other mods**: entities die to `/kill @e[type=...]` and lag-clear mods; blocks don't.
- **Borrowing states would hurt players**: the only free states belong to a block players use for its real job (note blocks in music builds, leaves in tree farms).
- **The block needs a block entity with real logic and inventory semantics** (hoppers, comparators, menus) that a vanilla block entity can't host through attachments and events.
The reason to give in that case: what the feature needs (from the list above), which no-new-block approach was tried or considered, and why it falls short. A removed mod with a new block leaves holes or unknown blocks in worlds, and each registered block has to be ported every release (B10).

## Status

- Verified by refmod game tests (server, `./gradlew :refmod:build`): spawning and linking an item display and interaction, the `item_model` component on the displayed stack, culling size, brightness, the right-click packet path with `UseEntityCallback`, entity save/load, chunk-attachment write and read through `SerializableChunkData`, `UseBlockCallback` blocking the barrel menu, mixin cleanup on a non-player break. Client game test screenshot `refmod-lantern-charm` shows the charm model sitting on a stone block (checked by eye 2026-11-14).
- Verified in game since: `variants.md#a-vanilla-item-with-components-is-already-a-variant-datapack-only-verified-from-source`'s components kept on a placed barrel and readable by its loot table (packcheck `ItemKeyedDropsGameTest`), and adding a property to a vanilla block (refmod `SyntheticOreGameTest`, requirement 18).
- Verified from source only (not run): sections `retextures.md#how-blockstate-files-combine-verified`, `borrowed-states.md#how-polymers-pool-works-polymer-blocks-0187263`, `data-on-existing-blocks.md#cleaning-up-when-the-block-goes` hook coverage, `data-on-existing-blocks.md#ticking-without-a-block-entity`, `variants.md#a-vanilla-item-with-components-is-already-a-variant-datapack-only-verified-from-source`'s ctrl-pick and other block entity types, `variants.md#your-own-item-that-places-a-vanilla-block`, the Polymer and Filament descriptions.
- UNVERIFIED: performance numbers (`display-entities.md#costs-and-limits`), datapack command and spawn-egg flow (`display-entities.md#datapack-equivalent`), player-head `profile.texture` rendering, the client FRAPI per-position wrapper (`retextures.md#per-instance-looks-for-placed-blocks-no-new-block`), and chunk-attachment sync arriving on the client.

## Where to look

- Display/interaction: common `world/entity/Display.java`, `Interaction.java`; client `renderer/entity/DisplayRenderer.java`; fapi `fabric-transitive-access-wideners-v1.classtweaker:265-311`.
- Interaction plumbing: common `server/network/ServerGamePacketListenerImpl.java` (`handleInteract`, `handleAttack`); fapi `fabric-events-interaction-v0` mixins.
- Attachments: fapi `fabric-data-attachment-api-v1` (`ChunkAccessMixin`, `LevelChunkMixin`, `SerializableChunkDataMixin`, `ImposterProtoChunkMixin`, testmod `gametest/BlockEntityTests.java`).
- Blockstate stacking: client `resources/model/BlockStateModelLoader.java`, `renderer/block/dispatch/BlockStateModelDispatcher.java`.
- Polymer: github.com/Patbox/polymer `dev/26.3`, `polymer-blocks` and `polymer-virtual-entity` (+ `docs/`). Filament: github.com/tomalbrc/filament.
- refmod: `mods/refmod/src/main/java/io/github/bubba8587/refmod/{pseudoblock,blockdata}/`, `mixin/BarrelBlockMixin.java`, tests in `src/gametest/.../RefModGameTest.java` (section "17a/17b").
