<!-- dte:B20 -->
# Compatibility with other mods

Our mods should work alongside the mods below (B20 compatList). The list is fluid: add, drop or re-rate a mod whenever the owner's setup or player habits change. Easy wins come first; anything deeper is tested with the mod loaded before a release of the project it touches.

Status words: **ok** (checked), **easy win** (small change, queued or done), **test** (needs a run with the mod loaded), **later**, **n/a** (nothing to do).

## The owner's mods (Modrinth profile "porp", 26.3)

| Mod | What it means for us | Status |
|---|---|---|
| Faithful 32x (resource pack) | Our 32x art matches its style (B16; since 2026-12-03, Classic Faithful 32x Jappa before) and ships as one pack, Bubba's Mods 32x, meant to sit above it. | ok |
| Mod Menu | Every mod has a name, player description, author, MIT licence and GitHub links, grouped under one "Bubba's Mods" parent; no icons yet (B14); config screens later. Bubba's Field Guide's pause-menu button sits left of Advancements, outside the button column and the icon row where Mod Menu adds its own. | ok (not yet seen in game) |
| Explorer's Compass | Dropped from the owner's setup (2026-11-23: the Totem of Seeking does its job). Our structures keep their names (`structure.<ns>.<path>`), which other locator mods read too. | n/a |
| Cristel Lib | Structure-spacing config library (used by Towns & Towers). Its auto config saves every mod's `structure_set` spacing, separation and salt to `config/cristellib/<modid>/structure_placement_config.json5` on first launch and applies that file on every launch after, so a changed spacing in a new jar never took effect (caught 2026-12-07: look-throughs kept the old spacing 5 after the jar moved to 11). **Our mods opt out** (3.1.13, read from its classes): every published mod ships `data/cristellib/auto_config/<modid>.json` with `disableAC` and `disableACScreen` true (`gradle/shared-main/resources/cristellib_auto_config.json`, added by `gradle/fabric-mod.gradle`). Cristel Lib reads that file from each mod's own jar (`ACInfoData`), adds the mod to `blacklistedMods` in `config/cristellib/auto_config_settings.json5` on the next launch, and then neither writes nor applies a placement config for it, so a saved copy from before the opt-out stops applying too. A player who wants Cristel Lib's spacing screen for our mods back lists the mod under `modOverrideWhitelist` in that file. `tools/install-to-modrinth.ps1` still deletes old `bubbas_*` folders there. Checked 2026-12-07 (World Tweaks client part `lava` with `-PextraMods=<cristellib jar>;<cloth-config jar>`): no `bubbas_*` folder under `build/run/clientGameTest/config/cristellib/`, and the five required mods (loaded as jars) are in `blacklistedMods`. The mod under test loads from build folders, whose paths Cristel Lib doesn't recognise, so it neither saves nor opts out there; as a jar it opts out like the others. | ok |
| Lithium | Rewrites vanilla code some of our mixins hook (spawning, pathfinding, entity lookups): the most likely real break. Checked (2026-12-03, `0.26.4+mc26.3`): Warding milestone suite (`totems`) and Reworked Mobs core suite (`mobs`) both pass. | ok |
| Sodium | Rendering: our custom renderers (spun webs, cocoons, gravestone text, statues, meters, beacon beams) must draw correctly. | test |
| Iris (shaders) | Custom rendering often breaks under shaders. Shader packs draw their own fog and ignore vanilla's fog list, reading Blindness from Iris's `blindness` value, so Phasing's blindness is fed into it (`client/mixin/IrisPhasingBlindnessMixin`, an optional mixin on Iris 1.11.7's `CommonUniforms.getBlindness`, applied only when Iris is loaded (`mixin/compat/CompatMixinPlugin`, also the client mixin config's plugin), so without Iris nothing is looked up or logged; it does nothing if Iris renames it). The Beginning sets a fixed sun and moon (`visual/sun_angle` 310, `visual/moon_angle` 130), which Iris reads for its sun, shadows and day, so packs light it from the east at 40° instead of a sun straight overhead (`specs/totems-artifacts/the-beginning.md`). Owner to confirm under a pack. | test |
| Voxy | Far-distance view: our code-built structures should appear in it. Voxy 0.2.20-beta crashed on world join in "mod testing" (2026-11-23): its `sodium.MixinDefaultChunkRenderer` found no target in Sodium 0.9.3 (a Voxy/Sodium version mismatch, none of our mods in the trace). Owner playtests without it for now. | blocked (Voxy vs Sodium) |
| Tectonic, Lithostitched | Taller, steeper terrain: our structures read ground height and skip steep ground, so they may be rarer or misplaced. Deep-sea fortresses (World Tweaks) are made for Tectonic's deeper seas (owner) and checked on a Tectonic server. Server load and camp tests checked (2026-12-03, Tectonic `3.1.0+beta2` + Lithostitched `2.0.6`): pass. | ok (server) |
| Lithostitched (terrain oracle) | Its clay-band hook on `NoiseBasedChunkGenerator.buildTerrain` reads `carverBiomeRegion.registryAccess()` without a null check; our terrain oracle builds terrain with no region, so it crashed the server (2026-11-23). Fixed: `mixin/compat/LithostitchedBandsMixin` (MixinSquared `@TargetHandler`, applied only when Lithostitched is loaded) hands its handler the server's registries (a plain static, since `buildTerrain` runs the fill on vanilla's background executor, where a thread-local set by our worker is empty; that broke it on 26.4); and a failed regeneration now counts as unknown terrain instead of crashing. Checked by client part `oracle` with `python3 tools/compat-test.py bubbas_reworked_mobs lithostitched --client=oracle`: 144 of 144 columns match (2026-12-10, Lithostitched `2.0.8-fabric-26.4`). | ok |
| Towns & Towers, Explorify | More structures: ours could land on theirs. Server load and camp tests checked (2026-12-03, Towns & Towers `1.13.13` + Cristel Lib `3.1.13` and Explorify `v1.6.6`): pass. | ok (server) |
| Xaero's Minimap and World Map | Our helper entities (webs, cocoons, displays) may show as radar dots. | later |
| Continuity, Visuality | Visual only. Visuality 0.7.15 (26.3) loads on 26.4 but its amethyst mixin fails; use 0.8.0+26.4. | n/a |
| AmbientSounds | Sound only. 6.3.11 (26.3) declares `>=26.3` but crashes on 26.4 (`Mth.clamp(double,double,double)` removed); disabled until a 26.4 build. A declared range is not proof a jar runs. | blocked (no 26.4 build) |
| Collective, CreativeCore, Cloth Config, Placeholder API, Silk, Fabric Language Kotlin, Villager Names, Status Effect Bars | Libraries or unrelated. | n/a |

