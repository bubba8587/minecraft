<!-- dte:C6,B15,B17,B18,B19,B22 -->
# Totems & Artifacts: The Beginning Dimension (`thebeginning/*`)

Part of the [Bubba's Totems & Artifacts spec](README.md). Based on `docs/research/the-beginning-dimension.md`.

A tiny, serene floating nexus dimension inspired by TUNIC's Far Shore, uniting the Chisel's runes, all dimensions, and all Totem Statues into a post-Ender-Dragon Finality capstone.

## Dimension & Atmosphere

- **Dimension:** `bubbas_totems_artifacts:the_beginning` (`data/bubbas_totems_artifacts/dimension/the_beginning.json`), void `flat` generator, custom biome `bubbas_totems_artifacts:the_beginning` (zero mob spawns, no precipitation).
- **Dimension type:** `bubbas_totems_artifacts:the_beginning` (`dimension_type/the_beginning.json`): `has_skylight: true`, `has_ceiling: false`, `has_fixed_time: true`, `ambient_light: 0.25`, `monster_spawn_light_level: 0`, `monster_spawn_block_light_limit: 0`, twilight teal-and-indigo `visual/sky_color` (`#163748`), `visual/fog_color` (`#1e4e5c`), `visual/cloud_height: 44.0` (below the Y=64 plaza), and starry twilight sky.
- **No hostile natural spawns:** biome spawners are empty and spawn light level is 0.
- **All carved runes glow white:** every Chisel rune inside The Beginning is always `lit = true` (server-side when carved and client-side in `RuneRenderer`).
- **Clouds at the bottom:** soft blocky cloud clusters float below the plaza and bridges around Y=42–46 in addition to the dimension's cloud layer.

## Self-Healing Sanctuary & Void Safety

- **Sanctuary layout** (centered at `(0, 64, 0)`, built once on first entry via `BeginningSanctuary`):
  - Open-air circular plaza (radius 11, Y=64) in smooth quartz, calcite, polished deepslate trim, and hidden sea-lantern glow.
  - **11 outer ring plinths** (radius 8 around the plaza), one dedicated plinth per Totem Statue (`WARDING`, `KEEPING`, `GATHERING`, `FORTIFICATION`, `GROWTH`, `SEEKING`, `END`, `HERDING`, `CLEAR_SKIES`, `NORTH_WIND`, `UNDYING`), each accented with its totem's signature material and a front rune face that glows when its matching statue is placed.
  - **Elevated central Heart Altar** at `(0, 64, 0)` rising to Y=66 in emerald, amethyst, and quartz, with the statue spot at `(0, 67, 0)` dedicated to the **Totem of the Beginning**.
  - **4 cardinal narrow floating bridges** (3 blocks wide, Y=64) leading to 4 small open-air 9×9 platforms at distance 36, each holding a standing 4×5 Rune Gate:
    - **North (`z = -36`) — Overworld:** Mossy Stone Bricks + Emerald accents.
    - **East (`x = +36`) — The Nether:** Polished Blackstone + Gilded Blackstone accents.
    - **West (`x = -36`) — The End:** Purpur + End Stone Brick + Amethyst accents.
    - **South (`z = +36`) — The Sift:** Prismarine / Oxidized Copper + Coral-pink accents (dormant until The Sift exists in vanilla).
- **Self-healing (`BeginningSelfHeal`):**
  - Any block a player places in The Beginning (other than a valid Totem Statue on its matching plinth or the Totem of the Beginning on the unlocked Heart Altar) breaks after 60 ticks (3 s) and returns to the player's inventory (or drops near them if full; creative players don't receive duplicates), with `REVERSE_PORTAL` particles and `SCULK_CATALYST_BLOOM` sound.
  - Any sanctuary block a player destroys (other than taking a Totem Statue off a plinth or taking the Totem of Unending off the Finality pedestal) drops nothing and ripples back into its exact original block state (and original runes) after 60 ticks (3 s).
  - Falling below Y=32 gently blinks the player back onto the central plaza `(0.5, 65.0, 0.5)` with fall distance reset and zero void damage.
  - Even after Finality, The Beginning stays untouchable and self-healing (players may freely take Totem Statues back off their plinths).

