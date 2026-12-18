<!-- dte:C1,C6,B15,B17,B21,B22 -->
# Monster camps: haunted camps (the NG+ layer)

Part of the [Reworked Mobs: monster camps spec](README.md). Tied to The Beginning's Finality ([The Beginning](../totems-artifacts/the-beginning.md), "Finality & The 5th Bridge").

**Status: built.** The owner's design (2026-12-18): "Ghostly white effect mobs can also start spawning in any Camp: attempt to replace original banners with white ones with a pattern that's the ring + 4 spokes mimicking the Beginning layout. If those banners are able to be placed then they function just like before, have to break them again to clear the camp. New sound / particle effect, and the camp's Campfire has no effect on spawns."

## What the player sees

- **After Finality, every camp is haunted** (owner, 2026-12-18: "reset all of them, thematically"). It is the world's reset, not a roll: each camp turns once, the first time a player comes within 96 blocks of it after Finality (`AWAY_RANGE`, the same zone that reads a camp's banners and fire). Camps already near a player turn within a second of Finality; the rest as players reach them. This covers every monster camp (all overworld kinds), Nether outposts and pillager outposts.
- **A Nether outpost's Boss Piglin** sits off the roster: a boss still alive when his outpost turns stays flesh and blood (so a player never loses his loot to Finality); a boss seated after one was slain there (`CampSite.bossSlain`, set when the boss leaves the world for good, kept in the save) comes back ghostly like his roster, dropping nothing (`BossPiglins.seat`).
- **The banners:** each of the camp's banners becomes a white Beginning banner where it stands, keeping its rotation or wall facing. Where a banner once stood but was broken (a camp the player already cleared), a white one goes back up if the spot can still hold it (empty or replaceable, and the banner can stand there: `canSurvive`); a spot the player has built over keeps what is there. So a camp the player cleared before Finality comes back haunted, and must be cleared again (the owner's "have to break them again").
  - Where the banners stood is remembered from the moment the camp is first seen near a player (`CampSite.keys`, up to 16 spots). If no spot can take a banner, the camp stays cleared.
