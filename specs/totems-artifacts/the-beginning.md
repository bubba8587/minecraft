<!-- dte:C6,B15,B17,B18,B19,B22 -->
# Totems & Artifacts: The Beginning Dimension (`thebeginning/*`)

Part of the [Bubba's Totems & Artifacts spec](README.md). Based on `docs/research/the-beginning-dimension.md`.

A tiny, serene floating nexus dimension inspired by TUNIC's Far Shore, uniting the Chisel's runes, all dimensions, and all Totem Statues into a post-Ender-Dragon Finality capstone.

## Dimension & Atmosphere

- **Dimension:** `bubbas_totems_artifacts:the_beginning` (`data/bubbas_totems_artifacts/dimension/the_beginning.json`), void `flat` generator, custom biome `bubbas_totems_artifacts:the_beginning` (zero mob spawns, no precipitation).
- **Dimension type:** `bubbas_totems_artifacts:the_beginning` (`dimension_type/the_beginning.json`): `has_skylight: true`, `has_ceiling: false`, `has_fixed_time: true`, `ambient_light: 0.25`, `monster_spawn_light_level: 0`, `monster_spawn_block_light_limit: 0`, twilight teal `visual/sky_color` `#1a4e66` and `visual/fog_color` `#1e5f74` (the biome sets the same pair, and a biome's attributes win), `visual/cloud_height: 44.0` (below the Y=64 plaza), `star_brightness 0.75`, and beds neither sleep nor set spawn.
- **No hostile natural spawns:** biome spawners are empty and spawn light level is 0.
- **All carved runes glow white:** every Chisel rune inside The Beginning is always `lit = true` (server-side when carved and client-side in `RuneRenderer`), and its white layer is 85 % opaque there (`ChiselTuning.BEGINNING_LIT_OPACITY`, against 45 % for a lit rune elsewhere), so the glyphs read near white (L* 85 or more) on any block, gate frames and plinths included.
- **Clouds at the bottom:** soft blocky cloud clusters float below the plaza and bridges around Y=42–46 in addition to the dimension's cloud layer.

## Self-Healing Sanctuary & Void Safety

- **Sanctuary layout** (centered at `(0, 64, 0)`, built once on first entry via `BeginningSanctuary`):
  - Open-air circular plaza (radius 11, Y=64) in smooth quartz, calcite, polished deepslate trim, and hidden sea-lantern glow.
  - **12 outer ring plinths** (owner, 2026-12-18: the 11-plinth ring was lopsided), one dedicated plinth per Totem Statue (`WARDING`, `KEEPING`, `GATHERING`, `FORTIFICATION`, `GROWTH`, `SEEKING`, `SIFTING`, `END`, `HERDING`, `CLEAR_SKIES`, `NORTH_WIND`, `UNDYING`), each accented with its totem's signature material (Sifting: warped wart block, teal as the Sift's growth) and a front rune face that glows when its matching statue is placed.
  - **Elevated central Heart Altar** at `(0, 64, 0)` rising to Y=66 in emerald, amethyst, and quartz, with the statue spot at `(0, 67, 0)` dedicated to the **Totem of the Beginning**.
  - **Three per quadrant, mirror-symmetric round the bridges:** at (±3, ±8), (±6, ±6) and (±8, ±3), all about 8.5 from the altar, clockwise from north-east: Warding, Keeping, Gathering | Fortification, Growth, Seeking | Sifting, End, Herding | Clear Skies, North Wind, Undying (`BeginningSanctuaryBuilder.PLINTHS`; JUnit `BeginningPlinthsTest` checks the count, quadrants and both mirrors).
  - **The Sifting statue stands from the start** at (-3, 66, 8), beside the south bridge, looking south over the dissolving quadrant. It is part of the canonical layout, so the sanctuary builds and heals it; it can't be taken off (breaking it drops nothing and it ripples back like any sanctuary block, and its loot entry drops nothing in The Beginning, so pistons and explosions can't dupe it). It counts for nothing: Finality needs the other eleven (`countMissingPlinths` skips it).
  - **3 cardinal narrow floating bridges** (3 blocks wide, Y=64, centred on x or z = 0.5) leading to 3 small open-air 9×9 platforms at distance 36, each holding a standing 5×5 Rune Gate (origins `(-2,65,-37)` N, `(37,65,-2)` E, `(-37,65,-2)` W, so each frame centres on its bridge):
    - **North (`z = -36`) — Overworld:** Mossy Stone Bricks, Emerald corners, Chiseled Stone Brick keystones.
    - **East (`x = +36`) — The Nether:** Polished Blackstone, Gilded Blackstone corners, Chiseled Polished Blackstone keystones.
    - **West (`x = -36`) — The End:** Purpur, Amethyst corners, End Stone Brick keystones (End Stone Brick deck).
  - **South: a dissolving quadrant, no gate** (owner, 2026-12-18: no Sift gate for now). The plaza's south rim cracks (some rim blocks gone, some slabs), and a bridge stub runs out whole for three blocks, then thins: gaps widen and blocks break into slabs until nothing is left past z = 26 (`SOUTH_STUB_END`), with ten loose fragments (deepslate, quartz slabs and stairs) drifting off up to z = 30, a few blocks above and below the deck. The pattern is fixed (`BeginningSanctuaryBuilder.crumble`, a hash of the position), the same in every world, and part of the canonical layout, so it heals as built. Walking off it is the ordinary void rescue.