## Widely used mods worth planning for

| Mod | What it means for us | Status |
|---|---|---|
| Jade / WTHIT | Every item, block, entity, effect, creative tab, enchantment, structure and item tag has an en_us name; the shared `NamesGameTest` keeps it so. | ok |
| EMI / JEI / REI | Vanilla-type recipes show on their own; our three special recipes (relic shreds, gem socketing, gem inversion) probably don't (see below). | test |
| Fabric convention tags (`c:`) | Tagged where a real tag fits (below). Infused Gems' gems are deliberately not `c:gems` (that would let other mods' recipes take them as diamonds). | ok |
| Distant Horizons | Like Voxy: structures in the far view. | test |
| FerriteCore, ModernFix, ImmediatelyFast, Entity Culling | Performance mods; Entity Culling can hide our block-entity renderers wrongly. FerriteCore `9.0.0` checked (2026-12-03) on Reworked Mobs core suite: pass. | ok (FerriteCore); test (client) |
| Terralith, YUNG's structures | Biome and structure mods: our biome tags and structure placement must cope with modded biomes. Terralith `2.6.5+26.3` checked (2026-12-03) on Reworked Mobs: pass. | ok (Terralith) |
| Easy Magic | Enchanting table menu hooks vs Infused Gems. Checked (2026-12-03, `26.3.1`): Infused Gems suite passes. | ok |
| Do a Barrel Roll | Elytra roll controls vs Extra Recipes Glider. Checked (2026-12-03, `3.8.5+26.3`): Extra Recipes milestone suite passes. | ok |
| Universal Graves | Death-drop grave creation vs Totem of Keeping. Caught bug (2026-12-03, `3.13.0+26.3`): Universal Graves injected before `Player.dropEquipment` and stripped inventory before Keeping ran. Fixed in `KeepingDeathSourceMixin` (`priority = 500` on `dropAllDeathLoot` short-circuits kept deaths); all 3 Keeping tests pass. World Tweaks' extra inventory rows: whether a grave takes the 18 extra slots is untested. | ok; inventory rows: test |
| Beyond Basic Beacons, Potion Beacons, Underground Beacons, Extended Beacon Range | Beacon mods vs Reworked Beacons (2026-12-03): `beyondbasicbeacons` replaces the vanilla beacon menu/screen and is declared in `breaks`; Underground Beacons (`1.3`) and Extended Beacon Range (`2.1.0`) pass Reworked Beacons' milestone suite; Potion Beacons (`26.3-1.0`) adds a separate block with no vanilla beacon mixins (its 26.3-1.0 build fails registry loading on its own). | ok |
| JourneyMap | Like Xaero's. | later |
| AppleSkin | Food HUD; nothing of ours changes food. | n/a |

