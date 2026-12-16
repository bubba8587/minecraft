# Scuttler Golem

*Part of [[Bubba's World Tweaks]].*

> [!infobox] Scuttler Golem
> | | |
> |---|---|
> | **Type** | Golem (built) |
> | **Mod** | [[Bubba's World Tweaks]] |
> | **Health** | 20 (10 hearts) |
> | **Size** | Just under 1 block wide, 1.5 blocks tall with its barrel |
> | **Built from** | Carved pumpkin or jack o'lantern in front of two sculk blocks |
> | **Spawn egg** | Yes |
> | **Drops** | The barrel it carries, with its contents |

A **Scuttler Golem** is a small sculk ant that carries a whole barrel, with everything in it, from a pickup to a drop-off, traveling underground however far apart they are.

- It holds the barrel on its back with bone ribs that stand straight up against it (and splay outward when it has no barrel), scuttles on six stubby legs and has a big ant abdomen.
- Its eyes, feeler tips and pores glow in the dark.

## Obtaining

- Lay a carved pumpkin or a jack o'lantern and two sculk blocks in a straight line on the ground, like an ant: head, then body, then abdomen. All three blocks are used up and the golem appears on the middle block, facing where the pumpkin was.
- A pumpkin stacked on top of sculk builds nothing.
- It never spawns naturally.
- In Creative, the Scuttler Golem Spawn Egg is in the Spawn Eggs tab.

## Usage

### Stations

Scuttler Golems route barrels automatically using **Chisel** runes (from [[Bubba's Totems & Artifacts]]):

- **Sculk patch address:** lay a **2x2 patch of sculk blocks** flush in the floor with nothing solid or liquid above it, and carve **all 4 runes** onto its top faces. Matching the same 4 runes on two 2x2 sculk patches anywhere in the same dimension links them as a **1-to-1 pair**, regardless of rotation or corner order. If you carve an address already used by a linked pair, after a brief moment the new patch shrieks, puffs smoke, and automatically rewrites its own 4 runes to an unused pattern for you.
- **Ceiling barrel spots:** carve **1 rune** on the **underside** of any full ceiling block **2 to 5 blocks above the floor** (leaving at least 1 air block above the barrel) within **5 blocks** of the 2x2 patch. The floor block directly underneath that ceiling rune is that rune's barrel spot — barrels sit right on the ground.
- One Scuttler Golem manages up to **8 barrel spots** around its 2x2 sculk patch.
- **Assigning a Scuttler:** build or lead a Scuttler Golem beside a carved 2x2 sculk patch and it automatically adopts that patch. No click-linking is needed.

### Rune glow

- **Sculk patch runes** glow bright white on the dark sculk from the moment you carve them until the route is ready (a Scuttler is assigned and a matching partner patch exists). Once ready and idle, they dim — then light up again whenever a Scuttler is actively sinking into or surfacing from that patch, or if the route becomes unstaffed.
- **Ceiling runes** stay dim while idle. When freshly carved within range of a patch, they glow for 2 seconds with enchanting glyphs drifting down to the floor spot below (plus a sculk click) to confirm the spot, and glow again while a Scuttler is actively picking up or delivering there.

## Behavior

- With a home patch, it stays near the 2x2 sculk patch and checks up to 8 rune-marked barrel spots within 5 blocks.
- When a barrel under a ceiling rune is **full** (every slot a full stack, a comparator's 15) or gets a **redstone signal**, and a matching-address partner patch has an **empty** floor spot under the same ceiling rune, the Scuttler walks over, lifts the whole barrel (keeping its contents, name and lock), sinks into its 2x2 patch, and travels underground to the partner patch.
- **Two-way routes:** stations have no fixed pickup or drop-off side. A delivered barrel waits until its contents change or it gets a fresh redstone pulse, so two-way routes never bounce barrels back and forth.
- **Underground travel:**
  - it walks onto its 2x2 sculk patch and digs in, in sculk crumbs and soul wisps, and is gone after about 1.5 seconds;
  - it comes up through the destination 2x2 sculk patch after about the time it would take to walk there (at least 2 seconds);
  - the trip doesn't depend on the chunks in between being loaded; if the destination isn't loaded when it is due, it comes up as soon as that chunk loads.
- It pauses for a moment between every step (lifting, sinking, surfacing, and setting down).
- If the arrival patch is covered when it is due, it stays underground until the patch is clear.
- If the destination floor spot is occupied when it arrives, it waits beside it tapping a leg and sets the barrel down as soon as the spot clears.
- If the drop-off stays blocked after about 20 seconds, it brings the barrel back and puts it on its original spot — or, if that spot is also blocked after another 20 seconds, sets it down on a free spot beside itself so it never holds on to a barrel permanently.
- **Hit:** it stops, looks at whoever hit it, and runs off for about 3 seconds, then carries on with its trip. Halfway into the ground or climbing out, it finishes first.
- **On a lead or in a boat:** it stops and holds on to its barrel; let go near a different carved 2x2 patch while empty and it adopts the new patch. Pulled on a lead while digging in, it climbs back out.
- Its steps, digging and block changes are ordinary vibrations: sculk sensors and wardens hear them.

## Drops

- Nothing of its own.
- If it dies carrying a barrel, the barrel drops as an item with all its contents inside; placing it gives them back.

## See also

- [[Amethyst Golem]]
- [[Stoker Golem]]
