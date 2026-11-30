# Reworked Mining: telling "won't drop" from "slow" (design, 2026-11-29)

Design for the planned item in `specs/reworked-mining.md` ("Planned: make 'won't drop' easy to tell from 'slow'"). Owner's calls: **copper is not buffed**, and the fix is **a mix of speed balance and a hit cue**. Everything marked **(designer)** is my choice, for the owner to confirm or change. Nothing here adds a tooltip line or a block.

## 0. A correction first: the incorrect-tool rate is not "speed 1"

The spec and the brief say a copper pickaxe on a gold block takes "about 15 s, vanilla's incorrect-tool rate". **It takes 3.0 s.** Checked in the 26.3 source:

- `ToolMaterial.applyToolProperties` gives every pickaxe two rules: `deniesDrops(incorrect_for_<tier>)` (no speed) and then `minesAndDrops(mineable/pickaxe, tierSpeed)`.
- `Tool.getMiningSpeed` takes the first rule **that has a speed**, so the "denies drops" rule is skipped and the wrong-tier pickaxe keeps its full tier speed (copper 5).
- `BlockBehaviour.getDestroyProgress` = `player.getDestroySpeed(state) / hardness / (hasCorrectToolForDrops ? 30 : 100)`. The only vanilla penalty for a wrong tier is dividing by 100 instead of 30: 3.3x slower.
- So copper on a gold block is 5 / 3 / 100 per tick, 60 ticks, **3.0 s**, no drop. The 15 s figure is a bare hand (speed 1) in vanilla.

The same goes for Efficiency: **vanilla does add Efficiency to a wrong-tier tool** (`Player.getDestroySpeed` adds `mining_efficiency` whenever the tool's speed is above 1, and a wrong-tier pickaxe's is). What Efficiency skips is a wrong *type* of tool (a pickaxe on a log, speed 1). Our curve does the same: `MiningCurve.speed` multiplies a wrong-tier tool by its tier factor and Efficiency.

That makes the problem worse than it looked: a wrong-tier tool on our curve is often *faster* than slow mining that does drop.

## 1. Break times today

Seconds on the ground, no Haste, no Efficiency, from `MiningTuning` plus vanilla's formula (ticks = ceil(1 / progress per tick), / 20). Our factors: stone-type blocks (`#harsh_stone`, which includes the stone ores) use the tier's stone factor, `#harsh_deepslate` the deepslate factor, everything else (obsidian, metal blocks, ancient debris) "other". Harvest levels are vanilla's `needs_*_tool` tags, plus our `#harsh_deepslate` in `incorrect_for_wooden_tool` and `incorrect_for_gold_tool`. Quartz harvests like iron (`INCORRECT_FOR_IRON_TOOL`).

**Bold with x = no drop.** Plain = drops.

| Block (hardness) | Fist | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| stone (1.5) | **46.9 x** | 3.5 | 0.3 | 0.8 | 0.5 | 0.4 | 0.4 | 0.3 | 0.2 |
| deepslate (3) | **93.8 x** | **22.8 x** | **3.8 x** | 9.0 | 2.2 | 1.9 | 1.9 | 0.6 | 0.5 |
| cobbled deepslate (3.5) | **109 x** | **26.6 x** | **4.5 x** | 10.5 | 2.6 | 2.2 | 2.2 | 0.7 | 0.5 |
| iron ore (3) | **93.8 x** | **22.8 x** | **1.9 x** | 1.7 | 0.9 | 0.8 | 0.8 | 0.6 | 0.5 |
| gold ore (3) | **93.8 x** | **22.8 x** | **1.9 x** | **5.6 x** | **3.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate gold ore (4.5) | **141 x** | **34.1 x** | **5.7 x** | **45.0 x** | **11.2 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| diamond ore (3) | **93.8 x** | **22.8 x** | **1.9 x** | **5.6 x** | **3.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate diamond ore (4.5) | **141 x** | **34.1 x** | **5.7 x** | **45.0 x** | **11.2 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| redstone ore (3) | **93.8 x** | **22.8 x** | **1.9 x** | **5.6 x** | **3.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| obsidian (50) | **385 x** | **179 x** | **20.9 x** | **83.3 x** | **50.0 x** | **41.7 x** | **41.7 x** | 9.4 | 7.6 |
| gold block (3) | **23.1 x** | **10.8 x** | **1.2 x** | **5.0 x** | **3.0 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| iron block (5) | **38.5 x** | **17.9 x** | **2.1 x** | 2.5 | 1.5 | 1.2 | 1.2 | 0.9 | 0.8 |
| diamond block (5) | **38.5 x** | **17.9 x** | **2.1 x** | **8.3 x** | **5.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| raw gold block (5) | **38.5 x** | **17.9 x** | **2.1 x** | **8.3 x** | **5.0 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| ancient debris (30) | **231 x** | **107 x** | **12.5 x** | **50.0 x** | **30.0 x** | **25.0 x** | **25.0 x** | 5.7 | 4.5 |