## What the easy wins did (2026-11-23)

All seven published mods (`bubbas_extra_recipes`, `bubbas_infused_gems`, `bubbas_reworked_beacons`, `bubbas_reworked_mining`, `bubbas_reworked_mobs`, `bubbas_totems_artifacts`, `bubbas_world_tweaks`):

- `fabric.mod.json`: `contact` (homepage and sources `https://github.com/bubba8587/minecraft`, issues `.../issues`) and `custom.modmenu.parent` = `{ id: "bubbas_mods", name: "Bubba's Mods", description: ... }`. This is Mod Menu's "dummy parent" form: every mod carries the same definition, so the group shows whichever of our mods are installed. No badges (none fit: `library` and `deprecated` don't apply). Mod Menu is not in `depends` or `suggests`.
- New player descriptions (shown in Mod Menu):
  - Reworked Mining (was empty): "Mining gets a real progression curve: early tools are slow, deepslate is tough, and Efficiency and Unbreaking matter much more."
  - World Tweaks (was empty): "Small world touches: magma under lava makes bubbling lava and smoking lava geysers, and geysers lift you into the air."
  - Reworked Mobs (was "Part 1: undead lie dormant as blocks"): "Reworks Minecraft's mobs: dormant undead, giant spiders and nests, watcher creepers, cairn endermen, grabbing drowned, monster camps and more."
  - Others unchanged.
- Note: Reworked Mining, Reworked Mobs, Totems & Artifacts, Wander and World Tweaks name an `icon` file that doesn't exist yet (`assets/<modid>/icon.png`). Mod Menu shows its default icon. Left alone: that path is where a person-made icon goes (B14, `docs/art-todo.md`).

Names added:

- **Reworked Mobs** (through the datagen lang provider, `ModDataGenerator.EnglishLang`): structures Monster Camp, Crypt Yard, Nether Outpost, Trader Post, Ancient Fabricator; item tags `preferred_on_wake` "Weapons Woken Undead Prefer", `sleeper_harvest_tools` "Sleeper Harvest Tools".
- **Totems & Artifacts**: structure Relic Vault (one line at the top of `lang/en_us.json`).
- **Infused Gems**: item tags `socketable` "Socketable Gear", `socketable_armor` "Socketable Armor", `socketable_weapons` "Socketable Weapons", `not_socketable` "Not Socketable".
- Every entity and block already had a name (giant spider, nest spider, spider nest, spun web, silk cocoon, woken undead, sleepers, loot display, gravestone, totem statue, lava geyser).

`c:` tags added (only existing Fabric convention tags):

