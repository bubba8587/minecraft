<!-- dte:B15,B16,B22 -->
# Bubba's Wander: Wanderite, its block and the advancements

Part of the [Bubba's Wander spec](README.md).

## Wanderite

An item (`bubbas_wanderings:wanderite`, uncommon rarity), in the Ingredients tab after the emerald. Its art is vanilla's emerald (16x) and Faithful 32x's emerald (32x) laid on its side (light still from the top left), two pixels shorter and centred, and recoloured onto a red ramp by `tools-local/make_wanderite_textures.py` (`--ramp turquoise|jade|amber` makes the other candidate colours).

## Block of Wanderite

`bubbas_wanderings:wanderite_block`, the emerald block's twin, asked for by the owner: a copy of `Blocks.EMERALD_BLOCK`'s properties (strength 5 and 6, metal sound, bit instrument, needs the right tool) with a red map colour to match its texture. Mined with an iron pickaxe or better (`mineable/pickaxe`, `needs_iron_tool`), a beacon base (`beacon_base_blocks`), in `blocks_motion_no_leaves` like every full block, drops itself (blown up, with vanilla's explosion survival chance, as the emerald block). 9 Wanderite craft one (shaped, building category) and one crafts back into 9 (shapeless), each unlocked by holding the other, as vanilla's emerald recipes are. In the Building Blocks tab after the emerald block. Its art is vanilla's emerald block (16x) and Faithful 32x's (32x), transposed onto the Wanderite's red ramp by the same script.

## Advancements

From `advancements.json` (`tools/advancements.py`), in the vanilla Adventure tab: **Off the Beaten Path** (first Wanderite in the inventory) and its child **Seen It All** (challenge, 100 xp), one criterion per site kind on the mod's `bubbas_wanderings:event` trigger. Two kinds also have their own task under Off the Beaten Path, on the same events: **I Spy** (`look_through`, `solved_look_through`: a look-through solved with the Spyglass) and **Well Wishes** (`wishing_well`, `solved_wishing_well`); they still count toward Seen It All. Every payout sends `solved_<kind>` to the players within `SOLVE_CREDIT_RANGE` (16) blocks of the site, so co-op solves count for everyone there. A new kind needs its criterion in `advancements.json`: the core test `solvesCountTowardTheChecklist` fails until the checklist names every kind. **Fellow Travelers** (goal, `bubbas_wanderings:fellow_travelers`, under vanilla's "What a Deal!"): trade with an Explorer, an Apothecary and a Drover. Reworked Mobs' "Open for Business" (trade at a trader post) counts any entity in `#bubbas_reworked_mobs:trader_post_traders`; Wanderings adds its three Visitors to that tag from its own jar.
