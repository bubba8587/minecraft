<!-- dte:A3 -->
# Test world: beacons and warding

Part of the [test world spec](README.md).

- **Beacon yard** x 20..37, z 64..86 (path x 27..28 from avenue C, z 52..68; info sign at (26, 64)), walled in by a stone brick wall on x 19 and 38 and z 63 and 87, with a gate at the path (x 27..28) and open on the east at z 78..92 toward the light-calm rings, whose west-facing signs must stay readable and clickable. Sky beacons on iron pyramids, beacon on top, all starting empty:

  | Layers | Centre | Beacon | Sign | Chest |
  |---|---|---|---|---|
  | 1 | (23, 70) | (23, -59, 70) | (22, 67) | (24, 67) |
  | 2 | (31, 70) | (31, -58, 70) | (30, 66) | (32, 66) |
  | 3 | (23, 80) | (23, -57, 80) | (22, 75) | (24, 75) |
  | 4 | (33, 81) | (33, -56, 81) | (32, 75) | (34, 75) |

  - Each sign: layers, "up to Power I/III/V/VI", range 20/30/40/50.
  - Each chest: finished gems of Speed, Regeneration, Jump Boost, Night Vision, Strength, Resistance, Fire Resistance, Slow Falling, Haste, perfect (Base Power VI, top row) and Base Power V (second row); plus amethyst shards, quartz, diamonds and nether stars, the standalone payments. Infused Gems switches those payments off, so they show the "no" case.
- **Poison trap zone:** a 1-layer sky beacon at (-40, -59, 88) loaded with a perfect Poison gem (block entity NBT `"bubbas_reworked_beacons:item"`), capped to Base Power I.
  - Its area is x -60..-20, z 68..108, full height, edged exactly by a 2-high lime stained glass wall (open at the entrance, x -37..-34 on z 68), so you see when you step in; its west strip (x -64..-49) is forceloaded for the build. Nothing else is in it: the showcase's Herding pen, which stood inside it at x -46..-36 and was being poisoned, moved east to x -16..-6 (2026-12-10).
  - A NoAI pig, cow and zombie (tag `tw_trap`) in an oak fence pen x -44..-36, z 79..83 show it (the zombie, being undead, ignores Poison).
  - Warning signs at (-36, 67) (end of a path x -36..-35 from avenue C) and (-19, 84) (facing east).
- **Bell lane** x 31..46, z 54 (row 3 east): a floor bell at (31, -60, 54), zombie sleepers lying at x 34, 40, 46 (3, 9 and 15 blocks: all inside the ~19-block wake radius).
  - Signs at z 52: Bell info (30), Reset sleepers (32: kills woken zombies within 24 of (40, 54), places all three back).
  - A level-8 light block keeps it from being pitch black without calming anything.
  - Not at the graveyard edge (the owner's suggestion), because a bell there wakes the graveyard's own exhibits (rows and crypt within 19 blocks, through its non-solid walls). The nearest other sleepers are 26+ blocks away.
- **Light-calm rings** x 41..46: four sitting skeleton sleepers around (43, 80), each with a torch just outside it (block light 13 at the sleeper), and four around (43, 90) with no light nearby (block light under 12). Signs facing west at x 39: Lit Ring (z 80), Dark Ring (z 90), Reset rings (z 84: puts the dark ring back and kills woken skeletons within 16 of (43, 85); the lit ring's sleepers are re-placed by hand).
- **Paired beacons room**, high above the boss arena so its ward box misses the ground: a deepslate brick room x -9..9, y 23..34, z 70..88.
  - Floor beacon (0, 24, 79) on a 4-layer iron pyramid (y 20..23, top layer in the floor). Upside-down beacon `minecraft:beacon[upside_down=true]` at (0, 30, 79) under a 4-layer gold pyramid (y 31..34, part of the roof). Clear air between; both empty.
  - Ward box when a totem is in: 150 blocks out sideways, y 10..44.
  - Inside: a "Totems of Warding" chest (3 totems) at (-5, 24, 73); sleepers at (-6, 24, 85), (-3, 24, 86), (6, 24, 85); a bell at (4, 24, 82); light level 11 at most (below the light-calm 12). Wall signs on the north wall (z 71, y 25): Way down (tp to (15.5, -60, 60.5)), Paired Room info, Spawns on, Spawns off, Count spawns, Clear boxes. A sign at (-1, 24, 76): with 4 layers and a totem, the bell wakes nobody.
  - **Spawn test boxes:** two sealed, pitch-dark deepslate tile boxes, x -5..5, z 74..84. The warded one is at y 11..15 (interior 12..14, inside the ward box); the control at y 47..51 (interior 48..50, above the ward box). Both are 70+ blocks above the ground, so a player on the ground is past the 24-block no-spawn radius and within 128.
    - The world has `spawn_mobs false`; the Spawns on/off signs flip that game rule. On, monsters spawn in every dark place in the world, so turn it off after.
    - Count spawns sends a chat line with the number of mobs in each box (`tellraw`, scores `#in` / `#out` in `tw_hp`).
  - Ground signs at z 62 (south of the mining wall), facing north: Paired Room (tp up to (0.5, 24, 73.5)), Spawns on, Spawns off, Count spawns, Clear boxes.
