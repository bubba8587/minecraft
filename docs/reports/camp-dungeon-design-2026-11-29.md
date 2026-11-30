<!-- dte:C1,B15 -->
# Camps become mini dungeons: design (2026-11-29)

Design and art direction for the owner's "Planned: camps become mini dungeons" (`specs/monster-camps/README.md`), written so builder agents can build it without guessing. Not built yet. Governing leaf: C1 (Reworked Mobs' direction); no new leaf. All blocks are vanilla (B15).

**Owner's calls** (2026-11-29, from the spec plus the coordinator's follow-up):
- Rooms by size: small 2, medium 2-3, large 3, each a floor below the last, joined by stair tunnels.
- A banner in each room, counted with the surface banners.
- Treasure in each room, better as you go down, without overdoing the top end.
- The leader waits in the bottom room and stays there, day and night.
- **Floor guards defend their own floor.** They may follow the player **down** to lower floors, but never **up** past their own floor: they turn back at the tunnel going up. Only surface members chase out into the open, so the sun can't be used to burn the guards by day, and the lower banners mean going down.
- Patrols stay as they are.
- Roster counts: "fill it however you need", while keeping drop and XP totals from turning a camp into a farm.
- "Set a room size and then diverge."
- Assumed already built (the sun-AI fix): camp mobs avoid the sun only while they have no target.

Everything marked **(designer)** is my own call, for the owner to review.

---

## 0. In one paragraph

Every camp keeps today's surface camp and today's top room under the fire. Below the top room, one or two more rooms go down the same way: 7 blocks deeper per floor, and 8 to the leader's hall. Each is linked to the room above by a 2-wide stair tunnel with a landing halfway, and most tunnels turn there. Each room has a wall banner and a chest; the chests get better with depth. The bottom room is the leader's hall: taller, with a dais under its banner and bone pillars. Guards are posted per floor and only fight on their floor and below. At night the surface is busy; by day it's quiet and the fight is underground. Holes from caves, water or lava are sealed with a one-block rock shell. Floors that can't fit (shallow worlds, hillsides) are left out, and the deepest floor that was built becomes the leader's hall.

---

## 1. Layout

### 1.1 The anchor (designer)

