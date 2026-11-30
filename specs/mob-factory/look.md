<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: the look (code-built and deterministic)

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

**Code-built and deterministic.** `factory/FactoryDesign.design(seed, mob)` is a pure function of a seed and the factory's mob. It returns about 55,000 block placements (55,186 for the zombie test Fabricator, seed 1000) in local coordinates, rotatable in quarter turns:
- origin = the first air above the middle of the platform;
- +z is the entrance, -z the face wall, +x the Warden's tower.

Worldgen places it chunk by chunk ([worldgen](worldgen.md)). Vanilla blocks only (B15); no new blocks, items or entities.

**Cost:** working out a design is one pass over a 69 x 48 x 87 grid plus the shell check. Placing is about 55,000 `setBlock` calls with no neighbour updates (well under a second on the test machine), then a pass to connect walls.

## Parts

All numbers are local blocks.

- **Cavern:**
  - a squashed dome, radius 21 with a 3-wave wobble;
  - floor 8 below the deck (rising at the walls); ceiling 22 above the deck in the middle, 13 at the edge;
  - a 2-block shell of deepslate (cobbled deepslate 12 %, tuff 6 %) seals it, so caves and fluids don't break in;
  - rock faces touching the air carry a little **painted sculk** (floor about 30 %, walls rare), with **sculk veins** creeping over 16 % of the open cells next to rock.
