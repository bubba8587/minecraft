<!-- dte:A2,A1 -->
# Fabric toolchain on 26.x: Loom, fabric.mod.json, Loader API, class tweakers, dev env

Scope: build tooling and low-level mod plumbing for Fabric on unobfuscated Minecraft 26.x. Verified 2026-11-14 against Loom 1.19.4, Gradle 9.8.2, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Minecraft 26.3 (Java 25).

Sources used (short names): `loom-jar` = `~/.gradle/caches/modules-2/files-2.1/net.fabricmc/fabric-loom/1.19.4/*.jar` (inspected with javap); `loader-jar` = `.../net.fabricmc/fabric-loader/0.20.1/*.jar`; `ct-jar` = `.../net.fabricmc/class-tweaker/0.3.0`; `fabric-docs` = `/tmp/claude-0/mcsrc/fabric-docs/develop/...`; `fapi` = `/tmp/claude-0/mcsrc/fabric-api/...`; `example-mod` = FabricMC/fabric-example-mod (26.3 branch, checked out at `/tmp/claude-0/ref/fabric-example-mod`); `repo` = this repo (`/home/user/minecraft`).

## Parts

- [build-files.md](build-files.md): Loom plugin IDs, the canonical 26.3 build files (with Gradle 9 notes) and the no-remap dependency configurations.
- [loom-dsl.md](loom-dsl.md): The `loom {}` DSL reference, verified against `LoomGradleExtensionAPI`.
- [source-sets-and-runs.md](source-sets-and-runs.md): Split environment source sets, run configurations, the built-in Microsoft login, other Loom tasks, caches, CI.
- [datagen.md](datagen.md): Datagen with fabric-data-generation-api-v1 (verified in `mods/refmod`).
- [fabric-mod-json.md](fabric-mod-json.md): `fabric.mod.json` (schemaVersion 1) fields and version ranges.
- [loader-api.md](loader-api.md): The Fabric Loader API (`FabricLoader`, entrypoints, mod metadata) and Loader system properties.
- [class-tweakers.md](class-tweakers.md): Class tweakers, the successor of access wideners (access widening, interface injection, enum extension).
- [dev-environment.md](dev-environment.md): Development environment tips (IDE, hot swap, several clients) and logging.

## Current version matrix

| Thing | Version | Where it is pinned |
|---|---|---|
| Minecraft | 26.3 (data pack 121.0, resource pack 97.1, `java_version: 25` in `version.json`) | `gradle.properties: minecraft_version` |
| Fabric Loom | 1.19.4 (maven.fabricmc.net latest release; `1.19-SNAPSHOT` also published) | `gradle.properties: loom_version` |
| Gradle | 9.8.2 | `gradle/wrapper/gradle-wrapper.properties` |
| Fabric Loader | 0.20.1 (bundles Mixin `net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7`, MixinExtras 0.5.5, ASM 9.10.1) | `loader_version` |
| Fabric API | 0.166.2+26.3 (26.4 snapshot builds exist: `0.166.2+26.4`) | `fabric_api_version` |
| Java | 25 for compile, run and the Gradle daemon JVM | toolchain + `options.release` |

Historic minimums (from the Fabric blog): 26.1 needed Loom 1.15 / Gradle 9.4 / Loader 0.18.4; 26.2 needed Loom 1.17 / Gradle 9.5.1 / Loader 0.19.3; 26.3 was announced with Loom 1.17 / Gradle 9.6 / Loader 0.19.5. Class tweakers need Loader >= 0.18.0 and Loom >= 1.12. Enum extension needs Loader >= 0.19.0 and Loom >= 1.16 (the 26.2 blog says 1.17). The property-based run-config DSL needs Loom >= 1.17.

Check current values at https://fabricmc.net/develop. Maven metadata: `https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml`, `.../fabric-loader/maven-metadata.xml`, `.../net/fabricmc/fabric-api/fabric-api/maven-metadata.xml`.

## What changed in unobfuscated Loom (1.21.x to 26.x), and how it trips people up

