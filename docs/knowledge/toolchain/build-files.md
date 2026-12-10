<!-- dte:A2,A1 -->

# Build files: Loom plugin IDs, canonical 26.x build files, dependency configurations

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

## Loom plugin IDs (src: loom-jar `META-INF/gradle-plugins/*.properties`, fabric-docs `loom/index.md`)

| Plugin id | Implementation class | Use |
|---|---|---|
| `net.fabricmc.fabric-loom` | `LoomNoRemapGradlePlugin` | **Unobfuscated MC (26.1+)**. No mappings, no remapping. |
| `net.fabricmc.fabric-loom-remap` | `LoomRemapGradlePlugin` | Obfuscated MC (1.21.11 and older). The old behaviour with `mappings`, `modImplementation` and `remapJar`. |
| `fabric-loom` | `LoomGradlePlugin` | Legacy id, kept for old obfuscated projects. Applying it after `net.fabricmc.fabric-loom` throws `net.fabricmc.fabric-loom must be applied before fabric-loom`. |
| `net.fabricmc.fabric-loom-companion` | `LoomCompanionGradlePlugin` | For non-Loom subprojects that are part of a mod's classpath group (`loom.mods { sourceSet("main", ":core") }`). |
| `net.fabricmc.fabric-loom-repositories` | `LoomRepositoryPlugin` | Repository-only helper. |

Loom is resolved from the Fabric maven, so `settings.gradle` needs:

```groovy
pluginManagement {
    repositories {
        maven { name = 'Fabric'; url = 'https://maven.fabricmc.net/' }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins { id 'org.gradle.toolchains.foojay-resolver-convention' version '1.0.0' } // optional: auto-download JDK 25
```

## Canonical 26.x build files (current: 26.4)

`gradle.properties` (repo root):

```properties
org.gradle.jvmargs=-Xmx3G
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true   # example-mod and fapi enable it; Loom 1.19 supports it
loom_version=1.19.7
minecraft_version=26.4
loader_version=0.20.1
fabric_api_version=0.169.3+26.4
```

`build.gradle` (single-project form; src: example-mod `build.gradle`, repo `gradle/fabric-mod.gradle`):

```groovy
plugins {
    id 'net.fabricmc.fabric-loom' version "${loom_version}"
    id 'maven-publish'
}

base { archivesName = project.mod_id }   // Gradle 9: archivesBaseName is gone
version = "${project.mod_version}+${project.minecraft_version}"
group = project.maven_group

repositories {
    // Loom auto-adds Fabric maven, Mojang libraries and Maven Central.
    maven { name = 'Modrinth'; url = 'https://api.modrinth.com/maven'; content { includeGroup 'maven.modrinth' } }
    maven { url = 'https://maven.terraformersmc.com/' }   // ModMenu, etc.
}

loom {
    splitEnvironmentSourceSets()
    mods {
        "${project.mod_id}" {
            sourceSet sourceSets.main
            sourceSet sourceSets.client
        }
    }
    // accessWidenerPath = file("src/main/resources/${project.mod_id}.classtweaker")
}

dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    implementation "net.fabricmc:fabric-loader:${project.loader_version}"
    implementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
}

processResources {
    def props = [version: project.version, minecraft_version: project.minecraft_version, loader_version: project.loader_version]
    inputs.properties props                       // config-cache safe: capture values, not `project`
    filesMatching('fabric.mod.json') { expand props }
}

java {
    toolchain { languageVersion = JavaLanguageVersion.of(25) }
    withSourcesJar()
}
tasks.withType(JavaCompile).configureEach { options.release = 25; options.encoding = 'UTF-8' }

jar {
    def name = project.mod_id                     // capture outside the closure (config cache)
    inputs.property 'mod_id', name
    from('LICENSE') { rename { "${it}_${name}" } }
}
```

This repo's layout: the root `build.gradle` declares the plugin `apply false`. `settings.gradle` auto-includes every `mods/<name>/` that has a `build.gradle`. Each mod applies `id 'net.fabricmc.fabric-loom'` plus `apply from: rootProject.file('gradle/fabric-mod.gradle')`, and sets `mod_id`, `mod_version` and `maven_group` in its own `gradle.properties`. A build log shows tasks `compileJava, compileClientJava, processIncludeJars, jar, sourcesJar, validateAccessWidener`.

### Gradle 9 notes

- The Gradle daemon itself must run on Java 25 for 26.x (26.1 blog: "Minecraft 26.1 requires Java 25 minimum for the Gradle JVM"). Set it in your IDE's Gradle JVM setting or with `org.gradle.java.home`.
- APIs removed or deprecated in Gradle 9 that old Fabric templates used: `archivesBaseName` (use `base.archivesName`), and project-level `sourceCompatibility` (use the `java {}` extension or toolchains). `project` must not be used inside task actions when configuration cache is on. That is why the templates capture `def name = project.mod_id` and declare `inputs.property(...)`.
- Upgrade with `./gradlew wrapper --gradle-version latest`.
- Configuration cache: Loom 1.19 is compatible, and both fapi (`org.gradle.configuration-cache=true`) and example-mod enable it. If a third-party plugin breaks, add `--no-configuration-cache` for that invocation.

## Dependency configurations (no-remap Loom)

Configuration constants come from loom-jar `Constants$Configurations`.

| Configuration | Meaning |
|---|---|
| `minecraft` | `"com.mojang:minecraft:26.4"`. Required. |
| `implementation` / `api` / `compileOnly` / `runtimeOnly` | Plain Gradle. Use these for mods too; nothing is remapped. |
| `localRuntime` | Like `runtimeOnly`, but not exposed to dependents or published. Use it for dev-only mods (ModMenu and the like). |
| `include` | Jar-in-jar. Non-transitive. In no-remap Loom the nested jars are added to `jar` (task `processIncludeJars`), not to `remapJar`. A plain library jar (one without `fabric.mod.json`) is auto-wrapped in a generated mod jar whose id derives from the coordinates. Other jar tasks (`shadowJar`) do not get included jars. |
| `productionRuntimeMods` | Mods put on the classpath of `ClientProductionRunTask` / `ServerProductionRunTask`. |
| `annotationProcessor` | Plain Gradle. |
| `mappings`, `mod*` | Remap plugin only. They throw on the no-remap plugin. |

Common patterns:

```groovy
dependencies {
    // A single Fabric API module instead of the whole aggregate:
    implementation fabricApi.module("fabric-networking-api-v1", project.fabric_api_version)

    // Mod from Modrinth maven: maven.modrinth:<slug-or-project-id>:<version-number-or-version-id>
    localRuntime "maven.modrinth:modmenu:<version>"
    compileOnly  "maven.modrinth:sodium:<version>"

    // Library shaded as jar-in-jar AND on the compile classpath:
    include(implementation("com.example:somelib:1.2.3"))

    // Depend on another Loom subproject (no namedElements needed on no-remap Loom):
    implementation project(":core")
    clientImplementation project(":core").sourceSets.client.output   // with split sources
}
```

- `fabricApi.module(name, fapiVersion)` returns the module dependency, and `fabricApi.moduleVersion(name, fapiVersion)` returns just its version string (src: loom-jar `FabricApiExtension`).
- Fabric API itself ships as one aggregate `fabric-api` artifact (POM lists 47 modules, including `fabric-api-deprecated`) plus `fabric-api-bom` and `fabric-api-catalog` (src: fapi dirs).
