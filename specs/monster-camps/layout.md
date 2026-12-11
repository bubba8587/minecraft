<!-- dte:C1,B15,B17,B21 -->
# Monster camps: look and layout

Part of the [Reworked Mobs: monster camps spec](README.md).

**Feel (owner):** started from images of Breath of the Wild's monster camps ("look at images of it to start"; Minecraft's blocks make ours different anyway): **scant wooden lookout towers, ladders, bone-and-skull rock outcrops** from Minecraft blocks (bone blocks, skulls, stone). Sizes and layouts vary, all deterministic from the seed. Vanilla blocks only (B15).

**Camps are dark (owner):** no campfires or other fire and **no light at all**. Fire would ward their own monsters (`specs/undead/fire-ward.md`) and make camps too easy to find. Dead (unlit) campfires as decoration are fine.

**Every camp:** a dark trodden clearing round a cold, unlit soul campfire ringed by log seats and the loot chest; plus some of:
- **stilt lookout towers:** log posts, a patchy plank platform, railings with gaps (zombie and husk towers only: where lookouts shoot, `CampKind.shootsFromTowers()`, only the corner posts stand, since a rail catches a shot thrown or loosed from eye height down at a player), a ladder (ending at the post's top: the player steps from the top rung onto the open post top), and a full slab roof raised a block so the tower's banner clears it (owner);
- **bone-and-skull rock outcrops**;
- **skulls on pikes**;
- **lean-tos** over bedrolls ([shade](shade.md));
- the **underground room** ([shade](shade.md)).

Weeds grow only where they can survive; there is no dirt path on camp ground (it turns to dirt under builds).

## Variety (owner: "varying numbers of every element")

Each camp picks its own count of each element (zero is allowed where it reads well), so no two camps share a layout. The plan seed is mixed first (`RandomSupport.mixStafford13`), so close seeds don't share a layout.
- **Towers:** 0 to `maxTowers` (small 1, medium 2, large 3), spread round the clearing. With no tower, the first banner stands on the ground; otherwise it flies from the first tower's post and the rest stand on short posts round the camp.
- **Outcrops:** 0 to outcrops + 1 (outcrops = 1/2/3 by size). **Pikes:** 0 to outcrops + 2.
- **Lean-tos:** 1-2 (1 in small camps).
- **The stair tunnel** opens on any side, turning either way.
- **The room:** each half-width picked separately. Across the stairs: 1 to `maxRoomHalf` (small 2, medium 3, large 4); toward the stairs: 1 to 2 (large 3), so the tunnel still surfaces. Shifted up to a block off centre (never toward the stairs).
- The tunnel's mouth is cleared of trees back to the clearing. Room floors and the stair landing are always full blocks (mud becomes packed mud).
- Builder: shows the spread with screenshots of several seeds per kind (client part `camps`).

## Footprint plan (`CampPiece.Plan`)

Pieces are laid out in a footprint plan before building, so nothing overlaps.
- **Order:**
  1. the room and its stair side;
  2. reserved footprints: the fire (centre ±2: ring, seats, chest) and the stair tunnel where it opens to the surface (from step 1 of the tunnel to its cleared mouth at step 9, plus a wall column either side);
  3. big pieces: skull rock, winding tower, ribcage (Nether outposts: gate, hoglin pen);
  4. lean-tos, the stable (its own random stream), towers (+ ramp, + twin and bridge), outcrops, pikes, banners.
- **Footprints:** tower 6 x 6 (4 x 4 plus a ladder ring), lean-to 3 x 3, stable 7 x 5, outcrop (2m+3)², pike and banner 1 cell.
- A claim needs a gap of at least 1 cell (`MARGIN`) from every earlier footprint; a lean-to may sit right against the fire's (it opens onto the seats).
- Each piece tries 16 spots (first at its planned angle, then random angles; lean-tos alternate distance r-3 and r-2), then is dropped, so a camp can have fewer pieces than it rolled. Lean-tos go first, so the guaranteed lean-to always fits.
- `CampPiece.footprints()` lists the plan's footprints (tests); `CampPiece.roomSpot()` is the room's middle floor cell (camera, path checks).
- **Bounding box:** reaches the larger of radius + 5 and `maxRoomHalf` + 10 from the centre (so the stair tunnel fits; small 12, medium 13, large 16; Nether outposts 3 more), and 22 up.

## Big pieces

Prior art taken: Breath of the Wild bokoblin camps (skull rocks entered by the mouth, stilt lookouts, rickety bridges), Valheim fuling villages (large camps spread out and linked), Skyrim bandit and giant camps (plank ramps, bones and skulls round a fire), Elden Ring forts (towers with a stair winding round the outside, archers up high), Far Cry outposts (height variety and several ways up, so a camp reads as a plan from afar). The skull rock follows the owner's "rock and bone caves: large skull domes" idea, as a starting point, not a copy ("you wouldn't be able to copy them directly anyway"). Kinds keep their themes (`CampKind.woodStairs()`: spruce, dark oak, acacia, mangrove).

- **Skull rock** (large camps, 1 in 3; footprint 13 x 13, 10 blocks from the fire, facing it):
  - drawn from a hand-made 13 x 13 front grid (`CampPiece.SKULL_FACE`: bone, eye, nose, mouth), pushed 4 deep (5 at the brow), with an ellipsoid back half (radii 6.6 across, 6.2 deep, 7.0 high, centred 6.5 up); a 1-block shell;
  - detail-lite (owner): bold features only. A big cranium over a narrower jaw, a brow ledge one out over two 3 x 3 eye sockets, a nose hole, and the mouth (5 wide, 2 high) as the door. Eyes and nose are plain holes into the hollow;
  - materials (`skullBone`): the brow (dy 9, w 5) is quartz pillar across the face; otherwise 70 % bone block, 15 % calcite, 10 % smooth quartz, 5 % quartz block; base ring bone block;
  - inside: a trodden floor and a mob skull, dark; the inside floor cells are shade spots and a day post ([dungeons](dungeons.md));
  - **the shelf** (owner, 2026-11-30; `skullShelf`): flush against the back wall, one block deep, as high as the hollow allows (at most `SKULL_SHELF_MAX_RISE`, 8, over the floor; 8 up in a full skull, 4 in a half-buried one): two top slabs of the kind's wood, the skull's **barrel** on the one by the ladder (a barrel opens with no headroom), the kind's wall banner hanging off the other's front; at its end a log post against the wall (where the wall doesn't already hold it) with the ladder on its face, its lowest rung at most two up from the floor. Mobs don't path up ladders (vanilla), so the shelf is the player's climb.
- **Skull yard (owner: stuff on all sides of the skull):** a skull rock gets 4-6 pieces round its sides and back (70°-290° from its front), 8-9 blocks from its middle: the first a banner, the rest skull pikes or small outcrops (`Plan.skullYard`, `SKULL_YARD_*`). Trodden ground spreads 10 round the skull's middle too, and large overworld camps' bounding box reaches 21 out to hold it.
- **Half-buried skull:** half of all skull rocks (from the skull's own seed bit), sunk 4: the cranium, brow and eyes show. The left eye (seen from the front) is the way in, with a bone-block step; the other eye stays dark.
- **Winding tower** (large camps, 1 in 4; footprint 7 x 7): a 5 x 5 log-and-plank core 12 to 14 high, a 1-wide stair winding clockwise round the outside (corner landings on log posts), log bands every 5 blocks, fence window slits, doorways off the stair, a railed top (posts only where lookouts shoot, as the stilt towers) with a slab roof on posts. Archer spot at the top; the top 3 x 3 are shade spots.
- **Ribcage arch** (large camps, 1 in 3; footprint 9 x 7, 7 from the centre): a bone spine 5 up, 4 ribs each side curling in at the ground, a 3-wide path under it.
- **Ramps** (any tower, 35 %; footprint `ramp`, may touch its tower): a 2-wide stair ramp from the ground to the platform, on a side whose foot stays in the clearing; log stilts under every other step; the railing open where it arrives.
- **Bridges** (medium and large camps, 40 % per tower): a same-height twin tower 4 to 7 off one side, joined by a 2-wide plank bridge whose middle half sags to slabs.
  - Railing (`CampPiece.bridge`), in the cells beside the deck: a log beam along the bridge at deck height; at deck + 1, log posts at both ends and every 4 blocks on long bridges, with horizontal chains between.
  - If the bridge doesn't fit, the twin is dropped too. Ladders never come down the bridge side.
- **Fence tidy** (`ClippedBuild.tidyFences(pieceBox)`, after each chunk's build): first every plant, carpet and snow layer the build placed that can no longer stand (a later step dug the ground out from under it) is removed, as a block update would; then it removes only fences that touch no block at all (owner, 2026-11-25: a lone post next to any block is fine; the fault to avoid is a side that claims a neighbour that isn't there), sets every fence's sides from its real neighbours, and fixes fences just over the chunk edge that an earlier chunk built: their sides set the same way, and one removed (unjoining the fence beside it) only by the same rule, joining nothing and touching no block, so a stable's tether post on a chunk's edge stands (`CampsGameTest.fenceTidyKeepsALonePostOverTheChunkEdge`, each side of a border). The piglin throne is drawn after the tidy, so it sets its own fences' sides from their real neighbours, in this chunk and just over the edge in the chunk before (`ClippedBuild.rejoinFence`; `CampsGameTest.outpostFencesJoinAtEveryChunkOffset`).

## Room stairs fix (owner playtest, 2026-11-25; built 2026-11-25)

The stair tunnel out of the room has to be climbable by a leader-sized zombie (`CampPiece.room`):
- **Headroom:** a mob hops up stairs with its back half still under the lower ceiling of the step behind, so the tunnel clears 4 above every step and above the doorway cell (`TUNNEL_HEADROOM`), so the tunnel opens to the sky from its first step. A room one wide toward the stairs is not shifted away from them, and the reserved `stairs` footprint starts at the first step, so the opening stays clear of the fire's seats.
- **Falling ground:** sand or gravel left over a tunnel cell (trodden ground over the doorway) becomes the kind's rock, so nothing falls into the doorway.
- **Bones by the door:** no bone blocks in the room's row next to the stairs.
- **The way out on uneven land:** past the top step the ground is cut or filled flush with it for 3 cells (`MOUTH_LEVEL`), then may rise at most a block a cell over the next 6 (`MOUTH_SLOPE`) back up to the land. Only earth is cut, and never under something built; the camp's own weeds there are cleared.
- Small camps whose banner found no spot in 16 tries try 48 more a block further out (a camp must always have a banner).
