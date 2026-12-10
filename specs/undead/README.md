<!-- dte:C1,B15,B17,B18,B19,D2 -->
<!-- covers: docs/research/undead-*, docs/research/camps-*, mods/bubbas_reworked_mobs/* -->
# Bubba's Reworked Mobs, part 1: undead (spec)

Part 1 of the C1 reworkedMobs direction (mod id `bubbas_reworked_mobs`; later parts have their own specs). Undead lie dormant as sleeper blocks until a player's noise wakes them; woken undead are tougher, slower and shamble. Everything here is fluid: change it when a better or faster way turns up.

Background research:
- `docs/research/undead-prior-art.md`: nothing on any loader does "dormant until disturbed"; the closest mechanic is vanilla 26.3's copper golem statue.
- `docs/research/undead-feasibility.md`: 26.3 classes, code sketches, performance budget.

## Scope and variants

- **Only this mod's undead change:** our own entity types (woken sleepers and the rare natural spawns), tagged as undead. Vanilla zombies and skeletons elsewhere (other mods' spawners and structures) stay vanilla, and AI or animation mods that target vanilla classes don't override ours.
- **Built:** skeleton, zombie, husk, stray, drowned and Frostbite sleepers, each sitting, lying and face down (`UndeadVariant`). Frostbites lie frozen in ice in Ice Caves ([variants](variants.md#frostbites)). Drowned sleepers only in shipwrecks; elsewhere drowned are their own segment (`specs/drowned/README.md`). Bogged are not sleepers: they lurk ([variants](variants.md)).
- **Ideas, not designed:** parched, wither skeleton, zombie villager.
- **Not yet:** zombified piglin, skeleton/zombie horses, camel husk, zombie nautilus.
- One sleeper block per variant (or a variant property), each with its own 16x and 32x textures.
- Mob spawner tweaks: not now (owner).

## Parts

- [Dormant undead are real blocks](sleeper-blocks.md): the sleeper block and block entity, rendering, item icons.
- [Hearing and waking](hearing-and-waking.md): the disturbance meter, the noise table, what it adds up to, the woken mob, waking in tight spots.
- [Robbing, mining and placing sleepers](robbing-and-mining.md): taking gear, Silk Touch, sleeper items and forms, face-down sleepers.
- [Undead variants](variants.md): husks buried in sand, strays frozen in ice, Frostbites frozen in Ice Caves, bogged that lurk.
- [Drowned sleepers in shipwrecks](shipwrecks.md).
- [Back to sleep at dawn](dawn.md): survivors of the night lie down again somewhere dim.
- [Fire as a weak ward](fire-ward.md): lit fires keep idle fire-fearing mobs away.
- [Loot on display](loot-displays.md): the display block, taking and digging, grabbing what's lying around, laying a held item.
- [Calming sleepers and the sleeper hook](calming-and-api.md): light, bells, and `api/Sleepers` for other mods.
- [Natural spawning](natural-spawning.md): the monster cap cut to 15 %.
- [Tuning](tuning.md): stats, combat (armor-shredding streaks, Smite, bows), walk animations, the zombie shamble, drifting into groups.
- [Milestone test objectives](tests.md).

## Worldgen

Sleepers are plain block placement.
- **Crypt yards and crypts** are a code-built structure, not jigsaw: `specs/graveyards.md`. Yard graves hold the resting dead; the crypts hold niche sleepers (husks and strays in desert and snowy yards).
- **Shipwrecks** get a drowned crew ([shipwrecks](shipwrecks.md)).

## Libraries

Only Fabric API (+ MixinExtras bundled with Loader). GeckoLib and Polymer were considered and not needed. spark for profiling during development.

## Performance budget

- Sleeper on the server: 0 per tick.
- Hearing: under 0.05 ms per tick with 200 sleepers near a walking player.
- 100 armed sleepers in view: under 1 ms per frame.
- Measure with spark before release.

## Open

- **Playtest numbers:** the noise table, tuning, and husk/stray/bogged numbers are starting values.
- **Resting dead in desert/snowy yards:** husks/strays (built) or skeletons everywhere (owner said "the skeleton kind")?
- **Bogged hiding:** fully underwater in 2-deep water (built), or head showing (1-deep)?
- **Bury-break system** (BACKLOG): shovel-only vs by hand, noise, tools. Today a shovel digs loudly; by hand works, slowly.
- **Back to sleep at dawn:** 16 blocks across and 4 up or down; a place is a solid floor with a light-blocking roof at block light 7 or less, or an open grave. Owner to playtest.
- **Fire ward:** 6 blocks (Manhattan), 3 up or down. Builder's calls to confirm: a mob already hunting someone pushes straight through, and brain-driven hostile mobs (breeze, creaking) aren't covered.

## Milestone test objectives

In [tests.md](tests.md): the core suite and what each milestone class proves; several parts also list their own tests.
