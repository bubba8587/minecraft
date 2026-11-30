<!-- dte:C4,B9,B15,B17,B18,B19 -->
<!-- covers: docs/research/effect-gems-*, tools/gem-balance.py, tools/gem-textures.py, mods/bubbas_infused_gems/* -->
# Bubba's Infused Gems (spec)

Builds the C4 effectGems direction: gems, each embodying a permanent effect, set into armor and weapons at vanilla stations.

- **Name:** Bubba's Infused Gems (owner's name). Mod id `bubbas_infused_gems`, Modrinth slug `bubbas-infused-gems`, code in `mods/bubbas_infused_gems`, package `io.github.bubba8587.bubbas_infused_gems`.
- **Independent** of the other mods. With Bubba's Reworked Beacons installed, gems also work in beacons ([gems in Reworked Beacons](beacons.md)).
- **Owner's principles:** B17 vanillaFirst, B18 equalTreatment, B19 noHiddenCooldowns.
- Every gem effect works in armor and on weapons; none is left for a later version.

## Owner's brief

- Gems are a class of items, each embodying a **permanent** potion effect, added to and removed from **armor** (and, decided later, weapons).
- Very strong, so **hard to get**.
- They **can't give full potion strength** with infinite duration, and they need **drawbacks**. (At the top end this changed: below the perfect build gems stay weaker than the potion, but the perfect set reaches or passes it; see [per-effect worn caps](worn-effects.md#per-effect-worn-caps-owner-the-perfect-set-should-feel-much-more-impactful).)

## Ruled out (owner)

- **No gem combining or merging of any kind.** Gems are only made by brewing and enchanting, set by socketing, removed by the grindstone (or handed back when an anvil or a repair uses up their gear), and inverted at the brewing stand.

## Prior art (checked with tools/prior-art.py)

- **Effect Gems** (datapack, 26.3, CC-BY-NC-ND: inspiration only): gems held in the off hand or main hand give effects; dropped by rare "Gem Zombies". Same name, different mechanic, so our mod needed another name.
- **TrimEffects** (26.3, MIT): each armor trim grants +1 level of an effect per piece, capped at vanilla level II. **Trim Resonance** / **BetterTrims** (26.3): trim material and pattern give stacking abilities. Closest to ours. They show that vanilla's smithing table and armor trims already "put something into armor" as data on the item, with no new GUI. Compatibility: these mods also give armor effects, so stacking with them needs a look.
- Apotheosis/Zenith-style socket systems exist only on old versions or other loaders.

## Parts

- [Core design](design.md): where gems go, making gems, Base Power levels, strength, rolls and drawbacks, loot and difficulty (the owner's decisions).
- [Balance model and the owner's answers](balance.md): `tools/gem-balance.py`, the cap, the Q1-Q34 answers, the Turtle Master gem.
- [Items, data, tooltips, color, textures](items-and-data.md): numbers from one place, the two items and their components, how they look.
- [Stations](stations.md): brewing, enchanting (costs, gates, odds, preview), rarity-weighted rolls, inversion, smithing, grindstone and breaking.
- [Worn effects and caps](worn-effects.md): per-effect worn caps, totals and hooks per effect, Absorption, screen effects, gem vs vanilla effect, vanilla looks, perfect Invisibility hiding armor.
- [Gems beyond potions](beyond-potions.md): Wind Burst, Weaving, Oozing, Silence, Ender, Breeze; the Soulguard gem.
- [Weapons and hits](weapons.md): the hit hook, arrows, and one dial per effect for what strength does on a hit.
- [Loot](loot.md): the one loot table, mob gear, perfect loot, data files and code.
- [The /gems command](command.md): `/gems` and `/gems kit`.
- [Gems in Reworked Beacons](beacons.md).
- [Milestone test objectives](tests.md).

## Open

Owner decisions still pending (built as described in the parts until decided; parked items also in BACKLOG.md):

- Healing gem's ceiling: 25 % of each survived hit at 0.90 (model question 6; the mod uses the model's value).
- Per-weapon tuning for gems in bows, crossbows, tridents and maces (all count as diamond level now).
- Drawback sizes (10 % each, under 20 % stacked): playtest.
- Tipped arrow vs gem arrow of the same effect: the higher level wins now; the alternative is total effect (level x time).
- Turtle Master worn: whether its Slowness part should follow "stronger applies" instead of adding to other Slowness.
- Perfect Invisibility set: mobs notice the wearer at 7 % range on top of real invisibility (fine for now, revisit).
- Ender on a weapon: whether to exempt bosses (the Wither, Ender Dragon, Warden) from the blink.
- Silence on a weapon ("quiet kills", deafening players) and Breeze on a weapon: revisit after playtesting.
- Gem strength in a beacon (`BEACON_SHARE` 0.5): approved for now, revisit after playtesting.
- Frost gem: waits for the Minecraft drop that adds a real freezing effect.
- Compatibility with trim-effect mods (TrimEffects, Trim Resonance, BetterTrims): how their effects stack with gems.
- Minor review notes: inverting can craft found-only effects as mains; worn Infested is permanent.
- Not done: person-made textures; a client screenshot of the beacon screen holding a gem.

## Milestone test objectives

In [tests.md](tests.md): the core suite, what each milestone class proves, the client parts and the objectives without code yet.