## 14-Rune White Gates & Double-Back Progression

- **One justified new block (B15):** `bubbas_totems_artifacts:beginning_portal` (`BeginningPortalBlock`), implementing vanilla's `Portal` interface: pure luminous white shimmering portal pane, non-solid pass-through, light level 15, `HORIZONTAL_AXIS` property, `noLootTable()`.
- **Frame:** standard 4×5 ring of 14 blocks (including all 4 corners) with a 2×3 interior, along X or Z axis. Outside The Beginning, **any carvable full blocks** (`Runes.carvable`) work.
- **Patterns (`BeginningPatterns`):** each dimension (`overworld`, `the_nether`, `the_end`, `the_sift`) has a deterministic 14-rune sequence derived from the world seed (`server.overworld().getSeed()`). Matching checks both faces of the frame and both left-to-right and mirrored directions so players can build gates facing any cardinal direction.
- **Ignition:** carving the 14th matching rune lights all 14 frame runes white (with enchanting glyphs swirling toward the portal center) and fills the 2×3 interior with `beginning_portal`. Breaking a frame block or altering a frame rune collapses the portal.
- **Weathered Ruined Gates (`WeatheredGateStructure`):** rare Overworld surface structure (`spacing: 28`, `separation: 12`), a half-crumbled 4×5 stone/mossy-stone-brick frame with 5–7 of the 14 blocks still standing and their Overworld Chisel runes intact on both faces. Finding 2–3 gates reveals the full 14-rune Overworld pattern.
- **Double-back loop (`BeginningState`):**
  1. Entering from the Overworld automatically marks Overworld as **revealed** and **linked**, lighting the North Gate's 14 runes and white portal. Nether, End, and Sift frames stand blank and dark.
  2. Visiting the Nether or The End through normal gameplay marks that dimension as **revealed**: its 14-rune pattern appears carved and glowing white on its standing gate inside The Beginning (still no portal).
  3. Building and carving a copy 4×5 gate in that dimension ignites it; stepping through into The Beginning permanently marks that dimension as **linked**, igniting its standing gate's white portal inside The Beginning and recording the return gate position.
  4. Stepping into any lit standing gate in The Beginning returns the player to the last Beginning Gate they entered from in that dimension.

## Finality & The 5th Bridge

- **Gated Heart Altar:** placing `Totem of the Beginning` on `(0, 67, 0)` is refused (item stays in inventory with an actionbar status hint) until all 11 outer plinths hold their matching Totem Statues AND all available dimensions (Overworld, Nether, End) are linked.
- **Finality trigger:** once all 11 plinths are filled, all 3 available dimensions are linked, and `Totem of the Beginning` is placed on the Heart Altar, Finality permanently unlocks:
  - A radiant white ripple washes across the plaza and bridges.
  - A **5th ascending bridge** ripples into existence behind the Overworld Gate (north of `z = -41`, rising from Y=64 to Y=74) leading to the elevated **Finality Island** (`z = -74, y = 74`), where the **Totem of Unending** stands on a pedestal as a `TotemStatueBlock` (`TotemType.UNENDING`).
  - Afterward, players may take the other Totem Statues back off their plinths; Finality and the 5th bridge stay unlocked permanently.

## Totem of Unending & Gem-Armored Apparitions

