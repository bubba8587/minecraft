<!-- dte:A2,B15 -->

# Borrowing unused or redundant vanilla blockstates

Part of [Block-like features without new blocks](README.md): scope, sources and the other parts are there.

## Candidates

These states all render the same in vanilla (one `""` model) or can be told apart only by behaviour. Checked in vanilla `assets/minecraft/blockstates/*.json` and the state definitions; 556 of 1288 vanilla blockstate files use a single `""` variant.
| Block | Spare states | What breaks if you repurpose them |
|---|---|---|
| `note_block` | 27 instruments x 25 notes x 2 powered = 1350, one model | `NoteBlock#updateShape`/`neighborChanged` recompute `instrument` from the block below and `powered` from redstone, and right-click cycles `note`; you must mixin those away for your states, and every vanilla note block's tuning still uses the same states |
| leaves (`*_leaves`) | `distance` 1..7 x `persistent` x `waterlogged` = 28 each, one model | decay logic reads `distance`/`persistent` |
| `target` | `power` 0..15 | redstone output |
| `tripwire` | 128 (`attached`, `disarmed`, `powered`, 4 directions) | tripwire logic and its own model cases |
| `brown_mushroom_block`, `red_mushroom_block`, `mushroom_stem` | 64 each (six face booleans; multipart) | worldgen uses many combinations, and neighbours update the faces |
| `chorus_plant` | 64 (multipart) | connection logic |
| `infested_*`, waxed vs unwaxed copper | states that look like another block | Polymer remaps them to the look-alike (`borrowed-states.md#how-polymers-pool-works-polymer-blocks-0187263`) |
| beehive/bee nest `honey_level` 1..4, dispenser/dropper `triggered`, creaking heart `natural` | look-identical states | their own logic |

## How Polymer's pool works (polymer-blocks 0.18.7+26.3)

- `DefaultModelData.USABLE_STATES` holds lists of spare states per `BlockModelType`: `FULL_BLOCK` (note block and target states except the default, triggered dispensers, beehive honey levels, infested blocks, waxed copper, ...), `LEAVES`, `TRIPWIRE`, `SLAB_*`, `TRAPDOOR_*`, `HEAD`, and more. `SPECIAL_REMAPS` maps each spare state to the vanilla state that looks the same. (src: polymer `polymer-blocks/src/main/java/eu/pb4/polymer/blocks/impl/DefaultModelData.java`, `api/BlockModelType.java`)
- `PolymerBlockResourceUtils.requestBlock(BlockModelType, PolymerBlockModel...)` takes one state out of the pool and registers a remap: whenever a **real vanilla** block in that state is sent to a client, the client receives the default or look-alike state instead (`BlockExtBlockMapper#toClientSideState`). It then writes a blockstate file giving the spare state your model (`api/BlockResourceCreator.java:125-160` and resource generation). So vanilla note blocks still look and behave normally, and only your Polymer block ever shows the spare state on the client.
- The catch for B15: the thing in the world is a **server-registered Polymer block** (`implements PolymerTexturedBlock`). It's a new block in the save file and the server registry, just hidden from clients. It counts as a new block and needs the stated reason.
- The pool is finite and shared by every Polymer mod on the server. `requestBlock` returns null when it's empty. `/polymer blocks_module_state_report` (op level 3) shows what's left.

## The pure "reuse" approach (no registration at all)

This is what Paper plugins like Nexo/Oraxen/ItemsAdder do: place actual `note_block[instrument=X,note=Y,powered=Z]` blocks in the world, ship a resource pack that gives those states your model, and mixin `NoteBlock` so the states never change (no tuning, no instrument recompute, no redstone).
- Pros: zero new blocks; vanilla clients see it with the pack; removing the mod leaves ordinary note blocks behind instead of breaking the world.
- Cons: real vanilla note blocks can't use those states any more. Players' tuned note blocks can turn into your block (or the reverse) unless you also remap on the network, which is what Polymer does. Two mods choosing the same states clash silently: the higher resource pack wins per state (`retextures.md#how-blockstate-files-combine-verified`), and nothing reserves states across mods. Only full-cube-ish looks with the host block's collision, hardness, sound and tool. Each block id needs one state; behaviour has to be bolted on with mixins and events.
- **When acceptable**: a single-mod modpack or server where you control every mod, the states you take are ones players rarely produce (for example `powered=true` with an uncommon instrument and note), and you document which states are used. Otherwise prefer a retexture of a property the block already has (`retextures.md`), a display entity (`display-entities.md`), or tell the owner a real block is the better choice (`README.md#decision-guide`).
