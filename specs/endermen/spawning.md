<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: spawning, builders and fillers

Part of the [Reworked Mobs: endermen spec](README.md).

## Spawning (`EndermanSpawning`; D2, E2, E3)

- **Vanilla's random natural enderman spawns stay**, at the monster cap's low rate (owner: a small natural rate), and those endermen **keep vanilla behavior** (owner): random block pickup, no caretaking. `MobFinalizeSpawnMixin`: a NATURAL spawn the cairn spawner didn't mark drops its caretaker mind and gets vanilla's block goals back; saved as `bubbas_reworked_mobs:vanilla`.
- Caretakers come from cairn spawns, spawn eggs and commands. Endermen from spawners and trial spawners are vanilla (owner: "spawners should spawn vanilla mobs, for now"). Nether and End endermen are vanilla.
- **Spawn check:** every 5 s, each site with a player within 96 blocks and its centre loaded may spawn one enderman.
- **Pace (owner):** about 1-2 blocks a night for a while, so players are intrigued and have to invest to see what happens; once it's obvious the endermen are building something, it speeds up. So spawning follows the **cairn's growth** (`CairnSite.growth`: the share of its End blocks standing, footing included, offerings not; a fresh site is 0):
  - chance 4 % + 31 % x growth³ (4 % at a stub, ~8 % half up, ~27 % at 90 %); 35 % once the whole design stands (E2);
  - times (1 + 0.3 per enderman of its own already there): the snowball;
  - cap 2 + 6 x growth² (2 until about a third up: endermen linger all night, so the cap is what keeps early nights to a block or two); 8 when complete.
  - Modelled pace (`python3 tools/report.py mobs cairnPace`, live from `EndermanTuning`; clearing grass for the footing slows the start a little more):

<!-- report:cairn-pace -->
Cairn build pace from live EndermanTuning (110 spawn checks/night, 400 Monte Carlo runs per spire size).

| Spire grown | Chance / check | Cap | Builder share |
|---|---|---|---|
| 0 % | 4 % | 2 | 50 % |
| 20 % | 4.25 % | 2 | 58 % |
| 40 % | 5.98 % | 3 | 66 % |
| 50 % | 7.87 % | 4 | 70 % |
| 60 % | 10.7 % | 4 | 74 % |
| 70 % | 14.63 % | 5 | 78 % |
| 80 % | 19.87 % | 6 | 82 % |
| 90 % | 26.6 % | 7 | 86 % |
| 97 % | 32.29 % | 8 | 88.8 % |

