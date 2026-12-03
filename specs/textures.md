<!-- dte:B16 -->
<!-- covers: mods/*/src/main/resources/assets/*/textures/*, mods/*/src/main/resources/resourcepacks/*, resourcepacks/* -->
# Textures: 16x and 32x

We make our own textures for everything we add, in both resolutions. Classic Faithful 32x Jappa (the owner's pack, owner 2026-11-23; it replaced Faithful 32x as the reference) is the style reference for the 32x set, not a dependency: whether that pack covers our content is never a design consideration. Every 32x texture was restyled to it on 2026-11-23 (palette-limited `cf=True` rendering in `tools/pixelart.py`; vanilla variants such as quartz gear are CF32J's own sprites recoloured, credited in the mod's `CREDITS.md`).

## The two sets

- Every custom texture exists twice: a **16x** version in vanilla style and a **32x** version in the style of Classic Faithful 32x Jappa.
- Each 32x texture is exactly twice the width and height of its 16x twin, at the same path.
- **Animations and metadata:** a `.png.mcmeta` next to a 16x texture has a matching one next to its 32x twin; frame counts and timing match.

## Where they live

- **Mods:**
  - The 16x set is the mod's normal assets: `src/main/resources/assets/<modid>/textures/...`.
  - The 32x set lives at `src/main/resources/resourcepacks/<modid>_32x/` (own `pack.mcmeta`, same `assets/<modid>/textures/...` paths) but is left out of the jar: players get it from the combined pack "Bubba's Mods 32x" (section below).
  - Test runs register each as built-in pack `<modid>:<modid>_32x` (shared `Dev32xPacks`), so `-32x` screenshots work; mods themselves register nothing.
- **Resource pack projects:** `resourcepacks/<name>/` is the 16x pack and `resourcepacks/<name>-32x/` the 32x pack, released together.

## No scripted upscales (owner, 2026-12-03)

Every 32x texture is either Classic Faithful 32x Jappa's own sprite for the matching vanilla piece, recoloured or edited, or drawn at 32x. A 32x is never a 16x scaled up by a script: no Scale2x, no `render32`, no `.resize(... * 2)`, no "double then bevel". They read as blurry or lumpy next to CF32J and the owner has banned them.

- **Variant of a vanilla thing** (an item, block, particle or mob recoloured or tweaked): 32x = the CF32J sprite, recoloured to our palette (outline and shading kept). Soul items, Soulfire Lava, the Soulfire Blaze and the Eye of the Soul work this way.
- **Something new:** drawn at 32x as its own grid, in CF32J's style (palette-limited, two-pixel grain, one-pixel outlines).
- `python3 tools/texcheck.py` (CI) fails on any upscale helper or resize-by-2 in a texture script. Scripts written before the ban sit on its `UPSCALE_GRANDFATHERED` list until each is rebuilt (`BACKLOG.md`); the list only shrinks. A resize used only for a preview sheet ends its line with `# preview`.

## Checking

`python3 tools/texcheck.py` fails when:
- a 16x texture has no 32x twin;
- a twin is not exactly double size;
- a texture script scales a 16x up into a 32x ("No scripted upscales");
- the animation metadata doesn't match.

Projects with `internal=true` in `gradle.properties` (refmod) are skipped; their textures are placeholders.

## Credit

A project with Classic Faithful- or Faithful-derived textures has a `CREDITS.md` naming what was used and linking the pack's site (Faithful: https://faithfulpack.net); check that pack's license terms before release. Its player docs page and Modrinth listing carry the same credit.

## Who makes them

- **During development** agents may make the art they need (scripted or AI-made), and give every texture their best shot: vanilla-fitting, shaded, checked in screenshots at 16x and 32x (owner, CLAUDE.md). Every agent-made asset gets a row in `docs/art-todo.md`, so the owner can redo or tweak it.
- **For a Modrinth release** (B14, B16): no texture may be AI-generated where Modrinth's rules forbid it. Person-made textures are the most natural part to carry a project over Modrinth's human-made bar.

## Editing by hand (the owner's tools)

- **Tools on the owner's PC:** Blockbench (block, item and entity models, and painting straight onto a model) and Pixelorama (pixel art, palettes, animation frames), both installed with winget.
- **Live loop:** `pwsh tools/art-live.ps1` puts two folder resource packs in the "mod testing" profile whose `assets/<namespace>` folders are links to the repo's own folders. Edit a file in the repo, press **F3+T** in game, and it shows. Nothing is copied, so the edit is already in the repo.
  - `bubbas_art_live`: the 16x set (every published mod's `src/main/resources/assets/<namespace>`), switched on above every other pack.
  - `bubbas_art_live_32x`: the 32x set (`resourcepacks/<modid>_32x/assets/<modid>`), left off; switch it on in the Resource Packs screen when working on 32x.
  - `-Remove` takes both out again. Rerun the script after a new mod or namespace appears.
- **A hand-edited file belongs to the owner.** Its `docs/art-todo.md` row changes "Made by" to the owner, and its generator script must stop writing that file (rerunning the script would paint over the edit). Agents check `git log` on a texture before regenerating it.
- **What a resource pack can change:** textures, block and item model JSON, blockstates, item definitions, particles, sounds, lang. Entity shapes (golems, the helm's horns) are Java code in each mod's `client` source, so a new shape drawn in Blockbench's "Modded Entity" format is handed to an agent to put in; the entity's texture PNG still edits live.
- The 16x and 32x twins still have to match (`python3 tools/texcheck.py`): an agent can draw the 32x twin of a hand-made 16x texture, or the other way round.

### Not vanilla, and why

The links are real symbolic links, allowed by a `[prefix]` line for the repo's `mods\` folder in the profile's `allowed_symlinks.txt` (vanilla's own allow list; without it the pack is refused). Windows junctions need no allow list on 26.3 but are refused outright from 26.4, so the script only falls back to them when Windows won't make a symlink.

## Classic Faithful 32x Jappa restyle (2026-11-23)

- New: `tools/pixelart.py` `render32(..., cf=True)` is the Classic Faithful 32x Jappa mode. Every pixel stays a palette colour. Bevels step one shade up (top/left edges) or down (bottom/right edges) along the material's own ramp (palette chars of that material sorted by luminance). Grain is two-pixel clumps stepped one shade (`grain_p` share each way). `thin={char: char}` keeps a dark inner-edge band one 32x pixel wide. Banned since 2026-12-03 ("No scripted upscales"): no new script may call `render32`. `snap=True` (the totem items) still exists.
- New rule (owner, 2026-11-23): **a texture that is a variant or recolour of a vanilla item, block or particle takes its 32x from CF32J's texture for the matching vanilla piece, recoloured to our palette** (CF32J's pixels, outline and shading kept). The generator reads the CF32J zip directly (default `%APPDATA%\ModrinthApp\profiles\porp\resourcepacks\CF32J-2026r21.zip`, or a path as the last argument) and fails on any CF32J shade it has no mapping for. Uses so far: quartz gear (iron), soot plumes (geyser_plume).
- **Credit:** a mod with CF32J-derived art has a `CREDITS.md` (now `mods/bubbas_reworked_mining/CREDITS.md`, `mods/bubbas_world_tweaks/CREDITS.md`) naming the pack, the release, each derived file and its source, with links to https://faithfulpack.net and https://faithfulpack.net/license.
- **Faithful License v4 (Jul 31, 2026), in the zip as `license.txt`:** allows use and modification in mods. Requires (1) clear credit in an obvious place (README/credits file/listing), (2) a visible link to https://faithfulpack.net, (3) naming the specific pack and content used, (4) using only what's needed, (5) shipping a copy of the license or a link to it with every distribution. Forbids paywalls, monetized download links, and taking donations for content mostly based on their work. **Before release:** the Modrinth listing and the player docs page of Reworked Mining and World Tweaks need the same credit and links. Derived textures are not human-made by us, so they don't count toward B14's human-made bar.
- Generators touched: `tools/pixelart.py`, `tools/gravestone-textures.py` (new `stone_texture32`), `mods/bubbas_reworked_mining/tools-local/make_quartz_textures.py` (32x = CF32J recolour; arg 2 = zip), `mods/bubbas_world_tweaks/tools-local/make_lava_bubble_textures.py` (32x bubbles quantised to `LEVELS32`, no grain; plumes from CF32J; arg 2 = zip), `mods/bubbas_totems_artifacts/tools-local/make_{talisman,relic,statue}_textures.py` (cf mode; statues' 32x drawn from `_statues(speckle=False)`), `mods/bubbas_extra_recipes/tools-local/make_glider_textures.py` (since 2026-11-25 a recolour of vanilla's / CF32J's elytra) (cf mode).

### Colour counts (32x, before -> after)

| Mod | Texture | Before | After |
|---|---|---|---|
| reworked_mining | quartz_sword / shovel / pickaxe / axe / hoe | 96 / 61 / 77 / 78 / 62 | 12 / 9 / 11 / 10 / 10 |
| reworked_mining | quartz_helmet / chestplate / leggings / boots | 73 / 100 / 87 / 89 | 7 / 7 / 7 / 8 |
| reworked_mining | humanoid / humanoid_leggings layers | 176 / 122 | 9 / 8 |
| reworked_mobs | gravestone | 86 | 12 |
| extra_recipes | glider icon (wings) | elytra recolour (8 icon shades, 10 wing shades, from the source) | not palette-limited |
| totems_artifacts | grave_talisman (+ glow 1-3) | 134-135 | 17 |
| totems_artifacts | relic_map_shred_4 / 9 / whole | 162 / 153 / 175 | 8 / 8 / 9 |
| totems_artifacts | statue plinth / warding / keeping / gathering / fortification / growth | 103 / 98 / 101 / 108 / 83 / 42 | 7 / 11 / 11 / 10 / 11 / 12 |
| totems_artifacts | statue seeking / beginning / end / herding / clear_skies / north_wind / undying | 106 / 124 / 106 / 26 / 11 / 89 / 105 | 11 / 13 / 15 / 15 / 10 / 14 / 8 |
| world_tweaks | lava_bubble_0..4 | 22-33 | 6 |
| world_tweaks | lava_geyser_plume_01..08 | 5-6 | 3 |
| infused_gems | gem / infused_gem body (grey, tinted) | 6 / 7 | 6 / 6 flat greys; the shine layers add white, two translucent sheens and a 6-step rainbow |

### Builder's choices (owner to review)

- Quartz 32x tools have no veins (CF32J's iron heads are 2-3 px wide; veins would break the outline). Armor icons get 2 veins and worn layers 10.
- CF32J's three near-identical darkest plume greys (193/195/198) all map to the darkest soot.
- The statues' 16x still has its per-pixel speckle. Only the 32x is flattened.
- The gem shapes changed. The finished gem was "a regular octagon seen from above, emerald-like, not an emerald copy (owner)". It is now a side-view cut stone, because the owner asked for a table, crown and pavilion. The iridescence relies on translucent pixels in the untinted layer, which render as translucent in game (checked in the 16x and 32x screenshots).

## The combined pack "Bubba's Mods 32x" (B16, owner 2026-11-23)

The 32x set of every mod lives in the mod (`src/main/resources/resourcepacks/<modid>_32x/`, not in its jar) and ships to players as one pack, `resourcepacks/bubbas_32x`, placed above Classic Faithful 32x Jappa. Its `CREDITS.md` carries every CF32J credit: keep it in sync with the mods' `CREDITS.md` when derived art changes. It goes to GitHub Releases, not Modrinth, until it meets B14 (agent-made or CF32J-derived art).

- New resource pack project `resourcepacks/bubbas_32x/` ("Bubba's Mods 32x"): `pack.mcmeta` (format 97/97, like every other pack), `VERSION` 0.1.0, `CREDITS.md` (merged Classic Faithful 32x Jappa credits of Reworked Mining and World Tweaks, with the faithfulpack.net and license links), `README.md` (not shipped in the zip), and a `COMBINE` file.
- **No art is committed in `resourcepacks/bubbas_32x/`.** The art stays in each mod's `src/main/resources/resourcepacks/<modid>_32x/assets/` (generators and `tools/texcheck.py` unchanged). `COMBINE` lists globs (here `mods/*/src/main/resources/resourcepacks/*_32x`) whose `assets/` are merged when `tools/pack.py` checks or zips the pack. Internal and disabled mods are left out. A file path present in two sources fails the check ("in both X and Y"). A committed `assets/` folder in a combined pack also fails the check. The zip is written straight from the sources, so there is no generated copy to gitignore.
- `python3 tools/pack.py build bubbas_32x` -> `build/packs/resourcepacks/bubbas_32x-<VERSION>.zip`; check and build print the file count per source. First build: 82 files (pack.mcmeta, CREDITS.md, 80 assets: extra_recipes 2, infused_gems 4, reworked_mining 11, reworked_mobs 2, totems_artifacts 46, world_tweaks 15).
- Mods no longer register built-in 32x packs (registerBuiltinPack removed from the client entrypoints of Extra Recipes, Infused Gems, Reworked Mining, Reworked Mobs, Totems & Artifacts, World Tweaks). Extra Recipes' bundled datapack/resource pack registration (`bundled/...`) is untouched.
- `gradle/fabric-mod.gradle` excludes `resourcepacks/**` from every published mod's jar and sources jar (internal mods such as packcheck keep theirs). Dev and test runs still read `build/resources/main/resourcepacks/`.
- Test runs: new shared class `gradle/shared-gametest/java/io/github/bubba8587/shared/test/Dev32xPacks.java`, added as a `client` entrypoint to every published mod's generated gametest `fabric.mod.json` (in `processGametestResources`). It registers `<modid>:<modid>_32x` for each loaded mod that has `resourcepacks/<modid>_32x/pack.mcmeta`, with the same ids, so every existing `-32x` screenshot test works unchanged. Only test runs (gametest source set) load it; players never see these built-in packs.
- `mods/packcheck/build.gradle` skips combined packs (COMBINE file) when bundling `resourcepacks/*` as always-on packs. `tools/texcheck.py` skips combined packs (their textures are checked in the mods).
- `tools/new-mod.py`: new mods still get `resourcepacks/<modid>_32x/` (pack.mcmeta + empty textures folder) but an empty client entrypoint, no registerBuiltinPack.
- `tools/install-to-modrinth.ps1`: after installing the jars it builds the pack (`python`, falling back to `py -3`), removes older `bubbas_32x-*.zip` from the profile's `resourcepacks/` (nothing else), copies the new zip, and rewrites the `resourcePacks:` line of the profile's `options.txt`: drops old `bubbas_<mod>:bubbas_<mod>_32x` entries and old `file/bubbas_32x-*.zip` entries, then adds `file/bubbas_32x-<version>.zip` once, right after the last `file/CF32J...` entry (so it sits above CF32J) or at the end. Skips the options edit (with a message) if Minecraft is running on the profile, or if there's no options.txt yet. `sync-minecraft-settings.ps1` already keeps the profile's resource pack lines, so it doesn't undo this. Tested on sample options files (idempotent); the script itself was not run.
- CI (`.github/workflows/build.yml`): new `pack-release` job on tags. For a tag `<name>/v<version>` where `<name>` is a folder in `datapacks/` or `resourcepacks/` and not a mod, after `mods`, `client-gametests` and `datapacks` pass, it checks the tag version against the pack's `VERSION`, runs `tools/pack.py build <name>` and creates a GitHub Release with the zip(s) (`contents: write` for that job only). Mod tags are ignored by this job. There was no publish step for anything before; this is the first.

### Builder's choices

- Combined-pack mechanism: a `COMBINE` glob file read by `tools/pack.py`, rather than a Gradle task or a generated folder, because pack.py already owns pack checking/zipping and CI's datapacks job already runs `pack.py check`; no copy on disk means nothing to gitignore or go stale.
- Tests: registered from shared gametest code (one class for all mods) instead of loading the combined pack, since it keeps pack ids and every test unchanged.
- Pack version starts at 0.1.0.

## Spawn eggs (26.x style, owner 2026-11-28)

Since 1.21.5 every vanilla spawn egg is its own flat 16x16 sprite (`item/generated`, no tint layers), and they all follow one pattern. Ours must match it (owner: our first amethyst egg was "very wrong comparatively", a cartoon figure instead of an egg).

- **Always an egg silhouette:** a rounded egg about 10-12 px wide and 13-14 px tall, wider at the bottom, filling the sprite like vanilla's. The egg is the body; never draw a little figure with arms and legs.
- **Wrapped in the mob's own materials:** the egg's surface uses the mob's texture colours and pattern (sculk, blackstone, amethyst...), shaded vanilla-style: lit from the top left, darkest shade as the outline along the bottom right.
- **One or two signature features break the silhouette:** the thing you'd recognise the mob by, sticking out of the egg (copper golem: its rod on top; allay: wings; warden: horns; snow golem: pumpkin cap; iron golem: vines). Keep it to the most iconic one or two.
- **Faces only in the mob's own style:** if the mob's face is iconic, paint it the way the mob's texture does (creeper face, sniffer's mouth), never cartoon eyes and smiles.
- Before drawing, put the new egg next to 6-8 vanilla eggs at 12x (e.g. copper golem, iron golem, snow golem, allay, warden, creeper, blaze, sniffer from `build/mcsrc/26.3/vanilla/assets/minecraft/textures/item/`) and compare; check it in the hotbar and in hand in a client shot. 32x follows the same design in Classic Faithful 32x Jappa style.
