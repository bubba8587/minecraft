<!-- dte:A3 -->
# The field guide as a book (spec)

**Status: designed** (2026-12-17; in game as Bubba's Field Guide since 2026-12-18; the agent's design from the owner's direction: "design the whole book at a meta level, then fit each spread into it"). How a single spread is drawn lives in [posters.md](posters.md#field-guides-toolspostersguidespy); this file is the book above the spreads: what order the pages come in, how each page opens, and how pages lead to each other.

## What the book is for

TUNIC's manual is read out of order. You find pages one at a time, a thing half seen on one page only makes sense when you turn up another, and you keep flipping back. Ours should read the same way:
- **Places in the order you'd travel them**, with the creatures and treasures found there (TUNIC's spine: West Garden, Overworld, Under the Well...). Things you make (golems) and things you carry (totems, gems) get their own chapters, as TUNIC's "Treasures & Tools" does.
- **Links are drawn, not explained.** Where one feature really meets another in game, each page shows its half (below). A reader who knows only one page sees a "?"; with both, they fit.
- **A guide to the world, not to a modpack** (owner). The book never says what a mod changed; it explores the world as it now is. Our mods are vanilla-esque, so a little vanilla belongs where it is highly relevant (a Deepsea Fortress set beside a Nether Fortress, plain fire beside soul fire), sparingly and never as filler.
- **Missing pages stay missing.** A page planned here and not yet made is left out of the printed book, as TUNIC's pages are before you find them; links to it still point at its number.

## In-game book

