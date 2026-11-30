<!-- dte:A2,A1 -->

# Datapack side

Part of [Reference mods](README.md): scope, sources and the other parts are there.

## Well-made open-source datapacks on 26.3

| Pack | License | 26.3 status (Modrinth datapack file) | Source | Read for |
|---|---|---|---|---|
| **Gamemode 4** (`gm4-*` modules) | GPL-3.0 (read only) | `gm4/plugins/manifest.py`: `SUPPORTED_GAME_VERSIONS = ["26.3"]`; e.g. `gm4-guidebook` 3.4.1 (2026-10-18) | github.com/Gamemode4Dev/GM4_Datapacks `master` (2026-10-18) | ~100 modules built with beet (`beet-release.yaml`, per-module `beet.yaml`). `base/data/load/` vendors **Lantern Load**. Modules ship **PackTest tests** at `data/<module>/test/*.mcfunction` (e.g. `gm4_bat_grenades/data/gm4_bat_grenades/test/boom.mcfunction`). Shared libs: `lib_machines`, `lib_lore`, `lib_trees`, `lib_player_death`, `lib_forceload`. Custom items: `gm4_boots_of_ostara/` |
| **Enchantments Encore** (`enchantments-encore`) | GPL-3.0-or-later (read only) | datapack `6.1` (2026-11-03); `pack.mcmeta` `min_format`/`max_format` `121.0` | github.com/Explorers-Eden/Enchantments-Encore `main` | 150 files in `data/enchantencore/enchantment/` (data-driven enchantments), 270 functions, `item_modifier/`, `predicate/`, and the 26.x **`villager_trade/`** registry (vanilla has `data/minecraft/villager_trade` and `trade_set`) |
| **Sleep** (`sleep`) | MIT | datapack `v4.4.0.0` (2026-09-28); `pack.mcmeta` `"min_format": [121, 0]`, `"max_format": [999, 0]` | codeberg.org/jodeks-datapacks/sleep `main` | A small, clean function pack: `data/minecraft/tags/function/{load,tick}.json`, `data/sleep/function/app/`, `config/`, `uninstall.mcfunction`, Forgejo release workflow |
| **Armor Stand Arms** (`armor-stand-arms`) | MIT | `v2.7.1` (2026-10-14) | codeberg.org/jodeks-datapacks/armor-stand-arms | An interaction triggered by an advancement (`data/armor_stand_arms/advancement/right_click.json`), same layout as Sleep |
| **Tectonic** datapack (`tectonic`) | MIT | `3.0.29-datapack` (2026-09-22) | github.com/Apollounknowndev/tectonic `stonecutter` | Density functions and noise settings as pure JSON (the mod adds config on top) |
| **Bookshelf** example packs | MPL-2.0 | see `datapacks.md#datapack-libraries-and-conventions` | github.com/mcbookshelf/bookshelf `examples/` | How to consume the library |
| Terralith / Incendium / Nullscape | Stardust Labs License (read only) | `2.6.5+26.3`, `5.5.4+26.3`, `2.0.1+26.3` | GitHub repos are stale (Terralith default branch `1.20`, 2024-05) | Unpack the Modrinth zip to study 26.3 worldgen JSON. Don't copy. |
| Hopo Better Mineshaft / Underwater Ruins | LGPL-3.0-or-later | `1.3.8-datapack` (2026-09-29) | Modrinth has no source URL (UNVERIFIED repo) | Structure and jigsaw replacement packs |

## Datapack libraries and conventions

| Library | License | 26.3 status | Notes |
|---|---|---|---|
| **Lantern Load** (github.com/LanternMC/load, `master`, last commit 2025-12-14) | ISC-style permissive ("Permission to use, copy, modify, and/or distribute ... is hereby granted") | Works on 26.3: it is only tags plus one function, using the 1.21+ singular folders (README: "for Minecraft 1.21 or higher") | The load-order convention. `data/minecraft/tags/function/load.json` → `#load:_private/load` → `#load:_private/init` (resets the `load.status` scoreboard), then `#load:pre_load`, `#load:load`, `#load:post_load` (each `"required": false`). Packs add their init to `#load:load` and set `scoreboard players set <pack> load.status <version>` so dependents can check it. Vendor it by copying the `data/load/` tree (GM4 does this in `base/`). |
| **Smithed Libraries** (github.com/Smithed-MC/Libraries, `main`, tag `v0.19.0`, last commit 2026-11-08) | MIT | `beet.yaml`: `minecraft: "26.3"`. CHANGELOG v0.16.6 (2026-10-02): "Update loot, predicate and advancement JSON to the 26.3 formats" | Packs under `src/smithed_libraries/packs/`: `crafter` (custom crafting table with its own recipe format), `custom-block`, `actionbar` and `title` (priority queues so packs don't overwrite each other), `interaction`, `prevent-aggression`. Built with beet. Not on Modrinth: distributed through smithed.net (download path UNVERIFIED). Smithed "Weld" (pack merger) repo not found under `Smithed-MC/Weld`: UNVERIFIED. |
| **Bookshelf** (github.com/mcbookshelf/bookshelf, `master`, tag `v4.2.1`) | MPL-2.0 | Modrinth `bookshelf-suite` 4.2.1 (2026-09-19) lists only `26.3`. Individual modules are on Modrinth as `bookshelf-<module>` (`bookshelf-raycast`, `bookshelf-block`, `bookshelf-math`, `bookshelf-view`, ...) | Modules (`modules/bs.*`): animation, bitwise, block, collection, color, dump, environment, fsm, generation, health, hitbox, id, interaction, link, log, math, move, position, random, raycast, schedule, sidebar, spline, string, time, tree, vector, view, xp. Its beet plugins (`modules/config.json` pipeline: `include_deps`, `gen_load`, ...) also wire up load. Has a `.spyglassrc.json`. |
| **GM4 shared libs** (`lib_*` in GM4_Datapacks) | GPL-3.0 | 26.3 (see `datapacks.md#well-made-open-source-datapacks-on-263`) | Can be consumed as packs. Copying code means GPL. |
| **PackTest** (`packtest`, misode) | MIT | `2.8.0` for 26.3 (2026-10-17) | Already adopted (`tools/packtest.py`). GM4 is the largest real user of `data/<ns>/test/*.mcfunction`. |
