<!-- dte:A2,A1 -->

# Reference mods: blocks, machines, entities

Part of [Reference mods](README.md): scope, sources and the other parts are there.

Format: **Name** (`modrinth-slug`): license, Fabric 26.3 build on Modrinth (version, date), repo at `branch`. Paths are relative to the repo root.

## Custom blocks, block entities, GUIs and menus

**Farmer's Delight Refabricated** (`farmers-delight-refabricated`): MIT. Fabric 26.3 build `26.3-3.6.30` (2026-10-24). github.com/MehVahdJukaar/FarmersDelightRefabricated at `fabric/latest/26.3` (`minecraft_version=26.3`).
- `src/main/java/vectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity.java`: a BE that implements Fabric `ExtendedMenuProvider<BlockPos>`, saves with 26.x `loadAdditional(ValueInput)`/`saveAdditional(ValueOutput)` (not NBT `CompoundTag`), and exposes inventory through Fabric Transfer `ItemStorage`/`Storage<ItemVariant>`.
- `src/main/java/vectorwing/farmersdelight/common/block/entity/container/CookingPotMenu.java` (+ `CookingPotResultSlot`, `CookingPotMealSlot`): an `AbstractContainerMenu` with custom slots and `ContainerData` progress sync.
- `src/main/java/vectorwing/farmersdelight/client/gui/CookingPotScreen.java` and `CookingPotRecipeBookComponent.java`: the screen, plus a recipe-book integration for a custom recipe type.
- `src/main/java/vectorwing/farmersdelight/common/registry/ModMenuTypes.java`: menu type registration.
- `src/main/java/vectorwing/farmersdelight/common/block/entity/SkilletBlockEntity.java` / `AbstractStoveBlockEntity.java`: a BE with no GUI that shows its items in the world, and heat sources.

**Extended Drawers** (`extended-drawers`): Apache-2.0. `5.2.0+mc.26.3` (2026-10-11). github.com/MattiDragon/ExtendedDrawers at `26.3` (`libs.versions.toml minecraft="26.3"`).
- `src/main/java/io/github/mattidragon/extendeddrawers/block/entity/DrawerBlockEntity.java`: a storage BE that registers `ItemStorage.SIDED`.
- `src/client/java/io/github/mattidragon/extendeddrawers/client/renderer/AbstractDrawerBlockEntityRenderer.java` (+ `DrawerBlockEntityRenderer`, `CompactingDrawerBlockEntityRenderer`): BE renderers that draw items and text on a block face.
- `src/main/java/io/github/mattidragon/extendeddrawers/component/ModDataComponents.java`: data components on block items, so contents survive breaking the block.
- `src/main/java/io/github/mattidragon/extendeddrawers/networking/SetLimiterLimitPayload.java`: a small C2S payload driven by a GUI.

**Tom's Simple Storage** (`toms-storage`): MIT. Fabric 26.3 build `26.3-2.12.2-fabric` (2026-10-15), but **the public source stops at the `26.2` branch** (`Fabric/gradle.properties minecraft_version=26.2`). It is the reference for a storage terminal and connector network.
- `Fabric/src/main/java/com/tom/storagemod/inventory/PlatformInventoryAccess.java` and `PlatformMultiInventoryAccess.java`: wraps Fabric Transfer to aggregate many inventories.
- `Fabric/src/main/java/com/tom/storagemod/platform/PlatformBlockEntity.java`, `screen/PlatformContainerScreen.java`: a thin platform layer for a two-loader mod.

## Machines and item/fluid/energy transfer

**Tech Reborn** (`techreborn`): MIT. `6.2.1` (2026-10-23). github.com/TechReborn/TechReborn at `26.3` (default branch). Contains RebornCore.
- `RebornCore/src/main/java/reborncore/common/powerSystem/PowerAcceptorBlockEntity.java`: energy through Team Reborn Energy (`team.reborn.energy.api.EnergyStorage`, `SimpleSidedEnergyContainer`) and items through Fabric `ContainerItemContext`/`ContainerStorage`.
- `RebornCore/src/main/java/reborncore/common/blockentity/SlotConfiguration.java` and `FluidConfiguration.java`: per-side IO configuration, auto-input and auto-output through `ItemStorage.SIDED`/`FluidStorage.SIDED`.
- `RebornCore/src/main/java/reborncore/common/screen/builder/ScreenHandlerBuilder.java` (+ `BlockEntityScreenHandlerBuilder`): a fluent menu builder that syncs fields with no hand-written `ContainerData`.
- `src/main/java/techreborn/blockentity/machine/tier1/AlloySmelterBlockEntity.java`: a typical recipe machine.
- `src/main/java/techreborn/init/TRBlockEntities.java`, `src/main/java/techreborn/events/ModRegistry.java`: BE type registration and lookup registration.

