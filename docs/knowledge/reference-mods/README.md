<!-- dte:A2,A1 -->
# Reference mods, datapacks and tools (prior art map)

Scope: open-source Fabric mods and datapacks that already run on 26.x, chosen as real-world examples of each modding system, plus the dev tools to use instead of writing our own and a list of ideas that are already taken. Verified 2026-11-14 against MC 26.3. Method: Modrinth API v2 (`/v2/project/<slug>` for license and source; `/v2/project/<slug>/version?loaders=["fabric"]&game_versions=["26.3"]` for a real Fabric 26.3 file), `git ls-remote` for branches, and shallow clones (`--depth 1 --filter=blob:limit=150k`) of each branch to confirm the MC version in its build files and that every file path below exists. Anything not checked this way is marked UNVERIFIED.

Companion files: `../libraries/README.md` covers libraries you depend on (GeckoLib, YACL, Cloth, Polymer as a dependency, and so on). This file covers mods you read. `tools/prior-art.py "<idea>"` searches Modrinth for duplicates (CLAUDE.md B8).

## Parts

- [mods-blocks-machines-entities.md](mods-blocks-machines-entities.md): Custom blocks, block entities, GUIs and menus; machines and item/fluid/energy transfer; custom entities, mob AI, renderers; GeckoLib-animated entities.
- [mods-items-enchantments-worldgen.md](mods-items-enchantments-worldgen.md): Items, tools and armor with data components; enchantments and data-driven content from a mod; biomes, features, structures, dimensions.
- [mods-networking-config-client.md](mods-networking-config-client.md): Networking-heavy mods, config screens, HUD overlays and client-only QoL, shaders and rendering-heavy mods.
- [mods-server-commands-inventory.md](mods-server-commands-inventory.md): Server-side-only mods (Polymer), commands and admin utilities, inventory/storage/backpacks, REI/JEI plugins.
- [mods-mixins-datagen-multiversion.md](mods-mixins-datagen-multiversion.md): Mixin-heavy gameplay tweaks, datagen-heavy mods, multiloader and multiversion setups (Stonecutter).
- [datapacks.md](datapacks.md): Datapack side: well-made open-source datapacks on 26.3, datapack libraries and conventions.
- [dev-tools.md](dev-tools.md): Dev tools to use instead of writing our own.
- [saturated-ideas.md](saturated-ideas.md): Saturated ideas: the leading 26.3 projects in areas that are already taken.

## How to use this file

### Reading a reference mod cheaply

```bash
# blobs under 150 KB only (skips textures), sparse checkout of source files only
git clone -q --depth 1 --filter=blob:limit=150k --sparse -b <branch> https://github.com/<owner>/<repo> /tmp/.../scratchpad/ref/<repo>
cd /tmp/.../scratchpad/ref/<repo> && git sparse-checkout set --no-cone '*.java' '*.kt' '*.kts' '*.gradle' '*.toml' '*.properties' 'fabric.mod.json' '*mixins.json'
```
- Clone the branch named below, not the default branch. Many repos keep an old version as `HEAD`: TerraBlender's `HEAD` is 26.3, but Farmer's Delight Refabricated's is `fabric/1.21.1-3.0.0`, AppleSkin's is `1.16-forge`, Iris's is `26.1` and Tom's Storage's `master` is 1.21.1.
- `git grep` on a `--filter=blob:none` clone fetches each blob one by one and is very slow. Use `blob:limit` with a sparse checkout, then plain `grep -r`.
- Each mod's own classes still use its own names (Tech Reborn has `BuiltScreenHandler`, for example). Only `net.minecraft.*` and `net.fabricmc.*` imports tell you the 26.3 names, and you should still check those against `/tmp/claude-0/mcsrc`.

### What a license lets us do

Reading and learning from any public source is fine. Copying code is a separate question:

| License (code) | Copy code into our mod? | Obligations |
|---|---|---|
| MIT, BSD-3-Clause, Apache-2.0, Unlicense, ISC/0BSD-style (Lantern Load) | Yes | Keep the copyright and license notice (Apache: also state your changes and keep any NOTICE file). Unlicense and ISC-style need nothing, but credit anyway. |
| MPL-2.0 | Yes, file by file | Copied files stay MPL-2.0 with their header. The rest of our mod can use any license. |
| LGPL-3.0 / LGPL-2.1 | Only if the copied code stays LGPL | Practical rule: depend on it as a library, or keep copied files under LGPL in a clearly marked package. Never paste it into an MIT-licensed file. |
| GPL-3.0, AGPL-3.0 | Only if our whole mod is GPL/AGPL-compatible | Copying turns the whole mod GPL (AGPL adds network-use terms). Read only, unless the owner picks GPL. |
| CC-BY-NC-SA, CC-BY-NC-ND, Polyform Shield, "Protective"/custom, ARR (source-available) | No | Read to learn patterns, never copy, never ship assets. |

Our repo `LICENSE` is empty: the `license` inbox item is still open. Until it is decided, treat only MIT, BSD, Apache, Unlicense, ISC and MPL code as copyable.

**Assets are often licensed separately and more strictly.** Mutant Monsters, Easy Anvils and Air Hop ship `LICENSE-ASSETS.md` (ARR) next to code under MPL or AGPL. BetterEnd ships `LICENSE.ASSETS`. Never copy textures, models or sounds unless the asset license allows it.

**Modrinth and the repo can disagree. Trust the repo's LICENSE file, and if there isn't one, assume "read only".** Mismatches found:
- Sit!: Modrinth says LGPL-3.0, but the 26.3 branch `master` has no LICENSE file.
- Mythic Upgrades: Modrinth says MIT, but there is no LICENSE file on `26.3-dev`.
- Traveler's Backpack: Modrinth says LGPL-3.0, but there is no LICENSE file on `26.1-fabric`.
- Mutant Monsters: Modrinth says AGPL-3.0, and so does `LICENSE.md`, but the assets are ARR.
- Enchancement: the repo `LICENSE` says "All Rights Reserved", so the source is readable but not reusable.

## Unverified or not inspected

- Not cloned, so no file paths: Tweakeroo, MiniHUD, Mouse Tweaks, GOML, Do a Barrel Roll (Codeberg), Plasmo Voice MC modules, Entity Model Features, Carry On beyond the platform helper.
- Carpet paths were checked on `master` (26.4 snapshot), not on tag `v26.3`.
- The GeckoLib Blockbench plugin version for 26.x, the Smithed download and Weld locations, the Hopo packs' source repos, explicit 26.3 support in PackSquash and bolt.
- Download counts and versions change daily. Re-run `tools/prior-art.py` before acting on `saturated-ideas.md`.
