<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Grave Talisman

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's idea, deliberately loose: "a talisman that faintly glows near undead." Item `bubbas_totems_artifacts:grave_talisman`; working name, the owner may rename it.

- **Getting one (owner): found only, no recipe.** See the loot table above; also relic vault chests (weight 2) and the creative tab. A rare find on sleepers is an unbuilt idea.
- **What it does:** glows when undead are near, brighter the closer; nothing else. Undead = Reworked Mobs' sleeper blocks (through the hook) and any entity in `#minecraft:undead`.
- **Levels (`talisman/GraveTalisman`):** nearest undead within 40 blocks of the holder's eyes: faint; within 24: bright; within 12: brightest; none: off (`TotemsTuning.TALISMAN_RANGE`, `TALISMAN_BRIGHT_WITHIN`, `TALISMAN_BRIGHTEST_WITHIN`). The owner found shorter ranges too short; at sprint speed (about 5.6 blocks/s) faint gives about 7 s of warning.
- **Where it shows:** in either hand and as the icon in hotbar and inventory, for the local player's own talismans only. Held by others, dropped, in item frames: dark.
- **How (client only, no packets):** `client/talisman/GraveTalismanGlow` runs every 5 ticks (`TALISMAN_SEARCH_INTERVAL_TICKS`) while the player carries a talisman: sleepers via the hook (loaded chunks only) plus one entity box query for `#minecraft:undead`, keeping the nearest. Nothing runs without a talisman. The search is on plain `Level`, so a server game test can check it.
- **Visual:** `items/grave_talisman.json` is a `range_dispatch` on the numeric item model property `bubbas_totems_artifacts:grave_talisman_glow` (registered into `BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE`).
  - Levels 1-3 are a `composite` of the flat item and a gem cuboid (`models/item/grave_talisman_glow_<n>.json`, `light_emission` 5 / 10 / 15), because a flat `item/generated` layer can't carry `light_emission`.
  - All share `item/grave_talisman_held`, which raises the first-person pose so the gem is on screen. No particle or sound.
- **Art:** drawn pixel by pixel at 16x and natively at 32x by `tools-local/make_talisman_textures.py` (`TALISMAN` / `TALISMAN_32`): an arched gravestone pendant on a twisted cord with a gem lit in 3 steps; details in `docs/art-todo.md`.
- **Prior art:** nothing on Modrinth senses undead with an item. Closest: Slime Amulet (MIT, glows in slime chunks), Hostile Awareness, Player Radar. The idea is Sting from The Hobbit.
