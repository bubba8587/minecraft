<!-- dte:A2,A1 -->

# Reference mods: items, enchantments, worldgen

Part of [Reference mods](README.md): scope, sources and the other parts are there.

Format: **Name** (`modrinth-slug`): license, Fabric 26.3 build on Modrinth (version, date), repo at `branch`. Paths are relative to the repo root.

## Custom items, tools and armor with data components

**Mythic Upgrades** (`mythic-upgrades`): Modrinth says MIT, but the repo has **no LICENSE file** (read only until confirmed). `5.1.1` (2026-09-28). github.com/TriQue06/mythic-upgrades-multiloader at `26.3-dev`.
- `common/src/main/java/net/trique/mythicupgrades/item/MythicToolMaterials.java`: the 26.x `ToolMaterial` record, `new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, durability, speed, attackBonus, enchantability, repairTag)`. Repair items are a `TagKey<Item>`.
- `common/src/main/java/net/trique/mythicupgrades/item/MythicArmorMaterials.java`: data-driven armor materials.
- `common/src/main/java/net/trique/mythicupgrades/item/MythicUpgradeTemplateItem.java`: smithing templates.
- `neoforge/src/main/java/net/trique/mythicupgrades/datagen/MythicTrimMaterialProvider.java`: trim materials (datagen sits on the NeoForge side in this repo).

**Construction Wand (Fabric)** (`construction-wand-fabric`): MIT. `2.1.3+26.3` (2026-09-20). github.com/JongWasTaken/ConstructionWand-Fabric at `master` (`minecraft_version=26.3`).
- `src/main/java/dev/smto/constructionwand/basics/option/WandOptions.java`: per-stack settings stored as data components.
- `src/main/java/dev/smto/constructionwand/items/wand/WandItem.java`, `wand/WandJob.java`: an item with block-placement logic and undo (`wand/undo/`).
- `src/main/java/dev/smto/constructionwand/containers/handlers/HandlerBundleComponent.java`: reads items from a bundle `DataComponents.BUNDLE_CONTENTS`.
- `src/main/java/dev/smto/constructionwand/integrations/polymer/`: optional server-side mode (the same items as `PolymerItem`).

**Tech Reborn** `src/main/java/techreborn/component/TRDataComponentTypes.java`, **Extended Drawers** `component/ModDataComponents.java` and **Universal Graves** `registry/GraveCompassComponent.java` are smaller `DataComponentType.builder()` examples with codecs.

## Enchantments and data-driven content from a mod

**Enchantments-Plus** (`enchantments-plus`): MIT. `1.2.6+26.3` (2026-10-26). github.com/RobertHoueland/enchantments-plus at `26.3`.
- `src/main/resources/data/enchantmentsplus/enchantment/lifesteal.json` (and 16 more): hand-written 26.3 enchantment JSON (`effects."minecraft:post_attack"`, `exclusive_set`, `supported_items`, `primary_items`, `slots`, `min_cost`/`max_cost`).
- `src/main/java/com/robdog777/enchantmentsplus/enchants/EnchantmentEffects.java`: a custom `EnchantmentEntityEffect` type (`MapCodec` with an `"action"` field), referenced from the JSON as `"type": "enchantmentsplus:custom"`.
- `src/main/resources/data/minecraft/tags/enchantment/{tradeable,treasure,on_random_loot,non_treasure}.json`: hooking into vanilla enchantment tags.
- `src/main/java/com/robdog777/enchantmentsplus/network/EnchantmentConfigPayload.java`: syncing the server config to clients.

**Air Hop** (`air-hop`): MPL-2.0 (code), assets ARR. `26.3.0` (2026-09-26). github.com/Fuzss/airhop at `26.3.x`.
- `Common/src/main/java/fuzs/airhop/common/init/ModRegistry.java`: registers an enchantment in a datagen `bootstrapEnchantments(BootstrapContext<Enchantment>)` with `Enchantment.enchantment(Enchantment.definition(...))` and `Enchantment.dynamicCost`.
- `Common/src/main/java/fuzs/airhop/common/data/ModEnchantmentTagProvider.java`; `network/client/ServerboundAirHopMessage.java`.

**Enchancement** (`enchancement`): **ARR, source-available (read only)**. `26.3-r4`. github.com/MoriyaShiine/enchancement at `main`. The biggest real-world set of custom enchantment effect component types.
- `common/src/main/java/moriyashiine/enchancement/common/init/EnchancementEnchantmentEntityEffectTypes.java`, `EnchancementEnchantments.java`, `EnchancementDataComponents.java`.
- `common/src/main/java/moriyashiine/enchancement/mixin/enchantmententityeffecttype/`: how each custom effect is wired in with mixins.
- `common/src/main/java/moriyashiine/enchancement/client/EnchancementClient.java`: `HudElementRegistry.attachElementBefore/After` usage.