- **Item:** `bubbas_totems_artifacts:totem_of_unending` (`TotemOfUnendingItem`), `stacksTo(1)`, `Rarity.EPIC`, `TotemType.UNENDING` (excluded from Relic Vault pedestals).
- **Active (Right-click):** in any linked dimension (outside The Beginning), opens a temporary 2×3 pure-white Beginning Gate in open air right in front of the player (lasts 30 s / 600 ticks, never overwrites solid blocks), setting a visible 30 s item cooldown sweep (B19). Stepping through links the player's return spot to where they opened it.
- **Passive ("Unending"):** while carried anywhere in the player's inventory (outside The Beginning) and off cooldown, a fatal blow does **not** kill the player or consume the totem. Instead, it sets health to 4.0 (2 hearts), clears fire and harmful effects, sets a visible 5-minute (6000-tick) cooldown sweep on the totem, and whisks the player straight to The Beginning's central plaza in a flash of white light.
- **Trade-off — Gem-Armored Apparitions (`ApparitionSpawner`):**
  - While carrying `Totem of Unending` outside The Beginning (non-peaceful, survival/adventure), hostile **Apparitions** spawn periodically near the player (every 900–1500 ticks, max 2 within 32 blocks).
  - Apparitions are styled undead (`Skeleton` / `Stray` / `WitherSkeleton` marked with `ModAttachments.APPARITION`), wearing iron/diamond/netherite armor socketed with **Infused Gems** (`bubbas_infused_gems`, B22), immune to sunlight, with a pale soul-and-end-rod particle trail.
  - On death, Apparitions **drop nothing** (zero loot, zero XP) and dissolve in a burst of white and soul particles.
  - Stashing the Totem of Unending in a chest or placing it as a statue immediately pauses Apparition spawns.

## Ideas (owner, not built)

- **Invisible pathways** (owner, 2026-12-17): walkable paths of barrier blocks out over the void, found by feel or by a hint, in the spirit of TUNIC's hidden routes. The field guide hints them before the player can find them (`specs/field-guide.md`, "The Beginning").

## Numbers (`BeginningTuning`)

| Constant | Value | Notes |
|---|---|---|
| `PLAZA_Y` | `64` | Plaza and 4 cardinal bridge deck height |
| `CLOUD_Y` | `44` | Cloud height below plaza |
| `VOID_RESCUE_Y` | `32` | Y threshold that blinks falling players back to plaza |
| `SELF_HEAL_TICKS` | `60` | 3 s before placed blocks return / broken sanctuary blocks ripple back |
| `PORTAL_TRANSITION_TICKS` | `20` | 1 s standing in a white Beginning Gate (0 in creative) |
| `TEMP_GATE_DURATION_TICKS` | `600` | 30 s lifetime of a Totem of Unending temporary gate |
| `UNENDING_PORTAL_COOLDOWN_TICKS` | `600` | 30 s visible cooldown sweep after opening a temporary gate |
| `UNENDING_SAVE_COOLDOWN_TICKS` | `6000` | 5 min visible cooldown sweep after a fatal-blow rescue |
| `UNENDING_SAVE_HEALTH` | `4.0F` | 2 hearts after Unending rescue |
| `APPARITION_INTERVAL_MIN_TICKS` | `900` | 45 s minimum between Apparition spawn attempts |
| `APPARITION_INTERVAL_MAX_TICKS` | `1500` | 75 s maximum between Apparition spawn attempts |
| `APPARITION_MAX_NEARBY` | `2` | Cap of live Apparitions within 32 blocks of a holder |
| `APPARITION_MIN_DIST` / `MAX_DIST` | `10` / `22` | Spawn ring around holder |
| `WEATHERED_GATE_MIN_RUNES` / `MAX_RUNES` | `5` / `7` | Intact blocks on a Weathered Ruined Gate |
| `WEATHERED_GATE_SPACING` / `SEPARATION` | `28` / `12` | Overworld structure set spacing (in chunks) |

## Not vanilla, and why

- `BeginningSanctuary` / `BeginningSanctuaryBuilder`: builds the sanctuary geometry with coordinate loops (`block-scan`), same as structure pieces.
- `ApparitionSpawner`: iterates server players to check who carries `Totem of Unending` (`player-loop`), because inventory scanning is per-online-player rather than a spatial entity query.
