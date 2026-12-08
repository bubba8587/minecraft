<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: loot (owner: rare and mostly weak, better in harder places; gems on mobs widen the difficulty curve of harder areas)

Part of the [Bubba's Infused Gems spec](README.md).

**One table in the model:**

- `LOOT`: four levels (common, rare, hard, ominous), each with weighted Base Power levels and tiers, the potion variant (weakest or any), the armor materials and weapons of gemmed gear, and gems per piece.
- `ARMOR_SHARE` 20 % and `WEAPON_SHARE` 15 % of a level's rolls are gemmed gear; the rest are loose gems. Weapon gems are harmful `WEAPON_HARMFUL_SHARE` 75 % of the time, any gem otherwise (owner: they hit the player).
- `LOOT_PLACES`: 40 vanilla tables, chance per opening 4-20 %, found-only gems listed per place.
- World Tweaks' lava fishing treasure (`gameplay/fishing/lava/treasure`, via `crossmod/lava_fishing_treasure`): 8 % per treasure catch, a Fire Resistance gem (weight 2) or a Strength gem (weight 1), Base Power I-III, tier 1-2, any variant.
- `MOB_GEMS`, first matching row wins, per armor piece or weapon (owner: farms of ordinary mobs give little, harder areas keep more; no other farm limits, since there are too many gems to farm a chosen one):
  - mobs spawning inside `HARD_AREA_STRUCTURES` (ancient city, bastion, end city, mansion, monument, fortress, pillager outpost; World Tweaks' Deep-Sea Fortress; our own hostile structures counted the same way: Reworked Mobs' monster camps, Nether outposts and crypt yards, and Totems & Artifacts' relic vaults; a `location` check on the spawn position against the structure tag `bubbas_infused_gems:gem_hard_areas`): 7 %, hard;
  - raid mobs: 7 %, hard;
  - piglins elsewhere: 1.5 %, rare;
  - every other mob: 1 %, common.
- `TRIAL_EQUIPMENT`: ominous trial spawner mobs, 10 %, armor and weapons, hard.
- Loot gem strengths by level: common 0.20-0.25, rare 0.20-0.46, hard 0.25-0.56, ominous vaults 0.46-1.00.

**Perfect loot (owner).** Only ominous vaults (`PERFECT_LOOT`) use Base Power VI. There a Base Power VI pick always makes a perfect gem of any effect (strongest variant, tier 3, full strength) carrying a tier 3 drawback (weak or medium, in tier 3's proportions), except `PERFECT_CLEAN_CHANCE` 1 in 20, which are clean. Below ominous vaults, craftable gems from loot never use Base Power VI.

**Model checks:** only `PERFECT_LOOT` levels reach a perfect craftable gem; each level's best gem beats the level below; every table and item exists in 26.3.

**Making a loot gem:** as if brewed and enchanted (`GemRollSpec`: effect, variant, Base Power and tier picked, then `GemEnchanting.roll`).

**Data files** (written by the script, all overridable by a datapack):

- `loot_table/gems/<level>`: a gem of any craftable effect, a gemmed armor piece or a gemmed weapon.
- `loot_table/inject/<vanilla path>`: one pool: the place's chance, then its level table or one of its found-only gems.
- `item_modifier/mob_gear` and `item_modifier/trial_chamber_gear`.

**Code:**

- Loot functions `bubbas_infused_gems:random_gem` and `socket_random_gems` (up to the free slots; `gear` armor / weapon / any); roll fields `prefer_harmful` and `perfect` (`GemRollSpec`).
- `GemLoot` adds one pool referencing the inject table to each listed vanilla table, and the gear modifier to `equipment/trial_chamber_melee` and `_ranged` (they nest the armor table, so a table-level modifier reaches every piece), through Fabric's `LootTableEvents.MODIFY`. Additive; tables loaded from vanilla's feature packs (such as the trade rebalance's chest tables) arrive as data-pack sources, so only Fabric-REPLACED tables are skipped.
- One mixin on `populateDefaultEquipmentSlots` of every class that chooses spawn equipment (Mob, Zombie, Drowned, ZombifiedPiglin, AbstractSkeleton, WitherSkeleton, Piglin, PiglinBrute, Pillager, Vindicator, Vex; overrides set weapons after or instead of Mob's armor) counts nesting depth and, when the outermost call returns, applies `mob_gear` to each armor and hand slot in an equipment loot context, rolled with the mob's own random (mobs placed by structure templates, such as mansion vindicators, spawn on world-gen threads, where the level's shared random crashes the game). Off the server thread (world generation) the roll waits: the mob is marked (attachment `pending_spawn_gems`, saved with it in the generating chunk) and rolls when it loads into the world (`ServerEntityEvents.ENTITY_LOAD`, server thread). Evaluating `mob_gear` there would run its structure check through `ServerChunkCache.getChunk` from the worker, which hands the call to the server thread and blocks until it runs: a stall, and a deadlock whenever the server thread waits on that worker. It also gives world-gen mobs the right structure answer, since their chunk is loaded by then. Test: `LootGameTest.worldGenSpawnGearWaitsForTheServerThread`. Piglins get their weapon in `finalizeSpawn` just before, so it is covered.
- Raids hand out weapons later, in `applyRaidBuffs` (a vindicator's axe; a pillager's enchanted crossbow), so `RaiderGearMixin` gems a weapon that call puts in hand.
- Mob gear drops with vanilla's equipment drop chances and keeps its gems (ominous trial mobs never drop theirs, as in vanilla). The worn system covers mobs as it does players.

### Report: hard areas and the Captain's Helm

`python3 tools/report.py gems hardAreas` (`InfusedGemsReports.hardAreas`): the structures the tag loaded, the mob gear rows and their chances, and the Captain's Helm's material next to netherite's and iron's.

<!-- report:gems-hard-areas -->
Structures whose mobs wear gems at the hard-area rate (`#bubbas_infused_gems:gem_hard_areas`, 12 loaded):

| Structure | In the game |
|---|---|
| minecraft:ancient_city | loaded |
| minecraft:bastion_remnant | loaded |
| minecraft:end_city | loaded |
| minecraft:mansion | loaded |
| minecraft:monument | loaded |
| minecraft:fortress | loaded |
| minecraft:pillager_outpost | loaded |
| bubbas_world_tweaks:deepsea_fortress | loaded |
| bubbas_reworked_mobs:monster_camp | loaded |
| bubbas_reworked_mobs:nether_outpost | loaded |
| bubbas_reworked_mobs:crypt_yard | loaded |
| bubbas_totems_artifacts:relic_vault | loaded |

Each armor piece and weapon a mob spawns with gets gems with this chance (the first matching row; `mob_gear.json`):

| Who | Gear | Chance per piece |
|---|---|---|
| {minecraft:location:{structures:#bubbas_infused_gems:gem_hard_areas}} | armor | 7% |
| {minecraft:location:{structures:#bubbas_infused_gems:gem_hard_areas}} | weapon | 7% |
| {minecraft:type_specific/raider:{has_raid:true}} | armor | 7% |
| {minecraft:type_specific/raider:{has_raid:true}} | weapon | 7% |
| {minecraft:type_specific/raider:{has_raid:true,is_captain:true}} | armor | 7% |
| {minecraft:type_specific/raider:{has_raid:true,is_captain:true}} | weapon | 7% |
| {minecraft:entity_type:minecraft:piglin} | armor | 1.5% |
| {minecraft:entity_type:minecraft:piglin} | weapon | 1.5% |
| every other mob | armor | 1% |
| every other mob | weapon | 1% |

A mob in full armor with a weapon (5 pieces) carries at least one gemmed piece 30.43% of the time in a hard area, 4.9% elsewhere (x6.21).

Gear factor of a helmet's gems (material x matching run, at most 1.0); "with chest": a chestplate of the same material beside it.

| Helmet | Material | Alone | With chest |
|---|---|---|---|
| Captain's Helm | netherite | 0.85 | 0.9 |
| Netherite Helmet | netherite | 0.85 | 0.9 |
| Iron Helmet | iron | 0.74 | 0.78 |
<!-- /report:gems-hard-areas -->
