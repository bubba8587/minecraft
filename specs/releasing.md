<!-- dte:A1,A2,B14 -->
# Releasing

## Pushing a version tag publishes that release from CI

- A release is published by pushing a git tag of the form `<project>/v<version>`. Nothing is uploaded by hand.
- CI runs the full suite (core, milestone and client tests), then publishes (once the publish step is wired in; see Status):
  - to **Modrinth**, if the project meets Modrinth's generative-AI rules in `docs/knowledge/publishing/README.md` (B14 modrinthAiCompliant): the "Contains AI-generated content" disclosure on, no AI-generated icon, gallery or page image, and a substantial human-made part;
  - otherwise to **GitHub Releases**, until it qualifies.
- Before a project's first Modrinth release, the owner is told which human-made parts carry it over the bar.

## Releases come from `main`

Work happens on `develop`; `main` is the released state and never gets direct commits (CLAUDE.md "Branch model"). To release:

1. Run the release milestone checks on `develop` (`specs/quality.md`).
2. Merge `develop` into `main` and push `main`.
3. Tag `<project>/v<version>` on `main` and push the tag.

## Status

- `.github/workflows/build.yml` runs the full suite on release tags. Its `mod-release` job then makes a GitHub Release with the mod's jar (notes from the mod's `CHANGELOG.md`), and uploads to Modrinth when the mod's `gradle.properties` sets `modrinth_project` and the `MODRINTH_TOKEN` secret exists.
- No release tag exists yet, so nothing has been released.

## Modrinth upload (Minotaur)

- The official Modrinth Gradle plugin, `com.modrinth.minotaur` 2.10.0, applied to every published mod by `gradle/fabric-mod.gradle`. Task `:<mod>:modrinth` (run it with `--no-configuration-cache`).
- Per-mod `gradle.properties` keys:
  - `modrinth_project`: the project's slug or id. **Left unset until the owner clears the mod for Modrinth (B14)**; while unset, the upload is skipped and the mod only goes to GitHub Releases.
  - `modrinth_required`, `modrinth_optional`: comma-separated Modrinth slugs of outside dependencies besides Fabric API (always required). Only list projects that already exist on Modrinth, or the upload fails.
  - Our own mods need no key: each `bubbas_*` mod in `fabric.mod.json` `depends` is added as required from that mod's `modrinth_project` (`gradle/bubbas-deps.gradle`). The upload stops while any of them has no `modrinth_project` yet. A Modrinth dependency names a project, not a version, so the required mod's project only has to exist (created in the web UI, no versions yet): that is how mods that require each other release together (Release waves, below).
  - `modrinth_version_type`: `release` (default), `beta` or `alpha`.
- Version number `<mod_version>+<minecraft>`, name "`<mod_version>` for `<minecraft>`", loader fabric, environment client and server, the uploaded file is `jar` (26.x is unobfuscated, no `remapJar`).
- `mods/<mod>/CHANGELOG.md`: the section under `## <mod_version>` becomes the version's changelog.
- `mods/<mod>/MODRINTH.md`: the project page body, synced to Modrinth on every upload (`modrinthSyncBody`; overwrites whatever is on the page). Written from the player docs, leading with the owner's strings from `specs/copy-strings.md`; no images in the body.
- **Check:** `python3 tools/mod-metadata.py` (in `tools/ci-checks.sh`) refuses a published mod without `contact` and the shared Mod Menu parent in `fabric.mod.json` (both as `tools/new-mod.py` writes them), without `MODRINTH.md`, or without a `CHANGELOG.md` section for its `mod_version`.
- Dry run: `./gradlew :<mod>:modrinth -Pmodrinth_project=<any existing slug> -PmodrinthDryRun --no-configuration-cache --info` prints the payload and uploads nothing (body sync is skipped too). Checked 2026-11-25 with World Tweaks.

## First Modrinth release of a wave (owner's steps)

A wave is every mod that has to reach Modrinth together (Release waves, below). Steps 1–3 happen for every mod in the wave before any of them is tagged.