### Where the confusion is

The player judges by how long things usually take, not against a tool they don't have. Slow mining that *does* drop runs up to about 9-10.5 s (stone pickaxe on deepslate and cobbled deepslate) and 13.5 s (stone pickaxe on deepslate iron, copper or lapis ore). Any no-drop cell under roughly 15 s reads as "slow but fine":

- **Gold pickaxe, everything it can't harvest:** 1.2-5.7 s. The worst row: a gold pickaxe on deepslate (3.8 s, nothing) beats a stone pickaxe on deepslate (9 s, drops), and a gold pickaxe on a gold block takes 1.2 s for nothing.
- **Stone and copper on the iron-level ores and blocks:** gold, diamond and redstone ore 3.0-5.6 s; gold, diamond and raw gold blocks 3.0-8.3 s; copper on deepslate gold or diamond ore 11.2 s. This is the owner's case.
- **Wood on gold, iron, diamond and raw gold blocks:** 10.8-17.9 s.
- **With Efficiency it gets much worse:** Efficiency V copper on gold ore takes 0.75 s for nothing; Efficiency V gold on deepslate 0.9 s; Efficiency V iron on obsidian 9.8 s, quicker than a bare diamond pickaxe (9.4 s, drops) feels.

Already clear, and left alone: fists everywhere (47-385 s), wood on stone-type blocks (23-34 s), stone on deepslate ores (45 s), iron on obsidian (41.7 s), anything on obsidian below iron.

## 2. The speed rule: a no-drop floor

**Rule (designer):** when a tool is meant for a block (its own speed on it is above 1, so it's the right *type*) but too weak to harvest it, it takes **at least 30 seconds**, on the ground and before Haste. Two limits:

- **never slower than a bare hand** on that block, and
- **never faster than it already is**, so cells that already take longer (fists, wood on stone ores, iron on obsidian) don't change.

Plain words for the owner: "If your tool can't harvest it, it takes half a minute, or as long as punching it if that's quicker."

Why these numbers:

- **30 s** is a bit over twice the slowest mining that drops (13.5 s) and over three times the common slow case (stone on deepslate, 9 s). The owner felt 9 s and 15 s were alike, so the gap has to be big. At 30 s the crack overlay moves one stage every 3 s, which is visibly "this isn't working".
- **A floor in seconds, not a ratio to the slowest harvester.** Rejected: "no faster than K times the weakest tool that can harvest it". Iron takes 0.75 s on gold ore, so even 4x that is 3 s, which is today's copper number and still confusing. The player's sense of time is absolute.
- **Rejected: "wrong tier mines at fist speed".** It's 94-141 s on ores but only 23 s on a gold block (fists use the gentle "other" factor there), and it would push iron on obsidian from vanilla's 41.7 s to 385 s, which isn't needed: that one is already clear.
- **The bare-hand limit** keeps the invariant that a tool is never worse than a fist. It only matters for "other" blocks of hardness under about 4 (gold, lapis and copper blocks, crafter); of the table's blocks only the gold block lands below 30 s (23.1 s, still about 7.7x today's 3 s). Open question 2 is whether to drop it so the gold block is 30 s too.
- **Copper gains no harvest levels.** Nothing changes for tools that can harvest.

Constant: `MiningTuning.NO_DROP_FLOOR_TICKS = 600` **(designer)**. The rule as a speed: `speed = min(speed, max(fistSpeed, hardness * 100 / NO_DROP_FLOOR_TICKS))`.

### Break times after the change

Changed cells are the bold ones that now read 23.1 or 30. Everything plain (drops) is untouched. Values of 30.1 are float rounding of the same 600-tick floor.

