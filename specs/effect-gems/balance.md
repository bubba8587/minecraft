<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: balance model and the owner's answers

Part of the [Bubba's Infused Gems spec](README.md).

The numbers live in `tools/gem-balance.py`. It reads the Minecraft version from `gradle.properties` and vanilla facts from that version's source (`build/mcsrc/<version>`, found in the main checkout when run from a worktree; it reads 26.4's `MobEffectIds`), checks every rule and generates `docs/research/effect-gems-balance.md` (and `build/gem-balance.html` for the browser): `python tools/gem-balance.py`. The generated page is the current model and lists the owner's answers to its questions; the decisions in this spec stand.

In short:

- **Scale:** worn strength is measured against the effect's strongest vanilla level (1.0).
- **Cap:** the build cap is **0.90** (`CAP`, owner). Weapons and harmful worn effects stay at it; each beneficial effect's worn total is rescaled to its own `worn_cap` ([per-effect worn caps](worn-effects.md#per-effect-worn-caps-owner-the-perfect-set-should-feel-much-more-impactful)).
- **Hits:** potency is measured against the strongest vanilla potion level; a hit lasts at most 8 s (the best weapon) and never less than the effect's floor (Owner's answers, Q15).
- **Gem strength:** potion x Base Power factor x enchant grade x material x matching run ([strength](design.md#strength)). Grades: weak 0.50, medium 0.75, strongest 1.00.
- **Drawbacks** are fixed and small: one weak drawback is 10 % of the effect's strongest level (`DRAWBACK_ONE`), a medium one 15 % (the grade ratio); drawbacks of one effect add up saturating under 20 % (`DRAWBACK_CAP`, `drawback_sum`).
- **Healing** returns at most 25 % of each non-lethal hit at 0.90 (26.9 % at 1.0).
- **Every 26.4 status effect is classified** as a craftable gem (from a potion or a vanilla item that carries the effect), a found-only gem, drawback-only (Bad Luck: too little effect to be worth a slot), or not a gem (`NOT_GEMS`, e.g. Bad Omen). Turtle Master is a combined gem of its own.

## Owner's answers to the balance model's questions (2026-11-14)

Numbers are the model page's question numbers; the model holds each answer in one named place.

- **Q1:** build cap **0.90** (`CAP`); beneficial worn totals use per-effect worn caps on top ([worn effects](worn-effects.md)).
- **Q2:** gold armor and weapons get a **diamond-level 0.93** magic bonus; netherite stays the only material at the cap.
- **Q3:** the **turtle helmet takes no gems** for now (tag `bubbas_infused_gems:not_socketable`).
- **Q4:** Resistance's 1.0 is **Resistance II** (40 %). No potion makes a plain Resistance gem: it is an "other" roll and a found-only gem.
- **Q5:** a combined **Turtle Master** gem (below).
- **Q6 (open):** the Healing gem's ceiling, 25 % of each survived hit at 0.90; the mod uses the model's value.
- **Q7:** drawback size stays 10 % / under 20 % until playtesting.
- **Q8:** Poison and Wither can roll as a beneficial gem's drawback, at the uncommon rarity weight ([rarity-weighted rolls](stations.md#rarity-weighted-rolls-owner)).
- **Q9:** a harmful gem's drawback rolls from every beneficial effect that works as a short effect on a target (all but Healing), minus its direct opposite.
- **Q10-12, 22-27, 29-30:** as modeled.
- **Q13:** Harming in armor mirrors the Healing gem: a survivable hit hurts up to 25 % more.
- **Q14:** harmful on/off gems in armor are **always on**. Worn Levitation always rises, slower than the potion ([worn effects](worn-effects.md#worn-effects)).
- **Q15, 18, 20 (hits):** potency against the strongest potion level; duration at most `MAX_HIT_SECONDS` 8 at the best weapon, x (s / cap)^0.5 below; never under the floor, so every hit does something. Floors: potency hits 4 s (`HIT_FLOOR_POTENCY_SECONDS`), Darkness 3 s, others 2 s (`HIT_FLOOR_SECONDS`); Regeneration long enough to heal 2 HP; Hunger at least 4.0 exhaustion per hit. Nausea and Glowing use their own dials ([what strength does on a hit](weapons.md)).
- **Q16:** weapon material is a factor.
- **Q17:** bows, crossbows, tridents, maces stay diamond-level (per-weapon tuning backlogged).
- **Q19:** **Healing and Harming on a weapon strike every hit**, no charge: `HIT_STRIKE_HARM` 2.5 / `HIT_STRIKE_HEAL` 2.0 per hit at 1.0 (best weapon 2.25 / 1.8, under Sharpness V's +3), at least `HIT_STRIKE_FLOOR` 1.0.
- **Q21:** Wither's 1.0 is the **Wither boss's skull, Wither II** (1 HP/s).
- **Q28:** Hero of the Village gems stay, at most **30 %** cheaper trades (`HERO_BEST_DISCOUNT`).
- **Q31:** a gem and a vanilla effect of the same kind: **the stronger applies** (rule `gem_vs_potion`).
- **Q32:** undead follow vanilla's inversion (rule `undead_inversion`). Worn Healing makes a survivable hit on an undead wearer hurt up to 25 % more; worn Harming gives it up to 25 % back; no passive damage or healing. On weapons, Harming heals undead targets and Healing hurts them. Poison and Regeneration do nothing to undead.
- **Q33:** **Invisibility** is stealth that scales with strength: hidden on the locator bar from 0.5 (`INVISIBILITY_LOCATOR_HIDE_AT`), and only the perfect complete set (`INVISIBILITY_FULL_AT`, its worn cap) gives real vanilla invisibility (rule `invisibility_stealth`).
- **Q34:** enchant odds and preview ([enchanting](stations.md#enchanting)).

**Turtle Master gem (Q5).**

- One gem effect `turtle_master`: a mod status effect `bubbas_infused_gems:turtle_master` (vanilla has none), Turtle Master's potion color, named "Turtle Master".
- Brewed from Turtle Master potions of every form and variant.
- Both parts scale with the same strength against the strong potion: Resistance IV (80 % less damage) and Slowness VI (90 % slower). The best build (its worn cap, 1.0): 80 % less damage and 90 % slower.
- The Slowness is part of the effect (full strength, owner), never a drawback, and doesn't make the gem harmful. Its roll table is a beneficial gem's, without Slowness as a drawback since it already has it.
- Against Resistance gems and a vanilla Resistance effect, the strongest damage reduction applies. `/gems` shows one line per part.
- **Worn: shell up (owner; the full set made walking near-impossible).** Both worn parts apply only while the wearer sneaks, and for `shell_linger_ticks` (10, half a second) after, so tapping sneak can't flick it. Code: `WornEffects.shelled`, `shellTick`; the slowness modifier uses the `wet/` id like Conduit Power's and is added and removed per tick; balance flag `sneak_only`. Mobs never sneak, so they never get it.
- On a weapon it puts both parts on the target, unchanged by the sneak rule.
- Test: `GemsEverywhereGameTest.everyGemWorksInArmor` (off walking, on sneaking, lingers 10 ticks, then drops).