| Anchor | Value |
|---|---|
| **Base room** | **7 wide x 5 deep inside, 3 high** (air). "Wide" is across the room's up doorway, "deep" is toward it. The walls, floor and ceiling are one block each round that. |
| **Base floor depth** | **7 blocks floor to floor** (7 stairs between floors) |
| Top room's floor | 5 below the fire's ground (today's depth, unchanged) |
| Tunnel | 2 wide, 4 blocks of air above every step, landing and doorway (`TUNNEL_HEADROOM`, today's fix), full-block floors |

7 x 5 is today's medium room at its usual size. It holds a leader-sized mob, a chest, a banner and 2-3 guards without crowding. 7 blocks between floors leaves 2 blocks of rock between a room's ceiling and the floor of the room above where they overlap in plan, so the player can't dig through in one block.

### 1.2 How each room varies from the base

Applied in this order: size class, then floor, then a random roll per room.

| Rule | Width (across the up door) | Depth (toward the up door) | Height |
|---|---|---|---|
| Base | 7 | 5 | 3 |
| Size class: small | -2 (5) | 0 | 0 |
| Size class: medium | 0 (7) | 0 | 0 |
| Size class: large | +2 (9) | 0 | 0 |
| Floor: top room (floor 1) | 0, keeps today's off-centre shift of up to 1 (never toward its stairs) | 0, capped at 5 (7 in large camps) so the surface tunnel still comes out inside the clearing (today's rule) | 0 |
| Floor: middle room | 0 | 0 | 0 |
| Floor: leader's hall (the bottom room built) | 0 | **+2** | **+1 (4 high)** |
| Random per room (designer) | half-width -1 / 0 / +1 at 25 / 50 / 25 % | same, rolled separately | none |
| Clamp | half-width at least 1 (at least 2 in the hall), width at most 11 | half at least 1 (at least 2 in the hall) | |

So a small camp's rooms run 3-7 wide, a medium's 5-9 and a large's 7-11. Depths run 3-7, or 5-9 in the hall. Today's top room is 3-9 wide by 3-7 deep, so the top room stays about the same.

### 1.3 Floor depths

Below the fire's ground (y 0 = the block the fire stands on):

| Camp | Floor 1 (top) | Floor 2 | Floor 3 | Bottom of the box |
|---|---|---|---|---|
| Small (2 floors) | -5 | **-13** (hall: 7 + 1) | | -14 |
| Medium, 2 floors (50 %, designer) | -5 | **-13** (hall) | | -14 |
| Medium, 3 floors (50 %) | -5 | -12 | **-20** (hall: 7 + 1) | -21 |
| Large (3 floors) | -5 | -12 | **-20** (hall) | -21 |

The number is the floor block's level; the air starts one above it. Camps sit at sea level or higher (`CampStructure`), so the deepest floor is at about y 42 or higher, far above deepslate, trial chambers and ancient cities.

### 1.4 How floors connect

Each room has **one up doorway** (toward the surface) and, except the hall, **one down doorway**. Room k+1's up tunnel *is* room k's down tunnel.

**Where the down doorway goes:** on room k's **far wall** (opposite its up doorway) or one of its two **side walls**, never the wall it came in by. The player always has to cross the room, and the next room is offset sideways, not stacked under it. The doorway is 2 wide, in the middle of the wall: the middle cell plus one to the side the dungeon's random stream picks, as today's up tunnel does.

**The tunnel**, from room k down:

| Part | Cells | Walking height |
|---|---|---|
| Doorway (in room k's wall) | 1 x 2 | room k's floor |
| Top landing | 1 x 2 | room k's floor |
| Flight A | 4 stairs | down 1 per cell |
| Mid landing | 2 x 2 | flat, level with flight A's last stair |
| Flight B | 3 stairs (4 into the hall) | down 1 per cell |
| Doorway into room k+1 (in its up wall) | 1 x 2 | room k+1's floor |

At the mid landing the tunnel either goes **straight on** or **turns 90° left or right** (flight B leaves the landing on its side). **The tunnel into the leader's hall always turns (designer)**, so nobody standing in the room above, or high on the stairs, can see into the hall. Stairs face the way up, as today. Every doorway, landing and stair has 4 air above its walking block.

**Choosing the layout (designer):** for each floor below the first, the dungeon's random stream shuffles the options (3 walls x {straight, left, right}, or 3 walls x {left, right} into the hall) and takes the **first one that passes every check**:

1. **Reach:** every shell block of the new room and tunnel lies within `DUNGEON_REACH` of the fire on each axis: **small 16, medium 19, large 21**.
2. **Clearance:** at least 1 block of untouched rock between its shells (3D boxes, shells included) and every earlier room's and tunnel's, except the room and tunnel it joins. This includes the buried part of a half-buried skull rock (its footprint, from 5 below the ground up), so the dungeon never cuts into the skull.
3. **World floor:** the new room's floor block is at least 4 above the world's lowest block (above the bedrock zone).
4. **Cover:** see 1.8 (ground sampled at placement).

If no option passes, that floor and everything below it are left out (1.8).

### 1.5 Small camp example

Plan view, north up. Each character is one block, x runs east (x = -13 at the left edge), z is printed per row. `1`/`2` are floor cells of room 1/2 (at different depths), `#` room walls, `D` doorways, `=` landings, `<` `^` stairs (the arrow points **downhill**), `u` today's surface tunnel (climbing east to the surface), `F` the fire (on the surface above room 1), `b` wall banner, `c` chest, `L` leader's spot, `s` the hall's dais (a row of slabs), `P` bone pillars.

```
         0    5    0    5
z -14
z -13  ###b###                 room 2 = the leader's hall: floor -13, 4 high
z -12  #Psssc#
z -11  #22222#
z -10  #22L22#
z  -9  #22222#
z  -8  #22222#
z  -7  #22222#
z  -6  #P222P#
z  -5  ##DD###
z  -4    ^^                    flight B: 4 stairs north, -10 to -13
z  -3    ^^     ###b###
z  -2    ^^     #1111c#        room 1: floor -5, 3 high, 5 x 5
z  -1    ^^     #11111#
z   0    ==<<<<=D11F11Duuuuu   flight A: 4 stairs west, -6 to -9; mid landing turns north
z   1    ==<<<<=D11111Duuuuu
z   2           #11111#
z   3           #######
```

The same camp unfolded along the walking path (each column is one cell walked, from outside the camp down to the hall). `"` ground, `\` stairs, `=` doorways and landings, `_` room floors, `.` rock or earth:

```
y   0 """"\    ..........................
y  -1 .....\    .....  ..................
y  -2 ......\           .................
y  -3 .......\           ................
y  -4 ........\           ...............
y  -5 .........=_____==      ............
y  -6 .................\      ...........
y  -7 ..................\      ..........
y  -8 ...................\      .........
y  -9 ....................\==
y -10 .......................\
y -11 ........................\
y -12 .........................\
y -13 ..........................\=_______
y -14 ...................................
      oooouuuuuD11111D=tttt==ttttD2222222
      (o outside, u surface tunnel, 1 room 1, t tunnel, 2 hall)
```

### 1.6 Large camp example

x = -15 at the left edge. Same key. Room 2 lies under room 1's west side and room 3 under its north side, at different depths: 7 and 15 blocks apart in height, so the shells never touch.

```
      5    0    5    0    5    0
z -21
z -20             #####b#####      room 3 = the hall: floor -20, 4 high, 9 x 7
z -19             #P33sss33c#
z -18             #333333333#
z -17             #3333L3333#
z -16             #333333333#
z -15             #333333333#
z -14             #333333333#
z -13             #P3333333P#
z -12             #####DD####
z -11                  ^^          flight B: 4 stairs north, -17 to -20
z -10  #####b#####     ^^
z  -9  #c22222222#     ^^          room 2: floor -12, 3 high, 9 x 5
z  -8  #222222222#     ^^
z  -7  #222222222D=>>>>==          flight A: 4 stairs east, -13 to -16 (under room 1), turn north
z  -6  #222222222D=>>>>==
z  -5  #222222222####b###
z  -4  ####DD######1111c#
z  -3      ^^     #11111#          room 1: floor -5, 5 x 9
z  -2      ^^     #11111#
z  -1      ^^     #11111#
z   0      ==<<<<=D11F11Duuuuu    flight A west -6 to -9, turn north, flight B -10 to -12
z   1      ==<<<<=D11111Duuuuu
z   2             #11111#
z   3             #11111#
z   4             #11111#
z   5             #######
```

Unfolded:

```
y   0 """\    ...........................................
y  -1 ....\    .....  ...................................
y  -2 .....\           ..................................
y  -3 ......\           .................................
y  -4 .......\           ................................
y  -5 ........=_____==      .............................
y  -6 ................\      ............................
y  -7 .................\      ...........................
y  -8 ..................\       .....  ..................
y  -9 ...................\==            .................
y -10 ......................\            ................
y -11 .......................\            ...............
y -12 ........................\=_____==      ............
y -13 .................................\      ...........
y -14 ..................................\      ..........
y -15 ...................................\      .........
y -16 ....................................\==
y -17 .......................................\
y -18 ........................................\
y -19 .........................................\
y -20 ..........................................\=_______
y -21 ...................................................
      ooouuuuuD11111D=tttt==tttD22222D=tttt==ttttD3333333
```

The large example reaches 20 from the fire (room 3's south wall), inside its reach of 21.

### 1.7 Bounding box

- **New rule:** the piece's box is the union of today's surface box (`CampPiece.box`: radius + 5 or more, 22 up; 21 out for large camps with a skull yard) and every room and tunnel shell grown by 1. Its bottom is the lowest shell minus 1. So it reaches `max(today's half-width, DUNGEON_REACH + 1)`: **small 17, medium 20, large 22**, and down to -14 or -21.
- It's computed from the plan, and the plan has to exist before `super(...)` in the constructor. So build the plan in a static helper and pass the box from it (builder).
- **Safe for generation:** the widest box is 45 x 45, at most 4 x 4 chunks. Vanilla writes structure references to chunks up to 8 chunks from the start, and its jigsaw structures go to 116 blocks. Each chunk still builds only its own part (`ClippedBuild`). Camps still go in at `top_layer_modification`, the **last** worldgen step, so caves, aquifers, ravines, lava lakes, ores, springs and vanilla dungeons already exist and are overwritten as needed (section 2).
- **Side effects of the bigger box**, which uses the existing rules, no change needed:
  - the banner and lit-fire checks (`CampBanners.standsIn`, `litFireIn`) read block entities over more chunks (up to 16 instead of 4 to 9), still only while a player is within 96;
  - the "camp's area" for re-arming and for quieting with a lit fire grows to the box (up to 22 out instead of 12-21);
  - `LoadedBlockEntities.in` returns null until all those chunks are loaded, so the checks wait a moment longer on approach.

### 1.8 When floors don't fit

The floors are planned top-down from the dungeon's random stream. A floor is left out, **with every floor below it**, when:

| Case | Rule |
|---|---|
| Superflat or a shallow world | its floor block would be less than 4 above the world's lowest block. Superflat (ground at -61) gets no rooms at all, as today. |
| Hillside or valley next to the camp | **cover check at placement (designer):** in `CampStructure.findGenerationPoint`, after today's slope check passes, the ground (`getFirstOccupiedHeight`, `OCEAN_FLOOR_WG`) is sampled at the 4 shell corners and the middle of each room below floor 1 and at each mid landing. The shell's top must be at least **3** blocks below the lowest sample. Room 1 and the cells next to it keep today's cover of 1 (they lie under the camp's clearing). A failed option tries the next one (1.4); if none passes, the floor is dropped. |
| No option fits the reach or clearance | the same: drop it and those below. |
| Oceans | don't apply (camps need dry land). |

- **The deepest floor built becomes the leader's hall**: +2 deep, 4 high, dais, hall loot by its floor number (section 5). Each option is checked at hall size (the larger size), so whichever floor ends up the hall still fits.
- **No floors at all:** the leader stands by the fire, as today on superflat.
- **Guards of a floor that wasn't built** go to the deepest floor that was, or to the surface if there are none. The total per size never changes.

### 1.9 Plan order, random streams, saved data (for the builder)

1. **Main stream, unchanged order:** stairs, room half-widths, offset, stairs side, chest side, spawn angle, banner rotation, then every surface piece, as today. Keep every draw in place, so the surface layouts stay as varied as now.
2. **Room 1's size** comes from a new **dungeon stream** (`seed ^ 0xD06E0FL`, designer). For new pieces, the reserved `stairs` footprint uses room 1's new toward-the-stairs half-width.
3. **Surface plan:** as today.
4. **Floors 2 and 3:** from the dungeon stream, last, checked against everything (the buried skull included).
5. **Saved on the piece (NBT):** `"Layout": 2` and `"Dungeon"`, an int array with the option index picked per floor (-1 means no floor). This is needed because the cover check reads the terrain, which the piece can't do again when it's loaded from disk.
6. **Legacy pieces** (no `Layout` tag): camps already generated in a saved world keep today's single room and today's box. Otherwise their not-yet-generated chunks would build a different camp.
7. **Nether outposts** keep their single portal room in every case (section 7).

**CampSite** gets optional saved fields; old sites read them as empty and behave as today:
- `floors`: per floor, the room's air box, its up tunnel's air boxes, its room spot and its banner position;
- `leader`: the hall's leader spot.

The shade list gains every room's floor cells.

---

## 2. Terrain hazards

Camps build last, so they see the finished terrain and can overwrite it. **The rule is to seal, not shift** (designer). Moving rooms around would make the layout depend on terrain the plan can't read cheaply.

| Hazard | Rule |
|---|---|
| **Caves, noise caves, ravines** cutting a room or tunnel | **Seal the shell:** every carved cell (room air, tunnel air, doorways) gets a one-block shell. After the room or tunnel is built, any shell cell that isn't a solid block (air, cave air, water, lava, plants, glow lichen, cave vines, dripstone) becomes that floor's wall rock. Rooms already write their walls, floor and ceiling every time. The new part is the tunnels' ceilings and the blocks under their stairs and landings (today only their side walls are filled). A room crossing a ravine ends up as a closed stone box standing in it, as trial chambers do in big caves. |
| **Water** (aquifers, underground lakes) | The same seal. Water inside a carved cell becomes air, and water in the shell becomes rock, so nothing flows in. |
| **Lava** (lava lakes, springs) | The same seal, plus **a second layer for lava (designer):** lava within 2 blocks of any carved cell becomes rock. A player who mines one wall block isn't flooded. |
| **Falling blocks** | Sand or gravel directly over tunnel air becomes rock (today's rule, now on every tunnel). Room floors that roll sand or gravel (husk, skeleton and stray top rooms) get rock under them where the cell below isn't solid. |
| **Vanilla spawners and chests** from dungeons or mineshafts in a carved cell or the shell | Carved cells become air as usual. A spawner in the shell becomes rock (designer), so no hidden spawner feeds the rooms. |
| **Late neighbours:** features of a chunk next door (springs, glow lichen, cave vines, ore blobs) that decorate after our chunk was built | **First-visit tidy (designer):** when a camp is first registered (a player within 4 chunks), one pass over its room and tunnel air boxes (at most about 7 boxes of under 400 cells) turns any fluid or light-giving block into air. Ore in our walls is harmless and stays. |
| **Shallow worlds, hillsides** | Section 1.8. |

**Rejected:** vanilla's `terrain_adaptation: encapsulate`, which trial chambers use to fill in solid ground round their pieces. It applies to every piece of a structure, so it would fill the camp's clearing and the air over it with stone. It also doesn't stop carvers. Sealing at build time covers more cases.

---

## 3. Art direction

**The feel:** going down reads as **older and rougher**. The top room is the camp's lived-in cellar, timber and dirt as today. The middle room is old masonry the camp moved into. The hall is the oldest, most built and most boney. Everything is vanilla, nothing gives off light, and nothing is new art, so **no rows for `docs/art-todo.md`**.

### 3.1 By floor (every kind)

| | Floor 1: the den (as today) | Middle floor: the old hall | Bottom: the leader's hall |
|---|---|---|---|
| Walls | kind's rock (`CampKind.rock`) | the kind's "old masonry" mix (3.2) | the kind's "ancient" mix (3.2), 10 % bone blocks |
| Ceiling | beamed: kind's log every 2nd row, planks between | kind's rock, with a log beam every **3rd** row (older timber, fewer beams) | rock; no wood |
| Floor | trodden (mud becomes packed mud), full blocks | the floor mix (3.2) | the floor mix (3.2) |
| Corners | cobwebs (70 %) | cobwebs (70 %) and 10 % of the top air row's edge cells | **bone-block pillars** (vertical, floor to ceiling) in the corners the chest doesn't use; cobwebs at 10 % of the top row's edge cells |
| Clutter | a few bone blocks (6 %), none by a doorway; **1-2 carpet bedrolls** along a side wall (designer: the guards sleep here) | bone blocks 8 %, **1-2 iron chains** 1-2 long hanging from beams, **1 skull** (`kind.skull()`) on the floor under the banner | **the dais:** a row of 3 bottom slabs (3.2) against the banner wall, centred under the banner, with the kind's skull on the middle slab; bone blocks 6 % |
| Tunnel down to here | | stairs `kind.stairs()` (today's) | the hall's brick stairs (3.2) |

- **Hanging roots** (zombie and bogged middle and bottom floors): on 10-15 % of ceiling cells that have a solid block above them. They need no light and give off none.
- **No bones or clutter** in the row next to any doorway, or on the cell in front of the banner, the chest or the dais. A clear path from each doorway to the next one and to the banner is kept (tested, section 8).

### 3.2 Materials per kind

Walls and floors are a per-cell mix by roll, the way `CampKind.rock` works today. A builder adds `oldRock(roll)`, `ancientRock(roll)`, `deepFloor(roll, floor)`, `hallSlab()` and `hallStairs()` to `CampKind`.

| Kind | Middle walls | Hall walls (+10 % bone) | Middle floor | Hall floor | Hall slab / stairs |
|---|---|---|---|---|---|
| **Skeleton** (spruce; stone) | cobblestone 40, stone bricks 30, cracked stone bricks 20, andesite 10 | stone bricks 45, cracked stone bricks 30, chiseled stone bricks 5, cobblestone 10 | cobblestone 50, stone 25, gravel 25 | polished andesite 50, stone bricks 30, cracked stone bricks 20 | stone brick slab / stone brick stairs |
| **Zombie** (dark oak; mossy) | mossy cobblestone 40, mossy stone bricks 30, tuff 20, cobblestone 10 | mossy stone bricks 40, tuff bricks 25, cracked stone bricks 15, chiseled tuff bricks 10 | rooted dirt 30, coarse dirt 30, mossy cobblestone 40 | tuff bricks 40, polished tuff 30, mossy stone bricks 30 | tuff brick slab / mossy stone brick stairs |
| **Husk** (acacia; sandstone) | sandstone 40, cut sandstone 30, smooth sandstone 20, terracotta 10 | cut sandstone 40, smooth sandstone 25, orange terracotta 15, a **chiseled sandstone band** at hall floor + 2 (temple nod) | smooth sandstone 50, sandstone 30, sand 20 | smooth sandstone 50, cut sandstone 30, orange terracotta 20 | cut sandstone slab / smooth sandstone stairs |
| **Stray** (spruce; stone and ice) | stone 30, packed ice 30, polished diorite 20, cobblestone 20 | packed ice 40, stone bricks 25, blue ice 15, polished diorite 10 | stone 40, packed ice 30, snow block 30 | packed ice 40, stone bricks 30, polished diorite 30 | stone brick slab / stone brick stairs |
| **Bogged** (mangrove; mud) | mud bricks 40, packed mud 25, mossy cobblestone 25, mossy stone bricks 10 | mud bricks 45, mossy stone bricks 20, packed mud 15, mossy cobblestone 10 | packed mud 50, mud bricks 30, coarse dirt 20; moss carpet on 10 % of cells | mud bricks 50, packed mud 30, mossy stone bricks 20 | mud brick slab / mud brick stairs |

- **No plain ice** anywhere: a player's torch would melt it into water. Packed and blue ice don't melt.
- **No mud** (not a full block) and **no gravel or sand over air** (they would fall; the seal in section 2 puts rock under them).

### 3.3 The banner spots

- Floors 1 and 2: the wall banner hangs alone in the middle of its wall (section 6). Floor 2 adds the kind's skull on the floor under it, the camp's little shrine.
- Hall: the banner hangs over the dais and its skull, between two bone pillars (in the corners), with the chest in the corner beside it. It reads as the back of a throne room. The leader stands one cell in front of the room's middle, toward the dais.

### 3.4 Lighting

- **No light-giving blocks anywhere** (owner: camps are dark). Unlit candles are allowed as clutter but aren't needed. The existing dark check in `everyCampBlockIsSupported` covers the new blocks too.
- **Sky light** reaches only the surface tunnel and the edge of room 1 near its doorway (as today). Floors 2-3 have no sky light, so the sun never touches them.
- Natural cave mobs can still spawn in the dark rooms, as they can in today's room (designer: unchanged; a cleared dungeon can hold the odd spider, like any dark place).
- Screenshots use night vision (today's practice).

---

## 4. Roster and AI

### 4.1 Counts and posts (designer, per the owner's "fill it however you need")

Each member is **posted** to the surface or to one floor when it appears, and its post never changes (saved as an entity tag, e.g. `bubbas_reworked_mobs.camp.floor:<n>`, 0 = surface). The leader is posted to the hall.

| Camp | Total (leader included) | Today | Surface | Floor 1 | Floor 2 | Floor 3 |
|---|---|---|---|---|---|---|
| Small (2 floors) | **6** | 4 | 2 | 2 | leader + 1 | |
| Medium, 2 floors | **8** | 6 | 3 | 2 | leader + 2 | |
| Medium, 3 floors | **8** | 6 | 2 | 2 | 2 | leader + 1 |
| Large (3 floors) | **10** | 8 | 3 | 2 | 2 | leader + 2 |

- Every room has at least 2 mobs (leader included), so each floor reads as guarded.
- `CampTuning.Size.roster` becomes small 5, medium 7, large 9 (plus the leader). Builders put the split in `CampTuning` as one table.
- **Archers** (skeleton, stray, bogged) on the surface man the towers first (lookouts, today's rule, home on the platform). The rest stand round the fire.
- **Day versus night: the same posts.** Floor guards are on their floors at any hour. Only the surface members' spots change:
  - by night they're round the fire and on the towers;
  - by day, on roofed tower platforms and in the surface shade (lean-to, under towers, inside a skull rock);
  - if the surface shade runs out by day, the extra surface members appear in room 1. They stay surface members and come up at night.
- Husks don't burn, so their surface members stand round the fire by day too.
- Floors that weren't built: section 1.8 (their guards join the deepest floor that was).

### 4.2 Where each member may go

Each post has two areas (designer), saved on the site per floor:
- the **walk area**: its room, everything below it, and the tunnels between;
- the **sight area**: the walk area plus its own up tunnel, all the way to the room above's doorway (for floor 1, the surface tunnel to its top step).

| Who | Walk area (paths only here) | Sight area (targets players here) |
|---|---|---|
| Surface member | today's home (`r + 2` round the fire) and every floor below | the same |
| Floor-k guard | room k, every room and tunnel below it | the walk area plus room k's up tunnel |
| Leader | the hall | the hall plus its up tunnel |

What players see:
- **Guards follow you down, never up.** Run down to floor 3 and floor-1 guards chase you there. Run up and they stop at their own up doorway: melee guards wait there, archers keep shooting up the stairs.
- **Nothing can be pulled into the sun** except surface members, who are the only ones in the open. With the sun fix, they chase into daylight and burn, as vanilla zombies do.
- **No cheese from the stairs:** a player on a room's up tunnel is in that room's sight area, so the guards turn on them (archers shoot, melee guards wait at the doorway). The leader's tunnel always turns (1.4), so the room above has no view down into the hall.
- **The leader stays in its hall** day and night, and only fights what comes into the hall or down its stairs.

**How it's built (designer; mostly vanilla's home system):**
- **Targeting:** vanilla's `TargetGoal` and `MeleeAttackGoal` already drop a target outside the mob's home (`Mob.isWithinHome(target)`), and random strolls already stay inside it (`GoalUtils.isRestricted`). Camp members keep their vanilla home (`setHomeTo`), and **one mixin on `Mob.isWithinHome(BlockPos)` and `(Vec3)`** answers with the post's sight area (a handful of box checks, from the site) instead of a sphere.
  - Why not plain vanilla: the home is a single sphere, and a sphere can't cover one floor plus the floors below without also covering the floors above and the woods round the camp.
  - Home radius for vanilla's "near home" test: the box's half-diagonal, so strolls are always filtered.
- **Not walking up:** like the ward mixins in Totems & Artifacts (`WalkNodeEvaluatorMixin.getPathTypeOfMob` returns `BLOCKED`), a floor guard or the leader treats cells of **its own up tunnel that are higher than its current block** as blocked. Paths stop at its doorway, and a guard knocked up the stairs can still walk back down.
  - Why not vanilla: no vanilla goal keeps a chasing mob to part of its home.
- **Leash (reworked `CampMemberMixin`):**
  - surface members keep today's rule (32 from the fire, walk home);
  - a floor guard or the leader with no target that ends up outside its walk area walks back to its room's spot.
- **Lookouts:** unchanged (home on their platform, radius 2).
- **Sun goals:** surface members as today (the sun-AI fix: they avoid the sun only with no target). Floor guards keep the goals, but those never matter: their areas have no sky.
- **Patrols:** unchanged (owner).

### 4.3 What they do

- **By night:** surface members stroll the clearing and towers. Floor guards stroll their own floor and those below, so a floor-1 guard can turn up anywhere below.
- **By day:** surface members (burning kinds) keep to shade until they have a target. Floor guards do the same as at night; the sun can't reach them.
- **When a player comes in:** surface members fight in the open. Each floor's guards hold their floor and follow the player down. The leader holds the hall. **To disarm a camp, the player has to clear the way down**, because a banner hangs on every floor.

### 4.4 Drops and XP: not a farm

Camps reset at most once a day (a 1-in-3 roll per daily check, only while nobody is within 96 blocks, or for sure the day after re-arming). **Chests never refill**, so a reset gives back only mobs.

| Per clear | Small (6) | Medium (8) | Large (10) |
|---|---|---|---|
| XP (5 per mob, about 10 for the geared leader) | ~35 | ~45 | ~55 |
| Bones or rotten flesh, arrows (about 1 each per mob, vanilla drop tables) | ~6 + ~6 arrows (archer kinds) | ~8 + ~8 | ~10 + ~10 |
| Leader gear (weapon 50 %, helmet 20 %, chestplate 20 %) | 0.5 weapon, 0.4 iron armour | the same | the same |

- **Most a player can get by re-arming every day** (one reset per 20-minute day): 3 large clears an hour, about **165 XP, 30 bones or flesh, 1.5 leader weapons and 1.2 iron armour pieces an hour**. With the 1-in-3 roll and no re-arming, about a third of that.
- **Compared with vanilla:** a dungeon spawner farm gives hundreds of mobs an hour, and an unlit area at night several dozen. Camps stay a fight you go to, not a farm.
- The owner's aim stays met: camps are where players get skeletons and zombies now that natural surface spawns are cut to 15 %.

---

## 5. Loot

**A chest in every room, always (designer).** The owner's "chance for treasure" lives in each table's bonus rolls (they can come up empty). The chest is in a corner of the banner wall, the corner farther from the down doorway (either corner in the hall), facing into the room.

**Tier by floor number (designer):**

| Floor | Table | |
|---|---|---|
| 1 | `chests/camp_room` | today's, unchanged |
| 2 | **`chests/camp_hall`** | new: between the room and the tower |
| 3 | **`chests/camp_hoard`** | new: just under the skull chest's top end |

Small and two-floor medium camps put the middle tier (camp_hall) in their leader's hall. Only three-floor camps (37.5 % of camps) have a hoard. This keeps the top end rare (open question 2).

### 5.1 The new tables (26.3 `"modifier"` form)

**`chests/camp_hall`:**
- Pool 1, 2-4 rolls:

  | Item | Weight | Count |
  |---|---|---|
  | bone | 15 | 1-5 |
  | arrow | 12 | 3-9 |
  | rotten flesh | 10 | 1-4 |
  | coal | 8 | 1-4 |
  | iron nugget | 10 | 3-8 |
  | gold nugget | 10 | 3-8 |
  | iron ingot | 6 | 1-2 |
  | gold ingot | 4 | 1-2 |
  | string | 6 | 1-3 |
  | candle | 4 | 1 |

- Pool 2, 1 roll:

  | Entry | Weight | Count or enchantment |
  |---|---|---|
  | nothing | 22 | |
  | iron ingot | 10 | 1-3 |
  | gold ingot | 8 | 1-2 |
  | emerald | 8 | 1-3 |
  | golden carrot | 5 | 1-3 |
  | book | 8 | `enchant_randomly` |
  | iron sword | 4 | `enchant_randomly` |
  | bow | 4 | `enchant_randomly` |
  | golden apple | 2 | 1 |
  | name tag | 2 | 1 |

**`chests/camp_hoard`:**
- Pool 1, 3-5 rolls:

  | Item | Weight | Count |
  |---|---|---|
  | bone | 15 | 3-7 |
  | gold nugget | 10 | 3-9 |
  | gold ingot | 8 | 1-3 |
  | iron ingot | 10 | 1-3 |
  | emerald | 8 | 1-3 |
  | arrow | 8 | 4-10 |
  | rotten flesh | 8 | 2-6 |
  | golden carrot | 5 | 1-3 |

- Pool 2, 1 roll, the leader's piece (`enchant_with_levels` 5-10):

  | Entry | Weight |
  |---|---|
  | nothing | 4 |
  | iron sword | 6 |
  | iron axe | 4 |
  | bow | 4 |
  | iron helmet | 3 |
  | iron chestplate | 3 |
  | iron leggings | 2 |
  | iron boots | 3 |

- Pool 3, 1 roll:

  | Entry | Weight | Count or enchantment |
  |---|---|---|
  | nothing | 8 | |
  | book | 5 | `enchant_with_levels` 5-10 |
  | golden apple | 3 | 1 |
  | diamond | 1 | 1 |
  | name tag | 2 | 1 |

- **No music discs** (they stay skull-only).

### 5.2 Expected values per chest

Worked out the same way as the spec's Chest tiers section (rolls x weight share x average count):

| Item | Room (floor 1, today) | **Hall (floor 2)** | **Hoard (floor 3)** | Skull (top end) |
|---|---|---|---|---|
| iron nuggets | 1.59 | 1.94 | 0 | 0 |
| gold nuggets | 1.27 | 1.94 | 3.33 | 3.78 |
| iron ingots | 0.31 | 0.59 | 1.11 | 1.30 |
| gold ingots | 0.15 | 0.38 | 0.89 | 1.62 |
| emeralds | 0.15 | 0.22 | 0.89 | 1.08 |
| golden carrots | 0.13 | 0.14 | 0.56 | 0.81 |
| enchanted book | 0.077 (random) | 0.110 (random) | 0.263 (levels 5-10) | 0.400 (levels 5-15) |
| enchanted sword or bow | 0.051 each | 0.055 each | | |
| enchanted gear piece | | | 0.86 (levels 5-10) | 1.00 (levels 5-15) |
| golden apple | 0.013 | 0.027 | 0.158 | 0.267 |
| diamond | 0 | 0 | 0.053 | 0.100 |
| name tag | 0 | 0.027 | 0.105 | 0 |

The hoard sits under the skull chest on every line.

**Per average camp** (45 % small, 35 % medium with half at 3 floors, 20 % large):
- **diamonds** about **0.027** (today about 0.007; the fire chest's 0.05 was cut earlier);
- **golden apples** about **0.13** (today about 0.04; a vanilla dungeon gives about 0.25);
- every camp gains one hall chest, and 37.5 % also gain a hoard.

**Relic map shreds** (Totems & Artifacts `RelicTuning`): not in the hall or hoard (designer), following "fire and room only, not tower or skull". A builder adds them to that map if the owner wants.

---

## 6. Banners

- **Surface banners: unchanged** (1 / 2 / 3 by size, on towers or posts).
- **One more per room**, so the totals are small 3, medium 4-5 and large 6.
- **Placement:**

  | | Rule |
  |---|---|
  | Block | a **wall banner** (`CampBanners.wall(kind)`, painted with `paint`), facing into the room |
  | Height | **room floor + 3** (the top air row), so the cloth hangs over floor + 2 and floor + 3, at eye level, clear of mobs' heads |
  | Wall (the banner wall) | the **far wall** (opposite the up doorway), or a **side wall** when the far wall has the down doorway. Of the two side walls, the one without a doorway; if neither has one, the stream picks. In the hall: always the far wall, over the dais. Never a wall with a doorway. |
  | Position on the wall | the middle cell (for an even width, the cell nearer the up doorway's side) |
  | The cell in front | the room floor cell in front of the banner stays clear (no bones, chest or pillar), so the banner can be reached |

- The banner hangs on the room's own wall block: a full solid rock block, which the wall banner needs to stay up.
- **The existing checks still find them:** `CampBanners.standsIn(level, site.box, kind)` reads every `BannerBlockEntity` (wall banners included) inside the box. The box now reaches the bottom room (1.7), so nothing else changes.
- **Disarming and re-arming: unchanged.** Every banner of the kind in the box has to go, so the rooms count. Putting one back anywhere in the box re-arms the camp.
- As today, a block entity is painted only when the chunk being built holds the banner (`ClippedBuild`).

---

## 7. Nether outposts, pillager outposts, patrols

- **Nether outposts: unchanged** (designer, as the spec already says).
  - They have their own climax: the deep portal room, and the boss piglin's throne.
  - The day exploit doesn't happen there: piglins don't burn and the Nether has no sun.
  - Going down hits the lava sea fast: outposts sit only 10 above it, and the portal room is already 7 deep.
  - In code: `kind.nether()` always uses the single portal room, so `NetherOutpostStructure` and the outpost tests stay as they are.
- **Pillager outposts: unchanged.** They're vanilla structures that only use our banners as the key. They have no rooms, and pillagers don't burn.
- **Camp patrols: unchanged** (owner). They read the camp's armed state, which works as before.

---

## 8. Test objectives (for the spec's milestone list) and screenshots

**Test field:** today's `camp_field` is 32 x 14 x 48 and only 8 deep under its camp centre, so dungeon tests need a deeper one. Add `camp_deep_field`, at least **48 x 30 x 48**, with the camp centre 22 above its bottom: stone with a dirt-and-grass top, made by a script, or an empty structure filled in setup. The core roster test keeps the small field, counts the roster against the floors actually built (the guards of missing floors go elsewhere, so the total stays at 6), and asserts that.

**Milestone server tests (`CampsGameTest`):**
1. `dungeonFloorsBySize`:
   - floors: small 2, large 3, medium 2 or 3 (35-65 % three, over 64 seeds);
   - each room's size inside the 1.2 table;
   - shells at least 1 block apart (except joined parts), all inside the box and within `DUNGEON_REACH`;
   - on deep flat ground, every seed in 64 per kind and size gets all its planned floors.
2. `everyFloorCanBeWalked` (extends `zombieCanClimbOutOfTheRoom`), every kind and size, 3 seeds plus once on rising land:
   - a zombie and a leader-sized zombie (1.25x) path from each room's spot up to the room above's spot, and from room 1 to the fire side;
   - the same downward;
   - every tunnel cell has 4 air above it.
3. `everyBannerIsReachable`:
   - each room has exactly one wall banner of the kind, on its banner wall at floor + 3, facing in;
   - a zombie paths from the room's up doorway to the cell in front of it;
   - breaking every surface banner leaves the camp armed; breaking all room banners but one leaves it armed; breaking the last one disarms it; putting one back in a room re-arms it.
4. `roomChestsByFloor`:
   - every room has its chest (floor 1 `camp_room`, 2 `camp_hall`, 3 `camp_hoard`) in a corner of the banner wall, opens, and can be pathed to;
   - 1000 rolls each: the hoard gives a diamond 30-80 times (about 53) and a gear piece 820-900 (about 862); the hall never gives a diamond.
5. `guardsDefendTheirFloor`:
   - a floor-1 guard targets and follows a player down to floor 3;
   - a floor-2 guard with a player in room 1 drops the target (or waits at its own up doorway) and never steps above its doorway;
   - a surface member follows a player out of the clearing up to today's limit;
   - by day, no floor guard is ever under open sky (sampled every 20 ticks for 600 ticks while a player runs up and down).
6. `leaderStaysInItsHall`:
   - the leader, day and night, never leaves the hall (sampled while a player moves round the camp);
   - it targets a player in the hall or on its stairs;
   - from no cell of the room above, or of the tunnel above the mid landing, is there a clear line of sight (block raycast) into the hall's floor cells.
7. `dungeonSealsHazards`: a camp built into a test volume with a water pocket, a lava pocket and an air cave crossing room 2 and a tunnel has, afterwards:
   - no fluid in or touching any carved cell;
   - no lava within 2 of any carved cell;
   - no non-solid shell cell;
   - no spawner in the shell.
8. `shallowWorldDropsFloors`: a camp centred 12 above the world's bottom builds only floor 1; that room becomes the hall, the leader stands there, and the missing floors' guards appear there too.
9. `legacyPieceBuildsTheOldRoom`: a piece loaded from a tag without `Layout` builds today's single room, with today's box.
10. Extend `everyCampBlockIsSupported` (every block survives its update, and no light in overworld camps) and `campPiecesNeverOverlap` (the 3D claims) to the dungeon.
11. Roster split: at noon and at midnight, members per surface and floor match the 4.1 table, the leader is in the hall, and archers are on towers first.

**Client screenshots** (look at each PNG, at night vision; list them in the report):
- **New part `campdungeon`** (also run by `camps`):
  - each kind's large camp (and one small) built into a stone-filled pit in the flat client world (fill about 48 x 30 x 48 first; `/fill` is capped at 32,768 blocks a command, so several fills);
  - per floor, from the up doorway looking in and from the back (`camp-floor<n>-<kind>`, `-back`);
  - each tunnel from its mid landing (`camp-tunnel<n>-<kind>`);
  - the hall with the leader, dais and banner (`camp-hall-<kind>`, close);
  - **a cut-away per size:** after building, clear every block on one side of a vertical plane through the dungeon and shoot from the side, about 30 out, so the owner sees the floors stacked (`camp-cutaway-small`, `-large`).
- **Part `camps`:**
  - `camp-room`/`-room-back` become floor 1's shots;
  - the natural camp (`camp-natural-0`, seed 20261116) adds one shot per floor and the existing path check goes to the bottom room's spot.
- **Part `campextras`:** `camp-stairs-up-<kind>` per floor.
- Run with `-PclientTests=campdungeon,camps`.
- Rebuild the test world afterwards (`python tools/build-testworld.py`) so the natural camp shows its floors.

---

## 9. Open questions for the owner

1. **Caves and ravines:** I seal every room and tunnel in a stone shell, so a room crossing a ravine shows as a stone box in it. Would you rather leave cave openings, the way vanilla dungeons allow 1-5 holes, as side ways in?
2. **The hoard only in three-floor camps:** chests rise by floor number, so small and two-floor medium camps' leaders sit on the middle tier. Or should every leader's hall get the hoard? Diamonds per average camp would go from about 0.027 to about 0.06.
3. **Bigger rosters:** totals go from 4 / 6 / 8 to **6 / 8 / 10** so each floor has at least 2. That's about 55 XP for a large camp, and at most about 165 XP an hour by re-arming daily. Too many, or too few?
4. **Medium camps:** half have 2 floors and half 3. A different split?

---

## Appendix A: prior art (B9)

| Source | What it does | What we take |
|---|---|---|
| Vanilla dungeons (`MonsterRoomFeature`) | cobblestone and mossy-floor rooms; need a solid floor and ceiling; allow 1-5 cave holes; chests against a wall | chests against a wall, the mossy-to-cobble palette. We seal instead of allowing holes (open question 1). |
| Trial chambers | `terrain_adaptation: encapsulate`; rooms in a tuff shell standing in caves; ominous vaults with better loot | a sealed shell that may stand in a cave; loot that rises as you go. Not encapsulate (it would fill the clearing). |
| Ancient city | deep, dark, one big centrepiece at the end | the end room as a set piece: the hall's dais under the banner |
| Trail ruins | buried ruins, older materials lower, suspicious gravel holding the loot | masonry that gets older with depth. Idea not used: suspicious gravel or sand in hall floors. |
| Roguelike Dungeons (Greymerk, GPL-3; ideas only, no code) | floors every 10 blocks joined by stairways; each floor themed by depth; loot by floor; flat worlds handled separately | a fixed spacing as the anchor, a theme per floor, loot by floor number, shallow worlds dropping floors |
| Modrinth (`tools/prior-art.py`: "monster camp", "underground dungeon", "dungeon structures", "multi floor dungeon") | Katters Structures, SH Buried Halls, Ember's Underground Rooms (no source); Feur Extension Fossil "monster camps" (no source, 1.21.1) | nothing adds camps with dungeons under them; nothing to depend on |
| Breath of the Wild, Valheim, Skyrim, Elden Ring (already in the spec) | surface camps | unchanged |

## Appendix B: numbers for `CampTuning` (all designer, for playtests)

| Name | Value |
|---|---|
| `ROOM_BASE_WIDTH`, `ROOM_BASE_DEPTH`, `ROOM_BASE_HEIGHT` | 7, 5, 3 |
| `FLOOR_DEPTH`, `HALL_EXTRA_DEPTH` | 7, +1 |
| `HALL_EXTRA_ROOM_DEPTH`, `HALL_EXTRA_HEIGHT` | +2, +1 |
| size width step | small -2, medium 0, large +2 |
| random half-width roll | -1 / 0 / +1 at 25 / 50 / 25 % |
| `FLOORS` | small 2, medium 2-3 (50 %), large 3 |
| `DUNGEON_REACH` | small 16, medium 19, large 21 |
| `FLIGHT_A`, mid landing, `FLIGHT_B` | 4 stairs, 2 x 2, the rest of the floor depth |
| `DUNGEON_COVER` | 3 (room 1 and the cells next to it: 1, as today) |
| `MIN_FLOOR_ABOVE_BOTTOM` | 4 |
| `LAVA_SEAL` | 2 |
| roster (plus leader), split | small 5, medium 7, large 9; split as in the 4.1 table |
