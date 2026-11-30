<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: robbing, mining and placing sleepers

Part of the [Reworked Mobs: undead spec](README.md).

- Using a sleeper with an empty hand takes one item: held weapon first (main hand, then off hand), then armor from the top down.
- Wake chance per theft: weapon 10 %, armor 30 %, both multiplied by the sleeper's sensitivity.
- A failed roll wakes it 2 ticks later, angry at the thief.
- Opening a nearby chest makes the normal container-open noise, which sleepers hear.

## Mining and placing sleepers

- **Silk Touch pickaxe** (owner's call): gives the whole mob as an item (its "statue": a sleeper item of that undead type, no gear on it, pose kept); its armor and weapons drop as separate items. The tool is the item tag `#bubbas_reworked_mobs:sleeper_harvest_tools` (pickaxes) plus Silk Touch.
- **Anything else** (no Silk Touch, another tool, bare hands): leaves remains (a bone or rotten flesh) and the gear.
- The gear drops from the block entity whenever the block goes (mining, explosions, commands), except on waking, when the mob takes it.
- Sleeper items can be placed back as sleepers, and placed sleepers can come alive like generated ones (decor, traps).

### Sleeper items

- One item per mob kind: `skeleton_sleeper`, `zombie_sleeper`, `husk_sleeper`, `drowned_sleeper`, `stray_sleeper`; class `undead/sleeper/SleeperItem` (a BlockItem). One per kind because the kind is the block, and vanilla maps block to item one to one (loot, pick block, item models with the mob head icon).
- **The form** is the vanilla `minecraft:block_state` component: `pose` (`sitting` | `lying` | `prone`) and `resting` (`true` = statue, inert).
  - Vanilla BlockItem applies it on placing, `copy_state` loot copies it, and `SleeperBlock.getCloneItemStack` (pick block) copies both.
  - Gear stays in `minecraft:container`.
  - Chosen over a custom component because every vanilla path already understands it (B9).
- **Names** (`SleeperItem.getName`): "<base> (<pose>)", e.g. "Sleeping Zombie (Lying)", "Skeleton Statue (Lying)". Lang keys `item.bubbas_reworked_mobs.sleeper.form`, `...sleeper.pose.<pose>`, `block.bubbas_reworked_mobs.<kind>_sleeper.statue`. An anvil name wins.
- **Creative tab:** every kind in every pose (sitting, lying, face down), sleeping and statue, plus the gravestone.
- **Tooltip:** sleeper items carry a default `minecraft:tooltip_display` that hides `minecraft:block_state`, so the raw "pose: lying" / "resting: true" lines don't show (the name already says the form).

### Face-down sleepers

- `lying` is on the back; `SleeperPose.PRONE` (blockstate value `prone`, after `LYING`) is face down. Lang `item.bubbas_reworked_mobs.sleeper.pose.prone` = "Face Down" ("Sleeping Skeleton (Face Down)", "Skeleton Statue (Face Down)").
- Every `UndeadVariant` poses list ends with PRONE, so each kind's default (first) pose is unchanged. `SleeperPose.isFlat()` (lying or prone) drives the collision shape (the same 16x5 slab as lying) and BackToSleep's facing pick.
- **Client** (`SleeperPoses`): the prone placement is the lying placement turned 180 degrees about the body's long axis (same footprint and height, face to the floor). Part pose: head turned to the side (cheek down), both arms at the sides, the weapon arm twisted a quarter turn so a held weapon lies flat beside it, legs slightly apart.
- **Where they appear** (`UndeadTuning`):
  - `CRYPT_FACE_DOWN_SHARE = 0.3` of the lying sleepers in crypt niches and noble halls (every crypt `Builder.sleeper` call with LYING);
  - `SHIPWRECK_FACE_DOWN_SHARE = 0.4` of the lying shipwreck crew;
  - `RESTING_FACE_DOWN_SHARE = 0.15` of the resting dead in yard graves.
- **Tests:** `SleeperFormsGameTest.everyFormSurvivesPickUpAndPlace` loops over each kind's poses, prone included; milestone `SleeperFormsGameTest.faceDownSleepersAreNamedAndWake` (names, and a face-down zombie hears an explosion and wakes); client part `prone` (`ProneSleepersClientGameTest`: `prone-row`, `prone-low`, `prone-close`, `prone-armoured`, `prone-tooltip`).
