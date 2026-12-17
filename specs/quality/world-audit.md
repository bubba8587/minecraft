<!-- dte:A2 -->
<!-- covers: mods/worldaudit/**, tools/world-audit.py -->
# World audit: every Bubba's mod on a real server, and a real source for everything

`python3 tools/world-audit.py` (about 8 minutes) builds every published mod, Stormie's Spiders and the internal `mods/worldaudit` (never published), starts a real Fabric dedicated server (the production launcher, Fabric API, a normal world at the natural world's seed, 4 GB), runs `/worldaudit run`, then summons each mob of ours in a loaded spot for 30 s, stops, and reads the whole server log. It answers "does it show up at least once in a real generated world", never how often (spawn rates, odds and rarity are the owner's to judge in play, CLAUDE.md "Some things are the owner's to play").

`python3 tools/world-audit.py --outposts` (about 2 minutes) counts instead every Nether outpost candidate chunk in 8 x 8 km round origin that gets an outpost, by size, with the first dozen positions (to look at with `tools/probe.py --dim minecraft:the_nether`).

Output: the summary on the console, and `build/worldaudit/report.json` (our items, enchantments, mobs, structures, blocks seen in the world, item variants, notes), `all-finds.json` (every item seen, vanilla's too, with up to 12 sources each) and `console.log`.

## What it does (`WorldAudit`, one job a server tick so loaded chunks can unload)

- **Structures:** every structure in the registry (ours: 3 instances; vanilla's: 1), located with vanilla's search in each dimension whose biomes it can use; a structure on a custom placement (relic vaults) is found by asking its placement chunk by chunk, as worldgen does. Each one's chunks (its start's box, up to 15 x 15) are generated in full and scanned: containers, vaults and brushable blocks (their loot tables), items already in containers, item frames and displays, mobs and their gear, and blocks of ours.
- **Plain ground:** 7 x 7 chunks at each dimension's spawn, the outer End and natural examples of several biomes (17 x 17 of Soul Sand Valley, with how much of it is that biome), scanned the same way; a bucket is used on the first source block of each of our fluids found.
- **A stand-in player** (Fabric's `FakePlayer`, added to the level) stands 10 s at every instance found of each camp, outpost, lair, crypt yard, trader post, fabricator and deep-sea fortress, so what comes when a player is near (rosters, the Boss Piglin, giants) comes; then everything near is recorded. In a real Nether fortress it runs vanilla's natural spawner 4000 times with the player 30 blocks off (captains come through our spawn rule there).
- **Wander's puzzle sites:** 41 x 41 chunks round spawn and 17 x 17 in each biome a ring or other site wants (plains, meadows, flower and birch forests, cherry groves, savannas, swamps, forests, taigas and more), generated to the features step; every site recorded on those chunks counted by kind, and any kind never found listed.
- **Natural spawns:** each possible biome's spawn list at a real spot of it, and every structure's spawn overrides.
- **Loot tables:** all of them (1580), each rolled with a full context of its kind (chests 3000 times, mob and gameplay tables 600, block tables 40 each with a pickaxe, a Silk Touch pickaxe and shears), our loot changes included. Each find is labelled by how the world reaches the table: a container in a named structure, a mob drop (seen, spawns naturally, or not seen), a block drop, a gameplay table, or "a table not seen on a real container". Explorer maps skip their map search while rolling.
- **Trades:** every profession at every level 40 times (villager types in turn), the wandering trader and every other merchant 200 times.
- **Crafting:** every recipe followed from what was found plus every vanilla item, until nothing new comes. Special recipes with no display (gem infusion, relic shreds) are listed, not followed.

## Made by players, or spawned by our code

Things the world never places itself list how they come, what they need from the world (checked in the report) and the game test that proves the mechanism (`MADE` in `tools/world-audit.py`): infused gems (brewing), rope and swinging vines (loom), the four golems and the Glimmer, woken undead (sleepers wake), the zombified Boss Piglin, cocoons, the wanderers (vanilla's trader spawner), Soulfire Charges.

## Last run (2026-12-11, seed 20261122)

- Server: starts in about 12 s with all eight mods; 0 errors in the log, 0 warnings naming our mods.
- Structures: every one of ours found, 3 each (relic vaults through their placement).
- Items: all 63 of ours have a real source (spawn eggs aside). All six of our enchantments come on books from real chests: Fire Fishing, Soulflame, Soulfire Aspect and Soulguard from Nether outpost rooms, True Unbreaking from ancient cities, Parasitic from camp halls. Sleepers come from Silk Touch on real sleepers, the Soulfire Lava Bucket from a real Soul Sand Valley pool.
- Mobs: Wither Captains from vanilla's natural spawner in a real fortress (4 in 4000 tries); the Boss Piglin at 2 of 3 outposts visited (the third small, no throne); giants and cocoons at every lair; camp rosters at every camp; a Drover at a trader post; lava geysers by an outpost. Not met in the world: a woken stray (no snowy crypt among the three yards scanned; its waking is the test's).
- Wander sites: the general survey met 14 of the 20 kinds; mushroom and flower rings, dig patterns, standing stones, lily dives and rune monoliths are rare enough (one land try per 20 x 20 chunks, shared by 13 kinds) to need a targeted survey: `--sites=flower_forest:30` found 3 flower rings after the ring-first rule (0 before), `--sites=plains:30` 3 mushroom rings and standing stones.
- Nether outposts (`--outposts`): 78 in 8 x 8 km (31 small, 29 medium, 18 large) after their land clearing, 28 before.
