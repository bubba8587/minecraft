# Stormie's Spiders, built from source

Stormie's Spiders (Halfstorm, LGPL-2.1-or-later, `LICENSE` here) is a required dependency of Bubba's Reworked Mobs (`specs/spiders/README.md` "Walls and ceilings"). Upstream had no build for Minecraft 26.4 when the repo moved to it (latest: `3.3.1-fabric` for 26.3, 2026-09-19), so this folder holds its source, ported to 26.4, and `gradle/stormies-spiders.gradle` builds and loads it in our dev runs (game tests, client tests, `runClient`).

- **Upstream:** github.com/demistorm/Stormies-Spiders, branch `26.3`, commit `ba5f96607af4e4f1bd85eb5e1b897dd3a546ea6f`: `common/src/main` and `fabric/src/main` merged into one Fabric source set.
- **Our changes for 26.4:** `LookControl` is an interface, so `ClimberLookController` extends `StandardLookControl`; `Mth.clamp` is `Math.clamp`; `FlowingFluid.getSource()` takes no argument; path types `TRAPDOOR` and `COCOA` are gone (now `BLOCKED`) and `STICKY_HONEY` is `STICKY`. Its config screens and Mod Menu entry are left out (Mod Menu has no 26.4 release yet); its config file still works.
- **Not for players:** we don't publish this jar. Releases keep requiring the upstream project on Modrinth.
- **When upstream ships a 26.4 Fabric build:** set `stormiesSpidersCoords` in `gradle/stormies-spiders.gradle` back to `maven.modrinth:stormies-spiders:<version id>`, delete this folder and its `include` in `settings.gradle`.
