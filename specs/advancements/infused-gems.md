<!-- dte:A3,B17 -->
# Advancements: Infused Gems

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Infused Gems (`bubbas_infused_gems`), own tab

Built: source `mods/bubbas_infused_gems/advancements.json` (`python3 tools/advancements.py`), custom moments on `bubbas_infused_gems:event` (`advancement/EventTrigger`, `advancement/GemAdvancements`). Background: amethyst block.

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Infused Gems** | Get an Infused Gem, brewed from a potion and a base gem | task | — | `infused_gem` | *(root)* |
| **Cut Above the Rest** | Enchant an Infused Gem into a finished Gem | task | — | `gem` | Infused Gems |
| **Set in Stone** | Socket a Gem into armor or a weapon at a smithing table | task | — | `smithing_table` | Cut Above the Rest |
| **Bedazzled** | Wear a piece of armor with all three sockets filled | goal | — | `diamond_chestplate` | Set in Stone |
| **Crown Jewels** | Wear twelve gems at once: every socket of a full set of armor | challenge | 100 | `netherite_chestplate` | Bedazzled |
| **Second Thoughts** | Get your gems back from gear at a grindstone | task | — | `grindstone` | Set in Stone |
| **Silver Lining** | Turn a gem's drawback into its main effect at a brewing stand | task | — | `fermented_spider_eye` | Cut Above the Rest |
| **All Downside** | Enchant a gem that rolls only a drawback | task, hidden | — | `poisonous_potato` | Cut Above the Rest |
| **Star Power** | Brew an Infused Gem with a Nether Star | goal | — | `nether_star` | Infused Gems |
| **Flawless** | Enchant a perfect 100% gem with no drawback | challenge | 100 | `gem` | Star Power |
| **Off the Menu** | Get a gem no brewing stand can make: Haste, Luck, Health Boost, Hero of the Village, Mining Fatigue or Resistance | goal | — | `emerald` | Infused Gems |
| **Now You See Me** | Wear a perfect Invisibility set, so even your armor disappears | challenge, hidden | 100 | `glass_bottle` | Crown Jewels |
| **Share the Wealth** | Stand in the light of a beacon holding a Gem *(cross-mod: Reworked Beacons)* | goal | — | `beacon` | Set in Stone |

<details><summary>Triggers (Infused Gems — 13 total: 3 V, 10 C; 1 cross-mod)</summary>

- `root`: **V** `inventory_changed` `infused_gem` (brewed or found)
- `enchant`: **V** `enchanted_item`, item `gem` (`EnchantmentMenuMixin` fires vanilla's trigger with the finished gem)
- `socket`: **V** `recipe_crafted`, recipe `bubbas_infused_gems:socket` (vanilla's smithing table fires it for special recipes too)
- `full_piece`: **C** `armor_full_sockets` (`WornEffects.refresh`: a worn armor piece with every socket filled; crafting one alone doesn't count)
- `crown_jewels`: **C** `gems_worn_12` (`WornEffects.refresh`: all four worn pieces full)
- `grind`: **C** `gems_ground` (`GrindstoneResultSlotMixin`, when taking the result gives gems back)
- `invert`: **C** `gem_inverted` (`BrewingStandAdvancementMixin` on vanilla's `doBrew`: an inversion brew, to players within 16 blocks of the stand, `InfusedGemsTuning.BREWING_WITNESS_RADIUS`; the stand has no owner)
- `all_downside`: **C** `gem_drawback_only` (`EnchantmentMenuMixin`: the rolled gem has no main)
- `star_power`: **C** `gem_brewed_nether_star` (`BrewingStandAdvancementMixin`: an Infused Gem brewed with a Nether Star reagent, players within 16 blocks)
- `flawless`: **C** `gem_enchanted_perfect` (`EnchantmentMenuMixin`: main strength 1.0 and no drawback; only Base Power VI reaches it)
- `found_only`: **C** `gem_found_only` (gem and Infused Gem `inventoryTick`: an effect whose balance `source` is `found`)
- `hidden_armor`: **C** `hidden_armor_active` (`WornEffects.refresh`, while `HiddenArmor.active`)
- `beacon_gem` *(cross-mod: Reworked Beacons)*: **C** `beacon_gem` (`GemBeaconPayload.apply`: each player the pulse reaches)

</details>
