<!-- dte:A2,A1 -->

# `loom {}` DSL reference (verified against loom-jar `LoomGradleExtensionAPI`)

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

```groovy
loom {
    accessWidenerPath = file("src/main/resources/example-mod.classtweaker") // class tweaker OR access widener
    fabricModJsonPath = file("src/main/resources/fabric.mod.json")         // for interface-injection processing
    log4jConfigs.from(file("log4j-dev.xml"))
    enableTransitiveAccessWideners = true          // apply transitive-* entries from dependencies (default true)
    enableModProvidedJavadoc = true
    runtimeOnlyLog4j = false                       // true = log4j only at runtime, forcing SLF4J in code
    runtimeOnlyLwjglGraphics = false               // Property<Boolean>, exists in 1.19.4
    splitModDependencies = true                    // with split source sets, split deps by env (UNVERIFIED default)
    uncompressNestedJars = true                    // UNVERIFIED semantics/default

    splitEnvironmentSourceSets()                   // creates `client` source set; MC split into common + clientOnly jars
    serverOnlyMinecraftJar() / clientOnlyMinecraftJar() / splitMinecraftJar()

    interfaceInjection {
        enableDependencyInterfaceInjection = true  // apply deps' inject-interface entries (FAPI relies on this)
        // isEnabled, interfaceInjectionSourceSets also exist
    }

    mods {
        "example-mod" { sourceSet sourceSets.main; sourceSet sourceSets.client }
        "example-mod-test" { sourceSet sourceSets.gametest }   // separate classpath group
        // sourceSet("main", ":core")  configuration configurations.shade  dependency(...)
    }

    decompilers {                                   // vineflower is the default; cfr, fernflower also built-in
        vineflower { memory = 4096; maxThreads = 8; options += [key: "value"] }
    }

    mixin {                                         // mostly irrelevant without remapping
        useLegacyMixinAp = false                    // default false since Loom 1.12
        // defaultRefmapName, refmapTargetNamespace, messages, showMessageTypes, add(sourceSet, refmapName)
    }

    runs { ... }                                    // see source-sets-and-runs.md#run-configurations
}
```

`loom.nestJars(jarTaskProvider, fileCollectionOrConfiguration)` nests jars into an arbitrary `Jar` task. Other members: `getNamedMinecraftJars()` (the MC jars on the classpath), `getMinecraftVersion()`, `addMinecraftJarProcessor(Class, args...)` (custom jar processors), `customMinecraftMetadata` and `versionsManifests {}` (custom or experimental version manifests), `disableDeprecatedPomGeneration(publication)`.

The docs' `remapArchives`, `setupRemappedVariants`, `remapJar {...}`, `modImplementation` and `mappings loom.officialMojangMappings()` examples (fabric-docs `loom/options.md`) apply to **remap Loom only**.

Gradle properties understood by Loom (`Constants$Properties`): `fabric.loom.disableObfuscation`, `fabric.loom.dontRemap`, `fabric.loom.disableRemappedVariants`, `fabric.loom.decompileCacheMaxFiles`, `fabric.loom.decompileCacheMaxAge`, `fabric.loom.enableMinecraftVerification`, `fabric.loom.renderdoc.enabled` (registers `runClientRenderDoc`), `fabric.loom.runtimeJavaCompatibilityVersion`, `fabric.loom.experimental.sandbox`.