**PolyFactory** (`polyfactory`): LGPL-3.0. `0.13.1+26.3` (2026-09-28). github.com/patbox/PolyFactory at `master` (`minecraft_version=26.3`). A server-side machine mod: rotation networks, conveyors and fluids, all built on Polymer (see `mods-server-commands-inventory.md#server-side-only-mods-polymer`).
- `src/main/java/eu/pb4/polyfactory/block/mechanical/machines/crafting/GrinderBlock.java` / `GrinderBlockEntity.java`: a machine block with an `ElementHolder` model, built on `eu.pb4.factorytools.api.block.FactoryBlock`.
- `src/main/java/eu/pb4/polyfactory/nodes/`: graph-based power and fluid networks.
- `src/main/java/eu/pb4/polyfactory/models/fluid/TopFluidViewModel.java`: shows fluid levels with display entities.
- `src/main/java/eu/pb4/polyfactory/item/FactoryDataComponents.java`, `FactoryEnchantmentEffectComponents.java`: custom data components and a custom **enchantment effect component** type.

**Storage Drawers** (`storagedrawers`): MIT. `26.3.0.1+fabric` (2026-09-29). github.com/jaquadro/StorageDrawers at `26.3` (the version lives in `fabric/build.gradle.kts`; root `gradle.properties` still says 1.21). Fabric, Forge and NeoForge, through its own "chameleon" platform layer.
- `fabric/src/main/java/com/jaquadro/minecraft/storagedrawers/capabilities/PlatformCapabilities.java`: `ItemStorage.SIDED` registration on Fabric.
- `fabric/src/main/java/com/texelsaurus/minecraft/chameleon/service/FabricNetworking.java`: a cross-loader payload layer.
- `common/src/main/java/com/jaquadro/minecraft/storagedrawers/core/ModDataComponents.java`.

Not on Fabric 26.3: Modern Industrialization (last 1.21.1), Oritech (last 26.1.2, CC-BY-4.0), Modern Dynamics (NeoForge only for 26.3), Create Fabric (1.20.1), Simple Pipes (1.21.1), AE2 and Mekanism (no Fabric builds).

## Custom entities, mob AI, renderers and models (vanilla model system)

**Mutant Monsters** (`mutant-monsters`): code AGPL-3.0-or-later (read only unless we go GPL), assets ARR. `26.3.1` (2026-10-06). github.com/Fuzss/mutantmonsters at `26.3.x`. Fabric and NeoForge through Fuzss's Puzzles Lib (`project.libs=26.3-SNAPSHOT`).
- `Common/src/main/java/fuzs/mutantmonsters/common/world/entity/mutant/MutantZombie.java`: a large hostile mob with `registerGoals()` and custom attack goals.
- `Common/src/main/java/fuzs/mutantmonsters/common/world/entity/ai/goal/`: reusable goals (`AnimationGoal`, `MutantMeleeAttackGoal`, `AvoidDamageGoal`, `HurtByNearestTargetGoal`).
- `Common/src/main/java/fuzs/mutantmonsters/common/client/model/MutantZombieModel.java`: `extends EntityModel<MutantZombieRenderState>`, with `static LayerDefinition createBodyLayer()` and `setupAnim(state)`, the 26.x render-state pattern.
- `Common/src/main/java/fuzs/mutantmonsters/common/client/renderer/entity/MutantZombieRenderer.java` + `renderer/entity/state/MutantZombieRenderState.java`, `client/model/geom/ModModelLayers.java`.
- `Common/src/main/java/fuzs/mutantmonsters/common/client/renderer/rendertype/ModRenderTypes.java`: a custom `RenderPipeline`/render type.
- `Common/src/main/java/fuzs/mutantmonsters/common/network/ClientboundAnimationMessage.java`: server-triggered animation sync.

