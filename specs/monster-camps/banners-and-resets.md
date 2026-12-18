<!-- dte:C1,B15,B17,B21 -->
# Monster camps: banners, refilling, fire, pillager outposts

Part of the [Reworked Mobs: monster camps spec](README.md).

- **The camp's banners are its key blocks.** Vanilla banners, no new block (B15). **Each monster type has its own banner pattern**, readable from a distance:
  - skeleton: black with a white skull and base stripe;
  - zombie: green with a black skull and jagged hem;
  - husk: brown with a yellow skull and hem;
  - stray: light blue with a white skull and icicle fringe;
  - bogged: grey with a green murk rising and a lime skull;
  - frostbite: cyan with a white skull and a light blue jagged hem;
  - piglin: Nether outposts, below.
- **Break every banner of the camp's kind and it stops for good.** Kill the roster but leave a banner standing, and the camp comes back.
- **The cleared cue (owner):** the moment a camp's last banner goes (any camp: overworld, Nether outpost, pillager outpost; seen within a second, on the banner check), a vault's power-down sound and a bell's resonance play at its centre (volume 3, heard about 48 blocks), and a ring of soul flames (2 blocks wide) rises there with campfire signal smoke and loose souls; a smaller burst at each underground floor's banner (`CampCleared`, `CampTuning.CLEARED_*`). Not for an outpost's first look, when it had no banner to begin with.
- **Put one of the kind's banners back** anywhere in the camp's area (camp banners drop as items with their pattern) **and it's armed again**, so players can re-arm a camp on purpose, for a farm or a fight. A banner of another kind doesn't count.
- Camps are **registered per world, like cairns** (`specs/endermen/how-its-built.md`, cairn sites): location, type and area saved, fixed at worldgen. The game asks "does a matching banner stand in this area?" and never scans the world for banners.

## Refilling (owner)

- **No blood moon.** A camp whose roster is dead but whose banner still stands has a **random chance to reset while players are away**: checked about once per in-game day, only while nobody is within **96 blocks**, with a **1 in 3** chance per check (so usually within a few days). It never refills while someone is there.
- After a reset, the roster comes back the next time someone comes near.
- A re-armed camp resets at the next daily check for sure, so it's back the next day the player is away.

## Lighting a fire quiets a camp (owner)

- **A lit campfire (or soul campfire) anywhere in a camp's area disables it** while it burns: the roster doesn't appear and the camp doesn't reset. This is the fire ward idea (`specs/undead/fire-ward.md`) applied to the whole camp, and the way to shut a camp down **without breaking its banners**.
- Put the fire out (water, shovel) or break it, and the camp works again.
- It only quiets camps whose mobs fear fire (all of ours do). A haunted camp (after Finality, [haunted camps](haunted.md)) ignores its fire.
- Camps generate with their own campfire **unlit**, so they never quiet themselves.
- Checked from the area's block entities, like the banners; saved as `quiet` on the camp.

## Pillager outposts are camps of pillagers (owner)

- **Vanilla's endless outpost spawning is off.** Vanilla gives the outpost's whole box a monster list of only pillagers (`spawn_overrides` on `minecraft:pillager_outpost`), so they spawn there forever and fill the monster cap (the owner met about 70 at once). `OutpostSpawnMixin` drops that override for the outpost alone; the area spawns as its biome normally would.
- **A fixed roster instead**, like every camp: **6 pillagers and a captain** (`CampTuning.OUTPOST_ROSTER`), appearing once when a survival player comes within 48 blocks. Vanilla's steady state near an outpost is a handful, refilled without end, so a cleared outpost now stays cleared.
  - **2 lookouts on the watchtower's top floor** (`OUTPOST_LOOKOUTS`; the highest floor of standing cells with a roof within 6 over it, read from the world when the roster appears), kept up there (home radius 2). The rest stand on random ground of the outpost's box where vanilla would let a pillager spawn, outside the tower; with none found, at the tower's foot.
  - **The captain** is vanilla's patrol leader: the ominous banner on its head (always dropped) and vanilla's ominous bottle when killed. Toughened like every camp leader (1.25x size, 2.5x health, half knockback resistance), an iron chestplate (drop 1 in 5) and a Quick Charge I crossbow (drop half the time).
  - Every member is persistent, at home round the watchtower (home radius: half the box's width), and runs the camp member mind ([minds](minds.md): leash, walk home, fight back).
- **Banners are the key, as in every camp:** the watchtower's 8 ominous wall banners (every vanilla watchtower, plain and overgrown, has them). Break them all and the outpost never refills; put any banner back and it's armed again, sure to reset at the next daily check. Refilling is the camps' rule: a cleared, armed outpost has a 1 in 3 chance a day to reset while nobody is within 96 blocks.
- **An outpost with no banner** (one from another mod's structures) gets an ominous banner on its tower top, or by the tower, the first time a player is near (`CampRoster.bannerOutpost`), so it can be disarmed like the rest.
- **Not like camps:** a lit campfire doesn't quiet an outpost (pillagers don't fear fire), and outposts send no camp patrols (vanilla pillager patrols are unchanged).

| Player does | Outpost pillagers do |
|---|---|
| comes within 48 blocks | the roster appears; vanilla pillager AI: they shoot crossbows at the player, lookouts from the tower top |
| runs off past 32 blocks from a member's home | that member drops the chase and walks home (camp member mind) |
| hits one on its way home | it turns and fights, then walks on |
| breaks every banner | nothing at once; the roster still fights, but the outpost never refills |
| kills them all, banner standing, leaves | 1 in 3 a day it refills while nobody is within 96 blocks |
| puts a banner back | re-armed; refills at the next daily check while away |
