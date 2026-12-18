<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: trading at cairns (owner, 2026-11-22; built)

Part of the [Reworked Mobs: endermen spec](README.md).

## Design (owner)

- **Endermen trade at their cairns.** Each cairn has **an obvious trade spot** as part of its design, where a player leaves something and the endermen answer with something they've gathered.
- **Like piglin bartering:** the return is random from a table, **sometimes good and sometimes weird as hell**.
- **They take anything at all:** a way to get rid of junk and maybe get something better back, or not.
- **Pure random:** what the player gives doesn't shape what comes back.
- **The trade spot uses our loot-on-display:** the item lies right on the ground, the way the Totem of the Beginning offering does (`display/LootDisplays`, `DisplayPlacement.GROUND`; `specs/undead/loot-displays.md`). Players otherwise can't place displays in survival (ops only), so this spot is the exception. The endermen's answer appears on the same spot.
- **Timing:** as soon as no player is nearby, an enderman comes, stares at the item for 2-4 s, takes it and vanishes (teleport particles and sound), then **returns shortly after** (4-10 s; owner: "return quicker") with the answer and leaves it on the pad.
- **Each cairn's pad sits in its own place** around it (owner).
- **Placing control:** **sneak + middle mouse button** lays the held item on the ground as a display; plain middle click stays vanilla's pick block. It works **anywhere** (owner), not just on trade pads, so survival players can set items down as decoration; picking one back up with an empty hand already works. Part of the shared loot-on-display system (`specs/undead/loot-displays.md`).

## Player-facing (as built; **(builder)** marks the builder's choices)

