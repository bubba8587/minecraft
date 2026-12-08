<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: running, redstone, the hidden spawner, the Warden, debuffs, office loot

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

## Running

**When it runs:**
- while a non-spectator player is within 64 of the pad (checked every second; a site stops 2 s after its last player leaves);
- only while the `spawner_blocks_work` game rule is on and not on Peaceful, like vanilla spawner blocks. The `spawn_mobs` and `spawn_monsters` rules don't stop it, so it runs in worlds with mob spawning off, such as the natural test world.

**One cycle:**
1. **Rest** (owner: "a much longer cooldown, not a constant stream, so people don't immediately know what it does"): lamps dark, a faint shimmer over the pad, nothing drops. Each second it wakes with a 1-in-60 chance (about a minute on average; B19: a chance, not a fixed cooldown). A site starts resting when a player arrives, and rests again after every firing. Forced sites (game tests, client shots) never rest.
2. **Drop:** at the start of each count the dripper drops its mob, with particles (purple tears, sculk soul) and a bloom sound at the tip.
   - A ward over the drop point (a Totem of Warding, e.g. in the floor beacon) stops the drops. The teleporter keeps running, and wards leave deactivated mobs alone (owner: "shut down spawn, not teleporter"; Totems & Artifacts asks `api/Fabricators.isDeactivated`; every ward reaches the check through `api/Endermen.keepOut`).
   - The dripper stops dropping while 12 deactivated mobs are on the deck (the pile cap).
3. **The mob falls** from just under the crying obsidian tip (head clear of it), about 7 blocks onto the pad, **deactivated**:
   - its whole server AI step is skipped: no goals, brain, navigation or look/move/jump control;
   - silent, head hanging (pitch 60), never hurt by the fall;
   - it can still be hit and pushed.
4. **Count:** the 8 **timer lamps** light one by one, one every **2 s**, with a sculk click rising in pitch. **Portal particles** over the pad thicken with the count, and run with nothing on the pad too.
5. **Lift:** with all 8 lit, everything on the pad (5 x 5, 3 high; not spectators, not the Warden, nothing in `#bubbas_reworked_mobs:fabricator_ignores`) gets **Levitation I for 1.5 s**, with a beacon hum. After 1 s it **fires** and the lamps go dark.
6. **Where they go:**
   - **A deactivated mob** goes to a **surface spot within 96 blocks sideways**: at least 16 above the pad, the top block of a loaded, ticking column, passing vanilla's natural-spawn rules for that mob (placement and light: dark ground, so in practice at night), no player within 24, room to stand. 24 tries.
   - **No dark surface (daytime; owner: "send to dark spots"):** it goes to a dark spot under the surface in the same columns, still at least 16 above the pad (a cave, an overhang). Each tried column is scanned down from the surface for air over a solid block that passes the same spawn and player rules (`FabricatorMobs.darkSpotForMob`, 24 columns). Only with no spot at all does it stay on the pad for the next count. Undead waiting on the deck are underground, so they don't burn.
   - **A player** (or any other living thing) who hopped on rides up to a surface spot with standing room, any time of day, with no darkness rule: an escape route.
7. **Departure and arrival effects** (owner: the first version was "underwhelming"): a dense portal cloud over the body, a ring of reverse-portal particles blown out along the ground, witch sparkle and sculk souls, 24 end-rod streaks shooting up toward the dripper (16 falling in on arrival), the enderman teleport sound pitched low and a high beacon-off sound.
8. **Waking:** the arrived mob lies limp for **2 s** in a column of portal particles, then **wakes**. It was made with the `TRIGGERED` spawn reason, so `MobFinalizeSpawnMixin` leaves it reworked (watcher creeper, caretaker enderman, reworked undead).

**Rate:** about one mob per 77 s while a player is near (a minute's rest on average plus the 17 s count and lift).

## Redstone (F2): powered = stopped

Like a locked hopper.
- The control is the pad's **lodestone**: power it (a lever, a torch beside it, a redstone block under it). The count doesn't run and the lamps stay dark.
- The dripper keeps dropping at the resting chance (1 in 60 a second), so mobs **pile up deactivated on the deck, up to 12**.
- Deactivated mobs are **persistent** while deactivated (a pile stays when the player steps away) and lose that when they wake.

## The hidden spawner (F6)

Checked every half second while the site runs. When it's gone:
- the Fabricator is **stopped for good** (saved);
- the lamps go dark;
- everything deactivated on the deck **wakes up there**;
- the dripper shrieks with a burst of sculk soul.

The Warden and the debuffs carry on.

## The Warden (F8)

- One per Fabricator, spawned the first time it runs on a difficulty above Peaceful, in its office window. Persistent; it carries its Fabricator's origin (`fabricator_warden_home`). On Peaceful none is spawned and none is marked spawned, so it comes once the difficulty allows; a Warden Peaceful takes away (vanilla despawns monsters there) is unmarked and comes back the same way. Killed, it's never respawned.
- **Passive** means no AI at all: it can't move, dig or hear vibrations (vanilla Wardens with no AI hear nothing, so its own jukebox and the dropped mobs don't stir it). It watches the pad, or whatever stands on it (re-aimed each second): every tick the site runs vanilla's look control for it (`Fabricators.turnWardens`), so its head turns at most 10° a tick and its body follows as a standing mob's does.
- It **wakes** when a survival or adventure player:
  - **goes for the machine or a beacon without sneaking:** within 6 of the hidden spawner, 5 of the ceiling beacon, 4 of the floor beacon, or up in the roof (9+ above the deck, within 16 of the pad sideways);
  - **breaks a block in that zone** (even sneaking; heard from every site within 64, whether its count has started yet or not, so a player who just logged in beside it is heard too);
  - **hits it**.