- **The roof is the Fabricator (owner):** a living warped growth that makes the mobs; the teleporter below harvests its drip.
  - A 4-6 block **mass** over the middle (radius about 15.5) of warped wart, with veins of **stripped warped hyphae** (the teal flesh; plain warped stems and hyphae look maroon on camera, so they're avoided), basalt seams, rare shroomlight (0.3 %), the odd bone knot, and a gently lumpy underside.
  - **Crimson streaks** run thinly through the mass, the dripper's skin and the chains. They sit where two seeded wavy sheets both come near zero; those cross in lines, so crimson shows as veins, never patches. Blocks: nether wart block 50 %, stripped crimson hyphae 35 % (the red flesh), crimson hyphae 15 %. `FactoryDesign.crimsonStreak`.
- **The dripper (owner: one dominant one, precisely over the pad):** a stalk hanging from the mass over the middle of the teleporter pad.
  - Where it leaves the mass: a warped wart collar (radius about 3.8).
  - It tapers (radius 3.4 x (1-t)^1.4 + 0.35) as a stalk of stripped warped hyphae. The thick upper part has rings of shroomlight glands on its skin (40 %) and a core gland every 4 blocks; the thin lower half is a beaded spine with a shroomlight every other block.
  - It ends in a single **crying obsidian tip 8 above the deck**. Crying obsidian drips purple tears from its underside (vanilla), so the drip is real and falls on the pad.
  - Eight short wart strands hang round the lower stalk like a membrane.
- **Small drippers:** 34 of the same anatomy, much smaller (2-5 long, a wart collar, a teal stalk, a crying obsidian tip on about 20 %), spread over the roof, none within 5.5 of the dripper. Short over the face wall and in the Warden's line of sight.
- **Chains (owner):** 11-13 of them.
  - Each is a **thin strand** (about one block thick) of warped wart, threaded every ~3 blocks with a **knot** (a ball of stripped warped hyphae about 2.5 blocks across), so it reads as links on a chain. **Every fourth knot is crimson.**
  - Each starts low on the cavern wall and climbs it, then hangs **free under the roof** (at least 1.5 below it, sagging up to 2.5 more between wall and dripper), twisting as it goes, and ends just short of the dripper's stalk (a 1.9-block clear cylinder keeps them from burying it).
  - None start on the face wall, the tower or the tunnel mouth.
- **The hidden spawner:** an empty (inert) vanilla `spawner`, buried 2 blocks up inside the mass right above the dripper's root, wrapped in stripped hyphae on all six sides. The build command prints where it is.
- **Sculk, grown the ancient-city way (owner: match real ancient cities):**
  - How vanilla does it: the city pieces themselves contain **no sculk** (checked: barracks, tall ruin, city centre, walls). They are built clean, degraded by `ancient_city_generic_degradation` (30 % of bricks and tiles cracked, 5 % of blocks rotted away, 5 % of soul lanterns gone), and then the `sculk_patch_ancient_city` feature grows sculk over them: vanilla's real sculk spreader (10 charges of 32, veins left at the edges), a catalyst at half of the patches and 1-3 shriekers.
  - The Fabricator does the same: it is placed clean with **30 % cracked bricks and tiles**, then **vanilla's own `sculk_patch_ancient_city` feature is grown from 7 spots**: 2 on the deck (back-left corner, front-right), 4 on the cavern floor, 1 in the tunnel.
  - Its shriekers are then set to can't-summon (one Warden).
  - The teleporter pad and every redstone lamp are cleared of sculk afterwards, so the working parts stay readable.
  - The deck reads as ancient-city stone with sculk creeping in from the edges.
  - Not done: the 5 % block rot (it would hole the deck).
- **Platform (ancient city + redstone):**
  - a 19 x 19 deck of deepslate tiles (30 % cracked, chiseled every 4th), polished deepslate border and underlayer, upside-down tile-stair corbels under the edge;
  - 2 x 2 deepslate-brick pillars to the floor, with an **observer** staring out of each outer pillar;
  - low tile walls along the sides and front, with gaps for the entrance, the tower stairs and the lower-city stairs (west z 2..4, east z -9..-8);
  - corner posts, the two front ones with **soul lanterns**;
  - six **redstone lamps** set flush in the deck (unlit, nothing powering them);
  - gray candles; two **sculk shriekers** (can't summon) by the face wall, sensors and a calibrated sensor;
  - then the grown sculk, as above.
- **Teleporter pad (at the drop point, the deck's middle, a little forward):** a **lodestone** ringed by **crying obsidian**, then the **timer ring**: eight redstone lamps going round clockwise from the back, with reinforced deepslate between. Built showing five of eight lit (mid-count). Under the deck, soul fire smoulders on soul soil in a pit.
- **Paired beacon halves:**
  - The **floor beacon** stands on a 3 x 3 **iron** inlay framed by polished blackstone bricks (gray candles at the corners), on the deck's left (x -6, z -1, off the face wall's sightline).
  - Straight above, set into the growth, the **ceiling beacon**, with its 3 x 3 iron pyramid above it, ringed by crying obsidian and polished basalt.
  - Both pyramids have **2 layers** (3 x 3 + 5 x 5; the floor's lower layer is hidden in the deck): **68 iron blocks** in all.
  - The column between them is kept clear.
  - With Bubba's Reworked Beacons installed, the ceiling beacon is placed **upside down** (its `upside_down` state, looked up by name: no compile or runtime link) and the pair shows its beam. Without it, both are plain vanilla beacons with no beam.
- **Face wall:** behind the deck, a 3-block-thick deepslate brick wall up to the ceiling.
  - The mob's face is **16 x 16 blocks** (its 8 x 8 face texture at 2 blocks a pixel), in a polished deepslate frame with chiseled corners, with a tile-slab shelf under it. The frame holds 10 redstone lamps (4 along the top, 3 down each side), unlit, so the face stays dark until a player brings light.
  - Faces come from `tools/factory-faces.py`: it reads the vanilla mob texture, posterizes it into 2-4 tones (k-means, contrast stretched), maps each tone to the nearest flat-looking vanilla block (concrete, terracotta, polished stones; no bricks, whose seams fight the pixels), and gives glowing eyes one glowing block. Output: `factory/FactoryFaces.java` (generated).
  - Mobs:
    - **zombie:** moss, green concrete, cut copper, black eyes;
    - **skeleton:** calcite, polished diorite, polished deepslate eyes and mouth;
    - **creeper:** lime, oxidized cut copper, black face;
    - **spider:** polished deepslate and black, eight **magma block** eyes;
    - **enderman:** black concrete, **crying obsidian** eye bars.
- **The Warden's tower (the office, owner):** a deepslate-brick tower from the floor to the ceiling on the +x side (x 14..23, set into the cavern wall), with tile bands.
  - **Split-level office:** a double-height main floor by the window; a sunken **archive** (x 20..22, floor y 4) with the **three filing chests** in wall nooks (x 23, z -2/0/2; they hold the office loot); a **loft** (floor y 9) with a rail, wool, carpet and a lectern, reached by a stair along the north wall.
  - Furnishings: gray wool and carpet; a **desk** (a lectern, a polished deepslate slab desktop with a candle, a tile-stair chair); a **jukebox with music disc 13**; a sculk catalyst grown in at one corner; one soul lantern.
  - A **5-wide, 5-tall open window** framed in chiseled deepslate looks over the deck; under it a ledge on upside-down stairs with tile walls and a soul lantern; stairs lead down to a walkway beside the deck.
  - The **Warden** stands just inside the window, looking out over the platform (passive until woken: [the Warden](running.md#the-warden-f8)).
