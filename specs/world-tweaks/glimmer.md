<!-- dte:C8,B15,B17 -->
# World Tweaks: The Glimmer (built)

Part of the [Bubba's World Tweaks spec](README.md).

A golden-yellow Allay that follows its owner into dark places, finds an open spot when they stop, and becomes a light there.

## Design

- **Creation:** sneak + use **Glowstone Dust** on a vanilla Allay (`Glimmers`); whoever does it is its owner. The Allay drops whatever it was carrying. A Glimmer never despawns (as an Allay doesn't).
- **Follows** its owner like an Allay follows a player: it flies and finds its way with vanilla's `FlyingMoveControl` and `FlyingPathNavigation` (the Allay's own), starts moving when the owner is 4 blocks off, stops at 2, and looks at them while it hovers.
- **Settles when its owner stops in the dark:** the owner has moved less than 0.03 blocks a tick for 2 seconds and the light at their head is 7 or less (vanilla monsters need 0; 7 was the old monster limit). It picks an open, dark air block within 6 blocks (`scoreSpot`: darkness and room on four sides and above beat corners).
- **Flies to the spot, then searches:** it flies to the chosen spot at its following speed (APPROACHING; given up after `GLIMMER_APPROACH_MAX_TICKS` 160, 8 seconds, back to following). Only once it is within 1.6 blocks of the spot and can see it does the search start: it flits between points up to 1.6 blocks round the spot for 2.5 to 4 seconds, then settles on it. The search time is spent at the spot, never on the way there.
- **Lands exactly:** settling, from `GLIMMER_DIRECT_DISTANCE` 1.5 blocks in clear sight it steers straight to the spot with vanilla's `MoveControl.setWantedPosition` instead of a path (a path ends at block precision, which left it hunting for the last third of a block); further off or out of sight it still paths.
- **Lights up in three steps:** a `Blocks.LIGHT` block at 5, 10, then 15, 15 ticks apart. If that block is missing (a reload, a piston) it is put back.
- **Looks at you:** settled or told to stay, every 4 to 10 seconds it turns to the nearest player within 10 blocks for 2.5 seconds, turning at vanilla's look speed.
- **Right-click** tells it to stay where it is (a settled Glimmer keeps its spot and its light); right-click again and it follows.
- **Frightened** (ours: a vanilla Allay only panics when hurt) (50 ticks, then following again) by a Warden, Phantom, Enderman or Creeper within 7 blocks **that it can see** (vanilla `TargetingConditions`, so one behind a wall or under the floor does not count), by rain or water, or by being hit: its light goes out and it flies from the threat (`AirAndWaterRandomPos.getPos` aimed away from it, vanilla's helper for fliers; `DefaultRandomPos` only offers points on solid ground, which a flier in open air rarely has, so it sat still; with no point found it flies straight away), or to its owner when it is only wet. One cry per 5 seconds. While the cause lasts it is frightened again as soon as the 50 ticks end, so it gives no light in rain or beside a threat; told to stay (PARKED) it ignores all of them.

## Player actions

| State | Owner walks away | Owner stands still | Owner hits it / it is hurt | Right-click | Threat or water | Spot gets blocked | Owner dies, logs out, spectates |
|---|---|---|---|---|---|---|---|
| FOLLOWING (open-ended) | follows; faster past 8 blocks | in the dark: APPROACHING | SPOOKED | PARKED where it is | SPOOKED | n/a | hovers; settles where it is if dark |
| APPROACHING (up to 160 ticks, then FOLLOWING) | past 12 blocks: FOLLOWING | flies to its spot, then SEARCHING | SPOOKED | PARKED where it is | SPOOKED | FOLLOWING | carries on to SEARCHING |
| SEARCHING (50 to 80 ticks) | past 12 blocks: FOLLOWING | flits, then SETTLED | SPOOKED | PARKED where it is | SPOOKED | FOLLOWING | carries on to SETTLED |
| SETTLED (open-ended) | past 12 blocks: light out, FOLLOWING | stays lit, looks round | light out, SPOOKED | PARKED on its spot, light kept | light out, SPOOKED | light out, FOLLOWING | stays lit |
| PARKED (open-ended) | stays lit | stays lit, looks round | stays (hurt, not frightened) | light out, FOLLOWING | stays | relights where it is | stays lit |
| SPOOKED (50 ticks) | flees, then FOLLOWING | flees, then FOLLOWING | starts the 50 ticks again only from another state | PARKED where it is | flees | n/a | flees, then FOLLOWING |

## As built

- Entity `bubbas_world_tweaks:glimmer`, `glimmer.GlimmerEntity` (a `PathfinderMob` with the Allay's flying speed 0.1 and speed modifiers 1.75 following and 2.25 catching up, the Allay's own two), `glimmer.Glimmers`. Every number is `GLIMMER_*` in `WorldTweaksTuning`.
- Client: `client/glimmer/GlimmerRenderer` on vanilla's `AllayModel`; four stage textures recoloured from the vanilla Allay (16x) and the Faithful 32x Allay (32x) by `tools/glimmer-textures.py`.
- Tests: `GlimmerGameTest` (`searchesRoundItsSpotThenSettlesAndKeepsItsLightWhenToldToStay`, `settledGlimmerRampsLightTo15AndClearsWhenSpooked`, `openDarkSpaceOutscoresTightCorner`, `allayTransformsIntoGlimmer`), `GlimmerClientGameTest` (`-PclientTests=glimmer`).

## Not vanilla, and why

- The light is a `Blocks.LIGHT` block the Glimmer places and removes: vanilla has no moving light, and a block gives real light that stops monsters spawning.
