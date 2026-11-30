<!-- dte:A2,A1 -->
# Third-party Fabric libraries on Minecraft 26.3

Scope: which popular Fabric libraries have Fabric builds for 26.3 right now, how to depend on them with our Loom 1.19 / no-remap setup, and the core API of each. Verified 2026-11-14 against MC 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3. Sources: Modrinth API v2 (`/v2/project/<slug>/version?loaders=["fabric"]`), each maven's `maven-metadata.xml` (HTTP 200 checked), and shallow clones of each library's 26.3 branch (class/method names below were grepped from those clones unless marked UNVERIFIED).

## Parts

- [availability.md](availability.md): One table: every library checked, its 26.3 status, version, maven coordinate and repo.
- [config.md](config.md): Config libraries: Mod Menu, YACL, Cloth Config, owo-lib (not on 26.3), Fzzy Config, MidnightLib, Forge Config API Port.
- [content-and-data.md](content-and-data.md): Content and data libraries: Cardinal Components vs the Fabric Data Attachment API, GeckoLib, AzureLib, Trinkets/Accessories, Architectury, Resourceful Lib, Puzzles Lib, Moonlight (not on Fabric 26.3), Balm.
- [recipe-viewers-and-guides.md](recipe-viewers-and-guides.md): REI, JEI, RRV, and in-game documentation / guide book libraries.
- [server-side.md](server-side.md): The server-side (vanilla-client compatible) stack: Polymer, Placeholder API, sgui, Server Translations API, permissions APIs.
- [performance-and-overlays.md](performance-and-overlays.md): Performance/rendering mods as compat targets (Sodium and friends); Jade and WTHIT.
- [dev-tooling-and-misc.md](dev-tooling-and-misc.md): Fabric Language Kotlin, MixinExtras, MixinSquared, DevAuth; LambDynamicLights, Player Animation Library, and what is gone (Pehkui, Origins, Create, Cloth API).
- [recommendations.md](recommendations.md): What to use for each need on 26.3, what is not available, where to look for more.

## How to read and use this file

### Our Gradle setup (no remapping)

- 26.x Loom (`net.fabricmc.fabric-loom`) does not remap. Use plain `implementation`, `compileOnly`, `runtimeOnly`, `localRuntime` and `include`. `modImplementation`, `modCompileOnly`, `modRuntimeOnly` and `modLocalRuntime` are gone. Every library README still shows `mod*`. Strip the `mod` prefix. Mod Menu's README says so: "Prior to Minecraft 26.1 (or when using mappings), use `modImplementation`".
- Jar-in-jar still works: `implementation include("group:artifact:ver")` (Mod Menu's own build does `implementation include(fabricApi.module(...))` and `compileOnly include("eu.pb4:placeholder-api:...")`).
- The shared build `gradle/fabric-mod.gradle` declares only the Modrinth maven (`maven.modrinth` group only), since no mod uses another library maven yet (unused repos cost lookups on a cold cache). A library from any other repo listed below needs that repo in the mod's own `build.gradle` `repositories {}` block, e.g. `maven { name = 'TerraformersMC'; url = 'https://maven.terraformersmc.com/'; content { includeGroup 'com.terraformersmc' } }`. Use `exclusiveContent` or `content { includeGroup ... }` so Gradle doesn't query every repo for every artifact.
- Library POMs declare `compile` deps on Fabric API, Fabric Loader and other libs. For example, puzzleslib-fabric 26.3.18's POM pulls fabric-api 0.165.0+26.3, forgeconfigapiport-fabric and fabric-loader. Gradle picks the highest version, which is usually harmless. If a transitive dep drags in something you don't want, add `{ transitive = false }` or `exclude group: ...`. Modonomicon's docs use `transitive = false`.
- The game has been unobfuscated since 26.1, so library jars use Mojang names. `net.minecraft.resources.Identifier` is the real Mojang class in 26.x: `ResourceLocation` was renamed, and every 26.3 library below uses `Identifier.fromNamespaceAndPath(...)` / `Identifier.parse(...)` (src: common `net/minecraft/resources/Identifier.java`). Don't confuse it with the Yarn-era `net.minecraft.util.Identifier`.
- Modrinth maven: `maven.modrinth:<slug-or-project-id>:<version_number-or-version-id>`, served at `https://api.modrinth.com/maven/maven/modrinth/<slug>/<ver>/<slug>-<ver>.jar`. When one `version_number` is shared across several MC versions (example: player-animation-library `1.2.9` exists for 26.1, 26.2 and 26.3), Modrinth serves the newest one. Pin the immutable version ID instead, e.g. `maven.modrinth:player-animation-library:lQIjpkZc`.

### Status legend

- OK: a Fabric build that lists `26.3` exists on Modrinth or the official maven.
- BETA: the 26.3 build is tagged beta/alpha.
- NO: no Fabric 26.3 build. The latest supported MC version is given.

## Gotchas and recent changes (1.21.x to 26.x)

1. Every README still shows `modImplementation`. Strip the `mod` prefix (`implementation`, `compileOnly`, `localRuntime`).
2. GeckoLib changed its maven group and package: `software.bernie.geckolib` became `com.geckolib`, in both the artifact and the Java package.
3. CCA 8: Mojmap module renames (`-world` to `-level`, `-level` to `-leveldata`). The component base is now `org.ladysnake.cca.api.v8.component.CardinalComponent` with `readData(ValueInput)` / `writeData(ValueOutput)`. Item components are gone in favour of vanilla data components (migration only).
4. EMI, Patchouli, Lavender, owo-lib, Trinkets (original), Accessories, Moonlight, ModernFix (Fabric), Pehkui, Origins, Create and YUNG's API have **no Fabric 26.3 builds**. Mods that hard-depend on them can't be used on 26.3.
5. JEI on Fabric now also requires MezzConfig. JEI's Fabric plugin entrypoint is `jei_mod_plugin`.
6. Sodium provides `indium`, so Indium is obsolete. The Sodium 0.9.3 betas break every Iris release for 26.3 so far (`iris <=1.12.0`), so pair Iris 1.11.7 with Sodium 0.9.2.
7. Fabric API now has its own permission API (`fabric-permission-api-v1`) with typed nodes and `TriState` results. LuckPerms supports it.
8. Placeholder API 3.x split registration into `Placeholders.registerServer` and `registerCommon`, and parsing goes through `NodeParser.builder()...parseComponent(text, ParserContext)`.
9. WTHIT 21 splits plugins into `IWailaCommonPlugin` and `IWailaClientPlugin` (the single `IWailaPlugin` is deprecated), declared in `waila_plugins.json`.
10. Trinkets on 26.x means Patbox's fork, `eu.pb4.trinkets`. The API package differs from `dev.emi.trinkets`.
11. Modrinth maven: if a `version_number` is reused across MC versions, pin the version ID.
12. Mod Menu 21 bundles Placeholder API. You don't need to add it yourself.
13. YACL 3.9.8 and later are built for 26.4 snapshots. Pin `+26.3-fabric`.
14. Vanilla renames that show up in library APIs: `GuiGraphics` is now `GuiGraphicsExtractor` (JEI's `IRecipeCategory#draw`), click handling uses `ContainerInput` (sgui `onClick`), and rendering is submit-based (`SubmitNodeCollector` in Trinkets renderers). `Identifier` replaced `ResourceLocation`.
