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
- Placed just left of the Advancements button, vertically centred on it, `BUTTON_GAP` (4, vanilla's pause-menu spacing) away, like the recipe book beside the inventory. The column of vanilla buttons, the icon row under it (friends, players, bugs, feedback) and anything Mod Menu adds to that row stay clear. No Advancements button, no book button.
- An `ImageButton` of the recipe book's size (20 x 18) with tooltip "Field Guide". Sprites `bubbas_field_guide:field_guide/button` and `button_highlighted`: vanilla's `recipe_book/button` (16x) and Faithful 32x's (32x) with the green book turned red (`tools-local/make_button_textures.py`: each green pixel keeps its brightness, saturation x1.45 and value x0.9 at hue 0, so it reads leather red, not salmon). `docs/art-todo.md` has the rows.

### The book screen

- `client/FieldGuideScreen`: the spread (an even page on the left, the odd one after on the right), the page numbers between two arrows under it (vanilla's recipe book page arrows), and the in-world blurred background. Opens at the spread last read this session; closing returns to the pause menu. A pause screen: a singleplayer game stops under it.
- **Turning:** the arrows, Left/Right, A/D, Page Up/Page Down, or the mouse wheel; vanilla's page-turn sound. An arrow hides at the first or last spread.
- **Size:** laid out in screen pixels, not GUI pixels. The spread fills the window less `SIDE_MARGIN` 8, `HEADER` 8 and `FOOTER` 26 GUI pixels; if the page art fits at its own size or more, it is drawn at a whole multiple (1x, 2x...) so every art pixel is a square of screen pixels, crisp; smaller windows draw it shrunk, with mipmaps (`PAGE_MIP_LEVELS` 3) so the halftone doesn't shimmer. The 1024 x 1312 pages show at 1:1 at 2560 x 1440; at 1920 x 1080 they draw at about 0.72 and at 1280 x 720 about 0.5, both smooth (checked 2026-12-18).
- **A locked page** is the book's own locked look (`tools/posters/book.py` `locked_page`): flat paper `#E2DCCE`, its number in `#969084`, centred, 1/30 of the page tall, 60/2344 of the page up from the bottom. The colours come from `pages.json`.
- **Page art** loads when first shown and is let go when the book closes (`TextureManager.release`), so the 50 pages never all sit in video memory.

### Page art

- `python3 tools/posters/book.py export-mod` crops each built spread's two pages (`page_images`) from `build/posters/<out>_poster.png`, scales them to 1024 x 1312 (Lanczos), reduces them to a 256-colour palette (fast octree, Floyd-Steinberg dither) and writes `assets/bubbas_field_guide/field_guide/pages/pNN.png`, plus `field_guide/pages.json` (page size, locked colours, and per page: number, texture, subject, what it holds, the running order's unlock words). Pages whose bytes didn't change are left alone, so a rerun only touches git for pages that really changed; pages no longer built are deleted.
- **Size, measured 2026-12-18:** 50 pages, 24 MB (about 0.5 MB a page). The owner found 704 x 896 at 64 colours too compressed (colours shifted: pink pigs went brown, flames dulled). Tried on the same pages: full colour at 1024 tall 2.6 MB a page; 256 colours median cut, no dither, still shifted hues; 256 colours median cut dithered 1.0 MB; 256 colours fast octree dithered 0.67 MB, next to full colour by eye. 1024 x 1312 (multiples of 16, for mipmaps) is pixel for pixel at 1440p.
- **Missing pages:** a page not built is not in the index. Its spread still shows when its partner is built, with the missing half drawn locked; a spread with neither page built is skipped. Today all 50 pages (2-51) are built.
- The art is agent-made (the posters): fine inside the mod, never on a Modrinth or project page (B14).

### Unlocks

- `field_guide/unlocks.json` (hand-written): per page `"always"`, a list of advancement ids (any one opens it), or `{"any": [...], "count": n}`. The table, with what each page holds and the running order's words, is in [field-guide.md](field-guide.md#in-game-book) (from the report).
- **Always open:** the contents and the old-book page (pp.2-3) and the memo (pp.50-51).
- **Our existing advancements** where one is the honest first meeting (Here Lies Nobody for the crypt yard, Scrap Paper for the first relic shred, Some Assembly Required for the Fabricator).
- **New criteria-only advancements** in this mod (`mods/bubbas_field_guide/advancements.json`, `"display": false`: never shown, no toast, `tools/advancements.py`): `page/wandering_visitor` (use a Wandering Trader, Explorer, Apothecary or Drover), `page/sleeper_stirred` and `page/sleeper_woken` (Reworked Mobs events), `page/amethyst_golem`, `stoker_golem`, `scuttler_golem` (vanilla `summoned_entity`, fired by vanilla's golem build step our builds use), `page/nether_outpost` (`location` in a Nether outpost), `page/boss_piglin_fled` (Reworked Mobs event), `page/wither_captain_met` (hurt by or hurting a Wither Captain), `page/soul_burned` (hurt by soul fire, a soul campfire, soul burning or Soulfire Lava), `page/eye_of_the_soul` (holding one).
- **Events added to Reworked Mobs for the book:** `sleeper_stirred` (a sleeper's warning groan, to players within `UndeadTuning.STIR_WITNESS_RADIUS` 16, the groan's reach), `sleeper_woken` (a sleeper breaks out, same radius), `boss_piglin_fled` (the Boss Piglin turns to flee for any reason, to players within `BossPiglinTuning.FLED_WITNESS_RADIUS` 32).
- **Hidden Secrets:** p.46 opens with any one of the ten hidden advancements that are secrets the book hints (Bodysnatcher, Red Light Green Light, Skeletons in the Closet, Factory Reset, Quality Control, Walk Through Walls, You Can't Eat That, Rain Rain Go Away, Hang in There, Diamond in the Rough); p.47 with five of them.
- **The Beginning** (pp.44-45) opens only with its own gate (The Space Before) and Finality (And So It Begins), so it comes last in play.
- **The client decides.** The server sends a player every advancement they have done, with or without a display, hidden or not (26.4 `AdvancementVisibilityEvaluator`: a done node is visible; `PlayerAdvancements.flushDirty` sends visible nodes' progress), so `client/ClientUnlocks` reads `ClientAdvancements` and needs no payload. Progress is saved by vanilla's advancements; the mod keeps no save data. A paused singleplayer game sends nothing until it runs again, so a page earned in play shows the next time the book opens.

## Not vanilla, and why

- **Page art outside `textures/`** (`field_guide/pages/`): they are illustrations at one size, not game textures with a 16x and a 32x twin (`specs/textures.md`); `TextureManager` loads any path.
- **Mipmapped GUI textures:** vanilla draws GUI textures without mipmaps; the pages register vanilla's own `TextureProviderMipped2d` so they shrink cleanly.
- **Drawn in screen pixels:** the GUI's pose is scaled by 1/GUI scale while the pages are drawn, so the art lands on whole screen pixels at any GUI scale.

## Builder's choices

- Pages are unlocked by advancements, not a custom save: vanilla persists them, syncs them and `/advancement grant` works for testing.
- The page numbers under the spread are plain GUI text; the art carries its own corner numbers.
- No key binding to open the book yet: the pause menu is the one door, as the owner asked.

## Milestone test objectives

- Unit (`PageIndexTest`, every build): every page has art and an unlock; every unlock names a built page; with no advancements exactly pp.2, 3, 50, 51 are open; the Beginning's pages need its gate and Finality; one advancement opens its page and not its neighbour; four secrets open p.46 but not p.47, five open both; the unlock forms parse and bad ones are refused; spreads pair even and odd pages.
- Core (`BubbasFieldGuideCoreGameTest`): every advancement any page names exists on the server; granting Here Lies Nobody opens p.12 and not p.13.
- Milestone (`UnlockGameTest`): five secrets open p.47; `sleeper_stirred`, `sleeper_woken` and `boss_piglin_fled` open pp.10, 11 and 31.
- Objective (not yet a test): a sleeper's groan and its waking award `sleeper_stirred` and `sleeper_woken` to a player 15 blocks away and not to one 17 away; the Boss Piglin turning to flee awards `boss_piglin_fled` within 32 blocks.
- Client part `fieldguide`: the pause menu with the button hovered (16x and 32x); the book on pp.2-3; after the crypt yard is granted (in play), pp.12-13 with p.13 locked at 1280 x 720 and 1920 x 1080, and the client's own unlock check agreeing.

## Open

- Pages still opened by an approximation: p.16 "first spider nest" (snatched by a nest spider or entering a giant spider's lair), p.21 "its secrets found" (any of four Fabricator secrets), p.32 "first Wither Captain seen" (first blow either way; there is no vanilla "seen" trigger).
- A small mark on the pause button when a new page has unlocked since the book was last opened.
