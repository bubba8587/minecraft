<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: loot on display

Part of the [Reworked Mobs: undead spec](README.md).

Weapons near sleepers, and other loot, are shown with a dedicated block rather than as dropped items or item frames (owner's choice: it looks better than grabbing swords off item frames, and later loot systems reuse it). It is a deliberate new block under B15 fewNewBlocks; the owner gave the reason.

- One block holding exactly one real item (any item; weapons and tools look best; armor later if useful) in a block entity. It lives in Bubba's Reworked Mobs' shared code (`display/` package, renderer in `client/display/`), not under undead; it may move to a loot mod later.
- Worldgen and structures place it next to sleepers, half-buried in graves, hung on crypt walls.

## Block

- Block `bubbas_reworked_mobs:loot_display` (`LootDisplayBlock`) + block entity (`LootDisplayBlockEntity`): no ticker, no block item, no loot table.
- The item is saved as a one-slot `Items` list (like a container) and carried as the vanilla `minecraft:container` component, so it survives save/load, structure templates and `/setblock ... {Items:[{Slot:0b,id:"minecraft:iron_sword",count:1}]}`. Middle-click (creative) gives the displayed item.
- Blockstate: `placement`, `facing`, `waterlogged`. More placements can be added.
  - `placement`: `ground` (lying flat), `buried` (mostly underground, grip showing), `wall` (hung flat against the wall it's attached to), `stuck` (planted point-down).
  - `facing` is the side the item shows its front to: for `wall`, away from the wall it hangs on; for the floor placements, toward whoever placed it (a `ground` item lies with its grip toward `facing`, point away; a `buried` grip leans toward `facing`).
- Shapes (outline only; there is **no collision**: players walk over and through displays): `ground` a 14x1.5 px slab, `buried` a 6x5 px stub, `stuck` a 6x13 px post, `wall` a 12x12x1.5 px plate on the wall.
- Support: floor placements need a centre-sturdy floor and `wall` a sturdy wall behind (like torches); when that goes, the block pops and drops the item. Pistons pop it too.

## Rendering

`LootDisplayRenderer` draws the item's own model, so any item (vanilla or modded, any resource pack) looks right with no extra art.
- The item is resolved through `ItemModelResolver` in the `FIXED` display context (what item frames use) at 0.75 scale, so a sword is about 0.93 blocks long.
- Per placement:
  - `ground`: flat on the floor, with a small per-position turn (up to 15 degrees) so rows don't look stamped;
  - `buried`: point-down, sunk so only the top 0.4 block shows, leaning 25 degrees;
  - `stuck`: upright, point 0.1 block into the ground;
  - `wall`: flat against the wall like a frameless item frame.
- The block model is invisible (particle only: iron block).
- Pose frame: after `UNDO_FIXED` the item is a sprite in the local XY plane, front toward +Z, centred on the origin, a 16x tool sprite's grip at -X-Y and point at +X+Y; each placement first turns local +Z to the block's `facing` (the side the item shows its front to: away from the wall for `wall`, toward the placer on the floor).
- Cost: one item per block, no stack copies; the render state is created per frame as in vanilla's shelf and item frame.
- Poses assume a corner-to-corner tool/weapon sprite (all vanilla swords, axes, tools, spears, bows, the trident's sprite); other items still render, posed the same way.

## Taking and breaking

`LootDisplays`:
- **Empty main hand** takes `ground`, `wall` and `stuck` displays: pickup sound and the quiet `minecraft:item_interact_finish` game event, which vanilla ignores while sneaking, so sneaking makes taking a displayed item silent (owner confirmed). Holding anything else does nothing to the display.
- **Buried** answers an empty hand with a gravel brushing sound and a few particles of the ground under it, no text (owner, 2026-12-14) and needs a shovel (`#minecraft:shovels`). Digging costs the shovel 1 durability and plays the ground's break sound plus `minecraft:block_destroy`, which sleepers hear three times as well as the quiet event (0.3 vs 0.1 base).
- **Breaking** drops the item. Other placements break at once like a flower; `buried` mines like packed dirt (hardness 0.8, fast with a shovel; the block is in `#minecraft:mineable/shovel`). A waterlogged display leaves its water behind.

## Grabbing what's lying around

Owner: "all weapon-carrying mobs should grab whatever's lying around". Shared code in the `loot/` package: `LootGrabbing` holds the rules and the take helpers both paths use; `GrabLootGoal` is the idle behaviour.

- **Who:** any mob in the entity tag `#bubbas_reworked_mobs:grabs_loot` (woken skeleton, zombie, husk, stray and drowned now; other weapon-carrying mobs as later parts rework them). It takes **any** item, not only weapons, so loot rooms and dungeons can put specific items in their hands, except items in `#bubbas_reworked_mobs:never_picked_up` (empty here; Totems & Artifacts adds the Totem of Unending), which no mob picks up, here or through vanilla's own pickup (`mixin/MobNeverPicksUpMixin` on `Mob.aiStep`). A grabbed item makes the mob persistent, as vanilla's pickup does.
- **Tags** (datagen): `#bubbas_reworked_mobs:grabs_loot` (entity types) and `#bubbas_reworked_mobs:preferred_on_wake` (items: `#minecraft:swords`, `#minecraft:axes`, `#minecraft:spears`, bow, crossbow, trident, mace; vanilla has no tag for the last four).
- **On waking** (`LootGrabbing.grabOnWake`, called by `SleeperWaking` after the mob is added, empty main hand only): the nearest `#preferred_on_wake` display within 3 blocks, else the nearest such loose item, else the nearest display of anything, else the nearest loose anything. One item goes into the main hand and always drops on death; a skeleton re-picks bow or melee attack through vanilla's `onEquipItem`. Runs after the mob is added, so a refused spawn takes nothing.
- **While idle** (`GrabLootGoal`, MOVE flag, priority 5 on our mobs: below their attack goals, above strolling):
  - Runs only with an empty main hand, **no target**, not riding, and the mob in `#grabs_loot` (so a datapack can switch it off, and a later mixin can add the goal to vanilla mobs without touching their behaviour until they're tagged). It stops the moment the mob gets a target.
  - Every 20 ticks (first search at a random offset so mobs loaded together spread out) it looks for the nearest display within 8 blocks, else the nearest loose item, paths there with vanilla navigation and takes it within 1.75 blocks (displays through the same helper as the waking grab, loose items with vanilla's pickup animation, one of a stack).
  - Displays come before loose items; any placement counts (undead don't need shovels); the display block goes.
  - Unreachable targets, and ones it gave up on after 15 s, are skipped for 10 s.
  - While the mob is in the air (just spawned, falling) it doesn't search, since ground navigation can't path then.
- **Taking into the hand** (`LootGrabbing.hold`): main hand, always dropped on death. Skeletons rebuild their attack goals when their weapon changes (`Skeleton.reassessWeaponGoal`), and doing that inside a running goal's tick crashed the game (the goal selector's set modified while iterated), so mobs that can defer take the item at the start of their next tick.
- **While chasing a player** it ignores displays and items entirely (the chase wins).
- **Contact pickup stays vanilla's:** woken mobs come out of `create` without vanilla's natural-spawn roll, so their vanilla "can pick up loot" flag is off and they don't scoop items up by touch. With the flag on (vanilla's rule) they do, even mid-chase (tested).
- **Cost:** a search walks the block entities of the loaded chunks in range (`LootDisplays.findNearest`, never loads chunks) plus one entity box query; one path per chosen target, a re-path at most once a second when navigation ends early. Nothing at all for mobs that hold something or have a target.
- **Tests** (`GrabLootGameTest`, real paths): each walking test runs in its own test environment (tests in a batch sit 5 blocks apart, inside the notice range) at night (in daylight they burn and flee the sun).

## Worldgen defaults

Skeleton sleepers get standard bows; zombie sleepers get tools/weapons at vanilla's normal zombie equipment rates. Loot rooms and dungeons will place specific items on display instead.

## Placing displays

- **Command** (ops, permission level 2): `/bubbas_reworked_mobs display <ground|buried|wall|stuck> <item> [<pos> [north|south|east|west]]`. Without a position it goes where the player looks (within 20 blocks): `wall` on the face looked at, the others on the floor looked at, turned toward the player. It refuses a spot that's taken or has nothing to hold the item up.
- **Laying a held item anywhere** (owner: sneak + middle click):
  - **Sneak + middle click** with an item in hand, aimed at a block, lays one of it on the ground as a `GROUND` display: on top of the block aimed at, or in front of a side face, wherever there's a floor. Plain middle click stays vanilla's pick block.
  - Survival and adventure respect spawn protection and adventure rules (`mayInteract`, `mayUseItemAt`), within block reach. In creative it lays a copy and keeps the stack.
  - Picking it up with an empty hand is the normal display rule.
  - Code: `display/HandPlacing`, shared by players and mobs (the cairn courier enderman uses it; `specs/endermen/trading.md`). `lay(level, placer, target, stack)` splits one item, places a facing display, plays the item-frame add sound and emits `BLOCK_PLACE`; `canLayAt` = air or still water over a floor that holds a display. Client mixin `LayItemPickMixin` on `Minecraft.pickBlockOrEntity` sends the C2S payload `bubbas_reworked_mobs:lay_item`; the server checks reach and permissions.
  - Tests: milestone `CairnTradeGameTest.heldItemLaysOnTheGround` (one at a time, not on top of a display, not in mid-air); client part `trading` shot `laid-on-grass` (a plain middle click lays nothing).
