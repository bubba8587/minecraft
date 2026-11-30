# Audit: bugs found by reading the code (2026-11-29)

From a read-through of the mods' source (no tests or game runs were allowed in this audit; fixes were compiled only). Each item says what happens for a player, where it is, and how sure the finding is. "Fixed" items are already committed on `develop` (commits `ba915dbf`, `07590722` and the audit commits after them); everything else is open.

**Verified 2026-11-30:** the fixes below pass the Reworked Mobs (328), Infused Gems (80), World Tweaks (59) and Totems & Artifacts with Reworked Mobs (79) milestone suites; the only failures were known side-by-side flakes and the Boss Piglin ward test (flaky alone too, `specs/quality.md`).

**Before anyone pushes (as written at the time):** none of the fixes has been run. Someone who may test should run the Reworked Mobs, Totems & Artifacts, Infused Gems and World Tweaks suites (`./gradlew :<mod>:build -PmilestoneTests`, and Totems with `-PwithMobs -PrerunGametests`), plus the `webs`, `drowned` and `spiders` client parts, since items 7 and 9 change what a player feels.

## Fixed in this audit (compiled, not tested)

1. **Totems & Artifacts: every monster a ward ever scared stayed in memory for good.** `warding/WardFleeGoal` kept a map from mob to its flee goal, and the goal pointed back at the mob, so the "weak" map could never let go. In single player the old world also stayed in memory after leaving it. The flee goal is now looked up in the mob's own goal list; no map.
2. **Totems & Artifacts: gathering rings kept a closed world in memory** (the ring's item list points at the world). Rings are now cleared when the server stops. Also: a full ring no longer searches for more items.
3. **Reworked Mobs: the endermen's "how the land generated" cache kept a closed world in memory.** `enderman/TerrainOracle` chunks point at the world they were made for, and nothing ever cleared the cache (`TerrainOracle.clear` existed but was never called; the mod had no server-stop hook at all). It and running ripples are now cleared when the server stops.
4. **Infused Gems: the enchanting tooltip for an Infused Gem said "1/2/3 Enchantment Levels"** while the game takes the full cost shown on the button (the spec says the full cost is paid). The tooltip now shows the cost actually paid (`client/mixin/EnchantmentScreenMixin`).
5. **Reworked Mobs: the ward/sleep-area lookup** (`world/LapsingAreas.contains`) built a new list on every call; it is called for every block the endermen and ripples look at while any ward exists. Now it loops in place.
6. **Reworked Mobs: a drowned saved while lurking came back floating.** Lurking switches its gravity off, and the game saves that, but its "I'm lurking" state isn't saved, so after a reload it hung in the water (or walked on air to its next spot) until it happened to lurk and leave again. Gravity is now switched back on when a non-vanilla drowned loads (`mixin/DrownedMixin`).
7. **Reworked Mobs: spun spider webs (the strand webs between trees and in cave nests) never slowed players, only mobs.** The slowing ran on the server only, and a player's movement is worked out on the player's own game. It now runs on both sides, the way a cobweb block does (`spider/SpunWeb.tick`). The existing test `websSlowAndCut` only checks "touching", so it could not have caught this; a client test that walks a player through a strand would.
8. **Reworked Mobs crypts and Totems relic vaults: decorations could differ either side of a chunk border.** A chest's loot seed was only drawn in the chunk that holds the chest, so every random choice after it (candles, cobwebs, hall sleepers, the vault's cushions and stands) went a different way in the other chunks of the same room. The seed is now drawn in every chunk (`grave/CryptYardPiece`, `relic/RelicVaultPiece`). New chunks only; existing worlds don't change.
9. **Reworked Mobs: the push a player gets when a grip breaks never reached the player.** A drowned letting go lifts its victim a little, a nest spider and a giant spider shove theirs off, and a cut cocoon sets its victim down gently. The server set that movement but used the flag that tells only the *other* players about it (`needsSync`), or no flag, and a player's movement runs on their own game. Mobs got the push; players didn't. All four now use the flag vanilla uses for knockback (`syncVelocity`): `drowned/DrownedMind.release`, `spider/NestSpider`, `spider/GiantSpider.letGo`, `spider/SilkCocoon`.

Items 7 and 9 are the same family: something the server does to a player's movement that only works for mobs. The other places that move players from the server were checked and are right (gem Wind Burst and Oozing bounces, the ward barrier on ridden mobs, End teleports, geyser lift, which runs on the player's own game).

A milestone test objective for 1-3 worth adding to the specs: "after the server stops, none of the mods' static caches hold a level or an entity".

## Bugs B1 to B9 (all fixed or resolved by 2026-11-30; B3 mostly)

