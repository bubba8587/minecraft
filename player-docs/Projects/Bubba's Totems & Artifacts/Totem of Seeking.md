# Totem of Seeking

*Part of [[Bubba's Totems & Artifacts]].*

> [!infobox] Totem of Seeking
> | | |
> |---|---|
> | **Type** | Artifact (item) |
> | **Stackable** | No |
> | **Obtained** | Found in chests, trial chamber vaults and relic vaults |
> | **Works from** | Anywhere in the inventory |
> | **Works in a beacon** | No |

The **Totem of Seeking** is a compass-like artifact that points toward a random unvisited structure or biome and picks a new destination once reached.

## Obtaining

- Cannot be crafted.
- Found in shipwreck map chests, buried treasure, big ocean ruins, village cartographers' houses and [[Relic Vaults|relic vault]] chests.
- Trial chamber vaults: 0.7% chance each time a player opens a normal vault, 1.4% for an ominous vault.
- A [[Relic Vaults|relic vault's]] pedestal may hold a Totem of Seeking [[Totem Statue|statue]]; breaking the statue gives the totem.

## Usage

### Pointing

- Anywhere in the player's inventory, the totem's needle points to its current target, like a lodestone compass.
- The target is a random structure or biome in the player's dimension, between about 128 and 2000 blocks away.
  - Structures include villages, temples, strongholds, trial chambers, mansions and structures from other mods, like [[Deep-Sea Fortresses|deep-sea fortresses]].
  - [[Relic Vaults]] are never targets.
  - Biomes include cave biomes, so some targets are underground.
  - In land that already exists, it goes by the biomes actually there, even if a terrain mod was added later.
  - It never picks the biome the player is standing in.
- The totem doesn't say what it's pointing at; the player finds out on arrival.
- The needle spins while the totem is picking a new target. A lodestone click plays when it settles.
- If the player changes dimensions, it picks a new target in the new dimension.

### Finding

- **Structure:** the player has found it when within 24 blocks of where the needle points, or inside the structure.
- **Biome:** the player has found it when standing in that biome, within 48 blocks of where the needle points.
  - Right at the spot (within 24 blocks), it also counts if the biome is anywhere above or below the player, so a cave biome can be found from the surface there.
- When the player finds a target:
  - Totem particles burst around the player and a chime plays.
  - A message shows what was found and the count, for example "Found: Jungle Temple (4/32)".
  - The totem picks the next target from where the player is standing.

### Memory

- The totem remembers its last 32 finds and won't lead the player back to them.
  - A remembered structure is not picked again: the totem skips structures within 64 blocks of a remembered find. Other structures of the same kind can still be picked.
  - A remembered biome is only picked again at least 384 blocks from where it was found.
- After 32 finds, the oldest is forgotten.
- The tooltip shows how full the memory is, for example "Found: 4/32".

## Statue

- Sneaking and using the totem on a block sets it down as a [[Totem Statue]].
- Mining it gives the totem back, along with any map inside.

### Filling maps

- Using a map on the statue puts it inside.
  - A filled map is drawn in across its whole area: places the player has never visited are filled in, and places already on the map are brought up to date.
  - An empty map first becomes a map of the statue's surroundings, then gets filled in.
- After a while the map pops back out of the statue's front, with a chime and green sparkles.
  - A small map takes seconds. The biggest maps take a few minutes, because the statue has to load (and if needed generate) all the land they show.
- While it works, enchanting-table glyphs drift around the statue.
- It holds one map at a time; another map can't go in until the first comes out.
- Locked maps and maps of another dimension pop straight back out unchanged.
- Copies of the map update along with it.

## See also

- [[Totem Statue]]
- [[Bubba's Totems & Artifacts]]
