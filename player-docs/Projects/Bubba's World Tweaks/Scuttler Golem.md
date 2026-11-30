---
type: mob
mod: "Bubba's World Tweaks"
---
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

A **Scuttler Golem** is a small sculk ant that carries a whole barrel, with everything in it, from a pickup to a drop-off, travelling underground however far apart they are.

- It holds the barrel on its back with bone ribs that stand straight up against it (and splay outward when it has no barrel), scuttles on six stubby legs and has a big ant abdomen.
- Its eyes, feeler tips and pores glow in the dark.

## Obtaining

- Lay a carved pumpkin or a jack o'lantern and two sculk blocks in a straight line on the ground, like an ant: head, then body, then abdomen. All three blocks are used up and the golem appears on the middle block, facing where the pumpkin was.
- A pumpkin stacked on top of sculk builds nothing.
- It never spawns naturally.
- In Creative, the Scuttler Golem Spawn Egg is in the Spawn Eggs tab.

## Usage

### Stations

- **Pickup:** a barrel standing on a sculk block.
- **Drop-off:** a bare sculk block with air above it.
- **Sculk patch:** each station needs a 2x2 patch of sculk blocks, with nothing solid above it, within 4 blocks. The golem can only dig in and come up through these patches.
- Both must be in the golem's dimension.

### Setting a route

1. Right-click the golem with an empty hand.
2. Right-click the pickup barrel. The barrel doesn't open.
3. Right-click the drop-off sculk.

- A line above the hotbar says what to click next, and each step clicks like sculk; a finished route plays the sculk catalyst bloom.
- Clicking the wrong barrel or sculk, or a station with no sculk patch near it, shows a red hint and ends the setup; right-click the golem to start again.
- Any other click (another block, sneaking, or with an item in hand) ends the setup and works as normal.
- When the route is set, sculk sparks show the patch it will use at each end.
- A golem carrying a barrel can't be given a new route until it has delivered it.
- The setup lapses after 30 seconds.

## Behavior

- With a route, it stays beside its pickup, walking back to it if it wanders off.
- When the pickup barrel is **full** (every slot a full stack, a comparator's 15) or gets a **redstone signal**, it lifts the whole barrel off the sculk and carries it on its back. The barrel's contents, name and lock go with it.
- **Underground travel:**
  - it walks onto the sculk patch by its pickup and digs in, in sculk crumbs and soul wisps, and is gone after about 1.5 seconds;
  - it comes up through the sculk patch by the drop-off after about the time it would take to walk there (at least 2 seconds);
  - the trip doesn't depend on the chunks in between being loaded; if the drop-off's area isn't loaded when it is due, it comes up as soon as the area loads.
- It climbs out, walks to the drop-off and sets the barrel on the sculk with its lid up, then digs back in at the same patch and returns empty through the patch by its pickup.
- It pauses for a moment between each step.
- If a patch it needs is missing or it can't reach it, it tries another patch nearby, or waits until one is there.
- It doesn't pick up a barrel while its drop-off is blocked or either station has no sculk patch, so it never sets off with a barrel it can't deliver.
- If it has lifted the barrel and a patch goes missing before it digs in, it waits about 20 seconds, then puts the barrel back on the pickup.
- If the patch by the drop-off is covered when it is due, it stays underground until the patch is clear.
- If the drop-off is still occupied by the last barrel, or its sculk is gone, it waits beside it tapping a leg and sets the barrel down as soon as the spot is clear.
- If the drop-off is still blocked after about 20 seconds, it brings the barrel back and sets it on the pickup again.
- If it can't set the barrel back on the pickup either (the spot is taken or the pickup's sculk is gone), it waits about 20 seconds more, then sets the barrel down on a free spot beside itself, with everything still inside. It never holds on to a barrel for good.
- If it can't walk to a station it needs, it treats it as blocked: it brings the barrel back, or sets it down beside itself.
- **Hit:** it stops, looks at whoever hit it, and runs off for about 3 seconds, then carries on with its trip. Halfway into the ground or climbing out, it finishes first.
- **On a lead or in a boat:** it stops and holds on to its barrel; let go, it carries on. Pulled on a lead while digging in, it climbs back out.
- If it is away from its pickup with nothing to carry and can't walk back, it goes home underground through the patch by its drop-off.
- Its steps, digging and block changes are ordinary vibrations: sculk sensors and wardens hear them.

## Drops

- Nothing of its own.
- If it dies carrying a barrel, the barrel drops as an item with all its contents inside; placing it gives them back.

## Notes

- The pickup and drop-off rules are an early version and may change.

## See also

- [[Amethyst Golem]]
- [[Stoker Golem]]
