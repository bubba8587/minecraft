<!-- dte:C1,B15,B17,B18 -->
# Spiders: cave nests

Part of the [Reworked Mobs: spiders spec](README.md).

- **A web nest clings to the ceiling of tall cave rooms** (worldgen). It's **decently common**, and only at the **top of tall rooms**, so there's a long drop under it. Cobweb blocks for the sticky core (owner: string looks bad in game), plus the spun webs below.
- **Sleeper spiders** hang still in the nest, like the sleeping undead (`specs/undead/README.md`). The nest occasionally gains a new one over time (owner: "should occasionally spawn from it"), but only back up to the 2-3 it started with: its spiders that dropped and are still alive count (owner: "spawns up to the 2-3 it started with").
- **The drop:** when a player walks underneath, a sleeper **drops fast, vertically oriented (head down), with a thread attached** up to the nest, to hit them once.
  - **It misses:** it **hangs on its thread for about a second** at the bottom of the drop (owner: the animation looks better), then the thread breaks and it becomes a **normal spider** on the ground.
  - **It lands the hit:** it **latches on** (owner: not expected to be very likely, since it has to actually hit). It reuses the drowned grab (`specs/drowned/README.md`, `drowned/DrownedMind`), but pulls **upward**: it reels the victim **up the thread into the nest**, where it keeps attacking among the cobwebs.
- **Reeling backwards (owner):** a spider hauling a victim up climbs **rear-first**, facing down at its victim, and the **thread comes out of its abdomen** ("the string comes out of their butt"). The same goes for the drop and the dangle, and for a giant spider hauling livestock.
- **The thread:** a visible line from the spider to the nest while it drops and while it reels. How it's drawn is technical; vanilla's lead and fishing-line rendering are the obvious models (B17).
- What escapes a latch: the same rules as the drowned grab (hurting it enough, etc.). Builder adapts them and lists the choices.

## Step 1 as built: cave nests

Player-facing: `player-docs/Projects/Bubba's Reworked Mobs/Spiders.md`. Numbers in `spider/SpiderTuning`.

### Numbers (SpiderTuning)

| What | Value |
|---|---|
| Chance a chunk has a nest | 17 % (6 tries per chunk to find a tall room) |
| Height band | y -52 to 56 |
| "Tall room" | at least 10 blocks of air under the ceiling, and open air 3 blocks out on all four sides, 2 below the ceiling |
| Cobwebs per nest | 9-15 within 3 blocks of the middle (a few hang a second block down near the middle) |
| Sleepers | 2-3 at worldgen; refills back to that many of its spiders alive, dropped ones included |
| Trigger | a non-spectator player within 2.5 blocks horizontally, anywhere below the nest; checked every 4 ticks; 40-tick gap between drops |
| Drop | 0.9 blocks a tick, straight down; bite 4 |
| Miss | stops 1 block above the floor (or level with the target), hangs 20 ticks, then snaps |
| Reel | 0.12 blocks a tick up the thread (a 13-block room takes about 5 s) |
| Grip | starts 50, +0.2 a tick, full 100; bites 3-8 % a tick, 2-4 damage (from a fresh grip to a full one); a hit loosens it by the drowned's points (`DrownedMind.gripPoints`) x 0.45 (`GRIP_HIT_FACTOR`, see [harder to escape](cocoons.md#harder-to-escape-owner)) |
| Refill | checked every 200 ticks, 4 % chance, only with no player within 12 blocks of the nest or of the room below it |

### Builder's choices