The no-remap plugin throws on any mapping or remap API. These are literal error strings in loom-jar:
- `Cannot use Mojang mappings in a non-obfuscated environment` (`loom.officialMojangMappings()`)
- `Cannot configure layered mappings in a non-obfuscated environment` (`loom.layered {}`, so no Parchment layering)
- `Cannot create remap configurations in a non-obfuscated environment` (`createRemapConfigurations`)
- `Cannot add remap configuration ...`, `Cannot add remapper extension ...`, `Cannot get intermediate mappings provider ...`, `Cannot configure known indyBsms ...`

Porting checklist (fabric-docs `versions/26.1.2/develop/porting/index.md` plus the 26.1 blog):
1. Change the plugin id from `fabric-loom` (or `net.fabricmc.fabric-loom-remap`) to `net.fabricmc.fabric-loom`, in `build.gradle` and in `settings.gradle` if it is declared there.
2. Delete the `mappings ...` dependency line. There is nothing to replace it with: 26.x ships with Mojang names and real parameter and local-variable names.
3. `modImplementation` becomes `implementation`. Likewise `modApi` becomes `api`, `modCompileOnly` becomes `compileOnly`, `modRuntimeOnly` becomes `runtimeOnly`, and `modLocalRuntime` becomes `localRuntime`.
4. `remapJar` becomes `jar`, and `remapSourcesJar` becomes `sourcesJar`. There is no `-dev` classifier any more: `build/libs/<name>-<ver>.jar` is the shipping jar. The jar manifest carries `Fabric-Mapping-Namespace: official`.
5. Change the class tweaker or access widener header namespace from `named` (or `intermediary`) to `official`.
6. Move Java to 25: `options.release = 25` and the toolchain set to 25. IntelliJ must be 2025.3+ (the 26.1 blog says this is required for mixins to work correctly).
7. Mods built for 1.21.11 or older will not load on 26.x, and will not even work as `compileOnly`. Every dependency must have a 26.x build.
8. Depend on `fabric-api`, not `fabric`. The `fabric` mod id provide was removed in 26.1.
9. You no longer need a mixin refmap. Remove the `"refmap"` key from mixin configs and any `loom.mixin.defaultRefmapName` setting. Built jars contain no refmap: neither the refmod jar nor fapi's `fabric-item-api-v1` jar has one.

Migrating Yarn source to Mojang names had to happen on the old version, before bumping MC. On 1.21.10 or 1.21.11 with the remap plugin (Loom 1.13+):

```sh
./gradlew migrateMappings --mappings "net.minecraft:mappings:1.21.11" --overrideInputsIHaveABackup
./gradlew migrateClientMappings --mappings "net.minecraft:mappings:1.21.11"       # split client source set
./gradlew migrateClassTweakerMappings --mappings "net.minecraft:mappings:1.21.11" # AW/CT files
```

The alternative is the Ravel IntelliJ plugin, which also handles Kotlin. Neither tool renames Fabric API symbols; see `../porting-26x/README.md`. Mixin target strings always need a manual review afterwards. (src: fabric-docs `versions/1.21.10/develop/porting/mappings/loom.md`)

## Gotchas (quick list)

- Copy-pasting a 1.21 build script gives `Cannot use Mojang mappings in a non-obfuscated environment` or "Could not find method modImplementation()". Remove `mappings` and the `mod*` configurations.
- Calling `net.minecraft.client.*` from `src/main` fails to compile under split source sets, by design. Move the code into `src/client` and reach it via the `client` entrypoint.
- Forgetting `loom.mods { ... sourceSet client }` means client resources or mixins are not found in dev.
- `fabric.mod.json` placeholders like `${version}` only work if `processResources` expands them and declares them as `inputs`. Otherwise the configuration cache or up-to-date checks serve a stale file.
- An uppercase mod id is a load error.
- Depending on `"fabric": "*"` fails on 26.1+. Use `fabric-api`.
- A class tweaker with header `named` or `intermediary` fails with a namespace mismatch. Use `official`.
- `include` adds nested jars only to `jar`. If you build a shadow or fat jar, nest them yourself with `loom.nestJars(...)`.
- Datagen output goes to `src/main/generated` by default and is added to resources. Commit it or regenerate it in CI. Do not hand-edit it.
- 26.x snapshot MC versions in `depends` need `-` suffixed ranges, or the snapshot will not satisfy `~26.4`.
