<!-- dte:C1,B15,B17,B21 -->
# Reworked Mobs: monster camps (spec)

**Status: built.** Camps (mini dungeons since 2026-11-29), haunted camps after Finality, banner keys, leaders, daily resets, a lit fire quiets a camp, shade and the underground room, layout variety and big pieces, pillager outposts, maps from cartographers, Nether outposts (the piglin kind) and trader posts (a wandering trader's market square: not a monster camp, but it shares the camps' structure machinery).

The owner's design started from the idea in `docs/research/camps-blood-moon-idea.md`; decisions made since win where they differ: the 15 % spawn cut stays, and there is **no blood moon** (owner).

## Design rules (owner)

- **Feel:** started from images of Breath of the Wild's monster camps: scant wooden lookout towers, ladders, bone-and-skull rock outcrops from Minecraft blocks. Sizes and layouts vary, all deterministic from the seed. Vanilla blocks only (B15). Details: [layout](layout.md).
- **Camps are dark:** no campfires or other fire and no light at all (Nether outposts and trader posts are lit).
- **The banners are the key:** break every banner of the camp's kind and it stops for good; put one back and it's armed again ([banners and resets](banners-and-resets.md)).
- **No alarms, no blood moon.** A camp refills only while players are away.
- **B21 earnedSafety:** the map stays about as dangerous as vanilla; clearing camps (and their patrols' territory) is how a player makes an area safer ([patrols](patrols.md)).

## Parts

- [What a camp is](camp-basics.md): kinds by biome, sizes, roster, leader, leash, the fire chest.
- [Camp member minds](minds.md): at home, walking home, fighting back, stranded; the player-action tables.
- [Look and layout](layout.md): every camp's pieces, variety, the footprint plan, big pieces (skull rock, winding tower, ribcage, ramps, bridges), the room stairs.
- [Shade and the underground room](shade.md): lean-tos, roofed towers, the room; vanilla's sun goals only when not fighting.
- [Banners, refilling, fire, pillager outposts](banners-and-resets.md): arming and disarming, daily resets, a lit fire quiets a camp, pillager outposts as camps (fixed roster, banners as the key).
- [Camp patrols](patrols.md): territories, spawning, the banner carrier and its map, moving together, riders.
- [Stables](stables.md): mounts tethered in bigger camps.
- [Chest tiers](chest-tiers.md): chest value follows how well defended it is; every table's score.
- [Camps are mini dungeons](dungeons.md): two or three floors, sealing, posts and guard areas, saved fields, numbers.
- [How common, and maps](placement-and-maps.md): the structure set, biomes, measured density; cartographer maps to camps, crypt yards and Fabricators.
- [Nether outposts](nether-outposts.md): the piglin kind under the Nether ceiling.
- [Trader posts](trader-posts.md): a wandering trader's market square and its arrival.
- [Haunted camps](haunted.md): the NG+ layer after The Beginning's Finality: white Beginning banners, a ghostly, tougher roster that drops nothing, the fire no longer quiets it, Unending charge per ghost.
- [Commands, builder's choices, code](commands-and-code.md).
- [Milestone test objectives](tests.md).

## Open

- **Playtest numbers:** spacing (12 chunks), trigger range, roster sizes, the leader, camp loot: starting values in the parts. Spacing 12 was measured at 4.5/km² (with separation 3).
- **Towers** sometimes bunch on one side of the camp.
- **Camera framing to fix:** the ribcage bogged front camera ends up inside that camp's skull; the ramp `-side` camera sits close among towers.
- **Ideas:** bridges to outcrops or skull tops, ramps up rock outcrops; nether fossil templates (`nether_fossils/fossil_*` via StructureTemplate through the plan) as bone dressing near skulls or outcrops; levelling rough ground. Ramps and towers on rough ground are only checked on flat ground and the natural camp.
- **Builder's calls to review:** the [builder's choices](commands-and-code.md#builders-choices) (camp bogged don't lurk, re-arming waits for the next daily check, rosters show for creative players), and each part's own list.
- **Patrols, playtest:** the spawner reads camp structure starts within 320 blocks (forcing chunks to structure starts, as vanilla locate does); watch for hitches flying fast into new land. Patrols stalling on narrow land: [patrols](patrols.md#open-playtest).
- **Nether outposts (owner to decide):** rarity (spacing 22), whether piglins may hunt the penned hoglins (now they can't), whether netherite scrap stays in the room chest. In `BACKLOG.md`.

## Milestone test objectives

In [tests.md](tests.md) (camps, patrols, outposts, core tests, client parts); the mini dungeons, Nether outposts and trader posts also list their own tests in their parts.
