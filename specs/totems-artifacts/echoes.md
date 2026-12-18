<!-- dte:C6,B17,B19,B22 -->
<!-- covers: mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/thebeginning/Echo*, mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/thebeginning/UnendingCharge.java, mods/bubbas_totems_artifacts/src/client/java/io/github/bubba8587/bubbas_totems_artifacts/client/echo/* -->
# Echoes and the Unending charge

Part of the [Bubba's Totems & Artifacts spec](README.md); the cost of carrying the [Totem of Unending](the-beginning.md#totem-of-unending--echoes). Player page: `player-docs/Projects/Bubba's Totems & Artifacts/Totem of Unending.md`.

**Decided (owner, 2026-12-18):** Echoes replace the Apparitions. "The Echoes I think are actually much stronger than other mob ideas. I'd have them spawn with your model and armor and a strong custom Quartz sword (just for the look), plus a ghostly white glow effect. If you look at them within a (tight) cone, they vanish, teleport behind you and appear after a moment, and start attacking you." Earlier the owner picked the direction where they mirror the carrier (they wear what you wear) over a growing toll, so the spawn rhythm stays the Apparitions'. Echoes are tougher than Apparitions, drop nothing (since changed: echo shards, below) and burst into ghostly wisps on death; the reward for laying ghosts to rest is a bar on the totem that pays for building blocks (owner: "some sort of bar that fills that gives you free building blocks essentially and works with the Unending totem"), filled per kill.

## What an Echo is

- **Entity** `bubbas_totems_artifacts:echo` (`EchoEntity`, a `Monster` on vanilla goals; type in `EchoSpawner.ECHO`): player-sized (0.6 x 1.8, eyes 1.62), `noSave` (it lives only while its carrier is near), not in Peaceful, never despawns by distance on its own (it fades instead), in the `undead` tag (so Smite and potions work as on undead), `fall_damage_immune` and `can_breathe_under_water` (a ghost). No leash, never rides (it steps out of anything it is put in).
- **The look:** the carrier's own skin through vanilla's player model and skin cache (`EchoRenderer`: wide or slim from the skin; the skin is the carrier's `ResolvableProfile`, synced), a copy of the carrier's armor slots as they were when it appeared (`EchoEntity.mirroredArmor`: material, trims and enchantment glint are components, so `ItemStack.copy` takes them; Infused Gems' socketed gems are copied too but do nothing on an Echo, which is in `#bubbas_infused_gems:ignores_worn_gems`; Protection-family enchantments, `#minecraft:exclusive_set/armor`, are left off. So the Echo's toughness is its armor plus its own resistance, not the carrier's whole defense, and no gem makes it invisible, shielded or regenerating; decided 2026-12-18), and the **Echo Sword** in hand (`EchoEntity.sword()`, item `bubbas_totems_artifacts:echo_sword`; owner, 2026-12-18: "new Echo sword with the same texture and color as Echo Shards"). The Echo's own copy is never dropped and its damage comes from its own attribute; players craft and wield the real Echo Sword as described below ("The Echo Sword"). Its texture is vanilla's iron sword (Faithful 32x's at 32x) with every gray mapped to the echo shard's seven colors, a few dark flecks and bright glints (`tools-local/make_echo_sword_textures.py`). The ghostly white look is Reworked Mobs' shared one ([ghostly](../ghostly.md)): the body drawn whitened, see-through and lit from within (armor and sword lit too), soft white ash and end-rod motes drifting up. While hidden it is not drawn at all. **Never invisible otherwise** (decided 2026-12-18): `isInvisible` is its hidden flag, so an Invisibility potion or effect leaves its body showing; the stare needs a body to look at, and an invisible Echo was only a floating sword.
- **Drops echo shards:** killed by a player, 1-2 of vanilla's echo shards (loot table `bubbas_totems_artifacts:entities/echo`, `killed_by_player`, uniform 1-2, no Looting bonus; owner, 2026-12-18: "killing Echos now drops Echo Shards"). Nothing else: no experience, every equipment drop chance 0. For scale: vanilla's only echo shards are in ancient city chests (5-10 rolls, each 4 in 87 for 1-3 shards: about 1.4 shards a chest) and no mob drops them; an Echo comes to a totem carrier every 45-75 s, so fighting each one is about 1.5 shards a minute, a chest's worth a minute, which is the point (owner's decision; the only renewable source). Haunted camps' ghostly mobs still drop nothing. On death the shared ghostly burst (white wisps, ash and souls, a soft soul sound); fading away shows a smaller one.
- **Its sounds:** hurt is the player's hurt sound, low (pitch 0.6); no death sound (the burst's soul sound); vanishing is the illusioner's mirror move; coming back is a low soul escape where it stands, so the carrier hears it behind them.

## Spawning

`EchoSpawner.tick`, every second on every level but The Beginning, not in Peaceful: each player in survival or adventure carrying a Totem of Unending anywhere in their inventory (`findInInventory`) gets a spawn attempt every 45-75 s, if fewer than 2 of their own Echoes are within 48 blocks (as far as an Echo of theirs lives, `LOSE_RANGE`); the Echo appears on clear ground 10-22 blocks away (16 tries), facing them, with a burst of end-rod light and ash and a soul sound. Stashing the totem or placing it as a statue stops new ones (and drops the player's timer, so picking it up again starts a fresh 45-75 s; logging out drops it too); Echoes already out carry on until they fade. Echoes can't follow a player through a Beginning gate (gates take players only), and one whose carrier changes level fades.

## The look-away rule

- **The stare:** vanilla's `isLookingAtMe` (the Enderman's test) from the carrier's eyes to the Echo's eyes and chest, with clear sight through solid blocks only, cone `STARE_CONE` 0.06 scaled by distance: the look must be within about 10 degrees at 4 blocks, 7 at 8, 5 at 16 (`EchoMind.stareHalfAngleDegrees`; the Enderman's 0.025 gives 6.4, 4.5 and 3.2). That is the crosshair on or just beside its body: tight, but a glance at it counts, and it narrows with distance like a real target does.
- **Only the carrier's gaze counts** (decided 2026-12-18): it is their echo. Other players see it plainly and can fight it; a hit from anyone while it stalks makes it vanish too, and it comes back behind its carrier. It only ever attacks its carrier (`canAttack`), so a friend can help without being turned on.
- **Behind:** after 1-1.5 s gone it looks for a spot behind the carrier every 5 ticks (`SPOT_SEARCH_TICKS`; each search tries up to 90 spots, the Finality Echo's up to 216): 3, then 2, then 4 blocks straight back from where they face, then 30 and 60 degrees either side, each at their feet' height, then 1 up, 1 down, 2 up, 2 down, 3 down (`EchoMind.behind`). A spot counts when vanilla says a mob can stand there (`WalkNodeEvaluator.getPathTypeStatic` is `WALKABLE`, as a tamed wolf's teleport to its owner checks), its body fits (`noCollision`), and the carrier's eyes have clear sight of its chest (so it never appears behind a wall, in the next room). Water and lava are never walkable, so a swimming carrier gets no spot: the Echo stays gone and fades after 5 s.
- **Once back, it is committed:** looking at it again does nothing; it fights until it can't reach the carrier.

## The mind (`EchoMind`, Phases `echo`)

| State | What it does | Limit and way out | Beat | Re-checks each tick |
|---|---|---|---|---|
| WAIT (the Finality Echo only) | Stands where it appeared, turning its head to the carrier | 2 min (2400) → ATTACK; carrier moves 6 blocks from where they took the totem → ATTACK; hit → ATTACK | none | carrier valid, hit, carrier's distance from the spot |
| STALK | Walks toward the carrier at 0.8x (vanilla navigation, re-pathed every 10 ticks), head on them | 30-45 s → SEEN (it comes for you anyway); stared at → SEEN; hit → SEEN; within 2.5 blocks with sight, unseen → ATTACK | none | carrier valid, the stare, hit, reach |
| SEEN | Freezes, head to the carrier (its tell) | 8 ticks → HIDDEN (planned) | 8 | carrier valid |
| HIDDEN | Not drawn, can't be hit, pushed or targeted by projectiles; vanish sound and a puff where it stood | after its moment (20-30 ticks) a spot behind → REAPPEAR; 5 s (100) → FADE | none | carrier valid, a spot behind |
| REAPPEAR | Stands behind the carrier facing them, a soul sound and motes (the warning) | 12 ticks → ATTACK (planned); hit → ATTACK | 12 | carrier valid, hit |
| ATTACK | Vanilla melee (`MeleeAttackGoal`, 1.15x, keeps chasing out of sight) | 30-45 s → FADE; 12 s (240) with no hit landed or taken → SEEN, if its last vanish has cooled down; after its 2nd vanish (`MAX_VANISHES`) → FADE instead | 6 | carrier valid, contact |
| FADE | Stands still, can't be hurt, sheds ash; one already hidden just goes | 1 s (20) → GONE (planned) | 20 | nothing (it is leaving) |
| GONE | Removed on entry | open-ended: removed from the world | none | none |

- **Every acting state leaves to FADE** when the carrier stops being a fair target (dead, logged out, another level, creative or spectator by vanilla's combat test `TargetingConditions.forCombat()`, beyond 48 blocks).
- **Echoes ignore wards (owner, 2026-12-18: "i'd say Echos ignore Warding probably"):** an Echo is the carrier's own ghost, not a monster from outside, so no ward answers it (rule 10's warded response is "nothing"). Totems' Warding (statues, the held totem's pulse, linked walls, the Warding beacon) doesn't hold, push, scare, fade or stop it appearing: the entity tag `#bubbas_totems_artifacts:ignores_wards` holds the Echo, and `WardBarrier.keptOut` (path blocking, the edge push, the sweep, projectile stopping), the held totem's pulse and `Wards.blocksNaturalSpawn` all skip it. Reworked Mobs' fire ward doesn't either: this mod adds the Echo to `#bubbas_reworked_mobs:unafraid_of_fire` ([fire ward](../undead/fire-ward.md)), so it gets no ward goal.
- **Cooldown:** SEEN can't be entered again for 10-15 s after it ends (`cooldown`), so a carrier on a pillar doesn't see it blink every few seconds; the STALK timeout still goes through (a fallback ignores cooldowns).
- **At most 2 vanishes a life** (`MAX_VANISHES`): each fresh ATTACK has fresh limits, so without a cap a carrier it can't reach would loop ATTACK → SEEN → HIDDEN → REAPPEAR → ATTACK forever. Out of reach after its 2nd vanish, it fades. Longest life: 45 s stalking + 2 x (5 s hidden + 45 s fighting), about 2.4 min.
- **Turning:** heads through vanilla's look control (30 degrees a tick); the body follows vanilla's body control. The only rotation written outright is its first facing on appearing or reappearing (a new placement, rule 7).

## Player-action table

| | Walks away 40 blocks | Stands still 60 s | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night | Looks at it | Wards it or lights a fire |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| WAIT | → ATTACK (left the spot) | keeps waiting; at 2 min → ATTACK | keeps waiting (it watches, it doesn't need sight) | keeps waiting | → ATTACK | → ATTACK | → FADE | → FADE | can't leash or ride; in water it floats and waits | → ATTACK when they leave | ignores them; their hits → ATTACK | nothing | nothing: it wants to be seen | nothing (it ignores wards) |
| STALK | follows; past 48 blocks → FADE | it walks up; in reach unseen → ATTACK | still follows (it is their echo) | paths round; 30-45 s → SEEN | → SEEN | → SEEN | → FADE | → FADE | can't leash; steps out of boats; swims (floats) after them | paths fail; 30-45 s → SEEN, then reappears behind them in sight | ignores them; their hits → SEEN | nothing (it never burns) | → SEEN | nothing (it ignores wards) |
| SEEN | → HIDDEN on time | → HIDDEN | → HIDDEN | → HIDDEN | → HIDDEN (no response: it is already leaving) | → HIDDEN | → FADE | → FADE | → HIDDEN | → HIDDEN | → HIDDEN | → HIDDEN | → HIDDEN | nothing (it ignores wards) |
| HIDDEN | spot found behind them wherever they are, else 5 s → FADE | → REAPPEAR behind | → REAPPEAR behind | no spot in sight on their side → 5 s → FADE | can't be hit | can't be hit | → FADE | → FADE | swimming: no spot → FADE | → REAPPEAR if behind them is open | spot behind the carrier only | nothing | nothing | nothing (it ignores wards) |
| REAPPEAR | → ATTACK, chases | → ATTACK | → ATTACK | → ATTACK | → ATTACK at once | → ATTACK at once | → FADE | → FADE | → ATTACK | → ATTACK | → ATTACK | nothing | nothing (committed) | nothing (it ignores wards) |
| ATTACK | chases at 1.15x; past 48 → FADE | fights | fights (vanilla melee keeps chasing unseen) | paths round; 12 s no contact → SEEN (after 2 vanishes → FADE) | fights on, knockback (resists half) | fights on | → FADE | → FADE | swims after them; out of reach 12 s → SEEN (after 2 vanishes → FADE) | 12 s no contact → SEEN (after 2 vanishes → FADE) | ignores them; never targets them | nothing | nothing (committed) | nothing (it ignores wards) |
| FADE | gone in 1 s | gone | gone | gone | can't be hurt | can't be hurt | gone | gone | gone | gone | gone | gone | gone | gone |

Under the table, as code: `EchoMind.phases` is the builder of the "The mind" table above; `EchoMind.tick(Senses)` is the per-state cells. `EchoMindTest` walks the rows; the game tests walk the world.

## The Finality Echo

- **Decided (owner, 2026-12-18):** the first Totem of Unending after Finality starts with an empty bar, and taking it calls the player's own Echo, standing right in front of them, facing them; it waits, watching, until they try to leave, then attacks as a normal Echo.
- **When:** `EchoSpawner.tickFinality` (via `trySpawnFinality`), every half second in The Beginning once Finality is unlocked: a player in survival or adventure carrying a Totem of Unending within 12 blocks of the Finality pedestal (`FINALITY_SPAWN_RANGE`; the island is 7 in radius, so this is the moment they take it off the pedestal) meets it, as long as no Finality Echo is already alive and it hasn't been defeated yet. Anywhere else in The Beginning it never appears: a carrier whisked to the plaza at 1 heart by Unending's death save, 78 blocks from the pedestal, meets nothing. Once per world, as progression is world-wide: the mark (`ModAttachments.FINALITY_ECHO_MET` on the Overworld) is set **on defeat**, not on spawn, so dying, logging out, or leaving before beating it lets it wait again on the next return.
- **Where:** 3 blocks ahead of the player on the ground found there (or at their feet if none), facing them, in a big burst of light and ash and a low soul sound.
- **"Tries to leave"** (decided): the player moves more than 6 blocks from where they stood when it appeared. Finality Island is 7 blocks in radius, so walking toward its bridge, or anywhere off the pedestal's surroundings, sets it off; turning round on the spot doesn't.
- **Its rules** are the WAIT row above: staring doesn't make it vanish (it is a confrontation, not a stalker), hitting it starts the fight, logging out or dying makes it fade (the mark stays unset until it is defeated, so it waits again), and after 2 minutes it attacks anyway. Its kill charges the bar like any Echo's, sets `FINALITY_ECHO_MET`, and awards **Face Yourself** (`finality_echo`, event `finality_echo_slain`; any Echo kill awards **Mirror Match**, `echo_slain`).
- **Once fighting it never lets go in The Beginning** (owner, 2026-12-18: "if player steps off side, falls, blinks back, first echo should still be attacking, stay attacking if player is in Beginning until defeated or they leave"): its ATTACK has no time limit (open-ended, its exits are its death and its carrier leaving), no 48-block fade, and it never vanishes. When its carrier is more than 16 blocks off (a void rescue to the plaza, say) or it has fallen below the void line, it steps straight back in behind them by the same spot rules and fights on: that check runs from The Beginning's level tick every 5 ticks (`EchoSpawner.keepFinalityClose`, `STEP_IN_CHECK_TICKS`), not from the Echo's own AI, so it works when the Echo's chunk has stopped ticking 78 blocks behind its carrier. If its chunk unloads mid-fight anyway (the Echo is never saved), it comes back behind its carrier, already fighting. With no contact for 12 s it also steps back in, from its own AI. If nothing behind them passes (a bridge's end, a wall at their back), it tries round their sides to their front (90, 120, 150 and 180 degrees off straight behind, either side, `FALLBACK_ANGLES`; `EchoMind.anywhereNear`), so it is never left standing far off; until a spot passes it also chases on foot (vanilla melee). It still fades if they leave The Beginning, die, log out, or go creative or spectator.

## The Unending charge (`UnendingCharge`)

- **Stored** on the totem stack as the data component `bubbas_totems_artifacts:unending_charge` (an int, 0 to capacity, absent at 0), so it travels with the totem. **Shown** on vanilla's item bar (`isBarVisible`/`getBarWidth`/`getBarColor` on `TotemOfUnendingItem`, the durability bar's system; B19): pale ghostly cyan, hidden when empty, 1 of 13 steps as soon as there is any charge and full only at capacity.
- **Filled per kill:** an Echo slain by its own carrier adds 16 (`EchoTuning.CHARGE_PER_ECHO`; another player's kill adds nothing to anyone). Any other ghostly mob (Reworked Mobs' `api/Ghostly`, e.g. a haunted camp's) slain by a player adds 4 (`CHARGE_PER_CAMP_MOB`) to that player's totem, through this mod's own death listener (`EchoSpawner.initialize`), so the camps code only marks its mobs ghostly. `UnendingCharge.add(ServerPlayer, int)` is the API for anything else: it adds to the totem the player carries (offhand first, then the inventory in order), and is lost if they carry none.
- **Spent:** placing a block with a Totem of Unending that has charge in the other hand spends 1 charge instead of the block (`BlockItemUnendingMixin`, wrapping the one `ItemStack.consume` call in `BlockItem.place`; client and server both run it, so the count agrees). Creative players spend nothing (vanilla's infinite materials). In The Beginning placed blocks already heal back to their placer, so charge isn't spent there. An empty bar places normally.

## The Echo Sword

- **A sidegrade, made from a diamond sword** (decided 2026-12-18): there is no netherite path. Against anything but an Echo it is a diamond sword whose hits land again for a third (a zombie in 3 swings like any diamond or netherite sword, a full-diamond Vindicator in 6 against netherite's 11); against an Echo it is the answer (4 swings against netherite's 22). Netherite keeps fire immunity, +1 damage and its own enchantments.
- **Item** `bubbas_totems_artifacts:echo_sword` (`EchoSwordItem`, `Rarity.UNCOMMON`, diamond sword stats: 7 damage, -2.4 attack speed, 1561 durability, enchantability 10), tagged `#minecraft:swords` (pulls in `#minecraft:enchantable/{melee_weapon,sweeping,durability}` and `#minecraft:breaks_decorated_pots`), and repaired with **Echo Shards** (not diamond).
- **Smithing:** Echo Upgrade smithing template + Diamond Sword + Echo Shard in a smithing table, preserving enchantments and components.
- **Echo strike (`EchoStrike`):** `EchoSwordItem.hurtEnemy` (main target only, player attackers only; an Echo's swings don't echo) queues a delayed hit `STRIKE_DELAY_TICKS` (10) ticks later for `STRIKE_DAMAGE_FRACTION` (1/3) of the hit's pre-armor damage (`bta$lastHurt`).
- **True damage & pull:** `bubbas_totems_artifacts:echo_strike` (`scaling: "never"`, tagged `bypasses_armor`, `bypasses_cooldown`, `bypasses_enchantments`, `no_knockback`, `witch_resistant_to`). Saves and restores the target's `damageCooldownTime` and `bta$lastHurt` around `hurtServer`, so the echo neither clips nor gets blocked by hurt cooldowns. On hit, pulls the target toward the attacker with `knockback(0.4, dx, dz, ...)` (guarded for zero horizontal distance), spawning `SONIC_BOOM` and `SCULK_CHARGE_POP` particles and `SCULK_BLOCK_CHARGE`.
- **Echo damage rules (`EchoDamage`, tags `#bubbas_totems_artifacts:echo_resistant_to` and `echo_weak_to`):** Echoes take 2/3 of ordinary physical damage after their armor (melee, projectiles, explosions, falling blocks) and 3x of `echo_strike`. Other damage (fire, magic, Smite's purge) hits normally. Target (decided 2026-12-18): an Echo in its carrier's best gear is 15-25 unenchanted netherite swings, a 30-45 s fight; full netherite comes to 22 (Protection left off; copied, Protection IV would make it 60), full diamond 21, bare 6 (report `totems-echo-gear` in [Echo Armor](echo-armor.md)).
- **Slimes:** Reworked Mobs' slimes bounce plain weapons; the Echo Sword is in `#bubbas_reworked_mobs:hurts_slimes` (it carries the echo), so a plain one hurts them and its echo follows ([slimes](../slimes.md)).
- **Shutdown hygiene:** `PENDING` is cleared on `SERVER_STOPPING` and `SERVER_STOPPED`.

## Echo Upgrade smithing template

- **Item** `bubbas_totems_artifacts:echo_upgrade_smithing_template` (`EchoUpgradeTemplate`, `Rarity.UNCOMMON`): follows vanilla's netherite upgrade template layout with empty-slot icons for sword/helmet/chestplate/leggings/boots and custom `gui/sprites/container/slot/echo_shard.png`.
- **Source:** once per world, when a player kills the Finality Echo: straight into the killer's inventory (the Wither drops its star, but over the void a drop is lost and the world has no other source). With a full inventory it lands at their feet, or on the plaza if they stand over the void, with vanilla's unlimited lifetime (never despawns).
- **Duplication:** 7 diamonds + 1 Echo Shard + 1 template -> 2 templates.
- **Recipe book unlocks:** all Echo smithing recipes and the template duplication recipe unlock on holding `echo_upgrade_smithing_template` (`tools/recipe-unlocks.json`).

## Numbers (`EchoTuning`)

| Constant | Value | Next to vanilla |
|---|---|---|
| `HEALTH` | 30 | zombie 20, vindicator 24, piglin brute 50 |
| `ATTACK_DAMAGE` | 9 (Normal; vanilla scales to 5.5 on Easy, 13.5 on Hard) | zombie 3, wither skeleton 8, vindicator 13 |
| `BASE_ARMOR` | 0, plus the carrier's own armor (no Protection) | zombie 2; in full netherite (20 armor, 12 toughness) an Echo takes 1.41 of a netherite sword's 8 (2.11 after armor, x 2/3): 22 swings |
| `MOVEMENT_SPEED` | 0.3 (stalk 0.8x = 0.24, chase 1.15x = 0.345) | zombie 0.23, vindicator 0.35 |
| `KNOCKBACK_RESISTANCE` | 0.5 | zombie 0, piglin brute 0, iron golem 1.0 |
| `FOLLOW_RANGE` / `LOSE_RANGE` | 48 / 48 | zombie 35 |
| `STARE_CONE` | 0.06, distance-scaled | Enderman 0.025: about 10 / 7 / 5 degrees at 4 / 8 / 16 blocks against its 6.4 / 4.5 / 3.2 |
| `STRIKE_RANGE` | 2.5 blocks | a zombie's reach is about 2 |
| `INTERVAL_MIN/MAX_TICKS` | 900 / 1500 (45-75 s) | a phantom's insomnia check is every 60 s |
| `MAX_NEARBY` | 2, counted within `LOSE_RANGE` (48) | |
| `SPAWN_MIN/MAX_DIST` | 10 / 22 | vanilla monsters spawn 24-128 from a player |
| `STALK_MIN/MAX_TICKS` | 600 / 900 | |
| `SEEN_TICKS` | 8 (the beat) | |
| `HIDDEN_MOMENT_MIN/MAX_TICKS` | 20 / 30 | |
| `HIDDEN_MAX_TICKS` | 100 | |
| `REAPPEAR_TICKS` | 12 (0.6 s warning) | a creeper's fuse is 30 |
| `ATTACK_BEAT` | 6 | |
| `ATTACK_MIN/MAX_TICKS` | 600 / 900 | |
| `NO_CONTACT_TICKS` | 240 | |
| `VANISH_COOLDOWN_MIN/MAX_TICKS` | 200 / 300 | |
| `MAX_VANISHES` | 2 a life, then out of reach it fades | an Enderman teleports without limit, but never fights from nowhere |
| `FADE_TICKS` | 20 | |
| `WAIT_MAX_TICKS` | 2400 (2 min) | |
| `LEAVE_DISTANCE` | 6 blocks | Finality Island's radius is 7 |
| `FINALITY_SPAWN_RANGE` | 12 blocks from the pedestal | Finality Island's radius is 7; the plaza is 78 blocks off |
| `STEP_IN_CHECK_TICKS` | 5 (the level's check on the fighting Finality Echo) | |
| `SPOT_SEARCH_TICKS` | 5 (between searches for a spot behind) | a tamed wolf checks its owner's distance each tick |
| `WAIT_SPAWN_DISTANCE` | 3 blocks | |
| `REPOSITION_RANGE` | 16 blocks: the Finality Echo steps back in behind its carrier past this | |
| `BEHIND_ANGLES` / `FALLBACK_ANGLES` | 0, ±30, ±60 / the Finality Echo's ±90, ±120, ±150, 180 degrees off straight behind | a tamed wolf tries random spots within 3 blocks of its owner |
| `STRIKE_DELAY_TICKS` | 10 (0.5 s) | half of vanilla's 20-tick hurt cooldown |
| `STRIKE_DAMAGE_FRACTION` | 1/3 | pre-armor share echoed as true damage |
| `STRIKE_PULL` | 0.4 | vanilla melee knockback strength, reversed |
| `PHYSICAL_DAMAGE_TAKEN` | 2/3, after armor | Echo resistance to ordinary physical damage; a witch takes 15% of magic |
| `STRIKE_DAMAGE_TAKEN` | 3.0 | Echo weakness to `echo_strike` |
| `CHARGE_CAPACITY` | 576 = 9 stacks of 64, a hotbar's worth | |
| `CHARGE_PER_ECHO` | 16 = a quarter stack; 36 Echoes fill the bar (about 36-45 min of carrying at one per 45-75 s, every one slain) | |
| `CHARGE_PER_CAMP_MOB` | 4; 144 ghostly camp mobs fill it, a camp of 8-12 mobs gives 32-48 | |
| `CHARGE_BAR_COLOR` | `0xA8ECFF` | durability runs green to red |

## Tests

- JUnit `EchoMindTest`: stared at it vanishes after its beat, waits its moment, comes back behind with a beat, then attacks; stares don't matter in the fight; hit while stalking it vanishes; no spot behind fades and leaves; never seen, it still comes after its full stalk; out of reach it vanishes again only after a long spell, and out of reach after its 2nd vanish it fades instead of looping; every state fades when the carrier is gone, and nothing in its senses is a ward; the Finality Echo waits through stares and closeness, attacks when the carrier leaves, when hit, and when its patience ends, and once fighting never vanishes or times out but steps back in when stuck, fading only when its carrier goes; spots behind start straight back at 3 blocks and never lie in front; the Finality Echo's spots are those first, then both sides and the front; the stare cone narrows with distance and is wider than the Enderman's. `EchoDamageTest`: echo strike share, Echo physical resistance and echo strike weakness, hits-to-kill math, an Echo in full netherite or diamond is 15-25 netherite swings and the Echo Sword needs a quarter of that or fewer. `UnendingChargeTest`: the charge stays in the bar; the bar is empty only at 0 and full only at capacity and never shrinks as charge grows; an Echo is worth more than a camp mob; capacity nine stacks.
- Core `echoMirrorsItsCarrier` (body in `EchoGameTest`): copied chestplate with its glint but not its gems, helmet without Protection IV but with Unbreaking, bare legs, the Echo Sword, ghostly, the carrier's profile, stalking, not invisible under an Invisibility effect. Core `echoStrikeFollowsThroughArmourAndPulls` (body in `EchoSwordGameTest`): echo lands 10 ticks later for 1/3 through armor, pulls toward the attacker, preserves the next swing, and never echoes itself.
- Milestone `EchoGameTest`: `staredAtItVanishesAndComesBackBehind`, `slainEchoDropsShardsAndChargesTheTotem`, `chargedTotemPaysForPlacedBlocks` (and a charged totem in the main hand beside blocks leaves the click to them, an empty one doesn't), `finalityEchoWaitsUntilTheCarrierLeaves`, `finalityEchoKeepsFightingThroughAVoidRescue`, `finalityEchoStepsBackInFromAnUntickedChunk` (the level's check pulls a fighting Finality Echo 565 blocks back, nothing forced round it; fails without the check), `wardsDoNotTouchAnEcho`, `echoesFadeWhenTheCarrierLeaves`.
- Milestone `EchoSwordGameTest`: `smithingMakesTheEchoSword` (smithing + enchant preservation + duplication + `#minecraft:swords` + Sharpness/Smite + echo-shard-only repair), `echoesShrugOffSwordsButNotEchoes`, `smiteKillsAnEchoOutright`, `finalityEchoLeavesTheTemplate` (into the killer's inventory; full, at their feet with unlimited lifetime), `plainEchoSwordHurtsASlime`, `finalityEchoRetriesUntilDefeatedAndDropsSafely` (a carrier on the plaza meets nothing, by the pedestal they do; retries after disappearing before defeat, no duplicate live Finality Echo, defeated over the void the template is in the killer's inventory, stops spawning after defeat), `stalkingEchoVanishesBeforeEchoStrikeLands`.
- Client part `echo`: plain Echo Armor, gold-trimmed Echo Armor, and a bare Echo beside a ghostly vanilla husk; player wearing Echo Armor (front, back, trimmed); hotbar icons (charged totem, Echo Sword, template, 4 armor pieces, echo shard); smithing table GUI (empty echo shard slot icon and result), at 16x and 32x.
- Objectives, not yet tests: the once-per-world mark through the real Finality pedestal (`tickFinality`); a swimming carrier's Echo fading for want of a spot; the spawner's rhythm (the owner's to play).

## Not vanilla, and why

- `EchoSpawner.tick`: iterates server players to find carriers (`player-loop`): inventory scanning is per player, not a spatial query.
- `EchoSpawner.tickFinality`: the same per-player check in The Beginning, every half second, until the world's mark is set; it catches the totem however it reached the inventory (pedestal break, use, pickup).
- `EchoSpawner.keepFinalityClose`: the fighting Finality Echo is kept by reference and moved from the level tick. Its own AI stops where its chunk doesn't tick, and the level's UUID lookup finds only entities in loaded sections; a reference can still be moved (the section manager re-homes it) and tells an unload (`UNLOADED_TO_CHUNK`) from a death or a discard.
- `EchoEntity.reappearBehind`: a teleport to a chosen spot. Vanilla's `randomTeleport` drops through to whatever ground lies below (into a ravine) and checks no sight line; the tamed wolf's owner teleport is the vanilla shape for "stand near a player", and its checks (walkable path type, body fits) are what it uses, plus a sight line.
- `EchoStrike`: delays a follow-up `hurtServer` tick through `ServerTickEvents.END_LEVEL_TICK` and saves/restores hurt cooldown fields via `LivingEntityAccessor` because vanilla's `BYPASSES_COOLDOWN` path still overwrites `lastHurt` and `damageCooldownTime`.
- `BlockItemUnendingMixin`: Fabric has no event for "a placed block is about to be used up"; the wrap is on the one `consume` call vanilla makes after a successful place.
- The mind's Phases instead of a Brain: Echoes run on vanilla goals (float, melee), and Phases gives a goal-based mind timed states (rule 8).
