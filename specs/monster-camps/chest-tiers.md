<!-- dte:C1,B15,B17,B21 -->
<!-- covers: tools/camp-loot.py -->
# Monster camps: chest tiers (owner, 2026-11-25; reworked 2026-11-29)

Part of the [Reworked Mobs: monster camps spec](README.md).

**Owner's rules (2026-11-29; playtest: "i didn't really feel like i saw a proper progression in the chests"):**
1. **A chest's value follows how well defended it is** (owner: "the point of fire > skull > room was based on the defensive strength of each"): fire chest (in the open) < tower and skull rock chests (on the surface behind walls, the surface crowd only) < top room < middle room < the leader's hoard. Every chest going down beats the one above; built as roughly doubling per step underground.
   - **The bottom hoard is better than the skull chest, for sure** (owner, 2026-11-29); the skull chest sits below the top room (owner's pick), keeping its music disc roll as its own special.
2. The bottom room, the leader's hall, always holds a leader's hoard.
3. Two-room camps have a worse overall curve than three-room ones: their hall holds the lesser hoard; the full hoard is only three floors down.
4. Nothing guaranteed: vanilla-like weighted rolls with empty entries in every pool ("doesn't 'always' have x piece").
5. Don't overdo the top end (2026-11-25).

All camp chest tables come from `tools/camp-loot.py` (one description: a filler pool plus a treasure pool whose rolls rise and whose empties fall with depth; `--write` writes them, plain runs score them). Scores: rough value in emerald-equivalents (iron ingot 0.5, gold 0.6, enchanted gear 2-3, book 3, golden apple 3, diamond 4) and special items (enchanted gear, books, saddles, name tags, chainmail, golden apples, diamonds, discs) per chest:

| Chest (table) | Where | Value | Special items | Diamonds | Golden apples |
|---|---|---|---|---|---|
| Fire (`monster_camp`) | by the fire, every camp | 0.6 | 0 (supplies only: arrows, bread, leather, string, gunpowder, a 2-in-3 metal roll) | 0 | 0 |
| Tower (`camp_tower`) | winding tower's sealed ground floor, about 5 % of camps | 1.1 | 0.11 (archer kit: arrows, tipped arrows, bows and crossbows, now and then enchanted; a spyglass) | 0 | 0 |
| Skull (`camp_skull`) | inside a skull rock, about 7 % of camps | 1.3 | 0.24, plus an 8 % music disc roll (13 discs at equal odds) | 0 | 0 |
| Room (`camp_room`) | floor 1 when it isn't the hall | 1.7 | 0.40 (first enchanted book or gear, saddle, name tag, chainmail) | 0 | 0 |
| Hall tier (`camp_hall`) | floor 2 of a three-floor camp | 3.4 | 0.81 (enchanted iron armor and axe join) | 0 | 0.035 |
| Lesser hoard (`camp_hoard_lesser`) | the leader's hall of a one- or two-floor camp | 3.8 | 0.91 (gear enchanted at levels 5-10) | 0.036 | 0.072 |
| Hoard (`camp_hoard`) | the leader's hall of a three-floor camp | 6.3 | 1.58 (levels 5-12) | 0.061 | 0.18 |

- So a three-floor camp's chests add up to about 12 and a two-floor camp's to about 6. Diamonds only in hoards: about 0.045 per average camp (three-floor camps about 37 % of camps).
- `CampKind.floorLoot(floor, hall)`: the hall gets `camp_hoard` three floors down, else `camp_hoard_lesser`; other floors: 1 `camp_room`, 2 `camp_hall`.
- Relic map shreds (Totems & Artifacts `RelicTuning`) go in the fire and room chests only, not tower or skull (owner: either is fine).
- Single-room camps saved before the mini dungeons still use the fire and room tables.
- **Tower chest** (`chests/camp_tower`, `CampPiece.windingChest()`): on the **winding tower's** sealed ground floor (a corner by the tower's seed, facing in), seen through the window slits; break in. Arrows, tipped arrows (slowness, poison, weakness), string, feathers, flint, iron, gold, emeralds, bread; a bow or crossbow 85 % (sometimes enchanted); a spyglass, golden carrots, an enchanted book or a name tag 58 %.
- **Skull chest** (`chests/camp_skull`, `CampPiece.skullChest()`): a barrel on the skull rock's shelf (full and half-buried; [layout](layout.md)), facing the mouth (a skull with no room for the shelf keeps a chest on the furthest-back floor cell). Bones, arrows, gold, iron, emeralds, golden carrots; always one iron weapon, armour piece or bow enchanted at levels 5-15; and 73 % an enchanted book (levels 5-15), a golden apple, or (1 in 15) one or two diamonds. No gems. Plus, in its own roll, **8 % a music disc** (owner, 2026-11-25), one of 13 at equal odds: 13, cat, blocks, chirp, far, mall, mellohi, stal, strad, ward, 11, wait and Lava Chicken (the creeper discs plus Lava Chicken). Pigstep, Otherside, Relic, Creator and Precipice stay rarer (cairn trades, vanilla's own places).
