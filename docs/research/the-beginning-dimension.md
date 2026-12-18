<!-- dte:C6,B15,B17,B18,B19,B22 -->
# The Beginning Dimension — Design & Brainstorm (2026-12-17)

Owner design brainstorm for **The Beginning**, a tiny, serene floating nexus dimension in **Bubba's Totems & Artifacts** (`bubbas_totems_artifacts`), inspired by **TUNIC's Far Shore** and our **Totems, Statues, and Chisel Runes**.

## 1. Core Identity & Atmosphere
- **A mirror to The End:** The End is where the world breaks apart; **The Beginning** is the quiet, liminal space *before* — a tiny cluster of open-air floating platforms suspended in a calm, luminous twilight teal-and-indigo starry void.
- **Clouds at the bottom:** Soft blocky clouds float below the platforms around the bottom of the void (static or gently suspended beneath the bridges).
- **Peaceful & untouchable:** No hostile natural spawns. Every carved rune inside The Beginning **glows white all the time** (`lit = true`).
- **Self-healing sacred space:**
  - Any block a player **places** in The Beginning (other than valid Totem Statues on their plinths) breaks after a few seconds and **returns to the player's inventory** (or drops near them if full) with reverse-portal motes and a low sculk sound.
  - Any block a player **destroys** drops nothing and **ripples back into place** after a few seconds.
  - Falling off a bridge/platform does not kill you in the void: it gently blinks you back onto the central plaza.
  - Even after Finality, The Beginning remains untouchable (players may take their other Totem Statues back off the plinths, but cannot permanently alter the sanctuary).

