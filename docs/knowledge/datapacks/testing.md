<!-- dte:A2,A1 -->

# Testing data packs

Part of [Data packs](README.md): scope, sources and the other parts are there.

## Game tests from a data pack

Source: `src: net/minecraft/gametest/framework/{GameTestInstance,TestData,TestEnvironmentDefinition,TestCommand,GameTestMainUtil}.java`.
- `test_environment/<id>.json` types:
  - `all_of{definitions:[...]}`
  - `clock_time{clock, time}` (26.1, replaced `time_of_day`)
  - `difficulty{difficulty}` (26.2)
  - `function{setup?, teardown?}` (function IDs)
  - `game_rules{rules:{...}}`
  - `timeline_attributes{timelines:[...]}`
  - `weather{weather: clear|rain|thunder}`
- `test_instance/<id>.json` types: `block_based` and `function`. `function` references the `test_function` registry, which only Java code fills, so **datapack-only tests use `block_based`**. Shared fields (`TestData`):
```json
{
  "type": "minecraft:block_based",
  "environment": "minecraft:default",
  "structure": "mypack:my_test",
  "max_ticks": 100,
  "setup_ticks": 0,
  "required": true,
  "rotation": "none",
  "manual_only": false,
  "max_attempts": 1,
  "required_successes": 1,
  "sky_access": false,
  "padding": 0,
  "dimension": "minecraft:overworld"
}
```
- Block-based tests: the structure (`data/<ns>/structure/my_test.nbt`) contains `minecraft:test_block` blocks in modes `start`, `log`, `fail`, `accept`. A redstone pulse into `accept` passes and into `fail` fails. Build structures in-game with `test create <id> [w h d]`, then `test export*`.
- `/test` subcommands: `run <selector> [<numberOfTimes> [<untilFailed> [<rotationSteps> [<testsPerRow>]]]]`, `runmultiple <selector> [<amount>]`, `runthese`, `runclosest`, `runthat`, `runfailed [...]`, `verify <selector>`, `locate <selector>`, `resetclosest|resetthese|resetthat`, `clearthat|clearthese`, `clearall [<radius>]`, `stop`, `pos [<var>]`, `create <id> [<w> [<h> <d>]]`, `export <test>`, `exportclosest|exportthese|exportthat`. Selectors are namespaced ID wildcards (`mypack:*`).
- Headless CI run (wiki "GameTest" page plus `GameTestMainUtil` options):
  ```bash
  java -DbundlerMainClass=net.minecraft.gametest.Main -jar server.jar \
       --universe gametestserver --packs ./packs --tests 'mypack:*' --report results.xml [--verify true] [--repeatCount N]
  ```
  `--packs` copies every zip or folder with a pack.mcmeta into `<universe>/gametestworld/datapacks`. The universe dir is **deleted and recreated** on each run. The exit status reflects required-test failures (UNVERIFIED exact exit codes).

### PackTest (third-party, `misode/packtest` README, read 2026-11-14)

Not vanilla: a Fabric mod that turns `data/<ns>/test/*.mcfunction` into game tests. Running it needs the mod jar (here `tools/packtest.py`, owner approval required).
- Directives are comments at the top: `# @environment <id>`, `# @dimension <id>`, `# @template <structure>` (default `minecraft:empty`), `# @timeout <ticks>` (default 100), `# @setup_ticks`, `# @optional`, `# @skyaccess`, `# @rotation`, `# @manual`, `# @max_attempts`, `# @required_successes`, `# @padding`, and `# @dummy [<pos>]` (spawns a fake player and makes it `@s`; needed for anything that targets a player).
- Commands: `assert [not] <condition>`, `await [not] <condition>`, `await delay <time>`, `fail <text>`, `succeed`, `log <text>`, and `dummy <name> spawn|respawn|leave|jump|sneak|sprint|drop|swap|selectslot|use item|use block <pos>|use entity <e>|attack <e>|mine <pos>`.
- Conditions: `block <pos> <block>`, `data ...`, `entity <selector>`, `predicate <id>`, `score ...` (same syntax as `execute if`), `chat <regex> [<receivers>]`. There is no `items` condition: write `execute store result score #n obj if items entity @s container.* <predicate>` and then `assert score #n obj matches 1..`.
- Examples: `datapacks/refpack/data/refpack/test/*.mcfunction`.

## Testing a data pack on a headless dedicated server

```bash
mkdir -p /srv/mc && cd /srv/mc
# server.jar for 26.3: from https://piston-meta.mojang.com/mc/game/version_manifest_v2.json -> versions[id=26.3].url -> downloads.server.url
java -Xmx4G -jar server.jar --nogui --initSettings   # writes server.properties + eula.txt, then exits
sed -i 's/eula=false/eula=true/' eula.txt
cat >> server.properties <<'EOF'
online-mode=false
white-list=false
level-type=minecraft:flat
generate-structures=false
level-name=world
initial-enabled-packs=vanilla,file/mypack
enable-rcon=true
rcon.password=dev
rcon.port=25575
function-permission-level=2
spawn-protection=0
EOF
mkdir -p world/datapacks && cp -r ~/mypack world/datapacks/mypack
java -Xmx4G -jar server.jar --nogui
```
- Main options (`src: net/minecraft/server/Main.java`): `--nogui --initSettings --demo --bonusChest --forceUpgrade --eraseCache --recreateRegionFiles --safeMode --universe <dir> --world <name> --port <n> --serverId --jfrProfile --pidFile`.
- `level-type` is a world preset ID, lowercased: `minecraft:normal` (default), `minecraft:flat`, `minecraft:large_biomes`, `minecraft:amplified`, `minecraft:single_biome_surface`, `minecraft:debug_all_block_states`, or your own `worldgen/world_preset`. `generator-settings` takes JSON for flat/single-biome.
- **26.3 defaults `white-list=true`**, so set it false or whitelist your test account. With `online-mode=false`, offline clients can join.
- `initial-enabled-packs`/`initial-disabled-packs` only apply when the world is **first created**. Afterwards use `/datapack enable`. Packs dropped into `world/datapacks/` are auto-enabled at world creation and listed as available later.
- Drive the server non-interactively through stdin (a fifo or `tmux send-keys`), RCON (`mcrcon -p dev "reload"`), or the Minecraft Server Management Protocol (`management-server-enabled=true`, JSON-RPC over WebSocket, v3.1.0 in 26.3). Note that 26.3 removed some log lines that server wrappers used to grep, and the changelog points to the management protocol instead.
- **No players means no loaded chunks.** At startup nothing is loaded around spawn for an empty server, so `setblock`/`summon` at spawn fail or do nothing. `forceload add` loads its chunk over the following ticks: run it in a `#minecraft:load` function so blocks are usable by the time console commands arrive. Entities in a freshly forceloaded chunk become visible to selectors only a few ticks (about a second) later: `summon` still prints `Summoned new Pig`, but `@e` then finds nothing (`No entity was found`) and the entity is gone (verified on the server with refpack and `tools/packload.py`).
- Iterate: edit the files, run `reload`, and check `logs/latest.log`. Restart for worldgen or other static-registry changes, and for new dimensions use a fresh world (`rm -rf world/dimensions world/level.dat`, or a new `level-name`).
- For loot/predicate/function work, `level-type=minecraft:flat` with `generate-structures=false` starts fastest. For worldgen packs use a new world each time, and consider `/locate`, `/place feature`, `/place structure` and `/fillbiome`.
