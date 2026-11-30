<!-- dte:A3 -->
# Test world: how it's built

Part of the [test world spec](README.md).

**Run:** `python tools/build-testworld.py`.
- It builds all seven mods with Gradle first (`MODS`: Reworked Mobs, Extra Recipes, Infused Gems, Reworked Beacons, Totems & Artifacts, Reworked Mining, World Tweaks), and loads Stormie's Spiders (required by Reworked Mobs) from the Gradle cache.
- Options: `--no-build` uses the current jars; `--verify-only` re-checks the pristine world; `--keep` keeps `build/testworld-server/` and `build/testworld-verify/` with a `console.log` of every reply; `--verbose` prints every command.
- About 30 s on the owner's PC with Gradle up to date (server start 7 s, build 13 s, verify ~8 s). The first run also downloads the Fabric launcher, Fabric API and the game libraries.

**Steps:**
1. A real headless Fabric server (Fabric's server launcher, Fabric API and the repo's built mods) creates a fresh superflat world.
2. The tool runs the builder datapack's functions, which place every station with commands. Anything that fails is reported and fails the build.
3. The world is saved, copied, and `level.dat` is adjusted so it opens in singleplayer as intended.
4. A second server checks the result (Verify, below).

**Server:**
- Reuses `tools/packtest.py`'s download helpers and cache (`build/packtest/cache`, SHA-512 checked).
- `server.properties`: `level-type=minecraft:flat`, `generator-settings={"layers":[bedrock 1, dirt 2, grass_block 1],"biome":"minecraft:plains","lakes":false,"features":false}` (the 26.3 `FlatLevelGeneratorSettings` JSON; the ground's top is y=-61, so stations stand on y=-60), `generate-structures=false`, `gamemode=creative`, `difficulty=normal` (peaceful would delete woken undead).

**Builder datapack:** `testworlds/builder/` (namespace `bubba_testworld`, format 121; `tools/pack.py check` covers `testworlds/` packs).
- `build.mcfunction` calls one function per station: `setup`, `hub`, `crafting`, `tower`, `arena`, `loot`, `graveyard`, `gems`, `grounds`, `cairn` (the preview), `creepers`, `showcase`, `cairns`. `cairns` is last: it runs `tick freeze` before summoning the yard's endermen, so they are saved where they were placed (the frozen state isn't saved with the world). Unattended, with no player near for the hole sweep, a caretaker picks up a repair-corner block within seconds, finds nowhere for it and leaves ("Leaving with a block", `specs/endermen/spawning.md`).
- `grounds` calls one `grounds_*` function per testing-grounds area, including `grounds_beacons` (beacon yard, poison trap, bell lane, light rings) and `grounds_paired` (paired beacons room and spawn test boxes).
- **The `grounds*.mcfunction` files are generated** by `tools/testworld-grounds.py` (owner: a regenerate from an old scratch copy once undid a rename). Edit the script, not the generated files, then run `python tools/testworld-grounds.py` and `python tools/build-testworld.py`.
  - Effect names on signs come from Infused Gems' `en_us.json` (falling back to vanilla's lang in `build/mcsrc/`), and the level label ("Base Power") from the gem tooltip's `tooltip.base_power` row, so a rename in a mod reaches the signs on the next generate.
  - Sign-only wording ("perfect set", the Base Power V twin lines) is in named constants at the top of the script.
  - Every sign line is checked against the 15/13 character limits.
- The pack is installed so the server parses every function at load: a bad line is a load ERROR, which fails the build.
- The tool then sends each command through the console itself, following `function` lines (so no macros), and checks every reply. Unknown commands, bad arguments, `Test failed`, `Could not set the block`, "No blocks were filled" and similar fail the build, as does any ERROR in the log.
- A `forceload add x1 z1 x2 z2` line makes the tool wait until those chunks are loaded (and 3 s more for entities).
- At the end it disables the pack, removes the forceloads, and saves.

**Area:** forceloaded x -48..47, z -48..95 (54 chunks, about 4.6 MB on disk). Only those chunks and their generation border are saved. The paired beacons room sits high in the same chunks. The creeper grove, the cairns yard and the Showcase have their own forceloads ([layout](layout.md)).

**Copy and level.dat:**
- `level.dat`, `data/` and `dimensions/` are copied (not `session.lock`, `level.dat_old`, `players/`, `datapacks/`).
- `level.dat` is edited with `tools/nbt.py`: `Data.LevelName` "Bubba Test World", `GameType` 1, `allowCommands` 1, `file/builder` dropped from `DataPacks`. (`python tools/nbt.py <file> [path]` also looks inside any NBT file.)
- 26.3 keeps game rules, weather and clocks in `data/minecraft/*.dat`, so the build commands set them, not level.dat.

**Verify:** a second server on a copy of the pristine world (no builder pack) runs `verify.mcfunction`, plus an automatic `execute if block <pos> <state>` for every `setblock` and display command in the build (the run prints the total, about 950). `verify.mcfunction` checks:
- game rules (via `execute store`), time 18000, clear weather;
- no woken undead; gear on sleepers; items in displays and chests;
- synthetic vs natural ore states; item frames; the glider in the tower chest;
- the beacon yard pyramids and gem chest; the trap beacon's Poison gem and pig; both paired beacons (upright and `upside_down=true`) and the clear line between them; the totem chest; the spawn boxes; the wardrobe totem sign and the Spawns on sign;
- that placing the lit ring's torches woke nobody;
- that a `cairn here` site is still known after a reload;
- the cairns yard's endermen (caretakers and builders) where the world saved them: verify runs `tick freeze` before it loads the yard, for the same reason as the build;
- every boss's summon command (health and held weapon).

**World rules (26.3 names):**
- `spawn_mobs`, `spawn_phantoms`, `spawn_patrols`, `spawn_wandering_traders`, `advance_time`, `advance_weather`: all false.
- `respawn_radius 0`; `keep_inventory true` (dying in the arena loses nothing); `command_block_output false` (the testing grounds' command block clocks would otherwise post to chat every tick).
- `time set midnight`; `weather clear`; `setworldspawn 0 -60 7 180 0` (facing north at the sign row).
- Invisible `minecraft:light[level=15]` every 6 blocks, 4 above the floor, over each station.

**Techniques that matter:**
- **Sleepers:** `setblock ... bubbas_reworked_mobs:<variant>_sleeper[facing=..,pose=..]{Items:[{Slot:<n>b,id:..,count:1}]}`. Slots: 0 main hand, 1 off hand, 2 head, 3 chest, 4 legs, 5 feet. Command-placed blocks don't wake them (checked: no woken undead after the build).
- **Displays** use the mod's `display` command.
- **Chests:** `setblock ... chest[facing=..]{CustomName:"..",Items:[...]}`, with item components in SNBT.
- **Signs** are waxed (`is_waxed:1b`) with SNBT text. Lines are kept to 15 characters and bold titles to 13 so they fit.
- **Item frames** need `Pos` and `block_pos` in the summon NBT: 26.3 checks that the attached block is within 16 blocks of the entity while loading, and without `Pos` the entity is at 0,0,0 and fails.
