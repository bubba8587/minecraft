# Audit: balance holes and performance risks (2026-11-29)

Found by reading the code; nothing here was measured or playtested (the audit wasn't allowed to run the game). These are owner calls or builder jobs, not obvious fixes, so nothing was changed.

## 1. A Totem of the Beginning in a beacon regrows ore by itself (resolved 2026-11-30: beacons and statues pulse every 60 s, the held totem's rhythm)

`specs/totems-artifacts/README.md` says ore farming is prevented by "the low ore chance, ore only ever into air, and the visible 60 s cooldown", and works it out as "about 80 minutes of standing and clicking per ore spot".

That holds for the hand-held totem. In a **beacon or as a statue** the same pulse runs **every 15 seconds with nobody there**, over the whole area, with the **same 1.2 % ore chance** (`beginning/BeginningAreas.pulse` passes `BEGINNING_PULSE_ORE_CHANCE`):

- every mined-out ore spot in range comes back about every 80 pulses x 15 s = **20 minutes, forever, with no input**;
- range is the beacon's: 21 to 51 blocks for a sky beacon, 61 to 151 for a paired one, and as far up and down as sideways (so a beacon at diamond level covers all of it);
- a statue does the same within 5 blocks.

So one beacon over a mined area is an automatic diamond (and every other ore) farm. Options: no ore in area pulses (ore chance 0 for beacons and statues), a much lower area ore chance, or accept it as the beacon's reward.

## 2. Large Totem of the Beginning beacons look expensive and mostly don't work (fixed 2026-11-30: the ripple asks in waves of 48 chunks nearest first under a per-tick block budget; a radius-170 pulse covers all 396 chunks in about 50 s, `EndermanTotemsGameTest.bigPulseCoversItsAreaWithinBudget`)

**Fixed 2026-11-30** (`EndermanTotemsGameTest.bigPulseCoversItsAreaWithinBudget`): the ripple asks for 48 chunks at a time and reads about 64,000 blocks a tick per level, the radius unchanged; a radius-170 pulse now covers all 396 chunks in ~50 s (before: 0 of 396, every chunk timed out). Both loading calls now use the non-loading form (`TerrainOracle` structure starts, `TraderPosts.nearest` from the spawner). Numbers: `specs/endermen/ripple-and-pulse.md`.

How it runs: each pulse is a "ripple" over a cylinder as wide as the beacon's area (`enderman/Ripples`), and for every column it needs the endermen's regenerated terrain for that chunk (`enderman/TerrainOracle`).

- The terrain cache holds **96 chunks** (`TERRAIN_CACHE_CHUNKS`) and is filled by **one background thread**. A paired beacon's area is 64 to about 360 chunks. The ripple asks for all of them at the start; the cache throws out chunks that are still being worked on and they get asked for again, so the worker thread never rests and most columns wait until they time out (30 s) and are skipped.
- Meanwhile the server thread reads up to a few hundred thousand blocks a tick for the columns that are ready, and does one entity search per column.
- A new pulse starts every 15 s, so this never ends while the beacon runs.

Sky beacons (at most 49 chunks) fit in the cache and should be fine. Suggested: cap the Beginning's beacon radius (say 48), or size the cache from the request and never evict chunks a running ripple still needs.

A related smaller thing (fixed 2026-11-30, reads loaded start chunks only and fetches others in the background; covered by the enderman suite): asking for a chunk's regenerated terrain reads the chunk's structure starts on the server thread with vanilla's loading call (`TerrainOracle.request` -> `StructureManager.startsForStructure`), which can load start chunks from disk synchronously. `CampSites.register` already uses the non-loading form.

Another one of the same kind (fixed 2026-11-30, `nearest(..., load = false)` from the spawner; `trader*` tests): every time the game tries to spawn a wandering trader and the player isn't near a village meeting point, `traderpost/TraderPosts.nearest` asks for the structure-start data of every grid cell within 96 blocks with the loading form of the call (`level.getChunk(..., STRUCTURE_STARTS, true)`), on the server thread. For a chunk that was never generated that means generating it up to that stage right there. It is rare (vanilla tries about once every 20 minutes per world) and one-off per chunk, so it is a short hitch at worst; the non-loading form would simply skip posts that aren't generated yet.

## 3. Things the owner already decided, with consequences worth knowing

No action needed unless these surprise you.

- **Cairn trades take anything** (owner: "they take anything at all"). A stack of dirt therefore buys rolls on a table with diamonds, golden apples, shulker shells, echo shards, sniffer eggs and six rare music discs, one roll roughly every 10 to 15 seconds whenever the player stands 16 blocks away. (Today every answer is a single item; see B1 in `audit-bugs-2026-11-29.md`.)
- **Caretaker endermen delete what they can't place.** They pick up loose player blocks near cairns at a 5 % chance and vanish with them; a ripple removes dirt, stone and sand standing above the original ground without drops. Chests and other block entities are never touched. All as specified.
- **Killed builder endermen drop the block they carry** (vanilla), and builders arrive carrying a cairn block made from nothing, so cairn blocks (end stone, purpur, TNT in some designs...) can be farmed by killing builders.
- **Orphaned cocoons** (already in the backlog): after a reload the giant spider forgets its cocoon. Worth adding to that entry: the cocooned animal is re-poisoned every second and cries on a timer forever until a player cuts it down.
- **A filled map in a Seeking statue draws the whole map**, which generates every chunk on it: up to 128 x 128 chunks for a fully zoomed-out map.
- **Parasitic has a hidden 30 to 90 s cooldown** (owner asked for one); it is the one place that goes against the "no hidden cooldowns" rule.
- **The Fabricator's debuffs hit players only**, which is an exception to "mobs and players are affected the same way".
- **Weaving gem hits place cobwebs** without checking the mob-griefing rule or whether the attacker may build there (adventure mode, spawn protection).

## 4. Hot paths that are fine today but worth knowing

Each of these runs for every mob or every block lookup, so a careless edit there costs the whole server:

- `mixin/PhasingCollisionMixin` (Reworked Mobs) wraps every block collision-shape lookup; it exits after an `instanceof` and, for players, one effect lookup.
- `mixin/CampMemberMixin`, `BoggedLurkMixin`, `MobDeactivatedMixin` run in every mob's AI step; each does one to three small lookups.
- Infused Gems' `WornEffects.gravity` runs for every living thing every tick (two or three effect lookups even with no gems).
- Reworked Mobs' fire ward (`undead/FireWard`): every fire-fearing monster with no target looks through about 1,200 blocks round it for a repelling block, twice a second.
- Reworked Mobs' creepers (`creeper/CreeperMind`): each one lists every living thing within 24 blocks five times a second. Fine while creepers are rare: the watcher spawner keeps them 48 blocks apart, and spawner creepers are plain vanilla ones that skip this.
- Reworked Mobs' spun webs (`spider/SpunWeb`): each web lists the living things inside its box every tick, now on the client as well.
- Totems' `WalkNodeEvaluatorMixin` asks wards and pastures about every path node; with no wards or pastures it is one map check.
- World Tweaks' `StructurePieceDeepseaMixin` adds a thread-local read to every block any structure places during world generation.
- World Tweaks' lava geyser check scans every chunk section with magma within 24 blocks of each player every 2 seconds; players standing together scan the same chunks once each.

Drawing (client side, found in the third pass; costs frames, not server time):

- **Sleeping undead** (`client/SleeperRenderer`): for every sleeper on screen, every frame, it builds a fresh mob render state and copies six item stacks into it. Fine for a crypt's dozen; a player-built hall of hundreds of sleepers or statues would feel it. The state could be kept per block entity and rebuilt only when the sleeper's gear changes.
- **Spun webs** (`client/SpunWebRenderer`): for every web on screen, every frame, it builds a text key and hashes all of the web's strands to look up its cached mesh. A giant's five webs are nothing; it only matters if many webs are in view. The key could be computed once when the web's strands sync.

## 5. Things that grow without limit (slowly)

- `camp/CampSites`: every camp and outpost ever seen is kept in one saved list and looped over once a second. Fine into the thousands.
- `enderman/CairnSites` and `factory/FabricatorSites`: one cached entry per explored region, never dropped while the server runs.
- Infused Gems: one small entry per player who ever owned Oozing slimes (`GemActions.SLIMES`), kept until the game closes.

## 6. Small world generation note

- The Nether outposts and the trader posts use the same placement salt (20261124) in their structure sets. Harmless today (different dimensions and spacings), but two structure sets in one dimension with the same salt and spacing would line up on the same chunks; give new sets their own number.
