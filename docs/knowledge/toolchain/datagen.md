<!-- dte:A2,A1 -->

# Datagen (fabric-data-generation-api-v1; verified in `mods/refmod`)

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

There is no separate datagen note; this is the working 26.3 recipe (src: fapi fabric-data-generation-api-v1 testmod `DataGeneratorTestEntrypoint.java`; refmod `src/client/java/.../datagen/RefModDataGenerator.java`).
- Per-mod `build.gradle`: `fabricApi { configureDataGeneration { client = true } }` (a second `fabricApi {}` block after the shared one is fine). `client = true` is needed because `FabricModelProvider` (package `net.fabricmc.fabric.api.client.datagen.v1.provider`) and `BlockModelGenerators`/`ItemModelGenerators` (`net.minecraft.client.data.models`) are client classes, so with split source sets the entrypoint class lives in `src/client/java`.
- `fabric.mod.json`: `"fabric-datagen": ["<fqcn of your DataGeneratorEntrypoint>"]`. In `onInitializeDataGenerator(FabricDataGenerator g)`: `var pack = g.createPack(); pack.addProvider(MyRecipes::new); ...`.
- Provider constructors: `FabricRecipeProvider`, `FabricBlockLootSubProvider`, `FabricLanguageProvider`, `FabricTagsProvider.ItemTagsProvider` take `(FabricPackOutput, CompletableFuture<HolderLookup.Provider>)` (`ItemTagsProvider` has a 3-arg overload with a `BlockTagsProvider` for `copy(...)`); `FabricModelProvider` takes `(FabricPackOutput)` only. Methods: recipes `createRecipeProvider(...)` (`../content/recipes.md#recipe-datagen-263`); loot `generate()` with `dropSelf(block)`; tags `addTags(registries)` with `builder(TagKey).add(ResourceKey)` (keys, not objects: `item.builtInRegistryHolder().key()`); lang `generateTranslations(registries, b)` with `b.add(Item|Block|EntityType|ResourceKey<CreativeModeTab>|TagKey|String key, value)`; models `generateBlockStateModels(BlockModelGenerators)` (`createTrivialCube(block)`, or for a boolean property copy vanilla `createRedstoneLamp`: `BlockModelGenerators.plainVariant(TexturedModel.CUBE.create(block, gen.modelOutput))`, `gen.createSuffixedVariant(block, "_on", ModelTemplates.CUBE_ALL, TextureMapping::cube)`, `gen.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(BlockModelGenerators.createBooleanModelDispatch(PROP, on, off)))`; these are access-widened by Fabric) and `generateItemModels(ItemModelGenerators)` (`generateFlatItem(item, ModelTemplates.FLAT_ITEM | FLAT_HANDHELD_ITEM)`). `MultiVariant` is `net.minecraft.client.data.models.MultiVariant`. Block items get an `items/<id>.json` pointing at the block model without extra code.
- `./gradlew :<mod>:runDatagen` writes `src/main/generated/{assets,data}` plus a `.cache/` folder; recipes also emit `data/<ns>/advancement/recipes/<category>/<id>.json`. Textures are not generated: ship `textures/block|item/*.png` yourself.

Custom run:

```groovy
loom.runs {
    client {
        jvmArguments.add("-Dmixin.debug.export=true")
        systemProperties.put("mixin.debug.verbose", "true")
        programArguments.addAll("--username", "Dev")
        environmentVars.put("FOO", "1")
    }
    secondClient {
        inherit client
        displayName = "Minecraft Client 2"
        runDirectory = file("run2")
        sourceSet = sourceSets.client.name
    }
    remove server
}
loom.runs.configureEach { generateRunConfig = true }   // for subprojects (default: root project only)
```

The full property list (loom-jar `RunConfiguration`): `displayName, jvmArguments, programArguments, environmentVars, systemProperties, runtimeEnvironment ("client"|"server"), appendProjectPathToDisplayName, mainClass, sourceSet, runDirectory, generateRunConfig, preferGradleTask, ideConfigFolder, devLaunchMainClass`. Methods: `inherit(other)`, `client()`, `server()`, `serverWithGui()`, `task { RunGameTask -> }`. The old methods `vmArg`, `programArg`, `property`, `runDir`, `source`, `name`, `ideConfigGenerated` and `environment` still exist on `RunConfigSettings` but are deprecated. The property API exists since Loom 1.17.

`RunGameTask`/`AbstractRunTask` extends `JavaExec` and adds `useXvfb`, `microsoftAuthenticationEnabled`, `offline` (CLI `--offline`), `profile` (CLI `--profile=<name>`) and `tracy {}`.
