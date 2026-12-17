<!-- dte:C1,B15,B17 -->
# Reworked Mobs: Slime Geodes & Slimes (built)

Part of [Bubba's Reworked Mobs](undead/README.md).

Half-open Slime Geodes (underground and occasionally aboveground in Swamps), Budding Slime blocks that spit out Small Slimes, Slime merging up to a boss-sized Largest Slime (size 8), damage immunities (vulnerable to water, fire, magic, and enchanted weapons), and Largest Slime mob absorption.

## Design (owner, 2026-12-16)

- **Slime Geodes:** larger than vanilla Amethyst Geodes (radius 7–9), **half open** so players can peer or walk straight into the cavity. Shell layers from outside in: **Mud / Packed Mud** (outer rind), **Honey / Honeycomb** (middle layer), **Slime Blocks** (inner lining) studded with **Budding Slime** (`bubbas_reworked_mobs:budding_slime`) blocks facing the cavity.
- **Placement:** underground in Overworld caves/rock, and occasionally **aboveground in Swamps** (`swamp`, `mangrove_swamp`), kept above water level so Slimes do not spawn drowning.
- **Budding Slime:** unmovable (`PushReaction.DESTROY`), drops nothing (like Budding Amethyst), and periodically spits out a **Small Slime** into an adjacent air space.
- **Geode lifecycle:**
  - **First visit:** when a non-spectator player approaches within 28 blocks for the first time, the geode marks itself visited and spawns **2–3 randomly sized Slimes** (Small, Medium, or Large) inside the cavity.
  - **Ongoing cap (inverse weighting, max 1 Largest):** thereafter, Budding Slime blocks only spit out Small Slimes while the geode's **weighted slime count** nearby is under **8** (`Small = 1`, `Medium = 2`, `Large = 4`, `Largest = 8` — so at most 8 Small, 4 Medium, 2 Large, or **1 Largest** Slime). Two Large slimes also will not merge into a second Largest Slime while a Largest Slime is already nearby (`LARGEST_EXCLUSION_RADIUS = 28`).
  - **Destroying a geode:** once visited and every Budding Slime block in the geode is broken, the geode is permanently cleared.
- **Slime damage rules:**
  - **Invulnerable** to bare fists, plain unenchanted weapons, and unenchanted projectiles (0 damage, squishy bounce sound, slime particles, light knockback).
  - **Vulnerable** (full damage) to: **water** (standing in water dissolves them for 1 HP/s; Splash/Lingering Water Bottles deal 4 burst damage), **fire** (fire, lava, campfires, Soulfire, Fire Aspect, Flame), **magic** (potions, Thorns, Evoker fangs, sonic boom), and **any enchanted weapon or enchanted projectile** (plus Infused Gems).
- **Slime merging & Largest Slime:**
  - Slimes of size **1** (Small), **2** (Medium), or **4** (Large) occasionally enter a `MERGING` phase to hop toward another same-size Slime nearby and fuse into the next size (`1+1 → 2`, `2+2 → 4`, `4+4 → 8`).
  - **Largest Slime (size 8):** ~4.1 blocks wide, boss-like; splits normally on death (into 2–4 Large slimes of size 4 via vanilla `size / 2`).
- **Largest Slime absorption:**
  - Size 8+ Slimes actively hunt nearby non-boss living mobs (excluding players, Slimes/Magma Cubes, Armor Stands, and bosses: Ender Dragon, Wither, Warden, Elder Guardian, Wither Captain, Boss Piglin).
  - Absorbing a mob consumes it and grants permanent attribute modifiers: **+0.10** `Attributes.SCALE` (capped at `+1.0`, i.e., 2× scale) and **+8** `Attributes.MAX_HEALTH` (and heals 8 HP).

## Mind (`SlimeMind`, `Phases`)

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (valid damage) | Hits it (plain weapon) | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes into water | Walls off its target | A second player arrives | Day/night turns | Wards it |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| IDLE | vanilla Slime AI | vanilla Slime AI; may start MERGING or ABSORBING | vanilla Slime AI | vanilla Slime AI | takes damage, stays IDLE | bounces off (0 dmg), stays IDLE | drops target | vanilla drops target | water dissolves 1 HP/s; boat holds | skips unreachable | vanilla targets nearest | nothing | WARDED |
| MERGING | carries on toward partner | carries on toward partner | carries on | carries on | cancels to IDLE | bounces off, stays MERGING | carries on | carries on | water dissolves; leashed/boat cancels to IDLE | gives up after limit -> IDLE | carries on | nothing | WARDED |
| ABSORBING | carries on toward prey | carries on toward prey | carries on | carries on | cancels to IDLE | bounces off, stays ABSORBING | carries on | carries on | water dissolves; leashed/boat cancels to IDLE | gives up after limit -> IDLE | carries on | nothing | WARDED |
| WARDED | leaves once clear | leaves once clear | leaves once clear | leaves once clear | takes damage | bounces off | leaves once clear | leaves once clear | water dissolves | leaves once clear | leaves once clear | nothing | stays WARDED up to 10 s |

Per state:
- **IDLE**: open-ended resting state. Every 60 ticks (`Every`): size 1/2/4 rolls merge chance (`0.25`) for a nearby same-size Slime; size 8+ scans within 14 blocks for absorbable prey.
- **MERGING**: beat 10 ticks, limit 160 ticks, fallback `IDLE`, cooldown 200 ticks. Re-checks every tick: partner alive, same size, within 14 blocks, not leashed/riding, not warded.
- **ABSORBING**: beat 12 ticks, limit 200 ticks, fallback `IDLE`, cooldown 120 ticks. Re-checks every tick: prey alive, absorbable, within 18 blocks, not leashed/riding, not warded.
- **WARDED**: beat 10 ticks, limit 200 ticks, fallback `IDLE`. Hands control to `Warded.mover`.