| Spire size | Median nights | 10-90 % nights |
|---|---|---|
| 30 blocks | 15 | 12-18 |
| 45 blocks | 22 | 20-27 |
| 60 blocks | 30 | 26-34 |
<!-- /report:cairn-pace -->
- **Spots:** 12-28 blocks from the centre (out of the end rods' light), within 6 blocks up or down of the site's ground, passing vanilla's rules (the biome lists endermen, spawn placement, darkness), never within 24 blocks of a player. So in practice at night.
- **Newcomers at an unfinished site**, in order:
  1. **Builders** (50 % rising to 90 % with growth): it arrives carrying the lowest missing block that no enderman in the territory already carries (`CairnSite.nextUnclaimed`: carried blocks are matched to missing spots of the same block, bottom up, so builders split the work instead of all bringing the same block). If the block can go in now it heads for it; if not, it sets it down near the cairn ("Builders set blocks down").
  2. **Fillers for a remembered hole** near the site ([fillers](#fillers-bring-whats-missing-owner-more-endermen-to-spawn-naturally-already-having-missing-from-natural-generation-blocks-predetermined-by-whats-missing-not-just-for-cairns-but-for-more-of-the-surrounding-area) below).
  3. **Clearers:** an empty-handed newcomer **arrives knowing one thing in the cairn's way** (`CairnSite.nextObstacle`: the lowest design spot holding something clearable, such as grass or dirt where the footing sinks in, or a tree) and comes to clear it (owner: "if the cairn site calls for removal of dirt/trees/etc, then a block-less enderman can remove one").
  4. Otherwise, half the time a filler for a hole it finds near the site; else an empty-handed repairer. Repairers clear what's in the cairn's way and may fetch a loose block it wants (a flower, a pumpkin) if they happen to see one; they never dig ground out for an offering.
- **At the cap,** a site still calls one builder when every enderman there is a builder whose block can't go in, and the next block that could go in is carried by nobody (its holder died or despawned).
- **Complete site:** newcomers bring a remembered hole's block if one waits, else arrive empty-handed and stand vigil.
- **Rules:** `spawn_monsters` and Peaceful turn it off; `spawn_mobs` doesn't (the cairn rule stands in for it, so a world can keep vanilla's random spawns off and cairns on, as the test world does). Game rule `bubbas_reworked_mobs:cairn_endermen` (default true, "Overworld endermen spawn at cairns"): false stops cairn spawning. It doesn't switch the jobs off (`mobGriefing` does, like vanilla).

## Home cairn

- Every enderman a site spawns, and every builder `cairn builders` summons, remembers its site (saved, `bubbas_reworked_mobs:cairn_home`).
- A site's cap and snowball count only its own: endermen whose home it is, plus homeless caretakers whose nearest site it is.
- Claims on missing blocks still count every enderman near the site.
- A vigil is kept at its home cairn first.

## Builders set blocks down

- A builder whose block can't go in yet takes job `SET_DOWN` (counts as work, so eye contact doesn't anger it): it puts the block on the ground near the cairn and carries on.
- **Set-down spot:** a random angle at `radius + SET_DOWN_GAP_MIN..MAX` (2..4) from the origin, on the ground (heightmap top), within 4 blocks of the cairn origin's height. It must be air with a sturdy floor, the block must be able to survive there, the target world must say air there, it must not be a design block of any cairn or rest on one, and it must not be within 3 blocks of the trade pad, and the enderman must not have given that spot up. 12 tries per look round; if none fits it holds its block and looks again next look round, and leaves with it after 10 s ("Leaving with a block" below).
- **Picking it up again:** a block a nearby cairn wants, lying where the target world is air (above the original ground), is taken only when some unwarded cairn within `SITE_WORK_RADIUS` has a placeable spot for it that this enderman hasn't given up on (`EndermanWork.readyCairnBlock`). So a set-down block that doesn't fit yet is left lying, and one a builder set down because it couldn't reach its spot isn't picked straight back up by the same builder. This also works for blocks endermen can't normally lift (end rods, slabs, glass).
- Endermen standing where a block has to go teleport a few blocks off so it can go in (to a standing spot within reach, else a random land spot within 4). Anyone else there (a player, another mob, an item) blocks it: the builder tries 3 times 0.5 s apart, then gives that spot up for 60 s and takes its block elsewhere ([the caretaker's mind](minds.md#player-actions)).
- `CairnSite.canPlace`: a design block can go in when any face neighbour or any of its 12 edge neighbours is solid (edge neighbours let diagonal arms be placed).
- **Leftover blocks (owner):** an enderman carrying one of a cairn's own blocks that no cairn wants any more (its cairn was finished another way, e.g. `cairn build` after `cairn builders`) sets it down by the nearest cairn within the work radius whose design uses that block, the same way.
- **Leaving with a block (owner, 2026-11-25):** any other block an enderman picked up and has nowhere to put (dirt from a cairn's footing with no hole for it, logs and leaves of a tree in a cairn's way, a player's planks), and a cairn block with no free ground by its cairn to set it down on (the cairn warded, the ground round it built over): it keeps looking for 10 s (`HOLD_TICKS`, state HOLD), then teleports to a random land spot 16-45 blocks away from its cairn (vanilla's `LandRandomPos.getPosAway`, at most 32 along each axis: `LEAVE_DISTANCE_MIN/MAX`) and vanishes in portal particles 3-8 s later (`LEAVE_MIN_TICKS` + up to `LEAVE_SPREAD_TICKS`), block and all (state LEAVE, busy). With no spot to teleport to, it vanishes where it stands. Name-tagged, leashed and ridden ones keep holding it instead. So no stray piles by the cairn and no holders taking cap slots all night; a site whose builder left calls another (the cap's bottleneck rule above). The spot it jumps to may be outside ticking range; it then vanishes when its chunk ticks again (and no longer counts toward its cairn, 64 blocks). Tests: `leftoverBlockLeavesWithIt` (milestone, environment `enderman_leftover`), `EndermanMindsGameTest.builderWithNowhereToPutItsBlockLeaves`.

## Cairn blocks are left alone

- Judging a block inside a cairn's design, an enderman takes it only if it isn't the designed block. Otherwise a finished cairn's own offerings (moss, podzol, pumpkins, flowers: natural blocks endermen can carry) would look like rubbish to clear, and the cairn would never stay complete.
- Where hand-placed cairns' boxes overlap, the cairn with a design block at that spot answers what belongs there (`CairnSites.covering`).

## Fillers bring what's missing (owner: "more endermen to spawn naturally already having missing-from-natural-generation blocks, predetermined by what's missing, not just for cairns but for more of the surrounding area")

- **Finding holes** (`EndermanHoles`, up to 512 per level): ground missing within 48 blocks of a cairn site is found by comparing against natural generation (the target world). Each site with a player within 96 sweeps the chunks round it, nearest first, one chunk a second (about 45 chunks, so a full pass takes under a minute), and notes every block of air where natural ground was, down to the first real block.
  - So holes are found however they were made (digging, explosions, anything), and the list rebuilds itself after a reload.
  - A block a player breaks is also noted at once, as a head start.
  - A chunk whose target world is still being worked out is retried next second (up to 30 s).
- **While a hole waits near a site:**
  - a newcomer there arrives carrying that hole's original block and heads for it (at finished cairns too, before standing vigil; at unfinished ones after the builder roll);
  - the site's spawn chance is at least 35 %;
  - it may spawn up to 4 past its cap for them.
- Holes fill bottom up (an upper one waits for its floor).
- An enderman carrying a block it picked up also goes to a remembered hole within 32 blocks that its block fills before searching at random.
