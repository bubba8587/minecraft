<!-- dte:A2,A1 -->

# Reference mods: server-side, commands, inventory, recipe viewers

Part of [Reference mods](README.md): scope, sources and the other parts are there.

Format: **Name** (`modrinth-slug`): license, Fabric 26.3 build on Modrinth (version, date), repo at `branch`. Paths are relative to the repo root.

## Server-side-only mods (Polymer)

All by Patbox (`eu.pb4.*`), LGPL-3.0 unless noted, on `main`/`master` with `minecraft_version=26.3-rc-1` or `26.3` and a 26.3 Fabric file on Modrinth. Polymer itself: github.com/Patbox/polymer at `dev/26.3`, `0.18.7+26.3` (2026-11-03).
- **Polymer testmod** `polymer-core/src/testmod/java/eu/pb4/polymertest/`: `TestBlock.java` (`extends Block implements PolymerBlock`), `TestEntity.java` (`extends Creeper implements PolymerEntity`), `TestBowItem.java` (`PolymerItem`), `AnimatedBlock.java`, `TestEnchantmentEntityEffect.java`, `TestMod.java` (registration of everything). Docs: `docs/polymer-core/`, `docs/polymer-virtual-entity/`, `docs/polymer-resource-pack/`.
- **Universal Graves** (`universal-graves`): `src/main/java/eu/pb4/graves/registry/AbstractGraveBlock.java` (`PolymerBlock` + `BlockWithElementHolder`), `registry/GraveCompassItem.java` (`PolymerItem`), `ui/GraveGui.java`/`PagedGui.java` (server-side chest GUIs with sgui), `model/GraveModel.java` (display-entity models), `compat/TrinketsUpdatedCompat.java`.
- **PolyFactory** (1.2): `ModInit.java` calls `PolymerResourcePackUtils.addModAssets(ID)` and `markAsRequired()` (a server resource pack for custom models). `ui/SimpleInputGui.java` uses sgui's `AnvilInputGui`.
- **Styled Chat** (`styled-chat`): `src/main/java/eu/pb4/styledchat/StyledChatUtils.java`, `parser/`, `config/` (chat formatting with Placeholder API and Text Placeholder API).
- **Get Off My Lawn ReServed** (`goml-reserved`, MIT): land claims (paths not inspected).
- **Sit!** (`sit`): Modrinth says LGPL, but there is no LICENSE file in the repo (`Oth3r/Sit` `master`, `minecraft_version=26.3`). `src/main/java/one/oth3r/sit/utl/Events.java` registers payloads for an optional client part.

## Commands and admin utilities

- **Essential Commands** (`essential-commands`): MIT. `0.42.0-mc26.3`. github.com/John-Paul-R/Essential-Commands at `26.x` (`minecraft_version=26.3`). `src/main/java/com/fibermc/essentialcommands/EssentialCommandRegistry.java` (registering dozens of Brigadier commands), `ECPerms.java` (uses the **vanilla 26.x permission system** `net.minecraft.server.permissions.Permission`/`PermissionLevel`, src: common `net/minecraft/server/permissions/`), `commands/TeleportAcceptCommand.java`, `playerdata/PlayerDataManager.java` (per-player persistent data), `teleportation/PlayerTeleporter.java`.
- **Ledger** (`ledger`): LGPL-3.0, Kotlin. `1.3.25`. github.com/QuiltServerTools/Ledger at `master` (`libs.versions.toml minecraft="26.3"`). `src/main/kotlin/com/github/quiltservertools/ledger/commands/arguments/SearchParamArgument.kt` (a custom Brigadier argument parser), `commands/subcommands/RestoreCommand.kt`, `database/DatabaseManager.kt` (an SQL backend), `listeners/BlockEventListener.kt` (event hooks), `api/CommandExtension.kt`.
- **LuckPerms** (`luckperms`): MIT. `v5.5.85-fabric`. github.com/lucko/LuckPerms at `master` (`minecraftVersion=26.3`). `fabric/src/main/java/me/lucko/luckperms/fabric/listeners/FabricPermissionsListener.java` (bridges into vanilla `LevelBasedPermissionSet`), `listeners/FabricPermissionsApiV1Listener.java` (the fabric-permissions-api bridge), `mixin/CommandsMixin.java`.
- **Carpet** (`carpet`): MIT. `26.3`. github.com/gnembon/fabric-carpet: **use tag `v26.3`**, because `master` is at `26.4-snapshot-8`. Paths (checked on master): `src/main/java/carpet/api/settings/SettingsManager.java` + `Rule.java` (annotation-driven `/carpet` rules), `CarpetSettings.java`, `commands/PlayerCommand.java` + `patches/EntityPlayerMPFake.java` (fake players), `mixins/ServerLevel_tickMixin.java`.
- spark (`spark`, GPL-3.0) for profiling and WorldEdit (`worldedit`, GPL-3.0, `7.4.6`) are on 26.3. Use them, don't rebuild them.

