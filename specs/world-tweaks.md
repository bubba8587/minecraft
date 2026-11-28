<!-- dte:C8,B15,B17 -->
# Bubba's World Tweaks (spec)

**Status: built.** Player pages: `player-docs/Projects/Bubba's World Tweaks/`.

Mod id `bubbas_world_tweaks`. A small mod for world and environment features that aren't hostile mobs, recipes or tools (owner: "i'm sure we'll have others"). Golems live here too (owner, 2026-11-27): small built creatures that make the world feel alive, never a stand-in for another mod's utility.

## Lava bubbles and lava geysers (owner's design)

- **Lava bubbles:** a **magma block under lava** makes bubbles on the lava surface nearby: the lava version of magma making bubble columns in water (B17: reuse that idea).
  - Each bubble is a **little half-dome on the surface** that swells, then pops with a **goopy "plop"**. Crisp pixel art in a vanilla palette, lit like lava.
  - Owner: bubbles are **slow and sparse**.
  - No new blocks (B15): the magma block and the lava are vanilla.
- **Lava geysers:** now and then a bubbling spot releases **a stream of black smoke**, reusing the look of 26.3's **sulfur geyser** (`PotentSulfurBlockEntity` eruption and its geyser particles) in soot.
- **Lift:** **sulfur geysers and lava geysers both push players up and give a little speed boost.**
  - Vanilla sulfur geysers already launch entities upward (`GEYSER_BASE_LAUNCH_SPEED` 0.3, `GEYSER_LAUNCH_FORCE` 0.2). This mod adds the speed boost to both, and the same launch to lava geysers.
  - It's made for the Glider (Bubba's Extra Recipes): circle a geyser to climb, so the Glider works for Nether travel. It must work without the Glider installed too.
- **Worldgen: none needed** (owner). Vanilla's `ore_magma` already places magma blobs at y 27-36 in the Nether (4 per chunk), around the lava sea surface at y 31, so bubbles and geysers appear naturally along lava sea shores and shallows.
- **Prior art:** Lava Particles | More (client-only boiling bubbles, LGPL, no 26.3 build, no geysers or lift). Nothing does lift.

## As built (2026-11-22, agent 3)

**(builder)** marks the builder's choices. Numbers are in `WorldTweaksTuning`.

### Lava bubbles

- Where a magma block sits under lava (up to 4 deep, `MAGMA_DEPTH`), the surface above it bubbles.
- **Rate:** 6 % per lava display tick over magma (`BUBBLE_CHANCE` 0.06), only where there's air above the lava. Owner: 18 % was "much too fast and frequent", and 0.6 % read as no bubbles at all in play. The client shots spawn their own bubbles, so they don't show the rate; the owner judges that in play.
- **Life:** swells for 50 + 0-30 ticks (2.5-4 s; `BUBBLE_SWELL_TICKS`, `BUBBLE_LIFE_SPREAD`), then bursts over 6 ticks (`BUBBLE_POP_TICKS`) into a ring of droplets.
- **Sound (builder):** vanilla's lava pop at half pitch, volume 0.55 (`PLOP_PITCH`, `PLOP_VOLUME`).
- **Shape:** the particle faces the camera and is centred on the surface, so the lava hides its lower half from the side (a half-dome), and from above it reads as a round blister. **(builder):** a dome turned only around the vertical axis looked squashed from above.
- **Code:** display only. `mixin/LavaFluidBubbleMixin` at the tail of `LavaFluid.animateTick` (client display tick) spawns `lava_bubble` (`client/LavaBubbleParticle`, 7 frames). Nothing runs on the server.

### Lava geysers

The vent model, after vanilla's sulfur geysers (owner):

- **Every magma block under lava is a vent** (up to `MAGMA_DEPTH` + 1 = 5 lava blocks deep, air above). Each keeps its own steady rhythm, the way every vanilla potent sulfur block keeps its own timer (`PotentSulfurBlockEntity`, positional random from the world seed).
  - Owner: every magma block counts. (A grid with one candidate column per cell left magma outside the chosen column never erupting, so the owner rejected it.)
  - No spacing between vents (owner): neighbouring vents can erupt together; only one eruption per spot at a time.
- **Rhythm:** quiet for 80 s + 0-100 s (fixed per vent from the world seed and its position) + 5 s per extra lava block above it, then erupts for 3 s (`VENT_QUIET_BASE`, `VENT_QUIET_SPREAD`, `VENT_QUIET_PER_DEPTH`, `GEYSER_DURATION_TICKS` 60). Owner asked for these slower, shorter eruptions ("two bumps down").
- **Nothing is stored:** the phase comes from the seed, the position and the game time.
- **Checks:** every 40 ticks, each player's loaded chunks within 24 blocks, from 21 blocks below the player to 8 above (16 + `MAGMA_DEPTH` + 1 down), skipping chunk sections that hold no magma (vanilla `LevelChunkSection.maybeHas`). So vents only erupt near players.
- **Effects:** a column of black smoke (`lava_geyser_plume`, `client/LavaGeyserPlumeParticle`: vanilla's sulfur geyser plume motion, our soot sprites, plus large smoke), lava sparks and a low rumble.
- **Code:**
  - `lava/LavaGeyser`: an invisible, never-saved marker entity at the surface; the client draws its effects (`LavaGeyserEffects`).
  - `lava/LavaGeysers`: the entity type and the per-player check on `ServerTickEvents.END_LEVEL_TICK`.

### Lift and boost

- **Lift:** over an erupting lava geyser, players are pushed up the way vanilla's sulfur geyser pushes: a column 14 high and half-width 0.8, +0.2 a tick while rising slower than 0.9 (`GEYSER_HEIGHT`, `GEYSER_RADIUS`, `LIFT_PUSH`, `LIFT_MAX_RISE`).
- **Boost:** over an erupting lava **or sulfur** geyser (sulfur within 16 blocks below), horizontal speed grows 6 % a tick, up to 1.4 blocks a tick (`BOOST_FACTOR`, `BOOST_MAX`, `SULFUR_SEARCH_DEPTH`).
  - Circle a geyser to climb and gain speed.
  - Works on foot, falling, with an elytra or the Glider; nothing needs the Glider.
  - Not for spectators or creative fliers (like vanilla).
- **Code:** `lava/GeyserLift` runs from a `Player.tick` mixin (`PlayerGeyserMixin`) on both sides, because a player's own movement is decided on their client (vanilla's geyser launch works the same way). The sulfur boost reads the erupting `PotentSulfurBlock.STATE` under the player instead of hooking vanilla's lambda ticker.

### Tests

- **Core:**
  - `magmaUnderLavaIsABubblingSpot`
  - `lavaGeyserLiftsAndBoosts`: nothing without an eruption; lift and boost with one; no second geyser on the same spot.
  - `sulfurGeyserBoosts`: boost, no extra lift.
- **Milestone** (`VentRhythmGameTest`): `everyVentKeepsItsOwnSteadyRhythm` (steady per-vent rhythms, slower under deeper lava); `aLoneMagmaBlockErupts` (a lone magma block under a pool erupts through the real check).
- **Client** (`BubbasWorldTweaksClientGameTest`): the shots under "Art redo" below. The bubble scene fills a whole pool with magma, so it's denser than a natural lava sea.

### Art redo and slower bubbles (2026-11-22, agent 3, owner feedback)

The art, after owner feedback that the first bubbles looked far off from lava's texture and had outlines they didn't need. Made by `tools-local/make_lava_bubble_textures.py` (both rows in `docs/art-todo.md`; texcheck OK). The mod icon isn't made yet (B14: person-made; on `docs/art-todo.md`).

- **Bubbles** (`lava_bubble`, 7 frames, 16x and 32x): a swelling of the lava surface.
  - Every pixel comes from vanilla lava's own colour ramp: `lava_still.png` for 16x and `lava_flow.png` for 32x, picked by how often each colour appears.
  - Brightest on top, with a small soft highlight at lava's brightest yellow, slightly darker toward the base.
  - The lava texture's own grain is mixed in. No outline, no dark crust.
  - Burst frames are droplets in lava's bright yellows.
  - A crisp pixel-art half-dome, lit full bright.
  - 32x: the same method, on the 32px lava ramp and grain (owner picked this over a less grainy, brighter-topped variant).
