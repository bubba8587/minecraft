<!-- dte:C1,B15,B17,B18 -->
# Spiders: giant spiders (owner, 2026-11-22)

Part of the [Reworked Mobs: spiders spec](README.md).

- **A large variant:** an **extra-large spider** (vanilla's `scale` attribute, so vanilla size properties), in **old-growth taiga** (owner: "the tall forest biome with the brown grass").
- **Webs between the trees:** cobweb spans strung between trunks in the canopy and between trees, marking their territory.
- Owner's reference: a giant spider lair in a dark forest (the classic fantasy giant-spider lair). Inspiration only, not a recreation of anything.
- **Size (owner): "not too giant."** Roughly 1.5-2x a vanilla spider (builder tunes; it must still fit between the trees).
- **It roams** the old forest. It doesn't sit in one lair.
- **It spins new webs** as it goes: cobweb spans between nearby trunks and in the canopy, so its territory fills in over time (capped, so a forest isn't buried).
- **Holding pose (owner):** hauling or holding a catch, a spider stays oriented to its surface: **upside down** under a branch, canopy or web anchor (preferred stopping spots), **sideways** on a trunk. It never flips upright while holding.
- **It snatches livestock** (passive mobs: sheep, pigs, cows, chickens, goats...) and hauls them up into its webs, where they're stuck and it feeds. This reuses the grab, pulling up into the web.
- **Livestock is a distraction (owner):** it goes for a nearby animal before a player, so players can bait or lure it with livestock.
- **In a fight it summons little spiders**: smaller and weaker than vanilla spiders (owner). Builder tunes how many and how often, with a cap.
- **Drops (default until the owner decides; owner: "idk"):** vanilla spider drops, more of them (string and spider eyes). Revisit if it wants a unique drop.

## Step 2 as built: giant spiders, spun webs, Stormie's, cocoons

### Player-facing behaviour

- **Giant spiders** live in old-growth pine and spruce taiga and in jungles (owner: tall jungles too; spawn weight 30, owner: "pretty rare, buff this a bit"; Reworked Mobs' monster spawn cut also applies to them). About 1.75x a normal spider (vanilla's scale attribute); they still fit between the trees. They:
  - spawn like other monsters, in the dark, and never within 48 blocks of another giant;
  - roam the forest;
  - every 20-40 s while roaming, spin a web between two nearby tree trunks. They stop once 5 webs are within 12 blocks;
  - snatch livestock: any passive animal they reach (pig, sheep, cow, chicken, goat; not tamed pets) is grabbed and hauled up a trunk into a web. It's stuck there in a cobweb while the giant feeds;
  - go for nearby livestock before players, and turn from a player to an animal close by. Not if that player hurt them in the last 5 s;
  - call 2 little spiders when hurt: half size, 3 hearts, a weak bite. At most 4 alive, and a 10 s wait between calls;
  - take no fall damage (they come down on silk);
  - **wander round their web (owner):** a giant's newest web is its home. Roaming, it wanders (`WanderGoal`, a vanilla `RandomStrollGoal` with its own targets, every ~3 s) to random spots it can **stand on** in a 3D box round its home: a random point dropped straight down to the first open block on a sturdy top face, whatever the block (ground, roof, branch, canopy), no block-type rules (owner). The box is its newest web's span, 3 wider (`WEB_HOME_MARGIN`), reaching 16 below it (`WANDER_DEPTH`) so the ground is in it; with no web, round itself (10 sideways, 16 down, none up: a box that moves with it and rises would ratchet it up walls, as a game test showed). Stormie's Spiders walks it there over trunks, walls and ceilings. Points on a wall were tried first but Stormie's pathfinder can't reach them (every path a one-step dead end; the giant stood turning on the spot). Stormie's also gives every spider a fixed 0.95 x 0.85 hitbox whatever its scale. With no web of its own it spins one first (checked once a second; trunks are searched from the ground under it, so it can from a treetop). Prowling, it wanders the same way round its cocoon (`PROWL_RADIUS`). *Why (owner playtest):* one placed on a treetop never came down. Stormie's can path down a trunk (checked), but vanilla's stroll only picks spots near its own height, so nothing ever sent it down. Milestone test `GiantSpiderGameTest.strandedInTheCanopyComesDown`;
  - notice players and livestock out to 32 blocks (`GIANT_FOLLOW_RANGE`; a vanilla spider: 16);
  - drop more string (3-6) and spider eyes (1-3) than a vanilla spider. This is the default until the owner decides on a unique drop.
- While a giant hauls an animal, hitting it loosens its grip (the drowned rules). At 0 it drops the animal.
### Numbers (SpiderTuning)

| What | Value |
|---|---|
| Giant | scale 1.75, health 40, attack 5, speed 0.3, step height 1, spawn weight 30 (monster), spacing 48 |
| Snatch and lure | sees animals 16 blocks off; lure radius 10; lure ignored for 100 ticks after a player hurt it |
| Haul and feed | larder search 14; web 4-7 above the trunk base; climb 0.15/tick; gives up hauling after 300 ticks; feeds 300 ticks, a 2-damage bite every 30 |
| Spinning | every 400-800 ticks; trunks 3-7 apart, at least 8 tall, within 8 blocks; cap 5 webs within 12 |
| Little spiders | 2 per call, cap 4, cooldown 200 ticks, scale 0.5, health 6, attack 1 |
| Tree web | 22 rays, reach 7, up to 14 strands, 3 cobweb tie-offs |
| Nest web | 1 per nest; 26 rays (mostly up), reach 11, up to 16 strands, anchored in the cobweb core |
| Strands | at least 2.5 blocks long; slow like a vanilla cobweb (`WEB_STUCK`, Weaving case too); 3 hits cut; 2 string from shears; ragged up to 45% over 5 days; +25% torn per hit |

### Builder's choices

- **(builder) Larders:** with no web of its own in reach, a giant makes a cobweb by the nearest trunk, 4-7 blocks up. The catch sits in that cobweb block, stuck in it (vanilla behaviour).
- **(builder) Trunk finding** scans for log columns from the spider's level up, with no heightmaps, so overhangs and canopies don't fool it.
- **(builder) Little spiders** are vanilla spiders with smaller scale, health and attack attributes, tagged so the cap can count them. They despawn like normal mobs.
- **(builder) By day,** giants attack players only in the dark, like vanilla spiders, but take livestock any time. What it does by day stays open ([README](README.md#open)).
- **(builder) Webs are never cleared** except by players, fire or explosions. The area cap keeps them from piling up.

### Tests

- **Milestone:** `giantIsLargeAndSpinsBetweenTrees`.
- **Milestone (`GiantSpiderGameTest`):**
  - The snatch is checked in `CocoonGameTest.spiderComesBackToFeed`: a pig is hauled up into a cobweb larder and cocooned there, the giant waits, then feeds.
  - `livestockLuresItOffAPlayer`: hunting a player, it switches to a pig close by (or snatches it).
  - `hurtCallsLittleSpiders`: 2, then 0 during the cooldown; small and weak.
  - `websSlowAndCut`: touching a strand slows; 3 hits cut it; shears give 2 string at the player.
- **Client part `webs` (`-PclientTests=webs`):**
  - Scenes: a five-trunk spruce clearing with three giant webs (close, far, under the canopy, at an angle, torn) and a dark cave nest (torchlight, night vision, close), at 16x and 32x.
  - All screenshots looked at. The owner saw trees close, trees far and the torch-lit cave.
- **Milestone objectives (no test yet):**
  - Giants spawn only in old-growth taiga.
  - Spinning stops at the area cap.
  - Fire burns a web.
  - A broken grip during a haul drops the animal.
  - Webs tear with age.

## Waiting by the cocoon (owner)

- During its short rest on the perch (`WAIT`, `WAIT_PERCH_TICKS` 120) a giant doesn't sit still. Every `WAIT_PACE_TICKS` (50) it creeps to a new spot up to `WAIT_PACE_RADIUS` (2 blocks) from where it backed off to: along the overhang when perched under one, up the trunk otherwise. It only moves where its body fits (`noCollision`). After the rest it prowls ("Prowling and own webs" below).

## Prowling and own webs (BACKLOG playtest fixes 5 and 6; built 2026-11-24)

- **Prowling:** a giant that has cocooned a catch rests on its perch a few seconds, then lets itself down on silk beside the perch (away from the trunk, clear of the cocoon) and prowls the ground within about 10 blocks of its cocoon. After the wait (30 s, as before) it walks back to the foot of its perch, climbs up and feeds. While prowling it still fights players (in the dark or when hurt) but doesn't snatch more livestock.
- **Own webs:** a giant remembers the webs it spun (up to 6, kept across save and load). With a catch it goes to the centre of its nearest own web within 24 blocks: walks under the hub, climbs straight up its thread and hangs upside down at the hub with the cocoon slung below. Webs other spiders spun are ignored. With no own web in reach it uses the old trunk perch.

### How it's built

- New tasks: `DESCEND` (silk down to a landing spot one block off the perch, at `CLIMB_SPEED`), `PROWL` (on the ground, vanilla stroll), `RETURN` (paths to the perch foot, then `CLIMB` without a catch, then `FEED`). `WAIT` is only the rest on the perch (`WAIT_PERCH_TICKS` 120); `COCOON_WAIT_TICKS` (600) counts across WAIT and PROWL. RETURN gives up pathing after `HAUL_GIVE_UP_TICKS` and climbs from where it is.
- Prowl uses vanilla: `setHomeTo(larder, PROWL_RADIUS = 10)` plus a vanilla `RandomStrollGoal(0.8, STROLL_INTERVAL = 60, checkNoActionTime = false)` that only runs in PROWL. Not the existing `WaterAvoidingRandomStrollGoal`: it checks vanilla's monster "no action time", which climbs in daylight, so a giant never strolled by day. `RandomPos` already biases toward the home, so no hand-rolled wander.
- Hand-rolled: the descent and climb (straight-line moves on silk, like the haul climb; vanilla has no rope-descent movement) and picking the larder web (a loop over the giant's own remembered webs; no vanilla search covers "entities this mob made").
- Own webs: an `EntityReference<SpunWeb>` list saved as `OwnWebs` (vanilla's entity-reference codec, as Fox's trusted list). `OWN_WEBS_MAX` 6, `OWN_WEB_SEARCH` 24. A web hub qualifies if the two blocks under it are air.
- Hits on a giant climbing back up without a catch don't loosen any grip (nothing is held).
- Tasks still aren't saved: a giant reloaded mid-prowl roams again; its cocoon stays.

### Tests

- Milestone `GiantSpiderGameTest`: `haulsToItsOwnWebCentre`, `remembersItsWebsAcrossSaves`, `leavesItsPerchAndComesBackToFeed` ([tests](tests.md)). `CocoonGameTest.spiderComesBackToFeed` skips the prowl too.
- Client part `webs`: new shots `giant-cocoon-own-web-hub`, `giant-prowls-below-its-web`.
