<!-- dte:C1,B15,B17 -->
# Reworked Mobs: Slime Geodes & Slimes (built)

Part of [Bubba's Reworked Mobs](undead/README.md).

Every Slime gets the rework, wherever it came from (geodes, swamps, slime chunks, spawn eggs, split pieces; owner, 2026-12-17); only the geode, its Budding Slime and its cap are geode-only. Magma Cubes are untouched.

Half-open Slime Geodes (underground and occasionally aboveground in Swamps), Budding Slime blocks that spit out Small Slimes, Slime merging up to a boss-sized Largest Slime (size 8), damage immunities (vulnerable to water, fire, magic, and enchanted weapons), and Largest Slime mob absorption.

## Design (owner, 2026-12-16)

- **Slime Geodes:** larger than vanilla Amethyst Geodes (radius 7–9), **half open** so players can peer or walk straight into the cavity. Shell layers from outside in: **Mud / Packed Mud / Muddy Mangrove Roots** (outer rind), **Honey / Honeycomb** (middle layer), **Slime Blocks** (inner lining) studded with **Budding Slime** (`bubbas_reworked_mobs:budding_slime`) blocks facing the cavity.
- **Placement:** underground in Overworld caves/rock, and occasionally **aboveground in Swamps** (`swamp`, `mangrove_swamp`) above the waterline. A geode never replaces unbreakable blocks or anything in `#minecraft:features_cannot_replace` (trial chamber and ancient city chests and spawners), is skipped where its cavity or mouth would hold or touch water or lava (no flooded geodes), and is skipped where any structure (vanilla's or a mod's) has a piece within its shell or mound.
- **Starting slimes:** a geode generates with **2–3 randomly sized Slimes** (Small, Medium or Large, within the cap below) in its cavity. They're persistent, like vanilla structure mobs, so they're there when a player first finds it.
- **Budding Slime:** a new block, kept on purpose (B15 fewNewBlocks): it's the geode's spawner, works like Budding Amethyst, and a player has to find and break each one to stop a geode, which a vanilla Slime Block can't show. Pistons pop it (`PushReaction.POPPED`, 26.4's name for vanilla's push-destroy) and it drops nothing, like Budding Amethyst. On each vanilla random tick it spits a **Small Slime** into an open face, when: mob spawning is on (not Peaceful, `spawnMonsters` true), a player is within **28** blocks, the **weighted slime count** within 19 blocks is under **8** (`Small = 1`, `Medium = 2`, `Large = 4`, `Largest = 8`: at most 8 Small, 4 Medium, 2 Large, or 1 Largest), and no Largest Slime lives within **48** blocks.
- **Obtaining (owner, 2026-12-17):** none in survival: no drop even with Silk Touch, pistons pop it, like Budding Amethyst. Placed in creative or by command it spawns by the same rules anywhere, its cap counted round itself.
- **Clearing a geode:** break every Budding Slime and it stops for good. No record is kept: a geode with no buds simply has nothing left to spawn from.
- **Slime damage rules:**
  - A **hit or shot** needs fire, magic, water, an enchantment, a gem or a magic weapon. Bare hands (anyone's, mobs' included: B18), plain unenchanted weapons and plain projectiles deal 0 damage with a squishy bounce, light knockback and slime particles, at most once per second.
  - **Vulnerable** (full damage) to: **water** (standing in water dissolves them for 1 HP/s; Splash/Lingering Water Bottles deal 4 burst damage within 4 blocks, credited to the thrower), **fire** (fire, lava, campfires, Soulfire, Fire Aspect, Flame, burning projectiles), **magic** (potions, Thorns, Evoker fangs, sonic boom), **any enchanted weapon or projectile**, **any weapon with a socketed Infused Gem**, and **any weapon in `#bubbas_reworked_mobs:hurts_slimes`** (a magic weapon even plain: empty here; Totems & Artifacts adds its Echo Sword, which carries the echo).
  - **Everything that isn't a hit or a shot hurts as in vanilla:** suffocation, cramming, cactus, berry bushes, explosions, falling blocks, lightning. Iron golems and wolves fight bare-handed, so they can't hurt slimes.
- **Slime merging & Largest Slime:**
  - Slimes of size **1** (Small), **2** (Medium), or **4** (Large) occasionally enter `MERGING` to hop toward a same-size Slime nearby and fuse into the next size (`1+1 → 2`, `2+2 → 4`, `4+4 → 8`). This is every Slime's behaviour, swamp and slime-chunk ones too.
  - A slime merges only once it's a minute old (`MERGE_MIN_AGE_TICKS = 1200`), so a killed Largest Slime's 2–4 Large pieces can't re-form one at once. Named, leashed, riding and NoAI slimes never merge or get merged.
  - **At most one Largest Slime within 48 blocks:** two Large slimes won't merge while a Largest lives within 48 blocks, and buds stay quiet while one is that near. A Largest that wanders farther away lets the geode refill, and a second can form there.
  - **Largest Slime (size 8):** ~4.1 blocks wide, 64 HP (vanilla's size² rule), splits normally on death (into 2–4 Large slimes via vanilla `size / 2`).
- **Largest Slime absorption:**
  - Size 8+ Slimes hunt the nearest absorbable mob within 14 blocks (vanilla `TargetingConditions`, line of sight). Never absorbed: players, Slimes/Magma Cubes, Armor Stands, bosses (`#c:bosses`, Ender Dragon, Wither, Warden, Elder Guardian, Wither Captain, Boss Piglin, Giant Spider), and anything a player keeps (tamed, named or leashed) or that carries a rider.
  - Absorbing **kills** the mob as a slime attack (death message, drops, totems work); a mob that survives isn't absorbed. Each absorbed mob grants permanent **+0.10** `Attributes.SCALE` and **+8** `Attributes.MAX_HEALTH` (heals 8 HP), both capped at 10 mobs.

## Terrain blending

`SlimeGeodeBlend`, right after a geode is built, before trees and grass generate (so they grow on it):

- **Mound (surface geodes):** earth rises to the shell's widest point behind and beside it, closes the gap under the ball, and eases out to nothing 8-12 blocks past the shell with a ragged edge. In front it drops to the mouth's sill, so a player walks in. It climbs at most 1.5 blocks per block. Each column keeps its own surface (mud stays mud); bare dirt and pond beds that become land grow grass. It only raises natural ground (soil, stone, sand, gravel, clay), never ground already higher, and doesn't fill drops deeper than 4 below the geode.
- **Mud seep (every geode):** soil and natural stone within 4 blocks of the shell turn into the rind's mud mix, 70% right at the shell thinning to none. Ores and built blocks are left alone.

## Advancements

**Ooze There?** (find a Slime Geode) goes to a player within 24 blocks who can see a Budding Slime, checked on the bud's random tick (with 4-14 buds, within seconds of looking in; any difficulty, capped or not). **The Bigger They Are** (goal) is for defeating a Slime of size 8 or more, shared like a boss kill with everyone who hurt it. Table and triggers: `specs/advancements/reworked-mobs.md`.

## Numbers next to vanilla

| | Ours | Vanilla |
|---|---|---|
| Geode odds per chunk | 1 in 110 underground (Y −32..36), 1 in 55 in swamp chunks | Amethyst Geode 1 in 24 (Y −58..30) |
| Geode radius | 7–9 | Amethyst Geode about 5–6 |
| Mound past the shell | 8-12 blocks | Villages and other structures blend land out to 12 |
| Spawner tick | vanilla random tick: each bud about every 68 s (`randomTickSpeed` 3), so a geode's 4–14 buds spawn about every 17 s to 5 s while under its cap | Budding Amethyst: same random tick, grows a bud 1 time in 5 |
| Slimes per geode | 8 Small or 4 Medium or 2 Large or 1 Largest at most | Slime chunk: up to 4 per spawn attempt below Y 40 |
| Largest Slime health | 64, up to 144 after 10 mobs | Large Slime 16; Ravager 100; Wither 300 |
| Largest Slime width | 4.1 blocks, up to 8.2 | Large Slime 2.04 |

## Not vanilla, and why

- **Geode builder** (`SlimeGeodeFeature`): vanilla's `minecraft:geode` feature makes a closed blob with a crack at most 5 wide; the owner's geode is half open with a mouth a third of its size, which its crack settings can't make. It keeps vanilla's rules: `#features_cannot_replace`, no fluid in the cavity.
- **Mound and seep** (`SlimeGeodeBlend`): vanilla's land blending (`terrain_adaptation`, the Beardifier) only works for structures, while terrain noise is made; a geode is a feature placed afterwards.
- **Placement rolls** stay in the feature (one roll per chunk, one Y), so `SlimeTuning` holds the odds with the rest of the numbers.

## Mind (`SlimeMind`, `Phases`)

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (valid damage) | Hits it (plain weapon) | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes into water | Walls off its target | A second player arrives | Day/night turns | Wards it |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| IDLE | vanilla Slime AI | vanilla Slime AI; may start MERGING or ABSORBING | vanilla Slime AI | vanilla Slime AI | takes damage, stays IDLE | bounces off (0 dmg), stays IDLE | drops target | vanilla drops target | water dissolves 1 HP/s; boat holds | skips unreachable | vanilla targets nearest | nothing | WARDED |
| MERGING | carries on toward partner | carries on toward partner | carries on | carries on | cancels to IDLE | bounces off, stays MERGING | carries on | carries on | water dissolves; leashed/boat cancels to IDLE | gives up after limit -> IDLE | carries on | nothing | WARDED |
| ABSORBING | carries on toward prey | carries on toward prey | carries on | carries on | cancels to IDLE | bounces off, stays ABSORBING | carries on | carries on | water dissolves; leashed/boat cancels to IDLE | gives up after limit -> IDLE | carries on | nothing | WARDED |
| WARDED | leaves once clear | leaves once clear | leaves once clear | leaves once clear | takes damage | bounces off | leaves once clear | leaves once clear | water dissolves | leaves once clear | leaves once clear | nothing | stays WARDED up to 10 s |

Per state:
The mind ticks from the slime's own tick, every tick in every state (limits, beats, ward, re-checks), so a state ends on time even when its goal can't run (in water the float goal holds the move flags). The goal only steers and finishes the merge or absorb. A NoAI slime drops back to IDLE.

- **IDLE**: open-ended resting state. Every 60 ticks (`Every`): size 1/2/4 rolls merge chance (`0.25`) for a nearby same-size Slime; size 8+ looks for prey within 14 blocks.
- **MERGING**: beat 10 ticks, limit 160 ticks, fallback `IDLE`, cooldown 200 ticks. Re-checks every tick: partner can merge (alive, old enough, not kept), same size, within 14 blocks, this slime not leashed/riding, not warded.
- **ABSORBING**: beat 12 ticks, limit 200 ticks, fallback `IDLE`, cooldown 120 ticks. Re-checks every tick: prey absorbable, within 18 blocks, not leashed/riding, not warded.
- **WARDED**: beat 10 ticks, limit 200 ticks, fallback `IDLE`. Hands control to `Warded.mover`.

## Milestone test objectives

`SlimeGeodeGameTest`: a structure within its mound keeps a geode away; a surface geode is mounded in (no gap under it, the mouth open, far ground untouched); seeing a bud finds the geode and a wall blocks it; a size 8 kill awards and a size 4 doesn't; a geode builds with buds, an open mouth and persistent starting slimes; buds spawn only with a player near and stop at the cap; a Largest Slime nearby quiets buds and blocks a second Largest; merging (core) and absorbing work, kept mobs and bosses are never absorbed, and absorb growth stops at 10; a blocked merge gives up within its limit and a hit cancels it; plain arrows bounce while cactus, suffocation, explosions and gemmed swords hurt; fists and plain swords bounce while enchantments, fire and splash water hurt.