- **Every cairn has a trade pad** **(builder: design)**: a purpur block plinth one block above the ground, skirted by four end stone brick slabs, just outside the cairn's offerings.
  - The endermen build and repair it like the rest of the cairn.
  - Existing cairns get one too: their endermen add it, so a finished cairn counts as unfinished until the pad is in.
  - The direction and the distance (3-5 blocks past the cairn's reach) come from the cairn's seed.
- **Trading:**
  - The player lays any item on the plinth (sneak + middle click). Once no player is within 16 blocks, an enderman teleports in beside the pad and **stands staring at the item for 2-4 s**, then takes it: it vanishes with portal particles and the teleport sound.
  - **4-10 s later** an enderman teleports in beside the pad, holding its answer, and lays it on the plinth. An answer is one item from the trade table (owner, 2026-11-30); a pool another mod adds to the table (Totems & Artifacts' relic map shred, 10 %) comes with it and drops on the pad beside the laid answer.
  - The answer stays until picked up; it is never taken back as a new trade.
  - Something laid on the pad while the answer is on its way: the answer is laid beside the pad, and the new item is the next offer.
  - Hitting the staring enderman (or shooting it away) calls the trade off: it turns on the player, the item stays, and the endermen come again once nobody is near.
  - No trading while the cairn is warded.
- **The answer table (builder)**, `data/bubbas_reworked_mobs/loot_table/gameplay/enderman_trade.json` (a vanilla barter table, datapack-editable), weights out of 141:
  - **Good (about 43 %):** an ender pearl (10), a chorus fruit (8), an emerald (6), a bottle o' enchanting (6), an end rod (4), a popped chorus fruit (4), an enchanted book (3), a diamond (2), a golden apple (2), a name tag (2), a disc fragment (2), a nautilus shell (2), a shulker shell (1), an echo shard (1).
  - **Rare (owner, 2026-11-25: other ways to rare items):** a sniffer egg (2), and the rare music discs at 1 each: Pigstep, Otherside, Relic, Creator, Creator (Music Box) and Precipice (each about 0.7 %, any rare disc about 4 %).
  - **Weird:** a poppy (8), a dirt block (6), an end stone (5), a poisonous potato (5), a carved pumpkin (4), a dead bush (4), a bone (4), a string (4), and 3 each of a fermented spider eye, an ink sac, a glass bottle, a sea pickle, a snowball, a lily pad, a cactus, a brown mushroom, a clay ball, a feather, a rotten flesh and a flint. Also a pufferfish (2), TNT (1) and a cake (1).
- **Sneak + middle click** with an item in hand, aiming at a block, lays one of it on the ground as a display, anywhere: on top of the block aimed at, or in front of a side face, wherever there's a floor.
  - Plain middle click is still vanilla's pick block.
  - Works in survival and adventure where the player may use items there (spawn protection and adventure rules respected), within block reach.
  - In creative it lays a copy and keeps the stack.

## Player actions

The trade at a cairn (`CairnTrades`, checked every second for sites near players); the staring enderman's own row is in [the caretaker's mind](minds.md#player-actions).

| State | Lays an item on the pad | Stays within 16 blocks | Walks away past 16 | Takes the item back | Lays a second item while it's away | Hits or shoots the staring enderman | Wards the cairn | Dies, logs out, goes spectator | Goes creative |
|---|---|---|---|---|---|---|---|---|---|
| QUIET (no offer) | an offer: waits for quiet | waits | at the next check an enderman comes to stare: STARE | - | - | - | no trading | no one near counts as quiet | still counts as near (only spectators don't) |
| STARE (2-4 s) | (the pad holds one item) | no change: it keeps staring and takes the item on time | no change | the stare ends at the next check, nothing traded: QUIET | - | the stare breaks off: angry (E4), the item stays: QUIET | the stare breaks off at once: the enderman leaves TRADE and walks off as a caretaker, the next check drops the stare, the item stays: QUIET (no trading until the ward goes) | no change | no change |
| AWAY (answer due in 4-10 s) | (the item was taken) | no change: the answer comes anyway | no change | - | the answer is laid beside the pad; the second item is a new offer: QUIET | - | no checks; the answer comes once the ward goes | no change | no change |
| ANSWERED (answer on the pad) | can't: the pad holds the answer | it waits until picked up | same | picking the answer up: QUIET | - | - | no checks | no change | no change |

## How it's built

- **Pad:** `CairnDesign.buildTradePad`, run last with its own random stream, so cairns' forms and offerings don't depend on it.
  - The stream is `XoroshiroRandomSource(seed ^ PAD_SALT)`, which mixes the seed, so nearby small seeds (the test world's 11, 22, 33) still get pads in different places.
  - It starts at a random ring (3, 4 or 5 past the reach) and tries 16 angles from a random start, then the other rings, on flat ground (the centre and its four neighbours at the same height, within 1 of the origin's), clear of every design block.
  - The position comes out as `CairnDesign.designed(...)` → `Designed(blocks, tradeSpot)`; `CairnSite.tradeSpot()` returns it. `CairnDesign.design(...)` is unchanged for its other callers.
- **Trades:** `enderman/CairnTrades`.
  - Saved level attachment `bubbas_reworked_mobs:cairn_trades`: a map from site origin to the answer's due time, or "answered".
  - Ticked every 20 ticks for sites near players (`CairnSites.nearPlayers`), not on the game test server.
  - "No player near" is `getNearestPlayer(..., EntitySelector.NO_SPECTATORS)` within 16.
  - **The stare:** the first check that finds an item with nobody near spawns a "taker" enderman (`NaturalSpawns.create`, a cairn spawn homed on the site) on a spawn cell 2 out from the pad, arriving turned to the item (vanilla's `Entity.lookAt`). It carries the entity tag `bubbas_reworked_mobs.trade_taker` and its mind is in state TRADE ([the caretaker's mind](minds.md)): its job goal holds it still and keeps its gaze on the item through the look control; it is busy, so eye contact doesn't anger it (E4); it breaks off when it is angry (hit), rides something, or ends up more than 4 blocks from the pad (shot and teleported, pushed), and its own limit is 6 s. The take time is saved in the level attachment `bubbas_reworked_mobs:cairn_trade_stares`. When the time comes and a taker still stares, it is discarded with portal particles and the item is taken (`LootDisplays.takeForMob`). If none still stares, or the item is gone (a player took it back), nothing is traded, the stare is cleared (a broken-off taker loses its tag and is an ordinary caretaker), and the item waits for the next quiet check. With no spawn cell free, or on Peaceful (`NaturalSpawns.create` follows vanilla's `EntityType.canSpawn`, so no monster is made only to be despawned a tick later), the item is taken at once.
  - **The answer:** a courier enderman (`NaturalSpawns.create`) on a spawn cell 2 out from the pad, marked as a cairn spawn with the site as home, holds the rolled item in its main hand and lays one of it with `HandPlacing.lay`, the same path players use (owner: "the enderman should place it using our place-item mod mechanism"); the rest of a stack (two of three pearls) and every further stack the roll gave (a pool another mod added to the table) drop on the pad as items (`CairnTrades.handOver`). With no spawn cell free, or on Peaceful, the item is laid without a courier. A courier is an ordinary despawnable caretaker once it has laid the answer (not persistent: its hand is empty, and endermen here persist only riding or leashed). When the answer is due and something lies on the pad (a player laid a second item while waiting), it is laid on the nearest free floor round the pad instead (`BlockPos.withinBoxByManhattanDistance`, 2 out, 1 up or down), or dropped as an item with nowhere to lay it, and what lies on the pad is a new offer.
  - **States:** the trade is a site's saved timeline rather than a mob's mind, so it has no `Phases`: QUIET (no offer, or a player within 16: open-ended), STARE (until the saved take time), AWAY (until the saved answer time), ANSWERED (open-ended: the answer lies until picked up). `CairnTrades.Step` is what one check did, not a state.
  - The roll is `LootContextParamSets.PIGLIN_BARTER` with the enderman as `THIS_ENTITY` and keeps every stack the table gives (`CairnTrades.roll` returns a list; the courier holds the first); an empty roll gives a poppy. Checked by `CairnTradeGameTest.extendedTradeTableHandsOverEveryStack` (a two-pool test table: the first stack laid, the second dropped on the pad).
- **Laying:** `display/HandPlacing`, shared by players and mobs.
  - `lay(level, placer, target, stack)` splits one item off, places a `GROUND` display facing the placer, plays the item-frame add sound and emits a `BLOCK_PLACE` game event.
  - `canLayAt`: air or still water, over a floor that holds a display.
  - Players: client mixin `LayItemPickMixin` on `Minecraft.pickBlockOrEntity` (sneaking, item in hand, a block aimed at) sends the C2S payload `bubbas_reworked_mobs:lay_item`. The server checks block reach, `mayInteract` and `mayUseItemAt`.
- **Tuning (`EndermanTuning`):** `TRADE_CHECK_TICKS` 20, `TRADE_QUIET_RANGE` 16, `TRADE_STARE_MIN_TICKS` 40, `TRADE_STARE_SPREAD_TICKS` 40 (a 2-4 s stare), `TRADE_RETURN_MIN_TICKS` 80, `TRADE_RETURN_SPREAD_TICKS` 120 (back in 4-10 s).
- **Pad moves:** when the pad's random stream changed, existing cairns' pads moved: their endermen build the new pad, and the old one stays as decoration.