1. Make each mod's icon (a person, never AI: B14). Square PNG; it goes on the Modrinth page and, optionally, in the jar at `assets/<modid>/icon.png`.
2. Create each project in the Modrinth web UI: title, slug, summary, icon, license MIT, categories, source and issues links (https://github.com/bubba8587/minecraft), gallery images, and the content disclosures with **"Contains AI-generated content" on**.
3. Tell the agent the slugs; each goes in its mod's `gradle.properties` as `modrinth_project`. The agent dry-runs every mod in the wave (`-PmodrinthDryRun`, below) to check the slugs and the required projects resolve.
4. Add a Modrinth personal access token to the GitHub repository secrets as `MODRINTH_TOKEN`, with scopes Create versions, Read projects and Write projects (once).
5. Release: merge `develop` into `main`, then tag `<mod>/v<version>` on `main` for every mod in the wave and push the tags (or create the release tags on GitHub). Order within a wave doesn't matter. CI tests, uploads each version, and syncs each page body. A failed job can be re-run: the GitHub Release step replaces its files instead of failing on the existing release.
6. Submit the wave's projects for review together in the web UI: a project whose required mod isn't public can't be installed.

## Release waves

Our mods require each other (B22 oneModSet: one set, separate projects only for forking and marketing), and Fabric won't load a mod without the mods in its `depends`, so a mod can't reach players before the mods it requires. From the current `depends` (2026-12-08):

- **Extra Recipes, World Tweaks, Reworked Mobs, Infused Gems and Totems & Artifacts require each other in a loop** (World Tweaks and Extra Recipes need each other; World Tweaks needs Reworked Mobs, which needs Infused Gems and Totems & Artifacts, which need World Tweaks and Reworked Mobs back). None can ship before the others: they are one wave.
- **Reworked Beacons** requires none of ours, and the loop requires it.
- **Reworked Mining** and **Wander** require the loop and are required by nothing.
- **Field Guide** requires every other mod (its pages are about all of them) and is required by nothing: it ships with or after the last of them.

So: Reworked Beacons can go alone first, to prove the pipeline; then the five linked mods together (which also needs Reworked Beacons' project); then Reworked Mining and Wander, in any order; the Field Guide last. Every mod in a wave has to meet B14 for Modrinth: if one of the five can't yet, none of them goes to Modrinth, and the wave goes to GitHub Releases only. If `depends` changes, recompute the waves from the `bubbas_*` entries of each `fabric.mod.json`.

## Release prep: page drafts (2026-11-25)

Drafts for four of the mods; Reworked Mobs, Totems & Artifacts, Infused Gems and Wander still need theirs (their before-release items are in `specs/STATUS.md` and `BACKLOG.md`). The 2026-11-25 plan shipped these four first; the loop above rules that out for Extra Recipes and World Tweaks.

| | Extra Recipes (mod) | World Tweaks | Reworked Mining | Reworked Beacons |
|---|---|---|---|---|
| Suggested slug | `bubbas-extra-recipes` | `bubbas-world-tweaks` | `bubbas-reworked-mining` | `bubbas-reworked-beacons` |
| Summary (owner's wording) | Adds a handful of vanilla-esque extra recipes to add gameplay loop depth and automation and reduce the grind. | Magma blocks below Lava create bubbles and powerful black smoke geysers. | Overhauled tool progression, rare finds in stone, True Unbreaking and quartz gear. (agent draft: needs the owner's OK) | Beacons switch from consumed ingots to an un-consumed set of gems, affect everything in range, and pair up underground. (agent draft: needs the owner's OK) |
| Categories | game-mechanics, utility | game-mechanics, transportation | equipment, game-mechanics | game-mechanics, utility |
| Gallery (posters, `build/posters/`) | `p11_extra_recipes.png` | `p10_world_tweaks.png` | `p09_mining.png` | `p08_beacons.png` |
| Gallery (plain shots, `mods/postershots/build/run/posters/shots/`) | `blast.png`, `glideK.png` | `gyw_5.png`, `gyw_7.png` | `mineB_3.png`, `qtzC0.png` | `pcD.png`, `pcF.png`, `bcE.png` |
| Human-made part (owner to confirm) | The recipe set is the owner's own datapack, ported to 26.3; the Glider and Synthetic Diamond Ore are the owner's design. | Owner's design (bubbles, vents, lift for the Glider), tuned in play (bubble rate). | Owner's design: the tool curve, deepslate, rare finds, True Unbreaking, quartz gear. | Owner's design: the item slot, equal effects, paired and upside-down beacons. |
| Pre-release checks | server + client milestone suites passed 2026-11-25 | same, passed | same, passed | same, passed; still to do: testing against other beacon mods (BACKLOG) |
| Mod icon | none yet | none yet | none yet | none yet |

- **Gallery images:** the posters are composed by script from real in-game screenshots, vanilla textures and the game font; no image generator is involved. They do show agent-made textures (B14 disclosure covers the content). Plain screenshots are the safest lead image.
- **Extra Recipes datapack:** the same Modrinth project can carry the datapack as separate versions (loader `datapack`); the datapack and its companion resource pack release to GitHub only, on a tag `bubbas_extra_recipes-pack/v<version>` (Pack releases, below). Wire a datapack upload before its first Modrinth version.
- **Missing icons:** no mod has a person-made icon yet. World Tweaks, Reworked Mining, Reworked Mobs, Totems & Artifacts and Wander point their `fabric.mod.json` `icon` at an `icon.png` that doesn't exist yet (harmless: Mod Menu shows its default); Extra Recipes and Reworked Beacons have no `icon` key until theirs lands; Infused Gems ships a script-made placeholder that must be replaced before Modrinth (`docs/art-todo.md`).

## Pack releases

- Pack projects (`datapacks/`, `resourcepacks/`) publish to GitHub Releases from CI (`pack-release` job) on a tag `<name>/v<version>` matching the pack's `VERSION` (the datapack's when a name has both kinds), after the mod, client-test and datapack jobs pass. Packs that share a mod's name use `<name>-pack/v<version>` instead, since `<name>/v…` releases the mod: `bubbas_extra_recipes-pack/v1.1.0` releases the Extra Recipes datapack and its companion resource pack. Each kind is its own asset, `<name>-datapack-<version>.zip` and `<name>-resourcepack-<version>.zip`. Mods publish from the `mod-release` job (Status, above).
- `bubbas_32x` (Bubba's Mods 32x) goes to GitHub Releases first; it can't go on Modrinth until it meets B14.
