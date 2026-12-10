<!-- dte:A2,A1 -->

# `fabric.mod.json` (schemaVersion 1)

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

Keys accepted by the 0.20.1 parser (src: loader-jar `V1ModMetadataParser` string constants): `schemaVersion, id, version, provides, environment, entrypoints, jars, mixins, accessWidener, depends, recommends, suggests, conflicts, breaks, requires (legacy, ignored with a warning), name, description, authors, contributors, contact, license, icon, languageAdapters, custom`. Any other root key logs `Unsupported root entry`. There is **no** `classTweaker` key: the class tweaker file goes in `accessWidener`.

```jsonc
{
  "schemaVersion": 1,                    // must be 1; put it first
  "id": "example-mod",                   // regex [a-z][a-z0-9-_]{1,63}: lowercase only, 2-64 chars
  "version": "${version}",               // non-empty; ideally SemVer-ish, else plain-string comparison
  "provides": ["example_mod_legacy_id"], // aliases; other mods with these ids get rejected
  "environment": "*",                    // "*" | "client" | "server" (physical side)
  "entrypoints": {
    "main":   ["com.example.ExampleMod"],                        // ModInitializer
    "client": ["com.example.client.ExampleModClient"],           // ClientModInitializer (after main, physical client)
    "server": ["com.example.server.ExampleModServer"],           // DedicatedServerModInitializer (after main, dedicated only)
    "preLaunch": ["com.example.EarlyRiser"],                     // PreLaunchEntrypoint: before MC classes load; avoid
    "fabric-datagen": ["com.example.datagen.ExampleDataGen"],    // DataGeneratorEntrypoint
    "fabric-gametest": ["com.example.test.ExampleTests"],        // any class with @net.fabricmc.fabric.api.gametest.v1.GameTest methods
    "fabric-client-gametest": ["com.example.test.ClientTests"],  // FabricClientGameTest
    "modmenu": ["com.example.client.ModMenuIntegration"],        // third-party entrypoints work the same way
    "kotlinthing": [{ "adapter": "kotlin", "value": "com.example.Thing" }],  // object form
    "other": ["com.example.Foo::bar", "com.example.Foo::FIELD"]  // static method / static field references
  },
  "jars": [{ "file": "META-INF/jars/somelib-1.2.3.jar" }],      // filled by Loom `include`; don't hand-write
  "languageAdapters": { "kotlin": "net.fabricmc.language.kotlin.KotlinAdapter" },
  "mixins": [
    "example-mod.mixins.json",
    { "config": "example-mod.client.mixins.json", "environment": "client" }
  ],
  "accessWidener": "example-mod.classtweaker",                  // class tweaker or access widener, one file
  "depends":    { "fabricloader": ">=0.20.1", "minecraft": "~26.4", "java": ">=25", "fabric-api": "*" },
  "recommends": { "modmenu": "*" },        // missing -> warning
  "suggests":   { "emi": "*" },            // metadata only
  "breaks":     { "badmod": "<2.0" },      // present -> hard crash
  "conflicts":  { "quirkymod": "*" },      // present -> warning
  "name": "Example Mod",
  "description": "...",
  "authors": ["Me", { "name": "Tiny Potato", "contact": { "homepage": "https://..." } }],
  "contributors": [],
  "contact": { "homepage": "https://...", "sources": "https://...", "issues": "https://...", "email": "a@b.c", "irc": "irc://...", "discord": "https://..." },
  "license": "MIT",                        // string or array; SPDX ids recommended
  "icon": "assets/example-mod/icon.png",   // or { "16": "...", "128": "..." }; square PNG
  "custom": {
    "modmenu": { "badges": ["library"] },
    "fabric-api:module-lifecycle": "stable"
    // "loom:injected_interfaces": {...} is the legacy way; prefer inject-interface in a class tweaker
  }
}
```

Built-in dependency ids: `minecraft`, `java`, `fabricloader`, `mixinextras` (nested in Loader; also provides `com_github_llamalad7_mixinextras`). On mod ids: Loader rejects an uppercase character, a leading non-letter, or a single-character id (error strings in loader-jar `MetadataVerifier`). Docs that say "ASCII letters" are wrong about uppercase.

## Version ranges (fabric-docs `loader/fabric-mod-json.md`)

- A value is a string or an array of strings (OR). Inside one string, space-separated comparators are ANDed: `">=26.1 <26.2"`.
- Operators: `*`, `=` (or a bare version), `>`, `>=`, `<`, `<=`, `~X.Y` (same minor: `~26.1-rc.2` equals `>=26.1-rc.2 <26.2-`), `^X` (same major), and `X.Y.x` (or `.X`/`.*`) wildcards. `26.1.x` equals `~26.1-`.
- Shorter versions are padded with zeros (`26.1` == `26.1.0`). Anything after `+` is ignored, so `0.166.2+26.3` == `0.166.2+26.4` for comparison purposes. **Never use the FAPI version to pin an MC version.**
- Pre-releases: append `-` to include them, e.g. `>26.2- <26.2` matches only 26.2 snapshots. MC version normalisation: `26.1` becomes `26.1.0`, `26.1-snapshot-1` becomes `26.1-alpha.1`, and week snapshots `26w14a` become `26.1.1-alpha.26.14.a`. RCs and pres become `-rc.N` / `-beta.N`.
- Non-SemVer versions are compared as strings, and then `<`/`>` are not allowed.
- Recommended for a 26.4 mod: `"minecraft": "~26.4"`, or `">=26.4 <26.5-"` to exclude snapshots. This repo writes `"${minecraft_dependency}"` (default `~<minecraft_version>`; `~26.4-` while on a pre-release).
- The test tool is https://dexman545.github.io/outlet-database/floaderValidator.
- Users can override dependencies without editing jars via `config/fabric_loader_dependencies.json` (`{"version":1,"overrides":{...}}`; src: loader-jar `DependencyOverrides`). There is also the system property `-Dfabric.debug.replaceVersion=modid:1.0.0`.

**The `fabricloader` version you depend on also changes Mixin behaviour.** Loader maps your minimum `fabricloader` dependency to a Mixin compatibility level (loader-jar `FabricMixinVersions`):

| `fabricloader` minimum | Mixin compat |
|---|---|
| >=0.20.0 | 0.17.5 |
| >=0.19.4 | 0.17.4 |
| >=0.19.0 | 0.17.1 (needed for enum extension) |
| >=0.18.4 | 0.17.0 |
| >=0.17.3 | 0.16.5 |
| >=0.16.0 | 0.14.0 |
| older | 0.10.0 legacy |

The docs state that enum extension needs an explicit `"fabricloader": ">=0.19.0"`.
