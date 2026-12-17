<!-- dte:C6,B15,B17,B18,B19,B22 -->
# Totems & Artifacts: The Beginning & Totem of Unending

Part of the [Bubba's Totems & Artifacts spec](README.md). Background brainstorm: `docs/research/the-beginning-dimension.md`.

Owner's design (2026-12-17): a tiny, serene, open-air floating nexus dimension inspired by TUNIC's Far Shore and our Totems, entered through 14-rune pure-white portals, connecting all four Minecraft dimensions (Overworld, Nether, End, and future-proofed for The Sift), and culminating in a post-Ender-Dragon Finality ritual that awards the **Totem of Unending**.

## The Beginning dimension (`nexus/`)

- **Dimension ID:** `bubbas_totems_artifacts:the_beginning` (`dimension/the_beginning.json`, `dimension_type/the_beginning.json`, `worldgen/biome/the_beginning.json`).
- **Look:** Empty void flat generator (`layers: []`), twilight teal sky (`#1a4e66`) and misty teal fog (`#1e5f74`), soft ambient light (`0.25`), **clouds floating below the platforms** (`visual/cloud_height: 56.0`, platforms at `Y = 80`), peaceful with no natural mob spawns, no sleeping.
- **All carved runes glow permanently** inside The Beginning (both server `lit = true` and client `RuneRenderer` always lit in this dimension).
- **Layout** (`BeginningSanctuary`, centred at `(0, 80, 0)`):
  - Open-air circular central plaza (radius 8, smooth quartz, calcite, polished tuff, gold trim, glowing white floor runes).
  - Elevated central **Heart Altar** at `(0, 80, 0)` (emerald, amethyst, chiseled quartz; statue spot at `(0, 82, 0)`) reserved for the **Totem of the Beginning**.
  - **11 outer-ring plinths** around the plaza, one for each other Totem Statue (`WARDING`, `KEEPING`, `GATHERING`, `FORTIFICATION`, `GROWTH`, `SEEKING`, `END`, `HERDING`, `CLEAR_SKIES`, `NORTH_WIND`, `UNDYING`).
  - **4 narrow 3-wide floating bridges** (length 9) radiating in the cardinal directions to 7×7 dimension-themed platforms, each holding a standing 4×5 Rune Gate:
    - **North (Overworld):** Mossy Stone Bricks + Emerald corners.
    - **East (Nether):** Polished Blackstone + Gilded Blackstone corners.
    - **West (The End):** Purpur + End Stone Bricks + Amethyst accents.
    - **South (The Sift):** Prismarine Bricks + Oxidized Copper + Coral accents (dormant until The Sift exists in vanilla).
- **Self-healing sacred space:**
  - Any non-statue block placed in The Beginning pops back into the placer's inventory (or drops near them if full) after `SELF_HEAL_TICKS` (60 ticks / 3 s) with reverse-portal motes and a low sculk sound.
  - Any sanctuary block broken drops nothing and ripples back into place after `SELF_HEAL_TICKS` (60 ticks / 3 s).
  - Falling below `VOID_RESCUE_Y` (58) blinks the player safely back to `(0.5, 81.5, 0.5)` with reset fall distance.
  - Even after Finality, The Beginning remains self-healing; players may take their other Totem Statues back off the plinths.

## 14-rune pure-white gates & double-back progression (`nexus/BeginningGates`, `nexus/BeginningPatterns`, `nexus/BeginningPortalBlock`)

- **New block (B15 reason):** `bubbas_totems_artifacts:beginning_portal` — the pure luminous white portal pane inside a lit 14-rune gate. Needs real inside-block collision/teleport detection, pass-through physics, light emission 15, and pure-white portal rendering (matching vanilla `NetherPortalBlock`), which display entities cannot cleanly provide.
- **Frame rule:** A standard Nether-portal-sized 4×5 ring (**14 carvable full blocks** including all 4 corners, surrounding a 2×3 interior). **No explicit material is required** outside The Beginning — any full blocks carvable by the Chisel work.
- **Per-dimension 14-rune patterns (`BeginningPatterns`):** Each dimension (`OVERWORLD`, `NETHER`, `END`, `SIFT`) has its own world-seed-derived 14-rune pattern (0..25). Both front-to-back orientations (normal and horizontally mirrored) match so players can carve from either side.
- **Overworld discovery — Weathered Ruined Gates (`nexus/RuinedBeginningGateStructure`, `nexus/RuinedBeginningGatePiece`):**
  - Rare surface ruins in Overworld land biomes (`spacing 28`, `separation 12`): a half-crumbled 4×5 stone/mossy-stone/tuff gate frame with **5 to 7 of the 14 blocks** standing and their Overworld pattern runes already carved.
  - Finding 2–3 ruined gates reveals all 14 Overworld runes so the player can enter The Beginning early.
- **Double-back loop:**
  - On first arrival from the Overworld, only the **Overworld Gate** in The Beginning has a white portal; the Nether, End, and Sift frames stand blank and dark.
  - Once a player visits the Nether, The End (or The Sift) the normal way, that dimension's **full 14-rune pattern appears carved and glowing white** on its frame inside The Beginning — still **without** a white portal.
  - The player reads the pattern in The Beginning, doubles back to that dimension the normal way, builds a copy 4×5 gate and carves those 14 runes → its pure-white portal ignites, and stepping through **ignites that dimension's white portal inside The Beginning permanently**, linking both sides.

## Finality & the 5th bridge (`nexus/BeginningSanctuary`)

- **Gated Heart Altar:** Attempting to place the **Totem of the Beginning** on `(0, 82, 0)` before all 11 other Totem Statues are placed on the outer ring (and all available dimensions — Overworld, Nether, End — are linked) is refused and returns the totem to the player's inventory.
- **Finality trigger:** Once all 11 other statues are on the ring, all available dimensions are linked, and the **Totem of the Beginning** is placed on the Heart Altar:
  - A white-and-gold glyph/ripple wave washes across the sanctuary.
  - A **5th ascending bridge** ripples into existence **behind the North Overworld Gate** (walk around the Overworld gate, then climb up 14 steps) to the elevated **Finality Island** holding a pedestal with the **Totem of Unending** statue.
  - Awards advancement `bubbas_totems_artifacts:the_beginning_finality`.

## Totem of Unending & Apparitions (`unending/TotemOfUnendingItem`, `unending/Apparitions`)

- **Item:** `bubbas_totems_artifacts:totem_of_unending`, `stacksTo(1)`, `Rarity.EPIC`, extends `StatueTotemItem` (`TotemType.UNENDING`, decorative statue).
- **Active (right-click):** Opens a temporary pure-white **Beginning Gate** (2×3 portal panes, lasting `TEMP_GATE_LIFETIME_TICKS` = 400 ticks / 20 s) right in front of the player in any linked dimension, with a `UNENDING_GATE_COOLDOWN_TICKS` (600 ticks / 30 s) cooldown sweep (B19). Stepping in records a personal return anchor so stepping back out of that dimension's gate returns you to where you summoned it.
- **Passive ("Unending"):** While carried in the inventory and off `UNENDING_SAVE_COOLDOWN_TICKS` (6000 ticks / 5 min) cooldown sweep, a fatal blow does **not** kill the player or consume the totem: it sets health to `2.0F` (1 heart), clears fire and harmful effects, plays a white burst, starts the cooldown sweep, and blinks the player straight to The Beginning's central plaza.
- **Trade-off — Apparition mobs (`Apparitions`):**
  - While carried in a survival/adventure player's inventory outside The Beginning (not Peaceful), hostile **Apparition** mobs spawn around the player every `APPARITION_INTERVAL_TICKS` (300 ticks / 15 s, up to `APPARITION_MAX_NEAR` = 4 within 32 blocks).
  - Apparitions wear iron/gold/diamond armor (`APPARITION_ARMOR_CHANCE` = 0.85) socketed with Infused Gems (`bubbas_infused_gems:socket_random_gems` modifier, B22), emit subtle white/soul particles, and **drop no items and no XP** on death — vanishing in a burst of white/soul particles.

## Numbers (`nexus/BeginningTuning`)

| Setting | Value | Constant |
|---|---|---|
| Sanctuary floor Y | 80 | `SANCTUARY_Y` |
| Cloud height | 56.0 | `dimension_type/the_beginning.json` |
| Void rescue Y | 58 | `VOID_RESCUE_Y` |
| Self-heal delay | 60 ticks (3 s) | `SELF_HEAL_TICKS` |
| Portal immunity cooldown | 60 ticks (3 s) | `PORTAL_COOLDOWN_TICKS` |
| Ruined gate spacing / separation | 28 / 12 chunks | `structure_set/ruined_beginning_gates.json` |
| Ruined gate intact runes | 5–7 of 14 | `RUINED_MIN_RUNES`, `RUINED_MAX_RUNES` |
| Pocket Beginning Gate lifetime | 400 ticks (20 s) | `TEMP_GATE_LIFETIME_TICKS` |
| Pocket Gate cooldown | 600 ticks (30 s) | `UNENDING_GATE_COOLDOWN_TICKS` |
| Unending death-blink cooldown | 6000 ticks (5 min) | `UNENDING_SAVE_COOLDOWN_TICKS` |
| Apparition spawn interval / cap | 300 ticks (15 s) / 4 | `APPARITION_INTERVAL_TICKS`, `APPARITION_MAX_NEAR` |
| Apparition armor chance | 0.85 | `APPARITION_ARMOR_CHANCE` |
