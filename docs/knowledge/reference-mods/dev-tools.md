<!-- dte:A2,A1 -->

# Dev tools to use instead of writing our own

Part of [Reference mods](README.md): scope, sources and the other parts are there.

| Tool | Status (checked 2026-11-14) | Use it for |
|---|---|---|
| **Fabric template generator** fabricmc.net/develop/template | Live. Source `FabricMC/fabricmc.net` `scripts/src/lib/template/` (last commit 2026-11-07): `minecraftIsUnobfuscated()` is true for major >= 26 and then emits plugin `net.fabricmc.fabric-loom` + `implementation`. Pre-26 versions get `net.fabricmc.fabric-loom-remap` + `modImplementation`. | Starting a new mod skeleton |
| **Fabric CLI** `npx @fabricmc/cli` (npm `@fabricmc/cli` 0.1.500, 2026-11-07; MIT; Node >= 22) | `fabric init [dir] -n <name> -m <modid> -p <package> -v <mcversion> -y`; `fabric versions` | The same template, scriptable for an agent |
| **Stonecutter template** `stonecutter-versioning/stonecutter-template-fabric` | See `../publishing/multi-version.md#stonecutter-010-released-2026-11-08-on-the-plugin-portal-and-mavenkikugiedev` | Multiversion |
| **Minecraft Development** IntelliJ plugin (JetBrains id 8327, github.com/minecraft-dev/MinecraftDev `dev`, commit 2026-11-14) | `2026.3-1.9.1` (2026-11-10) for IDEA 263.*, also builds for 2026.1 and 2026.2 | Mixin target completion and validation, access widener support |
| **mcsrc.dev** | Up (HTTP 200, SPA titled "mcsrc") | Browse decompiled vanilla in a browser. Right-click copies mixin targets (`../mixins/README.md`). Locally we have `/tmp/claude-0/mcsrc` and `tools/mcsrc.py`. |
| **Linkie** (linkie.shedaniel.dev; `linkie/linkie-core` last commit 2024-02) | The site answers. Mostly irrelevant on 26.x because names are Mojang's and there is no Yarn. Still useful for mapping **old** Yarn/intermediary names when porting 1.21.x code (`../porting-26x/README.md` has a cheat sheet). | Porting from Yarn-era sources only |
| **Blockbench** (github.com/JannisX11/blockbench, tag `v5.2.2`, last commit 2026-10-18; web.blockbench.net up) | Current | Java block/item models, entity models (export a Java `LayerDefinition` for vanilla models, or GeckoLib `.geo.json` + `.animation.json` with the GeckoLib plugin). Don't hand-write model JSON for anything non-trivial. GeckoLib plugin version for 26.x: UNVERIFIED. |
| **Spyglass** (VS Code "Data-pack Helper Plus"; github.com/SpyglassMC/Spyglass tag `v2026.10.13+ddffc6`) | 26.3 supported (`../datapacks/README.md`) | Datapack linting and completion. Schemas in `SpyglassMC/vanilla-mcdoc`. |
| **misode generators** misode.github.io (repo last commit 2026-11-09) | 26.3 and 26.4 (`../datapacks/README.md`) | Generating worldgen, loot, predicate, recipe and enchantment JSON. Changelog and version diff browser. `misode/mcmeta` has per-version data branches (`<version>-summary`, `-registries`, `-diff`). |
| **beet** (tag `v0.121.2`, 2026-10-22) / **bolt** (tag `v0.49.2`, last commit 2025-12-08) | beet: `LATEST_MINECRAFT_VERSION = "26.3"` (`../datapacks/README.md`). bolt: no 2026 commits, so 26.3-specific syntax support is UNVERIFIED (bolt is mostly version-agnostic). | Building packs programmatically (Smithed, Bookshelf and GM4 all use beet) |
| **PackTest** | Adopted | Datapack tests |
| **PackSquash** (github.com/ComunidadAylas/PackSquash, tag `v0.4.1`, last commit 2026-10-19; AGPL-3.0, used as a tool so no license impact) | Source understands the 26.2-era `min_format`/`max_format` pack metadata (`packages/packsquash/src/pack_metadata/manifest.rs`). Explicit 26.3 (resource 97.1) support: UNVERIFIED. | Shrinking resource packs before release |
| **NBT tools** | See `../datapacks/README.md` (Misode's VS Code NBT Viewer; `nbtlib` for Python) | Reading `.nbt` structures and `level.dat` |
| **Modrinth CLIs** | `packwiz` (last commit 2026-10-14, no tags), `ferium` (tag `v4.7.1`, last commit 2026-05-16), `mrpack-install` (tag `v0.23.0`, last commit 2026-11-12) | Building or installing test modpacks and servers (`mrpack-install` installs a `.mrpack` into a server dir). Publishing goes through Minotaur or `mod-publish-plugin` (`../publishing/README.md`). |
| **Fabric meta** `meta.fabricmc.net/v2/versions/game` | Stable list starts `26.3, 26.2, 26.1.2` | Picking loader and game versions in scripts |