## 2. Entering The Beginning & The 14-Rune White Gates
- **The Gate:** A **5×5 ring of 16 blocks**: 14 rune stones (corners included) and two plain keystones at the bottom and top centre (first sketched as a 4×5 Nether-portal ring; made 5 wide so gates centre on the sanctuary's 3-wide bridges).
  - **No explicit frame material required** in the Overworld, Nether, End, or Sift — **any carvable full blocks** (`Runes.carvable`) work, so players can blend gates into their own builds.
  - You must carve that dimension's **secret 14-rune pattern** with the **Chisel** onto all 14 blocks of the frame.
  - When all 14 runes match, all 14 runes glow white, enchanting glyphs swirl inward, and a **pure luminous white portal** ignites inside the frame (3×3 interior).
- **Discovering the Overworld's 14-Rune Pattern (Early Discovery):**
  - Rare **Weathered Ruined Gates** generate in the Overworld: half-crumbled 5×5 stone frames with a subset of blocks (5–7 of 14) still standing and their Chisel runes intact.
  - Finding 2–3 weathered ruined gates lets a player piece together the world's seeded 14-rune Overworld pattern and enter The Beginning early — just like reaching TUNIC's Far Shore early, before most of it is awake.

## 3. Dimension-Changing Nexus & The Double-Back Loop
- **Open-air layout:** From the central open-air circular plaza, **four narrow floating bridges** radiate in the four cardinal directions to four small open-air square platforms, each holding a **standing 5×5 Rune Gate** built from dimension-themed blocks (visual landmarks only):
  1. **North — Overworld:** Mossy Stone Bricks + Emerald accents.
  2. **East — The Nether:** Polished Blackstone + Gilded Blackstone accents.
  3. **West — The End:** Purpur + End Stone Brick + Amethyst accents.
  4. **South — The Sift:** Prismarine / Oxidized Copper + Coral-pink accents (ready for Minecraft's upcoming 4th dimension; dormant until The Sift exists in vanilla).
- **The Double-Back Progression (Zero Skipping):**
  1. **First visit from Overworld:** Only the **Overworld Gate** glows with a pure white portal. The Nether, End, and Sift gate frames stand **blank and dark** (no runes, no portal).
  2. **After visiting another dimension the normal way** (e.g., entering the Nether or The End for the first time): that dimension's **full 14-rune pattern appears carved and glowing white** on its standing gate frame inside The Beginning — still **no white portal** yet.
  3. **Double back:** The player reads/copies the revealed 14-rune pattern in The Beginning, returns to the Overworld, travels to the Nether (or End / Sift) the normal way, and **builds & carves a copy 5×5 gate** there.
  4. **Link complete:** The copy ignites with a pure white portal; stepping through into The Beginning **ignites that dimension's white portal inside The Beginning permanently**, unlocking fast nexus travel between all linked dimensions (each gate returns you to the last Beginning Gate you entered from in that dimension).

## 4. The Totem Sanctuary & Finality (Post-Ender-Dragon Capstone)
- **No perk-per-totem:** Placing Totem Statues in The Beginning is a **Finality ritual** uniting all dimensions and all totems (beyond the Ender Dragon).
- **Outer Ring Plinths:** Low stone plinths ring the central open-air plaza — **one dedicated plinth for every other Totem Statue** (`Warding`, `Keeping`, `Gathering`, `Fortification`, `Growth`, `Seeking`, `The End`, `Herding`, `Clear Skies`, `North Wind`, `Undying` — 11 plinths). Placing the matching Totem Statue lights its plinth runes.
- **Gated Heart Altar (Totem of the Beginning):**
  - At the exact center sits an elevated emerald, amethyst, and quartz **Heart Altar** dedicated to the **Totem of the Beginning**.
  - **You cannot place the Totem of the Beginning there until all the other Totem Statues are placed around the ring** (and all available dimensions are linked). Attempting to place it early returns the totem to your inventory.
- **The 5th Bridge (Behind the Overworld Gate):**
  - Once every other Totem Statue is on its plinth and the **Totem of the Beginning** is placed on the Heart Altar, Finality triggers:
  - A radiant white ripple washes across the plaza and bridges, and a **5th ascending bridge** ripples into existence **behind the Overworld Gate** (walk around the Overworld gate, then climb up) leading to an elevated **Finality Island**.
  - After Finality, the player **may take the other Totem Statues back** off their plinths (the 5th bridge and Finality stay unlocked), while The Beginning remains self-healing and untouchable.

## 5. The Reward: Totem of Unending
Found waiting on the **Finality Island** (pedestal / statue).
- **Active (Right-click):** Opens a temporary pure-white **Beginning Gate** right in front of you in any linked dimension (step in, use the nexus, step back out to where you opened it), on a visible cooldown sweep (B19).
- **Passive ("Unending" — TUNIC Death → Far Shore):** While carried in your inventory and off a long visible cooldown sweep, a **fatal blow does not kill you or consume the totem**: instead, in a flash of pure white light and runes, it **whisks you straight to The Beginning** with minimal health and cleared fire/harmful effects.
- **Trade-off — Gem-Armored Apparitions:** (since replaced: Apparitions became Echoes, the carrier's own ghost; see `specs/totems-artifacts/echoes.md`.)
  - While the **Totem of Unending** is in your inventory (outside The Beginning), hostile **Apparition mobs** spawn around you more often.
  - Apparitions often wear **armor socketed with Infused Gems** (`bubbas_infused_gems`, B22).
  - When killed, Apparitions **drop nothing** (no loot, no XP) and dissolve in a burst of white/soul particles — keeping endgame survival dangerous without creating a farm.
  - Stashing the totem in a chest or placing it as a statue pauses Apparition spawns cleanly.

## 6. Technical & Repo Rules Notes
- **Mod:** `mods/bubbas_totems_artifacts/` (already depends on `bubbas_reworked_mobs`, `bubbas_reworked_beacons`, `bubbas_infused_gems`, `bubbas_world_tweaks`).
- **B15 (Fewest New Blocks):**
  - The entire Beginning sanctuary, bridges, gates, and clouds use **vanilla blocks** + existing `totem_statue` + existing chunk-attached **Chisel runes** (`ModAttachments.RUNES`).
  - **One justified new block:** `bubbas_totems_artifacts:beginning_portal` — the pure luminous white portal pane inside a lit 14-rune gate (needs inside-block collision/teleport trigger, non-solid pass-through, light emission 15, and pure-white portal rendering, matching vanilla `NetherPortalBlock`).
- **26.4 Dimension Setup:** Data-driven `dimension_type` (`bubbas_totems_artifacts:the_beginning`) with `visual/sky_color`, `visual/fog_color`, `visual/cloud_height` below platform Y, `ambient_light`, fixed twilight/starlight sky, and a void `flat` generator (`dimension/the_beginning.json`).
- **Art (B16):** `totem_of_unending` 16x and 32x textures + statue model + `beginning_portal` 16x/32x pure-white shimmering texture, all logged in `docs/art-todo.md`.
