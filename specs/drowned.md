<!-- dte:C1,B17,B18,B19 -->
# Reworked Mobs: drowned (spec)

**Status: built.** A segment of Bubba's Reworked Mobs (C1). "The lurker" and "Owner answers" are the owner's design as given; "How it's built" is what the code does. Open items at the end.

## The lurker

- **Fewer, much stronger.** Drowned are rare, and each one is a real threat.
- **They drown you instead of hitting you.** A drowned grabs you and **drags you downward** until you drown.
- **Breaking the grip:** some enchantments and weapons are better at breaking a drowned's grip than others.
- **Creepy, like creepers:** they do unsettling things. The core one: a drowned **stands in 2-deep water, just waiting**, for you to come close to the water's edge **and turn your back**.

## Prior art

`tools/prior-art.py "drowned"`: nothing does grab-and-drown. Existing drowned mods only change spawning (Conduits Prevent Drowned, No Drowned), trident drop rates, or give mobs armor (Armored Foes, on 26.3: check compatibility with stronger drowned before release).

## Owner answers

- **D1 Spawning:**
  - Natural spawns in water within range of a player, at the same low rate as other undead (the monster cap cut, `specs/undead/README.md`).
  - Zombies that drown still turn into drowned (zombie numbers are already controlled).
  - A drowned doesn't have to spawn at its lurk spot: it can spawn deeper and **swim to a lurk spot**. A lurk spot is a shallow spot near the shore where **a standing drowned's head just breaks the surface** (water about 2 deep over a floor, by the shore). There it **floats with just its head a little above the water**.
- **D2 Staring:** stared at, it **sinks right below the water** (the creeper peekaboo mechanic in reverse: it hides by sinking). It waits for you to come close to the water and turn your back.
- **Two poses:**
  - **Lying down** while crawling on land (a **sidewinding, staggered crawl**) and while swimming.
  - **Upright** while lurking in a lurk spot and while drowning a grabbed player.