- **The ghostly roster:** the camp's normal roster, ghostly white (Reworked Mobs' `api/Ghostly`: drawn pale and see-through, lit from within, shedding white motes, bursting into white wisps and souls when it dies). A roster already out when the camp turns goes ghostly where it stands; a gone roster comes straight back, ghostly (the reset). Patrols from a haunted camp are ghostly too, their leader carrying the white banner.
- **Tougher, and they drop nothing** (owner, 2026-12-18): vanilla attribute modifiers on every haunted member (id `bubbas_reworked_mobs:haunted`), no loot, no gear, no experience, and no patrol map; only items a member picked up (a dead player's gear) drop back (`Mob.dropPreservedEquipment`).
- **The fire does nothing:** a lit campfire in a haunted camp's area no longer quiets it: the roster appears, the camp resets and its patrols ride out.
- **Clearing:** break every white banner, as before; the cleared cue plays and the camp stays clear for good (owner, 2026-12-18). Leave a banner standing and it refills haunted, by the camps' daily reset (1 in 3 a day while nobody is within 96 blocks).
- **Re-arming a cleared haunted camp** (builder's default): a banner put back (its kind's or a white one) re-arms it as for any camp, and it refills haunted, since haunting is the world's state after Finality.
- **The white banner as a key** (builder's default): after Finality the white banner counts as a key in any camp, so a player can carry one to re-arm a camp; before Finality it counts for nothing, so nothing changes.
- **Reward: Unending charge per ghost** (owner, 2026-12-18: "fill the bar per mob and not per camp clear"): each ghostly mob a player kills (any `api/Ghostly` mob but an Echo, so every haunted member) adds 4 to the Totem of Unending's charge bar the player carries (Totems & Artifacts: `EchoSpawner`, `UnendingCharge.add`, `EchoTuning.CHARGE_PER_CAMP_MOB`; [Echoes](../totems-artifacts/echoes.md) own the bar and its numbers). Reworked Mobs only marks the mob ghostly.

### Beats

| When | Sound | Particles |
|---|---|---|
| A camp turns haunted (and arms) | `block.beacon.activate` pitch 0.5 and `particle.soul_escape` pitch 0.6, volume 3 (heard about 48 blocks), at its centre | a ring of end rod glints rising 2 blocks out, white smoke |
| A haunted member appears (roster or patrol) | `particle.soul_escape` pitch 0.7 | a white puff: white smoke and end rod glints round it |
| Each second near a player | 1 in 12: `ambient.soul_sand_valley.additions` pitch 1.2, volume 1.5, at a random member (a whisper about every 12 s) | the ghostly motes (`api/Ghostly`, client side) |
| A haunted member dies | the ghostly burst's soul sound (`api/Ghostly`) | white wisps, ash and souls (`api/Ghostly`) |
| Its last banner goes | the camps' cleared cue (vault power-down, bell resonance, soul flames) | as every camp |

All vanilla sounds: no new sound event, so it needs no sound files.

## The banner

White field, then vanilla's loom patterns: **straight cross gray, roundel (`circle`) gray, flower charge white** (`HauntedCampRules.LAYERS`). The cross makes four spokes; the roundel joins them into a hub; the white flower charge hollows the hub into a ring and cuts a thin white gap between ring and spokes, like The Beginning's bridges broken before the plaza. Of the candidates tried (cross with a lozenge and roundel, a plain cross and roundel, light gray versions), this is the only one that reads as a ring rather than a disc; gray rather than light gray so it reads at a distance, as every camp banner must. The Beginning's layout is fixed, not seeded (`BeginningIsles`), so the banner is the same in every world. A player can make it in a loom (the flower charge needs the Flower Charge pattern item, an oxeye daisy and paper).

## Numbers (`CampTuning`, next to the camps' own)

| | Normal member | Haunted member | Leader (normal) | Leader (haunted) |
|---|---|---|---|---|
| Max health (zombie, skeleton) | 20 | 30 (x1.5, `HAUNTED_HEALTH` 0.5 total multiplier) | 50 (x2.5) | 75 |
| Melee damage on Normal (zombie, husk, Frostbite) | 3 | 5 (+2, `HAUNTED_DAMAGE`) | 6 | 8 |
| Arrows (skeleton kinds) | vanilla bow | unchanged (bow damage doesn't read attack damage) | Power II | Power II |
| Speed (zombie 0.23, skeleton 0.25) | vanilla | x1.1 (`HAUNTED_SPEED`): 0.253, 0.275 | vanilla | x1.1 |
| Drops | vanilla loot and gear drops | nothing | weapon 50 %, armour 20 % | nothing |
| Unending charge to the killer | none | 4 (Totems & Artifacts' `CHARGE_PER_CAMP_MOB`; the bar holds 576) | none | 4 |

- **Why these:** "tougher, not a slog". One more hit with an iron sword (6 damage: 4 hits to kill a zombie, 5 haunted) and two more with diamond (7: 3 to 5); a zombie's hit goes from a heart and a half to two and a half before armour, about a Hard-difficulty zombie (4.5). Speed x1.1 is less than a baby zombie's +50 % and keeps the camp's leash and shade paths as they are. Health and damage are the camp roster's lever already (the leader's x2.5 and +3), so the haunted layer pushes the same two.
- **Charge:** a small camp's roster of 6 pays 24, a large one's 10 pays 40; 144 ghosts fill the bar (576). Totems & Artifacts sets both numbers.
- **How often:** every camp after Finality (owner), so a player meets them at every camp, about 4.5 camps per km² ([placement](placement-and-maps.md)). Nothing new spawns outside camps.

## Player-action table

Haunted members run the camp member mind unchanged ([minds](minds.md)); only these cells differ:

| Player does | A haunted camp does |
|---|---|
| reaches Finality anywhere in the world | camps within 96 blocks of any player turn haunted within a second (the cue); the rest as players reach them |
| comes within 96 blocks of a camp after Finality | it turns haunted if it hasn't (once) |
| comes within 48 blocks | the roster appears ghostly (with the appear beat), day or night, lit fire or not |
| lights a campfire in it | nothing: the roster still appears, the camp still resets, patrols still ride |
| kills a member | it bursts into white wisps, drops nothing; the killer's Totem of Unending gets 4 charge |
| breaks every white banner | the cleared cue; it never refills |
| kills the roster, leaves a banner standing, goes away | it refills haunted (1 in 3 a day while nobody is within 96 blocks) |
| puts a banner back (its kind's or a white one) | re-armed; refills haunted at the next daily check |
| had built over a banner spot before Finality | that spot keeps the player's block; other spots get white banners |
| plays before Finality | nothing changes; a white banner is just a banner |

## How it's built

- `camp/CampHaunting`: when camps haunt (`awakenWhen`, a predicate Totems & Artifacts sets), the banner (`layers`, `banner`, `isHauntedBanner`, `whiteLike`), remembering key spots (`remember`, on every banner check), turning a camp (`haunt`), marking members (`mark`: `api/Ghostly.mark`, the persistent `bubbas_reworked_mobs:haunted` attachment, the attribute modifiers; a live mob keeps its share of health, a fresh spawn starts full), haunted mounts of patrols, conversions staying haunted (`CampSites.converted`), members that were unloaded when the camp turned marked as they load (`Camps`, `ENTITY_LOAD`), and the drops (`mixin/HauntedDropsMixin`: nothing but items a member picked up), and the beats.
- `camp/HauntedCampRules`: the rules with no world in them (the fire, what turning leaves a camp with, which banners are keys, the banner's layers), JUnit-tested.
- `CampSites.tick`: within 96 blocks of a player, after the banner check and the first-visit tidy, an unhaunted camp turns once the world has reached Finality; haunted camps whisper. The roster and reset checks use `CampSite.quieted()` (a lit fire and not haunted); so does a patrol's territory (`CampPatrols.ownsTerritory`).
- `CampRoster.one` / `pillager` and `CampPatrols.create` mark a haunted camp's members before they're added to the world.
- `mixin/HauntedDropsMixin`: cancels `LivingEntity.dropAllDeathLoot` for haunted members (loot, gear and experience in one place).
- `CampSite`: saved `haunted` and `keys` (spot and banner block state).
- `api/HauntedCamps`: `awakenWhen(Predicate<MinecraftServer>)`, `onCleared(BiConsumer<ServerLevel, AABB>)`, `isHaunted(Entity)`.
- **Totems & Artifacts' side (tiny):** `compat/SleeperHook.setUpHauntedCamps` and `onHauntedCampCleared` (its seam to Reworked Mobs, `compat/ReworkedMobsSleepers`), called once from `BubbasTotemsArtifacts.onInitialize` with `BeginningState.isFinalityUnlocked()` and `EventTrigger.awardIn(..., "haunted_camp_cleared")` (awards **Laid to Rest**, `haunted_camp_cleared`). The kill reward is Totems & Artifacts' own (`EchoSpawner`, on any ghostly kill).
- Command: `/bubbas_reworked_mobs camp haunt` turns every camp within 96 blocks haunted now, Finality or not (testing, the owner's look).

## Not vanilla, and why

- `HauntedDropsMixin`: vanilla has no "drops nothing" flag on a living mob short of an empty `DeathLootTable` (private, plus every equipment drop chance and `xpReward`, protected); one cancel covers all three, after `dropPreservedEquipment` gives back picked-up items.

## Tests

- JUnit `HauntedCampRulesTest`: a lit fire quiets a normal camp, not a haunted one; turning haunted re-arms and resets a cleared camp, leaves a living roster out, leaves a camp with no spot cleared; the white banner is a key only once camps haunt; the banner, composed from vanilla's own pattern masks, is open in the middle, dark ring, gap and spoke out to the edge in all four directions, ring closed at the diagonals.
- Milestone `HauntedCampsGameTest`:
  - `hauntingSwapsTheBannersAndClearsTheNormalWay`: every banner spot remembered; after haunting every spot holds a white banner (the one broken before too) and none of the kind's; the living roster is ghostly with 1.5x health; banners left standing it resets and refills ghostly; every white banner broken: disarmed, never resets.
  - `aHauntedCampIgnoresItsFire` (`camp_night`): a fresh camp turns armed and waiting; a lit campfire in it reads quiet but doesn't quiet it; a player near makes the roster appear, every member ghostly.
  - `beforeFinalityNothingChanges` (`camp_night`): a new world hasn't reached Finality through Totems & Artifacts' real state; the roster appears, the camp unhaunted, its banners its kind's, no member ghostly.
  - `ghostsDropNothing`: a haunted leader killed by a player drops no item or experience. (The charge it pays is tested with the Echoes in Totems & Artifacts.)
- Client part `hauntedcamps` (`HauntedCampsClientGameTest`): a normal and a haunted medium skeleton camp side by side from above, the haunted one close with its ghostly roster by a lit fire, a white banner from the side and the front, the roster at night.
- Objective, no test: the turn at Finality through Totems & Artifacts' predicate in a live world (Reworked Mobs' tests can't set Finality; they call `CampSites.haunt`, the same code `tick` runs).
