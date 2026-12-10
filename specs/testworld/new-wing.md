<!-- dte:A3 -->
# Test world: New Wing (east, x 112..184, z -24..26)

Part of the [test world spec](README.md). Reached via the hub click sign at `(-5, -60, 5)` (`tp @s 136.5 -60 3.5`), with a Back-to-Hub sign at `(136, -60, 1)`. Own forceload `110 -30 185 45`.

- **Golem Yard** (`wing_golems.mcfunction`, x 112..142, z -24..0):
  - **Amethyst Golem** (x 114..120): note blocks, jukebox, live golem.
  - **Scuttler Golem** (x 114..122, z -22..-12): two 2×2 sculk pads, barrel, live golem.
  - **Stoker Golem** (x 123..128): blast furnace, smoker, chest of coal/raw iron/beef, live golem.
  - **Tether Golem Open-Air Gondola** (x 128..141, z -22..-4): lower platform at y -60 with suspended Lodestone at y -53, 90° corner pillar, upper platform at y -55 with suspended Lodestone at y -48, live Tether Golem + Pig, and a chest of Leads, Carved Pumpkins, Lodestones, and all 4 golem spawn eggs.
- **Rope & Swinging Vines Course** (`wing_ropes.mcfunction`, x 146..180, z -24..0):
  - Loom bench (`150, -60, -2`) with chest of Wool, Vines, Rope, Swinging Vines, and Tripwire Hooks.
  - Two stone towers with Tripwire Hooks backed by Redstone Lamps (`154/-51/-15` and `161/-51/-15`) to test hanging, extending, gathering, spanning, and hook redstone signals.
  - Two Jungle Trees (`x 168` and `x 178`) with persistent leaves and a 9-block canopy gap for Swinging Vines.
- **The Glimmer Cave** (`wing_glimmer.mcfunction`, x 112..132, z 6..26):
  - Sealed dark deepslate brick room (`x 114..126, z 10..22`) with oak door, live Glimmer inside, kit chest (Allay spawn eggs, Glowstone Dust, Glimmer spawn eggs).
- **Wandering NPCs Plaza** (`wing_wanderers.mcfunction`, x 138..164, z 6..24):
  - Spruce boardwalk with labeled stalls (each sign names what it sells for Wanderite) for **Wandering Explorer**, **Wandering Apothecary**, **Wandering Drover**, and vanilla **Wandering Trader**, each with the two animals it brings on leads (the Explorer's chested mules, the Drover's goat and frog, trader llamas for the other two; leashed to the NPC by UUID, so they stay while it does), plus a chest stocked with emeralds, maps, banners, reagents, pastoral goods, spawn eggs, Wanderite and Blocks of Wanderite (for the Wanderite trade tier).
- **Lava Fishing & Reworked Mining** (`wing_mining_fishing.mcfunction`, x 166..184, z 6..24):
  - Regular Lava and Soulfire Lava pools with Fire Fishing & Soulguard rods and sample lava fish.
  - Stone/deepslate/ore test walls with every pickaxe tier (Wood through Netherite, including Quartz) and Quartz armor.

- **Spider lair** (`lair.mcfunction`, x 193..237, z -25..19, own forceload `188 -30 242 24`): a jungle lair built by `spider lair` at (215, -60, -3), with a path, an info sign at (192, 2) and a Back to Hub sign at (189, 2) at its west edge; the hub's Spider Lair click sign (3, 5) brings you here. Its giant comes out when a player walks near.

Screenshot tour: the `newwing` part of `TestWorldShots` ([screenshots](screenshots.md)).
