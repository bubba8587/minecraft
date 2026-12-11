<!-- dte:C1,B15,B17,B21 -->
# Monster camps: what a camp is

Part of the [Reworked Mobs: monster camps spec](README.md).

- **A structure with a fixed roster** of monsters. The roster appears when a player comes near (a wide proximity trigger, so idle camps cost nothing).
- **Camp types (owner): skeletons and zombies.** Biome versions use the same rules with other mobs and materials. The kind follows the biome:
  - **husk** in deserts and badlands (acacia, sandstone);
  - **stray** or **frostbite** in cold biomes (base temperature under 0.15), half each: the same coin that picks skeletons or zombies elsewhere picks strays or Frostbites, so the random stream is unchanged. Both build in spruce with snow and packed ice on the surface; strays go down into stone, packed ice and diorite, Frostbites into ice masonry (below);
  - **bogged** in swamps and mangroves (mangrove wood, mud bricks);
  - **skeleton** or **zombie** everywhere else (spruce or dark oak, stone or mossy cobble).
  - Zombie, husk and Frostbite camps have zombie heads (vanilla has no Frostbite head); skeleton, stray and bogged camps skeleton skulls; Nether outposts piglin heads (`CampKind.skull()`, a switch over every kind, so a new kind must pick one).
  - **Frostbite camps** are vanilla 26.4 Frostbites. Their towers are manned by Frostbites holding Ice Balls (lookouts, as archers in other camps); the rest carry stone swords and axes like zombies (vanilla still hands a quarter of them Ice Balls) and the leader an iron axe; patrols ride zombie horses and the stable keeps them. Their dungeon floors are ice masonry of their own: middle-floor walls packed ice, snow bricks, packed ice bricks and some stone; hall walls packed ice bricks, snow bricks, blue ice and chiseled packed ice (a tenth bone, as every hall); floors packed ice, snow block and stone (the hall: packed ice bricks, packed ice, snow bricks); the hall's dais slabs and tunnel stairs packed ice brick.
- **Sizes** (`CampTuning.Size`):

| Size | Chance | Clearing radius | Roster + leader | Banners | Towers | Lean-tos |
|---|---|---|---|---|---|---|
| Small | 45 % | 6 | 3 + 1 | 1 | 0-1 | 1 |
| Medium | 35 % | 8 | 5 + 1 | 2 | 0-2 | 1-2 |
| Large | 20 % | 11 | 7 + 1 | 3 | 0-3 | 1-2 |

- **Overworld camps since 2026-11-29 ([mini dungeons](dungeons.md)):** rosters 5 + 1 / 7 + 1 / 9 + 1 split between the surface and the floors, banners 3 / 4-5 / 6 (one in every underground room). The table's roster and banner columns still hold for camps saved before then (single room) and for Nether outposts.

- **Roster:** appears when a player comes within **48 blocks**, day or night (owner, 2026-11-24); by day it appears in the shade. Trigger tests still run in the `camp_night` test environment.
  - Lookouts (`CampKind.lookouts()`: skeleton, stray and bogged archers, and Frostbites with Ice Balls; not zombie or husk camps) man the towers first; the rest stand round the fire (by day, in the shade).
  - Camp monsters stay at their camp (a home radius) and never despawn. Zombie camps have no babies or chicken jockeys: members are set up with vanilla's zombie spawn data saying so (`CampRoster.finalizeGrownOnFoot`, shared with patrols), so no chicken is made or taken.
  - Armour is vanilla's own spawn roll only (owner: roughly vanilla frequency; `Mob.populateDefaultEquipmentSlots`, at most 15 % times the regional difficulty multiplier, helmet first). No extra helmet roll, so most members burn by day. Some zombies and husks (40 %) carry stone swords or axes.
  - **Leash (owner):** a camp mob more than `CampTuning.LEASH_RANGE` (32) blocks from its home spot drops its target and walks home, ignoring players until back inside its home radius. Hit on the way it turns and fights, then walks on; one that can't get home gives up for 30 s where it stands and tries again ([camp member minds](minds.md)). Not saved, so a reload lets it chase again.
- **Leader (owner):** one per camp, the same mob type, **slightly larger, tougher, better gear**, and **no banner**.
  - **1.25x size** (vanilla `scale` attribute), **2.5x health**, +3 attack damage (melee kinds), half knockback resistance.
  - Iron helmet and chestplate; an **iron axe** (zombie, husk) or a **Power II bow** (archer kinds).
  - Drops its weapon half the time and each armour piece 1 time in 5.
- **Loot chest** (`chests/monster_camp`, by the fire): the lowest chest tier ([chest tiers](chest-tiers.md)).
- **Alarms: none (owner).** Camp alarm bells, and a raid horn for outposts, were designed and dropped ("i dont think we should do camp alarm bells").