Built as its own mod, Bubba's Field Guide ([field-guide-mod.md](field-guide-mod.md): the pause button, the screen, the page export, how unlocks work). A red book left of Advancements on the pause menu opens the book on a spread of the real page art; a page shows once its unlock is earned and is blank paper with its number until then. Pages come from `python3 tools/posters/book.py export-mod`, so a page re-rendered here reaches the game on the next export. The design holds to it:
- **Each page stands alone.** A spread may show with one page unlocked and its neighbour still blank, so no page depends on the page facing it to make sense, and a title across the gutter is drawn so either half still reads.
- **A link's half is the locked view.** Before its partner unlocks, a page's half of a link (the fog, the "?", the arrow box to a page you don't have) is all you know, which is how the book should feel.
- **Unlocks follow play.** Each page's unlock in the running order is the first meeting with that thing (finding a crypt, holding a relic shred, seeing a Soulfire Blaze); the advancements that stand for it are below, our own where one fits, else a criteria-only one in the Field Guide mod (`specs/advancements.md`). The front pages and the memo are always open; the Beginning's pages need its own gate and Finality, so they come last.

What opens each page (`python3 tools/report.py bubbas_field_guide pages`; any one listed opens it, unless a count is given; a backticked id is a criteria-only advancement of the Field Guide's):

<!-- report:bubbas_field_guide-pages -->
Each page of the in-game book and what opens it (any one listed, unless a count is given).

| Page | What | Running order says | Opened by |
|---|---|---|---|
| 2 | Contents | opening the book | always |
| 3 | Old book: the sanctuary from above | always | always |
| 4 | Wander: sites | first Wander site solved | "Off the Beaten Path" |
| 5 | Wander: visitors, Wanderite | meeting a Wandering Visitor | `bubbas_field_guide:page/wandering_visitor` |
| 6 | Monster camps | first monster camp seen | "Unhappy Campers" |
| 7 | Trader posts | a trader post with a visitor | "Open for Business" |
| 8 | Creepers | first watcher creeper | "Peekaboo" |
| 9 | Drowned | first drowned grab | "Ankle Biter" |
| 10 | The Sleeping Dead | first sleeper heard stirring | `bubbas_field_guide:page/sleeper_stirred` |
| 11 | The Sleeping Dead | first sleeper woken | `bubbas_field_guide:page/sleeper_woken`, "Rude Awakening" |
| 12 | Graveyards: crypt yards | first crypt yard | "Here Lies Nobody" |
| 13 | Crypts, the crypt vault in fog | first noble crypt | "Old Money", "Skeletons in the Closet" |
| 14 | Relic Vaults: maps | first relic map shred | "Scrap Paper" |
| 15 | Relic Vaults: the room | first relic vault opened | "Dig Here" |
| 16 | Spiders | first spider nest | `bubbas_field_guide:page/spider_nest`, "Walk Into My Parlour" |
| 17 | Slime geodes | first slime geode | "Ooze There?" |
| 18 | Endermen and cairns | first cairn | "Purple Patch" |
| 19 | Endermen and cairns | first cairn trade | "No Refunds" |
| 20 | Ancient Fabricators | first Fabricator seen | "Some Assembly Required" |
| 21 | Ancient Fabricators | its secrets found | `bubbas_field_guide:page/fabricator_buried`, "Quality Control", "Factory Reset" |
| 22 | Amethyst Golem | first Amethyst Golem | `bubbas_field_guide:page/amethyst_golem` |
| 23 | Amethyst Golem | first song sung back | "Play It Again" |
| 24 | Stoker Golem | first Stoker Golem | `bubbas_field_guide:page/stoker_golem` |
| 25 | Stoker Golem | first furnace it works | "Keep the Home Fires Burning" |
| 26 | Scuttler Golem | first Scuttler Golem | `bubbas_field_guide:page/scuttler_golem` |
| 27 | Scuttler Golem | first barrel carried | "Roll Out the Barrel" |
| 28 | Tether Golem | first Tether Golem | "Lifeline" |
| 29 | Tether Golem | first trip home on its line | "Cable Car" |
| 30 | The Glimmer | first Glimmer made | "Glow Up" |
| 31 | The Glimmer: its light | first light it sets | "Leave a Light On" |
| 32 | Boss Piglin | first Nether outpost | `bubbas_field_guide:page/nether_outpost` |
| 33 | Boss Piglin | the Boss Piglin flees | `bubbas_field_guide:page/boss_piglin_fled`, "Hogwash" |
| 34 | Wither Captain | first Wither Captain seen | `bubbas_field_guide:page/wither_captain_seen` |
| 35 | Wither Captain | first Wither Captain killed | "Chain of Command" |
| 36 | Soulfire | first soul burning | `bubbas_field_guide:page/soul_burned` |
| 37 | Soulfire | first Eye of the Soul or Soulguard | `bubbas_field_guide:page/eye_of_the_soul`, "Blue Flame" |
| 38 | Lava fishing | first lava catch | "Hot Catch" |
| 39 | Soulfire Lava | first Soulfire Lava catch | "Bad to the Bone", "Soul Searching" |
| 40 | Two fortresses; stone from lava | first Deep-Sea Fortress or generator stone | "Sunken Stronghold", "Floor Plan" |
| 41 | The Glider | first Glider flight | "Don't Look Down" |
| 42 | Totems & Artifacts | first totem or artifact | "Totems & Artifacts" |
| 43 | Totems & Artifacts | first statue set down | "Strike a Pose", "Idol Hands" |
| 44 | Infused Gems | first gem | "Infused Gems" |
| 45 | Infused Gems | first gem set in gear | "Set in Stone" |
| 46 | Beacons | first beacon payload | "Slot Machine" |
| 47 | Mining | first rare find in stone | "Lucky Strike" |
| 48 | Weathered gates | first weathered gate found | "Half the Story" |
| 50 | The Beginning | first Beginning Gate entered | "The Space Before" |
| 51 | Finality & Unending | Finality unlocked | "And So It Begins" |
| 52 | The world afterwards | Finality unlocked | "And So It Begins" |
| 53 | Your Echo | first Echo slain | "Mirror Match" or "Face Yourself" |
| 54 | Hidden Secrets | a secret found | "Bodysnatcher", "Red Light, Green Light", "Skeletons in the Closet", "Factory Reset", "Quality Control", "Walk Through Walls", "You Can't Eat That", "Rain, Rain, Go Away", "Hang in There", "Diamond in the Rough" |
| 55 | Hidden Secrets | five secrets found | 5 of: "Bodysnatcher", "Red Light, Green Light", "Skeletons in the Closet", "Factory Reset", "Quality Control", "Walk Through Walls", "You Can't Eat That", "Rain, Rain, Go Away", "Hang in There", "Diamond in the Rough" |
| 56 | Seen It All | first Wander site | "Off the Beaten Path" |
| 57 | The 64 relic names | first relic name | "Scrap Paper" |
| 58 | Memo | always | always |
| 59 | Memo |  | always |
<!-- /report:bubbas_field_guide-pages -->

## Running order

The order is data in `tools/posters/book.py` (`python3 tools/posters/book.py` prints it): chapter, page numbers (counted from the order, so a spread put in renumbers everything after it: tabs, the contents and notes read their numbers from `book.py`, and the in-game unlocks are keyed by subject and side, so nothing else needs editing), what each page holds, how it opens, what unlocks each page, and whether it is built. Page numbers come only from there.

- **Chapters:** Front (contents, an old-book page on the Beginning and the End); I. The Wide World (Wander, monster camps and trader posts, creepers and drowned); II. Beneath (the Sleeping Dead, graveyards and crypts, relic vaults, spiders and slime geodes, endermen and cairns); III. The Deep Dark (Ancient Fabricators); IV. Helpers (the four golems, the Glimmer); V. The Nether (Boss Piglin, Wither Captain, Soulfire, lava fishing, then a spread that sets a Deep-Sea Fortress beside a Nether fortress with the stone generators under it, facing the Glider); VI. Treasures & Tools (totems, gems, beacons and mining, where Parasitic sits plainly beside True Unbreaking, with a tab to the Glider it also goes on); VII. The Beginning (the weathered gates on a left page whose partner is missing, the Beginning, the world afterwards). The contents (p.2) lists only some of these, as TUNIC's does: a board of things, a "MAPS" board of places, Hidden Secrets and Memo loose below; a few lines print only in cipher, the Beginning among them with "??" for its page; Back (Hidden Secrets, the checklists, memo pages).
- **A chapter is not a spread:** a subject may start on a right page or share a spread (Creepers | Drowned), as TUNIC's Swamp | Cathedral does.
- **Refitting a built spread** keeps its drawings and cards; only its opening, page numbers, link halves and anything the plan moves change (Wander's checklist went to the back pages).

## How a page opens

Only a chapter's first page carries a banner (Contents, Helpers, Treasures & Tools, Hidden Secrets). Everything else opens one of these ways, chosen in the running order above so neighbours differ:
- **Corner title:** a condensed serif in a corner, a small "THE" above, an optional cipher or plain subtitle under ("THE CATHEDRAL", "THE SWAMP / OLD BURYING GROUND").
- **Title across the gutter:** a large stencil-weight title over the fold, when a map or section runs across both pages ("UNDER THE WELL & BENEATH THE EARTH").
- **Splash:** a full-bleed screenshot or dark scene filling a page, with a red or pale title laid straight on it, or no title ("BOSS OF THE SCAVENGERS").
- **Scroll label:** a small ribbon set off-centre on top of a picture ("Fortress of the Eastern Vault").
- **Warning plaque:** a dark plaque across the top with one plain sentence ("This zone is extremely dangerous...").
- **Icon banner:** a section ribbon that holds an icon and cipher, no name (TUNIC's controls pages).
- **None:** the page continues the last one; its subject is named only by a bestiary card.
- **Old book:** sepia paper, engraved picture, old-style type, for lore.

## How pages lead to each other

A link is a real place where two features meet in game (`tools/posters/links.py`, each with the spec line that makes it true). Each page shows its half with one of these, as TUNIC does:
- **A label in the drawing** with the page: "WELL (P.29)".
- **An arrow box** off the edge of a map or section: a black box with cipher and "p.14", pointing out of the page.
- **An edge sign**: "TO OVERWORLD", an arrow at a map's edge.
- **A matching half**: the same thing drawn at the same scale on both pages, shown whole on its home page and fogged, cut off or silhouetted with a "?" on the other.
- **A "???" card**: a bestiary card for something the page can't explain yet ("BOSS: ??? Blocks the way. Will kill you."), whose answer is on another page.
- **The Hidden Secrets pages** list every secret with the page that hints it, mostly in cipher.
- **Page tabs** (the small "▢20▶"), for plain cross-references.

### The links the book draws

`tools/posters/links.py` holds them, each with the spec line that makes it true: only links a player would stumble on, between subjects both in the running order. `python3 tools/posters/guides.py --links` lists them and fails on a half that isn't shown; the flatplan lists each page's links, `+` shown and `-` not yet. A link to a missing page waits for that page.

## Judging an incomplete book

The reader never sees a "finished" spread first: they meet one page, often with its neighbour still blank, and may hold a page for hours before its partner unlocks. So a page is never judged as the best-case poster alone:
- **Three states of every spread:** `python3 tools/posters/book.py states <subject>` renders left only, right only and both, the missing page blank (a half spread, `right_built=False` in `book.py`, is always blank on its right). Each state has to read; an early page that only makes sense with its late partner is wrong, and so is a title or drawing that breaks when half of it is blank.
- **The early half asks, the late half answers.** A spread's two pages usually unlock at different times (the running order's unlocks), so the early page holds what you know when you first meet the thing, and the late page what you learn by doing it.
- **The whole book:** `python3 tools/posters/book.py flatplan` lays every page in order (built pages as art, the rest as labelled slots, links underneath). Check a change there too: neighbouring openings differ, chapter openers stand out, and each link's two halves exist.
- **Some of it is meant to be missing.** A "?" whose answer is in a page not yet made is not a defect to fill in; it is the book working.

## The Beginning (owner: a long-running project; the secret at the end of the book)

The Beginning is the book's Far Shore: met at the very start, understood only at the end. It is not a story (owner: "don't overdo it on the Beginning as having lore"); it is what ties the four dimensions together, the reason to gather every totem, and a NewGame+ of sorts. Direction, to grow with the dimension itself (`specs/totems-artifacts/the-beginning.md`):
- **Seen first, understood last.** The front old-book page (p.3) shows the sanctuary before the reader can know what it is; the chapter's own pages unlock last.
- **The book is the ring.** The sanctuary's 12 plinths hold the ten other Totems & Artifacts totems, vanilla's Totem of Undying and the Totem of Sifting (standing there from the start, dormant until the Sift, with no page of its own to point back to), and the Heart Altar holds the Beginning (the Grave Talisman has no plinth). Each is already met on its own page; the Beginning's pages draw the ring with each plinth pointing back to where its totem was found, so finishing the ring is finishing the book.
- **Fragments before the chapter.** Small, secretive halves on earlier pages, each a registered link to the chapter (`tools/posters/links.py`) with a small tab back on the Beginning's side; the reader collects the method, never a pattern (patterns are per world, so the book can only teach how to read one). Built: a weathered gate (a half-crumbled frame on its stepped dais and paved apron, its runes on the front face only) far off in fog behind Wander's summit with a "?" and an arrow box to the gates' own page (`weathered_gates`), whose runes tab on to the Beginning (`overworld_pattern`); the ring in miniature, a dot per plinth round the altar's dot, beside the Beginning's Totems entry (`ring_plinths`, drawn from the ring's own plinth list); a tiny plinth "?" beside Soulfire's Totem of Undying (`undying_plinth`); a rune face "×14" under Relic Vaults' Chisel (`gate_runes`) and a tab on its pedestal's "[BEGINNING]" (`grand_pedestal_plinth`); a tab on the cairn's offered totem (`heart_offering`) and a chorus cairn traced upside down (`cairn_inverted`); an Echo, your own silhouette in shadow, with a gem glint by Infused Gems' finds (`echo_gems`); on the Beginning's Unending card the Echoes stand pale as ghosts (`fr_echo`, a CSS ghostly filter until a client render of the real glow exists). Unregistered pure hints, no tab and nothing said: a small dark uncarved 5-wide frame on the Boss Piglin's page (Nether) and by the cairns' island (End). Renders: `tools/posters/model3d/poses_fragments.py`.
- **Never spelled out:** the double-back (a dimension's pattern appears inside the Beginning, carried home by hand), Finality's fifth bridge behind the North Gate, and Unending's price are hinted in pictures and cipher, as the manual hides its own ending.
- **Paths you can't see** (owner idea): the Beginning's invisible barrier pathways are drawn in the book as a dashed trail of footprints across empty sky, met long before the reader can walk them.
- **No invented story.** The world's own objects (the totems, the gates, the four dimensions) and the previous owner's notes carry it.

### After Finality: the book's second reading ("After" spread built 2026-12-18, weathered gates page 2026-12-19)

The new Beginning content (white void → galaxy, Echoes, echoing camps, the Unending charge, the weathered gates' two halves, the upside-down cairn, "SIFT"; `specs/totems-artifacts/the-beginning.md`, `specs/monster-camps/`) shares one idea, carried only by objects: **the world remembers how it began, and after Finality it remembers you.** The Totem of the Beginning puts ground back as it began; Unending puts *you* back (every effect wiped, last heart); after Finality the camps come back as white echoes of themselves and your own likeness walks the world. Nothing in the book says this; the pages are arranged so a reader can notice it.

**Pages.**
- **Weathered gates (built, p.48, a left page alone)** (`tools/posters/tunic_gates.py`, Chapter VII's first page; a scroll label on the gate's picture). Unlocks on **Half the Story** (`bubbas_totems_artifacts:weathered_gate`, a server-side structure location trigger), so it can open long before the Beginning. The gate as `WeatheredGatePiece` builds it; its front as a diagram, the nine stones it keeps carved, the worn blank ones, the fallen ones dashed, beside a second frame of dashed slots with "?" where the first has nothing (the other half is on another gate: never said), → 14 and a tab to the Beginning's gate strip; the runes dark at 24 blocks and glowing at 8 (`fr_weathered_gate_lit`); dry land, never water, with a tab back to Wander; one note, "and the rest...?". Kept out: rarity, the checkerboard, distances, any pattern. **p.49 is missing on purpose** (`book.py` `right_built=False`): the page a fourth gate would have, facing the gates the reader knows; the Sift's gate page can take it when the Sift reaches Java.
- **"After" spread (built, pp.52–53)** (`tools/posters/tunic_after.py`, Chapter VII right after Finality & Unending; galaxy corner strip, no title name).
  - **Left (p.52, unlocks on Finality):** white haunted camp banner beside the sketched Beginning plan (ring and four spokes, south without a gate), echoing camp mob card (`???` hearts, crossed-out campfire), cipher `THE BANNERS MUST COME DOWN AGAIN`. Its unlock stays Finality alone (decided 2026-12-19, over the candidate **Laid to Rest**): the page asks what clearing a haunted camp answers, so opening it on Laid to Rest would show the reader what they had already done, and listing both would change nothing (Laid to Rest needs Finality first).
  - **Right (p.53, unlocks on **Mirror Match**, `bubbas_totems_artifacts:echo_slain`):** unnamed ghostly Echo holding the **Echo Sword** (`fr_echo`), ×3 from the Echo Sword and ⅓ from plain blades, 3-panel stare → gone → behind strip, Unending charge bar beside a block stack that stays `64 → 64` with the Unending glint on it and "any block, dearer costs more" in cipher, compact Echo Gear smithing hint, note `"it wore my armor...?"`.

**Links (`tools/posters/links.py`), all registered:**
- `sift_spoke`: beginning ↔ after. The haunted banner's fourth spoke points south where the Sifting statue stands with no gate, only "SIFT".
- `echo_banner`: camps ↔ after. The white banner drawn whole on p.52; on the camps page a pencil trace of it beside the banner counts, a "?" and a tab.
- `cairn_inverted`: endermen ↔ beginning. The Beginning's plan page has the plaza island from the side, engraved, the upside-down cairn hanging under it, with a tab to the cairns; the cairns page has a chorus cairn traced upside down, a "?" and a tab back.
- `weathered_gates` (wander ↔ gates) and `overworld_pattern` (gates ↔ beginning): Wander's gate in fog points to the gates' page, and the Beginning's "▲ OVERWORLD" sign tabs to it.

**Hidden Secrets (pp.54–55), real mechanics only:**
- two gates make one (neighbouring gates keep different halves);
- the fourth spoke has a name (SIFT at the stub);
- don't look at it (Echoes vanish when stared at);
- an echoing camp's fire keeps nothing away.

**Kept out on purpose:**
- the charge bar's numbers;
- the first Echo's trigger;
- the Sift itself (nothing to show until 2027);
- any sentence that names the idea above.

## Type

- Titles: **Oranienbaum** (condensed high-contrast serif, OFL), the corner and gutter titles; **IM Fell English** (OFL) on old-book pages. Each is bundled in `tools/posters/assets/fonts/` with its licence when a page first uses it, like Reenie Beanie.
- Body and cards: the spreads' existing monospace and sans; cipher: the Standard Galactic Alphabet; notes: Reenie Beanie.

## How it's built

- `tools/posters/book.py`: the running order, page numbers and unlocks (above), `flatplan` and `states`; outputs in gitignored `build/posters/book/`, overwritten each run. `export-mod` writes the pages, their click targets (every tab, arrow box and contents line, measured in the spread's HTML) and the chapters into the Field Guide mod (`specs/field-guide-mod.md` "Page art", "Navigation"). In the game the tabs are buttons, so a page reference drawn with `page_tab`'s shape (a number then the 9 x 12 pointer) or ending "p.N" in a small box is clickable with no extra work; anything else that should jump carries `data-goto="N"`, as the contents' lines do.
- `tools/posters/links.py`: the link registry and its check, run by `guides.py --links`.
- Subject modules keep building their own two pages with `guidekit.py`, and name the links they draw in `LINKS = {"<id>": "<partner subject>"}`. The kit is not bent to fit the book: openings that only the book needs are drawn in the subject's module or in book-level helpers, never by changing what the kit's existing pieces do.
