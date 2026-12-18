<!-- dte:A3 -->
<!-- covers: mods/postershots/*, tools/posters/* -->
# Promo posters (spec)

Shareable images of the mods (social posts, friends), made from real in-game shots. Not for Modrinth or project pages: B14 keeps AI-made images off those.

What the posters may and may not say: `specs/copy-strings.md`.

## Poster camera (`mods/postershots`)

An internal client game test (never published, `internal=true`). It opens a copy of the natural test world (`testworlds/bubba-natural-world`, built by `tools/build-naturalworld.py`) with all seven mods loaded, then waits for scene scripts instead of running a fixed tour.

- **Start:** `tools/posters/camera.sh` (runs `./gradlew :postershots:runClientGameTest -PclientTests=posters` under Xvfb). It never runs in milestone or CI runs: it skips itself unless `posters` is named.
- **Send scenes:** `python3 tools/posters/shoot.py scene.txt [...]` copies each script into `mods/postershots/build/run/posters/queue/`, waits for it and prints its log.
  - `--quit` saves the world and stops the camera.
  - Shots land in `mods/postershots/build/run/posters/shots/<name>.png` (1920x1080).
  - A file named `abort` dropped in the queue stops the running script.
- **World:** the copy in the run's `saves/poster-world` is kept between camera restarts, so scenes built in one session stay. `-Dbubba.posters.fresh=true`, or deleting the folder, starts again from the pristine world.
- **Speed:**
  - Xvfb has no sRGB-capable GLX visual, so the game would fall back to its Vulkan backend on llvmpipe, at about 10 minutes per shot (mostly spent destroying buffer views). `GlBackendMixin` (test source set only) stops the camera asking for an sRGB framebuffer, so it gets the OpenGL backend instead: a shot takes a few seconds, with unchanged colours.
  - The waiting window is 320x180 and frames are uncapped, because the server ticks in step with client frames during a client game test.
- **Render settings:** Fabulous preset, render distance 8 (scripts raise it with `render`), HUD hidden, spectator, time and weather frozen, no mob spawning.

### Scene script steps

One step per line; `#` starts a comment. `$NAME` is replaced by a variable first, and numbers may be sums (`$Px+3`, `118-1`).

| Step | What it does |
|---|---|
| `/command` | runs a server command in the current dimension |
| `run x y z command` | runs a command positioned there (`y` may be `g`, `g+N`: the surface there) |
| `shot name ex ey ez tx ty tz` | camera eye at e, looking at t; waits for chunks; screenshot |
| `orbit name tx ty tz dist up yaw,yaw...` | shots round a target (yaw 0 = camera south of it) |
| `pose ...` / `snap name` | like `shot`, split in two |
| `burst name count every` | quick shots without waiting for chunks (particles, geysers) |
| `place x y z yaw pitch` | puts the player's feet there (loads the area before building) |
| `chest name x y z [slot...]` | opens a container, screenshots it, then once per hovered slot (tooltips) |
| `let N x z [+off]`, `set N v`, `entity N tag` | variables: surface height, a number, a tagged entity's position (`Nx Ny Nz`) |
| `yard N x z seed w d state wealth` | builds a crypt yard (`Ngx..` gate, `Nvx..` vault) |
| `watch creeperTag targetTag` | that creeper watches that entity (Reworked Mobs) |
| `erupt x y z` | a lava geyser erupts there now (World Tweaks) |
| `findlava N x z r` | the most open lava surface near there (Nether) |
| `dim`, `render`, `fov`, `gui`, `window`, `view`, `hud`, `fly`, `wait`, `settle`, `chunkwait` | settings and waits |

Commands only work where chunks are loaded, so a scene starts with `place` near its spot and a `wait`.

Scene scripts used for the current posters are kept in `tools/posters/scenes/` (they ran against `saves/poster-world`, so coordinates are that world's). Lessons:
- **Mobs face the camera (owner):** summon posed mobs with `NoAI:1b` and a `Rotation` yaw pointing at the camera (yaw = atan2(-(camX-x), camZ-z) in degrees); `/tp ... facing` turns the head but not the body of a NoAI mob. Give held items with `/item replace entity ... weapon.mainhand` (summon `equipment` doesn't stick on woken undead).
- **Find real features, don't build fakes (owner):** a natural spider nest is found from its hanging `bubbas_reworked_mobs:nest_spider` (`execute at @p run tag @e[type=...,sort=nearest,limit=1] add x`, then `entity N x`). Never `execute as @e[...] run tp @s ~ ~ ~` without `at @s`: it moves every match to the command's origin.
- **Light dark places with invisible light blocks** (`fill ... minecraft:light[level=11] replace minecraft:air`); night vision alone is too dim in caves. Light blocks aren't air, so add them after anything that measures open space (the spider nest command).
- Sleepers are blocks with gear in `Items` (slot 0 main hand, 1 off hand, 2-5 head to feet); beacon items go in `bubbas_reworked_beacons:item`; `upside_down=true` hangs a beacon.
- `grab drownedTag victimTag` makes a drowned grab now (the AI won't while the camera stares at it); `attack`/`release` hold the attack key, for mid-break shots in survival (switch back to spectator after). In survival, keep away from spider nests: a nest cocoons the camera.
- Large camps only sometimes roll a skull rock (1 in 3, by seed): build a few seeds and look from above. Upright gravestones need a kept yard. Clear stray natural trees out of a hero subject (`fill ... air replace <log/leaves>`).
- The camera's `poster-world` is kept between camera restarts (`gradle/fabric-mod.gradle` skips it when clearing client saves).
- Photos are cropped tight to the subject in `make.py` (`photo_kw={"crop": (...)}` in 1920x1080 pixels).
- **Screens as pictures:** `chest name x y z` opens any block with a menu (brewing stand, beacon, blast furnace) and shoots it; the player must be within reach or the screen closes at once. Fill the block first with `/data merge block` (brewing stand: `BrewTime` counts down from `total_brew_time` 400; a finished gem in a beacon: `{id:"bubbas_infused_gems:gem",components:{"bubbas_infused_gems:gem":{effect,infusion,tier,main,other}}}`). Screens go on posters with `image=` (fitted whole), not `photo=` (which crops to 16:9). A staged screen shows only a real recipe and nothing the copy spec's "Not allowed" names (the blast furnace: diorite to 4 Quartz Shards, mod only; never to Nether Quartz).
- **Peeking creepers:** a NoAI creeper is placed by hand so the wall edge splits its face; work out the camera ray past the corner first (`creeper-wall.txt`).
- **Kill dropped items** after clearing old posed mobs (`/kill @e[type=minecraft:item,...]`), or their loot floats in the next shot. `/locate structure #minecraft:village` and a top-down `shot` help find a real building fast; `execute if block` probes give exact wall lines.
- The Nether lava sea's fog is strong red: keep the camera within about 8 blocks of a geyser and low over the lava so the smoke and bubbles read (`geyser-wide.txt`).

## Drawing (`tools/posters/`)

- `design.py`:
  - the Minecraft font, straight from the game jar's `font/ascii.png`;
  - logo titles where each font pixel is a bevelled block of a vanilla block texture, extruded and outlined;
  - vanilla tooltips, buttons, hotbar and slots (splash text exists but posters never use it: `specs/copy-strings.md`);
  - `tooltip_crop`: cuts a real tooltip out of a chest screenshot (it finds the purple border lines) and redraws a clean frame;
  - framed photos, fades and block-textured backgrounds.
- `icons.py`: cuts exact 16x16 item icons (gems with their real tints, totems, quartz gear...) out of the camera's chest screenshots into `build/posters/icons/`.
- `copytext.py`: every poster line comes from `specs/copy-strings.md` ("Allowed" bullets), looked up by a short key unique within the mod's section (`line(mod, key)`), so the wording is always the owner's. `python3 tools/posters/copytext.py` (in `tools/ci-checks.sh`) checks every card key in `make.py` still finds exactly one allowed string, so removing or rewording a line in the copy spec fails CI rather than a poster run. A `[Requires ...]` note is split off and drawn under the string in aqua; a `[Coming in 26.4]:` tag is drawn in gold above it. No other text goes on a poster (no blurbs, subtitles, headers or footers).
- `make.py`: the posters themselves, `python3 tools/posters/make.py [name...]` writes `build/posters/<name>.png` (1080x1350; the story overview is 1080x1920). Shots are named by the scene scripts that made them.
  - The **card** layout (`cards`): hero shot with the block-letter title on its seam, then one dark card per string, with a framed photo, a fitted image (a cut-out tooltip) or item slots on the left. `layout_cards` gives each card the height its text needs at Minecraft-font scale 3 (side by side, or text under the icons when that's shorter) and shares out the rest; only if the cards can't fit does it drop the costliest ones to scale 2, and it prints a warning. When that happens, split the poster rather than accept small text.
  - Posters: title, three Reworked Mobs (graveyards, world, creatures), two Totems & Artifacts, two Infused Gems, Reworked Beacons, Reworked Mining, World Tweaks, Extra Recipes, and the story overview.
- `layouts.py`: older `hero` and `mosaic` layouts (unused now).
- `sheet.py`: a contact sheet of shots for picking: `python3 tools/posters/sheet.py out.png "glob[,glob]" [cols]`.

Everything is built from vanilla textures, the mods' own textures and in-game screenshots; no 32x textures.

## Field guides (`tools/posters/guides.py`)

The spreads are pages of one book; its running order, page openings, links between pages and how an incomplete book is judged: [field-guide.md](field-guide.md).

Two-page spreads in the spirit of TUNIC's instruction booklet, pages of one book whose running order and page numbers live in `book.py` ([field-guide.md](field-guide.md)). Agent-made images: for social posts and friends, never on Modrinth or project pages (B14).

- **Build:** `python3 tools/posters/guides.py [name ...] [--no-renders]` (about 4 minutes for all, half of it the Boss Piglin poses; one spread with `--no-renders` about 15 s; `--list` names them) renders the 3D models and blocks, then each spread, into `build/posters/*_poster.png` (named by subject, e.g. `totems` writes `totems_artifacts_poster.png`) (3840x2480). It needs Chrome or Chromium (`model3d/browser.py` finds one; `CHROME=` overrides).
- **Made to be pored over, not summarised** (owner, 2026-12-17: "dense, meaningful... not just telling you things outright"). Each spread layers what TUNIC's manual layers: pictures that teach a verb in sequence; small exact details that only make sense after playing (a figure's pose is the animation's own, the strip it records is the strip it sings, a number in a corner); secrets only where the game really has something to discover (owner: relic vaults, runes, totems, bosses, Soulfire are; the Amethyst Golem is just a curious little friend, so its page teaches warmly and invents no mystery); dense cipher lines in every panel, true to whoever decodes them, with [KEY WORDS] left in plain English as TUNIC does (`cipher()` in `tunic_amethyst.py`); a short plain-English creature blurb in typewriter type, in the manual's own voice: present tense, dry, a noun phrase then a flat statement (its Rudeling: "Ghost of a soldier who has forgotten why they fight. Follows orders but has no soul."; ours: "Golem of amethyst that copies any note block tune. Knows one song but never tires of it."). Every line of a blurb states something a player will see, plainly, and puts a describing word before its noun rather than a phrase after it (owner: "nearby furnaces", not "the furnaces near it"; "underground", not "under the ground"), cipher lines too; no quips or aphorisms written for their own sake (owner: "Never burns a log it could cook" was struck). The blurb card is optional (owner): leave it out when its line isn't strong; a weak caption costs more than an empty corner. No pen marks drawn with flat shapes (owner): an owner's mark is real handwriting (the font) or nothing, until a true ink-pen effect exists. Panels vary in size and frame; figures may break out of them. Nothing irrelevant: one way to build it, not every variant (owner: no dispenser, no jack o'lantern on the Amethyst page).
- **Printed, up close:** `guidebook.print_finish` screens each finished spread as CMYK halftone dots (C 15, M 75, Y 0, K 45 degrees, no ink where there's no colour), blended with the image so pixel art keeps its detail, on a warm paper cast with a faint canvas weave and grain, as the manual's own pages look under a loupe.
- **Compare against the real manual every iteration** (owner): `python3 tools/posters/tunic_compare.py <name> [--pages 26-27 22-23]` lays the spread above real TUNIC spreads; look at both in the same turn before calling a spread better. The manual's pages are fetched from the TUNIC wiki into gitignored `build/posters/tunic_ref/`, for comparison only: TUNIC's art is never committed or published. The Amethyst Golem spread set the standard and every spread is built to it; the others share `guidekit.py` (theme, cipher, cards, stand-on-block, spread assembly and print finish), and the Amethyst spread still carries its own copies.
- **Every claim is true in the mod.** Each picture, number and arrow is checked against the spec and code before it ships, as the 2026-12-17 audit did (wrong health, an emerald base gem, a blaze shield the Wither Captain doesn't have, a mixed-size shred combine, 19 of 20 Wander sites). Health shows as hearts (health / 2).
- **Pictures teach; words are a cipher.** Headings and captions are real English in Minecraft's enchanting-table alphabet (`_sga_img_tag`), decodable like TUNIC's script but never needed: the pictures carry the teaching, a verb at a time, in sequence. Latin text is only numbers and short labels.
- **Real game art.** Mobs, golems and blocks are 3D renders of the real models and textures (`model3d/`): entity models from the mod's Java model classes, vanilla blocks from the game jar's own block models (`model3d/block_model.py`: every element, per-face UV and rotation). Nothing invented to stand in for a game object. The viewer (`model3d/viewer.html`) insets UVs by a fraction of a texel, so faces on a wide atlas keep every pixel. Its default lighting turns each normal by triangle winding, and the boxes are wound so up-facing faces come out dim (lit from below); a job with `camNormals: true` turns each normal toward the camera instead and lights from above (the Glider uses it). The default is kept until every spread is re-rendered together.
- **A previous owner's notes** (`guidebook.py`), kept to a bare minimum (owner): at most one or two a spread, and mostly questions, as TUNIC's are, pointing at something true without spelling it out ("two golems, same song...?"). Each spread lists them as `NOTES`, and every note carries the spec line that makes it true (`source`, required); `python3 tools/posters/guides.py --notes` prints them all for review. Blue ballpoint, pale gel ink on dark pages, in a handwriting font bundled under its own licence in `assets/fonts/` (embedded, so every machine renders the same).
- **Floors and planes** drawn in SVG never sit under a 3D render they can't match in angle; a render stands on its own block or on nothing.
- **Build the right spread, then fit it to the book** (owner). First make the spread right for its subject alone: true, dense, its strongest pictures. Only then fit it: the opening the running order names, its link halves, its three states ([field-guide.md](field-guide.md)).
- **Show the subject, recognisably.** A splash or hero must show the thing the page is about so a stranger can tell what it is: the dead seen only as trousers end-on are not "The Sleeping Dead". Nothing floats: feet, seats and bases meet their floor at the camera's angle.
- **Poses and places as the game makes them.** Draw a mob in the pose and spot the game puts it there, from the structure code: crypt dead lie in niches, feet to the aisle; only relic-vault guards sit; no woken zombie stands in a crypt hall for effect.
- **Draw the typical case, not the best.** Where an effect scales (a gem's strength, a chance), the picture shows its usual result (a Silence gem drops some steps, not all) unless it says otherwise.
- **A link's two halves match exactly.** Same item, same size, same state on both pages; when one half is corrected, its partner is changed to match in the same pass.
- **Look at the reference two pages at a time,** at a readable size; a many-page contact sheet is only for checking banner counts, never for judging design.
- **Leave things missing** (owner, 2026-12-18): a spread can be too complete. TUNIC prints "???" in its own tables, shows a secret's shape without the secret, and leaves the rest to play; a drop table, every odd, or every source answers what the reader hasn't asked yet and gives them no reason to go and look. Runes over English is not the same thing: a ciphered table is still a complete table. Keep the numbers that teach a choice (noise per action, damage next to vanilla's, what beats what) and the one surprising number; cut catalogues (full loot lists, every percentage, every place it's found) to a few items and a gap, a "???", or nothing. Complete tables belong where completeness is the point (the checklists, the relic names), not on a creature's or a place's page.
- **Somebody put this book together** (owner, 2026-12-18). The book reads as gathered by a previous owner who saw some things up close, glimpsed others and never met the rest, so how a thing is drawn and named says how well they knew it. Seen up close: a full render with its name. Glimpsed: a sketched outline traced from the real geometry (a pencil line from the render's own edges, never a flat-shape doodle: `guidekit.sketch(render, faint=, weight=)`; a flat sprite such as an item or a banner through `guidekit.sketch_sprite`), no texture. Never learned: no name, or "?". Their own nickname for something: the name in quotes, sometimes with "?" ("LEANING"?). Unevenness is the point: within one set, a few are rendered and named, some sketched, some unnamed. This works alongside "Leave things missing" and the previous owner's notes.
