<!-- dte:C1,B17,B18,B19,D2 -->
# Reworked Mobs: creepers (spec)

**Status: built.** A segment of Bubba's Reworked Mobs (C1). A creeper is a nervous watcher, not a hunter: it peeks at players from behind cover and only explodes when startled enough. The owner's design is [design.md](design.md) (the watcher, the startle meter, spawning, blindness, charged creepers, the C1-C5 answers); the other parts say what the code does, and the design applies to every one of them.

## Parts

- [The owner's design](design.md).
- [Senses, startle meter, fuse, cost](senses-and-fuse.md): how the mixin wraps vanilla's goals, the senses and the meter, the hiss and defusing, blindness, charged creepers, the visible meter.
- [Minds](minds.md): the watcher's and the pillar builder's states (`Phases`), the player-action tables, the action tests and the open-ground trace.
- [Watching](watching.md): peek spots, the cover search, peekaboo, creeping closer, running off, sneaking up, open ground.
- [Pillars](pillars.md): on open ground it builds its own 2-high cover.
- [Watcher spawning and leaving by day](spawning-and-leaving.md).
- [Numbers and builder's choices](numbers-and-choices.md).
- [Biome skins](biome-skins.md): camouflage recoloured from vanilla's creeper per biome, and how the art is made.
- [Cave creepers and rough edges](caves.md): vanilla's definitions of underground, cave skins, and the rough-edge fixes (owner, 2026-11-29).
- [Milestone test objectives](tests.md).

## Test world station

The creeper grove (`specs/testworld/layout.md`).

## Open

- Owner to playtest the numbers (all in `CreeperTuning`) and C5's open-ground distances.
- Owner to review the 21 builder's choices ([numbers and choices](numbers-and-choices.md); 17-21: pillars; questions in `BACKLOG.md`).
- Owner to review the 4 biome skin choices ([biome skins](biome-skins.md)).

## Milestone test objectives

In [tests.md](tests.md); the cave creeper tests are in [caves](caves.md#tests).
