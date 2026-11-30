<!-- dte:C1,B15,B17,B21 -->
# Monster camps: banners, refilling, fire, pillager outposts

Part of the [Reworked Mobs: monster camps spec](README.md).

- **The camp's banners are its key blocks.** Vanilla banners, no new block (B15). **Each monster type has its own banner pattern**, readable from a distance:
  - skeleton: black with a white skull and base stripe;
  - zombie: green with a black skull and jagged hem;
  - husk: brown with a yellow skull and hem;
  - stray: light blue with a white skull and icicle fringe;
  - bogged: grey with a green murk rising and a lime skull;
  - piglin: Nether outposts, below.
- **Break every banner of the camp's kind and it stops for good.** Kill the roster but leave a banner standing, and the camp comes back.
- **Put one of the kind's banners back** anywhere in the camp's area (camp banners drop as items with their pattern) **and it's armed again**, so players can re-arm a camp on purpose, for a farm or a fight. A banner of another kind doesn't count.
- Camps are **registered per world, like cairns** (`specs/endermen/how-its-built.md`, cairn sites): location, type and area saved, fixed at worldgen. The game asks "does a matching banner stand in this area?" and never scans the world for banners.

## Refilling (owner)

- **No blood moon.** A camp whose roster is dead but whose banner still stands has a **random chance to reset while players are away**: checked about once per in-game day, only while nobody is within **96 blocks**, with a **1 in 3** chance per check (so usually within a few days). It never refills while someone is there.
- After a reset, the roster comes back the next time someone comes near.
- A re-armed camp resets at the next daily check for sure, so it's back the next day the player is away.

## Lighting a fire quiets a camp (owner)

- **A lit campfire (or soul campfire) anywhere in a camp's area disables it** while it burns: the roster doesn't appear and the camp doesn't reset. This is the fire ward idea (`specs/undead/fire-ward.md`) applied to the whole camp, and the way to shut a camp down **without breaking its banners**.
- Put the fire out (water, shovel) or break it, and the camp works again.
- It only quiets camps whose mobs fear fire (all of ours do).
- Camps generate with their own campfire **unlit**, so they never quiet themselves.
- Checked from the area's block entities, like the banners; saved as `quiet` on the camp.

## Pillager outposts become camps too (owner)

- Vanilla outposts spawn pillagers anywhere in their area forever (`spawn_overrides` on `minecraft:pillager_outpost`, full bounding box) and ignore banners.
- New rule: **when every banner in an outpost is broken** (the watchtower's ominous banners), **its pillagers stop spawning there**, and the area spawns as its biome normally would. **Putting any banner back** in the outpost brings them back.
- Patrols are unchanged.
