<!-- dte:A3 -->
<!-- covers: testworlds/*, tools/build-testworld.py, tools/testworld-grounds.py, tools/nbt.py, mods/testworldshots/* -->
# Test world (spec)

A superflat world with a station for every playable feature, so the owner can try everything in one place (A3 ownerSteersByPlay). A second world, the natural world, shows our things where normal generation puts them.

## Pristine vs playable

- **Pristine:** `testworlds/bubba-test-world/` in the repo. Built only by `tools/build-testworld.py`, never opened in a game, committed to git. Its `BUILD_INFO.txt` holds the build date, the Minecraft version and the mod jar names.
- **Playable:** `tools/install-to-modrinth.ps1` copies the pristine world into the Modrinth profile's `saves/` as "Bubba Test World". The owner plays that copy; nothing in it flows back to the repo.
  - The copy is made when it's missing.
  - If the pristine world is newer than the copy, the script says so and leaves the copy alone.
  - `-ResetWorld` writes over the copy with a fresh one. No old copies are kept (owner); a reset also deletes any "Bubba Test World (old ...)" backups left by earlier versions of the script.
  - The install leaves the profile's game settings alone (owner); the only `options.txt` line it edits is the resource pack list.
- Rebuild the world whenever a feature changes what should be tested, and update the [station list](stations.md) and [layout](layout.md) in the same change.

## World settings

- Superflat (bedrock, dirt, grass), plains.
- Creative, cheats on.
- Time frozen at midnight (woken undead burn in daylight); clear weather, locked.
- Invisible light blocks so stations are lit.
- No random mob spawning; stations spawn what they need.
- Player spawn at the hub, facing the station signs.

## Parts

- [How it's built](how-its-built.md): `tools/build-testworld.py`, the headless server, the builder datapack, verify, world rules, command techniques.
- [Stations](stations.md): what each station is for.
- [Layout](layout.md): coordinates of the hub and every station, the Showcase, paths.
- [Gem Testing Grounds](gem-grounds.md): click signs, kit signs, command blocks, the wardrobe and every gem station, the boss arena.
- [Beacons and warding](beacons-and-warding.md): the beacon yard, the Poison trap, the bell lane, light-calm rings, the paired beacons room.
- [New Wing](new-wing.md): east wing for Golems (incl. Tether Golem), Rope & Swinging Vines, The Glimmer, Wandering NPCs, Lava Fishing, and Reworked Mining.
- [The natural world](natural-world.md): `tools/build-naturalworld.py` and where its signs land.
- [Screenshots](screenshots.md): the test world tour, its parts and checks.

## Milestone test objectives

The test world tour is the test: [screenshots](screenshots.md) (a milestone client test, `-PmilestoneTests`, parts by station). The build itself fails on any bad command, and verify re-checks the saved world ([how it's built](how-its-built.md)).