| Block (hardness) | Fist | Wood | Gold | Stone | Copper | Quartz | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|---|---|---|
| stone (1.5) | **46.9 x** | 3.5 | 0.3 | 0.8 | 0.5 | 0.4 | 0.4 | 0.3 | 0.2 |
| deepslate (3) | **93.8 x** | **30 x** | **30 x** | 9.0 | 2.2 | 1.9 | 1.9 | 0.6 | 0.5 |
| cobbled deepslate (3.5) | **109 x** | **30 x** | **30 x** | 10.5 | 2.6 | 2.2 | 2.2 | 0.7 | 0.5 |
| iron ore (3) | **93.8 x** | **30 x** | **30 x** | 1.7 | 0.9 | 0.8 | 0.8 | 0.6 | 0.5 |
| gold ore (3) | **93.8 x** | **30 x** | **30 x** | **30 x** | **30 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate gold ore (4.5) | **141 x** | **34.1 x** | **30 x** | **45.0 x** | **30 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| diamond ore (3) | **93.8 x** | **30 x** | **30 x** | **30 x** | **30 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| deepslate diamond ore (4.5) | **141 x** | **34.1 x** | **30 x** | **45.0 x** | **30 x** | 2.9 | 2.9 | 0.8 | 0.7 |
| redstone ore (3) | **93.8 x** | **30 x** | **30 x** | **30 x** | **30 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| obsidian (50) | **385 x** | **179 x** | **30 x** | **83.3 x** | **50.0 x** | **41.7 x** | **41.7 x** | 9.4 | 7.6 |
| gold block (3) | **23.1 x** | **23.1 x** | **23.1 x** | **23.1 x** | **23.1 x** | 0.8 | 0.8 | 0.6 | 0.5 |
| iron block (5) | **38.5 x** | **30 x** | **30 x** | 2.5 | 1.5 | 1.2 | 1.2 | 0.9 | 0.8 |
| diamond block (5) | **38.5 x** | **30 x** | **30 x** | **30 x** | **30 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| raw gold block (5) | **38.5 x** | **30 x** | **30 x** | **30 x** | **30 x** | 1.2 | 1.2 | 0.9 | 0.8 |
| ancient debris (30) | **231 x** | **107 x** | **30 x** | **50.0 x** | **30 x** | **30 x** | **30 x** | 5.7 | 4.5 |

Notes:
- Iron and quartz on ancient debris go from 25 s to 30 s (vanilla 25 s). Small, and keeps the rule uniform **(designer)**.
- Iron and quartz on obsidian stay at vanilla's 41.7 s.
- Wood on deepslate goes from 22.8 s to 30 s; it still wears 3 per block, as now.

### Where it hooks (speed)

- In `MiningCurve.speed`, tool branch, after the existing `vanillaSpeed <= 1` early return (so a wrong *type* of tool keeps speed 1) and after the tier factor and Efficiency multiplier:
  - condition: `state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)` (the same test as `Player.hasCorrectToolForDrops`, on synced data, so client prediction and server agree);
  - hardness: `state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)` (it returns the state's `destroySpeed` field; skip when it's 0 or -1);
  - fist speed: `1.0F * factor(MiningTuning.FIST, stack, state)`.
