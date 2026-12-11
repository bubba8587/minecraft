<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Gathering (`gathering/Gathering`, `GatherMotion`, `TotemOfGatheringItem`, `compat/GatheringBeaconPayload`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

## Held

- Every tick, dropped items within **8 blocks** (`GATHER_RADIUS`) fly to the holder at **0.3 blocks/tick** (`GATHER_SPEED`; about 1.5 s from 8 blocks), aimed at the holder's middle like XP orbs, then are picked up by the usual rules. At most 64 items per tick (`GATHER_MAX_ITEMS_PER_TICK`).
- Skipped: items the holder itself threw that are still on their pickup delay (so Q-dropping works), and items that can never be picked up (pickup delay 32767: displays and props). Someone else's fresh throw is pulled.
- Why a steady pull (B17 note): vanilla's own XP-orb pull formula was tried first, but on the ground item friction eats it (items 6 blocks out moved less than a block in 5 s).
- **Where it moves:** the server only marks an item as pulled (the synced attachment `PULLED_BY`, the holder's entity id, set once per item; ring members are skipped). The flight itself runs at the start of the item's own tick on both client and server (`GatherMotion.steer`, `GatherMotionTickMixin`), as vanilla's XP orbs fly to a player, so the client draws a smooth path at its own frame rate and vanilla's ordinary position updates only correct drift. An item lets go (the server removes the mark) when its holder is gone, no longer holds a Totem of Gathering in a hand, or is more than 8 blocks off.
- **Full inventory:** marked items still fly in and hover at the holder's middle, following them, until there's room; client and server agree on where (client test part `totems`, "full inventory": no step while hovering over 0.02 blocks, client within 0.3 of the server).
- **XP:** vanilla XP orbs already fly to any player within 8 blocks, so the held totem leaves orbs to vanilla (no double pull).

## In a beacon: a floating ring (`gathering/GatheringRing`)

- Dropped items and XP in the beacon's area fly to the beacon and **circle it, weightless**, 1.25 blocks out from its middle (`RING_RADIUS`) and 1.05 above its base (`RING_HEIGHT`), turning once every 5 s (`RING_PERIOD_TICKS` 100). Rings are keyed by beacon position. Each member carries its slot (the synced attachment `RING_SLOT`: centre, radius, index, count), set again only when members join or leave; `GatherMotion.steer` flies it toward its slot at the ring's game-time angle on both sides, so the orbit is drawn by the client, not streamed.
- **A hopper against any side of the beacon,** into a chest, collects the items as they come round: its pickup space (11/16 to 2 blocks above it) is where the ring passes. Vanilla's hopper does the collecting. No chest insertion anywhere for Gathering.
- Items in the ring never despawn. XP orbs stay until a player comes within 2.5 blocks (`RING_XP_RELEASE_DISTANCE`), then fly to them as usual.
- At most 48 members (`RING_MAX_MEMBERS`); new ones join every half second (`RING_COLLECT_TICKS` 10) at `RING_FLY_SPEED` 0.4. When the beacon stops, the ring lapses after about 5 s and everything falls.
- Beacon text: "Dropped items and XP orbit the beacon".
- The ring's slot motion is hand-rolled: vanilla has nothing that orbits entities (`specs/vanilla-subsystems.md`).

## Statue ring

- Each Gathering statue pulse (owner) refreshes a `GatheringRing` round the statue: dropped items and XP within the statue radius (5) fly to it and circle it weightless; a hopper beside the statue collects them, as with the beacon ring. One ring per item (the existing claiming) still holds.
- Size: radius 1.0 (`STATUE_RING_RADIUS`), 1.1 above the statue's base (`STATUE_RING_HEIGHT`), so it passes over the blocks beside the statue (inside a side hopper's pickup area) and just clears a chest or hopper there. `GatheringRing.put` has an overload taking radius and height; each ring keeps its own size.
- A chest touching the statue gets nothing.

**Prior art:** item magnets (Simple Magnets ARR, magnetic GPL, Magnetic Enchantment AGPL, Sticky Fingers MIT, davdeo's Item Magnet MIT). None ties into a beacon; hand-rolled (tiny; no library does it).
