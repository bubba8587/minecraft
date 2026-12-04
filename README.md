# Bubba's Minecraft Mods

A modular, vanilla-first suite of **Fabric mods**, datapacks, and a **32x resource pack** for **Minecraft 26.3**. Every mod stands on its own and connects naturally when played together — built around vanilla mechanics, minimal new blocks, 16x vanilla + 32x Faithful-style textures, and 119 advancements that act as a silent tutorial.

<table>
  <tr>
    <td><img src="docs/previews/factories/fabricator-overview-nightvision.png" alt="Ancient Fabricator" /><br><sub><b>Reworked Mobs:</b> Ancient Fabricator & Warden's office</sub></td>
    <td><img src="docs/previews/drowned/drowned-drag-deep.png" alt="Drowned dragging underwater" /><br><sub><b>Reworked Mobs:</b> Drowned shore lurkers dragging prey deep</sub></td>
  </tr>
  <tr>
    <td><img src="docs/previews/totems/gathering-pulling.png" alt="Totem of Gathering" /><br><sub><b>Totems & Artifacts:</b> Totem of Gathering pulling loot</sub></td>
    <td><img src="docs/previews/totems/hotbar-16x-and-32x.png" alt="16x and 32x Totems" /><br><sub><b>16x & 32x Art:</b> Vanilla 16x and Faithful-style 32x totems</sub></td>
  </tr>
</table>

---

## The Suite

| Project | Highlights |
|---|---|
| **[Bubba's Reworked Mobs](mods/bubbas_reworked_mobs)** | Overhauls vanilla monsters and world encounters: sleeping undead you can rob or Silk-Touch, crypt yards & noble crypts, multi-floor monster camps & pillager outposts cleared by breaking banners (with patrols, stables, and watchtower lookouts), Nether outposts & the Boss Piglin, Wither Captain & Soulfire/Phasing, stalking peekaboo creepers, ankle-grabbing drowned, cave spider nests & giant spiders, caretaker endermen that build stronghold-pointing cairns & trade, and Ancient Fabricators beside ancient cities. *(Requires Stormie's Spiders.)* |
| **[Bubba's Totems & Artifacts](mods/bubbas_totems_artifacts)** | Eleven utility totems (**Warding, Keeping, Gathering, Fortification, Growth, Seeking, Herding, Clear Skies, North Wind, Beginning, End**) plus the **Grave Talisman**. Place any totem as a statue for a local aura (Seeking statues auto-fill maps), slot totems into Reworked Beacons, and piece together Relic Map Shreds to hunt seeded Relic Vaults. |
| **[Bubba's Infused Gems](mods/bubbas_infused_gems)** | Brew, enchant, socket (up to 3 per armor piece or weapon), invert, and grind **39 effect gems** — including non-potion effects (Wind Burst, Weaving, Oozing, Silence, Ender, Breeze) and rare loot-only gems. Mobs in harder structures wear gemmed gear too. |
| **[Bubba's World Tweaks](mods/bubbas_world_tweaks)** | Erupting lava geysers with glider updrafts, **Soulfire Lava** pools & 40,000-tick fuel, **lava & Soulfire Lava fishing** (6 cooked, fireproof lava fish + Fire Fishing / Soulguard rod progression), floor-dependent stone generators, Deep-Sea Fortresses, the **Parasitic** enchantment, and three buildable golems (**Amethyst, Scuttler, Stoker**). |
| **[Bubba's Reworked Beacons](mods/bubbas_reworked_beacons)** | One unconsumed item slot powered by pyramid size, upside-down beacons and underground beam pairs, equal-treatment auras, and a payload API used by Totems, Gems, and Fabricator Hearts. |
| **[Bubba's Reworked Mining](mods/bubbas_reworked_mining)** | Tiered mining-speed curve (deepslate demands diamond+), stronger Efficiency & Unbreaking, rare ore finds in plain stone/deepslate, **True Unbreaking** loot books, and **Quartz tools & armor** for the Nether. |
| **[Bubba's Extra Recipes](mods/bubbas_extra_recipes)** | Companion mod & [standalone datapack](datapacks/bubbas_extra_recipes) adding renewable gunpowder (from calcite + sulfur spikes), craftable tridents, Synthetic Diamond Ore, Quartz Shards, and the **Glider**. |
| **[Bubba's Mods 32x](resourcepacks)** | Optional Faithful-style 32x texture pack covering every custom item and block across the suite. |

---

## Cross-Mod Synergies

Every mod works standalone, and installing them together unlocks extra connections:
- **Reworked Beacons** accepts **Infused Gems**, **Totems** (Warding, Gathering, North Wind, Beginning), and **Fabricator Hearts**.
- **Lava & Soulfire Lava Fishing** (World Tweaks) weaves in **Soulguard** rods & soul books (Reworked Mobs), fire-related **Infused Gems**, enchanted **Quartz gear** (Reworked Mining), and **Quartz Shards** (Extra Recipes).
- **Relic Vaults & Shreds** (Totems & Artifacts) hide behind noble crypts and appear in camp, Nether outpost, and Deep-Sea Fortress chests.
- **Gliders** (Extra Recipes) catch updrafts from **lava geysers** (World Tweaks) and boosts from **Totems of the North Wind** (Totems & Artifacts).

---

## Building from Source

Requires **JDK 25** (`export JAVA_HOME=/opt/jdk25`; on Linux containers, run `bash tools/container-setup.sh`).

```bash
./gradlew :bubbas_reworked_mobs:build       # compile, unit tests, core server game tests
./gradlew :<mod>:build -PmilestoneTests     # full milestone game test suite
python3 tools/pack.py build                 # package datapacks and resource packs
```

- **Player guides:** [`player-docs/`](player-docs)
- **Design specs & status:** [`specs/STATUS.md`](specs/STATUS.md) · [`specs/advancements.md`](specs/advancements.md)
- **License:** [MIT](LICENSE)
