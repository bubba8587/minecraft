<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: milestone test objectives

Part of the [Bubba's Totems & Artifacts spec](README.md).

Test-lite (`specs/quality.md`, "Test suites").

- **Run:** `./gradlew :bubbas_totems_artifacts:build` (core); `./gradlew :bubbas_totems_artifacts:build -PmilestoneTests` for every test. The game runs with every mod this one requires (Reworked Mobs, Reworked Beacons, Infused Gems, World Tweaks; B22 oneModSet), so every sleeper and beacon test is real.

## Core (`BubbasTotemsArtifactsCoreGameTest`, 15, one per artifact or mechanic)

The bodies live in the milestone classes below and are called from the core class. The Totem of the Beginning has no core test: its statue and beacon pulse waits a full 60 s rhythm window (`BeginningAreaGameTest`, milestone).

- `sensesUndeadMobs`: the talisman senses undead mobs at 29/17/11 blocks.
- `heldTotemPulsesAndScaresMonsters`: a held Warding totem pulses onto the cooldown and scares a zombie away.
- `sneakPlacesStatueAndBreakingGivesTotemBack`: sneaking places a statue facing the player; breaking it drops the totem.
- `keepingKeepsEverythingOnce`: with keep_inventory off, a player with the totem in the backpack dies: no item or XP drops, one totem used, tagged; respawned with the dirt and 5 levels, tag gone; the next death drops.
- `gatheringPullsNearbyItems`: an armor stand holding it pulls a dirt item from 6 blocks; an item 12 blocks away stays.
- `fortificationStopsBlockDamage`: a TNT-type blast inside a 5x3x5 dirt cube next to a holder breaks nothing.
- `growthSpeedsUpCrops`: 40 boosted ticks in the held box grow a 3x3 wheat patch; one outside the box doesn't grow.
- `seekingFindsAndRemembers`: a biome search finds the test world's biome at least 128 blocks away, not above the ground, and, skipping that spot, at least 384 from it; arriving records the find and the next target is never the biome underfoot; after the saved biomes of the found spot's chunk are repainted with /fillbiome, the search passes that chunk over; the memory keeps only the newest 32.
- `endLandingRules` (body in `BeginningEndGameTest`): top face, side with room, side without room → floor in front, slab top, fire on top → nowhere, bottom face → floor under it, miss → nowhere.
- `herdingPastureKeepsLivestockIn`: a cow is blocked at the pasture edge, not inside; a zombie never.
- `clearSkiesKeepsRainOff`: an area column gets no precipitation while it rains; outside does.
- `clearSkiesEndsStorms`: a click on the statue ends the storm and spares the player; the totem's use ends it for 5 health, isn't used up and doesn't strike twice; a 4-layer beacon ends it in time.
- `northWindGustsGlidersOnly`: see [Totem of the North Wind](north-wind.md).
- `chiselCyclesRunesAndBreakingClearsThem` (also a picked rune: one click carves, a second blanks): see [the Chisel](chisel.md#tests).
- `runePanelOpensVaults` (body in `RelicMapsGameTest`): a small named vault's 2 x 2 tuff panel (the corners of a 3 x 3), at most 3 runes given and each right, the map's code equals the panel's; the vault is awake but shut with 3 right, and unlocks when a chisel click carves the 4th.
- `relicShredsCombineOnlySameNameAndSize`: shreds combine only with the same name and size, totals no more than the whole; 2x2 and 3x3; the recipe loads and is found for the inventory grid.

Second checks of the same artifacts, milestone (each with its own `@GameTest` in its class):

- `WardingGameTest.wardStopsSpawnsAndSendsMonstersOut`: a ward stops spawns and sends monsters out.
- `TotemsGameTest.seekingStatueTakesAMap`: an empty map goes into a Seeking statue and the statue holds it; a second is refused while it works. (The fill itself is milestone: `TotemsGameTest.seekingStatueFillsAMap`, the map pops out with over 90 % of its pixels drawn; its 24000-tick limit is generous because the fill waits on world generation of the map's area while the test server spins through ticks as fast as it can: about 5600 ticks in 17 s locally, about 340 ticks of real play.)
- `NewTotemsGameTest.gatheringRingFeedsASideHopper`: an item 6 blocks out ends up in a chest through a side hopper.
- `NewTotemsGameTest.statuesPulseTheirArea`: the Growth statue sets a `STATUE_RADIUS` area and the Herding statue a `HERDING_STATUE_RADIUS` one, nothing past radius + 2; Keeping none.
- Herding whistle: `NewTotemsGameTest.herdingWhistleCallsItsBoundMount` (core), `herdingWhistleBindsOnlyYourMounts`, `herdingWhistleFarMountLandsBehind`, `herdingWhistleHitMountStopsComing`, `herdingWhistleCamelWalksIn`, `herdingWhistleNautilusMeetsAtTheShore` (see [herding](herding.md#whistle)).
- `RelicMapsGameTest.vaultBuildsSealedWithPartwayStair`: every vault kind builds sealed (flood fill stays inside), iron door, the stair climbs 7 and (named) stops at stone, chests, stands, cushions, the pedestal prize the seed says.

## Milestone

- **`TotemsGameTest`:** keep_inventory on doesn't use the Keeping totem (`keepingNotUsedWithKeepInventory`); own fresh throws and never-pickup items aren't pulled, others' throws are (`gatheringSkipsOwnThrowsAndDisplays`); the same blast without a holder breaks blocks (`explosionWithoutTotemBreaksBlocks`); only blocks within 8 of the holder are spared (`fortificationOnlyNearTheHolder`); a real held Growth totem (armor stand, random_tick_speed 100, 400 ticks) beats vanilla (`heldGrowthOutpacesVanilla`); the stepped structure search is no further than vanilla /locate for every structure kind whose /locate answer is in the distance band (`seekingMatchesVanillaLocate`; none in the server test world, so the client test checks it in a world with structures); the ring walk covers every cell once (`seekingRingCoversEveryCell`); every totem's loot (`totemsAreFoundInLoot`: each loaded table, evoker included, holds the totem's entry at its tuned chance, read from the table's structure with `LootLook`, no rolling; the evoker table has no Warding entry and keeps its unconditional Totem of Undying); `totemsAreArtifacts` (every statue totem one per stack and not common; the talisman one per stack); old Reworked Mobs ids load as these items (`oldReworkedMobsIdsLoadAsTheseItems`).
- **`NewTotemsGameTest`:** `gatheringStatueRingsItemsForASideHopper` (an item in range is ringed and collected by a side hopper into a chest; a touching chest stays empty; an item beyond the radius is untouched); `growthPlantsDroppedSeeds` (a wheat seed is planted on farmland, exactly one); `growthNeedsRoomAround`; `growthNeverStacksPlants` (200 tries each: sugar cane, bamboo and cactus items never planted on top of their own kind; crops, saplings and flowers count as plants; an oak sapling is still planted on dirt); plus the bodies of the core ring, pasture, Clear Skies and statue-area tests.
- **`TotemsBeaconGameTest`:** `gatheringBeaconStartsTheRing`; `fortificationBeaconProtectsItsArea` (the area survives a blast); `growthBeaconSetsItsArea` (a 4-layer area has strength 4 and reaches 45 blocks); `payloadsAcceptTheirTotems` (each payload accepts only its own totem).
- **`BeginningEndGameTest`:** `endTeleportsWhereAimedWithCooldown` (real use: unsafe aim → FAIL, no cooldown, no move; aim at a block 10 away → there, cooldown on, not used up); `endHeldMakesEyeContactHarmless` (vanilla `isBeingStaredBy`: true without, false with the totem in the off hand); `beginningPulsesAndGoesOnCooldown` (SUCCESS, count stays 1, cooldown full). Not tested: outside the overworld (`Ripples.supported` covers it with the same check).
- **`BeginningAreaGameTest`:** `beginningBeaconRevertsAHole` and `beginningStatueRevertsAHole` (each source called at its real interval pulses once in a rhythm window and reverts some of a dug hole, between none and three times `BEGINNING_PULSE_CHANCE` of it; ore spots only get ore).
- **Reworked Mobs side** (`specs/endermen/README.md`): milestone `EndermanTotemsGameTest.rippleRestoresGroundButNotBuilds` (a hole fills with grass on stone, a dirt pillar goes, sand on the top layer turns to grass, a 3x3 pit with a plank floor keeps its air); milestone `EndermanTotemsGameTest.offeringLaidOncePerCairn` (laid once on display; a player takes it with an empty hand; never laid again, also after it's taken), `pulseOddsTerrainOverOre`, `pulseRepeatsAndBuilds`.
- **`NorthWindGameTest`:** see [Totem of the North Wind](north-wind.md).
- **`TotemStatueGameTest`:** sneak-place, facing, no place without sneaking; `wardingStatuePlacesWhileOnCooldown`; `endStatuePlacesWithoutTeleportingAndDropsItsTotem`; `everyStatueDropsItsTotemAndOldOnesLoadAsWarding` (every statue drops its own totem; statues saved before the `totem` property load as Warding).
- **`GraveTalismanGameTest`:** undead mobs and sleepers sensed at each level.
- **`WardingGameTest`:** the core warding checks; the pulse calms sleepers; the off-hand totem pulses and a backpack one doesn't; a full ward keeps sleepers asleep; a ward pushes back mobs that don't path; a zombie can't path into a ward; a ridden happy ghast is put back outside; `trappedInAnEnclosedWardItStillFights`; a pulse sends a piglin and a hoglin that are fighting the holder away (`pulseSendsFightingPiglinsAndHoglinsAway`); `everyMonsterHearsThePulseThroughWhatMovesIt` (every monster type: brain-driven ones get vanilla's retreat and never the flee goal, goal-driven ones the flee goal, an avoid target only where something moves the mob by it, and only the spec's listed types get nothing); a pulse stands a seated Boss Piglin up and he backs off (`pulseSendsTheBossPiglinOffHisThrone`), and a ward over his throne sends him out (`wardOverTheBossPiglinsThroneSendsHimOut`); a drowned dragging the holder lets go and backs off (`pulseMakesADraggingDrownedLetGo`), a giant spider waiting on its perch comes down, backs off and later heads back to its cocoon (`pulseBringsAPerchedGiantSpiderDown`, structure `tall_field`), a ward over a giant spider hauling a pig makes it drop the pig and walk out (`wardOverAGiantSpiderWithACatchSendsItOut`), and a summoning Wither Captain breaks off and backs off (`pulseBreaksAWitherCaptainsSummoning`).
- **`WardingBeaconGameTest`:** a totem beacon wards its range (1 layer: spawns only, 20 blocks; 4 layers: 50 blocks; sleeper sensitivity 0 under 4 layers, 1 under 1 layer).
- **`CryptWardsGameTest`:** `wardStatueKeepsNearSleepersAsleep` (a Warding statue keeps sleepers within `STATUE_RADIUS` asleep, not farther); `cryptStatuesStandInEveryWing` (crypt statues stand on every wing's spot facing the right way and never cut off part of a crypt; test structure `crypt_field`).
- **`RelicMapsGameTest`:**
  - A crafter combines two shreds.
  - Sites: same seed same sites, two seeds differ, 128 sites in unique chunks, in their distance bands, 20+ chunks apart; the structure set uses `relic_sites`; lookup by chunk.
  - A whole shred carried turns into a filled map whose X is on its name's site; /4 and /9 of one name lead to different places.
  - Loot (`lootTablesHoldRelics`): every `SHRED_LOOT` table holds the shred entry at its tuned chance (structure, no rolling); grand vault chests can hold every totem, and 10 seeded chests each hold 2+ shreds.
  - `cartographerSellsRelicMaps`: the apprentice and master cartographer tags hold the shred and map trades; prices; bought unnamed shreds each pick their own relic; the sold map points at its relic's site.
  - `pedestalHoldsStatueOrWeapon`: 400 seeds give both statues and weapons per kind; Beginning/End statues only in grand vaults; a built statue vault has the statue facing north and breaking it drops the totem; a built weapon vault shows an enchanted netherite (grand) or diamond weapon (point-down on a loot display); weapon vaults are also built split into two chunks meeting at the pedestal (catches a dropped display).
  - `puzzleEndToEnd` (small and grand): the rune puzzle as played: shreds crafted into a map, its code read off the map, the real vault structure placed at the map's X (`place structure`, its chunks loaded first), every panel cell chiselled by clicks (sneaking when backward is shorter) until it matches, the vault shut until the last click, then ejecting its whole loot. Checks the pre-carved count is in its size's range; prints the clicks and the loot (2 x 2 with none given: 31 clicks; 3 x 3 with 2 given: 55).
  - A noble crypt's vault: stair top just behind the far wall, the wall intact, the vault under the crypt and sealed.

## Client parts (`ClientTests` names; screenshots)

- `talisman`: the glow at each distance in hand and hotbar (vanilla husk, skeleton, zombie).
- `warding`: the Totem of Warding in the hotbar, its pulse ring and cooldown sweep in first and third person.
- `totems` (`TotemsClientGameTest`): every totem in the hotbar at 16x and 32x; Gathering before/pulling/after; the beacon ring (`totems-gathering-ring`, `-later`: items orbiting, one entering the side hopper) and the statue ring (`totems-gathering-statue-ring`); Seeking held facing its found structure (needle up) and turned 90 degrees (needle to the side), 16x and 32x, with the result checked against vanilla /locate in that world; the Beginning and the End in the hotbar and held in first person (`totems-hotbar`, `totems-held-beginning`, `totems-held-end`, and their `-32x`); `totems-beginning-pulse` (revert puffs on grass).
- `statues` (`StatuesClientGameTest`): all 11 statues in a row, close pairs and at night, each at 32x too.
- `northwind`: see [Totem of the North Wind](north-wind.md).
- `clearskies`: real clicks in a thunderstorm: lightning on the statue (`clearskies-statue`), then on the holder (`clearskies-held`).
- `relics` (`RelicsClientGameTest`): `relics-inventory(-32x)`, `relics-tooltip(-32x)`, `relics-map` (finished map in hand), `relics-vault-grand-door/-panel/-panel-solved/-panel-lit/-back/-side/-pedestal/-pedestal-close/-stair` (grand built with a weapon seed), `relics-vault-small-door/-panel/-panel-solved/-panel-lit/-pedestal/-pedestal-close` (statue seed), `relics-crypt-wall/-stair/-vault`.
- `crypts` (`CryptWardsClientGameTest`): `crypt-wards-family`, `-noble`, `-noble-west`, `-noble-east`.
- Reworked Mobs part `endermen` (real default-preset world, seed 20261116): a ripple dry run (`Ripples.dryRun`, changes nothing) at spawn and 40 blocks east of each of the three nearest cairns, radius 24: **0 changes on untouched ground at all four**. Control: after digging a 3x3x3 hole and stacking a 3-high dirt pillar at spawn it finds exactly 30 (9 air→grass, 18 air→dirt, 3 dirt→air). Printed as `[endermen] ripple dry run ...`.

## Objectives without a test yet

- A cow follows a player holding the Totem of Herding, and a goat (brain-driven) does too.
- Using Clear Skies in rain clears the weather and the totem isn't used up; in clear weather nothing happens.
- The client draws no rain over a Clear Skies area.
- XP leaves the Gathering ring for a nearby player.
- A player holding the Totem of the End in water takes damage and lands on dry ground (`endInWaterHurtsAndTeleportsOut`); an aimed teleport does no damage and never lands in water (`endLandingRules`, `endTeleportsWhereAimedWithCooldown`).
- A player holding the Totem of the End breaks a cairn block and no enderman turns on them.
- Ten Beginning pulses over a dug field bring back most terrain but far less ore, and never touch a build (partly covered by Reworked Mobs' `pulseOddsTerrainOverOre` and `pulseRepeatsAndBuilds`).
- A relic vault actually generating at its site in a real (non-flat) world (game test worlds are flat).
- A named vault on a steep slope (e.g. a mountain flank): no block of its stair or room is open to the sky; the stair's roof is at least 2 under the lowest ground over the footprint.
