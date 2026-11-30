<!-- dte:A3 -->
# Test world: the natural world

Part of the [test world spec](README.md).

A second test world from normal generation, for seeing our things where the game puts them (owner).

- **Run:** `python tools/build-naturalworld.py` (`--no-build`, `--keep`, `--seed N`; default seed 20261122). About 90 s.
- **Pristine copy:** `testworlds/bubba-natural-world/`, **gitignored** (rebuilt from the seed). `tools/install-to-modrinth.ps1` installs it as the save "Bubba Natural World" when missing; `-ResetWorld` writes over it too.
- **Game rules:** vanilla throughout (owner: no odd game rules): time, weather and mob spawning all run, so the world plays like a real one and the Fabricator runs. It starts at morning (`time set 1000`) in clear weather. Creative, cheats on.
- **How it's built:** the same headless server as the flat world, on a normal world. The build server never pauses (`pause-when-empty-seconds=-1`).
  1. It finds a natural example of each thing:
     - crypt yards: the nearest from four spread-out starting points (vanilla `/locate structure`);
     - one camp of each kind (skeleton, zombie, husk, stray, bogged) with `/bubbas_reworked_mobs camp locate <kind>` (vanilla `/locate` gives the nearest camp of any kind);
     - the Nether outpost with `camp locate piglin`, run in the Nether;
     - the pillager outpost and a shipwreck (vanilla `/locate`);
     - a trader post with `trader_post locate`;
     - an Ancient Fabricator with `ancient_fabricator locate`, and a cairn with `cairn locate`;
     - old-growth spruce (or pine) taiga for giant spiders.
  2. It force-loads 24 blocks around each example (Nether chunks in the Nether).
  3. It re-runs `camp locate <kind>` from each camp's own centre and fails the build unless that returns the same camp ("camp sign <kind>: camp at x z confirmed <kind>"). `camp list` stays empty on a headless server, since camps register only when a player is near.
  4. It reads each spot's surface height while its chunks are loaded (a marker summoned `positioned over motion_blocking_no_leaves`), so every sign is a plain `tp @s X Y Z`. A heightmap lookup at click time did nothing, because the spot's chunks aren't loaded from spawn.
  5. It places one persistent giant spider (`spider giant`, 5 blocks east of the taiga example), so one is always there to see.
  6. It lays a polished andesite platform at world spawn with a click sign per example that teleports there.
  7. It saves, then keeps only fully generated chunks in the region files. `/locate` leaves about 10,000 part-generated chunks behind (about 85 % of the size), and they'd finish generating on a visit anyway: this took the world from 51 MB to 7.5 MB (829 chunks) at last measure.
  8. The found spots are written to `SPOTS.txt` in the world.
- **Where signs land:**
  - camps: 3 blocks south of the fire;
  - "Nether outpost (piglins)": into the Nether, 3 blocks south of the fire;
  - "Trader post (wandering trader)": the plaza centre, open ground between the stall and the fire;
  - the Fabricator: its pad height;
  - everything else: the surface.
- **Seed 20261122 spots:** camps skeleton 712 264, zombie 920 56, husk -1240 280, stray 232 2536, bogged -1704 1032; Nether outpost -1032 -213 (y 63); trader post -1672 -184 (y 63).
- **Not covered:** spider nests (a feature in 17 % of cave chunks, not locatable; the flat world's Showcase has one, [layout](layout.md)) and crypt wealth (rolled per yard, so the yards are whatever the seed gives).