- **(builder) Sleepers are entities, not blocks.** The sleeping undead are blocks, but a spider variant would mean a new registered block (B15 needs the owner's go-ahead first) and a spider block renderer. Instead, a sleeper is a real spider entity with no AI, no gravity, persistent and asleep. It's cheap: it does nothing while asleep, and persistent mobs don't count against the mob cap. It's drawn upside down with vanilla's flip. If the owner wants block sleepers like the undead, that's a later swap.
- **(builder) A nest has an invisible "brain" entity** (`spider_nest`) at its middle. It watches the floor under it (one entity box query every 4 ticks), picks which sleeper drops, and refills. Nothing is drawn for it, and it can't be hit.
- **(builder) Trigger area and which sleeper drops:** the closest one above the player, horizontally.
- **(builder) Grip and escape rules** are copied from the drowned (start 50, rises, hits loosen it), with spider numbers: slower rise, bites instead of air loss, hits count for less (x0.45). Riptide isn't a way out (no water).
- **(builder) After any let-go, a miss or a lost victim** the spider hangs on its thread a second, then turns into a vanilla spider, persistent (it doesn't despawn), and targets the player it held.
- **(builder) A short hiss before the drop:** a sleeper set off by its nest hangs still for a quarter second (5 ticks), hissing, before it lets go.
- **(builder) Nest spiders drop vanilla spider loot.**
- **(builder) The player a sleeper drops on gets the `spider_nest_drop` event** (`NestSpider.drop`), which opens the Field Guide's spider page ([events](../advancements/reworked-mobs.md#events-for-the-field-guide)).
- **(builder) The victim hangs below the spider,** head just under it.
- **(builder) A sleeper saved mid-drop or mid-hold** goes back to sleep where its thread is tied, and the victim is not kept.
- **(builder) The thread** is a straight off-white line, drawn like vanilla's fishing line (B17).
- **(builder) Worldgen:** placed in `UNDERGROUND_DECORATION`, overworld only, every overworld biome (deep dark included).

### How it's built

- `spider/NestSpider` (extends vanilla `Spider`, implements `grip/Gripper`): its mind ([below](#the-nest-spiders-mind)) is synced to the client with the thread's anchor. It moves itself during the drop and reel (no AI means no physics of its own).
- `spider/SpiderNest`: the brain entity, invisible and untouchable at the nest's centre just under the ceiling. Every `NEST_SCAN_TICKS` (4) one box query for players below; with one there it drops the sleeper hanging closest above them. It keeps a list of its spiders (hanging, or dropped and turned vanilla, handed over at the conversion) and forgets one only when it's surely gone (`world/Absence`, as a lair does its giant). Now and then, with nobody in or near its room (the 12 blocks are measured from the whole drop below it, not only from the ceiling), it hangs a new sleeper while fewer are alive than it started with. A new sleeper goes in one of the 9 spots round the centre, under the ceiling, only where its own body (Stormie's size) is clear of blocks and two steps from any other sleeper, worldgen's spacing (`NestSpider.fits`; worldgen checks the same). A sleeper's anchor is a block position (`DATA_ANCHOR`): a float lost the half block far from spawn. A nest from before the list counts every spider in its room the first time it's loaded and keeps 2-3. It goes when its cobwebs are mined out. Not a mob: no AI, no mob cap, nothing rendered.
- `spider/SpiderNestFeature`: worldgen, once per chunk (empty placement list, so the origin is the chunk's corner) rolling `NEST_CHUNK_CHANCE`; a few random columns are searched top-down for a ceiling with a long open drop under it and open air around it.
- `grip/Gripper`: a marker interface, so the shared grip mixins apply to spiders as well as drowned: `PlayerGripMixin`, `ProjectileUtilGripMixin`, `HeldVictimPoseMixin` and `GrabbedHintMixin`. These four drowned-era mixins check `Drowned || Gripper`.
- Client: `client/spider/NestSpiderRenderer` (vanilla spider model; upside down asleep; head down dropping and dangling; head up reeling; the thread line). The brain uses `NoopRenderer`.
- Entity types `bubbas_reworked_mobs:nest_spider` (name "Spider") and `bubbas_reworked_mobs:spider_nest`. Loot table `entities/nest_spider` is a copy of vanilla's spider table.

### Tests

- Core: `spiderSleeperDropsLatchesAndReelsUp` (a survival player under a nest is dropped on, latched, bitten and reeled up more than 8 blocks into the nest).
- Milestone (`SpiderGameTest`):
  - `aMissTurnsItIntoAVanillaSpider` (hangs on its thread first, then becomes a vanilla spider with AI).
  - `hitsBreakTheGrip` (four iron axe hits free you; it turns vanilla).
  - `heldPlayerGoingCreativeIsLetGo` (held on the thread, a player who goes creative is let go within a second; the spider dangles).
  - `cocoonedPlayerGoingCreativeIsLetOut` (a cocooned player who goes creative drops out within a second).
  - `releasePushReachesTheHeldPlayer` (a broken grip pushes the hanging player off at `RECOIL_SPEED`, out the way the spider faces since the victim hangs straight under it, with vanilla's knockback flag `syncVelocity` set so the player's own game moves).
  - `aNestRefillsOnlyBackToItsStartingCount` (refills stop at its starting count; a dropped spider still alive holds its spot; a gone one frees exactly one).
  - `aNestDoesNotRefillWithAPlayerInItsRoom` (a player on the floor of a 14-high room, out of drop reach and over 12 blocks from the nest, still stops refills).
  - `aNestOnlyHangsSleepersWhereTheyFit` (none while every spot is rock; then one in the only open spot).
  - `aSleeperHurtByNoOneStaysAsleep` (suffocation damage doesn't drop it).
  - `nestsGenerateAtTheTopOfTallRooms` (cobwebs, one brain and at least 2 sleepers in a 14-high room; none under a 5-high ceiling).
- Client part `spiders`: spider-nest, spider-nest-close, spider-drop, spider-dangle, spider-latch, spider-held, spider-held-below. Checked by eye:
  - Sleepers hang upside down in the cobwebs.
  - The dropping spider points head down, and the reeling one head up, with the thread to the nest.
  - The missed spider dangles above the floor.
  - The pig hangs below the spider as it's reeled up, and is held in the nest among the webs.
- Milestone objectives (no test yet):
  - Refill adds a sleeper only with no player near.
  - A mined-out nest's brain goes away.
  - A shot sleeper drops on its shooter.

## The nest spider's mind

`NestSpider.Phase` on `Phases` (`nest spider`), ticked in `NestSpider.tick`. The rules: [mob behaviour](../mob-behavior.md). Numbers in `SpiderTuning`.

### Player-action table

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Walks under the nest |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **SLEEPING** (in the nest) | Sleeps | Sleeps (unless right under it) | Sleeps (the nest feels feet, not sight) | Sleeps | Drops on the attacker (DROPPING) | Drops on the shooter | Sleeps | Sleeps; creative and spectator players don't set it off | - (asleep in the ceiling) | - | Sleeps | Underground: no change | The closest sleeper above them drops (DROPPING) |
| **DROPPING** (a 5-tick hiss, then the fall, at most 6 s) | It falls straight down: a miss (DANGLING) | Lands on them: a bite, and it latches on (REELING) | As walks away | As walks away | Falls on | Falls on | A miss (DANGLING) | Can't latch on: DANGLING | - | Lands on the wall's top or misses (DANGLING) | Latches onto whoever it lands on | No change | - |
| **REELING** (up the thread with a victim, at most 30 s) | - (held) | - (held) | - | - | Grip loosens (anyone's hit, x0.45 a drowned's); at 0 it lets go with a push (DANGLING) | As melee | Victim gone: DANGLING | Let go at once (DANGLING) | - | - | Their hits loosen the grip too | No change | - |
| **DANGLING** (on its thread, 1 s) | Hangs, then the thread snaps: a vanilla spider | As walks away | As walks away | As walks away | As walks away | As walks away | As walks away | As walks away | - | - | As walks away | No change | - |
| **WAITING** (by its cocoon, 30 s) and **FEEDING** (biting it, at most 60 s) | Waits or feeds | Waits or feeds | Waits or feeds | Waits or feeds | Drops (DANGLING) and fights: a vanilla spider on the attacker | As melee | The cocoon's victim gone: with a player within 8, DANGLING; else back to sleep | The cocoon lets a creative player out; then as cut free | - | - | Waits or feeds | No change | Waits or feeds |

When the thread snaps the spider turns into a vanilla spider (persistent, no fall damage from the thread), which targets the player it held or the one who disturbed it, if that player is still a fair target.

### States (the `Phases` builder in words)

- **SLEEPING:** open-ended (asleep: no AI, no gravity, held at its anchor). Its `SpiderNest` drops it on a survival player under the nest (`EntitySelector.NO_CREATIVE_OR_SPECTATOR`, skipping warded players and warded sleepers); a hit from an attacker drops it on them unless warded; damage from no one (suffocating, fire, drowning) hurts it but doesn't wake it. Entering it lets go of anything held and hangs it back at its anchor.
- **DROPPING:** limit `DROP_TICKS` (120) → DANGLING. Beat `DROP_BEAT` (5): it hangs still, hissing, then lets go. Falls `DROP_SPEED` (0.9) a tick with collision; latches onto a player or animal it lands on if they're grabbable (`TargetingConditions.forCombat()` without sight, visible, not riding or ridden); just above the floor or level with its target: DANGLING.
- **REELING:** limit `REEL_TICKS` (600) → DANGLING. Each tick: the victim still rides it and is still holdable by the same combat test (a player who goes creative or spectator is let go); the grip tightens and it bites; at its anchor it cocoons the victim: WAITING.
- **DANGLING:** limit `MISS_DANGLE_TICKS + DANGLE_GRACE_TICKS` (60) → SLEEPING. Entering it lets go of a victim (pushed off after a broken grip). After `MISS_DANGLE_TICKS` (20) the thread snaps and it is a vanilla spider; the limit only catches a spider that can't be converted.
- **WARDED:** entered from any state when `Warded.isWarded` fires (a Totem of Warding pulse or ward area). Entering it releases any held victim, clears `cocoon`/`lastHeld`, and retreats up its thread toward its ceiling `anchor` at 2× `REEL_SPEED` rather than snapping into a hostile vanilla spider; returns to SLEEPING once the scare ends.
- **WAITING:** planned `COCOON_WAIT_TICKS` (600) → FEEDING.
- **FEEDING:** limit `NEST_FEED_TICKS` (1200) → SLEEPING. A 3-damage bite every 40 ticks. Hit while waiting or feeding → DANGLING.
- Saved mid-drop or mid-hold, it loads asleep at its anchor; the victim isn't kept.

### Not vanilla, and why

- **Moved by hand:** a spider on a thread has no vanilla movement (no AI while it's ours), so its drop, reel, dangle and hang are position writes; its facing is set once when it's hung and never turns.
- **Who it can hold:** players and animals by vanilla's combat rules (`TargetingConditions.forCombat()`), not a hand-rolled creative check.