- Awake, it has its AI back and anger 100 at that player (angry is 80): a vanilla Warden, except that it **never digs away**. Where vanilla's would (a minute, `DIG_COOLDOWN` 1200 ticks, with nothing heard or smelled, near players or not), it plays the dig, then stands passive again in its office window, facing out, with an emerge sound and a puff of sculk souls (`WardenDigHomeMixin` on `Digging.stop`, `Fabricators.digHome`). Its memories are cleared; it wakes again by the rules above.
- Wardens don't hear a Fabricator office's jukebox (`WardenJukeboxMixin`), so a woken one isn't drawn back to the office by the music.

## Not vanilla, and why

- **Arrival spots** (`FabricatorMobs.column`, used by `surfaceForMob` and `surfaceForRider`) are random columns on a ring 8 to `SURFACE_RANGE` blocks round the pad, on the surface: they are where a teleport lands (a dropped mob rising to the surface, a rider thrown off the pad), not a place a mob walks to, so vanilla's `LandRandomPos`/`DefaultRandomPos` (round the mob, within pathing reach) don't fit; vanilla's own teleports (the enderman's, chorus fruit) pick random offsets the same way. (lint `random-spot`)

## Debuffs (F7) and the beacons

- The pair is a real Reworked Beacons pair (a required mod; B22 oneModSet); its area is a 2-layer pair's: **90 sideways**, 10 past both pyramids.
- The floor beacon holds a real **perfect Mining Fatigue gem with a Slowness bonus** (Base Power VI, capped to III by the 2-layer pyramid), placed the first time the Fabricator runs (`FabricatorLink.placeHeart`, through `api/BeaconSlots.setItem`). It is built by name (`FabricatorLink.BEACON_GEM`) and marked as a Fabricator Heart (the same custom-data mark), so it counts as one for Change of Heart and Under New Management (B22). Our payload (`compat/FabricatorBeaconPayload`, priority 10, ahead of Infused Gems') accepts it, and hands colour, power, required levels, description and the effects to the next payload that accepts the stack, Infused Gems' gem payload, which gives the gem's effects to everything in the area (B18). Take it out or break the beacon and that ends.
- If the gem ever fails to parse, the beacon gets a **Fabricator Heart** instead (an echo shard, named, marked with custom data). With no other payload accepting it, our payload gives players in its area **Mining Fatigue III, Weakness I, Slowness I** (`Fabricators.applyDebuffs`, ambient particles). Either kind works in any beacon, so a player can make a debuff beacon with it (taking over); in a beacon that isn't one of a Fabricator's own two, the payload awards Under New Management (event `beacon_payload_heart`) to the players in its area.

## Office loot

`loot_table/chests/fabricator_office`, in the 3 archive chests:
- **paperwork, 3-5 rolls:** paper, books, a book and quill, gray candles, redstone, sculk, disc fragment 5;
- **valuables, 2-4 rolls:** diamonds 1-4, emeralds 2-6, gold 2-6, iron 3-8, echo shards 2-4, experience bottles 3-8;
- **one treasure, always** (weights): Swift Sneak book (5), level 30-39 enchanted book (4), diamond chestplate, leggings, sword or pickaxe (3 each), enchanted golden apple, totem of undying, netherite upgrade template, recovery compass, ward trim (2 each), silence trim (1), disc 13 (2), disc 11 (1), Otherside (1).

**Spare parts (owner):** the same table has a **1-in-3** pool of a harmful Infused Gems gem: Mining Fatigue 3 / Slowness 2 / Weakness 2 (weights) at Base Power III tier 2, or 1 the beacon's own perfect Mining Fatigue gem.
- The pool's chance uses 26.3's form, `"condition": {"type": "minecraft:random_chance", "chance": 0.3333}`. The pre-26.x `"conditions"` list is ignored by 26.3 (the pool would roll every time); `lootFilesUseCurrentKeys` guards against it.

Office chests hold **no** Fabricator Explorer Map (owner); the map is only sold by cartographers (`specs/monster-camps/placement-and-maps.md#maps-owner`).

## Builder's choices (mechanics)

1. **Powered stops the teleporter** (like a hopper). The lodestone is the input.
2. **Starting numbers:** a rest of about a minute (1 in 60 a second), then a 17 s count; pile cap 12; 2 s wake; 96-block reach.
3. **Placement:** 150 blocks from the city, deck at -50. The tunnel cuts into the city's outer ring; the doorway 96 from the city's centre is a guess at where the city's edge is. The first real one looks right in screenshots (a deepslate city wall beside the door), but the owner should walk one.
4. **Two-layer pyramids**, so an Infused Gems beacon gem isn't stuck at Base Power I: 68 iron blocks per Fabricator.
5. **Dropped mobs and the sculk:** falls are vibrations, so deck sensors twitch. Shriekers only answer players; the passive Warden hears nothing.
6. **Natural Fabricators generate only in new chunks.** In an existing world, Fabricators appear beside cities whose surroundings haven't generated yet.
7. **Set-up timing:** office chests get their loot when worldgen places them; the Warden, the beacon item and the jukebox disc are set up the first time a player comes near.
8. **Creative players** neither wake the Warden nor get debuffs. Spectators don't make it run.