### B1. Cairn trades always hand back one item (Reworked Mobs) — resolved 2026-11-30: one item is right (owner); the table and spec now say so

The trade table and `specs/endermen/README.md` promise stacks (ender pearls 1-3, chorus fruit 2-6, emeralds 1-3, bottles o' enchanting 1-4, end rods 1-2, dirt 1-4, string 1-3...). The answer is laid on the pad with `HandPlacing.lay`, which takes exactly one item (`stack.split(1)`), and a loot display holds one item anyway (`LootDisplayBlockEntity.setItem`). The rest stays in the courier enderman's hand and is lost with it.

- Where: `enderman/CairnTrades.answer`, `display/HandPlacing.lay`.
- Owner's call between two easy fixes: make every table entry a single item (and fix the spec), or drop the extra items beside the pad as normal item entities.

### B2. Totem of Growth in a big beacon only works on one side of its area (Totems & Artifacts) — fixed 2026-11-30 (`TotemsGameTest.growthOverCapReachesFarCorner`: over the cap every section is thinned by the same share)

`growth/Growth.boost` stops after 2,048 samples a tick (`GROWTH_MAX_SAMPLES_PER_TICK`) and walks chunks in a fixed order (west to east, north to south). A 4-layer sky beacon needs roughly 2,700 samples a tick and a paired beacon up to about 13,000, so the chunks at the end of the order (east and south) never get a boost.

- Fix idea: count the eligible chunk sections first, and when the total is over the cap, thin every section by the same share (or start at a random chunk each tick).

### B3. A Totem of Gathering ring left items that never despawned (Totems & Artifacts) — mostly fixed

Items pulled into a ring are given unlimited lifetime and no gravity. When the ring ended, gravity came back but the lifetime didn't, so those items lay there forever. Now an item released from a ring gets vanilla's extended lifetime (10 minutes) instead (`gathering/GatheringRing.release`). Compiled, not tested.

Still open: if the items' chunk unloads while they hang in the ring and the beacon or statue is then removed, they keep floating and never despawn (no gravity and the unlimited lifetime are saved with them, and nothing owns them any more).

### B4. A Scuttler Golem could lose its barrel at the top of the world (World Tweaks) — fixed

`ScuttlerGolem.setDown` cleared the carried barrel even when the barrel block didn't appear (a drop-off at the build limit: the "air above" check passes but nothing can be placed there), so the barrel and everything in it were gone. It now keeps the barrel and waits, as it does when the spot is taken. Compiled, not tested.

### B5. Best Slow Falling gem set falls faster with a Slow Falling potion (Infused Gems) — fixed and tested

Fixed 2026-11-30 with its siblings (Dolphin's Grace swam at the potion's speed the same way; Hero of the Village, Night Vision and Conduit Power read the same reduced value): hooks where vanilla's effect sets the result outright compare the gems' whole strength (`GemValues.whole`). Test `GemVsPotionGameTest.aGemStrongerThanThePotionKeepsWinningWithItOn`. Original finding:

Worn gems are reduced by the vanilla effect of the same kind ("the stronger applies"). A perfect Slow Falling set (strength 1.8) falls slower than the potion; drinking the potion on top makes the wearer fall at the potion's (faster) speed. `effect/WornEffects.gravity` uses `GemValues.value`, which subtracts the potion's share.

### B6. Spectral arrows from a gem bow carry no gem hit (Infused Gems) — fixed and tested

Fixed 2026-11-30: the hit is attached where every arrow item meets its weapon (the `AbstractArrow` constructor with `firedFromWeapon`) and applied in `AbstractArrow.onHitEntity`. Test `GemEffectsGameTest.everyArrowFromAGemWeaponCarriesTheHit` (spectral from a bow, spectral and plain from a crossbow). Original finding:

`mixin/ArrowItemMixin` hooks `ArrowItem.createArrow`; `SpectralArrowItem` overrides that method and makes its own arrow class, so nothing is attached. Tipped and plain arrows work.

### B7. Ender gem armor teleported wearers who can't be hurt (Infused Gems) — fixed and tested (`TopEndGameTest.perfectEnderNeverBlinksTheUnhurtable`)

The blink runs at the very start of `hurtServer`, before the game's own "can't be hurt" checks, so a creative player (or anything invulnerable) wearing Ender gems was still teleported by arrows. The blink now skips wearers the hit couldn't hurt (`mixin/LivingEntityMixin`). Compiled, not tested.

### B8. Small ones

- **Camps:** `CampRoster.one` takes a jockey zombie off its chicken but leaves the chicken behind (patrols remove it). Fixed 2026-11-30: `CampRoster.finalizeGrownOnFoot`.
- **Cairn trades:** the staring enderman has no AI; if the cairn is warded mid-stare it stays frozen until the ward ends (`CairnTrades.step` returns early while warded). Fixed 2026-11-30: it stood still for its 8 s TRADE limit, not the whole ward; now the mind drops TRADE the tick its pad is warded and the check ends the stare (`CairnTradeGameTest.aWardEndsTheStare`).
- **Scuttler Golem:** reloaded while sinking, the client shows it fully sunk (the phase start time isn't saved); cosmetic. Fixed 2026-11-30: time in the phase and the animation start are saved and resumed (`GolemActionGameTest.scuttlerResumesItsDigAfterAReload`).
- **Amethyst Golem:** jukeboxes placed before the mod was installed aren't known to it until re-placed (the jukebox point-of-interest is only recorded when a jukebox is placed). Fixed 2026-11-30: vanilla never rescans a valid POI section for a new type, so jukeboxes it doesn't list are added on chunk load (`GolemActionGameTest.amethystFindsAJukeboxFromBeforeTheMod`).
- **Relic vaults:** the pedestal weapon's loot is rolled once per chunk the vault touches (the chest part of this, which made cushions differ across a chunk border, is fixed above). Fixed 2026-11-30: the weapon has its own random from the vault's seed and is rolled only by the chunk that places it (`RelicMapsGameTest.vaultWeaponSameAcrossChunkSplitsTest`).
- **Boss Piglin:** when an outpost's roster resets, a living boss is only looked for within 32 blocks of the outpost and only in loaded chunks (`BossPiglin.of`). One that fled further (nothing keeps him near; he can waddle off cliffs) is not found, so a second boss is made on the throne: two bosses, two sets of loot. Fixed 2026-11-30: the outpost remembers its boss by UUID and last spot (`BossPiglinGameTest.oneBossWhenHeWanderedFar`).
- **Pillar creepers:** the block a creeper carries is only set down when it is killed. If it explodes, despawns far away, or leaves by day while carrying, the block is gone (one natural block; its dent stays). Fixed 2026-11-30: set down or dropped on every destroying removal (`CreeperPillarGameTest.carriedBlockOutlivesTheCreeper`).
- **Wither Captain:** a summoned Soulfire Blaze burns out when it can't find its captain, which also happens when only the captain's chunk has unloaded (the blaze is a few blocks over the border). Fixed 2026-11-30: it burns out only when the captain is found dead or surely gone (`CaptainGameTest.summonedBlazeKeepsBurningWhileItsCaptainIsUnloaded`).
- **Giant spider:** `leavePerch` asks for a block's shape at the wrong position (the column top, not the block being tested). Harmless for full blocks; only matters under odd shapes. (Fixed 2026-11-30: the position was already right since the Phases rewrite, but it landed at the block's top edge whatever its shape; it now lands on the shape's top. `GiantSpiderGameTest.groundUnderAPerchIsTheTopOfOddShapes`.)
- **Herding:** where two pastures overlap, whichever the game happens to list first decides, so the fence line can differ between restarts. Fixed 2026-11-30: the nearest pasture holding the animal decides, ties by box corners (`NewTotemsGameTest.herdingOverlapGoesToNearerPasture`).
- **Fabricator Warden:** spawned once ever; a Fabricator first visited in Peaceful never gets one. And a woken Warden is only kept from digging away while a player stays within 64 blocks of the pad: step back for a minute and it leaves for good. (Fixed 2026-11-30: no Warden and no mark on Peaceful, and one Peaceful removes is unmarked; where it would dig away it goes back to its window passive. `MobFactoryGameTest.wardenWaitsForADifficultyThatAllowsIt`, `wokenWardenDigsHomeNotAway`.)
- **Giant spiders:** a giant that chases prey out of its 2 x 2 chunk territory into unloaded land can lose its claim (the "owner missing" timer runs whenever the territory itself is loaded). (Fixed 2026-11-30: the timer counts only while the chunk it was last seen in is loaded without it. `SpiderTerritoryGameTest.aGiantInUnloadedLandKeepsItsClaim`.)
- **Woken strays in powder snow (Reworked Mobs):** the woken stray is built on the skeleton class, and a skeleton standing in powder snow "freezes" into a vanilla stray after a few seconds. So a woken stray (40 health, slow, our combat rules) that walks into powder snow is swapped for a plain vanilla stray. Vanilla's own stray is immune to this (`immuneTo(BlockTags.STRAY_IMMUNE_TO)`); ours isn't. Snowy crypt yards are exactly where powder snow turns up. Sure of the cause from reading the entity type; not seen in play. Fixed 2026-11-30: `SkeletonFreezeMixin` stops the freeze conversion for woken strays.
- **Relic shreds and the new camp dungeon chests (Totems & Artifacts)** (resolved 2026-11-30: hall, tower and skull chests 30 %, the hoards 40 %): relic map shreds are added to the camp's fire chest and top room chest (`RelicTuning.SHRED_LOOT`: `monster_camp`, `camp_room`) but not to the chests added with the camp dungeons on 2026-11-29: `camp_hall`, `camp_hoard`, `camp_hoard_lesser`, `camp_tower`, `camp_skull`. So the deeper and better defended a camp chest is, the less likely it holds a shred. The player page says "monster camp chests 30 %". Looks like a list that wasn't updated; owner call on the chances.

### B9. Cartographers sell relic shreds about twice as often as written (Totems & Artifacts) — resolved 2026-11-30: the owner keeps the real rate; page and spec now say it

The player page says "about 1 apprentice cartographer in 5" sells a relic map shred, and the spec works that out as 2 trades picked from 11 (18 %, or 22 % without Reworked Mobs). But seven of vanilla's eight apprentice trades are maps that only certain villager types sell (a plains villager can't sell the plains village map, and so on), and the game skips a trade the villager can't offer and draws again. A given villager really has only 3 or 4 vanilla trades to choose from, so the real odds are 2 in 4 or 5 (40 to 50 %) without Reworked Mobs and about 2 in 6 or 7 (around 30 %) with it. Read from `AbstractVillager.addOffersFromItemListingsWithoutDuplicates` and the trade files; not measured in game.

If 1 in 5 is what the owner wants: give the shred trade its own chance (`merchant_predicate` random chance, as the master's map trade already has). If the real rate is fine: change the page and `specs/totems-artifacts/README.md`. The master's "1 in 8" figure is right.

## Gem loss paths (answers an open question in `specs/effect-gems/README.md`) — fixed and tested

Fixed 2026-11-30 on the owner's default (hand them back like the grindstone): anvil, crafting grid and crafter (`specs/effect-gems/stations.md`); test `SocketingGameTest.combiningGearNeverDestroysGems`. Original finding:

The spec lists "how gems are lost, beyond popping out of broken gear" as open. From the code, gems are silently destroyed when:

- two socketed items are combined in an **anvil** (the sacrificed item's gems), and
- two damaged socketed items are repaired in the **crafting grid** (both items' gems).

The grindstone returns them, and breaking gear pops them out, as designed.

The player page `Socketing Gems` says "Gems are never lost", which these two paths contradict. Either the page changes or the two paths get the grindstone treatment (hand the gems back).

## What was and wasn't read

Read line by line: Extra Recipes, Reworked Mining, Reworked Beacons, Infused Gems, Totems & Artifacts, World Tweaks (server side), and all of Reworked Mobs' runtime code: every mixin; camps; endermen; the Ancient Fabricator; spiders (giant, nest, webs, cocoon, territories); loot displays and hand-placing; sleepers and the woken undead; loot grabbing; Soulfire and Phasing; bogged; drowned; creepers; the Boss Piglin and its zombified form; the Wither Captain and Soulfire Blazes; graveyards, wisps and the whole crypt yard builder; trader posts' runtime and placement; and the shared `world`, `spawn`, `sense`, `meter` packages. The item-holding parts (displays, sleepers, golems, beacons, gem stations) were checked specifically for ways to duplicate or lose items; apart from B1, B3, B4 and the gem loss paths above, none were found.

Checked for specific hazards only (entities spawned once per chunk, random numbers that depend on which chunk is being built, blocks written outside the chunk), not read shape by shape: the big world builders `CampPiece`, `CampDungeon`, `CairnDesign`, `FactoryDesign` and `TraderPostPiece`. None of those hazards were found in them. Also not read line by line: World Tweaks' client models and animations.

**Third pass (same day), read in full:** the world builders listed above (`CampPiece`, `CampDungeon`, `CairnDesign`, `CairnSite`, `TraderPostPiece`, the throne, the graveyard pieces, `FactoryDesign` and its faces, the Fabricator feature, the deep-sea fortress classes, the Nether outpost build, `RelicVaultPiece`): no new bugs. All client code (renderers, client mixins, screens); model shapes and animation maths were skimmed, not checked number by number. The leftover main packages (entry points, the API, registries, commands). All data files were checked by script (1159 loot tables, recipes and tags: every item, block, tag and nested table they name exists).

Still not done: nothing was run. Every finding here comes from reading. The game tests, tools, player docs and specs are covered in the hygiene report.