**BetterEnd** (`betterend`): MIT (code; assets under `LICENSE.ASSETS`). `26.302.1` (2026-11-01). github.com/quiqueck/BetterEnd at `release/26.3`. Depends on BCLib (MIT, `bclib`) and WunderLib.
- `src/main/java/org/betterx/betterend/registry/EndEntities.java` and `EndEntitiesRenders.java`: entity type, attribute and renderer registration.
- `src/main/java/org/betterx/betterend/entity/SilkMothEntity.java`, `entity/model/SilkMothEntityModel.java`, `entity/render/SilkMothEntityRenderer.java`: a small flying ambient mob end to end.
- `src/main/java/org/betterx/betterend/entity/model/EndFishEntityModel.java`, `CubozoaEntityModel.java`: water mobs.

**Boids** (`boids`): MIT. `2.0.0+26.3` (2026-09-16). github.com/Tomate0613/boids at `26.3`. Server-only flocking AI added to vanilla fish.
- `src/main/java/dev/doublekekse/boids/goals/BoidGoal.java`: a custom `Goal` with steering math.
- `src/main/java/dev/doublekekse/boids/mixin/MobMixin.java`: injects goals into existing vanilla mobs.
- `src/main/java/dev/doublekekse/boids/asm/BoidsMixinPlugin.java` + `IfMod.java`: conditional mixins (apply only if another mod is present).

**SmartBrainLib** (`smartbrainlib`): MPL-2.0. `2.0.3` (2026-10-04). github.com/Tslat/SmartBrainLib at `Main` (`libs.versions.toml minecraft="26.3"`). A library that replaces Goals with Brain-based behaviours. Its examples are the best documentation of the vanilla `Brain`.
- `common/src/main/java/net/tslat/smartbrainlib/example/SBLSkeleton.java`: a full mob built on SBL.
- `common/src/main/java/net/tslat/smartbrainlib/api/SmartBrainOwner.java`, `api/core/behaviour/custom/attack/AnimatableMeleeAttack.java`.
- `fabric/src/main/java/net/tslat/smartbrainlib/example/boilerplate/SBLExampleCommon.java`: Fabric registration boilerplate.

Not on Fabric 26.3: Cobblemon (1.21.1), Bosses of Mass Destruction (1.21.1), Creeper Overhaul (ARR). Friends&Foes is on 26.3 but CC-BY-NC-ND (read only). Naturalist has no public source.

## Animated entities (GeckoLib)

**The Graveyard** (`the-graveyard-fabric`): GPL-3.0 (read only). `4.0.0+mc26.3-fabric` (2026-10-27). github.com/finallion/The_Graveyard at `26.3` (default branch is `1.21.8`). Uses `com.geckolib:geckolib-fabric-26.3:5.5.7` (`fabric/build.gradle`).
- `common/src/main/java/com/lion/graveyard/entities/LichEntity.java`: `extends Monster implements GeoEntity`, with `registerControllers(AnimatableManager.ControllerRegistrar)`, `RawAnimation` and `GeckoLibUtil` cache. GeckoLib 5 packages are `com.geckolib.*`, not `software.bernie.geckolib.*`.
- `common/src/main/java/com/lion/graveyard/entities/models/LichModel.java`: `extends GeoModel<LichEntity>`.
- `common/src/main/java/com/lion/graveyard/entities/renders/LichRenderer.java`: `GeoEntityRenderer<LichEntity, R extends LivingEntityRenderState>`, using `GeoRenderState`/`DataTickets`/`BoneSnapshots` (the GeckoLib 5 render-state API).
- `common/src/main/java/com/lion/graveyard/init/TGEntityRenderers.java`; `entities/ai/goals/LichMeleeGoal.java`: animation-timed attack goal.
- `common/src/main/java/com/lion/graveyard/blockentities/renders/SarcophagusBlockEntityRenderer.java`: an animated BE.

**GeckoLib itself** (`geckolib`): MIT. `5.5.7` (2026-09-22). github.com/bernie-g/geckolib at `main` (`minecraft strictly [26.3,)`). The 26.3 branch has **no testmod or examples**. Read `common/src/main/java/com/geckolib/renderer/` and `fabric/src/main/java/com/geckolib/network/GeckoLibNetworkingFabric.java`. The wiki is UNVERIFIED for 26.x.

Other GeckoLib 26.3 mods (Naturalist and others) are closed source. AzureLib is the alternative (`../libraries/README.md`).
