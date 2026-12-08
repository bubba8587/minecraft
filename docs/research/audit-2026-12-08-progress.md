<!-- dte:A4,B17,C8 -->
# Audit Fix & Parasitic Progress Report (2026-12-08)

Progress snapshot against `docs/research/audit-2026-12-08.md` and the Parasitic investigation/nerf request. Five parallel audit-fix subagents were stopped mid-run by third-party model quota exhaustion; their partial edits remain uncommitted and untested in the local working tree.

---

## 1. Completed & Pushed (`af5c5ff` on `develop`)

### Parasitic spawn-frequency investigation
Simulated vanilla 26.3 enchanting-table selection against the extracted 26.3 enchantment data:

1. **Broad item pool:** `supported_items: #minecraft:enchantable/durability` puts Parasitic in the candidate pool for almost every piece of gear, rather than a single tool/armour class.
2. **No table-level conflicts:** On multi-enchant rolls, mutually exclusive families (Protections, damage enchantments) drop out after one is picked, while Parasitic never dropped out—so its share grew on high-level rolls.
3. **Five acquisition channels:** Listing it in `#minecraft:non_treasure` automatically included `#minecraft:on_mob_spawn_equipment` and `#minecraft:on_traded_equipment` on top of the enchanting table, librarian books, and random loot.

At weight 2 and level 30, Parasitic rolled on ~30% of enchanted armour, tools, and tridents (~40% of fishing rods and shears)—as often as Fortune on a pickaxe, and more often than every Protection type except Protection itself.

### Parasitic changes (`af5c5ff`)
- **Rarity & channels:** Lowered weight `2 -> 1` (~20% at level 30, matching Thorns on a chestplate). Replaced `#minecraft:non_treasure` with explicit `#minecraft:in_enchanting_table`, `#minecraft:tradeable`, and `#minecraft:on_random_loot` tags so it stays off mob spawn gear and villager-traded tools/armour.
- **Bite nerf (less heal, more hurt):**
  - Level I: max health `1.0 -> 1.5`, max durability `20 -> 15` (10 durability/HP)
  - Level II: max health `1.5 -> 2.25`, max durability `35 -> 25` (~11 durability/HP)
  - Level III: max health `2.0 -> 3.0`, max durability `55 -> 40` (~13.3 durability/HP)
- **Bug fixes:**
  - `Parasitic.bite` now mends before calling `player.hurtServer(...)` (reverting if damage doesn't land), so a lethal bite drops the item repaired.
  - `Parasitic.NEXT_BITE` is cleared on `SERVER_STOPPED`.
  - Added mutual exclusivity with `bubbas_reworked_mining:true_unbreaking` via `#bubbas_reworked_mining:exclusive_set/true_unbreaking` (placed on Reworked Mining's side per B22 `oneModSet`).
- **Tests & docs updated:** `ParasiticGameTest` (5/5 passed, including milestone `lethalBiteStillMends` and `foundOnlyWhereListed`), `BubbasReworkedMiningCoreGameTest` (True Unbreaking exclusion passed), `specs/world-tweaks/parasitic.md`, `specs/world-tweaks/tests.md`, `specs/reworked-mining.md`, and the corresponding `player-docs/` pages. `tools/ci-checks.sh` and `dte.py validate --as B` passed.

### Open design question
- Weight 1, dropping mob/villager gear, and the new bite caps are marked *(default)* in `specs/world-tweaks/parasitic.md`. If ~20% at the table still feels too common, the next step is moving Parasitic to `#minecraft:treasure` (off the enchanting table entirely, like Mending).

---

## 2. Partial Uncommitted Work in Local Working Tree (Untested)

When the five fixers hit the third-party quota limit, they had edited 23 files locally (not compiled, tested, or committed):

- **Infused Gems (audit 1.1, 1.9):**
  - `mods/bubbas_infused_gems/src/main/java/io/github/bubba8587/bubbas_infused_gems/loot/GemLoot.java`
  - `tools/gem-balance.py`
- **World Tweaks (audit 1.2, 1.8):**
  - `mods/bubbas_world_tweaks/src/main/java/io/github/bubba8587/bubbas_world_tweaks/golem/stoker/StokerCooking.java`
  - `mods/bubbas_world_tweaks/src/main/java/io/github/bubba8587/bubbas_world_tweaks/mixin/PlayerRopeMixin.java`
  - `mods/bubbas_world_tweaks/src/main/java/io/github/bubba8587/bubbas_world_tweaks/rope/RopeSwingPhysics.java`
- **Reworked Mobs (audit 1.3):**
  - `mods/bubbas_reworked_mobs/src/main/java/io/github/bubba8587/bubbas_reworked_mobs/undead/FireWard.java`
  - `mods/bubbas_reworked_mobs/src/main/java/io/github/bubba8587/bubbas_reworked_mobs/creeper/CreeperFuseGoal.java`
  - `mods/bubbas_reworked_mobs/src/main/java/io/github/bubba8587/bubbas_reworked_mobs/spider/WebSettleGoal.java`
  - `mods/bubbas_reworked_mobs/src/main/java/io/github/bubba8587/bubbas_reworked_mobs/bogged/BoggedLurk.java`
- **Totems & Artifacts (audit 1.6, 1.10 North Wind):**
  - `mods/bubbas_totems_artifacts/src/client/java/io/github/bubba8587/bubbas_totems_artifacts/client/chisel/RuneParticles.java`
  - `mods/bubbas_totems_artifacts/src/client/java/io/github/bubba8587/bubbas_totems_artifacts/client/mixin/NorthWindClickLogMixin.java`
  - `mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/statue/TotemStatueBlock.java`
  - `mods/bubbas_totems_artifacts/src/gametest/java/io/github/bubba8587/bubbas_totems_artifacts/test/NorthWindGameTest.java`
  - `specs/totems-artifacts/chisel.md`, `specs/totems-artifacts/north-wind.md`, `specs/totems-artifacts/statues.md`
- **Test World & Shots (audit 3):**
  - `mods/testworldshots/src/gametest/java/io/github/bubba8587/testworldshots/test/TestWorldShots.java`
  - `testworlds/builder/data/bubba_testworld/function/showcase.mcfunction`
  - `testworlds/builder/data/bubba_testworld/function/wing_glimmer.mcfunction`
  - `testworlds/builder/data/bubba_testworld/function/wing_wanderers.mcfunction`
  - `specs/testworld/layout.md`, `specs/testworld/new-wing.md`, `specs/testworld/screenshots.md`

---

## 3. Remaining from `docs/research/audit-2026-12-08.md`

Everything in `docs/research/audit-2026-12-08.md` outside Parasitic remains to be finished, verified with Gradle/CI checks, and committed (including reviewing and completing the 23 partially edited files above).
