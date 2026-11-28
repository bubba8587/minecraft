<!-- dte:C8 -->
# World Tweaks docs report, 2026-11-28: Scuttler Golem (builder)

For the docs merge into `specs/world-tweaks.md` ("Scuttler Golem": change "designed, building" to built, with the placeholder stations still marked as placeholder) and `player-docs/`. Art (model geometry, textures, spawn egg) comes from the Scuttler art agent; the files here are placeholders it replaces.

## Player-facing

- New mob: **Scuttler Golem**, a low sculk creature on six legs (art may change the leg count) that carries a whole barrel, with everything in it, from one place to another however far.
- **Build:** a carved pumpkin or a jack o'lantern on top of one **sculk block** (by hand or with a dispenser, like the other golems). Both blocks are used up and the golem appears where the sculk was.
- Spawn egg: "Scuttler Golem Spawn Egg", in the creative Spawn Eggs tab after the Copper Golem's egg.
- **Setting a route (placeholder stations):** right-click the Scuttler with an empty hand ("now click its pickup"), then right-click the pickup, a barrel standing on a sculk block ("Pickup set. Now click the drop-off"), then the drop-off, a bare sculk block with air above it ("Route set"). Each step shows a line above the hotbar and plays a sculk click; the last plays the sculk catalyst bloom. A wrong block shows a red hint and the step stays open. Clicking the barrel during setup doesn't open it. The setup lapses after 30 seconds. Pickup and drop-off must be in the Scuttler's dimension.
- **Work:** with a route, it stays by its pickup (walking back if it wandered off; if it is more than 16 blocks away it travels back underground instead). When the pickup barrel is **full** (every slot a full stack, a comparator's 15) or gets a **redstone signal**, it lifts the whole barrel off the sculk (the barrel's contents, custom name and lock go with it), and carries it on its back.
- **Underground travel:** it digs into the ground where it stands (sculk crumbs, sculk charge pops, soul wisps and the sculk spread sound, about 1.5 s), then is gone. It comes up beside the drop-off after about the time it would take to walk there (5 ticks per block of straight-line distance, at least 2 s). The trip doesn't care about unloaded chunks in between. If the drop-off's area isn't loaded when it's due, it comes up as soon as the area loads.
- **Drop-off:** it climbs out beside the drop-off (about 1.5 s), sets the barrel on the sculk (lid up) with everything in it, then digs back in and returns empty to its pickup the same way. If the drop-off is still occupied (the last barrel hasn't been taken away), it waits beside it, tapping a leg, and sets the barrel down as soon as the spot is clear.
- Sounds: sculk steps, sculk hit and break sounds when hurt or killed, barrel open and close when it takes or sets down a barrel. Its steps, digging and block changes are ordinary vibrations (sculk sensors and wardens hear them).
- **Drops:** nothing, except the barrel it carries: if it dies carrying one, the barrel drops as an item with all its contents inside (place it to get them back).

## Spec facts (how it's built)

- Entity `bubbas_world_tweaks:scuttler_golem`, `golem.scuttler.ScuttlerGolem extends AbstractGolem`. `MobCategory.MISC`, hitbox **0.9 wide x 0.7 tall** (the carried barrel sits above the hitbox), eye height 0.5, tracking range 10, 20 health, speed 0.25, step height 1.
- Registration, build pattern and event hooks: `golem.scuttler.ScuttlerGolems`. Build: `mixin/CarvedPumpkinScuttlerGolemMixin`, same approach as the Amethyst Golem (HEAD of `trySpawnGolem`, RETURN of `canSpawnGolem` for dispensers, vanilla `spawnGolemInWorld` through `CarvedPumpkinBlockInvoker`), pattern `aisle("^", "#")` pumpkin or jack o'lantern on `minecraft:sculk`.
- **Stations (placeholder, all in `golem.scuttler.ScuttlerStations`):** pickup = barrel with sculk below (stored as the barrel position); drop-off = sculk with air above (stored as the sculk position; the barrel goes on top). Ready = `level.hasNeighborSignal(barrel)` or `AbstractContainerMenu.getRedstoneSignalFromContainer(barrel) >= 15` (vanilla comparator math). Where it stands at a station: the first free spot (no collision shape, no fluid, sturdy top below) beside the barrel spot, level with it, then one lower, then one higher (N, E, S, W order), else on top. Route clicks: per-player in-memory map (player UUID to golem UUID, dimension, pickup, expiry), driven by Fabric `UseBlockCallback` on the server; only clicks on barrels or sculk are consumed. Swapping station rules means editing this one class.
- **States** (synced `phase` int + `phase_start` game time + `carrying` flag): IDLE, SINKING (`SCUTTLER_SINK_TICKS` 30), SURFACING (`SCUTTLER_SURFACE_TICKS` 30), WAITING. Client sink depth = elapsed / duration from the synced start tick, so it animates smoothly with no per-tick packets.
- **Taking the barrel:** `ItemStack(BARREL).applyComponents(barrel.collectComponents())` (container contents, custom name, lock: the barrel's implicit components), then `clearContent()` and set air (so vanilla's remove side effect drops nothing). Carried as that item stack in entity data `carried`. **Setting it down:** places `barrel[facing=up]` and `applyComponentsFromItemStack` on the new block entity (the same path as placing a barrel item that carries contents). Game events `block_destroy` / `block_place` with the golem as source.
- **Transit:** `golem.scuttler.ScuttlerTransit`, a `SavedData` per dimension (`data/bubbas_world_tweaks/scuttler_transit.dat` in the dimension's data folder). Each traveller: golem UUID, the golem's full saved entity data (`Entity.save`, so the barrel and its items, route, health and name travel inside it), the target barrel spot, arrival game tick. The golem is saved and discarded in the same tick, and on arrival the traveller is removed in the same tick the entity is added back, so it is in exactly one place at any save. If the entity can't be added (for example a duplicate UUID) the traveller is kept and retried.
- **Arrival timing:** trip ticks = `max(SCUTTLER_MIN_TRIP_TICKS 40, ceil(distance * SCUTTLER_TICKS_PER_BLOCK 5))`, straight-line block distance from where it sank to the target (about walking pace).
- **Per-tick cost:** the transit list is kept sorted by next check tick; each level tick looks only at the head (one comparison when nothing is due). A due traveller whose target isn't entity-ticking (`ServerLevel.isPositionEntityTicking`) is parked and rechecked every `SCUTTLER_UNLOADED_RECHECK_TICKS` (20); Fabric `ServerChunkEvents.CHUNK_LOAD` makes the parked travellers of that chunk due again at once (looked up in a per-chunk count map, so ordinary chunk loads cost one hash lookup). Golems check their pickup every `SCUTTLER_CHECK_TICKS` (10, staggered by entity id): two block reads, one block entity, a comparator calculation. No world scans.
- **Surfacing:** reloaded with `EntityType.loadEntityRecursive` (reason LOAD), placed at the stand spot, turned to face the station, phase SURFACING; sculk charge sound and `entity_place` game event.
- **Death:** `dropEquipment` (runs even with mob loot off) drops the carried barrel item with its contents. Loot table `entities/scuttler_golem.json` is empty.
- **Client:** `client/golem/scuttler/` model (root > body > head, cargo; legs `left_leg_i`/`right_leg_i` found by name under root or body, so 2 or 3 pairs work), animations (tripod gait, legs churn and body rocks while digging, a leg tap while waiting), renderer: sinking moves the whole model down by `sunk * 1.4` blocks (render offset) and shrinks the shadow; the carried barrel is the real barrel block model (`barrel[facing=up]`, `BlockModelResolver`, like the enderman's carried block) at 0.625 scale on the `cargo` part; an eyes-style emissive layer draws `scuttler_golem_glow.png`.
- Tuning (all in `WorldTweaksTuning`, "Scuttler Golem" block): trip pace, min trip, sink and surface ticks, reach 2.5, walk limit 16, check intervals, route setup time 600 ticks.

## Choices made by the builder (owner may change)

- Hitbox 0.9 x 0.7. 20 health (copper golem is 12; it carries valuables).
- Full = comparator 15 (every slot a full stack), matching what redstone players already know.
- The delivered barrel always faces up (barrel items don't remember facing).
- It travels underground (rather than walking) when more than 16 blocks from its pickup with nothing to carry; this also brings it home after a route is set from far away.
- Route clicks on blocks other than barrels or sculk pass through (with a hint) instead of being swallowed, so the player can still open doors during setup.
- A golem whose drop-off sculk is broken waits with the barrel (same as an occupied drop-off) until a valid drop-off is there; kill it or re-route it to get the barrel back.
- Same dimension only.

## Milestone test objectives (not written as tests yet)

- `ScuttlerGolemGameTest` (milestone): a redstone-powered (not full) pickup barrel is taken; an unpowered, not-full one is not.
- Route clicks through the real `UseBlockCallback` path (`player.gameMode.useItemOn`): golem click, pickup, drop-off sets the route; a wrong block shows the hint and keeps the step; the barrel doesn't open during setup; a lapsed setup does nothing.
- A golem killed while carrying drops one barrel item with all contents (also with `doMobLoot` off); a golem killed while idle drops nothing.
- A due traveller whose target chunk is unloaded stays in transit, and surfaces within a second of the chunk loading (force-load the chunk in the test).
- A golem more than 16 blocks from its pickup travels underground to it.
- Real save/load: stop and restart a server with a golem in transit (world reload in a client test), then it arrives with the barrel.
- Client: carrying, sinking, surfacing and waiting screenshots (part `scuttler`).
