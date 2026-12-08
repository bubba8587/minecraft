<!-- dte:C8 -->
# World Tweaks: taller trees

Part of the [Bubba's World Tweaks spec](README.md).

Owner (2026-12-08): "raise the height of every tree by 5-6 blocks and increase its leaf radius by 1", then corrected to 3 to 6 blocks.

## Rules

- Every tree grows 3, 4, 5 or 6 blocks taller than vanilla would make it (evenly, from the tree's own random), and its leaves reach 1 block further out (vanilla oak radius 2, ours 3). Numbers: `WorldTweaksTuning.TREE_EXTRA_HEIGHT_MIN`/`_MAX`, `TREE_EXTRA_LEAF_RADIUS`.
- **Deeper round crowns** (owner, 2026-12-08, after wider crowns read as flat umbrellas): plain blob crowns (oak, birch, jungle, swamp oak; `BlobFoliagePlacer` exactly) get `TREE_EXTRA_CROWN_DEPTH` 2 more leaf layers under them, at the crown's full width (vanilla oak 4 layers by 5 wide, ours 6 by 7). The tree's top stays where it was; the crown reaches further down the trunk.
- Every tree means every `TreeFeature`: worldgen trees, trees from saplings and bonemeal, and modded or datapack trees built on vanilla's tree feature (Terralith's, Better Trees').
- **Bushes stay bush-sized:** a tree whose leaves use vanilla's `BushFoliagePlacer` (the jungle bush) is left as it is.
- **Not trees:** huge mushrooms, Nether huge fungi and fallen trees are other features and stay vanilla.
- **Leaf decay stays vanilla's** (leaves more than 6 from a log decay). A wider crown would put some new leaves 7 or more from a log, where they would decay within minutes of the tree growing. Those leaves are never placed: as the tree grows, each new leaf is checked through the leaves to the tree's own logs, the way decay counts, and the ones at 7 or more are taken away before decorators (vines, beehives, moss) see them. 0 to 8 % of a crown, at its far tips (report below). The owner's ruling (2026-12-08): trim rather than widen decay, and widen decay only if trimming spoils a tree's shape; the screenshots show none spoiled.
- **Poplars:** vanilla's poplar crown already reaches 7 from its trunk at radius 7-8, so the extra ring is all trimmed; poplars grow taller but keep vanilla's crown.
- **Mangroves** grew 11 of 12 times with ours and 12 with vanilla's in the report, and tall mangroves 5 against 4: their roots take later draws from the tree's random, so the same seed spreads them differently on the report's mud pad. Not a size limit.
- **Free space:** a taller tree needs a taller clear column, checked the way vanilla checks it. Trunks may pass through other trees' leaves and logs and through plants, so a dense forest grows as many trees as vanilla's (crowding table below); only solid ground or stone over a spot (an overhang, a cave roof, a build) or the height limit refuses a tree that vanilla's size would have fit.

## How it's built

`TreeFeatureTallerMixin` on vanilla's `TreeFeature` (`trees/TallerTrees`):

- `doPlace`: the result of `TrunkPlacer.getTreeHeight` gets the extra height (one `nextInt` from the tree's random right after it, so every trunk and foliage placer sees the taller height before working out crown height and trunk height), and the result of `FoliagePlacer.foliageRadius` gets +1. `FoliagePlacer.foliageHeight` gets `TREE_EXTRA_CROWN_DEPTH` for blob crowns, and `BlobFoliageDeepCrownMixin` keeps those added bottom layers from widening past the crown's radius (vanilla's blob formula widens by one every 2 layers down).
- `place`: once `doPlace` has placed trunk and leaves, `TallerTrees.trimFarLeaves` walks from the trunk logs through the new leaves (6 steps, as decay does) and removes unreached non-persistent leaves, leaving water where a leaf was waterlogged.
- `TallerTrees.vanillaForTests` grows vanilla-sized trees, for the report and the tests.

### Not vanilla, and why

- Vanilla has no tree size setting; tree shapes live in each configured feature's JSON. Overriding those JSONs (as Better Trees, Apache-2.0, and Taller Forests, GPL, both datapacks, do) would miss modded trees and clash with Terralith and Better Trees, which override the same files; Taller Forests only makes dense-forest trees taller and warns it clashes with packs that edit tree features. Neither is a uniform size knob (prior art checked 2026-12-08). One hook in `TreeFeature` sizes every tree, vanilla's or a mod's.
- The far-leaf trim is hand-rolled because vanilla never trims: its trees are drawn so leaves stay within 6 of a log, and its own `updateLeaves` only marks far leaves to decay. The walk mirrors vanilla's (same steps, same limit) so a trimmed leaf is exactly one decay would take.

## Numbers

Every vanilla sapling's tree, vanilla-sized and ours from the same seeds (`python3 tools/report.py world_tweaks trees`):

<!-- report:taller-trees -->
Each tree grown 12 times from the same seeds at the same spots, vanilla-sized and ours. Height: blocks from the ground to the top log. Spread: leaves' farthest reach from the trunk. Taller: our height minus vanilla's for the same seed. Leaves: mean per tree. Far leaves: leaves 7 or more from a log (vanilla's decay limit); ours are trimmed as the tree grows, shown as the share of its leaves.

| Tree | Height, vanilla | Height, ours | Mean height (vanilla, x) | Taller | Spread, vanilla | Spread, ours | Leaves (vanilla, x) | Far leaves: vanilla total / ours trimmed per tree | Grew, vanilla / ours |
|---|---|---|---|---|---|---|---|---|---|
| Oak | 4-6 | 7-12 | 9.17 (4.92, x1.86) | +3 to +6 | 2 | 3 | 135.58 (55.25, x2.45) | 0 / 0 (0%) | 12 / 12 |
| Fancy oak | 4-12 | 5-15 | 11.08 (7.5, x1.48) | +1 to +5 | 2-7 | 3-9 | 566.67 (193.83, x2.92) | 0 / 36 (6.12%) | 12 / 12 |
| Swamp oak | 7 | 10-13 | 11.25 (7, x1.61) | +3 to +6 | 3 | 4 | 226.75 (135.25, x1.68) | 0 / 20 (8.41%) | 12 / 12 |
| Birch | 5-7 | 8-13 | 10.17 (5.92, x1.72) | +3 to +6 | 2 | 3 | 135.58 (55.25, x2.45) | 0 / 0 (0%) | 12 / 12 |
| Tall birch | 6-12 | 10-17 | 13.42 (9.17, x1.46) | +3 to +6 | 2 | 3 | 135.58 (55.25, x2.45) | 0 / 0 (0%) | 12 / 12 |
| Spruce | 5-8 | 8-14 | 10.75 (6.5, x1.65) | +3 to +6 | 2-3 | 3-4 | 180.92 (68.42, x2.64) | 0 / 2 (1.45%) | 12 / 12 |
| Pine | 6-10 | 10-15 | 13 (8.75, x1.49) | +3 to +6 | 1-3 | 2-3 | 55 (47, x1.17) | 0 / 0 (0%) | 12 / 12 |
| Mega spruce | 15-26 | 18-32 | 26 (21.75, x1.2) | +3 to +6 | 3-4 | 4-5 | 586.67 (327, x1.79) | 0 / 0 (0%) | 12 / 12 |
| Mega pine | 15-26 | 18-32 | 26 (21.75, x1.2) | +3 to +6 | 3-4 | 4-5 | 203.33 (121.67, x1.67) | 0 / 0 (0%) | 12 / 12 |
| Jungle | 4-12 | 7-18 | 12.17 (7.92, x1.54) | +3 to +6 | 2 | 3 | 135.58 (55.25, x2.45) | 0 / 0 (0%) | 12 / 12 |
| Mega jungle | 10-29 | 15-33 | 23.83 (19.58, x1.22) | +3 to +6 | 5-7 | 6-8 | 454.25 (281.58, x1.61) | 0 / 13 (2.83%) | 12 / 12 |
| Acacia | 6-9 | 10-15 | 11.25 (7, x1.61) | +3 to +6 | 4-6 | 5-7 | 125.75 (70.33, x1.79) | 0 / 6 (5.15%) | 12 / 12 |
| Dark oak | 6-9 | 9-15 | 11.75 (7.5, x1.57) | +3 to +6 | 3-5 | 4-6 | 222.75 (120.75, x1.84) | 0 / 2 (1.18%) | 12 / 12 |
| Pale oak | 6-9 | 9-15 | 11.75 (7.5, x1.57) | +3 to +6 | 3-5 | 4-6 | 222.75 (120.75, x1.84) | 0 / 2 (1.18%) | 12 / 12 |
| Cherry | 7-8 | 10-14 | 11.92 (7.83, x1.52) | +2 to +6 | 6-8 | 6-9 | 383.92 (268.83, x1.43) | 0 / 32 (7.86%) | 12 / 12 |
| Mangrove | 4-10 | 8-15 | 11.27 (6.67, x1.69) | +2 to +8 | 2-5 | 4-6 | 348.73 (131.58, x2.65) | 21 / 17 (4.72%) | 12 / 11 |
| Tall mangrove | 8-16 | 13-22 | 19 (12.25, x1.55) | +3 to +6 | 4-7 | 7-8 | 677.8 (252, x2.69) | 8 / 28 (3.99%) | 4 / 5 |
| Azalea | 5-7 | 8-13 | 10.17 (5.92, x1.72) | +3 to +6 | 4-5 | 4-7 | 220.5 (84.33, x2.61) | 18 / 16 (6.86%) | 12 / 12 |
| Red poplar | 7-11 | 11-16 | 14 (9.75, x1.44) | +3 to +6 | 4-7 | 5-6 | 273.67 (218.08, x1.25) | 0 / 25 (8.37%) | 12 / 12 |
| Jungle bush | 1 | 1 | 1 (1, x1) | +0 | 2 | 2 | 29 (29, x1) | 0 / 0 (0%) | 12 / 12 |

Crowding: 40 trees tried at random spots of one 25x25 plot in turn, as a dense forest does. A trunk may pass through other trees' leaves and logs, so only solid ground or stone over a spot refuses a taller tree.

| Tree | Trees grown per plot (vanilla, x) |
|---|---|
| Oak | 38.33 (38.33, x1) |
| Fancy oak | 38.33 (38.33, x1) |
| Birch | 38.33 (38.33, x1) |
| Spruce | 38.33 (38.33, x1) |
| Mega spruce | 9.67 (9.67, x1) |
| Jungle | 38.33 (38.33, x1) |
| Dark oak | 32.33 (32.33, x1) |

**Check these:**
- Mangrove: grew 11 times, vanilla 12
<!-- /report:taller-trees -->

## Tests

Milestone `TallerTreesGameTest` (every sapling's tree grown 6 times, vanilla-sized and ours, from the same seeds): `everyTreeIsTallerAndWider` (3 to 6 taller per tree; trees whose top log rides on random branches or roots, fancy oak, cherry and mangroves, on the mean; more leaves except poplars; grows where vanilla's does), `noLeavesLeftToDecay` (no leaf of ours at decay distance), `bushesStayBushSized` (the jungle bush leaf for leaf). Client part `trees` (only when named): a forest, a taiga, a jungle and a dark forest at seed 20261207, and every sapling's tree in vanilla/ours pairs on a sky platform.