- **The grab:** once it has you it **only moves backwards**, dragging you toward **the deepest water**. Now and then it hits you for a small amount of damage, and **that hit makes your breath drain faster**.
- **D3 Breaking the grip:** a visible meter (like the creeper's startle meter, B19: no hidden timers). **Lots of fast hits, or hits with the right things, loosen it**: axes and Impaling a lot, Knockback helps, Riptide yanks you free. Respiration, Water Breathing and Conduit Power only buy time.
- **D4 Who:** they grab **players and passive mobs**.
- **D6 Tridents:** no trident throwing; **tridents move into buried treasure loot** as a rare item.
- **D7 Vanilla:** zombie-to-drowned conversion stays; a low rate of random natural spawns stays (like the other undead).
- **D8 No drowned sleepers** in open water. The one exception is the shipwreck crew (owner), in `specs/undead/shipwrecks.md` "Drowned sleepers in shipwrecks"; they wake as plain vanilla drowned (flagged vanilla like spawner drowned, so none of this spec applies to them).
- **Drowned must be dangerous, and the grip meter visible** (owner): see "The grip" below.

## How it's built

### Setup

- **No new entity type.** Every vanilla `Drowned` gets the behavior through `mixin/DrownedMixin` (natural spawns, zombies that drowned, eggs, commands). Code: `drowned/` package; all numbers in `DrownedTuning`.
- **Goals:**
  - Vanilla's trident goal, melee chase (`DrownedAttackGoal`), night beach walk (`DrownedGoToBeachGoal`) and every target goal are wrapped in `VanillaOnlyGoal`: they run only on a drowned that stays vanilla (below). The melee chase also runs while the mind hunts a swimmer ("Hunting swimmers").
  - `DrownedLurkGoal` (priority 0, MOVE/LOOK/JUMP) holds movement while the mind steers (every state but IDLE and the hunt's chase).
  - When the mind is idle, vanilla's daytime "go to water", swim-up, stroll and look-around goals run.
- **Spawner drowned stay vanilla** (owner, "for now"):
  - `DrownedAccess.brm$makeVanilla()` turns the rework off for good: vanilla goals and targeting, vanilla attributes (20 health, 2 armor, speed 0.23), vanilla gear (tridents included).
  - Called at the head of `Drowned.finalizeSpawn` when `EntitySpawnReason.isSpawner(reason)` (spawners and trial spawners). Saved as `bubbas_reworked_mobs:vanilla`.
  - It lives in `DrownedMixin`'s own hook, not the shared `MobFinalizeSpawnMixin`, because it must run before vanilla picks the drowned's gear.
- **Attributes** (via `Drowned.createAttributes`): 60 health, 6 armor, 0.6 knockback resistance, speed 0.23. On land a transient -40 % speed modifier (it crawls).
- **No tridents:**
  - Drowned don't spawn holding one (removed after vanilla's equipment roll; fishing rods stay).
  - One picked up off the ground is held, never thrown.
  - Buried treasure gets one extra pool rolling a trident at 10 % (Fabric `LootTableEvents.MODIFY`, skipped when a datapack replaced the table).

### Spawning

- Owner's aim: "a handful of them if you're travelling near the ocean".
- Vanilla's rules apply: water, depth, darkness, 1 in 40 (1 in 15 in river-type biomes).
- Drowned are `MONSTER`, so the natural monster cap cut (`SpawnStateMixin` → `MonsterCap.allows`) applies to their natural spawns. The cut checks `type.getCategory() == MONSTER`, with no type list.
- **Their own allowance past the cut:** once the cut cap is full, a natural drowned may still spawn while fewer than 5 drowned are within 48 blocks of the spot (`MonsterCap.allows`, `DrownedTuning.NATURAL_NEAR_*`). Without it, land monsters fill the cut cap at night and drowned are very rare.
- Zombie-to-drowned conversion is untouched (vanilla zombies only; our woken zombies never convert).

### The mind

`DrownedMind`: one per drowned, server only, not saved, ticked from `Drowned.tick`. Its states are a `Phases` (`specs/mob-behavior.md`): each has a time limit and a fallback or is a resting state, some start with a beat, and the last transitions show in traces and in failure logs.

| State | What it does | Limit, then | Beat on entry | Re-checks every tick |
|---|---|---|---|---|
| IDLE | vanilla: wandering, daytime "go to water"; with a player near it looks for a lurk spot once a second (phase-spread) | none (resting) | - | - |
| TRAVEL | swims to its spot lying down, on vanilla's path navigation | 30 s → IDLE, the spot skipped 1 min | 0.5 s: stops, looks at the player | a player still near; the spot within 20 blocks of them and still water; the path (`Travel`, below) |
| LURK | upright at its spot; sinks while stared at; moves on unseen | none (standing guard) | - | its spot still water; not pushed more than 2.5 blocks off it (then TRAVEL back); a player near; every 4 ticks, who stares and whose back is turned |
| SURGE | the wind-up, then the lunge | 2 s → RETREAT | 0.4 s wind-up: comes up at its spot and turns to the victim; a stare sends it back under (LURK) | the victim still grabbable and within 7 blocks; itself within 4.5 of its spot |
| HUNT | swims after a victim that is in the water with it and grabs them | 30 s → IDLE; no new hunt for 3-5 s | 0.5 s: rears upright, turns to the victim, gurgles | the victim alive, grabbable, within 40 blocks, and not out of the water for more than 2 s |
| DRAG | holds the victim, backs toward the deepest water | 60 s → RETREAT (lets go) | - | the victim alive, riding it and still holdable (a player who goes creative or spectator is let go) |
| JOIN | swims over to a victim another drowned drags | 10 s → RETREAT | 0.25 s: turns to the victim | the leader still drags that victim; within 24 blocks |
| HELP | holds the victim's other leg | 60 s → RETREAT | - | as JOIN; pulled 3 blocks off its grip point, it swims back (JOIN) |
| RETREAT | after letting go, a failed lunge or a hit: a pause, then away under the water (`DefaultRandomPos.getPosAway`, up to 8 blocks) | 3 s → IDLE | 0.5 s: stops, looks at what happened, gurgles (a hit or a recoil makes its own sound) | - |
| WARDED | warded off: lets go of its victim (and its helpers of theirs), gurgles, and steers nothing; the ward's flee or walk-out goal moves it | 10 s → IDLE | 0.5 s: its head to the holder | an avoid target in its brain or a goal above its own holding its legs (`sense/Warded`); neither → IDLE, its spot skipped |

Every state but IDLE also ends (to IDLE) when the drowned is riding something (a boat, a minecart), and goes to WARDED when the drowned is warded off (`specs/mob-behavior.md` rule 10): a Totem of Warding's pulse leaves the holder in its brain (a memory store, `DrownedMixin.makeBrain`, which the mind ticks) for 5 s, and a ward's walk-out goal outranks `DrownedLurkGoal`. IDLE looks for no spot while it is warded off. Hits don't take it out of WARDED.

- **Can't get there (`shared/ai/Travel`, shared with the bogged):**
  - One path per try. A partial path is followed only while it ends at least 2 blocks closer.
  - A try fails when no path gets closer, when a full path ends short of the spot, or when it hasn't reached its next path point for 2 s (pressed against a wall).
  - After a failed try it waits 1 s; after 3 in a row it gives the spot up, skips it for 1 min (`Attempts`) and goes IDLE to pick another.
  - So a player standing still by a spot it can't reach doesn't keep it trying: it gives up within seconds (trace below), never later than the 30 s limit.
- **Victims it can't reach:** a lunge or a hunt that runs out of time counts against that victim; after 2 it leaves them be for 30 s (it still lurks near them and still sinks when they stare).
- **Turning:** its body turns at most 20 degrees a tick (`Mth.approachDegrees`), its head through vanilla's look control: toward the nearest player while it lurks, toward the victim while it lunges or holds.
- **Who counts** (vanilla's `TargetingConditions`):
  - Noticing (waking, keeping a spot near someone): `forNonCombat()` with vanilla's visibility, so a sneaking player is noticed at 80 % of the range (25.6 of 32 blocks), an invisible one only within about 2 blocks, a spectator never. Creative players count, so their stares can sink it.
  - Grabbing and holding: `forCombat()` (no creative or spectator players, nothing invulnerable).
- **Finding a lurk spot (`LurkSpots.find`):**
  - 40 random columns 3-14 blocks around the nearest player and within 32 of the drowned.
  - A column qualifies with water exactly 2 deep (owner: "a standing drowned's head just breaks the surface") over a solid floor and open air above.
  - It also needs land within 3 blocks (level with the water's surface or one block up) in one of 8 directions (straight ones win ties). That is the shore it faces.
  - Best spot: nearest to 6 blocks from the player, then nearest the drowned.
  - Skipped: the spot it just left and anything within 3 blocks of it, and spots it gave up on.
- **LURK:**
  - Upright, held by a spring at the spot's centre, eyes 0.12 above the surface. Only its eyes and the top of its head show: the waterline is just under the drawn eyes, the scalp about 0.33 above it.
  - In 2-deep water it floats a little off the floor.
  - Body faces the shore; head turns to the nearest player.
- **Stared at, it sinks (D2):**
  - Every 4 ticks, one 16-block box query.
  - Staring means: anyone it could grab, plus creative players, looking within 25 degrees (owner, 2026-11-25: was 40, which caught a drowned at the edge of the screen) of any of six points, with a clear line of sight to that point (`sense/Gaze`; owner: a cone, not a direct line). The six points are where its head shows at the spot centre just above the surface, 0.4 higher, and 0.3 to each side.
  - Using the spot's points rather than its eyes means it doesn't bob in and out of a watcher's sight at the bank's edge.
  - Stared at, it sinks until its head is 0.1 below the surface or it stands on the floor, and crouches (vanilla's synced crouch pose; the model lowers its head about a quarter block). In 2-deep water its head ends just under the surface.
  - Looked away from, it rises again.
- **SURGE:** it lunges when all of these hold:
  - nobody is staring;
  - a grabbable thing is within 4.5 blocks (horizontal), standing between 1 block below and 2.5 above the surface, not under water, in its line of sight;
  - the drowned is more than 100 degrees from where the victim faces (its back is turned).

  First the wind-up (0.4 s, upright, a swim splash). Then the lunge: 0.3 blocks a tick, lying, rising out of the water and climbing the bank. It grabs when within 0.8 blocks (box to box). It gives up if the victim gets 7 blocks away or it is 4.5 blocks from its spot (so it leaves the water at most about 3.5 blocks), and at the 2 s limit (a fence, a bank too high).
- **Hunting swimmers (HUNT)** (owner, 2026-12-01: free-swimming drowned "don't feel like their vanilla equivalent"; they did nothing to a swimmer and swam off when hit):
  - **Who:** anything grabbable that is in the water with it: afloat or under water (`DrownedMind.afloat`: in water and not standing on the floor with its head out, so wading at the edge is still the lurker's game). Players from 32 blocks (vanilla drowned: 35, any player in water, day or night), passive mobs from 16, in its line of sight, by vanilla's combat rules (sneaking and invisibility shorten the range as for any monster).
  - **When:** once a second (per-drowned offset) while it is idle, travelling or lurking, with a player within 32 blocks and not warded off. Day and night. A stare doesn't stop it.
  - **The tell:** 0.5 s upright, turning to the victim, a gurgle (the drowned's water ambient, pitched up).
  - **The chase:** the victim becomes its vanilla target, so vanilla's own melee chase goal paths to them and raises its arms. In water the mind sets its speed: 0.16 blocks a tick, reached over a second, straight at a victim it can see and along vanilla's path otherwise. On land vanilla walks it (at the crawl's -40 %).
  - **The grab:** within 1.0 block (box to box; vanilla's melee reach is 0.83, so it grabs before the chase goal can hit), then DRAG as from a lunge: the deepest water nearby, the grip, others joining. Drowned hunting the same victim take the other legs.
  - **Giving up:** the victim out of the water for 2 s (then it rests and looks for a lurk spot near them, the usual way), 40 blocks away, no longer grabbable (creative, in a boat, held by another), or the 30 s limit (that counts against the victim, as a timed-out lunge does). No new hunt for 3-5 s after one ends.
  - **Hit by someone in the water with it** (idle, travelling, lurking or winding up): it hunts them instead of backing off. Hit from dry land it still backs off.
- **Grabbable (D4, B18):** players and passive mobs (animals, villagers) that can drown, by vanilla's combat rules (above). Nothing invisible, riding or ridden.
- **DRAG:**
  - The victim rides the drowned (see "Why the victim rides"), held by the ankles in front of it (see "Held by the ankles").
  - It moves backwards: faces away from the deepest water nearby and moves toward it (0.07 blocks a tick in water, 0.06 crawling on land), sinking to the floor.
  - Deepest water: columns every 2 blocks in a 21 x 21 square, depth measured to 24 blocks. Re-searched each time it arrives; when nothing is deeper it stays put and looks again after 10 ticks.
  - Upright in water, lying (crawling back) on land.
  - Its small hits and the grip: see "The grip".
- **Breaking free (D3, B19):**
  - Hits from anyone with an attacker (the victim, a friend, an arrow: B18) loosen the grip.
  - At 0 it lets go and recoils (pushed 0.5 a tick away from the victim; the victim nudged up 0.3), backs off (RETREAT), then looks for a new spot (not the one it just used).
  - A Riptide trident released by its victim (charged, in water or rain) frees them outright and launches them the vanilla way (`TridentRiptideMixin`, both sides).
  - Respiration, Water Breathing and Conduit Power only buy time (vanilla).
- **Hit with no victim** (idle, travelling, lurking, winding up): by someone in the water with it, it hunts them (above); otherwise, found out, it backs off (RETREAT) and then finds another spot, not this one. Mid-lunge or mid-hunt it carries on.
- **Ending a drag otherwise:** a drowned that dies lets go. A victim that leaves another way (ender pearl, commands, death, logging out) or goes creative or spectator ends the drag; the drowned backs off.

### Player actions

What each state does when the player does something (`specs/mob-behavior.md` "Before building"). "Backs off" is RETREAT, then IDLE and a new spot.

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out |
|---|---|---|---|---|---|---|---|
| IDLE | vanilla wandering | finds a spot within a second → TRAVEL | noticed at 80 % range sneaking, about 2 blocks invisible | noticing needs no sight → TRAVEL | backs off | backs off | nothing to notice; vanilla |
| TRAVEL | spot over 20 blocks from them → IDLE, searches round them | arrives → LURK; can't reach → gives the spot up within seconds (30 s at most) → another | out of noticing range → IDLE | keeps swimming | backs off, avoids that spot | backs off | nobody near → IDLE |
| LURK | follows along the shore (moves on every ~4 s unseen once they're 10 blocks off); past 32 → IDLE | keeps lurking, drifts, dips; moves on about every 40 s while unseen; lunges if they turn their back at the edge | sneaking doesn't hide a turned back | no line of sight: no lunge; unseen, it moves on now and then | backs off, avoids that spot | backs off | nobody near → IDLE |
| SURGE | 7 blocks off → backs off | grabbed (DRAG), or the 2 s limit → backs off | no effect | can't get over a fence or a 2-high bank: 2 s → backs off; 2 timed-out lunges at one player → leaves them be 30 s | winding up: backs off; lunging: carries on | as melee | victim gone → backs off |
| HUNT | (not in the water any more: gives up after 2 s) | on land: gives up after 2 s → IDLE, then a lurk spot near them | sneaking shortens the range it notices from; once hunting it keeps on | out of sight it follows vanilla's path; walled off: the 30 s limit, twice → leaves them be 30 s | carries on | carries on | victim gone → IDLE |
| DRAG | (held: can't) | the grip tightens to full in 10 s; drowns them (see "Death times"); lets go at the 60 s limit | sneaking can't get them off | - | every hit loosens the grip; at 0 lets go, recoils, backs off | arrows count too | lets go, backs off |
| JOIN / HELP | (held: can't) | holds on beside the first; lets go when it does | - | - | counts toward the shared grip | as melee | lets go, backs off |
| RETREAT | 3 s, then IDLE | 3 s, then IDLE and a new spot | - | - | carries on backing off | as melee | 3 s, then IDLE |
| WARDED | backs off until the scare wears off, then IDLE (a new spot, not the one it left) | as walks away | as walks away | as walks away | keeps backing off: the scare wins, as for every warded monster | as melee | the holder's avoid target dropped: IDLE |

| State | Goes creative or spectator | Leashes, boats or pushes it | Walls off its target | A second player arrives | Day/night turns | Looks at it | Turns their back at the edge | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|
| IDLE | creative still wakes it (never grabbed); spectator doesn't | can't be leashed (vanilla monster); in a boat it stays vanilla | - | lurks near the nearest one | lurks day and night | - | - | vanilla: the ward's goal runs it off like any zombie; it looks for no spot while warded |
| TRAVEL | spectators don't count → IDLE if nobody else | boat → IDLE; pushed: the path tries again | spot filled in → IDLE; path walled off → gives up the spot | keeps its spot while its player is within 20 | no change | - | - | WARDED (gurgles, swims off from the holder); the spot skipped |
| LURK | creative stares still sink it; never lunges at them | boat → IDLE; pushed 2.5 blocks off → swims back | spot filled in → IDLE, avoids it | one watcher keeps everyone safe; lunges at the nearest back turned | no change | sinks under, crouched; rises when looked away from | → SURGE (within 4.5 blocks, in sight, nobody staring) | WARDED; the spot skipped |
| SURGE | not grabbable → backs off at once | boat → IDLE | as "hides behind a wall" | someone staring during the wind-up sends it back under (LURK) | burns in daylight on land (vanilla) | during the wind-up: back under (LURK) | - | WARDED: the lunge is called off |
| HUNT | not grabbable → IDLE at once | victim in a boat: not grabbable → IDLE; itself in a boat → IDLE | as "hides behind a wall" | keeps its victim; another swimmer is hunted after | no change: hunts day and night | no effect | no effect | WARDED: the hunt is called off |
| DRAG | lets go at once, backs off | Riptide frees the victim outright | it backs over it (bumps up) | their hits count too (B18); other drowned join | no change | - | - | lets go at once (its helpers too), WARDED |
| JOIN / HELP | lets go, backs off | boat → IDLE | - | - | no change | - | - | lets go, WARDED |
| RETREAT | - | boat → IDLE | - | - | - | - | - | WARDED |
| WARDED | - | boat → IDLE | - | - | no change | - | - | a new pulse renews the scare; the scare over (the ward's goal stopped, the avoid target expired): IDLE, at most 10 s |

One more column, the player's own:

| State | Swims or dives within 32 blocks, in its sight |
|---|---|
| IDLE, TRAVEL, LURK | within a second: the tell, then HUNT |
| SURGE | winding up or lunging: carries on with its victim at the edge |
| HUNT | closes at 0.16 blocks a tick (a player swims 0.11, sprint-swims 0.28) and grabs within a block → DRAG |
| DRAG, JOIN, HELP | busy with its victim; drowned hunting the held one join in |
| RETREAT | 3 s, then IDLE, then hunts again |
| WARDED | no hunt while the scare lasts |

Trace of the swimmer column: `python3 tools/report.py mobs swimmerHunt` (a player under water in the pit: the tell within a second, the chase, "its victim left the water" 2 s after they climb out and a lurk spot instead, the hunt again when they jump back in, grabbed and dragged to the floor).

Trace of the "stands still by spots it can't reach" cell: `python3 tools/report.py mobs unreachableSpot` (a drowned in the walled-off pit; it gives its first spot up 7-8 s after setting off, mostly spent swimming to the wall, with "can't reach its spot", and picks another).

### Restless lurking

Owner: "you have them fully parked in one position forever".

- **Unseen, it moves.** While nobody looks within 70 degrees of it (about the screen's edge; same points and sight test as the stare), it moves to another lurk spot:
  - with a 1-in-800 chance a tick (about every 40 s);
  - or 1 in 80 (about every 4 s) once its nearest player is more than 10 blocks from its spot, so it keeps up with someone walking along the shore.
  - The new spot is the usual search around that player, not the one it leaves, at most 16 blocks away. It goes under and swims there lying down. You notice it has moved when you look back.
- **Never quite still:** lurking, it drifts up to 0.15 blocks around its spot's centre on two slow waves, and with a 1-in-600 chance a tick (about every 30 s) dips under for 1-3 s.
- Pinned drowned (test station, client shots; `pinTo`) go back to their pinned spot after anything that takes them off it; ones set lurking by tests (`lurkAt`) hold still.

### Postures

- Owner: upright or lying. Vanilla's synced swimming flag is the posture: the server sets it (lying unless lurking or dragging in water).
- Client (`DrownedRendererMixin`, `DrownedModelMixin`, `client/drowned/DrownedPoses`): vanilla's 10-degree swim tilt is replaced by lying flat like a swimming player (85 degrees in water, 90 on land).
- **The crawl on land:** a sidewinding, staggered drag, a fast pull then a slow drag in each cycle, 0.55 cycles per block.
  - The body yaws 22 degrees side to side, rolls 12 degrees onto each shoulder and shifts its hips 0.12 blocks.
  - The arms reach ahead and pull alternately, the legs drag splayed, the head looks ahead.
  - Armor and the outer layer use the same model, so they follow.
- A crawling drowned makes no step sounds or step vibrations (vanilla skips both for swimming entities).

### Held by the ankles

Owner: the victim is held by the feet, not the shoulders.

- **Upright** (lurk spot, dragging in water): the victim's soles sit at the drowned's outstretched hands, 0.72 in front of it and 1.2 above its feet. That is vanilla's zombie arm pose, about 80 degrees forward from hanging, hands at about 1.25 above its feet. The victim floats above and in front of it and goes down feet first as it walks backwards into deep water.
- **Lying** (crawling on land): the victim's feet are at its hands on the ground, 1.2 in front of it (its arms reach past its head).
- Between the two postures the hold follows the drowned's swim amount (the posture easing in and out). Client and server both tick it, so it needs no syncing.
- Numbers in `DrownedTuning`: `HOLD_FORWARD` 0.72, `HOLD_UP` 1.2, `HOLD_LYING_FORWARD` 1.2, `HOLD_LYING_UP` 0 (code: `DrownedMixin.getPassengerAttachmentPoint`). No arm-pose code: vanilla's drowned arm pose already reaches the ankles, and the crawl's arms already reach ahead.
- Crosshair targeting still works for a held player: the drowned is below and behind them, and they look down at it (the drowned's box is clear of their eyes).
- In the 2-deep shallows a freshly grabbed player's head is above the water for a moment; they go under as it backs into deeper water. In 3-deep or deeper water they're under at once.
- Not done: the victim keeps a standing pose (no flailing arms, no lying-on-the-back pose when dragged over land).

### Why the victim rides the drowned

Player movement is client-authoritative. Riding makes the position exact on both sides with no rubber-banding: each side computes the passenger's place from the vehicle (`getPassengerAttachmentPoint` override, no syncing), the passenger can't swim, and vanilla's air rules keep running. The alternative, server-sent motion every tick, is a spring the client fights and lags at high ping. What riding needs:

- `PlayerGripMixin`: sneaking doesn't dismount from a drowned (`Player.wantsToStopRiding`).
- `ProjectileUtilGripMixin`: vanilla's crosshair pick skips your own vehicle; a drowned is never "your ride", so a held player can hit it.
- `DrownedMixin`:
  - no controlling passenger (a held villager would otherwise take over its movement goals);
  - lets go where the victim is (not on top of its head);
  - throws off a passenger it doesn't hold (from a save).
- Client:
  - a held player or humanoid isn't drawn sitting (`HeldVictimPoseMixin`);
  - the "Press Shift to dismount" hint becomes "A drowned has you! Hit it hard and fast to break free" (`GrabbedHintMixin`, lang key `bubbas_reworked_mobs.drowned.grabbed`).
- Logging out while held saves you with the drowned (vanilla saves a player's vehicle); on return it lets go at once.

### The grip

Owner: drowned must be dangerous, and the grip meter visible.

- **Grip, 0-100 (`DrownedMind.grip`):**
  - Starts at **50** when a drowned grabs.
  - **Rises 0.25 a tick** while it drags (5 a second: half to full in 10 s if nobody fights).
  - **At 0 you're free:** every holder lets go and recoils. Riptide frees at once.
- **Hits loosen it** by 6 + 3 per point of damage (before armor):
  - axes x1.5;
  - +12 per level of Impaling, +10 per level of Knockback;
  - a hit on any holder counts, and so does anyone's hit (B18).
- **The danger follows the grip** (B19: the grip is the visible state; no drag timer). At 50 or less its hits use the start values; at 100, the full values; in between, a straight line. Its hits are a chance each tick (no fixed rhythm, B19):

| | grip 50 or less | grip 100 |
|---|---|---|
| Hit chance per tick | 1/50 (about every 2.5 s) | 1/10 (about every 0.5 s) |
| Damage per hit | 2 | 4 |
| Air knocked out per hit | 45 (1.5 bubbles) | 90 (3 bubbles) |

- **Air loss:** Respiration divides it by 1 + the victim's oxygen bonus. Water Breathing, Conduit Power and Breath of the Nautilus stop it (vanilla's "can't lose air" test). Otherwise drowning is vanilla's air rule: the victim's eyes are under water and they can't swim up.
- **What players see and hear as it tightens:**
  - more and harder hits;
  - a squeeze sound with each (the drowned's water ambient) that gets louder and lower;
  - bubbles stream off a victim under water every 2 ticks: 1, rising to 7 at full grip;
  - with the game rule on, the grip itself as a blue bar ("Meter look").
- Numbers in `DrownedTuning`: `GRIP_START`, `GRIP_RISE_PER_TICK`, `GRIP_RISE_PER_HELPER`, `HIT_CHANCE_PER_TICK`/`_FULL`, `HIT_DAMAGE`/`_FULL`, `HIT_AIR_LOSS`/`_FULL`, `ESCALATION_BUBBLES`.

### Death times

If the victim panics (nobody hits back), from `tools/drowned-danger.py`, a Monte Carlo over vanilla's air, drowning, armor and hurt-time rules with the numbers above. Medians, with the middle 80 % in brackets:

| Victim | 1 drowned | 2 drowned | 3 drowned |
|---|---|---|---|
| Unarmored | 8.5 s (7.2-9.8) | 6.0 s (5.2-6.9) | 4.9 s (4.2-5.5) |
| Full iron | 12.7 s (11.6-14.1) | | |
| Full diamond | 17.6 s (15.9-19.6) | | |
| Unarmored, Respiration III | 8.9 s (7.5-11.0) | | |
| Diamond, Respiration III | 24.3 s (21.4-27.5) | | |

The model assumes the victim is under water from the start; in 2-deep shallows their head is above water for the first second or two.

**Getting out** (fresh grab):

- One drowned: two iron axe hits (49.5 each) about a second apart; three or four iron sword hits (24 each, 1.6 a second) in about 2 s; fists (9 a hit, at most 2 a second through vanilla's hurt time) in about 4 s. All well inside the 8.5 s.
- Two holding: an axe takes about 4 hits (3.5 s), a sword about 3 s; fists can't win alone.
- Three holding: an axe takes about 5 s, against about 5 s to death. You need a friend.

### Others join in

Owner's call.

- **Joining:** a dragging drowned looks once a second (one box query, 16 blocks) for drowned already there and free: not vanilla, not riding, and idle, travelling or lurking. The nearest swim over (state JOIN: lying, 0.15 blocks a tick) and grab the other leg (state HELP).
  - At most 2 extras, so 3 holders in all.
  - No drowned are spawned for this.
  - Works on any victim the same way (passive mobs too, B18).
- **How it fits the riding hold (one vehicle):**
  - The first drowned stays the vehicle and is the only one that moves the victim.
  - Each extra holds a grip point at the victim's feet from the side (90 degrees round from the first one's grip, one on each side), level with the first. A spring keeps it there, facing the victim, upright in water, following as the first one drags.
  - Pulled more than 3 blocks off its point, it swims back.
- **Each extra holder:**
  - makes the grip rise 50 % faster (+0.125 a tick per extra);
  - divides hit points by 1 + 0.6 per extra (two holders: /1.6, three: /2.2);
  - makes the drag 35 % faster;
  - rolls its own hits on the same grip value, so more hits land.
- **Letting go:** there's one shared meter, held by the first drowned. When it reaches 0 (or Riptide fires, or the first one dies) everyone lets go and the extras recoil too. An extra lets go on its own if the first one stops dragging, the victim is gone, or it gives up swimming over (24 blocks away). Killing an extra removes it.
- Numbers in `DrownedTuning`: `DRAG_SPEED_PER_HELPER`, `GRIP_EXTRA_HOLDER_DIVISOR`, `JOIN_*`.

### Meter look

Owner: like the XP bar.

- Vanilla's boss-bar sprites, blue for the drowned grip and red for the creeper startle, with the 20-notch overlay: the XP bar's notched shape in vanilla colours, no new textures.
- Shown only with the game rule `bubbas_reworked_mobs:show_meters` on (default off). `meter/Meters.sync` sends a mob's value to the players tracking it only while the rule is on and only when its whole-number value changes; a 0 is sent once when it empties (or the rule goes off), so the client drops it.
- HUD bar under the crosshair (drawn like the boss bar).
- Above-head bars: small camera-facing quads (1 x 0.1 block, full-bright, within 32 blocks). A holding drowned's bar sits over its victim's head.

### Cost (per drowned)

- Idle: a players-list lookup once a second (phase-spread).
- Seeking: one spot search a second at most (40 columns x up to 10 block reads; shore check only on qualifying columns).
- Travelling: one path per try, at most one a second after a failed try (a players-list lookup per tick).
- Lurking: one 16-block entity box query every 4 ticks. Per thing found: a dot product, a block raycast only for those looking its way, and a line-of-sight check only for grabbable things within 4.5 blocks.
- Hunting: looking for a swimmer, once a second while idle, travelling or lurking with a player near: vanilla's nearby-players lookup (a sight line per player in range), and one 16-block entity query for passive mobs when no player is in the water. Chasing: one sight line a tick, vanilla's path every few ticks.
- Dragging: the deep-water search (121 columns x up to 24 block reads) once per grab and per arrival; no entity queries.

## Numbers (all in `DrownedTuning`; builder's starting values, owner to playtest)

| | Value |
|---|---|
| Health / armor / knockback resistance (vanilla 20 / 2 / 0) | 60 / 6 / 0.6 |
| Crawl speed on land | -40 % |
| Natural spawns past the cut cap | while fewer than 5 drowned within 48 blocks |
| Wakes (looks for a spot) with a player within | 32 blocks |
| Lurk spot | water exactly 2 deep, land within 3, 3-14 blocks from the player (best ~6) |
| Lurking: eyes above the surface | 0.12 |
| Sunk: head below the surface | 0.1, or on the floor and crouched |
| Stare cone / sense range | 25 degrees round 6 points / 16 blocks, every 4 ticks |
| Restless: moves when unseen (70 degrees) / following | 1 in 800 a tick (~40 s) / 1 in 80 (~4 s) past 10 blocks; new spot within 16 |
| Sway / dip | 0.15 blocks / 1 in 600 a tick for 1-3 s |
| Hunts swimmers from (vanilla 35) | players 32 blocks, passive mobs 16, in sight, afloat or under water |
| Hunt speed in water (vanilla drowned about 0.05 sideways; a player swims 0.11, sprint-swims 0.28) | 0.16 a tick, reached over 1 s |
| Hunt grab reach / gives up | 1.0 / 40 blocks away, or the victim 2 s out of the water |
| Surge reach | 4.5 blocks; victim between 1 below and 2.5 above the surface |
| Back turned | drowned more than 100 degrees from the victim's facing |
| Lunge speed / grab reach / leaves the water up to | 0.3 a tick / 0.8 / ~3.5 blocks |
| Drag speed (water / land) | 0.07 / 0.06 a tick |
| Deep water search | 21 x 21 blocks every 2nd column, 24 deep |
| Small hits | 1/50 a tick, 2 damage, 45 air at grip 50 or less; up to 1/10, 4 damage, 90 air at grip 100 |
| Grip | starts 50, free at 0, rises 0.25 a tick (+50 % per extra holder) |
| Per hit (loosens) | 6 + 3 x damage; axe x1.5; Impaling +12/level; Knockback +10/level; divided by 1 + 0.6 per extra holder; Riptide frees outright |
| Extra holders | up to 2 more, joining from 16 blocks; drag 35 % faster per extra |
| Recoil / victim lift | 0.5 / 0.3 a tick |
| Buried treasure trident | 10 % per chest |
| Limits: travel / lunge / hunt / drag and hold / join / back off / warded off | 30 s / 2 s / 30 s (then none for 3-5 s) / 60 s / 10 s / 3 s / 10 s |
| Beats: setting off / wind-up / hunt / joining / backing off / warded off | 0.5 s / 0.4 s / 0.5 s / 0.25 s / 0.5 s / 0.5 s |
| Can't get there | 3 failed paths 1 s apart (or 2 s without reaching the next path point); the spot skipped 1 min |
| Lunges or hunts at one victim that time out before it leaves them be | 2, then 30 s |
| Pushed off its spot (lurking) before it swims back | 2.5 blocks |
| Turning | 20 degrees a tick |
| Backing off | up to 8 blocks away |

Time to drown with nobody fighting: see "Death times" (about 8.5 s unarmored with one drowned).

## Builder's choices (the owner may want to change these)

1. **The victim rides the drowned** (see "Why the victim rides the drowned"), and sneaking can't get you off. The only ways out are the grip meter, Riptide, its death, or ender pearls/commands.
2. **When it leaves the water:** only to reach a victim at the edge (about 3.5 blocks from its spot at most), then it crawls back dragging them; a hunt follows a swimmer who climbs out for at most 2 s. Otherwise it stays in the water while a player is near; vanilla's own behavior (daytime "back to water", swimming up) runs when nobody is.
3. **Someone staring keeps everyone safe:** while anything is staring at it, it won't surge at anyone (`WATCHED_BLOCKS_SURGE`). "Watch the water for your friend."
4. **Passive mobs count as watchers too** (B18): a cow looking at it makes it sink, a cow with its back turned gets grabbed. Creative players' stares count (so the owner can try the sinking); creative players are never grabbed (they can't drown).
5. **Sunk = on the floor and crouched** in 2-deep water: a standing drowned is 1.95 tall and 2-deep water's surface is 1.89 above the floor, so standing alone leaves its scalp at the surface. The crouch is the vanilla pose (its hitbox doesn't change).
6. **It lurks day and night** (vanilla drowned are only aggressive at night or when you're in water). In daylight a drowned that comes up the bank burns (vanilla).
7. **Tridents:** none at spawn; one it picks up is held, never thrown. Spawner drowned keep vanilla tridents.
8. **Hit with no victim from dry land, it backs off and moves to another spot** (no free hits on a sitting target), rather than charging; mid-lunge it carries on. Hit by someone in the water with it, it hunts them.
9. **Hits are a chance per tick, not a timer** (B19).
10. Spectators don't wake drowned, stare, or get grabbed.
11. The mind (spot, grip) isn't saved; a reloaded drowned looks for a spot again and lets go of anything riding it.
12. Lying uses vanilla's swimming flag, so a lying drowned is silent to sculk (no step vibrations) and its hitbox stays upright-sized while it crawls.
13. **The danger starts counting at grip 50**, not 0, so a fresh grab has the start values. Hitting it below 50 doesn't make its hits weaker than the start values, but brings it closer to letting go.
14. **Extra holders make it harder both ways:** the grip rises faster and your hits count for less, and the extras add their own hits. Fists can't beat two holders alone.
15. **Axes x1.5, not x2:** a fresh grab still needs two axe hits (with x2, one axe hit from 50 would free you at once).
16. **The extras hold the sides of the feet, not the vehicle slot:** the riding hold has room for one vehicle, so only the first drowned moves the victim; the extras follow it.
17. **Meters show for creative players and spectators too** (it's a debug and playtest view behind a rule that's off by default).
18. **The lunge has a 0.4 s wind-up** (it comes up and turns, with a splash), and a stare during it sends it back under: a tell you can hear with your back turned, and the peekaboo still works at the last moment.
19. **Two lunges that can't reach a player** (behind a fence, up a high bank) and it leaves that player be for 30 s, instead of hopping at the fence until they leave.
20. **Sneaking players are noticed at 80 % of the range, invisible ones only within about 2 blocks** (vanilla's visibility rule); sneaking doesn't hide a turned back at the edge.
21. **Every hold ends by 60 s**, past every death time, so a victim it can't drown (Water Breathing and Resistance, say) is let go in the end.
22. **After letting go, missing or being hit it backs off for 3 s** under the water before it lurks again, instead of turning straight round.

## Not vanilla, and why

- **The hunt's speed in water** is set by the mind (velocity toward the victim, or toward the next node of vanilla's path when it can't see them): vanilla's drowned swim control pushes sideways by the distance to the next path node times 0.005, about 0.05 blocks a tick, which never catches a swimmer (vanilla drowned are a threat through tridents, which ours don't throw). Targeting, pathing and the walk on land are vanilla's (`setTarget` and its melee chase goal).
- **Lurk spots (`LurkSpots.find`) are random columns round the player, not `DefaultRandomPos`/`LandRandomPos`:** vanilla's helpers sample around the mob, try 10 times and keep the best pathfinding value; a lurk spot is around the player, needs an exact water shape few columns have (40 tries) and is scored by distance to the player. Vanilla drowned's own water finder (`DrownedGoToWaterGoal.getWaterPos`) is the same kind of hand-rolled random offsets. None of them checks reachability; `Travel` (with `Attempts`) does.
- **Rising over a ledge** (`DrownedMixin`, `travelInWater` TAIL): the move control steers to the next path node's height, which at a pit's lip is exactly the ledge's top, so a drowned swimming into it eased up from below and hovered for good with its feet a hair under the lip. Vanilla's fix (`LivingEntity#jumpOutOfFluid`) fires only with open air above, and vanilla drowned skip it while swimming. So: blocked sideways, heading level or up, room above: it drifts up a little.
- **The deepest-water search** is a fixed grid of columns (`BlockPos.betweenClosed`) measuring depth: vanilla has no "deepest water nearby" search.
- **Steering by velocity** while lurking, lunging, dragging and holding on (a spring at the spot, the lunge, backing away while facing the victim): vanilla's move control can't hold a float height or move backwards. Travelling and backing off use vanilla's path navigation; turning still goes through `Mth.approachDegrees` and the look control.

## Test world station idea (designed, not built)

"The drowned shore":

- A small pond with a 2-deep shelf by a grass bank and a deep middle.
- One drowned pinned to a lurk spot (`DrownedMind.pinTo`: keeps its spot with no player near).
- A villager on the bank behind a fence, facing the water, so the drowned sinks while the villager watches.
- Shots: from the bank (head just showing), and from the side at water level.

## Milestone test objectives

- **Core** (every build, `ReworkedMobsCoreGameTest`): `drownedGrabsAndDragsToDeepWater`. A survival player at the edge with their back turned is grabbed within 4 s, held the whole way despite sneaking, and dragged backwards out over the pit, eyes under water, drowned upright; done as soon as it gets there.
- **Milestone** (`DrownedGameTest`):
  - `gripLoosensWithHitsAndTightensWhileDragging`
  - `secondDrownedJoinsAndHoldsHarder`
  - `staredAtItSinks`: stared at, sunk and crouched with its head at or under the surface; looked away from, eyes above the surface and upright.
  - `gripTightensToFullAndHitsHarder`: starts from a second short of full grip, not 10 s of dragging.
  - `swimsToALurkSpotNearThePlayer`: from the deep pit to the shallows by the shore, facing it. This also covers, statistically, a drowned swimming out of a pit getting over the lip onto 2-deep shallows (a deterministic start under the lip didn't reproduce the hover, so there's no separate test).
  - `onlyBacksTurnedAreGrabbed`: facing it, or creative, not grabbed.
  - `hitsKnockAirOutUnlessWaterBreathing`
  - `gripPointsFavourAxesImpalingKnockback`
  - `strongerAndNoTridents`: 200 natural spawns, tuned health and armor, no tridents.
  - `spawnerDrownedStayVanilla`: spawner and trial spawner drowned get the vanilla flag, 20 health, tridents possible; the flag survives a save.
  - `savedWhileLurkingHasGravityAfterReload` (own environment `drowned_reload`): lurking switches gravity off; saved and loaded, it has gravity again (`DrownedMixin.readAdditionalSaveData`).
  - `releaseLiftReachesTheHeldPlayer` (`drowned_release`): a recoil release lifts a held survival player by 0.3 and sets vanilla's knockback flag (`syncVelocity`), so the player's own game gets it.
  - `buriedTreasureCanHoldATrident`: buried treasure holds a trident entry at `TREASURE_TRIDENT_CHANCE` (structure, no rolling).
  - `huntsASwimmerAndGrabsThem` (`drowned_hunt`): a player under water in the pit is hunted from the pit floor and grabbed within 15 s, never hit, and the chase target is dropped once it holds them.
  - Player-action cells (ways out):
    - `givesUpAnUnreachableSpotAndPicksAnother`: the pool walled off from the pit, a player standing still on the bank; it gives the first spot up within the travel limit for can't-get-there (a few paths, not one a tick), picks another, never lurks.
    - `lungeAtAFencedPlayerEndsInTime`: a turned back at the edge starts a lunge; the player steps back behind a fence during the wind-up; the lunge ends within its limit, it backs off, the player is never grabbed.
    - `heldPlayerGoingCreativeIsLetGo`: a held survival player who switches to creative is let go within a second; it backs off.
    - `wardedOffItLeavesEveryState`: an avoid target in its brain (what a Totem of Warding's pulse leaves) takes it out of LURK, DRAG (letting the villager go), RETREAT and TRAVEL within 2 ticks, and it rests (IDLE) once the avoid target expires. Totems & Artifacts' `WardingGameTest.pulseMakesADraggingDrownedLetGo` (`-PwithMobs`) checks a real pulse: the held holder is let go within 3 ticks and the drowned backs off.
  - Trace (`DrownedReports.unreachableSpot`, `python3 tools/report.py mobs unreachableSpot`): the walled-off scene as a timeline. Trace `DrownedReports.swimmerHunt`: the swimmer column.
  - Tests use their own structure `drowned_pool` (land, 2-deep shallows, an 8-deep pit), not one dug under the shared field: digging below a shared structure leaves blocks the runner never clears and made `SleeperNoiseGameTest.strongLightCalmsSleepersInWorld` fail every run.
- **Client** (`DrownedClientGameTest`, client part `drowned`). Screenshots (previews kept in `docs/previews/drowned/`):
  - `drowned-lurk`, `drowned-lurk-low`: upright, head above water;
  - `drowned-sunk`: a villager stares, under the surface;
  - `drowned-grab`: surged at a villager with its back turned;
  - `drowned-drag-deep`: upright under water holding it;
  - `drowned-swim`: lying, swimming to its spot;
  - `drowned-crawl-side`, `drowned-crawl-front`: lying, crawling on land, at night;
  - `drowned-held-player`: the camera player held, third person, with the grabbed hint.
- **Not yet tested (objectives):**
  - A hunt ends within a second of its limit, of the victim going creative, and 2 s after they leave the water; two timed-out hunts and it leaves them be.
  - Hit by a swimmer while idle or lurking, it hunts them; hit from land, it backs off.
  - A passive mob afloat within 16 blocks is hunted with a player near, and not without one.
  - Two drowned hunting one swimmer: the second takes the other leg.
  - Riptide frees a held player and launches them.
  - Knockback and Impaling hits in a live grab.
  - A held player can target the drowned with the crosshair (client).
  - It crawls back down the bank dragging a victim.
  - Hit from the shore (lurking, travelling or idle), it backs off and lurks somewhere else.
  - Two timed-out lunges at one player and it leaves them be for 30 s.
  - A drag that goes past 60 s lets go.
  - A reloaded drowned throws off a saved passenger.
  - The held player isn't drawn sitting.

## Bogged

Bogged lurk and ambush like the drowned, in swamp water and mud by reeds, but never grab: `bogged/BoggedLurk`. Spec and numbers in `specs/undead/variants.md` "Undead variants".

## Open

- Owner to playtest the numbers (all in `DrownedTuning`): health and armor, drag speed, the grip's rise and the per-hit points, the death times.
- Owner to review the builder's choices above, in particular: when it leaves the water (only to reach a victim at the edge), someone staring keeps everyone safe, it lurks day and night, and the danger counting from grip 50.
- Owner: grab by the feet is built; a flailing or lying-on-the-back pose for the held victim is not (say if wanted).
- Test world "drowned shore" station: not built; build it when the owner wants to playtest drowned there.
- Compatibility: Armored Foes (gives mobs armor) with the stronger drowned, before release.
