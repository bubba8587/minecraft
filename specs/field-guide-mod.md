<!-- dte:A3,B22 -->
<!-- covers: mods/bubbas_field_guide/* -->
# Bubba's Field Guide (spec)

**Status: phase 1 built (2026-12-18).** Mod id `bubbas_field_guide`. The field guide ([field-guide.md](field-guide.md)) as an in-game book: a red book button on the pause menu opens it on a two-page spread of the real page art, and each page unlocks the first time the player meets what it shows. Until then a page is blank paper with only its number, TUNIC's way. It requires every other Bubba's mod (B22 oneModSet): the pages are about all of them.

## Owner's rules

- "Add a book button to the Pause menu and start wiring up granting book pages for the relevant actions. Not necessarily tied to advancements but can be. Can just recolour the recipe book to red." (2026-12-18): the button is vanilla's recipe book button with the book turned red; pages unlock from advancements, ours and new criteria-only ones.
- From [field-guide.md](field-guide.md) "In-game book": each page stands alone, a link's half is the locked view, unlocks follow play, the Beginning's pages come last.

## How it works

### Pause button

- `client/PauseButton`, added with Fabric API's `ScreenEvents.AFTER_INIT` (no mixin) to vanilla's `PauseScreen` when it shows its menu (not the F3+Esc "paused" view).
- Placed just left of the Advancements button, vertically centered on it, `BUTTON_GAP` (4, vanilla's pause-menu spacing) away, like the recipe book beside the inventory. The column of vanilla buttons, the icon row under it (friends, players, bugs, feedback) and anything Mod Menu adds to that row stay clear. No Advancements button, no book button.
- An `ImageButton` of the recipe book's size (20 x 18) with tooltip "Field Guide". Sprites `bubbas_field_guide:field_guide/button` and `button_highlighted`: vanilla's `recipe_book/button` (16x) and Faithful 32x's (32x) with the green book turned red (`tools-local/make_button_textures.py`: each green pixel keeps its brightness, saturation x1.45 and value x0.9 at hue 0, so it reads leather red, not salmon). `docs/art-todo.md` has the rows.

### New-page cue

- **Pip:** while any open page hasn't been seen in the book, the pause button shows a small red dot (`field_guide/new_page`, 7 x 7 GUI pixels, `PIP_SIZE`) over its top-right corner, hanging `PIP_OVERHANG` 2 past it; opening the book (and closing it) marks every open page seen. A world whose book was never opened shows it for the always-open pages, pointing new players at the book. Art: agent-drawn in vanilla's notification reds, 16x and its own 32x (`tools-local/make_pip_textures.py`, `docs/art-todo.md`).
- **Memory** (`client/NewPages`, `book/SeenPages`): client-only, in `config/bubbas_field_guide_seen_pages.json`, per world (singleplayer: the save folder's name) or server (its address); pages are named by subject and side, so a renumbered book keeps them.
- **Sound:** the first time a page opens in play, vanilla's book page-turn plays once (UI sound, volume `NEW_PAGE_VOLUME` 0.5, half the book's own turn), whatever the screen. A client mixin at the end of `ClientAdvancements.update` compares open pages before and after; a reset update (joining, `/reload`) only notes what's open, so pages you already have stay quiet.

### Key

- `client/OpenKey`: "Open Field Guide", default **B** (free in vanilla; B for book), in its own "Bubba's Field Guide" category of the Controls list. Registered with Fabric API's `KeyMappingHelper` (26.4's name for `KeyBindingHelper`) and read in `ClientTickEvents.END_CLIENT_TICK`, as vanilla reads L for Advancements.
- In play (no screen open) it opens the book at the spread last read; closing goes back to play. Pressed with the book open it closes it, as L closes the Advancements screen.

### The book screen

- `client/FieldGuideScreen`: the spread (an even page on the left, the odd one after on the right), the page numbers between two arrows under it (vanilla's recipe book page arrows), and the in-world blurred background. Opens at the spread last read this session; closing returns to where it was opened from (the pause menu, or play when opened by the key). A pause screen: a singleplayer game stops under it.
- **Turning:** the arrows, Left/Right, A/D, Page Up/Page Down, or the mouse wheel; vanilla's page-turn sound. An arrow hides at the first or last spread.
- **Size** (`book/PageFit`, unit-tested in `PageFitTest`): laid out in screen pixels, not GUI pixels. Full room is the window less `SIDE_MARGIN` 8, `HEADER` 8 and `FOOTER` 26 GUI pixels; tight room keeps only `TIGHT_FOOTER` 20 (the 17-tall arrows) and no header. If a whole multiple (1x, 2x...) fits in tight room and is at least `CRISP_SHARE` 0.8 of the size that fits in full room, the pages draw at that multiple, every art pixel a square of screen pixels (nearest-neighbor), and the header gives way first, in step with the footer. Otherwise they fit full room smoothly: shrunk with mipmaps (`PAGE_MIP_LEVELS` 3) so the halftone doesn't shimmer, or enlarged with linear filtering (our own sampler on vanilla's `SamplerCache`). The arrows and page numbers center in the room actually left under the spread, at most `FOOTER`.

| Screen | Auto GUI scale | Pages (1024 x 1312) | Spread's share of the width |
|---|---|---|---|
| 1280 x 720 | 3 | 0.471, smooth | 75% |
| 1920 x 1080 | 4 | 0.720, smooth | 77% |
| 2560 x 1440 | 6 (and 1-5) | **1.0, pixel for pixel** (top 4 px, arrows in 20 GUI px; at scale 4: top 27 px, 25 GUI px) | 80% |
| 3840 x 2160 | 9 | 1.413, smooth (1x would fill 53%) | 75% |
| 5120 x 2880 | 12 | 2.0, crisp | 80% |
| 7680 x 4320 | 18 | 3.0, crisp | 80% |

  Checked in the client part: the 1440p screenshot matches p.2's art pixel for pixel.
- **A locked page** is the book's own locked look (`tools/posters/book.py` `locked_page`): flat paper `#E2DCCE`, its number in `#969084`, centered, 1/30 of the page tall, 60/2344 of the page up from the bottom. The colors come from `pages.json`.
- **Page art** loads when first shown and is let go when the book closes (`TextureManager.release`), so the 57 pages never all sit in video memory.

### Page art

- `python3 tools/posters/book.py export-mod` crops each built spread's two pages (`page_images`) from `build/posters/<out>_poster.png`, scales them to 1024 x 1312 (Lanczos), reduces them to a 256-colour palette (fast octree, Floyd-Steinberg dither) and writes `assets/bubbas_field_guide/field_guide/pages/pNN.png`, plus `field_guide/pages.json` (page size, locked colours, and per page: number, texture, subject, what it holds, the running order's unlock words). Pages whose bytes didn't change are left alone, so a rerun only touches git for pages that really changed; pages no longer built are deleted. Pass `--only <subject ...>` to update a subset without discarding untouched committed pages.
- **Size, measured 2026-12-18:** 54 pages, 26.5 MB (about 0.5 MB a page). The owner found 704 x 896 at 64 colours too compressed (colours shifted: pink pigs went brown, flames dulled). Tried on the same pages: full colour at 1024 tall 2.6 MB a page; 256 colours median cut, no dither, still shifted hues; 256 colours median cut dithered 1.0 MB; 256 colours fast octree dithered 0.67 MB, next to full colour by eye. 1024 x 1312 (multiples of 16, for mipmaps) is pixel for pixel at 1440p.
- **Missing pages:** a page not built is not in the index. Its spread still shows when its partner is built, with the missing half drawn locked; a spread with neither page built is skipped. Today 57 pages (2-59) are built; p.49, the page facing the weathered gates, is missing on purpose (a fourth gate's page).
- The art is agent-made (the posters): fine inside the mod, never on a Modrinth or project page (B14).

### Unlocks

- `field_guide/unlocks.json` (hand-written): per subject of the running order, its `left` and `right` page, each `"always"`, a list of advancement ids (any one opens it), or `{"any": [...], "count": n}`. Keyed by subject, not page number, so a spread put into the book renumbers the pages without touching the unlocks; `PageIndex.number(subject, right)` finds a page wherever it is, and the tests look pages up that way. The table, with what each page holds and the running order's words, is in [field-guide.md](field-guide.md#in-game-book) (from the report).
- **Always open:** the contents and the old-book page (pp.2-3) and the memo (pp.58-59).
- **Our existing advancements** where one is the honest first meeting (Here Lies Nobody for the crypt yard, Scrap Paper for the first relic shred, Some Assembly Required for the Fabricator).
- **New criteria-only advancements** in this mod (`mods/bubbas_field_guide/advancements.json`, `"display": false`: never shown, no toast, `tools/advancements.py`): `page/wandering_visitor` (use a Wandering Trader, Explorer, Apothecary or Drover), `page/sleeper_stirred` and `page/sleeper_woken` (Reworked Mobs events), `page/spider_nest` (Reworked Mobs event: a nest sleeper drops on you), `page/amethyst_golem`, `stoker_golem`, `scuttler_golem` (vanilla `summoned_entity`, fired by vanilla's golem build step our builds use), `page/fabricator_buried` (vanilla `player_generates_container_loot` from `chests/fabricator_buried`: one of a Fabricator's three buried chests), `page/nether_outpost` (`location` in a Nether outpost), `page/boss_piglin_fled` (Reworked Mobs event), `page/wither_captain_seen` (Reworked Mobs event), `page/soul_burned` (hurt by soul fire, a soul campfire, soul burning or Soulfire Lava), `page/eye_of_the_soul` (holding one).
- **Events added to Reworked Mobs for the book:** `sleeper_stirred` (a sleeper's warning groan, to players within `UndeadTuning.STIR_WITNESS_RADIUS` 16, the groan's reach), `sleeper_woken` (a sleeper breaks out, same radius), `boss_piglin_fled` (the Boss Piglin turns to flee for any reason, to players within `BossPiglinTuning.FLED_WITNESS_RADIUS` 32), `spider_nest_drop` (a nest sleeper lets go to drop on a player, set off by its nest or by their hit, to that player), `wither_captain_seen` (a player in the captain's boss bar range, 32, with a clear line from their eyes to its: vanilla `hasLineOfSight`, checked with the bar every 10 ticks). Listed in [the Reworked Mobs advancements spec](advancements/reworked-mobs.md#events-for-the-field-guide).
- **Pages that were approximate, now the real moment:** p.16 "first spider nest" is a nest dropping on you (or a giant spider's lair, the page's other half), not only being snatched; p.21 "its secrets found" is one of the Fabricator's secrets as its spec names them (a buried chest, the reject pit's chest, the hidden spawner broken), not riding the teleporter or looting the office, which are its front door and main prize; p.32 "first Wither Captain seen" is seeing it in the open within its bar range, not trading blows.
- **World Tweaks and Extra Recipes advancements for the pages added 2026-12-18:** the Glimmer (pp.30-31) opens with Glow Up (turning an Allay) and Leave a Light On (its light at the third step); the two-fortresses page (p.40) with Sunken Stronghold (inside a Deep-Sea Fortress) or Floor Plan (a generator making a stone vanilla's wouldn't); the Glider (p.41) with Don't Look Down (gliding on one). Each is fired by its own mod at the real moment; Parasitic is an entry on the Mining page beside True Unbreaking and opens nothing of its own.
- **Hidden Secrets:** p.54 opens with any one of the ten hidden advancements that are secrets the book hints (Bodysnatcher, Red Light Green Light, Skeletons in the Closet, Factory Reset, Quality Control, Walk Through Walls, You Can't Eat That, Rain Rain Go Away, Hang in There, Diamond in the Rough); p.55 with five of them.
- **The weathered gates** (p.48, a left page alone) open with **Half the Story** (`bubbas_totems_artifacts:weathered_gate`, standing in a Weathered Ruined Gate), so this page of chapter VII can come before the Beginning in play. **The Beginning** (pp.50-51) opens only with its own gate (The Space Before) and Finality (And So It Begins), so it comes last in play; **After Finality** (pp.52-53) opens with Finality (left) and **Mirror Match** (`bubbas_totems_artifacts:echo_slain`, right).
- **The client decides.** The server sends a player every advancement they have done, with or without a display, hidden or not (26.4 `AdvancementVisibilityEvaluator`: a done node is visible; `PlayerAdvancements.flushDirty` sends visible nodes' progress), so `client/ClientUnlocks` reads `ClientAdvancements` and needs no payload. Progress is saved by vanilla's advancements; the mod keeps no save data. A paused singleplayer game sends nothing until it runs again, so a page earned in play shows the next time the book opens.

## Not vanilla, and why

- **Page art outside `textures/`** (`field_guide/pages/`): they are illustrations at one size, not game textures with a 16x and a 32x twin (`specs/textures.md`); `TextureManager` loads any path.
- **Mipmapped GUI textures:** vanilla draws GUI textures without mipmaps; the pages register vanilla's own `TextureProviderMipped2d` so they shrink cleanly.
- **Own sampler for the pages:** vanilla's mipmapped texture magnifies with nearest-neighbor; a smooth enlargement (4K) needs linear, so the pages draw through `SamplerCache` with nearest only at whole multiples.
- **A client mixin on `ClientAdvancements.update`:** Fabric API has no advancement-update event, and vanilla's one `ClientAdvancements.Listener` belongs to the Advancements screen.
- **Drawn in screen pixels:** the GUI's pose is scaled by 1/GUI scale while the pages are drawn, so the art lands on whole screen pixels at any GUI scale.

## Builder's choices

- Pages are unlocked by advancements, not a custom save: vanilla persists them, syncs them and `/advancement grant` works for testing.
- The page numbers under the spread are plain GUI text; the art carries its own corner numbers.
- A key as well as the pause button (default B, rebindable); the button stays the door the owner asked for.

## Milestone test objectives

- Unit (`PageIndexTest`, every build): every page has art and an unlock; every unlock names a built page; with no advancements exactly the front pages and the memo are open; an unlock follows its subject when every page number moves; the Beginning's pages need its gate and Finality; the weathered gates' page opens on Half the Story and has no partner; one advancement opens its page and not its neighbour; four secrets open the first Hidden Secrets page but not the second, five open both; the unlock forms parse and bad ones are refused; spreads pair even and odd pages.
- Core (`BubbasFieldGuideCoreGameTest`): every advancement any page names exists on the server; granting Here Lies Nobody opens p.12 and not p.13.
- Milestone (`UnlockGameTest`, pages looked up by subject): five secrets open the second Hidden Secrets page; `sleeper_stirred`, `sleeper_woken`, `spider_nest_drop`, `boss_piglin_fled` and `wither_captain_seen` open the Sleeping Dead's two pages, Spiders, the Boss Piglin's second and the Wither Captain's first; opening a Fabricator buried chest (a real loot unpack) opens its secrets page and not its first; World Tweaks' `glimmer_made` and `glimmer_lit` open the Glimmer's two pages in turn; `custom_stone_generated` and Sunken Stronghold open the two-fortresses page and not the Glider's; Don't Look Down opens the Glider's and not the fortresses'.
- Milestone, Reworked Mobs (`BookEventGameTest`, each event from the real moment): a block broken 4 blocks from a sleeper stirs it and a second wakes it, each reaching players 15 blocks away and not 17; the Boss Piglin standing to flee once his roster is gone reaches a player 30 blocks away and not 34; a nest sleeper dropping on a player reaches them and not another player in the room; a Wither Captain is seen from 30 blocks in the open, not from 6 blocks shut in stone nor 34 blocks in the open.
- Unit: `PageFitTest` (the table above, vanilla's Auto GUI scale, every spread and its arrows on screen and centered), `SeenPagesTest` (a new page is unread until the book opens; each world keeps its own; saves and loads).
- Client part `fieldguide`: the pause menu with the button hovered and the pip on a fresh world (16x and 32x); the book on pp.2-3 at 1280 x 720, 2560 x 1440 (1.0, crisp) and 3840 x 2160 (1.413); no pip after opening; granting the crypt yard plays one page sound and brings the pip back (16x and 32x); after the crypt yard is granted (in play), pp.12-13 with p.13 locked at 1280 x 720 and 1920 x 1080, and the client's own unlock check agreeing; the key in play opening the book on pp.12-13 (the spread last read) and closing it again.
