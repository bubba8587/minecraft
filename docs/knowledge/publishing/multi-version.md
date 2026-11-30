<!-- dte:A2,A1 -->

# Multi-version support

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## The 1.21.x / 26.x split

- **Up to 1.21.11:** obfuscated Minecraft.
  - Plugin `net.fabricmc.fabric-loom-remap` (or legacy `fabric-loom`).
  - Needs `mappings loom.officialMojangMappings()` or Yarn.
  - Dependencies use `modImplementation`. Output is `remapJar` to intermediary.
  - Java 21. Class tweaker header `classTweaker v2 named`.
  - Mojang names changed at 1.21.11: `ResourceLocation` became `Identifier`.
- **26.1 and later:** unobfuscated.
  - Plugin `net.fabricmc.fabric-loom`. No mappings line.
  - Dependencies use plain `implementation`. Output is `jar`.
  - Java 25. Class tweaker header `classTweaker v2 official`.
- Loom 1.19 registers both plugin ids: `net.fabricmc.fabric-loom` (`LoomNoRemapGradlePlugin`) and `net.fabricmc.fabric-loom-remap` (`LoomRemapGradlePlugin`), plus `net.fabricmc.fabric-loom-companion`. (src: fabric-loom `dev/1.19` `build.gradle`)

## Stonecutter 0.10 (released 2026-11-08 on the plugin portal and maven.kikugie.dev)

How it works:
- One `src/` tree is shared by a Gradle subproject per Minecraft version (under `versions/<mc>/`, with build dirs only).
- Version-specific code lives in comment conditionals.
- "Set active project to X" rewrites the files in `src/` so the IDE sees the code for that version. Commit with the `vcsVersion` active.
- Each version builds independently: `./gradlew :26.3:build`. An unqualified `./gradlew buildAndCollect` runs in every version project.

Official template: `stonecutter-versioning/stonecutter-template-fabric`, last commit 2026-11-08. It targets `1.21.1, 1.21.11, 26.2, 26.3`, uses Gradle wrapper 9.9.0, and `loomx.loom_version = "1.19-SNAPSHOT"`.

`settings.gradle.kts`:
```kotlin
pluginManagement { repositories {
    mavenCentral(); gradlePluginPortal(); maven("https://maven.fabricmc.net/")
    maven("https://maven.kikugie.dev/releases"); maven("https://maven.kikugie.dev/snapshots")
} }
plugins {
    id("dev.kikugie.stonecutter") version "0.10"
    id("dev.kikugie.loom-back-compat") version "0.4.3"   // picks fabric-loom-remap (<26.1) or fabric-loom (>=26.1)
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
stonecutter { create(rootProject) { versions("1.21.1", "1.21.11", "26.2", "26.3"); vcsVersion = "26.3" } }
```

`stonecutter.gradle.kts` (the controller):
```kotlin
plugins { id("dev.kikugie.stonecutter") }
stonecutter active "26.3"
stonecutter parameters {
    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    constants["release"] = properties["mod.id"] != "template"
    replacements {
        string(current.parsed >= "1.21.11") { replace("ResourceLocation", "Identifier") }
        string(current.parsed >= "26.1") { replace("classTweaker v2 named", "classTweaker v2 official") }
    }
}
```

`build.gradle.kts` essentials:
- `id("dev.kikugie.loom-back-compat")`
- `minecraft("com.mojang:minecraft:${sc.current.version}")`
- `loomx.applyMojangMappings()`: a no-op on 26.x.
- Keep using `modImplementation(...)` everywhere; loom-back-compat converts it to `implementation` on 26.1+.
- `loomx.modJar` gives the right jar task for each version.
- `version = "${sc.properties["mod.version"]}+${sc.current.version}"`
- Java selection: `sc.current.parsed >= "26.1"` → 25, `>= "1.20.5"` → 21.
- `accessWidenerPath = sc.process(rootProject.file("src/main/resources/template.ct"), "build/processed.ct")`

Per-version properties go in `stonecutter.properties.toml`, in `["26.3"]` tables with keys such as `deps.fabric_api`, `mod.mc_compat = "~26.3"` and `mod.mc_releases = ["26.3"]` (for Modrinth `minecraftVersions`).

Source syntax:
```java
//? if <1.21 {
/*return new Identifier(namespace, path);
*///?} else
return Identifier.fromNamespaceAndPath(namespace, path);

public static final String VERSION = /*$ mod_version*/ "0.1.0";
//? if !release
LOGGER.info("dev build");
```

Adopting Stonecutter here would mean restructuring `mods/<id>/` into a Stonecutter tree per mod. That is only worth it if the owner wants 1.21.x support; 26.x-only mods don't need it. Stonecutter's docs site blocks scrapers, so the details above come from the template repo. Other DSL features (`targets`, `dependencies`, `chiseled*`) are UNVERIFIED for 0.10.

## Multiloader (pointer only)

- NeoForge: ModDevGradle `net.neoforged.moddev` **2.0.148** (plugin portal).
- Common multiloader layouts: `common` + `fabric` + `neoforge` subprojects (e.g. jaredlll08 "MultiLoader-Template"), or Architectury Loom plus the Architectury API.
- Architectury Loom's maven metadata shows `1.17-SNAPSHOT` as latest. Its support for unobfuscated 26.x is UNVERIFIED.
- Modrinth: one project with separate versions per loader (`["fabric"]`, `["neoforge"]`). Minotaur auto-detects `net.neoforged.moddev` as `neoforge`.
