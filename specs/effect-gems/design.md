<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: core design (owner decisions)

Part of the [Bubba's Infused Gems spec](README.md).

## Where gems go

- **Data on the item via vanilla stations, no new GUI.** A smithing table adds a gem (like a trim); a grindstone removes it and returns the gem (like stripping enchantments). The gem is stored on the item and shown in its tooltip.
- **Slots:** 3 on every armor piece, any material; 2 on every weapon. The turtle helmet takes none (owner).
- **Any gem can go into armor or a weapon; the slot decides who its effects reach.** Armor: the wearer. Weapon: what the weapon hits (bows and crossbows: the arrow). There are no armor-only or weapon-only gems. A Poison gem in one's own armor poisons the wearer (intentionally pointless); a Regeneration gem on a sword heals the target.
- **Weapons:** melee weapons (swords, axes, maces, tridents, spears) apply the gem on hit. **Bows and crossbows turn each fired arrow into its tipped form:** the arrow carries the gem's effect at the gem's strength, flies, trails and hits like a tipped arrow, and is picked back up as a **plain arrow** (no free tipped arrows). Firing a real tipped arrow of the same effect: the stronger applies; they don't add up.
- **Broken gear pops its gems out** (dropped, not lost).
- **The gem itself is enchanted**, never the armor or weapon.

## Making gems (two steps, both vanilla stations)

1. **Brewing stand:** a potion (or an item that carries the effect) + a base gem brews an **Infused Gem**.
2. **Enchanting table:** the Infused Gem is enchanted like gear (XP levels, lapis, bookshelves, the seed and its preview). The three rows are three tiers, each locking in one outcome by chance:
   - **Tier 1:** a weak form of the main effect, or a weak drawback.
   - **Tier 2:** a medium form of the main effect, alone or with a weak other effect (plain medium added by the owner), or with a weak drawback.
   - **Tier 3:** the strongest form, alone or with a weak or medium other effect, or with a weak or medium drawback.
   - Exact outcomes and odds: [enchanting](stations.md#enchanting).
   - Players see the tiers as **Enchant I, II, III** (tooltips, the Infused Gem's "up to Enchant N"); "tier" in this spec is the code's `tier` field.
3. The result is the finished **Gem**, ready for the smithing table.

- **The potion form sets the highest tier (owner):** normal potion tier 1, splash tiers 1-2, lingering all three. An Infused Gem brewed from an item reaches all three (owner: every gem should be able to reach the cap unless it proves too strong; collecting twelve of the item is the cost). So gems start early and the strongest results stay endgame. The enchanting preview and vanilla's reroll trick keep bad rolls from feeling final.
- **Nothing raises an Infused Gem's form afterwards (owner):** the form is the potion's.

## One item, Base Power levels

- To keep the item count down there is **one Infused Gem item with one model**, not six. The base gem becomes its **Base Power level**, a second progression line ordered by how hard the base gem is to get (owner):

  | Base Power | Base gem | Factor | Where from |
  |---|---|---|---|
  | I | Amethyst shard | 0.40 | first trip underground |
  | II | Nether quartz | 0.50 | first Nether trip |
  | III | Ender pearl | 0.62 | farmable |
  | IV | Diamond | 0.75 | common in chest loot |
  | V | Prismarine shard (owner: shard, not crystals) | 0.88 | ocean monuments |
  | VI | Nether star | 1.00 | the Wither |

- **Base gems affect strength only (owner):** no special traits, nether star included; anything more is too complicated. No loot tables change for them.
- The finished, enchanted gem is also **one item**, its rolled effects in the tooltip (confirmed by the owner).
- The Infused Gem's name carries the rest: *Infused Gem: Base Power III, Speed (Splash)*. A finished gem is just named *Gem*; its tooltip lists the rest ([tooltips](items-and-data.md#tooltips-owner-2026-11-25)).
- **Color (owner's intent):** each gem is one color, its main effect's potion color, made more saturated and shiny than the potion so it reads as a jewel. A second-effect highlight layer was tried and dropped (owner: didn't look good).
- **Player-facing name "Base Power" (owner, 2026-11-25):** used wherever players see the level (item names, tooltips, the beacon cap line, `/gems kit ... [power]` and its feedback, docs, this spec, the balance report). Internal names stay "infusion" so saved items and data packs keep working: the `infusion` field of the `infused_gem` and `gem` components, `Balance.infusion(...)`, `INFUSION` in the model, the loot functions' `infusion` field and `balance.json`'s `infusion` table. In this spec, "infusion level" means that I-VI level (players see Base Power); it is **not** the gem tooltip's "Infusion" row, which is the potion strength ([tooltips](items-and-data.md#tooltips-owner-2026-11-25)).

## Strength

- A gem's contribution = potion x Base Power factor x enchant grade x armor or weapon material x matching run (armor only).
- **Potion:** strong (glowstone) and long (redstone) variants make stronger gems; variant factors lie in [0.8, 1].
- **Armor material:** the same gem is stronger in better armor (netherite above leather). Gold counts as diamond (0.93, "magic bonus", owner); netherite is the only vanilla material at the cap; Totems & Artifacts' Echo gear stands beside it (owner, 2026-12-18). Weapon material counts the same way. Bows, crossbows, tridents and maces count as diamond (per-weapon tuning is open). Our other mods' gear has a material too (B22 oneModSet): Reworked Mining's quartz set and tools count as iron (0.87), their vanilla tier, and match in runs; Totems & Artifacts' Echo Armor and Echo Sword count as netherite (1.0; owner, 2026-12-18: "echo gear should count as strong as netherite for gems"), so a full Echo set reaches the cap like full netherite (the two don't match each other in a run); `tools/gem-balance.py --check` fails when one of our mods registers armor or a sword, axe or spear with no material (`check_mod_gear`, which also follows a helper method that builds the gear, as Echo Armor's does). Gear whose name carries no material gets the material whose numbers it copies (`GEAR_MATERIAL`, exported as `gear_materials` in `balance.json`, read first by `GemTotals.armorMaterial`): Reworked Mobs' Captain's Helm is netherite (it copies netherite's durability, defense, toughness and knockback resistance; `check_mod_gear` fails if it stops copying them), so it matches a netherite chestplate in a run.
- **Matching run:** neighbouring pieces of the same material along helmet -> chestplate -> leggings -> boots add strength. A connected run (helmet + chestplate) beats the same number of separated pieces (helmet + boots); a full matching set is best.
- **Stacking:** gems of the same effect stack, strongest first, each extra counting a little less.
- **Top end:** only the perfect build reaches the top: lingering (or item) gem of the strongest variant + Base Power VI + tier 3 + full contiguous netherite (armor, 12 gems), or netherite + 2 perfect gems (weapons). Every step below it must be a visible upgrade (owner). The balance tables were presented to the owner before building.
- **Mobs and players are treated the same (B18 equalTreatment):** gems affect both the same way, as close to vanilla as possible, with no mob-only or player-only cases.
- **No hidden cooldowns (B19 noHiddenCooldowns):** tune strength, chance and duration instead. Where a wait exists, it is shown ([Absorption](worn-effects.md#worn-effects)).
- **A gem and a vanilla effect of the same kind never add up: the stronger applies** (Q31; how: [gem and vanilla effect of the same kind](worn-effects.md#gem-and-vanilla-effect-of-the-same-kind-q31)).

## Rolls: other effects and drawbacks

- **A gem has one set of rolls**, whatever slot it later goes into: its main effect, maybe an "other" (bonus) effect, maybe a drawback.
- **Other effects** are of the same kind as the main effect (never itself). Healing, Harming and Hero of the Village are main-only.
- **Drawbacks are effects of the opposite kind, never the main effect's direct opposite** (owner: a direct inverse just cancels out). A Speed gem can roll Hunger or Weakness, never Slowness; a Poison gem can't roll Regeneration. Excluded direct pairs: Speed/Slowness, Strength/Weakness, Haste/Mining Fatigue, Regeneration/Poison and Wither, Luck/Bad Luck, Healing/Harming, Saturation/Hunger, Night Vision/Blindness and Darkness, Invisibility/Glowing, Slow Falling/Levitation, Conduit Power/Mining Fatigue. The balance model's inverse-pairs table is authoritative.
- **Negative rolls are real drawbacks (owner: "I'd like to have some drawback gems; they'll just need tuning"):** in armor they put a mild harmful effect on the wearer; tuned to sting without ruining the gem.
- **Full inverse on weapons (owner):** a weapon gem's bad roll gives the **target** a mild beneficial effect (the mirror of armor's).
- A beneficial gem's drawback pool: Slowness, Weakness, Mining Fatigue, Hunger, Bad Luck, Poison, Wither (minus direct opposites). A harmful gem's: every beneficial effect that works as a short effect on a target (all but Healing, which is instant), minus its direct opposite (owner: random, real combinations). Other pools are wide too.
- Both pools are weighted by rarity ([rarity-weighted rolls](stations.md#rarity-weighted-rolls-owner)).
- **Harmful effects as Thorns-style debuffs on attackers: rejected (owner).**

## Loot and difficulty

- **Gems as loot (owner):** gems of every type, and armor and weapons with gems already in them, are findable loot: in chests and **worn by mobs**. Rare and mostly weak, better in harder places. Gems on mobs give the mobs those effects, including Healing, Harming, Poison and Regeneration.
- **Gems as a difficulty tool (owner):** gems on mobs give designated harder areas a much wider difficulty curve: mobs there wear more and better gems. Ominous trial spawner mobs wear gems even though they never drop their gear (owner: yes).
- Details: [loot](loot.md).
