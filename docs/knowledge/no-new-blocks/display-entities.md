<!-- dte:A2,B15 -->

# Display and interaction entities as pseudo-blocks

Part of [Block-like features without new blocks](README.md): scope, sources and the other parts are there.

> **Not used for blocks in this repo.** The owner doesn't like display-entity "fake blocks" (B15 fewNewBlocks, corrected 2026-11-14). When something needs to behave like a placed block, use an existing block (`retextures.md`, `borrowed-states.md`, `data-on-existing-blocks.md`, `variants.md`) or, with the owner's stated reason, a real block (the undead mod's dormant-undead blocks are the first such case, `specs/undead/README.md`). This section stays as reference for display entities used as visual effects (floating labels, held-item displays, animations), which is still fine.

## The entities

All four are plain vanilla entity types, so they are safe for vanilla clients (`EntityTypes.BLOCK_DISPLAY`, `ITEM_DISPLAY`, `TEXT_DISPLAY`, `INTERACTION`). (src: common `world/entity/Display.java`, `Interaction.java`, `EntityTypes.java:222,547,562,938`)

| | `block_display` | `item_display` | `text_display` | `interaction` |
|---|---|---|---|---|
| Shows | a `BlockState` through its blockstate model (so only states that exist) | an `ItemStack` through its item model definition (any model, per-stack) | a `Component` | nothing; an invisible pickable box |
| Origin | model corner at the entity position (0..1 cube grows +x+y+z) | model centred on the position (and turned 180° on Y by the renderer) | text centred | box bottom-centre at the position |
| Size on the server | 0x0 bounding box | 0x0 | 0x0 | `width` x `height` (default 1x1) |
| Server `tick()` | almost empty: no `baseTick`, no physics | same | same | empty |
| Tracking | range 10 chunks, `updateInterval(1)` | same | same | range 10 chunks, default interval |

Renderer details: client `renderer/entity/DisplayRenderer.java` (`BlockDisplayRenderer` resolves the state with `BlockModelResolver`, `ItemDisplayRenderer` uses `ItemModelResolver.updateForNonLiving` then `rotate(Axis.YP, PI)`).

Shared `Display` fields: NBT key, then setter. Fabric API's `fabric-transitive-access-wideners-v1` makes these setters public. In vanilla they are private. (src: fapi `fabric-transitive-access-wideners-v1.classtweaker:265-311`)
- `transformation` (`setTransformation(Transformation)`): `{translation:[x,y,z], left_rotation:<quat>, scale:[x,y,z], right_rotation:<quat>}` or a 16-float matrix. A quaternion is `[x,y,z,w]` or `{angle, axis:[x,y,z]}`. (src: common `com/mojang/math/Transformation.java:22-33`, `util/ExtraCodecs.java:115-119`)
- `interpolation_duration` and `start_interpolation` (`setTransformationInterpolationDuration`/`Delay`): the client blends the transformation and the other render state (colour, opacity, shadow) from the old values to the new ones over N ticks, starting after the delay. `teleport_duration` (`setPosRotInterpolationDuration`, clamped 0..59) smooths moves.
- `billboard` (`FIXED`, `VERTICAL`, `HORIZONTAL`, `CENTER`). With `FIXED` the entity's yaw and pitch rotate the model, so `snapTo(x, y, z, yRot, 0)` turns a pseudo-block to face the player.
- `brightness` (`setBrightnessOverride(new Brightness(block, sky))`, `-1`/null means use the world light): fakes the lighting of the model only. **It emits no light.** For real light, place a vanilla `minecraft:light` block (invisible, no collision, `level` 0..15, waterloggable; src: common `world/level/block/LightBlock.java`).
- `view_range` (x 64 blocks x the entity-distance setting), `shadow_radius`, `shadow_strength`, `glow_color_override`.
- `width`/`height`: **the culling box. Both default to 0, and then the entity is never frustum-culled** (`Display#updateCulling` sets `noCulling = width == 0 || height == 0`). Always set them on pseudo-blocks.
- `item_display` adds `item` (`setItemStack`) and `item_display` (`setItemTransform(ItemDisplayContext)`, default `none`; `fixed` applies the model's `display.fixed` transform like an item frame). `block_display` adds `block_state`. `text_display` adds `text`, `line_width`, `background`, `text_opacity`, `shadow`, `see_through`, `default_background`, `alignment`.
- `interaction` has `width`, `height`, `response` (`setResponse(true)` makes the client swing the arm on click), and records the last `interaction`/`attack` as `{player: UUID, timestamp}`.

## Spawning from Java (what refmod does)

```java
// refmod pseudoblock/CharmPseudoBlock.java (trimmed)
Vec3 base = Vec3.atBottomCenterOf(below.above());
Display.ItemDisplay display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
ItemStack look = new ItemStack(ModItems.LANTERN_CHARM);
look.set(DataComponents.ITEM_MODEL, RefMod.id("lantern_charm_placed")); // assets/refmod/items/lantern_charm_placed.json; no such item exists
display.setItemStack(look);
display.setItemTransform(ItemDisplayContext.FIXED);
display.setTransformation(new Transformation(new Vector3f(0, 0.5F, 0), null, null, null)); // item models are centred: lift half a block
display.setBrightnessOverride(new Brightness(15, 15));
display.setWidth(0.5F); display.setHeight(0.5F);                 // culling box
display.snapTo(base.x, base.y, base.z, yRot, 0.0F);

Interaction hitbox = new Interaction(EntityTypes.INTERACTION, level);
hitbox.setWidth(0.5F); hitbox.setHeight(0.5F); hitbox.setResponse(true);
hitbox.snapTo(base.x, base.y, base.z, yRot, 0.0F);
hitbox.setAttached(ModAttachments.CHARM_DISPLAY, display.getUUID()); // persistent UUID attachment links the pair
level.addFreshEntity(display);
level.addFreshEntity(hitbox);
```
The look JSON (refmod `src/main/resources/assets/refmod/items/lantern_charm_placed.json` and `models/block/lantern_charm_placed.json`) is an ordinary item model definition pointing at a block-style model with `elements`. `"light_emission": 15` on an element makes that element render full-bright (the integer 0..15 is checked: client `resources/model/cuboid/CuboidModelElement.java:61-69`).
```json
{ "model": { "type": "minecraft:model", "model": "refmod:block/lantern_charm_placed" } }
```
Gotcha: a display entity's bounding box has zero size, so `level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(pos))` misses one that sits exactly on the box's bottom face. Inflate the box (refmod client test) or search for the `Interaction`, which has a real box.

## Clicks: hitbox handling

- **Right-click** arrives as `ServerboundInteractPacket(entityId, hand, location, usingSecondaryAction)`. `ServerGamePacketListenerImpl#handleInteract` checks `hasClientLoaded()` and reach (`isWithinEntityInteractionRange(box, 3.0)`), then calls `player.interactOn(...)`. Fabric's `UseEntityCallback` is injected just before that, so a non-PASS result cancels vanilla. (src: common `server/network/ServerGamePacketListenerImpl.java:1875-1902`; fapi `fabric-events-interaction-v0` `mixin/event/interaction/ServerGamePacketListenerImplMixin.java:83-93`)
- So handle the click **server-side in `UseEntityCallback`**. Return PASS on the client: the client usually can't tell which interaction entities are yours, because a non-synced attachment isn't there, and PASS lets vanilla send the packet. Vanilla clients work the same way.
- **Left-click** is a separate `ServerboundAttackPacket` in 26.x. `Player#attack` fires `AttackEntityCallback` (fapi `PlayerMixin`). Vanilla `Interaction#skipAttackInteraction` records the attack and fires `player_hurt_entity`. Use this for "punch to break". There's no mining progress, so it breaks instantly.
- Testing without a client (refmod `lanternCharmPlacesDisplayAndHitboxAndPicksUp`): mark the mock player loaded with `player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket())`, stand it within reach, then call `player.connection.handleInteract(new ServerboundInteractPacket(hitbox.getId(), MAIN_HAND, Vec3.ZERO, false))`. This runs the real packet path, Fabric hook included. Calling `interactOn` directly would skip `UseEntityCallback`. Polymer's `InteractionHandler.redirect` re-dispatches clicks the same way (polymer `virtualentity/api/elements/VirtualElement.java:61-77`).
- Likewise for items: `GameTestHelper#useBlock` calls `BlockState#useItemOn` directly and **skips `UseBlockCallback`**. To include it, use `player.gameMode.useItemOn(player, level, stack, hand, hit)` (refmod tests). (src: common `gametest/framework/GameTestHelper.java:333-345`; fapi `ServerPlayerGameModeMixin.java:86-94`)

## Persistence and linking

- Display and interaction entities save like any entity: in the region's **entity** storage (`entities/*.mca`), with their own NBT (`Display#addAdditionalSaveData`). The look survives restarts with no extra code. refmod `lanternCharmEntitiesSaveAndLoad` round-trips both, including the `item_model` component and the link attachment.
- Link the parts with a persistent entity attachment (UUID), entity tags (`Tags`), or riding (`Passengers`). refmod stores the display's UUID on the hitbox (`ModAttachments.CHARM_DISPLAY`). Its presence also marks the interaction entity as "ours", so other mods' interaction entities are left alone.
- Entity chunks load separately from block chunks (asynchronously). Code that runs on chunk load may not see the entities yet. Look them up lazily, as refmod does when the hitbox is clicked.
- These are entities, so `/kill @e`, entity-clearing mods and `/execute ... run tp` affect them. No block-update path ever touches them: no pistons (`Display` and `Interaction` return `PushReaction.IGNORE_ENTITY`; src: common `world/entity/Display.java:270`, `Interaction.java:93`), no explosions, no fluids.

## What a pseudo-block does not do (each fix uses an existing block, so B15 holds)

| Missing | Why | No-new-block fix |
|---|---|---|
| Collision | display has no box; `Interaction` has `noPhysics` and `canBeCollidedWith` is false (Entity default) | place vanilla `minecraft:barrier` in the space (invisible, waterloggable, unbreakable in survival, `PushReaction.IMMOVEABLE`; src: common `world/level/block/Blocks.java:2999`); left-click handling must then remove the barrier too |
| Light | `brightness` only fakes the model's light | vanilla `minecraft:light` block (`level` 0..15). It has no collision and is `replaceable()`, and one space holds one block, so a pseudo-block gets **either** barrier collision **or** a light block in its own space; put the light in a neighbouring air space if it needs both |
| Stops blocks being placed into it | `Entity.blocksBuilding` defaults to false, and `Interaction` doesn't set it (src: common `world/entity/Entity.java:221`) | a barrier in the space; a light block does not help (replaceable) |
| Break particles, mining time, pick-block, redstone, comparator output, block tags, structure-block saving without "include entities" | it isn't a block | handle in your callback (sound, particles with `level.sendParticles`); or accept |
| Part of the chunk mesh (ambient occlusion, cheap rendering) | entities render every frame | none: this is the main cost (`display-entities.md#costs-and-limits`) |

Filament (below) uses exactly this split for "decorations": a real but invisible-to-client collision block plus display elements.

## Costs and limits

Verified from source:
- Server tick per display is nearly free. `Display#tick` does no `baseTick`, and `Interaction#tick` is empty. The real per-entity costs are the entity section index and the `ChunkMap.TrackedEntity` per-player checks. `ServerEntity#sendChanges` sends only when synced data is dirty (`ServerEntity.java:132`).
- Each display is drawn every frame through the entity renderer (extract and submit), not baked into the chunk mesh. Culling only applies when `width`/`height` are set.
- Every pseudo-block is two or more entities. A big build of them adds up.

Not measured (UNVERIFIED rules of thumb from server-admin practice; measure with `spark` or the F3 profiler before relying on them):
- Hundreds of item displays in view are fine on a normal PC. Many thousands in view cost noticeable FPS.
- Prefer one `item_display` with a combined model over several displays per pseudo-block. Prefer `item_display` over `block_display` when you need a custom model; a block display can only show states that exist.
- Use real blocks (retextured, `retextures.md`) for anything placed by the thousand, like terrain or building material. Display entities suit furniture-density objects.

## How others do it

- **Polymer virtual entities** (`eu.pb4:polymer-virtual-entity:0.18.7+26.3`; see `../libraries/README.md`): the elements (`ItemDisplayElement`, `BlockDisplayElement`, `TextDisplayElement`, `InteractionElement`, `MarkerElement`) exist **only as packets**. No server entity, no save, no tick, and `/kill` can't remove them. An `ElementHolder` groups them and an attachment decides where and how long they live: `ChunkAttachment.of/ofTicking(holder, level, pos)`, `EntityAttachment`, `BlockBoundAttachment`, `ManualAttachment`. `BlockWithElementHolder` puts a holder on every instance of a (Polymer) block. Your code has to recreate the holders, for example from a chunk attachment on chunk load, because nothing is saved. (src: polymer `docs/polymer-virtual-entity/basics.md`, `polymer-virtual-entity/src/main/java/eu/pb4/polymer/virtualentity/api/**`)
- **Filament** (tomalbrc, LGPL-3.0, Modrinth `filament` 1.8.12+26.3, data-driven server-side items, blocks and "decorations"): a decoration is a **server-registered Polymer block**, sent to clients as `barrier` (collision) or `air`, with an `ElementHolder` of item displays carrying `item_model` and `custom_model_data` (`decoration/block/SimpleDecorationBlock.java`, `DecorationBlock.java:82`). That counts as a new block under B15. Read it for the display and seat code, not the registration.
- Reading order for code: Polymer testmod, then Universal Graves `model/GraveModel.java`, then PolyFactory `models/` (`../reference-mods/mods-server-commands-inventory.md#server-side-only-mods-polymer`).

## Datapack equivalent

These field names come from the codecs above. The command shapes weren't run in-game (UNVERIFIED; check with `tools/packload.py`):
```mcfunction
summon minecraft:item_display ~ ~ ~ {Tags:["mypack.lamp"],item:{id:"minecraft:paper",count:1,components:{"minecraft:item_model":"mypack:lamp_placed"}},item_display:"fixed",transformation:{translation:[0f,0.5f,0f],left_rotation:[0f,0f,0f,1f],scale:[1f,1f,1f],right_rotation:[0f,0f,0f,1f]},brightness:{block:15,sky:15},width:0.5f,height:0.5f}
summon minecraft:interaction ~ ~ ~ {Tags:["mypack.lamp"],width:0.5f,height:0.5f,response:true}
```
- Detect a right-click with an advancement trigger `minecraft:player_interacted_with_entity` (`player`, `item`, and an `entity` predicate on type and tag) whose reward function revokes itself. Or poll the `interaction` NBT field (`{player, timestamp}`) and remove it after handling. Left-click: `minecraft:player_hurt_entity` and the `attack` field. (src: common `advancements/triggers/CriteriaTriggers.java:15,54`, `PlayerInteractTrigger.java`)
- Placement by survival players: a spawn egg item whose `minecraft:entity_data` is `{id:"minecraft:item_display", ...}` spawns that entity on use. Non-ops can set custom data on every type except `falling_block`, `command_block_minecart` and `spawner_minecart` (src: common `world/item/SpawnEggItem.java:42-66`, `EntityTypes.java:1137`). Add the interaction as a `Passengers` entry, or from a tick function. End to end, this is UNVERIFIED.
