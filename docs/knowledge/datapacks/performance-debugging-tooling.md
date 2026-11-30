<!-- dte:A2,A1 -->

# Performance, debugging, tooling

Part of [Data packs](README.md): scope, sources and the other parts are there.

## Performance practices

- Keep `#minecraft:tick` tiny. Gate per-player work with `execute as @a[...]` filters, and spread work across ticks with `schedule` or a modulo counter.
- Selectors: put the cheap, indexable filters first. `type=` and `tag=` are cheap. `distance=`/`dx` limit the search box. `nbt=` and `predicate=` are expensive, so use them last or replace them with tags/scores. Prefer `@n`/`@p` over `@e[limit=1,sort=nearest]`. Never `@e` with only `nbt=`.
- Avoid `data get entity @s` on players every tick, because serialising player NBT is costly. Prefer scoreboard criteria, predicates, `execute if items`, and attributes.
- Command storage beats marker entities for state. Use marker entities (`minecraft:marker`, never ticked or sent to clients) only when you need a position.
- Macros: each invocation with new arguments re-parses the macro lines, and only 8 argument sets are cached per function. Do not run macros every tick with varying values. Use `execute store` / scoreboard maths instead.
- `execute if function` and `return` exit early. They are cheaper than layered `execute if` chains that re-evaluate selectors.
- Prefer predicate files and IDs (cached registry objects) over large inline SNBT predicates in hot commands. Inline values are parsed once at function load, but large ones bloat the code.
- Worldgen: feature `count` is limited to 0..4096 (26.1). Feature placement must stay within neighbouring chunks.

## Debugging

- `/reload` output plus `logs/latest.log`. Search for `Failed to load function`, `Couldn't parse element`, `Failed to parse`, `Unknown registry key`, `Errors in registry`. Registry parse errors abort world load with a "Datapack validation failed" screen or, on a dedicated server, `Failed to load datapacks, can't proceed with server load`. In 26.3 this is true for the **reloadable** registries too (loot_table, predicate, item_modifier, recipe, advancement, context providers, slot_source), because they load through `RegistryDataLoader`; only functions still fail one by one. The log block reads `Registry loading errors:` / `> Errors in registry minecraft:<registry>:` / `>> Errors in element <ns:id>:` followed by a `Caused by:` line with the codec message, plus a follow-up `Unbound values in registry` for the same ID (verified on the server). `--safeMode` on the server starts with vanilla packs only.
- `/datapack list [available|enabled]` and `/datapack enable|disable "file/<name>"`. Pack IDs are `file/<folder or zip name>`. A pack that fails pack.mcmeta validation does not appear in the list (check the log).
- `/debug function <fn>` writes a per-command trace with results to `debug/debug-trace-*.txt`. `/debug start` … `/debug stop` profiles ticks. `/perf start|stop` (dedicated) writes zips to `debug/profiling` (`MetricsPersister.PROFILING_RESULTS_DIR`). `/jfr start|stop` writes a JFR recording.
- `/tick freeze` + `/tick step 1` to step logic. `/tick rate 100` / `/tick sprint 1d` to fast-forward.
- `/compute` to test number providers. `execute if predicate <inline>` to test predicates. `loot spawn ~ ~ ~ loot <table>` and `loot give @s loot <inline table>` to test loot.
- `data get storage mypack:s` / `data get entity @s` to inspect NBT. The F3 debug screen in 26.1 has separate entries for block/fluid/entity tags (`looking_at_block_tags`, etc.).
- Datagen reports: `java -DbundlerMainClass=net.minecraft.data.Main -jar server.jar --reports --server` writes `generated/reports/` (commands tree JSON, registries, item components, blocks). This is the best authoritative command-tree reference. Note that 26.3 removed the `definition` field from `blocks.json`.

## Tooling (status checked 2026-11-14)

| Tool | Status for 26.3 | Notes |
|---|---|---|
| **Spyglass** (VS Code "Data-pack Helper Plus", id `SPGoding.datapack-language-server`) | v4.14.0 published 2026-10-13 on the VS Code marketplace and Open VSX. `@spyglassmc/java-edition` 0.3.70 on npm (2026-10-13). Schemas come from `SpyglassMC/vanilla-mcdoc`, which has `#[since="26.3"]` definitions for `slot_source`, `block_transformer`, `context_int/float` providers, `material_rule`, `sulfur_cube_archetype`, `trade_set`, `world_clock` | Pick the version via `spyglass.json`/`pack.mcmeta`. Version data comes from `misode/mcmeta` (already lists 26.4 snapshots) |
| **misode.github.io generators** | Supports 26.3 and 26.4 (`src/config.json` versions list). Generators exist for every 26.x registry: `worldgen/feature` and `worldgen/carver` (26.3+, the old `configured_*` ones are capped at 26.2), `worldgen/material_rule`/`material_condition`, `slot_source`, `context_*_provider`, `block_transformer`, `villager_trade`, `trade_set`, `world_clock`, `sulfur_cube_archetype`, sound variants | **No** `worldgen/block_state_provider` generator yet. Misode's changelog (`misode.github.io/changelog`) and `mcmeta` diffs (`github.com/misode/mcmeta/tree/<version>-diff`) are the fastest way to see per-snapshot JSON changes |
| **beet / bolt / mecha** (Python ≥3.14) | beet 0.121.2 (2026-10-22): `LATEST_MINECRAFT_VERSION = "26.3"`, has resource classes for `ContextIntProvider`, `ContextFloatProvider`, `SlotSource`, `BlockTranformer` [sic], `VillagerTrade`, `TradeSet`, `WorldClock`, `WorldgenFeature`, `WorldgenCarver`, `WorldgenMaterialRule/Condition` (old `configured_*` kept for older targets). mecha 0.107.0 (2026-10-21) ships command trees up to `26_3.json`. bolt 0.53.0 (2026-10-21) | `pip install beet bolt mecha`. Configure `minecraft: "26.3"` in `beet.json`. beet writes `min_format`/`max_format` from its `pack_format_registry.json` |
| **NBT editors** | Misode's VS Code "NBT Viewer" (`Misodee.vscode-nbt`, last release 0.6.7 in 2022) still opens .nbt/.mca/.snbt generically. NBTExplorer is unmaintained. `nbtlib` 2.0.4 (Python). `amulet-core` 1.9.52 | All are format-agnostic for NBT, but none of them know 26.x semantics. 26.1 moved world data (`dimensions/minecraft/<dim>/region`, `data/minecraft/*.dat`), and structure palettes use `id`/`properties`. Region tools such as MCA Selector or Amulet need 26.1+ support for the new folder layout: UNVERIFIED |
| **Datapack linting in CI** | Run the server's GameTest main (`testing.md#game-tests-from-a-data-pack`), or start a dedicated server and scan `latest.log` | No official linter. Spyglass CLI: UNVERIFIED |
