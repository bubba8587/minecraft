<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: brewing, enchanting, rolls, inversion, smithing, grindstone

Part of the [Bubba's Infused Gems spec](README.md).

## Brewing

- Plain `minecraft:brewing` recipes, generated per potion x form x base gem and per source item x base gem: 882 files in `data/bubbas_infused_gems/recipe/infuse/`. Vanilla's own recipe type, so datapacks can override or remove any of them.
- **Potions:** every effect with a potion, Invisibility, Luck, Wind Charged, Weaving, Oozing, Infested and Freezing included. Luck's potion has no survival recipe, so Luck gems are mostly found. Turtle Master potions brew Turtle Master gems. The **Freezing gem** (harmful, on/off) brews from 26.4's Freezing potion, normal (0:45) and long (1:30; there is no strong one): 36 recipes (2 variants x 3 forms x 6 base gems).
- **Source items** (the owner's item-sources table): golden and enchanted golden apple, wither rose, glowstone dust, shulker shell, echo shard, sculk shrieker, chorus fruit, breeze rod, heart of the sea, nautilus shell, rotten flesh, pufferfish, and suspicious stews. Golden and enchanted golden apples are the normal and strong variants.
- **Stews** match by their stew effect, using Fabric API's `fabric:components` ingredient as the recipe's `input.item` (26.3's `PotionIngredient.item` is a plain `Ingredient`, so custom ingredients work there). Every vanilla flower of one effect gives the same component (dandelion, golden dandelion, blue orchid: Saturation 7 ticks; azure bluet, open eyeblossom: Blindness 220 ticks), so one recipe per effect and base gem covers them all. Other stews brew nothing.
- **Item-sourced Infused Gems** carry form `item`: no form in the name, tooltip "Up to Enchant III". The model's `ITEM_MAX_TIER_OVERRIDE` (per effect and variant, exported as the variant's `max_tier`) can cap one source later; it is empty now.
- Side effect: side hoppers also push those source items into bottle slots.
- Game tests brew every brewable effect and variant from the model and every stew flower; a real brewing stand brews an echo shard and a stew.

## Enchanting

- Mixins on `EnchantmentMenu.slotsChanged` / `clickMenuButton`, for Infused Gems only.
- **Costs (owner: like gear enchanting):** vanilla's bookshelf formula (copied from `EnchantmentHelper.getEnchantmentCost`, seeded by the enchantment seed), about 10 / 20 / 30 levels at 15 shelves; the full level cost shown is paid, plus 1-3 lapis. The seed is reset after.
- **Gates:** rows above the form's max tier are set to 0. Tier 2 needs 8 bookshelves, tier 3 all 15 (`TIER_MIN_SHELVES`); a row below its gate shows as unavailable, like a form-capped row.
- **Roll:** `GemEnchanting.roll(seed, tier, gem)`, deterministic from the seed and the gem's effect, variant and Base Power, so the client draws the hint (`EnchantmentScreenMixin`) exactly as the server will roll it.
- **Odds (owner, Q34: the plain result is the most common at every tier, so people who invest a lot keep control):**

  | Tier | Outcome | Chance |
  |---|---|---|
  | 1 | weak | 75 % |
  | 1 | weak + weak drawback | 20 % |
  | 1 | weak drawback only | 5 % |
  | 2 | medium | 55 % |
  | 2 | medium + weak other | 30 % |
  | 2 | medium + weak drawback | 15 % |
  | 3 | strongest | 50 % |
  | 3 | strongest + weak other | 25 % |
  | 3 | strongest + medium other | 10 % |
  | 3 | strongest + weak drawback | 10 % |
  | 3 | strongest + medium drawback | 5 % |

- "Other" effects roll from the full other pool, drawbacks from the full drawback pool, both by rarity weight (`other_weights`, `drawback_weights`). No exceptions (owner).
- **Hover preview, "slightly anonymized" (owner):** the main effect and its strength, then for an extra roll only its kind and size, never which effect: "Speed 100%", "Speed 100% + minor bonus...?", "Speed 100% + drawback...?", "minor drawback only...?". Size words: weak "minor", medium none, strongest "major". `GemEnchanting.outcome` makes the same draw as `roll`, so the preview is exact and the vanilla reroll trick works. No lines beyond vanilla's lapis and levels.

## Rarity-weighted rolls (owner)

Both the bonus and the drawback pool are weighted by how hard the effect is to get (`RARITY_WEIGHT` in the model):

- **Common, 4:** easy to brew.
- **Uncommon, 2:** a rare ingredient, the End, the deep ocean or trial chambers: Regeneration, Turtle Master, Slow Falling, Poison, Wither, Conduit Power, Dolphin's Grace, Silence, Breeze, Ender, Levitation, Darkness, Wind Burst, Weaving, Oozing, Infested. (This also keeps Poison and Wither less common as drawbacks.)
- **Rare, 1:** found-only: Haste, Health Boost, Hero of the Village, Resistance, Luck, Mining Fatigue.

## Gem inversion (owner)

- A finished gem with a drawback in a brewing stand's bottle slot + a fermented spider eye inverts it. Code: `station/InvertGemRecipe` (a vanilla `BrewingRecipe` subclass, data `recipe/invert_gem.json`, so the stand's slots, timing and hoppers work), `station/GemInversion`.
- **Swap:** the old drawback's effect becomes the main; the old main becomes the drawback, at the old drawback's size.
- **Nerf every time:** the new main is one grade below the old (strongest -> medium -> weak; read back from the main's strength and Base Power level, unambiguous because potion variant factors lie in [0.8, 1]), and the gem loses a Base Power level.
- **The bonus ("other") is kept unchanged both ways.** After inverting it is the opposite kind to the new main and acts as a second drawback; inverted back, it is a bonus again.
- Inverting back is allowed, with the nerfs again.
- **A drawback-only gem inverts too (owner):** its drawback becomes a weak-grade main (Base Power factor x weak grade), Base Power one lower, no drawback after, bonus kept.
- **Refused** (the bottle slot doesn't take the gem: `PotionIngredient.isPotionInput`): no drawback, a weak main, Base Power I, or a drawback that isn't a gem effect (Bad Luck).
- The model checks an inverted gem is never perfect (at most 0.66: medium 0.75 x Base Power V 0.88).
- The tooltip shows the result like any gem.

## Smithing table

- A `bubbas_infused_gems:socket` smithing recipe with no template (26.3's `SmithingRecipe` allows an empty template). A special recipe, not in the recipe book.
- Base `#bubbas_infused_gems:socketable`: `socketable_armor` = the four vanilla armor tags; `socketable_weapons` = swords, axes, spears, mace, trident, bow, crossbow. Addition: the gem item.
- Slot limits 3 / 2 come from the JSON. `#bubbas_infused_gems:not_socketable` (the turtle helmet, owner) has 0 slots, so the table gives no result.

## Grindstone, combining and breaking

No station destroys a gem: gear used up by a station hands its gems back.

- `GrindstoneMenu.computeResult` strips `socketed_gems`; the result slot (`GrindstoneMenu$4`) gives back every gem from both inputs when taken.
- **Anvil:** combining two items keeps the left item's gems on the result (vanilla copies it); taking the result gives the sacrificed right item's gems back to the player (`AnvilMenuMixin`, only when the right item is used up whole, not a repair material or a rename).
- **Crafting grid** (`ResultSlotMixin`) **and crafter** (`CrafterBlockMixin`): the gems on consumed items that the crafted result doesn't carry (`Sockets.leftOver`, a gem-by-gem count; the recipe is re-assembled to see the result) go to the player, or come out of the crafter with its remaining items. Vanilla's repair recipe makes a fresh item, so both items' gems come back.
- Shipped on the owner's default (2026-11-30: "hand them back like the grindstone does"), answering the open question of how gems are lost.
- `LivingEntity.onEquippedItemBroken` drops the broken item's gems at its owner (players and mobs). Mob gear that would drop with no durability left (vanilla deletes it: about 3 % of iron helmet drops) drops its gems too (`EntityMixin`, `Entity.spawnAtLocation`).
