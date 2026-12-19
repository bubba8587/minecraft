<!-- dte:A2,B1,B10,A1,B17 -->
<!-- covers: build.gradle, settings.gradle, gradle.properties, gradlew, gradlew.bat, gradle/*, gradle/wrapper/*, mods/*/build.gradle, mods/*/gradle.properties, tools/advancements.py, tools/recipe-unlocks.py, tools/recipe-unlocks.json -->
# Build

## Every mod and pack lives in this one repo under one Gradle build

All mods are subprojects under `mods/`, datapacks live under `datapacks/` and resource packs under `resourcepacks/`, sharing one build, one toolchain version and one set of conventions. The build uses the Gradle 9.8.2 wrapper.

- **`settings.gradle`** includes each folder under `mods/` that has a `build.gradle`, as a subproject named after the folder. A mod whose `gradle.properties` sets `disabled=<reason>` is left out, with a warning (B10 alwaysLatest).
- **Root `gradle.properties`** holds the toolchain versions every mod shares: Loom, Minecraft, Fabric Loader, Fabric API, Java. It also turns on parallel builds, the build cache and the configuration cache.
- **A mod's own `gradle.properties`** must set `mod_id`, `mod_version` and `maven_group`, and may override any toolchain version.
- **Root `build.gradle`** declares the Loom plugin version once (`apply false`).
- **Each mod's `build.gradle`** applies `net.fabricmc.fabric-loom`, then `gradle/fabric-mod.gradle`, which holds everything shared:
  - split client/common source sets;
  - the dependency on Minecraft, Loader and Fabric API;
  - extra Maven repositories for libraries;
  - `fabric.mod.json` property expansion;
  - the Java toolchain and the sources jar;
  - game tests: `fabricApi.configureTests` with a `gametest` source set, the core/milestone suites, and the client test gate (`specs/quality.md` "Test suites").
- **Mod versions** are `<mod_version>+<minecraft_version>`.
- **The Minecraft range in `fabric.mod.json`** comes from `${minecraft_dependency}`, which `gradle/fabric-mod.gradle` sets to `~<minecraft_version>` unless `gradle.properties` sets `minecraft_dependency`. It is for snapshots and pre-releases: Fabric reads `26.4-pre-1` as `26.4-pre.1`, so `~26.4-pre-1` matches nothing and no mod loads; a pre-release needs a range such as `minecraft_dependency=~26.4-`. On a full release, leave it unset.
- **Pack formats** follow the Minecraft version: every datapack's `pack.mcmeta` is `min_format`/`max_format` 129 and every resource pack's (the 32x packs included) 104, the 26.4 formats. Bump them with each release (`docs/process/porting.md`).

## Author bubba8587, Java packages under io.github.bubba8587

The author name is "bubba8587" on Modrinth and in every mod, and Java packages live under `io.github.bubba8587.<modid>`.

## Recipe book unlocks are generated, gated on the hardest ingredient

Every recipe-book recipe (crafting, cooking, smithing, stonecutting) in our mods and datapacks gets a vanilla-style unlock advancement, `data/<ns>/advancement/recipes/<category>/<recipe>.json`: the recipe shows in the book once the player first holds one of its **gate** items, the recipe's defining or hardest-to-get ingredient, the way vanilla gates the mace on a breeze rod or heavy core, the eye of ender and fire charge on blaze powder, and netherite gear on netherite. Easy fillers (sticks, feathers, bamboo, coal) never unlock a recipe whose point is a rarer item. Without an unlock a recipe would never show in the book.

- **Source:** `tools/recipe-unlocks.json`, recipe id → gate items or `#tags`; any one gate is enough. Each gate must be one of the recipe's ingredients.
- `python3 tools/recipe-unlocks.py` writes the advancements and the table below; rerun after adding or changing a recipe or a gate. Don't hand-edit the generated files or the table.
- `--check` (CI) fails when a recipe-book recipe has no gate, a gate isn't an ingredient, a gate names a recipe that's gone, an advancement or the table is stale or orphaned, or a recipe type is in neither the book list nor the non-book list (brewing and our special types: gem inversion, socketing, relic shreds). A new recipe can't ship without a chosen gate.

<!-- recipe-unlocks -->
| Recipe | Makes | Unlocks when the player holds | From |
|---|---|---|---|
| `bamboo_paper` | `paper` | `bamboo` | datapack bubbas_extra_recipes |
| `basalt2smooth` | `smooth_basalt` | `basalt` | datapack bubbas_extra_recipes |
| `blackdye` | `black_dye` | `charcoal` or `coal` | datapack bubbas_extra_recipes |
| `blast2diamond` | `deepslate_diamond_ore` | `coal_block` | datapack bubbas_extra_recipes |
| `blast2sand` | `sand` | `gravel` or `glass` | datapack bubbas_extra_recipes |
| `blast_quartz_shard_andesite` | `bubbas_extra_recipes:quartz_shard` | `andesite` | mod bubbas_extra_recipes |
| `blast_quartz_shard_diorite` | `bubbas_extra_recipes:quartz_shard` | `diorite` | mod bubbas_extra_recipes |
| `blast_quartz_shard_granite` | `bubbas_extra_recipes:quartz_shard` | `granite` | mod bubbas_extra_recipes |
| `blast_quartz_shard_netherrack` | `bubbas_extra_recipes:quartz_shard` | `netherrack` | mod bubbas_extra_recipes |
| `bone2calcite` | `calcite` | `bone_block` | datapack bubbas_extra_recipes |
| `calcite2gunpowder` | `gunpowder` | `sulfur_spike` | datapack bubbas_extra_recipes |
| `charcoal_block` | `coal_block` | `charcoal` | datapack bubbas_extra_recipes |
| `cobble2gravel` | `gravel` | `cobblestone` | datapack bubbas_extra_recipes |
| `deepslate2tuff` | `tuff` | `cobbled_deepslate` | datapack bubbas_extra_recipes |
| `glider` | `bubbas_extra_recipes:glider` | `phantom_membrane` | mod bubbas_extra_recipes |
| `ironnugget` | `iron_nugget` | `stone` | datapack bubbas_extra_recipes |
| `mud2clay` | `clay_ball` | `mud` | datapack bubbas_extra_recipes |
| `orgglo` | `glowstone_dust` | `glow_berries` or `glow_lichen` or `glow_ink_sac` | datapack bubbas_extra_recipes |
| `quartz_from_shards` | `quartz` | `bubbas_extra_recipes:quartz_shard` | mod bubbas_extra_recipes |
| `rotleather` | `leather` | `rotten_flesh` | datapack bubbas_extra_recipes |
| `sand2redsand` | `red_sand` | `iron_nugget` | datapack bubbas_extra_recipes |
| `trident` | `trident` | `prismarine_crystals` | datapack bubbas_extra_recipes |
| `quartz_axe` | `bubbas_reworked_mining:quartz_axe` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_boots` | `bubbas_reworked_mining:quartz_boots` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_chestplate` | `bubbas_reworked_mining:quartz_chestplate` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_helmet` | `bubbas_reworked_mining:quartz_helmet` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_hoe` | `bubbas_reworked_mining:quartz_hoe` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_leggings` | `bubbas_reworked_mining:quartz_leggings` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_pickaxe` | `bubbas_reworked_mining:quartz_pickaxe` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_shovel` | `bubbas_reworked_mining:quartz_shovel` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `quartz_sword` | `bubbas_reworked_mining:quartz_sword` | `#bubbas_reworked_mining:quartz_tool_materials` | mod bubbas_reworked_mining |
| `eye_of_the_soul` | `bubbas_reworked_mobs:eye_of_the_soul` | `bubbas_reworked_mobs:soul_blaze_powder` | mod bubbas_reworked_mobs |
| `gravestone_from_stone_stonecutting` | `bubbas_reworked_mobs:gravestone` | `stone` | mod bubbas_reworked_mobs |
| `nether_star_from_shards` | `nether_star` | `bubbas_reworked_mobs:nether_star_shard` | mod bubbas_reworked_mobs |
| `soul_blaze_powder` | `bubbas_reworked_mobs:soul_blaze_powder` | `bubbas_reworked_mobs:soul_blaze_rod` | mod bubbas_reworked_mobs |
| `soul_fire_charge` | `bubbas_reworked_mobs:soul_fire_charge` | `bubbas_reworked_mobs:soul_blaze_powder` | mod bubbas_reworked_mobs |
| `chisel` | `bubbas_totems_artifacts:chisel` | `iron_ingot` | mod bubbas_totems_artifacts |
| `echo_boots_smithing` | `bubbas_totems_artifacts:echo_boots` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `echo_chestplate_smithing` | `bubbas_totems_artifacts:echo_chestplate` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `echo_helmet_smithing` | `bubbas_totems_artifacts:echo_helmet` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `echo_leggings_smithing` | `bubbas_totems_artifacts:echo_leggings` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `echo_sword_smithing` | `bubbas_totems_artifacts:echo_sword` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `echo_upgrade_smithing_template` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | `bubbas_totems_artifacts:echo_upgrade_smithing_template` | mod bubbas_totems_artifacts |
| `wanderite` | `bubbas_wanderings:wanderite` | `bubbas_wanderings:wanderite_block` | mod bubbas_wanderings |
| `wanderite_block` | `bubbas_wanderings:wanderite_block` | `bubbas_wanderings:wanderite` | mod bubbas_wanderings |
| `bone_meal_from_bonefish` | `bone_meal` | `bubbas_world_tweaks:bonefish` | mod bubbas_world_tweaks |
<!-- /recipe-unlocks -->

Every mod's advancements (`specs/advancements.md`) come from one source file, `mods/<mod>/advancements.json` (id, title, description, icon, parent, frame, XP, hidden, criteria or a custom `event`, `requires_mods`; format in the tool's docstring). `python3 tools/advancements.py [mod]` writes `data/<ns>/advancement/<id>.json` and the lang lines; `--check` fails CI on stale ones. Custom moments use one trigger per mod, `<modid>:event` with a string `event` key (`advancement/EventTrigger.java`: `award(player, event)`, `awardNear(level, pos, radius, event)` for world events players watch). Each mod's `AdvancementGameTest` checks every file loads (skipping ones whose `requires_mods` aren't loaded) and that an event awards.

## Our mods as dependencies

Our mods are one set (B22 oneModSet): a mod that uses another of ours lists it in `fabric.mod.json` `depends`, never `suggests`, and has no `isModLoaded` guard or load condition for it.

- **One source:** `depends`. `gradle/bubbas-deps.gradle` (applied by `gradle/fabric-mod.gradle`) reads it, follows those mods' `depends` in turn, and puts each one's built jar on the dev game's runtime (game tests, client tests, `runClient`); Stormie's Spiders comes along with Reworked Mobs. The jars are found by path and built by their `jar` task, so two mods may require each other at runtime. The same list gives the Modrinth version's required projects (`specs/releasing.md`).
- **Compile time** stays one-way, in each `build.gradle` (`compileOnly project(...)`): Gems, Mobs and Totems against Beacons' payload API; Totems, Wander and World Tweaks against Mobs; Gems and Totems against World Tweaks; Wander against Totems. A mod that can't compile against another without a cycle reaches it by id (Mobs places Totems' statue block and reads Gems' socketed gems by id). `tools/one-mod-set.py` (CI) refuses a loop in these edges and prints it.
- **Who requires whom** (2026-12-07): Extra Recipes → World Tweaks; Infused Gems → Reworked Beacons, World Tweaks; Reworked Mining → Reworked Mobs, World Tweaks; Reworked Mobs → Reworked Beacons, Infused Gems, Totems & Artifacts, World Tweaks (+ Stormie's Spiders); Totems & Artifacts → Reworked Mobs, Reworked Beacons, Infused Gems, World Tweaks; Wander → Totems & Artifacts, Reworked Mobs, Infused Gems; World Tweaks → Reworked Mobs, Extra Recipes; Field Guide (2026-12-18) → every other mod. Reworked Beacons requires none.
- **All of them:** `-PallOurMods` puts every `bubbas_*` mod's jar on the run, required or not (the playtest mirror, `tools/probe.py`, uses it so Reworked Mining loads with Wander).
- **Datagen** runs only the mod's own generators (`fabric-api.datagen.modid`), not those of the mods it brings along.
- **Stale generated files:** CI reruns `runDatagen` after the build and fails if anything under `mods/*/src/main/generated` changes, so a generated file edited by hand or merged from another branch is caught. Fix: `./gradlew :<mod>:runDatagen` and commit.
- **Check:** `python3 tools/one-mod-set.py` (in `tools/ci-checks.sh`) refuses a `bubbas_*` mod under `suggests`/`recommends`, an `isModLoaded("bubbas_…")`, a load condition or `requires_mods` naming one of ours, main code or data naming one of ours that `depends` doesn't list, and game tests naming one that isn't on their test game.

## Shared code

Code every mod uses lives once, in `gradle/`, and the shared build script puts it into each mod:

- `gradle/shared-main/java/io/github/bubba8587/shared/` is copied into every mod's main source as `io.github.bubba8587.<modid>.shared` (`@MOD_ID@` becomes the mod id), so two of our mods loaded together never carry the same class. Today: `ai/Phases`, `ai/Attempts`, `ai/Travel` (`specs/mob-behavior.md`); `world/BuiltStructures`, which records a command-built structure's start and chunk references as worldgen does (`ChunkGenerator.tryGenerateStructure`, `createReferences`), so location advancements and structure lookups see it; the caller names the start chunk, the one its hand registration (wisps, camp sites) keys the structure by, so it is never counted twice; `world/StructurePieces`, whether any structure has a piece in a box, by the chunks' own records (for features that replace blocks: Slime Geodes, Soulfire Lava pools); a record whose chunk the level can't reach (`hasChunk`: during features, a start up to 8 chunks past a neighbour's reference can lie beyond the 8 chunks worldgen allows) counts as a piece in the box, so the feature skips that spot instead of crashing the game (playtest crash 2026-12-18; test objective: a geode beside a structure whose start lies 9 chunks from the generating chunk places nothing and doesn't throw); `world/CommandBuilds`, which builds a structure piece now (commands, tests) chunk by chunk as worldgen does, first making every pending worldgen block entity in the chunks it touches real (vanilla's own `LevelChunk.getBlockEntity` promotion), so none is promoted later onto the new blocks ("DUMMY block entity" warnings, a chest's contents replaced); `PIECE_FLAGS` is the flags every piece writes with, worldgen's (no neighbour shape updates), so a piece built now comes out as in a real world whatever its chunk order; every command build goes through it (Reworked Mobs' `ClippedBuild.buildNow`, Totems' relic vaults, Wander's sites and glide rings), and `PendingBlockEntities` in the shared game test code plants one for the tests that check it. Its unit tests (`gradle/shared-main/test/`) run in refmod's `test` task.
- `gradle/shared-main/resources/cristellib_auto_config.json` goes into every published mod as `data/cristellib/auto_config/<modid>.json`, its opt-out of Cristel Lib's auto structure config (`specs/compat.md`).
- `gradle/shared-gametest/java/io/github/bubba8587/shared/test/` is compiled into every published mod's game test source set as is: `NamesGameTest`, `PickBlockGameTest`, `Report` and `MobTrace`, `PendingBlockEntities` (`specs/quality.md`, "Reports"), the 32x dev packs, and test isolation.
- Unit tests: `mods/<mod>/src/test/java`, JUnit 5 through `fabric-loader-junit` (mixins applied, no server); they run in `build` and alone with `./gradlew :<mod>:test`. Mods that load as `-Dfabric.addMods` in dev runs (Stormie's Spiders for Reworked Mobs) are handed to the test JVM the same way, or the loader refuses to start for the missing dependency.
## One build per checkout

Two Gradle builds in the same folder at once break each other: a build that recompiles or restores a mod's classes from the build cache first empties `build/classes/`, for 5 to 10 seconds, while the other build's game may be starting from that folder ("Mixin BellBlockMixin not found", 14 of 48 mixin classes seen in Reworked Mobs on 2026-12-07). A build cancelled mid-compile leaves a partial folder too. The build cache itself was never the cause: every cached Reworked Mobs `compileJava` entry held all its classes, and Gradle restores a damaged folder on the next run. So caching stays on everywhere, including in the owner's install script.

- **Lock:** root `build.gradle`'s `:checkoutLock` holds a file lock on `.gradle/bubba-checkout.lock` from the start of a build to its end, and every mod task waits for it. A second build in the same checkout prints "Waiting for the other Gradle build in this checkout to finish (pid …)" and starts once the first ends. Separate worktrees have their own lock and still build side by side (`docs/process/parallel-agents.md`). A long `runClient` holds the checkout for as long as the game is open.
- **Check:** `checkMixinClasses` (main and client) runs before `jar`, `test`, `runClient`, `runServer` and `runDatagen`, and `checkTestMixinClasses` (plus the game test source set) before `runGameTest` and `runClientGameTest`: each class named in a `*.mixins.json` must be in the compiled output, or the build fails, listing the missing ones, before any game starts.

## One client launch at a time

`runDatagen`, `runClient` and `runClientGameTest` start a game client, and two clients starting together crash with SIGBUS in the system loader (`ld-linux-x86-64.so.2`): each rewrites the same native libraries while the other maps them. CI's datagen step hit it five times on 2026-12-17, always that frame, though it passes `--no-parallel`, because the configuration cache (`gradle.properties`) runs tasks in parallel anyway. Root `build.gradle` registers a `clientLaunch` build service with `maxParallelUsages = 1`, and those three tasks use it, so clients start one after another; server game tests and everything else still run in parallel.

## Scripts for the owner's PC

- `pwsh tools/install-to-modrinth.ps1`: build every mod and install it into the Modrinth App profile "mod testing".
- `pwsh tools/add-modrinth-mod.ps1 <slug>`: add an outside Modrinth mod (plus its required dependencies) to "mod testing" only.
- `pwsh tools/sync-minecraft-settings.ps1`: copy the owner's own Minecraft settings (keybinds, video, sound) into the "mod testing" profile. Run only when the owner asks for it: the install never runs it, and nothing an agent does may change the profile's game settings (owner).