- **Reworked Mining**: `c:tools/mining_tool` += quartz pickaxe; `c:tools/melee_weapon` += quartz sword and axe (Fabric lists vanilla pickaxes, swords and axes there by name, not by tag, so ours had to be added). Quartz armor was already covered: `c:armors/humanoid` takes vanilla's armor slot tags, which the mod already fills.
- **Reworked Mobs**: `c:capturing_not_supported` and `c:teleporting_not_supported` += spider nest, spun web, silk cocoon (helper entities that mob-catching or teleporting mods shouldn't pick up).
- **World Tweaks**: the same two tags += lava geyser (a helper entity).
- Not tagged, and why:
  - Infused Gems' gems aren't `c:gems`: that tag means crafting-material gems (diamond, emerald), and other mods' recipes would then take a socketing gem as a diamond-like material.
  - Extra Recipes' Synthetic Diamond Ore is vanilla diamond ore, which already carries `c:ores/diamond`.
  - Totems: nothing fits.
  - No block `c:relocation_not_supported`: none of our blocks is multi-block.

### Recipe viewers

Our three special recipes (`bubbas_totems_artifacts:relic_shreds`, `bubbas_infused_gems:socket`, `bubbas_infused_gems:invert_gem`) are explained to recipe viewers without depending on any of them. Both viewers are declared in `fabric.mod.json` `suggests` and as `modrinth_optional=jei,emi` (`specs/releasing.md`). Our own Brewing Stand book shows every brewing recipe, inversion included ([world-tweaks/brewing-book.md](world-tweaks/brewing-book.md)).

- **JEI** (`jei_mod_plugin` entrypoints, compiled against `mezz.jei:jei-26.4-fabric-api:32.5.0.10` with `clientCompileOnly`, from the BlameJared maven declared in `gradle/fabric-mod.gradle`; Fabric only loads the entrypoint when JEI is installed):
  - `TotemsJeiPlugin`: an information page on the Relic Map Shred (combine shreds of one vault in any crafting grid or a Crafter).
  - `InfusedGemsJeiPlugin`: information pages on the gem (socketing at a Smithing Table, removing at a Grindstone, inversion at a Brewing Stand) and one brewing recipe showing a real inversion: `GemInversion.sampleInput()` (Speed, Infusion VI, strongest, Strength bonus, Hunger) with a Fermented Spider Eye, to `GemInversion.invert` of it.
- **EMI** reads JSON recipe additions only from the `emi` namespace (its `EmiDataLoader` skips every other namespace), so ours live at `assets/emi/recipe/additions/<modid>/`: `bubbas_totems_artifacts/relic_shreds.json`, `bubbas_infused_gems/socket_gem.json` and `invert_gem.json`, each an `emi:info` page using the same lang keys as JEI.
- **Both installed:** EMI only reads JEI plugins when JEI itself is installed (its JEMI bridge); there is no bridge for EMI alone. JEMI copies JEI's information pages, so with both our JEI plugins skip their information pages when `emi` is loaded and EMI's own JSON pages show them once. JEI's own overlay then lacks them (EMI is the one players see when both are in). JEMI doesn't copy brewing recipes into EMI's brewing category, so the inversion example shows only in JEI.
- Not run with either viewer yet (neither is in the owner's profile): `python3 tools/compat-test.py bubbas_infused_gems jei emi --client=<part>` is the check before release.

## Our own mods together

Bubba's mods are built and tested as one set (B22 oneModSet): a mod that uses another of ours requires it (`fabric.mod.json` `depends`), and its game tests run with every mod it requires loaded. No optional links. Who requires whom: [build, Our mods as dependencies](build.md#our-mods-as-dependencies).

## Testing with other mods loaded

`-PextraMods=<jar>[;<jar>...]` loads other mods' jars into a mod's dev runs (game tests and client tests) through `fabric.addMods`, next to Stormie's Spiders (`gradle/stormies-spiders.gradle`; Reworked Mobs and runs that load it). `python3 tools/compat-test.py <mod> <slug> [slug...] [--milestone] [--filter=<sel>] [--client=<parts>]` fetches Fabric builds for our Minecraft version and their required Modrinth dependencies into `build/compat-mods/` (`tools/modrinth_fetch.py`, shared with `tools/probe.py`) and runs the target mod's tests against them. Client part `oracle` (Reworked Mobs) checks the terrain oracle on a normal world.

## Open

- **Locator mods and our structures:** any locator mod could point straight at a Relic Vault (skipping the relic map hunt) or at crypt yards, camps and trader posts. Tagging a structure `c:hidden_from_locator_selection` hides it. Not urgent now that the owner doesn't use Explorer's Compass; decide before a release.
