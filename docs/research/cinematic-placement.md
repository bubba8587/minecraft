# Structures that feel placed on purpose: a starting point (unreviewed idea)

Written 2026-12-08 for a future agent. **Not current rules and not a design yet.** Nothing here is built. Check every vanilla class named below against `build/mcsrc/26.3/` before using it, turn what you keep into a spec, then delete this file.

## Rejected first: scoring the terrain for good views

The first draft of this file proposed scoring candidate spots on skyline, reveal and prominence. The owner turned it down (2026-12-08): it can't see trees, can't know where the player comes from, makes structures rarer, and costs worldgen time for a payoff only visible from the right angle. Don't bring it back.

## The new angle

Stop trying to move a structure to where it looks good. Instead:
- make it **react to the spot it lands on**;
- **tie it to things players already go to**;
- make it **announce itself**;
- let **things around it tell a story**.

None of these needs a terrain search, and all of them work wherever the vanilla grid drops a structure.

## 1. The structure fits its spot, not the other way round

Real buildings respond to their site, and a structure that does the same looks chosen even when it wasn't. Read the few heights the structure already reads (camps sample `WORLD_SURFACE_WG` and `OCEAN_FLOOR_WG`) and pick **variant pieces** from them:
- on a slope: stilts, a terrace or steps cut in, rather than a flat pad floating or buried;
- on a high point: add a lookout piece (a raised platform, a taller banner pole);
- beside water: a little dock or a log footbridge;
- in a forest: clear a small ring and leave stumps.

Vanilla does a light version of this already: jigsaw `terrain_matching` pieces and `terrain_adaptation` (`beard_thin`, `bury`). All our structures use `terrain_adaptation: none` today, and trying `beard_thin` is a one-line test per structure.

## 2. Anchor to what vanilla already put there

Players already travel to villages, rivers, ruined portals and trail ruins, and they read biomes at a glance. Use that:
- **Biome lists as the cheapest "drama" filter:** the biome tag in `has_structure/` decides a lot about the backdrop. A boss camp in jagged peaks, badlands or a cherry grove reads very differently from one in plains. Changing a tag is a data edit.
- **Relative to vanilla structures:** placement `exclusion_zone` keeps things *away* from a structure set. The reverse (*near* a village, *on* a river) has no vanilla placement rule, so that would need a check in `findGenerationPoint` (biome is `river`, or a village structure start nearby). Check the cost first.
- **Our own structures near each other:** see 4.

## 3. Let it announce itself

Being found is mostly about something being visible from far away, not about where the thing stands. Cheap tells, all vanilla blocks:
- **Tall banners**: camps already use banners as their key blocks (`specs/monster-camps/banners-and-resets.md`); one on a tall pole is a flag you can spot from a distance.
- **Light at night**: lanterns, soul lanterns, a fire, glowing in the dark from far off.
- **Smoke**: a campfire over a hay bale sends smoke much higher. Careful: **a lit campfire in a camp's area currently disables the camp** (fire ward), so camp smoke would mean "this one is pacified". That might be a feature (a burnt-out camp still smoking) or a conflict, so check.
- **Sound**: a faint noise once you're within range, the way a raid horn tells you where the raid is.

Check what vanilla's particle render distance actually allows before relying on smoke.

## 4. Groups that tell a story

A lone structure is a dot. Two or three related things nearby make a place. Ideas:
- **Battlefields:** a camp with graves of its victims nearby (we already have crypt yards and resting dead), a broken cart on the road toward it.
- **Patrol paths:** a camp's patrols already walk its territory (`specs/monster-camps/patrols.md`). Dropped torches, trampled path blocks or a lost banner along the way lead back to it.
- **Maps already do some of this:** camp maps and relic maps point players places (`specs/monster-camps/placement-and-maps.md`, `specs/totems-artifacts/relics.md`).

B22 oneModSet says assume every mod is installed, so cross-mod groupings (a Wander site near a crypt yard) are allowed.

## Good first targets

1. `beard_thin` on every structure, checked with screenshots on a slope (cheapest, maybe free).
2. Slope and high-ground variant pieces for overworld monster camps.
3. A night light and a taller banner pole on camps, checked from 64 and 128 blocks away.

## How to check it

Screenshots from a distance and on awkward ground (a slope, a forest, a shoreline) on one contact sheet (`look` skill, `tools/probe.py` for the owner's own world). Rarity doesn't change with any of these, so there's no count report to make unless 2 adds a placement check.
