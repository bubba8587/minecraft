<!-- dte:C8 -->
# World Tweaks: extra inventory rows

Part of the [Bubba's World Tweaks spec](README.md).

The player inventory has **2 extra rows** (owner, 2026-12-12: "add 2 inventory rows, as simple as possible"): 45 storage slots plus the hotbar instead of vanilla's 27 plus the hotbar. Every screen that shows the player inventory shows all 5 rows; the creative Inventory tab does too. Number: `WorldTweaksTuning.INVENTORY_EXTRA_ROWS` (2); everything else derives from it (`inventory/ExtraRows`).

| | Vanilla | With World Tweaks |
|---|---|---|
| Main inventory (no hotbar) | 27 slots | 45 slots (+67 %) |
| Total carried (main + hotbar) | 36 | 54 (+50 %) |
| Player screen height | 166 px | 202 px |

## Behaviour

- Pickups, shift-click from any container, and shift-click inside the inventory reach the extra rows (hotbar ⇄ rows, as vanilla).
- Armor, offhand, body and saddle keep working: their inventory indices move up by 18 (`Inventory.EQUIPMENT_SLOT_MAPPING`), and every vanilla place that hard-codes them is remapped.
- Items in the extra rows save with the player like any other slot. **Removing the mod drops nothing on the ground but loses items in the extra rows** (vanilla ignores slot numbers past 35 on load). Say so on the player page.
- Server and client both need the mod (the menu slot count changes).

## How it's built

Prior art: [Inventory Extended](https://modrinth.com/mod/inventory-extended) (Apache-2.0, 3 extra rows, no 26.4 build, not configurable). We follow its approach (remap vanilla's hard-coded slot numbers) rewritten for 26.4 and 2 rows, and draw the screens differently.

- **Slots** (`mixin/inventory/`): `Inventory` list size and equipment indices; `AbstractContainerMenu.addInventoryExtendedSlots` rows 3 → 5 and the hotbar 36 px lower (every vanilla menu showing the player inventory uses it); `InventoryMenu` slot numbers; the offhand swap key (`doClick`, client `checkHotbarSwap`); each vanilla menu's `quickMoveStack` range constants (crafting, furnaces, beacon, brewing, merchant incl. auto-fill, stonecutter, loom, enchanting, cartography, grindstone, dispenser, crafter, mounts, anvil/smithing via `ItemCombinerMenu`); creative slot packets and book editing on the server; Fabric Transfer API's `PlayerInventoryStorageImpl`. Chests, barrels, shulker boxes and hoppers need nothing (they use `slots.size()`). Our own menus use `slots.size()` too (Reworked Beacons' `BeaconItemMenu`).
- **Screens** (`client/mixin/inventory/`, `client/inventory/ExtraRowsDraw`): a screen whose menu holds inventory slot 9 grows by 36 px. Its own background texture is drawn split: while the background draws, any texture blit crossing the bottom of the third row is cut there, the first two rows of the texture are drawn again in the gap, and the hotbar and bottom edge move down. No GUI textures are shipped, so any resource pack (our 32x, Faithful) keeps working; Inventory Extended instead replaces about 15 vanilla GUI textures. The "Inventory" label stays above the rows; the recipe book button moves up 18 px to stay by the crafting grid.
- **Creative**: the Inventory tab grows downward (top tabs stay put, bottom tabs move down) and lays out the 5 rows, hotbar and trash slot; item tabs stay vanilla. Hotbar load/save sends the moved hotbar slots.

### Not vanilla, and why

There is no vanilla or library hook for inventory size; Inventory Extended has no 26.4 build and is fixed at 3 rows. Every remap is a `@ModifyConstant` on the exact vanilla number (`defaultRequire = 1`), so a Minecraft update that moves one fails at load instead of silently misbehaving.

## Limits

- On a small window at a large GUI scale, the tallest screens (large chest 258 px, beacon 255 px) can run off the top and bottom; vanilla's tallest is 222 px. At 1080p with Auto GUI scale they fit.
- Other mods that hard-code 36 or 40 for the inventory (inventory sorters, grave mods) may miss the extra rows or the offhand: test before release (`specs/compat.md`).

## Tests

Core: `inventoryHasExtraRows`, `itemsReachExtraRows`, `extraRowsSave` (`InventoryRowsGameTest`). Client part `inventory`: the player screen, 18 block containers, a large chest, villager trading, a horse, and creative's Inventory and item tabs, every slot filled.