- **Canonical layout:** `BeginningSanctuaryBuilder.sanctuaryLayout()` (and `finalityLayout()` once Finality stands) is the sanctuary's block map, computed without a world. Building places it; healing compares against it. `BeginningState.layout_version` marks the layout a world was built with (2: 12 plinths and the dissolving south; 1: 11 plinths, a south gate; 0: 4×5 gates). An older world is migrated on its next `ensureReady` (`migrateLayout`): statues standing on the 11 old plinths move to their new plinths, the old plinths and the old south bridge, platform and gate are cleared to air, and the whole current layout is put in place (with the Sifting statue); 4×5 gates become 5×5 on the same origins (the old right column becomes interior and its runes go with its blocks). Weathered gates already generated stay as they are, and player-carved 4×5 gates no longer light.
- **Self-healing (`BeginningSelfHeal`):**
  - Any block a player places in The Beginning (other than a valid Totem Statue on its matching plinth or the Totem of the Beginning on the unlocked Heart Altar) breaks after 60 ticks (3 s) and returns to the player's inventory (or drops near them if full; creative players don't receive duplicates), with `REVERSE_PORTAL` particles and `SCULK_CATALYST_BLOOM` sound. A block placed into a sanctuary block (a slab onto a sanctuary slab) puts the sanctuary block back as it was; a block placed into a spot waiting to heal is returned when it heals. Breaking such a merged block returns the placed item at once and heals the sanctuary block.
  - Any sanctuary block a player destroys (other than taking a Totem Statue off a plinth or taking the Totem of Unending off the Finality pedestal) drops nothing and ripples back into its exact original block state (and original runes) after 60 ticks (3 s).
  - Anything else that changes a sanctuary block (explosions, end crystals, a Wither, fire, pistons) is caught by a sweep every 20 ticks over the loaded part of the canonical layout (same block is enough, so stairs that reshape aren't healed forever) and ripples back the same way. Restored plinths get their rune back (lit toward the altar if their statue stands); restored gate frames re-sync their gate.
  - On server stop, everything pending is flushed: placed blocks come down and go back to their owners (still online while the server stops), broken blocks are restored.
  - **Refused items:** buckets, spawn eggs, boats, minecarts, armour stands, end crystals, item frames and paintings (`HangingEntityItem`), flint and steel and fire charges do nothing in The Beginning (`TheBeginning.refusedInBeginning`, on `UseBlockCallback` and `UseItemCallback`), so nothing lands there that self-healing can't take back.
  - Falling below Y=32 gently blinks the player back to `PLAZA_SPAWN`, `(0.5, 65.1, 4.5)` on the plaza just south of the Heart Altar, with fall distance reset and zero void damage.
  - Even after Finality, The Beginning stays untouchable and self-healing (players may freely take Totem Statues back off their plinths).

## 14-Rune White Gates & Double-Back Progression

- **One justified new block (B15):** `bubbas_totems_artifacts:beginning_portal` (`BeginningPortalBlock`), implementing vanilla's `Portal` interface: pure luminous white shimmering portal pane, non-solid pass-through, light level 15, `HORIZONTAL_AXIS` property, `noLootTable()`.
- **Frame:** a 5×5 ring of 16 blocks round a 3×3 interior, along X or Z: 14 rune slots (`RUNE_SLOTS`, pattern order from the bottom-left corner round to the left side, corners included) and two plain **keystones** at the bottom and top centre (`KEYSTONES`, u=2). Keystones must be carvable full blocks with no rune on either face. With the old 4-wide frame the sanctuary gates sat half a block off their bridges; with 5 wide, the same origins centre on x or z = 0.5. Outside The Beginning, **any carvable full blocks** (`Runes.carvable`) work.
- **Patterns (`BeginningPatterns`):** each linkable dimension (`overworld`, `the_nether`, `the_end`) has a deterministic 14-rune sequence derived from the world seed (`server.overworld().getSeed()`). Matching checks both faces of the frame and both left-to-right and mirrored (u → 4 − u) directions so players can build gates facing any cardinal direction. The pattern length (14) is unchanged from the 4×5 frame, so worlds keep their patterns.
- **Ignition:** carving the 14th matching rune lights all 14 frame runes white (with enchanting glyphs swirling toward the portal center) and fills the 3×3 interior with `beginning_portal`. Breaking a frame block, altering a frame rune, or carving a keystone collapses the portal. Frame changes with no player (explosions, pistons) collapse it too: a portal block schedules a check whenever a neighbour changes (`updateShape` → `tick` → `BeginningGates.checkPortal`, as vanilla's nether portal re-checks on neighbour updates), and every use re-checks the frame first, which catches a lost corner (corners touch the interior only diagonally).
- **Players only:** a Beginning Portal only takes players (`entityInside`); mobs, Apparitions and vehicles stay on their side.
- **Weathered Ruined Gates (`WeatheredGateStructure`):** rare Overworld surface structure (`spacing: 28`, `separation: 12`), a half-crumbled 5×5 stone/mossy-stone-brick frame centred in its chunk, with 5–7 of the 14 rune stones still standing (a contiguous band plus 1–2 scattered) and their Overworld Chisel runes intact on both faces; each plain keystone is standing or fallen. A handful of gates together reveal the full 14-rune Overworld pattern (see Open).
- **Double-back loop (`BeginningState`):**
  1. Entering from the Overworld automatically marks Overworld as **revealed** and **linked**, lighting the North Gate's 14 runes and white portal. Nether and End frames stand blank and dark.
  2. Visiting the Nether or The End through normal gameplay marks that dimension as **revealed**: its 14-rune pattern appears carved and glowing white on its standing gate inside The Beginning (still no portal).
  3. Building and carving a copy 5×5 gate in that dimension ignites it; stepping through into The Beginning permanently marks that dimension as **linked**, igniting its standing gate's white portal inside The Beginning and recording the return gate position.
  4. Stepping into any lit standing gate in The Beginning returns the player to the last gate or pocket gate **they** entered from in that dimension (`player_return_gates`, per player). A player with no exit of their own uses the world-wide fallback: the last carved gate anyone entered from there (`return_gates`; pocket gates never set it), else the dimension's spawn.

## Finality & The 5th Bridge

- **Gated Heart Altar:** placing `Totem of the Beginning` on `(0, 67, 0)` is refused (item stays in inventory with an actionbar status hint) until the 11 player-filled plinths (all but Sifting's) hold their matching Totem Statues AND all available dimensions (Overworld, Nether, End) are linked.
- **Finality trigger:** once all 11 plinths are filled, all 3 available dimensions are linked, and `Totem of the Beginning` is placed on the Heart Altar, Finality permanently unlocks:
  - A radiant white ripple washes across the plaza and bridges.
  - A **5th ascending bridge** ripples into existence behind the Overworld Gate (north of `z = -41`, rising from Y=64 to Y=74) leading to the elevated **Finality Island** (`z = -74, y = 74`), where the **Totem of Unending** stands on a pedestal as a `TotemStatueBlock` (`TotemType.UNENDING`).
  - Afterward, players may take the other Totem Statues back off their plinths; Finality and the 5th bridge stay unlocked permanently.

## Totem of Unending & Gem-Armored Apparitions

- **Item:** `bubbas_totems_artifacts:totem_of_unending` (`TotemOfUnendingItem`), `stacksTo(1)`, `Rarity.EPIC`, `TotemType.UNENDING` (excluded from Relic Vault pedestals).
- **Active (Right-click):** in any linked dimension (outside The Beginning), opens a temporary 3×3 pure-white pocket gate centred 3 blocks ahead of the player (u −1..1, v 0..2; lasts 30 s / 600 ticks, fills only air, refused unless at least `UNENDING_POCKET_MIN_BLOCKS` of the 9 are open), setting a visible 30 s item cooldown sweep (B19). The opener's own return spot becomes where they opened it.
- **Passive ("Unending"):** while carried anywhere in the player's inventory (outside The Beginning) and off cooldown, a fatal blow does **not** kill the player or consume the totem. Instead, it sets health to 4.0 (2 hearts), clears fire and harmful effects, sets a visible 5-minute (6000-tick) cooldown sweep on the totem, and whisks the player straight to `PLAZA_SPAWN` in a flash of white light. Like vanilla's totem (`LivingEntity.checkTotemDeathProtection`), it doesn't save from damage tagged `bypasses_invulnerability` (the void, `/kill`), and it doesn't save until the Overworld is linked, so a saved player can always walk home. The save cooldown is stored on the player (`ModAttachments.UNENDING_READY_AT`, the overworld game tick it ends, kept through death) because vanilla's `ItemCooldowns` isn't saved; on join, a cooldown still running is shown as the sweep again.
- **Trade-off — Gem-Armored Apparitions (`ApparitionSpawner`):**
  - While carrying `Totem of Unending` outside The Beginning (non-peaceful, survival/adventure), hostile **Apparitions** spawn periodically near the player (every 900–1500 ticks, max 2 within 32 blocks).
  - Apparitions are undead marked with `ModAttachments.APPARITION`: `Zombie` / `Stray` / `Skeleton` in the Overworld and End, `WitherSkeleton` / `Skeleton` in the Nether. They wear a full iron, diamond or netherite set (helmet and chestplate always, legs and boots 70 % each) socketed with 1–2 **Infused Gems** (`bubbas_infused_gems`, B22) and a matching sword. The helmet is their only sun cover, so it shades them until it wears out. A pale soul particle wisp rises from them near a holder. They can't follow a player through a Beginning Portal.
  - On death, Apparitions **drop nothing** (zero loot, zero XP) and dissolve in a burst of white and soul particles.
  - Stashing the Totem of Unending in a chest or placing it as a statue immediately pauses Apparition spawns.

## Open (design questions for the owner)

Each has the default the mod ships until the owner decides.

- **Unending is strictly stronger than Undying:** never used up, works from anywhere in the inventory, and its only cost is Apparitions. Suggestion: it must be in a hand or the hotbar, leaves 1 heart without clearing effects, and Apparitions scale with recent saves. *Default: unchanged (anywhere in the inventory, 2 hearts, harmful effects cleared).*
- **Apparitions are a mild cost:** 2 mobs about a minute apart, no loot. Suggestion: scale them (with recent saves or time carried). They are already kept out of the gates. *Default: unchanged (every 45–75 s, at most 2 within 32 blocks).*
- **Weathered gates don't add up to "2–3 gates reveal it":** each keeps 5–7 of the 14 runes, so 3 gates cover all 14 only about 6 % of the time (5–7 gates are needed). The runes are also carved on both faces, so a pattern read from opposite sides comes out half mirrored. Options: keep 8–10 runes per gate, or keep 5–7 and say "a handful". *Default: 5–7 runes; the spec and player docs now say "a handful".*
- **The Totem of the Beginning's role:** it isn't needed to enter The Beginning, only as the Heart Altar's key, and nothing in the sanctuary hints that cairns give it. Suggestion: a hint on the altar or the plinths, and reparent its advancement under The Beginning's. *Default: unchanged.*
- **The Sift's way in:** the south has no gate, only the dissolving stub, until the Sift reaches Java (due 2027). When it does: a gate at the stub's end, rebuilt by the next layout version, and the Totem of Sifting given a purpose. *Default: no gate, no effect; the Sifting statue is a pretty statue.*
- **World-wide progression:** Finality makes one Totem of Unending per world, and a second player inherits every link and reveal. Per player, or keep it world-wide and say so. *Default: world-wide (return spots are already per player).*

## Ideas (owner, not built)

- **Invisible pathways** (owner, 2026-12-17): walkable paths of barrier blocks out over the void, found by feel or by a hint, in the spirit of TUNIC's hidden routes. The field guide hints them before the player can find them (`specs/field-guide.md`, "The Beginning").

## Numbers (`BeginningTuning`)

| Constant | Value | Notes |
|---|---|---|
| `PLAZA_Y` | `64` | Plaza and 3 cardinal bridge deck height |
| `SOUTH_STUB_END` | `26` | Last z of the dissolving south stub (the old platform began at 32) |
| `CLOUD_Y` | `44` | Cloud height below plaza |
| `VOID_RESCUE_Y` | `32` | Y threshold that blinks falling players back to plaza |
| `SELF_HEAL_TICKS` | `60` | 3 s before placed blocks return / broken sanctuary blocks ripple back |
| `SANCTUARY_SWEEP_TICKS` | `20` | 1 s between checks of the loaded sanctuary against its canonical layout |
| `PORTAL_TRANSITION_TICKS` | `20` | 1 s standing in a white Beginning Gate (0 in creative) |
| `TEMP_GATE_DURATION_TICKS` | `600` | 30 s lifetime of a Totem of Unending temporary gate |
| `UNENDING_PORTAL_COOLDOWN_TICKS` | `600` | 30 s visible cooldown sweep after opening a temporary gate |
| `UNENDING_SAVE_COOLDOWN_TICKS` | `6000` | 5 min visible cooldown sweep after a fatal-blow rescue |
| `UNENDING_SAVE_HEALTH` | `4.0F` | 2 hearts after Unending rescue |
| `UNENDING_POCKET_MIN_BLOCKS` | `6` | Open-air spots of 9 a pocket gate needs |
| `APPARITION_INTERVAL_MIN_TICKS` | `900` | 45 s minimum between Apparition spawn attempts |
| `APPARITION_INTERVAL_MAX_TICKS` | `1500` | 75 s maximum between Apparition spawn attempts |
| `APPARITION_MAX_NEARBY` | `2` | Cap of live Apparitions within 32 blocks of a holder |
| `APPARITION_MIN_DIST` / `MAX_DIST` | `10` / `22` | Spawn ring around holder |
| `WEATHERED_GATE_MIN_RUNES` / `MAX_RUNES` | `5` / `7` | Intact blocks on a Weathered Ruined Gate |
| `WEATHERED_GATE_SPACING` / `SEPARATION` | `28` / `12` | Overworld structure set spacing (in chunks) |

## Tests

- JUnit `BeginningPlinthsTest`: 12 plinths, one per ring totem; three per quadrant, mirrored across both bridges, off the bridge lines; three gates, none south.
- JUnit `BeginningPatternsTest`: patterns deterministic per seed and dimension; 16 frame blocks (14 rune slots, 2 keystones) and 9 interior fill the 5×5 exactly; keystones centred and self-mirrored; the mirror is an involution with the pairs 0↔3, 1↔2, 4↔13, 5↔12, 6↔11, 7↔10, 8↔9.
- Core `fourteenRuneGateIgnitesAndCollapses`. Milestone `TheBeginningGameTest`: mirrored Z-axis ignition and a carved keystone collapsing it; a keystone removed with no player collapsing the gate; a zombie staying out of a lit gate; Unending refusing the void, `/kill` and an unlinked Overworld, saving a plain fatal blow, and keeping its cooldown through a lost vanilla cooldown (relog); per-player return spots and the pocket gate never becoming the fallback; the centred 3×3 pocket gate; sanctuary healing of a no-player hole and a plinth (rune included), a slab placed onto a sanctuary slab, a block placed into a healing spot, a placed block flushed at server stop, and the refused items; old-world gate migration; `siftingStatueDissolvingSouthAndMigration` (the Sifting statue stands and heals, no south gate, the stub, Finality counting eleven, a layout-1 world's statues moved and its south gate cleared); progression through Finality; a revealed gate's 14 frame runes all lit on the server and its keystones blank. The game test server loads datapack dimensions (shared `DatapackDimensionsMixin`), so these run in the real dimension.
- Client part `beginning`: plaza, looking south (the Sifting statue and the dissolving quadrant), the 12-plinth ring from above, the lit 5×5 Overworld gate (from the bridge and close up: near-white runes, plain keystones), Finality Island.
- Objectives, not yet tests: weathered gate generation (5–7 rune stones, keystones standing or fallen, centred in the chunk); a lost corner caught when the gate is next used; refused items through the real use callbacks.

## Not vanilla, and why

- `BeginningSanctuary` / `BeginningSanctuaryBuilder`: builds the sanctuary geometry with coordinate loops (`block-scan`), same as structure pieces.
- `BeginningSelfHeal.sweep`: compares the loaded canonical layout (a few thousand blocks) with the world every second. Vanilla has no "keep this structure as built" system; a per-block event would miss explosions and pistons, which change blocks without a player.
- `ApparitionSpawner`: iterates server players to check who carries `Totem of Unending` (`player-loop`), because inventory scanning is per-online-player rather than a spatial entity query.
