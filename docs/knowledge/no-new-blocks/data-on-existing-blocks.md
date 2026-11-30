<!-- dte:A2,B15 -->

# Data and behaviour on existing blocks

Part of [Block-like features without new blocks](README.md): scope, sources and the other parts are there.

## Where to store per-block data

Fabric Data Attachment targets in 26.3: `Entity`, `BlockEntity`, `ServerLevel` (`Level`), `ChunkAccess`, and `GlobalAttachments` (src: fapi `fabric-data-attachment-api-v1` `api/attachment/v1/AttachmentTarget.java` javadoc, mixins `ChunkAccessMixin`, `LevelChunkMixin`, `BlockEntityMixin`, `LevelMixin`). There's no per-`BlockPos` target, so key by position yourself.
| The block... | Store on | Saved with | Cleanup |
|---|---|---|---|
| has a vanilla block entity (barrel, chest, furnace, sign, ...) | **the block entity** (`be.setAttached(...)`) | the block entity (`fabric:attachments` in its NBT) | automatic, since the data goes when the block entity does. Simplest choice. Fabric strips attachments from `getUpdateTag`; use `syncWith` to sync |
| has no block entity (stone, note block, ...) | **the chunk** (`level.getChunkAt(pos)`), value = immutable map keyed by `BlockPos` | the chunk NBT, key `fabric:attachments` (`SerializableChunkDataMixin`) | yours (`data-on-existing-blocks.md#cleaning-up-when-the-block-goes`) |
| needs a world-wide index (ticking, lookup by owner, cross-chunk) | `ServerLevel` attachment or `SavedData` | `data/fabric/attachments.dat` / your `.dat` | yours |

refmod uses the chunk on purpose for a barrel, to prove the chunk path (spec 17b). For a real barrel feature, the block entity attachment is the better choice.

Chunk attachment code (refmod `registry/ModAttachments.java`, `blockdata/BarrelTallies.java`):
```java
public static final AttachmentType<BarrelTallies> BARREL_TALLIES = AttachmentRegistry.create(RefMod.id("barrel_tallies"), b -> b
        .persistent(BarrelTallies.CODEC)                                   // Codec map keys must be strings: save as a list of {pos, count}
        .syncWith(BarrelTallies.STREAM_CODEC, AttachmentSyncPredicate.all())); // to players tracking the chunk

LevelChunk chunk = level.getChunkAt(pos);
chunk.setAttached(BARREL_TALLIES, chunk.getAttachedOrElse(BARREL_TALLIES, BarrelTallies.EMPTY).with(pos, next)); // replace, never mutate
```
- `setAttached` on a chunk calls `markUnsaved()`. It warns if the chunk is still `ChunkStatus.EMPTY` (`ChunkAccessMixin.fabric_markChanged`).
- Chunk sync goes to `PlayerLookup.tracking(level, chunkPos)` and, for initial data, after the chunk packet (`LevelChunkMixin.fabric_syncChange`, `PlayerChunkSenderMixin`). The refmod tests don't check sync on the receiving client (UNVERIFIED there; the code path is read, not run).
- Proven save/load: refmod `barrelTallyLivesInChunkAttachmentAndSurvivesChunkSaveLoad` writes the live chunk with `SerializableChunkData.copyOf(level, chunk).write()` (as `ChunkMap` does), checks `fabric:attachments.refmod:barrel_tallies` in the NBT, then `SerializableChunkData.parse(...).read(level, poi, chunkMap.storageInfo(), pos)` into a fresh chunk and reads the value back. It strips `BlockLight`/`SkyLight` first so reading doesn't queue light updates for the live chunk.
- Ownership: a `BlockPos` key works, but keep each entry in the chunk that contains it. `level.getChunkAt(pos)` does that.

## Behaviour on existing blocks

- **Events first** (`../systems/events.md#interaction-events-fabric-events-interaction-v0-netfabricmcfabricapieventplayer`): `UseBlockCallback` (runs from `ServerPlayerGameMode#useItemOn` and the client's prediction, before everything else, even when sneaking; refmod's barrel uses it), `BlockEvents.USE_ITEM_ON`/`USE_WITHOUT_ITEM` (inside `BlockState#useItemOn`/`useWithoutItem`; narrower, keeps vanilla's surrounding logic, and also fires for callers such as `GameTestHelper#useBlock`), `AttackBlockCallback`, `PlayerBlockBreakEvents.BEFORE/AFTER/CANCELED`.
- Return non-PASS on **both** sides when the client can decide too (it knows the held item and the block). SUCCESS on the client swings and sends the packet; on the server it stops the barrel menu opening. refmod checks that the menu stays closed.
- **Mixins on vanilla `Block` classes** for anything without an event. Inject into the class that **declares** the method. `BarrelBlock` overrides `affectNeighborsAfterRemoval`, so refmod targets `BarrelBlock`. For a block that only inherits a method, target `BlockBehaviour` and filter with `instanceof`/`state.is(...)`, and keep the check cheap: it runs for every block. Keep mixins small, for compatibility (`../mixins/README.md#compatibility-etiquette-checklist`).

## Cleaning up when the block goes

| Hook | Fires for | Misses |
|---|---|---|
| `PlayerBlockBreakEvents.AFTER` | players breaking it | explosions, `/setblock`, `/fill`, endermen, fluids, other mods' `setBlock` |
| Mixin on `<Block>#affectNeighborsAfterRemoval` (refmod `BarrelBlockMixin`) | any change to a different block **with `UPDATE_NEIGHBORS` or a piston move**: players, explosions, `/setblock`, `Level#destroyBlock` (src: common `world/level/chunk/LevelChunk.java:303-319`) | `setBlock` without flag 1. Not called on state-only changes, which is what you want |
| `BlockEntity#preRemoveSideEffects` (block-entity blocks) | block changes without the 256 "no side effects" flag | flag 256 |
| `ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD` | removal **and** chunk unload | can't tell the two apart: don't delete data here |
| **Validate on read** | every read | nothing: always do this as well |

Validate on read means: treat an entry whose block no longer matches as absent (`BarrelTallies.get` checks `state.is(Blocks.BARREL)`), and drop it the next time you write. refmod `barrelTallyClearedWhenBarrelRemoved` breaks the barrel with `level.destroyBlock` (not a player) and checks the entry is gone. That test fails if the mixin is removed.

## Ticking without a block entity

- `level.scheduleTick(pos, block, delay)` runs **that block's own** `tick()` (`ServerLevel#tickBlock`: `if (state.is(type)) state.tick(...)`, src: common `server/level/ServerLevel.java:822-827`). On a vanilla block that runs vanilla's code, not yours. To get your logic, mixin the block's `tick` (and keep vanilla's path for vanilla's own scheduled ticks) or use the next option.
- An index plus a level tick: keep the positions that need ticking in a `ServerLevel` attachment, or rebuild them from chunk attachments on `ServerChunkEvents.CHUNK_LOAD` and drop them on `CHUNK_UNLOAD`. Tick them from `ServerTickEvents.END_LEVEL_TICK` (fapi `fabric-lifecycle-events-v1`) and check `level.isLoaded(pos)`. Spread work over ticks for big sets.
- Random ticks of a vanilla block (`randomTick`) need a mixin, and the block must already be random-ticking (`isRandomlyTicking(state)`).