## Inventory, storage and backpacks

- **Traveler's Backpack** (`travelersbackpack`): Modrinth says LGPL-3.0, but there is no LICENSE file in the repo. Fabric 26.3 `26.3-11.4.5` (2026-11-14), but **the newest public Fabric source is branch `26.1-fabric`** (`minecraft_version=26.1.2`, commit 2026-11-13). `src/main/java/com/tiviacz/travelersbackpack/inventory/BackpackWrapper.java` (item-backed inventory), `inventory/BackpackContainer.java`, `component/Slots.java`/`Fluids.java` (data components holding inventory and fluids), `client/screens/BackpackScreen.java`, `compat/trinkets/BackpackTrinket.java`, `compat/accessories/TravelersBackpackAccessory.java`.
- **Inventory Sorting** (`inventory-sorting`): MIT. `3.0.1+fabric-26.3`. github.com/meza/Inventory-Sorter at `main` (Stonecutter with `gg.meza.stonecraft`: 26.1, 26.2, 26.3 × fabric and neoforge). Server-authoritative sorting. Notable for **JUnit coverage of sort logic and payload codecs** (`src/test/java/net/kyrptonaught/inventorysorter/network/PacketCodecTest.java`, `sort/SortTypeTest.java`). Also `src/main/java/net/kyrptonaught/inventorysorter/platform/fabric/FabricNetworkingPlatform.java`, `permissions/CommandPermission.java`.
- **Client Sort** (`clientsort`): Apache-2.0. `3.104.1+26.3`. github.com/TerminalMC/ClientSort at `mc26.3`. Client-only sorting by simulated clicks, so it works on vanilla servers: `common/src/main/java/dev/terminalmc/clientsort/mixin/client/AbstractContainerScreenMixin.java`, `CreativeModeInventoryScreenMixin.java`, `fabric/.../client/compat/modmenu/ModMenuImpl.java`.
- **Extended Drawers**, **Storage Drawers** and **Tom's Storage** (1.1, 1.2) for block storage. Mouse Tweaks (`mouse-tweaks`, BSD-3-Clause, `26.3-2.31-fabric`) is not inspected.

## Recipe viewer plugins (REI / JEI)

Status on 26.3 Fabric: **REI** `26.3.824+fabric` (MIT), **JEI** `31.17.0.113` (MIT, **beta** on Fabric), **EMI has no 26.x build** (latest 1.1.24 targets 1.21.1).
- **Farmer's Delight Refabricated**: all three side by side. `src/main/java/vectorwing/farmersdelight/integration/rei/CommonREIPlugin.java`, `ServerREIPlugin.java`, `rei/client/ClientREIPlugin.java`, `rei/client/categories/CookingPotCategory.java`; `integration/jei/JEIPlugin.java` + `jei/category/CookingRecipeCategory.java`; `integration/emi/EMIPlugin.java`. Entrypoints in `fabric.mod.json`: `rei_client`, `rei_common`, `jei_mod_plugin`. Note: its `gradle.properties` compiles against `rei_version=26.2.820`, `jei_version=29.5.0.26` and `emi_version=1.1.12+1.21`.
- **Tech Reborn** `src/client/java/techreborn/client/compat/rei/ReiPlugin.java`: `registerCategories`, `registerScreens` and `ExclusionZones` for a custom GUI base class. `client/compat/jei/recipe/transfer/BuiltScreenHandlerTransferInfo.java` is the JEI recipe-transfer handler.
- **Construction Wand** `integrations/recipe/ConstructionWandReiPlugin.java` / `ConstructionWandJeiPlugin.java`: minimal plugins that only add info pages.
- Upstream APIs: REI `api/src/main/java/me/shedaniel/rei/api/client/plugins/REIClientPlugin.java`, `default-plugin/.../plugin/client/DefaultClientPlugin.java` (the vanilla categories, the best example) at branch `26.3`; JEI `Common/src/api/java/mezz/jei/api/IModPlugin.java`, `Library/src/main/java/mezz/jei/library/plugins/vanilla/VanillaPlugin.java` at branch `26.3`.