- **Smoke** (`lava_geyser_plume_01..08`): vanilla's plume sprites with their three shades (193/210/224) recoloured to soot (36/52/70), drawn untinted and lit by the world like vanilla's. 32x adds an in-between shade at edges. Next to a vanilla geyser it reads as the same kind of puffy, shaded plume, in soot. (Multiplying vanilla's sprites nearly to black flattened them into featureless shapes.)
- **Art client shots** (`runClientGameTest -PmilestoneTests`, each at 16x and 32x, all looked at):
  - `lava-bubble-close`, `lava-bubble-side` (half-domes at surface level), `lava-bubbles-patch` (medium distance);
  - `lava-geyser-vs-sulfur`: our geyser beside vanilla's geyser particle over a water pit. A `potent_sulfur[state=continuous]` block alone didn't erupt in the test, so the shot spawns vanilla's `GEYSER` particle there.
- The bubbles blend in so well that from a medium distance they're subtle. That's by design, per the owner's feedback; easy to brighten if the owner wants them more visible.

## Parasitic (owner's design, 2026-11-25; built 2026-11-25)

An enchantment like Mending, but it feeds on its wearer instead of XP: now and then it hurts you and uses that health to mend its item. Higher levels take a little more health and give proportionally more durability for it (owner). World Tweaks is the catch-all home (owner).

- **Found (owner):** at the enchanting table, in villager trades and on random loot, like ordinary enchantments (in `#minecraft:non_treasure`): it's weaker than Mending and comes with a drawback, so it isn't treasure. Weight 2, as rare at the table as Fortune and Looting *(default)*; levels cost 10 / 19 / 28 to 60 / 69 / 78 *(default)*; anvil cost 4 (Mending's).
- **Levels:** I-III *(default; owner's example went to II)*. Each bite takes a random share (25-100 %, `PARASITIC_MIN_SHARE`) of the level's caps, health and durability alike, so the ratio is fixed per level:

| Level | Health, at most | Durability, at most | Durability per health |
|---|---|---|---|
| I | 1 (half a heart) | 20 | 20 |
| II | 1.5 | 35 | ~23 |
| III | 2 | 55 | 27.5 |

  Nerfed by the owner (2026-11-25: "nerf parasitic"; the durability caps cut by about a third, health caps kept *(default amount)*). Before: 30 / 55 / 85, the owner's example numbers for I and II, III continuing the ladder. The caps are data: the enchantment's `bubbas_world_tweaks:parasitic` effect component (`max_health`, `max_repair`, level-based values) in `data/bubbas_world_tweaks/enchantment/parasitic.json`.
- **Exclusive with Mending (owner):** `exclusive_set: minecraft:mending` (vanilla checks both ways).
- **Can kill you (owner):** no health floor. Damage type `bubbas_world_tweaks:parasitic` (in the same tags as vanilla starvation: bypasses armour, effects and wolf armour, no knockback); death message "was eaten alive by their own gear".
- **When:** checked once a second per survival or adventure player (`Parasitic`, a level tick). After a bite, a cooldown of 30-90 s (`PARASITIC_COOLDOWN_*`), then a 5 % chance each second (`PARASITIC_BITE_CHANCE`, about 20 s more on average) *(defaults; owner: random-ish frequency with a cooldown)*. Only a **damaged** Parasitic item bites, worn or held in any slot (`slots: any`, as Mending); with several, one at random. A bite that would over-mend takes only the health the repair needs. If the health doesn't come off (the player was just hit and is briefly invulnerable), nothing is mended and it tries again next second. Creative and spectator players are never bitten.
- **How:** like vanilla's Mending, the enchantment carries an effect component (a custom one, `Parasitic.EFFECT`) and the code walks the player's equipment with `EnchantmentHelper.runIterationOnEquipment`, so slot rules and levels come from the enchantment data.
## Deep-sea fortresses (owner's idea, 2026-11-25; built 2026-11-26)

Flooded fortresses on the floor of deep oceans: a Nether fortress's layout, built mostly of stone bricks with prismarine worked in, guarded by drowned and a guardian spawner (no natural guardian spawns: owner, 2026-11-26, "guardians are really annoying"), with barrels instead of chests (owner). *(default)* marks the agent's picks for what the owner left open.

- **Layout (owner):** vanilla's Nether fortress generator itself (`NetherFortressPieces`, code-built pieces, not templates), run with a block swap while our structure's pieces place (no copied vanilla code). Full vanilla fortress size and piece mix *(default)*.
- **Blocks:** nether bricks → stone bricks, with mossy and cracked stone bricks mixed in by position (stable per block). **Prismarine is placed intentionally, not at random (owner):** as trim on chosen features of each piece (e.g. floor borders, arch and doorway frames, pillar caps, window sills, the spawner room) *(default which features)*. **Lights (owner):** sea lanterns (and the like) set in on purpose, e.g. in ceilings and pillar tops at regular spacing *(default placement)*; nether brick stairs → stone brick stairs; nether brick fences → **windows where they sit in a wall** (owner, 2026-11-26: "not walls in the windows, windows in the windows"): cyan stained glass panes, now and then missing (water), and prismarine walls, waterlogged, where they are railings (owner, 2026-11-26); **sand piled round the support pillars' feet** on the sea floor (owner, 2026-11-26); **wear and tear (owner, 2026-11-26):** a couple of diagonal erosion tears carved through each fortress after it is built; **coral clumps** on the fortress in deep lukewarm ocean only (owner, 2026-11-26: "warmer ones only", matching vanilla's coral climate); sea lanterns about half as many as first built (owner, 2026-11-26); the lava well → a magma block (a bubble column) *(default)*; soul sand and nether wart (the stair-room garden) → sand with sea pickles *(default)*. No new blocks (B15).
- **Flooded (owner):** every block the generator would set to air inside the fortress is water; anything that can be waterlogged is.
- **Barrels (owner):** chests become barrels (facing out of their wall) with our own loot table `bubbas_world_tweaks:chests/deepsea_fortress`: **ocean loot, not the Nether-flavoured fortress table (owner):** drawn from vanilla's shipwreck (treasure, supply, map), buried treasure and ocean-monument rewards (gold blocks, prismarine, sponges), plus nautilus shells and a rare Heart of the Sea *(default contents and weights; builder proposes numbers)*.
- **Spawner (owner):** the blaze spawner becomes a **guardian spawner** ("there's not really a lot of available hostile mobs in the sea").
- **Spawns (owner):** inside the fortress (its pieces' boxes, like vanilla's fortress spawn override) monsters are **drowned** only; guardians come only from the spawner (owner, 2026-11-26). The spawner keeps vanilla's spawner defaults, the same as a Nether fortress blaze spawner.
- **Where (owner):** deep ocean biomes only (deep ocean, deep lukewarm, deep cold, deep frozen), rare: about as rare as ocean monuments *(default: a structure set spaced like monuments)*. Seated on the sea floor, its base fortified into the floor (the generator's pillar fill reaches down to solid ground), and kept below sea level.
- **Tectonic (owner, 2026-11-25: "compat with Tectonic, which can offer deeper seas"):** placement reads the real ocean-floor height from the chunk generator (no assumed vanilla depths), so on Tectonic's deeper floors the fortress sits deeper and its pillars reach the floor; it stays below sea level. Tectonic keeps vanilla's biomes, so the deep-ocean biome tag still applies. Verified on a headless server with Tectonic (locate and look at real placements), not only in flat game-test worlds.
- **Round 2 (owner picked, 2026-11-25; build after the first version merges):**
  - **Conduit shrine:** in the central courtyard (the fortress's big crossing) a prismarine conduit frame with an empty heart. A player who places a conduit there activates it (vanilla conduit: Conduit Power round it, and it attacks hostile mobs in range, so drowned near it take damage). The Heart of the Sea in the loot is the way to make one. Frame size and spot *(default)*: the smallest frame that activates (16 blocks), centred over the crossing.
  - **Bubble lifts:** the tall stair shafts become bubble columns: soul sand at the foot of up-shafts, magma at the top of down-shafts *(default which shafts)*, so the levels connect quickly. Vanilla bubble columns.
  - **Dolphins lead to it:** add the structure to vanilla's `#minecraft:dolphin_located` structure tag, so a dolphin fed fish can guide a player to the nearest one.
  - **Treasure maps point to it:** shipwreck map chests sometimes hold an explorer map to the nearest deep-sea fortress instead of a buried treasure map *(default odds, e.g. 1 in 4 of the maps)*.
- `/locate structure bubbas_world_tweaks:deepsea_fortress` works like any structure. Test world: a station or a natural-world spot *(default)*.
### As built (builder's report, 2026-11-26)

Where this differs from the design above, this wins (e.g. a down lift has its magma at the bottom: vanilla's pull-down column forms above magma).

### Spec facts as built (specs/world-tweaks.md, "Deep-sea fortresses")

- **Structure:** type `bubbas_world_tweaks:deepsea_fortress` (`DeepseaFortressStructure`), structure `bubbas_world_tweaks:deepsea_fortress`, step `surface_structures`, biomes `#bubbas_world_tweaks:has_structure/deepsea_fortress` = `#minecraft:is_deep_ocean`. Structure set `deepsea_fortresses`: random_spread spacing 32, separation 5, triangular (monument values), salt 726315904, exclusion zone 10 chunks from `minecraft:ocean_monuments`.
- **Layout:** `findGenerationPoint` runs vanilla's `NetherFortressPieces.StartPiece` + `addChildren` loop itself (same as `NetherFortressStructure`, no copied piece code) into a builder and returns the stub with the built builder. Floor = `ChunkGenerator.getFirstOccupiedHeight(OCEAN_FLOOR_WG)` at the start crossing's centre (real height, works on Tectonic). It skips the spot if that floor is shallower than 22 below sea level (`MIN_DEPTH`; centre only, no edge samples: owner, 2026-11-26). Pieces are moved so the start crossing's base is 1 above the floor; if the top would come within 6 of sea level (`TOP_GAP`, owner, 2026-11-26: deeper than the old 2) the whole fortress moves down **as far as it needs** into the floor (no sink limit: owner, 2026-11-26, so tall many-layered layouts aren't skipped). Vanilla's layout rises 13-37 blocks above the start crossing (mostly 15-25) and drops 0-21 below it; with 22+ of water and a 6 gap, up to about 15 rise above the floor, so tall layouts bury their lower layers: buried pieces are flooded tunnels and rooms in the rock (each piece fills its own box with walls and water; no terrain carving, since vanilla's beard adaptation would heap ground under the bridges and hide the pillars). The conduit shrine can end up below the floor in a tall one. On Tectonic's deeper floors they mostly sit on the floor. Milestone test `tallFortressesSinkToFit`. Vanilla's pillar fill (`fillColumnDown`) runs down through water to solid ground.
- **The swap:** a mixin on `StructureStart.placeInChunk` (`@WrapMethod`) turns on a thread-local flag when the start's structure is ours (also covers `/place structure`, chunk reloads, any chunk order). Mixins on `StructurePiece` wrap the `setBlock` in `placeBlock` and `fillColumnDown`, and cancel `createChest` into a barrel; a mixin on `NetherFortressPieces.MonsterThrone` swaps the spawner's entity. All do nothing unless the flag is on, so real Nether fortresses (and every other structure) are untouched (milestone test `netherFortressPiecesUntouched`).
- **Block mapping:** air → water (any vanilla "clear to air" inside the fortress is water; nothing else is air); nether bricks → stone bricks, mossy 20 %, cracked 10 % by a position hash (stable per block); nether brick stairs → stone brick stairs (25 % mossy), properties copied, waterlogged; nether brick fence → prismarine wall, waterlogged (shape fixed by vanilla's post-processing, which the fence already asks for); lava (the entrance well) → magma block (a drag-down bubble column over the well); soul sand → sand; nether wart → sea pickles (1 to 4 by position); anything waterloggable is waterlogged. Barrels face out of their wall (vanilla's chest reorient) with `bubbas_world_tweaks:chests/deepsea_fortress`.
- **Intentional trim (owner: prismarine on purpose, not random).** Decided per vanilla piece class and the piece-local coordinates the generator is drawing (`FortressTrim`), so it lands on the same feature of every copy of a piece whatever its rotation:
  - every pillar/foundation: a prismarine brick band at the top of the pillar fill (local y -1, under arches and floors; was dark prismarine, which read as a gap from outside);
  - bridges (crossing, straight, end): parapet in prismarine bricks with a sea lantern every 6 blocks;
  - small corridors (straight, turns, crossing): dark prismarine runner down the floor centre, one sea lantern in the ceiling per piece;
  - T balcony: runner, ceiling lantern, prismarine brick balcony sill;
  - corridor stairs: two ceiling lanterns over the flight;
  - entrance hall and garden hall: prismarine brick floor border, prismarine door jambs with dark prismarine lintels, four sea lanterns in the ceiling, prismarine merlons on the roof; the entrance's well has a prismarine rim;
  - spawner room: whole floor dark prismarine, prismarine rim, sea lanterns in the two back corners;
  - room crossing: prismarine floor border, sea lantern set in the floor centre and on the four corner pillar tops, dark prismarine door lintels; stairs room: floor border, a ceiling lantern.
- **Round 2:**
  - Conduit shrine (`ConduitShrine`, from `Structure.afterPlace`): over the start crossing's centre, heart 7 above the crossing's base (3 above the deck); 16-block ring in the heart's horizontal plane (5x5 border: sea lanterns at the 4 corners, dark prismarine and prismarine bricks alternating), the 3x3x3 round the heart set to water, and a two-high waterlogged prismarine wall pedestal under the heart so a player can place the conduit (a waterlogged block still counts as water for the conduit's check). 16 blocks is vanilla's minimum (`ConduitBlockEntity.updateShape`); range 32 blocks. Milestone test `conduitShrineActivates` places a conduit and waits for `isActive()`.
  - Bubble lifts: in every stairs room (the only tall vertical room; the corridor stairs are a slope), two columns from the ground floor through holes in the upper landing: up at local (2, z 2) over soul sand, down at (4, z 2) over magma, each capped by a sea lantern with two water blocks of headroom above the landing (owner, 2026-11-26; local y 10, the room's top row; columns run y 2-9) (so the up lift stops at the landing instead of carrying you to the surface, and the down lift doesn't make a whirlpool from the sea surface). The swap schedules a water tick over each soul sand/magma so the column forms both in worldgen and in a live world. Milestone test `stairsRoomLiftsForm`.
  - Dolphins: `data/minecraft/tags/worldgen/structure/dolphin_located.json` adds the structure (replace false).
  - Shipwreck maps: Fabric `LootTableEvents.MODIFY_DROPS` on `minecraft:chests/shipwreck_map`: with chance 0.25 (`DeepseaFortresses.SHIPWRECK_MAP_SHARE`) the buried-treasure map is replaced by one roll of `bubbas_world_tweaks:items/deepsea_fortress_map` (item `minecraft:ocean_monument_map`, item name "Deep-Sea Fortress Map", exploration_map to `#bubbas_world_tweaks:on_deepsea_fortress_maps`, monument marker, zoom 2, search radius 100, skip_existing_chunks false; discarded if none is found, and then the treasure map stays).
- **Spawns:** spawn_overrides monster, bounding_box `piece`: drowned weight 10 (1-3) only; axolotls empty. The guardian spawner is vanilla's `BaseSpawner` with its defaults (delay 200-800 ticks, 4 per try, at most 6 nearby, player within 16), exactly as vanilla's blaze spawner; only the entity is swapped.
- **Windows and glazed tiles:** `FortressTrim.isWindow` picks which vanilla fences are windows: every fence in small corridors, corridor stairs, room crossings and stairs rooms; y 10-11 in the entrance and garden halls (the wall windows; their y 13 parapet and gallery rails stay walls); in the T balcony, its wall openings (z 0 or y 4+), not the balcony rail; never on bridges or in the spawner room. A window is water 10 % by position hash (`FortressBlocks.BROKEN_WINDOW`), else a waterlogged cyan stained glass pane with the fence's connections (vanilla's post-processing fixes its shape, as for the fence). No glazed terracotta (tried, removed: owner, 2026-11-26).
- **Sand piles:** the `fillColumnDown` wrap notes each pillar block whose block below is solid (a foot); after the chunk's pieces are placed, `Structure.afterPlace` runs `SandPiles`: round each foot, out to 2 blocks, sand on the floor (the lowest water block on solid ground within 2 up or down) at 85 % next to the pillar and 35 % one further, plus a second layer at 30 % on the four sides next to it. Only water is replaced, never inside a piece's box, only inside the chunk being placed (so a pile can be cut at a chunk edge). Done after the pillars so sand never stops a pillar short. Checked in `wholeFortressIsASeaFortress`.
- **Erosion tears:** `addTears` (after `layOut` in `findGenerationPoint`) adds 2-3 `TearPiece`s (registered piece type `bubbas_world_tweaks:deepsea_tear`, saved with the start) at the end of the piece list, so in each chunk they run after the fortress pieces. Each is a straight segment 28-48 long, sloped 25-50 degrees from level, centred on a piece that stands at least 3 above the floor (12 tries, else any piece), radius 2-3, tapered toward the ends with a ragged edge (up to 1.2 more by position hash). Along it every block `FortressBlocks.erodes` (stone bricks and their stairs, prismarine, dark prismarine, prismarine walls, sea lanterns, cyan panes, sea pickles, magma, soul sand) becomes water; spawners, barrels and the natural seabed are untouched, and walls, panes and stairs beside a cut are marked for a shape fix-up. Test `tearErodesStonework`.
- **Coral:** in `afterPlace`, 6 random columns per chunk over a fortress piece, each 60 % to get vanilla's `minecraft:warm_ocean_vegetation` feature (the random coral tree, claw or block clump of warm oceans) placed on the highest sturdy fortress top in that column, if the biome there is deep lukewarm ocean. Placed after the shrine and sand, so coral can grow on eroded spots.
- **Lights (halved, owner 2026-11-26):** bridge parapet lanterns every 12 (was 6); small corridors and T balconies keep their ceiling lantern on about every other piece (`FortressTrim.lit`, by the piece box's position hash); corridor stairs 1 (was 2); halls 2 diagonal ceiling lanterns (was 4); spawner room 1 in the middle of the back wall (was the 2 back corners); room crossing pillar tops 2 diagonal corners (was 4). Kept: the room crossing's floor centre, the stairs room landing lantern, lift caps and the shrine.
- **Lang:** `structure.bubbas_world_tweaks.deepsea_fortress` "Deep-Sea Fortress", `filled_map.bubbas_world_tweaks.deepsea_fortress` "Deep-Sea Fortress Map".
- No new blocks (B15). No new textures (all vanilla blocks), so nothing for `docs/art-todo.md` or the 32x pack.

#### Barrel loot table `bubbas_world_tweaks:chests/deepsea_fortress` (builder's numbers)

| Pool | Rolls | Entries (weight, count) |
|---|---|---|
| Treasure | 3-6 | iron ingot 30 (1-5), gold ingot 20 (1-5), emerald 20 (1-5), prismarine shard 20 (2-8), prismarine crystals 15 (2-6), experience bottle 6 (1-3), diamond 5 (1-2), wet sponge 4 (1-2), gold block 3, TNT 3 (1-2) |
| Supplies | 2-4 | iron nugget 30 (1-10), gold nugget 20 (1-10), lapis 15 (1-10), cooked cod 10 (2-4), cooked salmon 10 (2-4), paper 8 (1-6), feather 5 (1-4) |
| Shells | 1 | empty 3, nautilus shell 2 (1-2): 40 % |
| Map | 1 | empty 3, buried treasure map 1: 25 % |
| Trim | 1 | empty 5, coast armor trim 1: about 17 % |
| Nautilus armor | 1 | empty 120, copper 20, iron 10, golden 6, diamond 3: about 21 % |
| Heart | 1 | empty 24, Heart of the Sea 1: 4 % |

Sources: shipwreck treasure/supply/map pools, buried treasure, ocean monument rewards (gold blocks, prismarine, sponges). No Nether items (owner).

### Builder's default choices (owner may change)

- Full vanilla fortress size and piece mix.
- Brick mix 20 % mossy / 10 % cracked; stairs 25 % mossy.
- Fences → cyan stained glass panes (some missing) in walls, waterlogged prismarine walls as railings; sand piles round pillar feet; lava well → magma (drag-down column above the well); soul sand → sand; nether wart → sea pickles (glow underwater).
- Trim and lantern placement as listed above.
- Natural spawns drowned only (guardians from the spawner).
- Placement: base on the floor at the crossing centre, at least 22 deep at the centre (no edge samples), top at least 6 below sea level, sinking into the floor as far as that needs; exclusion 10 chunks from monuments.
- Shrine: smallest frame (16), over the crossing, pedestal so the conduit can be placed without a helper block.
- Lifts: both directions in every stairs room, capped by sea lanterns (no lift to the sea surface). Magma is at the **bottom** of the down lift, since a vanilla drag-down column forms above magma (the spec's "magma at the top" can't work).
- Fortress map: 1 in 4 shipwreck treasure maps, monument marker, ocean explorer map item renamed.

### Milestone test objectives (for the spec's list)

- Core `deepseaSwapBuildsASeaRoom`: a spawner room and a chest corridor placed with the swap: no Nether blocks, no air in the room, stone-brick walls, dark prismarine floor, sea lantern, waterlogged prismarine walls, guardian spawner, deep-sea barrel, corridor runner and lantern, flooded corridor.
- `DeepseaFortressGameTest`: `netherFortressPiecesUntouched` (same pieces without the scope stay Nether, blaze spawner, nether-bridge chest), `barrelLootLoads`, `wholeFortressIsASeaFortress` (a full layout placed chunk by chunk over a sea built block by block: stone floor 10 below the measured floor, water up to every piece box grown by 1; asserts no Nether blocks or chests, guardian spawner, top 2+ below sea level, crossing on the measured floor, the crossing's four arm-end pillars reach the stone, and no air anywhere in, beside or under any piece down to the stone), `stairsRoomLiftsForm`, `conduitShrineActivates`, `dolphinsAndMaps` (tag membership and the map table loads).
- Objective, no test yet: a shipwreck map chest gives a fortress map about 1 in 4 times when a fortress is within range (checked by hand on a headless server, see below); drowned and guardians spawn inside the pieces' boxes.
- Client part `deepsea` (`DeepseaFortressClientGameTest`): a normal world with seed 20261122, the naturally generated fortress nearest the origin (crossing at 338..356, 36..45, 162..180): outside, under the crossing, a corridor, a stairs room lift, the shrine with a conduit placed. Camera spots are moved up to open water first (a camera inside a block shows an x-ray view that looks like air). The world tweaks lava test is now part `lava`.

### Headless server checks (real terrain, seed 20261122)

Headless Fabric server, normal world, `/locate structure` from (0,0), (6000,0), (0,6000); 15x15 chunks round two fortresses force-generated, saved, and the region files read offline (every column with a fortress block: lowest fortress block, ground under it, any air from the ground to one above the top).

| World | Fortress (chunk corner) | Top y | Ground under fortress columns | Columns on ground / over water | Air |
|---|---|---|---|---|---|
| Vanilla | 336, 160 | 61 | 8..47; crossing arm-end pillars on sand/stone at y 34-35, deck 39-40 | 3844 / 1203 | 0 |
| Vanilla | 6672, 400 | 61 | -23..43; arm-end pillars on gravel/stone at 35-37 | 5655 / 1481 | 0 |
| Tectonic 3.1.0-beta2 + Lithostitched 2.0.6 | -2880, 3616 | 19 | -16..12; arm ends to y 0-1 | 5786 / 704 | 0 |
| Tectonic | 7552, 1024 | 33 | -7..27; arm ends on gravel/stone at 12-15 | 4765 / 550 | 0 |

"Over water" columns are bridge spans and open arches between pillars (vanilla's fortress has pillars only at piece ends and under castle floors); every pillar column reaches the ground. On Tectonic the fortresses sit 30-45 blocks below sea level.

Shipwreck map chests (24 `/loot insert` of `minecraft:chests/shipwreck_map`, vanilla world): 21 buried treasure maps, 3 Deep-Sea Fortress Maps; `/loot spawn ... bubbas_world_tweaks:items/deepsea_fortress_map` next to a fortress gives a Deep-Sea Fortress Map. On the Tectonic world the shipwreck map rolls gave no treasure maps at all near that spot (vanilla discards the buried-treasure map when none is in range), so no swap happened there.

### The owner's "air under the sections" (cause)

Not the mod: the first client screenshots were taken in the client test's flat world, where I faked a sea floor out of sand over empty space. The sand fell (and lagged the PC), leaving open air under the fortress, and the water I'd filled sat over it, so the sections looked like they hung over nothing. Real worldgen (table above, with and without Tectonic) has no air in or under the fortress and every pillar reaches the floor. Fixes: the client test now uses a seeded normal world and shoots a naturally generated fortress; the server game test builds its sea block by block (stone floor, water) and checks for air and pillars; the dark prismarine pillar band is now prismarine bricks so it no longer reads as a gap.

### Open items

- Bridge spans have water under them between pillars, as in vanilla's fortress; if the owner wants solid foundations or extra pillars under bridges, that's a design change.
- Many vanilla-terrain spots sink the fortress 1-3 blocks into the floor (lower rooms dig in); spots needing more are skipped, so vanilla oceans get somewhat fewer fortresses than monuments; Tectonic gets the full rate.
- No automated test yet that a shipwreck chest yields a fortress map about 1 in 4 times (checked by hand above), or for drowned/guardian spawns in the boxes.

## Golems (owner, 2026-11-27)

Golems in World Tweaks are play or work (tool-like, like the copper golem). **Rule (owner):** a golem must not supplant or fill gaps in another mod's utility, above all Totems & Artifacts, Reworked Beacons and Infused Gems. So no buffs, no warding or fighting for the player, no mining, item gathering, farming, herding, gear or terrain repair, light sources or locating. Amethyst is a gem and beacon material, so an amethyst golem is never a source of shards.

Other golem ideas pitched to the owner and not picked (2026-11-27/28): magma golem riding lava geysers, grave-tender iron golem, storm-chasing copper golems, snowball-fight snow golems, ice sled, target golem, slime golem, a percussion golem for the amethyst band, storyteller, mime, garden statue, coral and patchwork golems, librarian, curator, archaeologist and waxer golems. Owner (2026-11-28): golems can be tool-like, like the copper golem, as long as the job isn't one our other mods already own (mining, farming, item pickup, animals, repair, light).

### Amethyst Golem (built)

A small built golem that records note block tunes and sings them back in amethyst.

**Design (owner):**

- **Built only:** never spawns naturally. A carved pumpkin (or jack o'lantern) on **one amethyst block** (copper golem size), by hand or dispenser. No new blocks (B15).
- **Recording:** right-click it and it listens; every note block played nearby is stored (pitch and timing) until it's right-clicked again. Nothing heard between the clicks wipes the recording.
- **Singing in amethyst:** it plays its recording back in amethyst at the recorded pitches, not with note block instruments.
- **Tuning:** right-click with an amethyst shard (not used up) to step the song up a semitone, wrapping round like a note block.
- **Jukebox as workstation:** the nearest jukebox is its spot, like a villager's job block; one golem per jukebox (a choir is several jukeboxes side by side). It stands on it and sings its song non-stop; if a jukebox nearby plays a disc, it dances (like an allay).
- **Synced starts:** a song only starts on a fixed beat of the day clock, so golems with the same song stay in step.
- **Wind chime:** a golem with no recording chimes at every vibration at or above a numeric floor of vanilla's vibration frequency, pitched by the frequency. The floor is the only filter.
- **Noise:** its sounds are ordinary; nothing special-cased for Reworked Mobs.
- **Drops:** never more amethyst than it was built from (drops nothing).

**As built:**

- Entity `bubbas_world_tweaks:amethyst_golem`, `golem.AmethystGolem extends AbstractGolem implements VibrationSystem`. `MobCategory.MISC`, 0.49 x 0.98, eye height 0.8125, tracking range 10, 12 health, speed 0.2, step height 1 (the copper golem's numbers). Spawn egg after the Copper Golem's in Spawn Eggs.
- Goals: float; hold still while recording or dancing; stand on its jukebox (paths to the block above, re-paths every 20 ticks, then holds MOVE); water-avoiding stroll; look at player; random look.
- Build: `mixin/CarvedPumpkinAmethystGolemMixin` at HEAD of `CarvedPumpkinBlock.trySpawnGolem` and RETURN of `canSpawnGolem` (dispensers); `aisle("^", "#")` on `minecraft:amethyst_block`; spawns through vanilla's `spawnGolemInWorld` (`mixin/CarvedPumpkinBlockInvoker`) at the amethyst block's position.
- **Listening:** one plain `GameEventListener` (`SongListener`, no vibration travel delay), radius = `NOTE_BLOCK_PLAY`'s notification radius (16, the allay's range). Pitch from the note block's `NOTE` state; a non-tunable instrument (mob head) records as note 12. `JUKEBOX_PLAY` / `JUKEBOX_STOP_PLAY` drive dancing like the allay; every 20 ticks it checks the disc jukebox is within 10 blocks and still has a record.
- **Recording** (`golem/GolemSong`): `tick << 5 | note` ints, ticks from the first note, sorted. Cap `GOLEM_RECORD_CAP_TICKS` 6000 (5 min, then it stops itself), `GOLEM_MAX_NOTES` 4096. Saved as `song`, `tuning` (0-24), `jukebox`; a recording in progress isn't saved.
- **Voice:** sound event `bubbas_world_tweaks:entity.amethyst_golem.sing` = vanilla `block/amethyst/resonate1` only (owner: vanilla's four resonate recordings sit at different pitches, so a random pick made notes wander; the amethyst chime, shimmer at 0.2 volume, was nearly inaudible and didn't sound like a note even at full volume). Pitch `NoteBlock.getPitchFromNote(note)`, volume `GOLEM_CHIME_VOLUME` 1.0, NEUTRAL, plus a `NOTE` particle coloured `note / 24`. Tuning: `(note + tuning) mod 25` per note (builder: literal "like a note block"; a melody over the top gets a note two octaves down).
- **Beat clock:** the dimension's day clock (`Level.getDefaultClockTime()`), or game time on ticks where it stood still (`advance_time` false, no clock). `GOLEM_BEAT_TICKS` 20 (owner: the first 1000-tick hour beat left golems silent most of the time). A song starts only when the clock is a multiple of its period = length rounded up to whole beats, so every golem with the same song is on the same bar and a newcomer joins at the next start of the song.
- **Wind chime:** vanilla `VibrationSystem` (like the allay and sculk sensor), radius `GOLEM_CHIME_RADIUS` 8 (builder: sculk sensor range rather than the allay's 16). Only with no song and not recording, frequency >= `GOLEM_CHIME_FLOOR` 2 (footsteps are 1). Vanilla's rules still apply (sneaking, wool, spectators) and the vibration particle shows. Note = `round((frequency - 1) * 24 / 14)` + tuning; holds the singing pose 10 ticks.
- **No feedback loops:** chimes, cues and particles are plain `level.playSound` / particles with no game event, so nothing hears them as a vibration; it only records note blocks.
- **Jukebox claim:** POI `bubbas_world_tweaks:golem_jukebox` on all jukebox states, 1 ticket, via vanilla `PoiTypes.register` (Fabric's `PoiHelper` is deprecated for removal). Every `GOLEM_JUKEBOX_CHECK_TICKS` 100 (staggered) it checks its claim exists within 32 blocks, or claims the nearest free one within `GOLEM_JUKEBOX_RADIUS` 16 (`PoiManager.findClosest` + `take`). Released on death or discard; kept while unloaded. Singing needs the jukebox (builder's choice: a golem off its jukebox is silent and wanders).
- **Cues:** start recording `AMETHYST_BLOCK_RESONATE` pitch 1.2 + note particles; stop with a song: the sing sound at pitch 1.6 + happy-villager sparkles; stop with nothing heard `AMETHYST_CLUSTER_BREAK` pitch 0.6 + smoke.
- Loot table `entities/amethyst_golem.json` empty.
- **Animation sync:** synced flags `dancing`, `singing` (song in progress or within 10 ticks of a wind chime), `waiting` (has a song, on its jukebox, between songs), `recording`. Every chime sends `level.broadcastEntityEvent(golem, 100 + note)` (events 100-124; vanilla uses up to 72): one tiny packet per note per tracking player, nothing per tick. Chords count once and keep the highest pitch.
- **Poses** (`client/golem/AmethystGolemAnimations`): note envelope 1.5-tick attack, 5.5-tick quadratic decay (fast passages keep the mouth fluttering); jaw `0.55 rad x envelope` (+0.12 held while performing); the four crystals ring with a damped flick and the cluster swells up to 14 %; head tips back 0.2 + 0.3 x pitch; body and head sway to alternate sides about every 12 ticks of notes. Waiting: head bowed, hands folded in front. Dance (arms up, rocking) and listen (head cocked, hand to the head) take priority. Sing and wait blend over 5 ticks.
- **Cost (server):** idle vibration ticker, an index pointer into the sorted notes, a block read every 20 ticks while dancing, a POI lookup every 100 ticks. No world scans.
- **Model and art:** in `docs/art-todo.md`; generator `tools-local/make_amethyst_golem_textures.py` (`--preview DIR`, `--dark-eyes` for the earlier dark-eyed face). Lilac amethyst-cluster palette only, white eyes, crystal crown on its head (`crystals` > `crystal_center/left/right/back`, separate parts for the animation), a geode hole in its belly, `jaw` hinged at its back top edge (xRot positive opens). Body 16 px tall, crown to 23 px. Entity faces render at 100 % (top), 74 % (front/back), 50 % (sides), so whites are placed per face (cream up, cool white front/back, lilac-white sides); truly unshaded whites would need an emissive layer.
- **Not vanilla:** the jukebox POI (vanilla has none). Vanilla indexes POIs only on a section's first scan or a block change, so a jukebox placed before the mod was installed counts only after it's broken and replaced (fix if the owner wants: a one-time section rescan).

### Scuttler Golem (built; stations are a placeholder)

A small sculk ant that carries a whole barrel, with everything in it, from a pickup to a drop-off, travelling underground however far.

**Design (owner):**

- **Built:** a carved pumpkin (or jack o'lantern) in front of **two sculk blocks in a line**, all three lying flat on the ground like an ant (head, thorax, abdomen). It spawns on the middle block facing the pumpkin. A pumpkin stacked on sculk builds nothing.
- **Carries the barrel itself:** it picks up the entire barrel (contents kept) and sets it down at the other end.
- **Digs in only through sculk patches (owner):** it can only sink and surface on a **2x2 patch of sculk blocks** within a few blocks of its pickup or drop-off.
- **Travels underground:** it sinks into the ground like spreading sculk and surfaces at the drop-off after a delay based on the distance. In transit it exists only as data, so unloaded chunks between don't matter; if the drop-off's chunk isn't loaded when it's due, it surfaces when that chunk loads.
- **One-way:** pickup to drop-off; it returns empty the same way.
- **Not silent:** its sounds and vibrations are ordinary.
- **Look:** an ant lifting its bodyweight: A's low head and bone-rib "arms" holding the barrel, C's stubby legs, a big ant abdomen (owner's picks across three art rounds).
- **Stations (owner: sculk-specific named setups; still thinking it through).** The placeholder below lives in one swappable class.

**As built:**

- Entity `bubbas_world_tweaks:scuttler_golem`, `golem.scuttler.ScuttlerGolem extends AbstractGolem`. `MobCategory.MISC`, hitbox **0.98 x 1.0**, eye height 0.75, tracking range 10, 20 health (builder: it carries valuables; copper golem is 12), speed 0.25, step height 1. The body (1.125 blocks) and legs (about 1.6 across) overhang the hitbox; under 1 wide so it passes 1-wide gaps and stands on the one-block station spots (a body-sized hitbox is the owner's call). The barrel sits above the hitbox.
- Registration, build pattern, events: `golem.scuttler.ScuttlerGolems`. Build: `mixin/CarvedPumpkinScuttlerGolemMixin` (HEAD of `trySpawnGolem`, RETURN of `canSpawnGolem` for dispensers); flat pattern `aisle("^##")` (pumpkin or jack o'lantern, then two `minecraft:sculk`), found lying on the ground; spawns at the middle block via `spawnGolemInWorld`, turned toward the pumpkin.
- **Stations (placeholder, `golem.scuttler.ScuttlerStations`):** pickup = barrel with sculk below (stored as the barrel position); drop-off = sculk with air above (stored as the sculk position; the barrel goes on top). Ready = `level.hasNeighborSignal(barrel)` or `AbstractContainerMenu.getRedstoneSignalFromContainer(barrel) >= 15` (full = comparator 15, every slot a full stack). Stand spot: the first free spot (no collision, no fluid, sturdy below) beside the station, level, then one lower, then one higher (N, E, S, W), else on top.
- **No retargeting while carrying (owner):** `setRoute` is refused while it carries a barrel (`busy` hint); it finishes the trip. A new route on an empty golem mid-trip sends it back to idle.
- **Route clicks never lock the player out (owner):** only empty-handed, non-sneaking clicks on a barrel or sculk count as station clicks. Any other click (another block, an item in hand, sneaking) ends the setup and passes through untouched; a wrong station (not a pickup or drop-off, no patch, other dimension) uses up that one click, shows the red hint and ends the setup. Route set: sculk charge sparks over both chosen patches.
- **Route clicks:** right-click the golem empty-handed, then the pickup, then the drop-off; action-bar hints, sculk click per step, catalyst bloom at the end; a wrong block shows a red hint and keeps the step; the pickup barrel doesn't open during setup; lapses after `SCUTTLER_LINK_TICKS` 600 (30 s). Per-player in-memory map driven by Fabric `UseBlockCallback`; only clicks on barrels or sculk are consumed (builder: doors still work during setup). Same dimension only.
- **States** (synced `phase`, `phase_start` game time, `carrying`): IDLE, SINKING (`SCUTTLER_SINK_TICKS` 30), SURFACING (`SCUTTLER_SURFACE_TICKS` 30), WAITING, PAUSED. **Pauses (owner):** it stands still `SCUTTLER_PAUSE_TICKS` 25 between phases: after lifting the barrel and after setting it down (then sinks), and after surfacing with a barrel (then sets it down); `pause_then` is saved. The client animates sinking from the synced start tick, no per-tick packets.
- **Patches:** `ScuttlerStations.patchNear`: vanilla `level.findBlocksInBoxByManhattanDistance(station, SCUTTLER_PATCH_RADIUS 4, SCUTTLER_PATCH_HEIGHT 2)` over sculk, nearest first, first block that is the north-west corner of four level sculk blocks with nothing solid or liquid above, excluding the pickup's sculk and the drop-off. Searched only at decision points (a few hundred block reads), never per tick. Route setup refuses a pickup or drop-off without a patch (red hint `no_pickup_patch` / `no_dropoff_patch`).
- **Work:** with a route it stays by its pickup (walks back when idle; no underground homing); checks the pickup every `SCUTTLER_CHECK_TICKS` 10 (staggered): two block reads, one block entity, a comparator calculation. Reach 2.5.
- **Walking (hardened):** to a patch it paths to any of the four blocks above it (`createPath(Set, 0)`) and counts as there once standing on any of them, then steps to the middle (`MoveControl`, up to 20 ticks); to a station it paths to any free spot beside it (`standSpots`) and counts as there once within reach and (with a barrel) clear of the barrel spot. It repaths when its path ends or every 40 ticks; 4 paths that can't get there or 400 ticks give up: a patch it can't reach is skipped for 1200 ticks and the next nearest is tried. It surfaces knowing it is at its destination (no distance guess). On arrival, the patch by the destination is picked again; if none is clear (covered, broken) it stays underground and retries every 20 ticks.
- **Trip:** take the barrel, pause, walk to the patch by the origin station (the pickup when carrying, the drop-off when empty), pause, sink if the destination station has a patch (else wait on the patch), travel, surface in the middle of the destination's patch, pause, walk to the station (within reach of it), pause, set the barrel down (or go idle at the pickup). Phase GOING (synced) for the walks; a walk that takes over 400 ticks gives up and retries from WAITING. A patch gone mid-trip: it waits (retrying every 10 ticks); a destination patch gone while it is sinking: it comes back up where it is and starts over. `next` and the target `patch` are saved.
- **Taking the barrel:** `ItemStack(BARREL).applyComponents(barrel.collectComponents())` (contents, custom name, lock), then `clearContent()` and air (so nothing drops). Carried in entity data `carried`. **Setting down:** `barrel[facing=up]` (barrel items don't remember facing) + `applyComponentsFromItemStack`, the same path as placing a barrel item with contents. Game events `block_destroy` / `block_place` with the golem as source; barrel open/close sounds.
- **Drop-off occupied or broken:** it waits beside it with the barrel, tapping a leg, and sets it down once a valid, clear drop-off is there. **Still blocked after `SCUTTLER_RETURN_TICKS` 400 (20 s; owner: return with the barrel after waiting a bit):** it brings the barrel back (`returning`, saved; origin and destination swap) and sets it on the pickup's sculk; if that spot is taken it waits there, and heads out again if the drop-off frees up. It won't lift a barrel while the drop-off is visibly blocked (drop-off loaded and not clear), so a returned barrel isn't ferried back and forth.
- **Transit** (`golem.scuttler.ScuttlerTransit`): a `SavedData` per dimension (`scuttler_transit.dat`). Each traveller: golem UUID, the golem's full saved data (`Entity.save`: barrel, route, health, name), target patch corner (it surfaces at the patch middle), arrival tick. Saved and discarded in the same tick; removed from transit in the same tick it's added back, so it's in exactly one place at any save. If it can't be added (duplicate UUID) it's kept and retried.
- **Trip time:** `max(SCUTTLER_MIN_TRIP_TICKS 40, ceil(distance * SCUTTLER_TICKS_PER_BLOCK 5))`, straight-line blocks (about walking pace).
- **Per-tick cost:** the transit list is sorted by next check; each level tick looks only at its head. A due traveller whose target isn't entity-ticking is parked, rechecked every `SCUTTLER_UNLOADED_RECHECK_TICKS` 20, and made due at once by Fabric `ServerChunkEvents.CHUNK_LOAD` (per-chunk count map, one hash lookup per chunk load). No world scans.
- **Surfacing:** `EntityType.loadEntityRecursive` (reason LOAD) in the middle of the patch, facing its destination station; sculk charge sound, `entity_place` game event.
- **Sounds:** sculk steps, sculk hit and break when hurt or killed, sculk spread while digging, barrel open/close.
- **Death:** `dropEquipment` (runs with mob loot off) drops the carried barrel item with its contents; loot table `entities/scuttler_golem.json` empty.
- **Client** (`client/golem/scuttler/`): model at `SCALE` 1.0 (the barrel is drawn at 1 / SCALE, so exactly one block, the real `barrel[facing=up]` block model on the `cargo` part via `BlockModelResolver`, like the enderman's carried block). Parts: `root` > `body` (18x3x18 shell with a bone-lipped tray) > `cargo`, `petiole` > `gaster` (14 x 10 x 12 stepped oval abdomen), side and back ribs, `head` (10x5x5) > elbowed `left/right_antenna` > `tip` (crossed zero-thickness planes built with one face each, `addBox(..., EnumSet.of(Direction))`: two coplanar faces z-fight under the no-cull entity pipeline), mandibles; `root` > three pairs of stubby legs (under root so a body bob doesn't lift the feet). Sinking moves the model down by `sunk * 1.6` blocks and shrinks the shadow (0.6). Eyes-style emissive layer `scuttler_golem_glow.png` (eyes, feeler tips, pores). Ribs (owner): with a barrel they stand straight up against it, locked (all rib rotations zero, no flex); empty they splay out to 0.62 rad, with the idle flex and walk jiggle on top. Animations: alternating tripod scuttle (gait 2.6 x walk position), gaster sways a beat behind; dig: legs paddle, nose down, fangs open; waiting: front-left leg taps twice every 50 ticks. Texture 128x128 (32x 256x256), generator `tools-local/make_scuttler_golem_textures.py`, vanilla sculk, sensor and catalyst-bone ramps only.
- Tuning: `WorldTweaksTuning` "Scuttler Golem".

### Stoker Golem (built)

A walking furnace that works the furnaces, smokers and blast furnaces near it from nearby chests, the way the copper golem sorts chests.

**Design (owner):**

- **Built (a tough black block):** a carved pumpkin (or jack o'lantern) on **chiseled polished blackstone** (builder's pick from the owner's list).
- **As simple as possible:** it cooks everything cookable. Fuel is only what can't be cooked (coal, charcoal, blaze rods, lava buckets, planks, sticks...). Logs are cooked into charcoal, never burned. Players keep items out of the loop with hoppers.
- Each item goes to a furnace that can cook it (food to a smoker, ores to a blast furnace, else a furnace); finished output goes to a chest.
- **Look:** variant B, "the tall one with the hat": a furnace body on stubby legs, a brick chimney-stack head with slit eyes and a crown cap (owner's pick of three).

**As built:**

- Entity `bubbas_world_tweaks:stoker_golem`, `golem.stoker.StokerGolem` (`AbstractGolem`, goal-based). Hitbox 0.8 x 1.4, eyes 1.05; speed 0.2, step height 1, 20 health, knockback resistance 0.4, fire immune. Spawn egg after the Amethyst Golem's.
- Registration and build: `golem.stoker.StokerGolems`, `mixin/CarvedPumpkinStokerGolemMixin` (same hook as the Amethyst Golem), `aisle("^", "#")` on `minecraft:chiseled_polished_blackstone`.
- **Work loop** (`golem.stoker.StokerWork`, recipes in `StokerCooking`). With no trip and its cooldown up, it scans block entities in the loaded chunks round it (the copper golem's way: `ChunkPos.rangeClosed` over `getBlockEntities()`) within `STOKER_SEARCH_RADIUS` 32 / `STOKER_SEARCH_HEIGHT` 8, keeps unlocked, unblocked chests (`ChestBlockEntity`: chests, trapped and copper chests; not barrels) and furnaces (`AbstractFurnaceBlockEntity`), nearest first, and picks one trip:
  1. **Empty a furnace** whose output has items and input is empty, or whose output reached `STOKER_OUTPUT_BATCH` 8 (or is full); also takes a non-fuel item from the fuel slot (an empty bucket). Output always goes to a chest (one holding that item first, else any with room).
  2. **Fuel a furnace** that is short: burn ticks needed = input count x cook time - progress, minus the flame left and the fuel in the slot; brings ceil(short / burn time) pieces (max 16) of a fuel that fits.
  3. **Load a furnace** with a cooking input from a chest (max `STOKER_CARRY` 16).
  4. **Deposit (owner: deposit results):** with nothing above to do, it empties any furnace's finished output into a chest, even short of a batch.
  - Already holding something: input goes to a furnace that takes it, fuel to one short of fuel, anything else to a chest.
- **Stays put (owner: hang around more):** its home (vanilla `Mob.setHomeTo`, saved with the entity) is where it was built, then the furnace it last worked, radius `STOKER_HOME_RADIUS` 6. Strolling (`WaterAvoidingRandomStrollGoal`, speed 0.6) stays inside it and `MoveTowardsRestrictionGoal` walks it back; work trips aren't limited. Leashing uses vanilla's own home; after unleashing it takes its spot as home.
- **Input or fuel:** input if any furnace type here has a recipe for it; fuel only if not cookable and it has the `cooking_fuel` component (26.3's fuel; no `FuelValues`). Burn time from the furnace's own `getBurnDuration` (`mixin/AbstractFurnaceStokerAccessor`).
- **Routing:** furnaces whose recipe type cooks the item and whose input is empty or the same item with room: smokers and blast furnaces first, then an empty input, then nearest. A busy smoker sends the next food to a plain furnace.
- **Loop rule:** output goes to a chest and everything cookable there is input, so chains run to the end (cobblestone, stone, smooth stone). An item whose chain comes back to itself (followed `STOKER_CHAIN_DEPTH` 8 steps) is never input. Inputs take turns: after loading one item it prefers a different cookable item next.
- **Cooldowns:** next plan at once after a finished trip; with nothing to do it looks again after `STOKER_IDLE_COOLDOWN` 140 (vanilla's transport cooldown), or `STOKER_BUSY_COOLDOWN` 40 while a nearby furnace burns. An unreachable place is skipped for `STOKER_UNREACHABLE_TICKS` 6000 (vanilla's memory time); a trip gives up after `STOKER_TRIP_TICKS` 600.
- **At a container:** walks to within 1 block (vanilla's transport reach), faces it, works `STOKER_WORK_TICKS` 20, then items move. Chest lids open and close via `Container.startOpen/stopOpen` with the golem as `ContainerUser` (the copper golem's way). Furnace XP stays in the furnace for the next player (as with hoppers).
- **Sounds:** iron golem hurt and death, basalt steps, furnace fire crackle when it feeds a furnace, copper golem item get/drop at chests.
- **Visual state:** synced `lit` (worked a furnace in the last `STOKER_LIT_TICKS` 600) and `action` (none / stoking / rummaging). Glow layer `LivingEntityEmissiveLayer` with `RenderTypes::eyes`, alpha = glow blend; the door bars are real holes over a painted firebox, so the base layer stays cutout. Smoke from the crown's flue (1.4 above the feet) while lit. Held items sit upright between both hands at 0.85 scale (`translateToHand` in `StokerGolemAnimations`). Walk: the copper golem's strength and pace (walk speed x 2.5, capped at 1; a 0.8 s step cycle): legs swing 0.95 rad, arms 1.1, body twists and rolls, head counter-rolls. The furnace door sits 0.1 px off the body face so they don't z-fight. Poses: carry (arms out), stoke (door `belly.xRot` 1.4, lying open, small lean), rummage, idle breath.
- **Model** (`client/golem/stoker/StokerGolemModel`): `root` > `body` (12x10x10 furnace) > `head` (6x7x6 chimney stack) > `chimney` (8x2x8 crown cap), `belly` (door, bottom hinge), arms; `root` > legs. 22 px tall. Texture 64x64 (32x 128x128), generator `tools-local/make_stoker_golem_textures.py`; polished blackstone, gilded blackstone gold, furnace fire colours.
- Drops what it carries, nothing else. Tuning: `WorldTweaksTuning.STOKER_*`.
- **Not vanilla** (also in `specs/vanilla-subsystems.md`): `TransportItemsBetweenContainers` isn't reused as a behavior (its target scan only takes `ChestBlockEntity` and its pickup and drop rules are private and fixed, so it can't fill furnace slots); the Stoker reuses its pieces instead (chunk block-entity scan, `TransportItemTarget.tryCreatePossibleTarget`, `ChestBlock.isChestBlockedAt`, the lock check, its cooldown, memory time, carry size, reach and lid handling). Goals instead of a Brain (one activity; matches the Amethyst Golem). It reads chest and furnace contents from where it stands instead of visiting chests blind, since it must know what's cookable and what each furnace needs before choosing a trip.

## Open (owner)

- Amethyst Golem numbers: recording cap 5 min, beat 1 s, wind chime floor 2.
- Scuttler Golem stations (the placeholder above) and hitbox width.
- How often a magma spot bubbles and erupts, and the boost numbers (all builder's starting values above).
- Whether the bubbles should be brighter (they're subtle from a medium distance).

## Milestone test objectives

- Magma under lava makes bubbles on the surface nearby; they swell for a few seconds, then pop with the plop sound. The core test covers the bubbling spot; no test yet that bubbles appear only over magma.
- A lava geyser erupts now and then with black smoke and lifts a player standing or gliding over it, with a speed boost. A sulfur geyser gives the same boost. Core tests cover lift and boost, and `VentRhythmGameTest` the rhythm; no test yet for eruptions near players at about the tuned rate, or a gliding player circling a geyser to climb.
- Parasitic (`ParasiticGameTest`, core `parasiticBiteTradesHealthForDurability`): a level III bite takes 0.5-2 health and mends about 27.5 a point; it can't sit with Mending; an undamaged item doesn't bite. Objectives, no test yet: the cooldown holds between bites; a bite can kill; creative players are never bitten.
- Amethyst Golem (`AmethystGolemGameTest`; core: `pumpkinOnAmethystBuildsAGolem`, `amethystGolemRecordsAndSings`, `amethystGolemEmptyRecordingWipes`, `amethystGolemSongsStartOnTheBeat`, `amethystGolemWindChimeFloor`; client part `golem`). Objectives, no test yet: a jack o'lantern and a dispenser also build it, budding amethyst doesn't; recording stops itself after 5 minutes; notes beyond 16 blocks aren't heard; a mob-head note block records as pitch 1.0; the shard tune wraps back after 25 steps and isn't used up; two golems claim two jukeboxes, killing one frees its jukebox; it dances while a nearby disc plays and stops after; song, tuning and jukebox survive a reload; with `advance_time` false songs still start; no wind chime with a song, while recording, or through wool; a chord opens the mouth once at the higher pitch; the waiting flag clears when pushed off its jukebox, dancing or recording.
- Scuttler Golem (`ScuttlerGolemGameTest`; milestone `ScuttlerRouteGameTest`, AI on: `walksToFarPatchesBothWays` (patches at the far corner of the search box at both ends, real walking), `bringsTheBarrelBackFromABlockedDropoff`, `noNewRouteWhileCarrying`, `wrongClicksEndTheSetup`, `waitsForAPatch`, `staysUnderUntilThePatchIsClear`; client part `scuttler`). Objectives, no test yet: a powered (not full) pickup is taken, an unpowered not-full one isn't; route clicks through the real `useItemOn` path (wrong block keeps the step, barrel doesn't open, lapsed setup does nothing); killed carrying drops one barrel with contents (also with `doMobLoot` off), killed idle drops nothing; a due traveller with an unloaded target waits and surfaces within a second of the chunk loading; route setup refuses a station without a patch; a golem in transit survives a real world reload.
- Stoker Golem (`StokerGolemGameTest`; core: `pumpkinOnBlackstoneBuildsAStoker`, `stokerSmeltsIronChestToChest`, `stokerLogBecomesCharcoal`, `stokerFoodGoesToSmoker`; client part `stoker`). Objectives, no test yet: ores go to a free blast furnace, a busy smoker sends food to a furnace; inputs take turns; cobblestone ends as smooth stone, a self-looping recipe is never taken; 16 raw iron get 2 coal, a furnace with no input gets none; a lava bucket's empty bucket ends in a chest; a full chest sends output elsewhere, no room anywhere keeps it holding; an unreachable chest is skipped; killed drops only what it carries; glow only while lit, the carried stack between its hands.