- Applies to tools outside the tier tags too (other mods' pickaxes on vanilla tier-locked blocks) **(designer)**: the confusion is the same for them. That means it goes before the `tier == null` return. It's a change from "a tool in no tier tag stays exactly vanilla" (open question 6).
- **Flat Efficiency leak:** `PlayerMixin.withoutFlatEfficiency` only takes vanilla's flat Efficiency back out for tier-tagged tools. For an untagged tool on a no-drop block whose capped speed is still above 1 (obsidian, debris), vanilla would add the flat bonus on top of the cap. The builder should also take it out when the block won't drop (the mixin can get the `BlockState` argument with `@Local(argsOnly = true)`).
- Haste, Mining Fatigue, `block_break_speed` (Infused Gems), water and air apply after this in `Player.getDestroySpeed`, so they scale the floor like everything else (section 4).

## 3. The hit cue

When it plays, both versions **(designer)**:

- the block needs the right tool for drops and the held item isn't it (`!player.hasCorrectToolForDrops(state)`), **and** the main-hand item has a `minecraft:tool` component. Fists and non-tool items get no cue: punching stone is the game's first lesson, and sparks off a bare hand look silly (open question 4);
- the player is actually mining it (survival or adventure, not creative, not spectator, not an instant break);
- **first after 4 ticks of holding (0.2 s), then every 20 ticks (1 s)** while they keep mining that block. The 4-tick delay matches vanilla's first repeating hit sound (every 4 ticks) and filters out stray clicks, such as a sword swing that lands on a wall in a fight. Once a second is enough to keep saying "no" without nagging.

### Proposal A (recommended): "tink and sparks"

The pick skips off the block: a bright metallic tink plus a flick of sparks at the face being hit. Games already use this for "tool too weak" (Terraria's tink, Valheim's clank and sparks), so it reads without words.

- **Sound:** `minecraft:block.iron.hit` (`SoundEvents.IRON_HIT`, the iron block's own hit sound since its sound update; files `block/iron/step1-4`, subtitle "Block breaking"), `SoundSource.BLOCKS`, volume 0.3, pitch 1.6-1.8 (random). Vanilla's own hit sound plays at about 0.25 volume and half pitch, so the cue sits just above it, high and short, and doesn't drown it.
  - Rejected: `block.anvil.hit` and `block.metal.hit` (both are really the stone step sounds, indistinguishable from the normal hit), `item.shield.block` (subtitle "Shield blocks" misleads), `block.anvil.land` (far too loud).
- **Particles:** 3 x `minecraft:electric_spark` (`ParticleTypes.ELECTRIC_SPARK`, the lightning rod and wax-off spark: the vanilla `glow` sprite, tinted pale, lives 2-3 ticks) on the face being hit: face centre plus the face normal times 0.52, spread 0.2 across the face, 0 along the normal, speed about 0.5 (the provider scales velocity by 0.25). Tiny, crisp, vanilla pixels; they glow, which is right for a spark and is how vanilla draws them. The vanilla block chips still show as usual.
- **Visible in the dark:** yes (the spark glows), so it works in unlit caves, where it matters most.

### Alternative B: "weak hit", sound only

- **Sound:** `minecraft:entity.player.attack.nodamage` (`SoundEvents.PLAYER_ATTACK_NODAMAGE`, vanilla's "hit that did nothing" whiff; files `entity/player/attack/weak1-4`; subtitle "Weak attack", which is what it means), `SoundSource.PLAYERS`, volume 0.5, pitch 0.9-1.1. Same timing.
- No particles. Quieter and even more vanilla, but easy to miss when the cave is noisy, and nothing to see with the sound off.

### Client or server: server-sent

- In 26.3 the ongoing hit sound and chip particles are already **sent by the server**: `ServerPlayerGameMode.tick` sends level event 2019 every tick and 2020 (with sound) every 4th tick to everyone within 64 blocks, the miner included; the client only plays the very first hit itself (`MultiPlayerGameMode.startDestroyBlock` calls `addBreakingBlockEffects`). So the cue goes on the server too, next to vanilla's own:
  - sound: `ServerLevel.playSound(null, pos, SoundEvents.IRON_HIT, SoundSource.BLOCKS, 0.3F, pitch)` (null "except" sends it to everyone nearby, the miner too);
  - particles: `ServerLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 3, dx, dy, dz, 0.5)`.
- Both are vanilla packets: **no client code, no networking, works in multiplayer**, and other players see sparks fly off a friend's pick. The mod already needs installing on both sides (the quartz items make Fabric's registry sync require it, and the speed curve needs the client to predict the same progress), so vanilla clients aren't a concern. The cue itself would still work for one.
- The cue reaches the miner after one network round trip, the same as vanilla's repeating hit sounds.

### Where it hooks (cue)

- New mixin `ServerPlayerGameModeMixin` (main source set) on `ServerPlayerGameMode.tick`, inside the `isDestroyingBlock` branch: inject at the `incrementDestroyProgress(BlockState, BlockPos, int)` call there (the second call in `tick`; the first is the delayed-destroy branch, so check the ordinal against the source) and read the locals `blockState` and `ticksSpentDestroying` with `@Local`, plus `@Shadow` of `player`, `level`, `destroyPos` and `destroyDirection`.
  - Fire when `ticks >= 4 && (ticks - 4) % 20 == 0` and the condition above holds.
  - Creative never gets here (`handleBlockBreakAction` breaks instantly and returns before `isDestroyingBlock` is set), and neither do spectators (`blockActionRestricted`), so the gamemode filters come for free. Still check `!player.isCreative()`, as a guard.
- Put the logic in a small class (e.g. `curve/NoDropCue`, with `shouldCue(ServerPlayer, BlockState, int ticks)` and `play(...)`), so tests can call the predicate directly. Numbers go in `MiningTuning`: `NO_DROP_CUE_FIRST_TICK = 4`, `NO_DROP_CUE_INTERVAL = 20`, volume, pitch range, spark count and spread.
- Considered and not used: Fabric's `AttackBlockCallback`. On the server it fires at the head of `handleBlockBreakAction` for every START, before the creative, spawn-protection and adventure checks, and only once per attempt, so the repeats would need the tick mixin anyway. One hook is simpler.

### Could the crack overlay do it instead? No (designer)

- How cracks work in 26.3: your own cracks come from your client's progress (`MultiPlayerGameMode.getDestroyStage` = progress x 10). Other players' cracks come from the server (`ServerLevel.destroyBlockProgress` sends `ClientboundBlockDestructionPacket` to everyone except the miner). A cap ("a no-drop block never cracks past stage N") would need a client mixin for your own view and a server one for other players'.
- Why not:
  - cracks that freeze and then the block pops reads as lag, not as a rule;
  - it hides how long is left, and with the 30 s floor the slow crawl of the cracks *is* the speed half of the signal;
  - nobody reads crack stages consciously.
- Variant considered: no cracks at all on no-drop blocks. It's a strong signal, but it says "unbreakable" (that's how bedrock looks) and then the block breaks anyway. Rejected.
- So cracks stay vanilla and do their job through the floor: they visibly crawl.

## 4. Edge cases

| Case | Speed floor | Cue | Why |
|---|---|---|---|
| Pickaxe on a log, axe on dirt (block needs no tool) | no (vanilla speed 1) | no | drops; the rule never applies |
| Axe, shovel, hoe or sword on stone or ore (wrong *type*) | **no**: speed 1, e.g. axe on stone 7.5 s, on deepslate 15 s (designer, open question 3) | **yes** | the floor only covers the wrong tier, to stay closest to vanilla; the cue says "no drop" for any tool |
| Shears on stone | no (speed 1) | yes | as above. Shears on leaves, cobwebs and wool are correct |
| Shovel on snow (needs a shovel) | n/a (any shovel is correct) | no | |
| Pickaxe on snow (wrong type, hardness 0.2) | no (1.0 s, vanilla) | yes | low-hardness wrong-type blocks are why the floor is tier-only |
| Gold tools | floor on everything past wood level and on deepslate (30 s; today 1.2-5.7 s) | yes | gold harvests like wood; this is the tier that gains most clarity |
| Wood and gold on deepslate | 30 s (today 22.8 s and 3.8 s) | yes | owner's spec line |
| Blocks with hardness 0 (instant) | no | no | progress is speed / hardness; no instant block requires a tool anyway |
| Unbreakable blocks (hardness -1) | no | no | progress is 0 already |
| Efficiency | can't beat the floor: Efficiency V copper on gold ore today 0.75 s, after 30 s; Efficiency V iron on obsidian today 9.8 s, after 30 s | yes | the cap is applied after the Efficiency multiplier. Vanilla does add Efficiency to wrong-tier tools (section 0), so this is a deliberate change (designer) |
| Haste (potion, beacon) | multiplies after: Haste II makes the floor 21.4 s and stone on deepslate 6.4 s; the ratio between them stays | yes | applied in `Player.getDestroySpeed` after our hook, as for the rest of the curve |
| Infused Gems' mining-speed gems (`minecraft:block_break_speed`, `add_multiplied_total`) | multiply after, the same as Haste | yes | same place in `Player.getDestroySpeed` |
| Mining Fatigue, underwater, in the air | slow it further, as vanilla | yes | |
| Creative | n/a (instant) | no | `ServerPlayerGameMode` breaks instantly; `isDestroyingBlock` is never set |
| Spectator | n/a | no | `blockActionRestricted` |
| Adventure with `can_break` | applies | yes | normal mining |
| Fists, non-tool items | unchanged (already fist speed) | no (designer, open question 4) | |
| Other mods' blocks that use `needs_*_tool` or their own `incorrect_for_*` | applies | yes | the rule reads vanilla's harvest check, not our tags |
| Other mods' tools (in no tier tag) | applies (designer, open question 6) | yes | builder: also take out the flat Efficiency (section 2) |
| Switching items mid-mine | vanilla restarts the break (new START), so the cue timing restarts | | |
| Silk Touch, Fortune | no effect on the rule (silk on a wrong-tier tool still drops nothing) | yes | vanilla |
| Glass with a bare pickaxe (drops nothing, but doesn't need the right tool) | no | no | vanilla; the rule follows `requiresCorrectToolForDrops` only |

## 5. Tests

**Core** (extend `BubbasReworkedMiningCoreGameTest`, one smoke test, e.g. `wrongTierHitsTheFloor`):
- copper pickaxe on gold ore: `getDestroyProgress` gives a 600-tick break (allow +/-1 for float error);
- copper on a gold block: bare-hand ticks (462);
- iron on obsidian: unchanged, vanilla's 834 ticks;
- stone pickaxe on deepslate: unchanged, 180 ticks;
- `NoDropCue.shouldCue` is true for copper on gold ore at tick 4 and 24 and false at tick 5, false for iron on gold ore, and false for an empty hand.

**Milestone** (`MiningMilestoneGameTest`, or objectives in the spec until a release):
- every cell of the "after" table matches (both drop and no-drop), so the drop cells are proven unchanged;
- Efficiency V copper on gold ore and Efficiency V iron on obsidian both stay at the floor;
- Haste II and a gem's `block_break_speed` scale the floor (600 / 1.4 ticks for Haste II);
- axe on stone stays at speed 1 (7.5 s), and pickaxe on a log stays vanilla;
- an untagged tool (an `ItemStack` with a hand-built `minecraft:tool` component: `deniesDrops(#needs_iron_tool)` plus `minesAndDrops(#mineable/pickaxe, 6)`, Efficiency V) on gold ore hits the floor (no flat-Efficiency leak);
- the cue predicate is false in creative, on dirt, and on a block the tool harvests;
- a mock server player running `handleBlockBreakAction(START_DESTROY_BLOCK)` and then 45 `gameMode.tick()`s on gold ore with a copper pickaxe calls `NoDropCue.play` 3 times (ticks 4, 24, 44): count through a test-only counter or a mixin-free hook in `NoDropCue`.

**Client part `nodrop`** (`-PclientTests=nodrop`, added to `ClientTests`):
- a stone wall with gold ore and a plain stone block side by side; the player holds a copper pickaxe and holds attack on the gold ore (the Fabric client game test input API: check `TestInput` in the 26.3 Fabric API for the hold-key call);
- screenshots on the cue tick (tick 4-5 of holding, as the sparks live only 2-3 ticks): close up in daylight, and again at light level 0 in a sealed box (sparks must show), at 16x and 32x;
- the same with an iron pickaxe: no sparks;
- **sound check:** register a `SoundEventListener` on the client `SoundManager` (the subtitle overlay uses this hook), hold attack for 30 ticks on gold ore with copper, assert at least one `minecraft:block.iron.hit` with pitch above 1.5; with iron, none. Optionally one screenshot with subtitles on, to show what a subtitle user sees ("Block breaking");
- check by eye: sparks sit on the hit face (not inside the block or floating off it), there are about 3, they're crisp and small, and the vanilla chips still show.

## Open questions for the owner

1. **The floor: 30 s?** I'd keep it between 25 and 40 s. Lower starts to blur with stone-on-deepslate-ore (13.5 s).
2. **Bare-hand limit:** it makes the gold block 23 s instead of 30 s (a tool is never worse than a fist). Keep it, or make every no-drop cell 30 s?
3. **Wrong-type tools** (axe, shovel or sword on stone, 7.5 s for nothing): give them the floor too, or keep vanilla's speed 1 (my pick) and let the cue do it?
4. **Cue on fists and non-tool items?** My pick is no.
5. **Cue A (tink and sparks) or B (weak-hit whiff only)?** The builder will send screenshots and a short clip of A first.
6. **Other mods' tools:** apply the floor (my pick), or keep "untagged tools stay exactly vanilla"?
7. **Efficiency no longer helps on blocks you can't harvest.** Vanilla lets it; that is part of the confusion. OK?

## For the docs merge (not done here)

- `specs/reworked-mining.md`, "Planned" section: copper on a gold block is **3.0 s** (vanilla keeps the tier's speed and only divides by 100 instead of 30), not 15 s. 15 s is a bare hand in vanilla.
- Once built: the rule and `NO_DROP_FLOOR_TICKS`, the cue (sound, particles, timing) and the new client part go into the spec; the player page says "a tool too weak for a block takes about half a minute on it and throws sparks with a tink".
