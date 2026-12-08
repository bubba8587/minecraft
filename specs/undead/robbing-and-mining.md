<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: robbing, mining and placing sleepers

Part of the [Reworked Mobs: undead spec](README.md).

- Using a sleeper with an empty hand takes one item: held weapon first (main hand, then off hand), then armor from the top down.
- Wake chance per theft: weapon 10 %, armor 30 %, both multiplied by the sleeper's sensitivity.
- A failed roll wakes it 2 ticks later, angry at the thief.
- Opening a nearby chest makes the normal container-open noise, which sleepers hear.

## Mining and placing sleepers

- **Silk Touch pickaxe** (owner's call): gives the whole mob as an item (its "statue": a sleeper item of that undead type, no gear on it, statue flag kept, pose not: placing picks the pose); its armor and weapons drop as separate items. The tool is the item tag `#bubbas_reworked_mobs:sleeper_harvest_tools` (pickaxes) plus Silk Touch.
- **Anything else** (no Silk Touch, another tool, bare hands): leaves remains (a bone or rotten flesh) and the gear.
- The gear drops from the block entity whenever the block goes (mining, explosions, commands), except on waking, when the mob takes it.
- Sleeper items can be placed back as sleepers, and placed sleepers can come alive like generated ones (decor, traps).
- **The clicked face picks the pose, like a log** (owner, `SleeperBlock.getStateForPlacement`): the side of a block seats it sitting with its back to that block (`facing` = the clicked face, so it faces away); the top of a block (a floor) lays it on its back facing the placer; the underside of a block (a ceiling) lays it face down (`prone`) in the cell below, facing the placer, and it stays there (no gravity, nothing drops it to the floor).
- Worldgen and API placement (`Crypts.place*Sleeper` and the rest) set the pose directly and don't go through this.

### Sleeper items

- One item per mob kind: `skeleton_sleeper`, `zombie_sleeper`, `husk_sleeper`, `drowned_sleeper`, `stray_sleeper`; class `undead/sleeper/SleeperItem` (a BlockItem). One per kind because the kind is the block, and vanilla maps block to item one to one (loot, pick block, item models with the mob head icon).
- **The form** is the vanilla `minecraft:block_state` component: `resting` (`true` = statue, inert) and, optionally, `pose` (`sitting` | `lying` | `prone`).
  - Vanilla BlockItem applies it after `getStateForPlacement`, so an item with a `pose` (from `/give`, or made before poses came from the clicked face) still forces that pose wherever it is placed.
  - Creative items, Silk Touch drops (`copy_state` of `resting` only) and pick block (`SleeperBlock.getCloneItemStack`, `resting` only) carry no pose, so placement decides; all three carry `resting` and stack together.
  - Gear stays in `minecraft:container`.
  - Chosen over a custom component because every vanilla path already understands it (B9).
- **Names** (`SleeperItem.getName`): "Sleeping Zombie", "Skeleton Statue"; an item that forces a pose keeps the suffix, "<base> (<pose>)", e.g. "Sleeping Zombie (Lying)". Lang keys `item.bubbas_reworked_mobs.sleeper.form`, `...sleeper.pose.<pose>`, `block.bubbas_reworked_mobs.<kind>_sleeper.statue`. An anvil name wins.
- **Creative tab** (`registry/ModCreativeTabs`): the mod's own tab holds every item: per kind (skeleton, zombie, husk, drowned, stray) "Sleeping <Kind>" then "<Kind> Statue" (10 entries, no pose), the gravestone, then the Wither Captain items (egg, Captain's Helm, Nether Star Shard), the boss piglin eggs, and the soul items (Soulfire Blaze egg, Soul Blaze Rod, Soul Blaze Powder, Soul Fire Charge, Eye of the Soul). Items also sit in vanilla's tabs beside their vanilla relatives (Fabric `CreativeModeTabEvents.modifyOutputEvent` + `insertAfter`, as World Tweaks does):
  - Spawn Eggs: Wither Captain after wither skeleton, Soulfire Blaze after blaze, Boss Piglin after piglin brute, Zombified Boss Piglin after zombified piglin.
  - Ingredients: Soul Blaze Rod after blaze rod, Soul Blaze Powder after blaze powder, Nether Star Shard after nether star, Soul Fire Charge after fire charge.
  - Tools & Utilities: Soul Fire Charge after fire charge, Eye of the Soul after eye of ender. Combat: Captain's Helm after turtle shell. Functional Blocks: Gravestone after the last sign (warped hanging sign), since it is a sign in all but looks.
  - Sleepers stay in the mod tab only. Check with the report `./gradlew :bubbas_wanderings:runGameTest -Preport=creative_tabs -PallOurMods`.
- **Tooltip:** sleeper items carry a default `minecraft:tooltip_display` that hides `minecraft:block_state`, so the raw "pose: lying" / "resting: true" lines don't show (the name already says the form).

### Face-down sleepers

- `lying` is on the back; `SleeperPose.PRONE` (blockstate value `prone`, after `LYING`) is face down. Lang `item.bubbas_reworked_mobs.sleeper.pose.prone` = "Face Down" (a face-down-forcing item is "Sleeping Skeleton (Face Down)"; placing under a ceiling makes one from any item).
- Every `UndeadVariant` poses list ends with PRONE, so each kind's default (first) pose is unchanged. `SleeperPose.isFlat()` (lying or prone) drives the collision shape (the same 16x5 slab as lying) and BackToSleep's facing pick.
- **Client** (`SleeperPoses`): the prone placement is the lying placement turned 180 degrees about the body's long axis (same footprint and height, face to the floor). Part pose: head turned to the side (cheek down), both arms at the sides, the weapon arm twisted a quarter turn so a held weapon lies flat beside it, legs slightly apart.
- **Where they appear** (`UndeadTuning`):
  - `CRYPT_FACE_DOWN_SHARE = 0.3` of the lying sleepers in crypt niches and noble halls (every crypt `Builder.sleeper` call with LYING);
  - `SHIPWRECK_FACE_DOWN_SHARE = 0.4` of the lying shipwreck crew;
  - `RESTING_FACE_DOWN_SHARE = 0.15` of the resting dead in yard graves.
- **Tests:** `SleeperFormsGameTest.everyFormSurvivesPickUpAndPlace` (every kind, pose and statue: pick block and Silk Touch keep the statue flag, drop the pose, stack with the creative item, and land lying on a floor), `explicitPoseItemsKeepForcingThePose`, `clickedFacePicksThePose` (the real item-use path against all four wall sides, a floor and a ceiling; the face-down one is still there 20 ticks later); client part `sleeperplace` (`SleeperPlacingClientGameTest`: `sleeperplace-front`, `-wall`, `-ceiling`); milestone `SleeperFormsGameTest.faceDownSleepersAreNamedAndWake` (names, and a face-down zombie hears an explosion and wakes); client part `prone` (`ProneSleepersClientGameTest`: `prone-row`, `prone-low`, `prone-close`, `prone-armoured`, `prone-tooltip`).
