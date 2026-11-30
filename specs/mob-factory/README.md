<!-- dte:C1,B15,B17,B19 -->
# Reworked Mobs: Ancient Fabricators (spec)

**Status: built** (look, mechanics, worldgen, secrets and lower city, office loot). Not built:
- a test world station;
- the looping office jukebox (waits for vanilla's infinite jukebox);
- Fabricators as real structures ([designed](real-structures.md)).

An underground factory beside every ancient city: a living warped growth on the ceiling drips deactivated mobs onto a teleporter pad, which sends them up to the surface, where they wake as reworked mobs. It makes mob farming possible again after the spawn cut. The owner's idea and design calls apply to every part: [design.md](design.md).

## Independence

Lives in Reworked Mobs, built from vanilla blocks (B15). With Bubba's Reworked Beacons installed, its two halves are a real paired beacon; without it, the factory still works ([debuffs](running.md#debuffs-f7-and-the-beacons)).

## Parts

- [The idea and the owner's design calls](design.md) (F1-F10, the look, the office, loot).
- [The look](look.md): `FactoryDesign`, the cavern, the roof growth and dripper, chains, the hidden spawner, sculk grown the ancient-city way, the platform, the pad, the paired beacon halves, the face wall, the Warden's tower.
- [Lighting and the look's builder's choices](lighting.md): light sources, block light measured, screenshots.
- [Worldgen and commands](worldgen.md): one beside every ancient city, the tunnel, placement, first run, saved data.
- [Running](running.md): one cycle, redstone stops it, the hidden spawner, the passive Warden, debuffs, office loot, the mechanics' builder's choices.
- [Secrets and the lower city](secrets.md): the reject pit, the intake chamber, the causeway and terrace, buried chests.
- [Fabricators as real structures](real-structures.md) (designed, not built).
- [Milestone test objectives](tests.md).

## Parked

- A "totem of spawning" or lure for beacons (Totems & Artifacts, held or in a beacon like wards; keeps mod independence): maybe later.

## Open

- **Why challenge a Fabricator?** (owner raised it, options skipped for now; `BACKLOG.md`): it feeds its region's surface spawns of its mob type (recommended); capture it as a farm; a prize only found there (the intake chamber); or office paperwork leading to the next Fabricator.
- Owner to playtest the rate (about one mob per 77 s), the doorway spot (walk a natural one) and the Warden.
- Owner to review the builder's choices (look, mechanics, secrets), in particular whether the causeway should be broken in the middle and whether the reject-pit tell is too hidden.
- **Test world station:** not built. Idea: a zombie Fabricator built with `ancient_fabricator build` under the hub, reached by a ladder shaft with a sign; the tour photographs the overview and the face wall.
- **Flaky tests** (`BACKLOG.md`): `breakingTheHiddenSpawnerStopsItForGood`, `fabricatorSendsItUpAndItWakesReworked` and `wardenWakesWhenItHearsAPlayerAtTheMachine` failed now and then before the per-site test isolation; watch whether it's fixed.
- **Office jukebox loop:** when we move to the release with vanilla's infinite jukebox.

## Milestone test objectives

In [tests.md](tests.md): test isolation, the core test, `MobFactoryGameTest`, the client part `factories`, and objectives not yet tested.
