<!-- dte:C8,B15,B17 -->
<!-- covers: tools/glimmer-textures.py -->
# World Tweaks: The Glimmer (built)

Part of the [Bubba's World Tweaks spec](README.md).

A golden-yellow Allay that follows its owner into dark places, finds an open spot when they stop, and becomes a light there.

## Design

- **Creation:** sneak + use **Glowstone Dust** on a vanilla Allay (`Glimmers`); whoever does it is its owner. The Allay drops whatever it was carrying. A Glimmer never despawns (as an Allay doesn't).
- **Follows** its owner like an Allay follows a player: it flies and finds its way with vanilla's `FlyingMoveControl` and `FlyingPathNavigation` (the Allay's own), starts moving when the owner is 4 blocks off, stops at 2, and looks at them while it hovers.
- **Settles when its owner stops in the dark:** the owner has moved less than 0.03 blocks a tick for 2 seconds and the light at their head is 7 or less (vanilla monsters need 0; 7 was the old monster limit). It picks an open, dark air block within 6 blocks (`scoreSpot`: darkness and room on four sides and above beat corners).
- **Flies to the spot, then searches:** it flies to the chosen spot at its following speed (APPROACHING; given up after `GLIMMER_APPROACH_MAX_TICKS` 160, 8 seconds, back to following). Only once it is within 1.6 blocks of the spot and can see it does the search start: it flits between points up to 1.6 blocks round the spot for 2.5 to 4 seconds, then settles on it. The search time is spent at the spot, never on the way there.
- **Lands exactly:** settling, from `GLIMMER_DIRECT_DISTANCE` 1.5 blocks in clear sight it steers straight to the spot with vanilla's `MoveControl.setWantedPosition` instead of a path (a path ends at block precision, which left it hunting for the last third of a block); further off or out of sight it still paths.
- **Lights up in three steps:** a `Blocks.LIGHT` block at 5, 10, then 15, 15 ticks apart. If that block is missing (a reload, a piston) it is put back. It lights only air or its own light: a light block someone else placed (waterlogged or not) is never taken over or cleared (`GlimmerGameTest.aGlimmerNeverTakesOverALightItDidNotPlace`).
- **Its light always goes out, and never loads a chunk to do it:** a light let go of in an unloaded chunk (the Glimmer pushed or carried far off, then killed or sent following) is noted per dimension (`GlimmerLights`, saved data) and put out the next time that chunk is loaded (checked every 20 ticks; `aLightLetGoOfInAnUnloadedChunkGoesOutWhenItLoads`). A spot in an unloaded chunk counts as lost: a parked Glimmer moved away from it parks again where it is instead of loading its old spot every tick.
- **Looks at you:** settled or told to stay, every 4 to 10 seconds it turns to the nearest player within 10 blocks for 2.5 seconds, turning at vanilla's look speed.
- **Right-click** tells it to stay where it is (a settled Glimmer keeps its spot and its light); right-click again and it follows.
- **Fears nothing:** no mob, rain, water or hit changes what it does (it can still be hurt and killed).
- **Another Glimmer's light is not daylight:** where the owner's head is lit only by another Glimmer, the light there is not asked (`litByAGlimmer`), so a second and third Glimmer still look for a spot after the first has lit up; they would otherwise read the first one's light as "not dark" and never try. It counts as another Glimmer's light only when all three hold: the sky light there, less the sky's darkening for the time of day and weather, is `GLIMMER_DARK_LIGHT` 7 or less (so daylight is never mistaken for a Glimmer's); a lit Glimmer's light block is within a sphere of `GLIMMER_LIGHT_REACH` 15 blocks (light 15 reaches 0 at 15 blocks); and there is a clear line from the owner's head to that light block (a wall between them means the light is not that Glimmer's).
- **Changing dimension:** a Glimmer that goes through a portal puts its light out in the dimension it left (`removeAfterChangingDimensions`) and arrives following, unlit, without its old spot or light (`restoreFrom`; `GlimmerGameTest.aGlimmerThatChangesDimensionPutsOutItsOldLightAndForgetsItsSpot`).
- **One spot each:** a Glimmer never picks a spot within `GLIMMER_SPOT_SPACING` 4 blocks of the spot another Glimmer holds or is flying to (`findBestSettleSpot` leaves those out; the others are found with `getEntitiesOfClass`). Light 15 falls to 11 four blocks away, so two neighbours overlap brightly without stacking.

## Player actions

| State | Owner walks away | Owner stands still | Right-click | Spot gets blocked | Owner dies, logs out, spectates |
|---|---|---|---|---|---|
| FOLLOWING (open-ended) | follows; faster past 8 blocks | in the dark: APPROACHING | PARKED where it is | n/a | hovers; settles where it is if dark |
| APPROACHING (up to 160 ticks, then FOLLOWING) | past 12 blocks: FOLLOWING | flies to its spot, then SEARCHING | PARKED where it is | FOLLOWING | carries on to SEARCHING |
| SEARCHING (50 to 80 ticks) | past 12 blocks: FOLLOWING | flits, then SETTLED | PARKED where it is | FOLLOWING | carries on to SETTLED |
| SETTLED (open-ended) | past 12 blocks: light out, FOLLOWING | stays lit, looks round | PARKED on its spot, light kept | light out, FOLLOWING | stays lit |
| PARKED (open-ended) | stays lit | stays lit, looks round | light out, FOLLOWING | relights where it is | stays lit |

Being hit, a threat nearby, rain or water: in every state it takes any damage and carries on with what it was doing (owner, 2026-12-04: the fear mechanic was removed to keep it simple).

- **Sound:** an owned Glimmer chirps (vanilla's Allay sound) at most every 20 s (`GLIMMER_AMBIENT_INTERVAL_TICKS` 400; vanilla's Allay 80, every few seconds) at half volume (`GLIMMER_SOUND_VOLUME` 0.5; owner, 2026-12-18: too much noise).

## Wild Glimmers

Ownerless Glimmers that live in The Beginning ([Wild Glimmers](../totems-artifacts/the-beginning.md#wild-glimmers)). The same mind with no owner: they look for a spot near themselves and settle and light it as any Glimmer does, without waiting for the dark, and never listen to a player (no owner, right-click does nothing). They are silent (owner, 2026-12-18), and they drift: a wild Glimmer rests on its spot 30-60 s (`WILD_GLIMMER_REST_MIN/MAX_TICKS`), then looks for its next spot from a random point within 8 blocks of its home (where it first appeared, saved as `WildHome`; vanilla's `DefaultRandomPos` with the home as its restriction, `WILD_GLIMMER_WANDER`), so it moves about the plaza without wandering off. They can't be hurt (vanilla's permanent invulnerability: `/kill` and creative players still remove them), pushed, leashed or taken through a portal. `GlimmerEntity.makeWild`, saved as `Wild`; spawned through `api/WildGlimmers`.

## As built

- Entity `bubbas_world_tweaks:glimmer`, `glimmer.GlimmerEntity` (wild Glimmers: `makeWild`, `api/WildGlimmers`), `glimmer.GlimmerLights` (lights waiting for their chunk to load) (a `PathfinderMob` with the Allay's flying speed 0.1 and speed modifiers 1.75 following and 2.25 catching up, the Allay's own two), `glimmer.Glimmers`. Every number is `GLIMMER_*` in `WorldTweaksTuning`.
- Client: `client/glimmer/GlimmerRenderer` on vanilla's `AllayModel`; four stage textures recoloured from the vanilla Allay (16x) and the Faithful 32x Allay (32x) by `tools/glimmer-textures.py`.
- Tests: `GlimmerGameTest` (`searchesRoundItsSpotThenSettlesAndKeepsItsLightWhenToldToStay`, `settledGlimmerRampsLightTo15AndClearsWhenToldToFollow`, `twoGlimmersNeverPickSpotsNearEachOther`, `aGlimmerStillLooksForASpotBesideAnotherGlimmersLight`, `aGlimmerThatChangesDimensionPutsOutItsOldLightAndForgetsItsSpot`, `aLightLetGoOfInAnUnloadedChunkGoesOutWhenItLoads`, `aGlimmerNeverTakesOverALightItDidNotPlace`, `openDarkSpaceOutscoresTightCorner`, `allayTransformsIntoGlimmer`), `GlimmerClientGameTest` (`-PclientTests=glimmer`).

## Not vanilla, and why

- The light is a `Blocks.LIGHT` block the Glimmer places and removes: vanilla has no moving light, and a block gives real light that stops monsters spawning.
