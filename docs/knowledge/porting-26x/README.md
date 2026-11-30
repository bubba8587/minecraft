<!-- dte:A2,A1 -->
# Porting Fabric mods: 1.21.x -> 26.1 -> 26.2 -> 26.3 (+ 26.4 snapshots)

Scope: breaking changes for Fabric modders across the 26.x line, the Fabric API module and class renames, and a Yarn -> Mojang name cheat sheet. Verified 2026-11-14 against the MC 26.3 decompiled source (`/tmp/claude-0/mcsrc/common`, `/client`), Fabric API 0.166.2+26.3 (`/tmp/claude-0/mcsrc/fabric-api`), fabric-docs (`develop/porting`, `versions/26.1.2/develop/porting/*`), the Fabric blog posts for 26.1 (2026-03-14), 26.2 (2026-06-15) and 26.3 (2026-09-15), the NeoForged migration primers (docs.neoforged.net/primer/docs/26.1, 26.2, 26.3), and minecraft.wiki "Java Edition 26.4" (snapshots 1-7).

Tags used below: **[src]** means the class or member was checked to exist in the 26.3 source. **[blog]** means Fabric blog. **[primer]** means NeoForged primer (vanilla changes only). Anything else not checked is marked UNVERIFIED.

See also `../toolchain/README.md` (build script changes in detail) and `../mixins/README.md`.

## Parts

- [fabric-api-changes.md](fabric-api-changes.md): Fabric API module changes from 1.21.11 to 26.3, and the class and member renames done in 26.1.
- [to-26-1.md](to-26-1.md): 1.21.11 -> 26.1: platform and toolchain, notable vanilla changes, new Fabric API.
- [to-26-2.md](to-26-2.md): 26.1 -> 26.2: Fabric and vanilla changes.
- [to-26-3.md](to-26-3.md): 26.2 -> 26.3 "Wilderness Bound": Fabric API removals and additions, vanilla changes.
- [snapshots-26-4.md](snapshots-26-4.md): 26.4 snapshots in progress.
- [yarn-to-mojang.md](yarn-to-mojang.md): Yarn -> Mojang name cheat sheet (core, world, entities, items/blocks, data/network, menus, rendering, frequent methods).

## TL;DR porting order

1. **Still on Yarn (1.21.x)?** First migrate names on the *old* version, with `./gradlew migrateMappings --mappings "net.minecraft:mappings:<old mc>"` (Loom 1.13+, remap plugin) or the Ravel IntelliJ plugin. Neither tool renames Fabric API symbols or mixin strings.
2. Build script (`../toolchain/README.md#what-changed-in-unobfuscated-loom-121x-to-26x-and-how-it-trips-people-up`): use plugin id `net.fabricmc.fabric-loom`, delete `mappings`, change `mod*` configurations to plain configurations, `remapJar` to `jar`, Java 25, Gradle 9.x, Loom 1.19.x, Loader 0.20.1, FAPI `0.166.2+26.3`. Change the class tweaker header `named` to `official`. Remove mixin refmaps.
3. Replace every dependency with a 26.x build. 1.21.x jars cannot load, not even as `compileOnly`.
4. Fix the Fabric API renames (`fabric-api-changes.md#fabric-api-class-and-member-renames-done-in-261`). Use the IntelliJ migration map `fabric-api-26-1-migration-map.xml` linked from fabric-docs `versions/26.1.2/develop/porting/fabric-api.md`.
5. Fix vanilla changes version by version (`to-26-1.md`, `to-26-2.md`, `to-26-3.md`). Recompile, then run the game and let `defaultRequire: 1` tell you which mixins lost their targets.
6. Re-run datagen, because many data formats changed (loot, features, recipes, trades, brewing, fuel).

## Things that are gone (search your code for these)

`GuiGraphics`, `MultiBufferSource`, `Tesselator`, `AxeItem`, `HoeItem`, `ShovelItem`, `ConfiguredFeature`, `OreConfiguration`, `TreeConfiguration`, `ContextAwarePredicate`, `advancements.criterion.*` (became `triggers`/`predicates`), flat `loot.providers.number.ConstantValue`/`UniformGenerator` (became `.ints`/`.floats`), `Block#codec`, `ItemBlockRenderTypes`, `BlockRenderDispatcher`, `ItemRenderer`, `Entity#interactAt`, `EntityType.<CONSTANT>` (moved to `EntityTypes`), `Minecraft#setScreen`, `FabricPotionBrewingBuilder`, `FuelRegistry`, `CompostingChanceRegistry`, `Strippable/Tillable/FlattenableBlockRegistry`, `TradeOfferHelper`, `HudRenderCallback`, `fabric-convention-tags-v1`, `fabric-loot-api-v2`, the `fabric` mod id, GLFW input constants. The class-level items were verified absent in the 26.3 source with `find`; the FAPI items were verified absent in fapi 26.3.

Method to check whether a symbol still exists:

```sh
find /tmp/claude-0/mcsrc/common /tmp/claude-0/mcsrc/client -name 'ClassName.java'
grep -rn "methodName(" /tmp/claude-0/mcsrc/common/net/minecraft/path/To/Class.java
grep -rln "OldFabricName" /tmp/claude-0/mcsrc/fabric-api --include=*.java
```

The fabric-docs reference mods for each version (`/tmp/claude-0/mcsrc/fabric-docs/reference/{1.21.11,26.1.2,latest}`) are good diffs. `latest` targets 26.2 (`build.gradle: minecraftVersion = "26.2"`), so its imports of `AxeItem`, `HoeItem`, `ShovelItem`, `ConfiguredFeature` and loot `ConstantValue` are already stale for 26.3.