Also see **PolyFactory** `item/FactoryEnchantmentEffectComponents.java` (LGPL) and Polymer's testmod `TestEnchantmentEntityEffect.java`. For a datapack-only take, see Enchantments Encore (2.1).

## Worldgen: biomes, features, structures, dimensions

**Lithostitched** (`lithostitched`): MIT. `2.0.6-fabric-26.3` (2026-10-13). github.com/Apollounknowndev/lithostitched at `26.3` (Stonecutter, `mod.mc_compat = ">=26.2"`). A worldgen library: datapack-driven "worldgen modifiers" (add or remove features, structures and spawns from JSON), custom processors, placement modifiers and density functions.
- `src/main/java/dev/worldgen/lithostitched/api/worldgen/modifier/WorldgenModifier.java`: the modifier registry type and its codecs.
- `src/main/java/dev/worldgen/lithostitched/api/worldgen/biomeinjector/BiomeInjector.java` + `ParameterBuilder.java`: injecting biomes into the multi-noise source.
- `src/main/java/dev/worldgen/lithostitched/api/worldgen/processor/LithostitchedProcessors.java`, `placementmodifier/LithostitchedPlacementModifiers.java`, `densityfunction/LithostitchedDensityFunctions.java`: registering custom worldgen codec types.
- `src/main/java/dev/worldgen/lithostitched/impl/worldgen/structure/AlternateJigsawStructure.java`: a custom jigsaw `StructureType`.
- `src/main/java/dev/worldgen/lithostitched/mixin/common/StructureTemplatePoolMixin.java` and `processor/*PieceMixin.java`: retrofitting processors into vanilla structures.

**Tectonic** (`tectonic`): MIT. `3.1.0+beta2-fabric-26.3` (beta, 2026-11-07). The datapack edition is `3.0.29-datapack`. github.com/Apollounknowndev/tectonic at **`stonecutter`** (the default branch `rewrite-squared` is stale).
- `src/main/java/dev/worldgen/tectonic/worldgen/densityfunction/ConfigNoise.java`, `ConfigConstant.java`, `ConfigClamp.java`: custom `DensityFunction` types whose values come from the config.
- `src/main/java/dev/worldgen/tectonic/worldgen/placementmodifier/HeightStabilizedCount.java`, `TileAcrossChunk.java`: custom `PlacementModifier`s.
- `src/main/java/dev/worldgen/tectonic/platform/fabric/ConfigResourceCondition.java`: a Fabric resource condition that switches datapack JSON on and off from config.
- `src/main/java/dev/worldgen/tectonic/client/gui/PresetSelectorScreen.java`: a world-creation screen.

**TerraBlender** (`terrablender`): LGPL-3.0. `26.3.0.0.9` (beta, 2026-10-02). github.com/Glitchfiend/TerraBlender at `26.3`.
- `common/src/main/java/terrablender/api/Region.java`, `Regions.java`: overworld and nether biome-region API.
- `example/Fabric/src/main/java/terrablender/example/TestRegion1.java`, `TestBiomes.java`, `TestSurfaceRuleData.java`, `datagen/DataGen.java`: a complete working example mod, datagen included.

**Repurposed Structures** (`repurposed-structures-fabric`): LGPL-3.0. `7.8.4+26.3-fabric` (2026-10-11). Modrinth lists no source URL, but the repo is github.com/TelepathicGrunt/RepurposedStructures at `26.3` (`minecraft_version=26.3`, with fabric and neoforge modules).
- `common/src/main/java/com/telepathicgrunt/repurposedstructures/world/structures/CityNetherStructure.java`, `StrongholdEndStructure.java`: custom `Structure` subclasses.
- `common/src/main/java/com/telepathicgrunt/repurposedstructures/world/structures/pieces/PieceLimitedJigsawManager.java`: a jigsaw assembler with per-piece limits.

**The Lost Cities** (`the-lost-cities`): MIT. `26.3-12.0.0-fabric` (2026-10-21). github.com/McJtyMods/LostCities at `26.3_fabric`.
- `src/main/resources/data/lostcities/dimension/lostcity.json` + `dimension_type/lostcity.json`: a datapack-defined custom dimension shipped by a mod.
- `src/main/java/mcjty/lostcities/worldgen/LostCityFeature.java`, `LostCityTerrainFeature.java`: whole-chunk generation run as a `Feature`.
- `src/main/java/mcjty/lostcities/setup/CustomRegistries.java`: custom datapack registries (city styles, buildings).

**BetterEnd** `src/main/java/org/betterx/betterend/world/biome/land/*.java` shows code-defined End biomes through BCLib. Terralith, Incendium and Nullscape are Stardust Labs License: read only, and their public repos are stale (Terralith's GitHub default branch is `1.20`, last commit 2024-05).
