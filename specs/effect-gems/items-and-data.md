<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: items, data, tooltips, color, textures (as built)

Part of the [Bubba's Infused Gems spec](README.md).

Technical choices, not leaves: change them freely when a better way turns up.

## Numbers from one place

- `python tools/gem-balance.py` (or `--export`) writes `src/main/resources/bubbas_infused_gems/balance.json` and the brewing recipe files; `--check` also fails when either is stale.
- `balance.json` holds every factor, curve constant, tier table, roll pool and weight, inverse pair, drawback size, hit duration and floor, rule, and the model's example builds. The mod reads it once at startup (`balance/Balance`). The few numbers the Java code holds itself (hit floor, worn-effect refresh, poison/wither damage interval, Oozing slime reach, brewing witness radius) are in `InfusedGemsTuning`.
- In the script:
  - `WORN`: how each effect is realised worn (attributes with amount x s; curves `pow`, `odds` and `step:<threshold>`; hook constants; flags `wet_only`, `always_on`, `full_at`, `death_chance`, `hurt_chance`, `sneak_only`).
  - `HIT_UNIT`: per-hit rates. `HIT_CURVES`: the per-effect hit dials.
  - `RULES`: the answers the mod reads (`gem_vs_potion`, `undead_inversion`, `invisibility_stealth`).
  - `ITEM_SOURCES`: the bottle-slot items of item-sourced gems.
  - `LOOT`, `LOOT_PLACES`, `MOB_GEMS`, `TRIAL_EQUIPMENT`: the one loot table; the script writes the loot data files from them.

## Items and data

Two items, `bubbas_infused_gems:infused_gem` and `bubbas_infused_gems:gem`, one model each, no blocks (B15). Components:

- `bubbas_infused_gems:infused_gem`: `{effect, variant: "normal"|"long"|"strong", form: "normal"|"splash"|"lingering"|"item", infusion: 1-6}`.
- `bubbas_infused_gems:gem`: `{effect, infusion: 1-6 (Base Power), tier: 1-3 (Enchant row), main: 0-1 (0 = drawback only), other?: {effect, strength}, drawback?: {effect, strength}, potion_level?: 0-3, main_grade?: 0-3}`. `potion_level` (the tooltip's Infusion row) and `main_grade` (its Enchant row) are recorded when the gem is made; 0 means unrecorded (older gems, tests) and the tooltip works them out from the main strength. Strengths are gem quality: the main is potion x Base Power x grade, an "other" is Base Power x grade, a drawback is its fixed size.
- `bubbas_infused_gems:socketed_gems`: a list of up to 3 `gem` values on armor and weapons.

Details:

- `effect` is a status effect id: vanilla's, or `bubbas_infused_gems:turtle_master` (`balance.json` effect `id`).
- Infused Gem names come from the data ("Infused Gem: Base Power III, Speed (Splash)"); a finished gem is named "Gem". A drawback-only gem is named like any gem (owner).
- Tooltips go through Fabric's `ItemComponentTooltipProviderRegistry`.

## Tooltips (owner, 2026-11-25)

- **Infused Gem:** the name (above), then one grey line: "Strong potion, up to Enchant III" (the variant and the form's highest tier), or "Up to Enchant III" for item-sourced gems.
- **Finished gem:** grey level rows, then effect lines (`Gem.addToTooltip`):

  ```
  Gem
  Base Power V        (grey: the infusion level, I-VI)
  Infusion III        (grey: the potion it was brewed with: normal I, long II, strong III; item-sourced gems III)
  Enchant III         (grey: the main effect's grade: weak I, medium II, strongest III; an inverted gem's drops one)
  + Speed             (main effect, jewel color)
  + Minor Haste       (extra "other" effect; "Minor" = weak roll, no word = medium)
  - Minor Poison      (drawback, red; "Minor" = weak size)
  ```

  - Exact strengths (as %, dark grey after each "+" line) show only with advanced tooltips (F3+H). No "Tier N" line and no "(69%)" brackets otherwise.
  - A drawback-only gem shows its rows and just the "-" line.
- **Socketed gear:** "Gems (n):", then per gem a row "◆ Speed" (a drawback-only gem: "◆ - Poison" in red), with its extra effect ("+ ...") and drawback ("- ...") indented under it. No levels or percentages there.
- **Beacon screen:** the gem's "+"/"-" effect lines (no level rows), then the beacon's own lines.
- `/gems` keeps real values and the bracketed share ([the /gems command](command.md)).
- An inventory screen of combined effects is parked in `BACKLOG.md`; `/gems` covers it for now.
- The creative tab holds a Base Power VI Infused Gem (lingering, or item form for item-sourced gems) and a perfect Gem of each of the 40 gem effects (`balance.json` has 41; Bad Luck is drawback-only).

## Color

- A custom item tint source `bubbas_infused_gems:gem_color` reads the gem's own component and returns the effect's potion color (Turtle Master: its potion's). No color is stored, and one model covers every effect.
- Chosen over potion contents (a finished gem has several effects, and potion contents add potion tooltip lines) and over stored custom_model_data colors.
- The color is pushed toward full saturation (+55 % of the way) and brightness (+35 %), same hue (`GemColorSource.jewel`).
- The gem model has two layers: the tinted body and an untinted shine layer.
- **Tooltip colors:** gem lines (and `/gems`) use the same jewel color (`gem/GemColors`) with brightness at least 0.8, so dark effects (Weakness, Wither, Darkness, Bad Luck, Mining Fatigue, Blindness) read clearly; drawbacks stay red.

## Textures

- Placeholders drawn by `tools/gem-textures.py` from shapes (not AI), at 16x and 32x, plus the icon. `tools/texcheck.py` passes.
- Body: tinted, including a dark rim in the gem's own color. Shine: untinted white glints and a lit rim (file `*_outline.png`).
- The finished gem is a regular octagon seen from above (owner). Both gems' rims are one solid mid-dark shade of the gem's own colour (40 % brightness; owner, 2026-11-23: less border contrast). A cut-gem redesign with iridescence was tried the same day and reverted (owner: "really bad"). Finished gems always show the enchantment glint (owner, 2026-11-23; `DataComponents.ENCHANTMENT_GLINT_OVERRIDE` true by default on the `gem` item); infused gems don't.
- Not done: real textures made by a person.
