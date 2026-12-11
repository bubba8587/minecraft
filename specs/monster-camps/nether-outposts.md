<!-- dte:C1,B15,B17,B21 -->
# Monster camps: Nether outposts

Part of the [Reworked Mobs: monster camps spec](README.md).

**Owner's asks:**
- Nether outposts as a kind of monster camp, less common than overworld camps;
- piglins and piglin brutes, with hoglins kept as livestock (penned and tethered);
- blackstone, polished blackstone bricks, gilded blackstone, gold, crimson wood, chains, soul and regular lanterns, with the bastion as reference;
- crimson forest and Nether wastes only;
- a lower room with a Nether portal, ruined-portal style (some lit, some unlit, some broken, crying obsidian), with layout ideas from bastions and fortresses.
- **Nether only (owner):** piglins zombify in the overworld (vanilla), so there are no overworld piglin outposts.

## Kind and structure

- `CampKind.PIGLIN` (`camp locate piglin`, `camp build piglin <size> [seed]`). The same `CampPiece`, footprint plan, roster, refill and banner rules as overworld camps.
- Structure type `bubbas_reworked_mobs:nether_outpost` (`NetherOutpostStructure`): finds its own floor under the ceiling and builds the PIGLIN kind of `CampPiece`.
- Structure set `nether_outposts`: random spread, spacing 22, separation 8 chunks, salt 20261124, kept 3 chunks from `minecraft:nether_complexes` (bastions and fortresses). Terrain still rejects most candidates (lava, chasms, no floor at the centre): on seed 20261122, 78 of the 490 candidate chunks in 8 x 8 km of real Nether get an outpost (31 small, 29 medium, 18 large; before the land clearing of 2026-12-11, 28: 13, 13 and 2), counted by `python3 tools/world-audit.py --outposts`.
- Biome tag `has_structure/nether_outpost`: crimson_forest and nether_wastes. Not basalt deltas (too jagged for a level clearing); not soul sand valley or warped forest (piglins don't spawn there in vanilla, and warped fungus repels them).

## Placement under a ceiling

All from noise columns, before any block exists:
- The centre column is scanned for floors at least 10 above the lava sea (y >= 42): solid ground with 6 air above it (`CENTRE_HEADROOM`; the build carves the rest), low enough that the carved roof stays clear of the bedrock roof. One floor is picked at random.
- Columns every 3 blocks out to radius + 4 (the gate, rampart and pen stand at the edge) each need solid ground somewhere from the floor down `SUPPORT_DEPTH` (6): the build fills up to the floor from there and cuts any wall above it back (land clearing, owner 2026-12-11). A column over a chasm deeper than that refuses the spot.
- No lava from 9 below to 2 above the floor in any sampled column.

## Building under a ceiling

`NetherBuild`, a `ClippedBuild` whose ground is the surface nearest the outpost's height (a lava surface counts as no ground):
- The clearing, and the ring past it out to radius + 4 (gate, rampart, pen), is levelled to the outpost's height (fill under, cut over, natural floor blocks kept); a column of solid rock is cut down to the floor too. The roof is carved as a rough dome: 12 over the floor at the rim, 8 more over the centre, 0 to 2 rougher per column (`CampPiece.domeTop`), so a clearing cut into rock reads as a cave, not a flat slab (probe shots, 2026-12-11).
- Lava within radius + 1.5, from 9 below to 12 above, is sealed to blackstone (lava springs come before our generation step).
- A level walkway runs round the stair tunnel to its mouth, and a 5-wide approach leads out of the gate.

## Materials (PIGLIN)

| Part | Block |
| --- | --- |
| Posts | crimson stem |
| Platforms | crimson planks |
| Roofs | polished blackstone brick slabs |
| Railings | nether brick fence (fortress) |
| Ramps | crimson stairs |
| Tunnel stairs | polished blackstone brick stairs |
| Ground | blackstone, netherrack, soul soil, polished blackstone |
| Outcrops | polished/cracked blackstone bricks, blackstone, gilded blackstone, gold blocks jutting out instead of bones |
| Fire | unlit regular campfire on a gilded blackstone ring |
| Pikes | piglin heads, or lanterns and soul lanterns |
| Bridge deck | nether bricks, nether brick slab sag (chains still end on posts) |
| Banner | black with a yellow piglin snout and an orange triangles-bottom |

## Pieces

- **From bastions:** a gilded gate in a stretch of rampart (thick polished blackstone brick pillars capped with gilded blackstone and gold, a chiselled keystone and gold over a 3-wide arched opening, cracked brick rampart wings with blackstone wall tops, soul lanterns under the arch); the hoglin pen (a nod to bastion hoglin stables).
- **From fortresses:** nether brick fence railings, nether brick bridge decks.
- **Not in outposts:** the skull rock, winding tower and ribcage (overworld only).
- **Hoglin pen:** a closed 5 x 5 ring of crimson fence on crimson nylium and soul soil, with a crimson fungus or two; the tether post in the middle is a fence with a lantern on top.
  - Hoglins per pen: 1 small, 2 medium, 3 large (`CampTuning.OUTPOST_HOGLINS`); the first is leashed to the post.
  - All are tagged livestock and set "cannot be hunted", as in a bastion stable (mixin `HoglinHuntInvoker`).
  - They are not on the roster and don't count for clearing. They are re-made with the roster only when the pen has none left and its post still stands.
- **Portal room:** the overworld room, deeper (floor 7 down, 5 high, always 7 x 7 inside), reached by a longer stair tunnel.
  - A 4 x 5 obsidian frame stands at the back facing the stairs, the whole frame inside one chunk.
  - State from the outpost's seed: 40 % lit; 30 % whole but unlit with 1 to 3 crying obsidian; 30 % broken (1 or 2 frame blocks gone, crying obsidian, unlit).
  - Netherrack and magma at its foot; magma only beside the frame, not in the walkway.
  - A lit portal works as vanilla (using it may create an overworld portal).

## Roster, leader, light, loot

- **Roster:** piglin brutes only (owner, 2026-11-25: they attack no matter what and don't trade), each with a golden axe, lookouts included. Vanilla brute behaviour (hostile even to players wearing gold). Built outside the Nether (command, tests), piglins and hoglins are made immune to zombification.
- **Leader:** a piglin brute, scaled and toughened like overworld leaders, in golden helmet, chestplate and leggings with Protection II and a golden axe with Sharpness III; drop chances as overworld leaders.
- **Light:** outposts are lit (lanterns, a lit portal). Overworld camps stay dark; the "camps are dark" check in `everyCampBlockIsSupported` skips the piglin kind.
- **Loot:**
  - `chests/nether_outpost` (by the fire): gold nuggets and ingots, crimson fungus, raw and cooked porkchops, leather, quartz, arrows, string, golden carrots, a worn crossbow, and 1 in 4 the outpost's banner.
  - `chests/nether_outpost_room`: gold, gilded blackstone, an enchanted golden sword, helmet or chestplate, obsidian, crying obsidian, flint and steel, fire charges, porkchops, a gold block, the piglin banner pattern, a snout trim template, and rarely netherite scrap (weight 1 of about 90). Plus, in its own roll, a **netherite upgrade smithing template at 15 %** per chest (owner, 2026-11-25: another way to the template than bastions).
  - Both use 26.3's `"modifier": {"type": "minecraft:set_count"}` form (the pre-26.x `"functions"` list is ignored, so every stack would be 1); `MobFactoryGameTest.lootFilesUseCurrentKeys` checks every `bubbas_*` loot table and item modifier for old-form keys.

## Numbers for the owner to playtest

In `CampTuning`, `NetherOutpostStructure` and the structure set: spacing 22 / separation 8; floor at least 10 above the lava sea, centre headroom 6, support depth 6, carved roof 12 rising 8 to the centre; brute chance 25 %; hoglins 1/2/3; portal 40/30/30.

## Tests

- Milestone `CampsGameTest`: `netherOutpostBiomes`, `outpostRosterAndPennedHoglins`, `outpostGateCanBeWalkedThrough`, `outpostRampCanBeClimbed`, `outpostPortalRoomCanBeReached`, `outpostPortalsMatchTheirState`, `outpostRoomWalksUpToTheFireOnManySeeds` (room to fire, seeds 100-139). The other camp tests include the piglin kind automatically: `campPiecesNeverOverlap` (gate and pen are footprints too), `campFencesEndCleanly`, `everyCampBlockIsSupported` (minus the dark check).
- Client part `outposts` (`OutpostsClientGameTest`, seed 20261116): see [tests](tests.md).
- Natural test world: `tools/build-naturalworld.py` has a "Nether outpost (piglins)" sign. It is found with `camp locate piglin` run in the Nether, its chunks are force-loaded there, the sign teleports into the Nether, and Nether chunks are pruned like overworld ones. Seed 20261122: -1032 -213 (y 63).
