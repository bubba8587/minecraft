<!-- dte:B16 -->
<!-- covers: mods/*/src/main/resources/assets/*/textures/*, mods/*/src/main/resources/resourcepacks/*, resourcepacks/* -->
# Textures: 16x and 32x

We make our own textures for everything we add, in both resolutions. Faithful 32x (B16 textures16and32; owner 2026-12-03, back from Classic Faithful 32x Jappa, which was the reference from 2026-11-23) is the style reference for the 32x set, not a dependency: whether that pack covers our content is never a design consideration. Vanilla variants take their 32x from Faithful 32x's own sprites ("Faithful 32x sources" below), credited in the mod's `CREDITS.md`.

## The two sets

- Every custom texture exists twice: a **16x** version in vanilla style and a **32x** version in the style of Faithful 32x.
- Each 32x texture is exactly twice the width and height of its 16x twin, at the same path.
- **Animations and metadata:** a `.png.mcmeta` next to a 16x texture has a matching one next to its 32x twin; frame counts and timing match.

## Where they live

- **Mods:**
  - The 16x set is the mod's normal assets: `src/main/resources/assets/<modid>/textures/...`.
  - The 32x set lives at `src/main/resources/resourcepacks/<modid>_32x/` (own `pack.mcmeta`, same `assets/<modid>/textures/...` paths) but is left out of the jar: players get it from the combined pack "Bubba's Mods 32x" (section below).
  - Test runs register each as built-in pack `<modid>:<modid>_32x` (shared `Dev32xPacks`), so `-32x` screenshots work; mods themselves register nothing.
- **Resource pack projects:** `resourcepacks/<name>/` is the 16x pack and `resourcepacks/<name>-32x/` the 32x pack, released together.

## No scripted upscales (owner, 2026-12-03)

Every 32x texture is either Faithful 32x's own sprite for the matching vanilla piece, recoloured or edited, or drawn at 32x. A 32x is never a 16x scaled up by a script: no Scale2x, no `render32`, no `.resize(... * 2)`, no "double then bevel". They read as blurry or lumpy next to Faithful 32x and the owner has banned them.

- **Variant of a vanilla thing** (an item, block, particle or mob recoloured or tweaked): 32x = the Faithful 32x sprite, recoloured to our palette (outline and shading kept). Soul items, Soulfire Lava, the Soulfire Blaze and the Eye of the Soul work this way.
- **Something new:** drawn at 32x as its own grid, in Faithful 32x's style: modern vanilla's look at double resolution, the same shapes and palette as its 16x twin with finer shading and detail.
- `python3 tools/texcheck.py` (CI) fails on any upscale helper or resize-by-2 in a texture script. Its `UPSCALE_GRANDFATHERED` list (scripts allowed to upscale) is empty and stays empty; `pixelart.py` keeps no upscale helpers. A resize used only for a preview sheet ends its line with `# preview`.

## Checking

`python3 tools/texcheck.py` fails when:
- a 16x texture has no 32x twin;
- a twin is not exactly double size;
- a texture script scales a 16x up into a 32x ("No scripted upscales");
- the animation metadata doesn't match;
- an entity model gives two boxes of different sizes the same `texOffs` in one method ("Entity model boxes": a box's size sets where its faces sit on the sheet, so the second box reads pixels painted for the first and shows cut-off or see-through faces). Same-size boxes may share one.
- a block model uses `"shade"`, which 26.4 ignores (an unshaded face is now `"shade_direction_override": "up"`, as vanilla's plants do; without it a vertical face renders at 80%).

Projects with `internal=true` in `gradle.properties` (refmod) are skipped; their textures are placeholders.

### Generators match the art

`python3 tools/texgen-check.py` (CI quick checks, about a second) runs each texture generator in its `GENERATORS` list with every write caught in memory and fails when what it would write differs from the committed file (images pixel for pixel, models and other text byte for byte), so rerunning a generator never silently changes art. It also fails on an unseeded roll in a listed generator (`hash()` of a string, which Python salts per process; the module-level `random` functions; numpy's `default_rng()` with no seed): seed from the name instead (`zlib.crc32`, `random.Random(seed)`). After changing a generator, rerun it and commit its output with the change.

- **Listed:** the totem statues (`make_statue_textures.py --textures`), totem items, relic map shreds, Grave Talisman, Beginning Portal, chisel, Echo Sword, Warding, gems, Tether Golem, quartz shard, spun web, quartz tools and armor, Wanderite, lava bubbles and soot plumes, Soulfire Lava, lava fish; with `--slow`, the Beginning's sky (about 13 s) and the biome creepers (about 1 s).
- **Outside sources:** a listed generator may read only Faithful 32x (at the pin, below) and the vanilla client jar (`tools/vanilla_jar.py`), never `build/mcsrc`. The check never fetches (`FAITHFUL32_OFFLINE=1`, and it ignores `FAITHFUL32`) unless given `--fetch`. A generator whose source isn't on the machine is reported as skipped, not failed: CI has the jar from its Gradle cache but no Faithful cache, so there the Faithful-derived generators skip. The undying statue skips only its Faithful or vanilla-derived files, so its other statues are always checked.
- `--survey` tries every texture script in the repo and says which reproduce their files, to add more.
- **A hand-edited file** leaves its generator (above, "Editing by hand"), so it never shows as a difference.

## Credit

A project with Faithful-derived textures (Faithful 32x, or Classic Faithful for older art) has a `CREDITS.md` naming what was used and linking the pack's site (Faithful: https://faithfulpack.net); check that pack's license terms before release. Its player docs page and Modrinth listing carry the same credit.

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

## Faithful 32x sources

- **Loader:** `tools/faithful32.py` gives every texture script Faithful 32x's own sprites: from `FAITHFUL32=<zip or unpacked folder>` (the owner's copy), else the gitignored cache `build/faithful32/<pin>/`, else fetched from github.com/Faithful-Resource-Pack/Faithful-32x-Java at the pinned commit `PIN` into that cache (a file the pack lacks is remembered as `<file>.missing`). Paths are relative to `assets/minecraft/textures/`. Note: `Faithful-Pack/Default-Java` is Faithful's copy of plain vanilla (16x), not Faithful 32x. Vanilla's own sprites come from `tools/vanilla_jar.py`: the Minecraft client jar in Loom's cache under `$GRADLE_USER_HOME` (default `~/.gradle`), else this checkout's `.gradle/loom-cache/`.
- **The pin:** `PIN` in `tools/faithful32.py` is the Faithful 32x commit our 32x art is drawn from: `6cc1d0c0`, java-latest as of 2026-12-08. Faithful redrew `block/sulfur.png` the next day; the sulfur creeper drawn from the redraw was compared on a contact sheet and was no fix, so the committed one stays. Moving the pin is an art change: bump it, run `python3 tools/texgen-check.py --fetch --slow`, look at what differs, and rerun the generators whose new art you keep.
- **A variant or recolour of a vanilla item, block, particle or mob takes its 32x from Faithful 32x's texture for the matching vanilla piece, recoloured to our palette** (its pixels, outline and shading kept). Scripts with an exact shade table fail on any Faithful 32x shade they have no mapping for, so a pack update that adds a shade is caught on the next run.
- **Scripts reading Faithful 32x:** Reworked Mobs `make_captain_textures.py` (helm), `tools/gravestone-textures.py`, `make_soulfire_textures.py`, `make_eye_of_the_soul_textures.py`, `make_captain_egg_texture.py`, `make_captain_textures.py` (Soulfire Blaze), `make_boss_piglin_textures.py`, `make_zombified_boss_piglin_textures.py`, `tools/creeper-biome-textures.py`; World Tweaks `make_soulfire_lava_textures.py`, `make_lava_bubble_textures.py` (soot plumes), `make_{amethyst,scuttler,stoker}_golem_textures.py` (through `faithful_mat.py`: Faithful 32x material grain and egg silhouettes traced from the 16x); Reworked Mining `make_quartz_textures.py`; Extra Recipes `make_glider_textures.py`; Totems & Artifacts `make_statue_textures.py` (Undying), `make_echo_sword_textures.py`.
- **Classic Faithful 32x Jappa leftovers:** none; every script once drawn in that style (Totem of Warding, talismans, relics, statue plinth, totem icons) now draws its 32x as its own grid.
- **Credit:** a mod with Faithful-derived art has a `CREDITS.md` naming the pack, each derived file and its source, with links to https://faithfulpack.net and https://faithfulpack.net/license; `resourcepacks/bubbas_32x/CREDITS.md` carries all of them.
- **Faithful License v4 (Jul 31, 2026), `LICENSE.txt` in the Faithful 32x repo (Classic Faithful uses the same license):** allows use and modification in mods. Requires (1) clear credit in an obvious place (README/credits file/listing), (2) a visible link to https://faithfulpack.net, (3) naming the specific pack and content used, (4) using only what's needed, (5) shipping a copy of the license or a link to it with every distribution. Forbids paywalls, monetized download links, and taking donations for content mostly based on their work. **Before release:** the Modrinth listing and the player docs page of each mod with derived art need the same credit and links. Derived textures are not human-made by us, so they don't count toward B14's human-made bar.

## The combined pack "Bubba's Mods 32x" (B16, owner 2026-11-23)

The 32x set of every mod lives in the mod (`src/main/resources/resourcepacks/<modid>_32x/`, not in its jar) and ships to players as one pack, `resourcepacks/bubbas_32x`, placed above Faithful 32x. Its `CREDITS.md` carries every Faithful credit: keep it in sync with the mods' `CREDITS.md` when derived art changes. It goes to GitHub Releases, not Modrinth, until it meets B14 (agent-made or CF32J-derived art).

- New resource pack project `resourcepacks/bubbas_32x/` ("Bubba's Mods 32x"): `pack.mcmeta` (format 104/104 on 26.4, like every other resource pack), `VERSION` 0.1.0, `CREDITS.md` (merged Faithful credits of every mod, with the faithfulpack.net and license links), `README.md` (not shipped in the zip), and a `COMBINE` file.
- **No art is committed in `resourcepacks/bubbas_32x/`.** The art stays in each mod's `src/main/resources/resourcepacks/<modid>_32x/assets/` (generators and `tools/texcheck.py` unchanged). `COMBINE` lists globs (here `mods/*/src/main/resources/resourcepacks/*_32x`) whose `assets/` are merged when `tools/pack.py` checks or zips the pack. Internal and disabled mods are left out. A file path present in two sources fails the check ("in both X and Y"). A committed `assets/` folder in a combined pack also fails the check. The zip is written straight from the sources, so there is no generated copy to gitignore.
- `python3 tools/pack.py build bubbas_32x` -> `build/packs/resourcepacks/bubbas_32x-<VERSION>.zip`; check and build print the file count per source. First build: 82 files (pack.mcmeta, CREDITS.md, 80 assets: extra_recipes 2, infused_gems 4, reworked_mining 11, reworked_mobs 2, totems_artifacts 46, world_tweaks 15).
- Mods no longer register built-in 32x packs (registerBuiltinPack removed from the client entrypoints of Extra Recipes, Infused Gems, Reworked Mining, Reworked Mobs, Totems & Artifacts, World Tweaks). Extra Recipes' bundled datapack/resource pack registration (`bundled/...`) is untouched.
- `gradle/fabric-mod.gradle` excludes `resourcepacks/**` from every published mod's jar and sources jar (internal mods such as packcheck keep theirs). Dev and test runs still read `build/resources/main/resourcepacks/`.
- Test runs: new shared class `gradle/shared-gametest/java/io/github/bubba8587/shared/test/Dev32xPacks.java`, added as a `client` entrypoint to every published mod's generated gametest `fabric.mod.json` (in `processGametestResources`). It registers `<modid>:<modid>_32x` for each loaded mod that has `resourcepacks/<modid>_32x/pack.mcmeta`, with the same ids, so every existing `-32x` screenshot test works unchanged. Only test runs (gametest source set) load it; players never see these built-in packs.
- `mods/packcheck/build.gradle` skips combined packs (COMBINE file) when bundling `resourcepacks/*` as always-on packs. `tools/texcheck.py` skips combined packs (their textures are checked in the mods).
- `tools/new-mod.py`: new mods still get `resourcepacks/<modid>_32x/` (pack.mcmeta + empty textures folder) but an empty client entrypoint, no registerBuiltinPack.
- `tools/install-to-modrinth.ps1`: after installing the jars it builds the pack (`python`, falling back to `py -3`), removes older `bubbas_32x-*.zip` from the profile's `resourcepacks/` (nothing else), copies the new zip, and rewrites the `resourcePacks:` line of the profile's `options.txt`: drops old `bubbas_<mod>:bubbas_<mod>_32x` entries and old `file/bubbas_32x-*.zip` entries, then adds `file/bubbas_32x-<version>.zip` once, right after the last `file/Faithful...` or `file/CF32J...` entry (so it sits above the base 32x pack) or at the end. Skips the options edit (with a message) if Minecraft is running on the profile, or if there's no options.txt yet. `sync-minecraft-settings.ps1` already keeps the profile's resource pack lines, so it doesn't undo this. Tested on sample options files (idempotent); the script itself was not run.
- CI (`.github/workflows/build.yml`): the `pack-release` job publishes `bubbas_32x` (Bubba's Mods 32x) to GitHub Releases on a tag `bubbas_32x/v<version>`; tag forms and checks in `specs/releasing.md` "Pack releases".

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
