<!-- dte:A2,B1,B10,A1 -->
<!-- covers: build.gradle, settings.gradle, gradle.properties, gradlew, gradlew.bat, gradle/*, gradle/wrapper/*, mods/*/build.gradle, mods/*/gradle.properties -->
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

## Author bubba8587, Java packages under io.github.bubba8587

The author name is "bubba8587" on Modrinth and in every mod, and Java packages live under `io.github.bubba8587.<modid>`.

## Recipe book unlocks are generated

Every recipe-book recipe (crafting, cooking, smithing, stonecutting) in our mods and datapacks gets a vanilla-style unlock advancement, `data/<ns>/advancement/recipes/<category>/<recipe>.json`: the recipe shows in the book once the player holds any of its ingredients (sticks ignored). `python3 tools/recipe-unlocks.py` writes them; rerun after adding or changing a recipe, `--check` lists missing or stale ones and fails CI. Don't hand-edit the generated files.

Every mod's advancements (`specs/advancements.md`) come from one source file, `mods/<mod>/advancements.json` (id, title, description, icon, parent, frame, XP, hidden, criteria or a custom `event`, `requires_mods`; format in the tool's docstring). `python3 tools/advancements.py [mod]` writes `data/<ns>/advancement/<id>.json` and the lang lines; `--check` fails CI on stale ones. Custom moments use one trigger per mod, `<modid>:event` with a string `event` key (`advancement/EventTrigger.java`: `award(player, event)`, `awardNear(level, pos, radius, event)` for world events players watch). Each mod's `AdvancementGameTest` checks every file loads (skipping ones whose `requires_mods` aren't loaded) and that an event awards.

## Shared code

Code every mod uses lives once, in `gradle/`, and the shared build script puts it into each mod:

- `gradle/shared-main/java/io/github/bubba8587/shared/` is copied into every mod's main source as `io.github.bubba8587.<modid>.shared` (`@MOD_ID@` becomes the mod id), so two of our mods loaded together never carry the same class. Today: `ai/Phases`, `ai/Attempts`, `ai/Travel` (`specs/mob-behavior.md`). Its unit tests (`gradle/shared-main/test/`) run in refmod's `test` task.
- `gradle/shared-gametest/java/io/github/bubba8587/shared/test/` is compiled into every published mod's game test source set as is: `NamesGameTest`, `Report` and `MobTrace` (`specs/quality.md`, "Reports"), the 32x dev packs, and test isolation.
- Unit tests: `mods/<mod>/src/test/java`, JUnit 5 through `fabric-loader-junit` (mixins applied, no server); they run in `build` and alone with `./gradlew :<mod>:test`. Mods that load as `-Dfabric.addMods` in dev runs (Stormie's Spiders for Reworked Mobs) are handed to the test JVM the same way, or the loader refuses to start for the missing dependency.


## Scripts for the owner's PC

- `pwsh tools/install-to-modrinth.ps1`: build every mod and install it into the Modrinth App profile "mod testing".
- `pwsh tools/add-modrinth-mod.ps1 <slug>`: add an outside Modrinth mod (plus its required dependencies) to "mod testing" only.
- `pwsh tools/sync-minecraft-settings.ps1`: copy the owner's own Minecraft settings (keybinds, video, sound) into the "mod testing" profile. Run only when the owner asks for it: the install never runs it, and nothing an agent does may change the profile's game settings (owner).
