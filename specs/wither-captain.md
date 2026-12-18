<!-- dte:C1,B15,B16,B17 -->
# Reworked Mobs: the Wither Captain and Soulfire Blazes (spec)

**Status: built.** A Nether mini-boss: a rare wither skeleton captain that summons Soulfire Blazes, and a second, slower route to nether stars (star shards) for Infused Gems' perfect gems. Code in `captain/` (server) and `captain/client/` (src/client); every tunable number in `captain/CaptainTuning`.

## The Wither Captain

- **Entity:** `bubbas_reworked_mobs:wither_captain`, a `WitherSkeleton` subclass (B15 is about blocks). Health 120 (wither skeleton 20; raised from 80 once it became undead, so a Smite V netherite sword takes 6 hits, about 5.6 with Smite's outright kill, where it took 4; Sharpness V takes 11); attack damage base 5 (wither skeleton 4) plus the stone sword; inflicts Wither like a wither skeleton; scale attribute 1.1 (model and hitbox); knockback resistance 0.3; follow range 24; 50 xp.
- **Gear:** stone sword, and the Captain's Helm always worn (equipment drop chance 0: the loot table drops it).
- **Boss bar:** vanilla boss bar, blue, notched; players (not spectators) within 32 blocks, checked every 10 ticks. A player in that range with a clear line to it (vanilla `hasLineOfSight`) gets the `wither_captain_seen` event, which opens the Field Guide's Wither Captain page ([events](advancements/reworked-mobs.md#events-for-the-field-guide)).
- **Normal phase:** plain wither skeleton AI.
- **Summoning phase:**
  - starts on its first fight (it targets a player within 16 blocks, or is first hit by any living thing; it then turns persistent so it won't despawn mid-fight), and again after 4 hits taken in the normal phase;
  - has 1-3 summon beats (uniform): the first at 30 ticks, then every 50; the phase ends 60 ticks after the last. A whole phase lasts 2.5-9.5 s;
  - more players, more blazes: each beat summons one blaze per player fighting it (hurt it in the last minute and within its 32-block boss bar range, or its target; the shared kill credit list), 1 to 3 (`BLAZES_PER_BEAT_MAX`), so two players face 2-6 a phase and three or more 3-9;
  - no summons while 4 of its blazes are alive, plus 2 for each extra fighter (4, 6, 8);
  - takes 25 % damage;
  - stands still facing its target and doesn't attack (a priority-0 goal holding move, look and jump);
  - blazes appear 2-3.5 blocks out and 1.5 up, with a soul fire burst; under a low ceiling (a 3-high fortress corridor) 1, 0.5 or 0 up, the highest with room (8 spots tried, `SUMMON_TRIES`, each from `SUMMON_HEIGHT` down by `SUMMON_HEIGHT_STEP`); with no room round it, where it stands; sounds: evoker prepare-summon (low pitch) at the start, blaze shoot per blaze;
  - wells up Soulfire Lava round it (below, "Soul lava");
  - synced as one boolean entity data (`summoning`); the client blends it 0-1 over 10 ticks.
- **Soul lava** (`CaptainLava`, numbers in `CaptainTuning`; World Tweaks' [Soulfire Lava](world-tweaks/soulfire-lava.md), looked up by id, a required mod, B22):
  - 3-5 pools a phase (uniform): the first spot warned 10 ticks in, then one every 20, while the phase lasts (a one-blaze phase, 90 ticks, fits 4);
  - the first pool wells up at its own feet (it and its blazes are immune, so standing in it only keeps the player off); each later spot is a floor spot up to 4 out and 2 up or down, towards its target (vanilla `LandRandomPos.getPosTowards`, or `getPos` with no target, which also keeps off lava, water and its home bounds), on air or a replaceable block (grass, fire, snow: `BlockState.canBeReplaced()`) with no fluid there but lava flowing over it, never a source, 10 tries a tick. Vanilla's land search shuns lava, so once its flow covers the floor round it, 10 more spots at its feet level are tried (`BlockPos.randomBetweenClosed`, solid floor under them): a pool wells up inside its own spreading lava. A pool that still finds none tries again next tick, until the phase ends;
  - the tell: soul and soul fire flame particles bubble on the spot for 15 ticks, with a low soul escape sound; then a Soulfire Lava **source** wells up (lava bucket empty sound, soul fire burst). It flows as Nether lava does: up to 7 blocks out, a block every half second, and over edges as lavafalls. A spot a lava source reached since its warning is skipped;
  - **drained when the phase ends** (however it ends: done, warded, its death, discarded): each source it placed that is still there goes (a fizz), and the flow recedes as lava does, about 3.5 s. A player who buckets one up keeps it. The sources are saved with the captain; one unloaded mid-phase drains them on its next tick loaded;
  - outside the Nether (a Soulfire Lava bucket evaporates there) or with `mobGriefing` off, each spot gets the tell and a fizz of soul wisps, no lava;
  - the captain and its blazes are fire immune (and its helm carries Soulguard), so only the player is hurt: 6 every half second and Soulfire burning (`specs/soulfire.md`).
- **Summoning look** (client):
  - **pose** (`CaptainPose`, blended over the vanilla pose by the summoning amount): head leaned back with a slow bob; both arms spread out to the sides, waving slowly up and down; the sword arm twisted so the blade points up from the outstretched hand, clear of the head;
  - **aura** (`CaptainAuraLayer`): the vanilla Wither's energy swirl over an inflated copy of the skeleton, posed like it. Soul-tinted by default (`CaptainAuraLayer.TINT = SOUL_TINT`; `VANILLA_TINT` is the Wither's own grey, a one-line switch);
  - **particles** (`CaptainParticles`): soul fire flames spiralling up round it, the odd soul.
- **Drops** (`loot_table/entities/wither_captain.json`): the vanilla wither skeleton table (bones, coal, the skull's usual chance) + 1-2 Nether Star Shards + the helm at 25 % (shards and helm: no killed-by-player condition, no looting bonus).
- **Wither skeleton skull: about 1 in 3** (owner, 2026-11-25: a better way to skulls than vanilla's 2.5 %). An extra skull roll like vanilla's (killed by a player, `random_chance_with_enchanted_bonus` on Looting): 32 % without Looting, 36 / 40 / 44 % with Looting I / II / III. With the included vanilla roll (2.5 %, Looting 3.5 / 4.5 / 5.5 %), a player kill gives at least one skull 33.7 % of the time (Looting III about 47 %); both rolls landing (two skulls) is under 1 %.
- **Natural spawning:** a natural wither skeleton spawn standing in a fortress becomes a captain 1 in 50, if no captain is within 48 blocks (mixin on `NaturalSpawner.spawnCategoryForPosition`'s `getMobForSpawn`, using vanilla's `NaturalSpawner.isInNetherFortressBounds`). Spawners and commands as normal; no fixed spot, no respawn rules.

## The captain's mind

`WitherCaptain.Mind` on `Phases` (`wither captain`), ticked in `customServerAiStep`. The rules: [mob behaviour](mob-behavior.md). Numbers in `CaptainTuning`. Not saved: a captain loads NORMAL.

### Player-action table

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **NORMAL** | Vanilla wither skeleton: chases within its follow range (24) | Fights (vanilla melee); its first fight starts SUMMONING | Vanilla targeting | Vanilla: paths round | The first hit starts SUMMONING; later, 4 hits start it again | As melee | Vanilla: its target is gone | Vanilla drops the target | Can't be leashed (a monster); vanilla | Vanilla pathing | Vanilla nearest target | No change (wither skeletons don't burn) | WARDED |
| **SUMMONING** (at most 10.5 s) | Summons on, facing its target, lava pools welling up towards them; ends 3 s after its last blaze, its lava drains | As walks away | Summons on | Summons on | Takes a quarter of the damage; hits don't count toward the next phase; the lava keeps coming | As melee | Summons on | Summons on | Can't be leashed; pushed, it stands where it lands | Summons on | Its blazes target its target | No change | WARDED: the summoning is broken off (blazes already summoned stay, its lava drains) |
| **WARDED** (at most 10 s) | Backs off until the scare wears off, then NORMAL | As walks away | As walks away | As walks away | Keeps backing off: the scare wins; hits don't start a summoning | As melee | The holder's avoid target dropped: NORMAL | Keeps backing off (warding scares from any holder) | Can't be leashed; pushed, the ward's goal still moves it | Backs off round it | Backs off from the holder only | No change | A new pulse renews the scare |

### States (the `Phases` builder in words)

- **NORMAL:** open-ended (plain wither skeleton AI). Its first fight (a targeted player within 16, or the first hit by any living thing) and every 4th hit after a phase → SUMMONING.
- **SUMMONING:** wells up its lava pools as it summons (each with a 15-tick tell); leaving the state stops new pools, and the next tick not summoning drains the placed ones. Limit `SUMMON_LIMIT` (210: the longest phase, three blazes and the linger, plus a second) → NORMAL; it normally ends itself 60 ticks after its last blaze. No beat: the prepare-summon sound is the tell, and the first blaze comes 30 ticks in. `SummonGoal` (priority 0: move, look, jump) holds it still facing its target. Leaving it, however it ends, clears the synced `summoning` flag and the hit count.
- **WARDED:** limit `WARDED_TICKS` (200) → NORMAL. Beat `WARDED_BEAT` (10): a low rattle, its head to the holder. Entered from either state when it is warded off (`specs/mob-behavior.md` rule 10, `sense/Warded`): an avoid target in its brain (a memory store it ticks itself; a Totem of Warding's pulse leaves the holder there for 5 s) or a goal above its own holding its legs (the ward's flee or walk-out goal outranks `SummonGoal`). A summoning in progress is broken off. No summoning starts and hits don't count while warded. Neither held any more: NORMAL.

## Soulfire Blazes

- **Entity:** `bubbas_reworked_mobs:soulfire_blaze`, a `Blaze` subclass with blaze attributes and vanilla blaze AI. Texture: the vanilla blaze recoloured to a soul ramp (owner, 2026-11-25: keep vanilla soul colours, match the vanilla blaze's contrast): each step keeps the vanilla blaze colour's OKLCh lightness, the hue sweeps from the soul lantern's deep blue-violet (h 267) in the shadows to soul fire cyan (h 198) from the mids up, and chroma runs near the vanilla blaze's (0.055-0.15); the brightest yellow step becomes vanilla soul fire's bright cyan (L 0.90, C 0.13), since cyan can't be both that light and saturated. Table `BLAZE_TO_SOUL` in `tools-local/make_captain_textures.py`. The renderer hides the orange burning overlay a charged blaze shows; soul fire flame particles drift off it instead, and vanilla's large blaze smoke becomes soul particles (owner, 2026-11-25), each of the two puffs a tick 1 in `CaptainTuning.SOUL_SMOKE_ONE_IN` (6) times (`mixin/BlazeSmokeMixin`); its burn-out puff is soul particles too.
- **Soulfire charges:** their own entity `bubbas_reworked_mobs:soulfire_charge`, a `SmallFireball` subclass: 7.5 damage (blaze fireball 5; Soulfire damage that no totem saves from, split into fire and soul parts for undead, Soulguard and Fire Resistance: `specs/soulfire.md`), 5 s of Soulfire burning, soul fire flame trail, drawn as the Soul Fire Charge item. The same entity is what a thrown or dispensed Soul Fire Charge fires. The blaze's attack goal is vanilla's; a mixin swaps the fireball it creates. Where a charge lands it places fire through vanilla `BaseFireBlock.getState`, so soul fire on soul sand and soul soil and ordinary fire elsewhere (no new block, B15). No change to water or other fire rules.
- **Summoned blazes** remember their captain (UUID and his last loaded spot, saved) and burn out (a puff of soul fire, no drops) when it dies (the captain burns out his blazes within 48 blocks) or is surely gone, checked every 20 ticks: found but dead, or not loaded while every chunk round his last spot has its entities loaded (`world/Absence`, [remembered entities](vanilla-subsystems.md#remembered-entities)). A captain whose chunk only unloaded leaves his blaze burning.
- **Natural spawns:** soul sand valley monster spawns, weight 2 (skeleton 20, ghast 50, enderman 1), groups of 1.
- **Drops:** the vanilla blaze table with **soul blaze rods** in place of blaze rods (`loot_table/entities/soulfire_blaze.json`; `specs/soulfire.md`).

## Captain's Helm

- **Item:** `captains_helm`, its own armour material with netherite's numbers (3 armour, 3 toughness, knockback resistance, netherite durability), repaired with netherite ingots, fire-resistant item, default rarity. Equipment asset `bubbas_reworked_mobs:captains_helm` (`assets/.../equipment/captains_helm.json`, humanoid layer only).
- **Look:** a netherite helmet palette-swapped to polished blackstone (icon and worn layer), plus two horns, each three box segments bent up twice (`CaptainsHelmHorns`).
- **Worn horns:** `CaptainsHelmHornsLayer`, a render layer added to every humanoid renderer (players, armour stands, zombies, skeletons, the captain), drawing the horns with the root then head transform, armour render type (glint when enchanted). Chosen over Fabric's `ArmorRenderer`, which replaces vanilla's helmet drawing (and trims) instead of adding to it.
- **Soulguard:** the helm carries the Soulguard I enchantment as its default enchantments component, so every helm has it, its tooltip shows it and it glints. Soulguard (`specs/soulfire.md`) gives full Soulfire immunity; ordinary fire and lava still hurt. The old hard-coded soul fire perk (`captain/CaptainsHelm`) is gone. `enchantment_glint_override: false` on the item would hide the glint if the owner prefers.

## Nether Star Shard

- Item `nether_star_shard`, uncommon, fire-resistant. Recipe `nether_star_from_shards`: four shards, shapeless, category misc; unlock generated by `tools/recipe-unlocks.py`.

## Items and art

- Spawn eggs `wither_captain_spawn_egg` and `soulfire_blaze_spawn_egg`: the Captain's egg is vanilla's wither skeleton egg with the Captain's Helm horns on top (`textures/item/wither_captain_spawn_egg.png`, 16x + 32x, `tools-local/make_captain_egg_texture.py`); the Soulfire Blaze's is vanilla's blaze egg recoloured onto the Soulfire Blaze's soul ramp by OKLab lightness (`textures/item/soulfire_blaze_spawn_egg.png`, 16x + 32x, same script; owner, 2026-11-25). All four items are in the Reworked Mobs creative tab and beside their vanilla relatives: the Captain's egg after the wither skeleton egg and the Soulfire Blaze's after the blaze egg (Spawn Eggs), the Nether Star Shard after the nether star (Ingredients), the Captain's Helm after the turtle shell (Combat) ([robbing-and-mining](undead/robbing-and-mining.md) "Creative tab").
- Textures (16x and 32x, B16) come from `mods/bubbas_reworked_mobs/tools-local/make_captain_textures.py`: Soulfire Blaze, Nether Star Shard, helm icon, helm worn layer, horn texture. Rows in `docs/art-todo.md`.

## Prior art

`tools/prior-art.py "wither skeleton boss soul fire blaze"` found nothing; no library. Vanilla subsystems throughout: wither skeleton AI, blaze AI and fireball, `BaseFireBlock.getState`, vanilla boss bar, `NaturalSpawner.isInNetherFortressBounds`.

## Tests

- **Core:** `captainSummonsWhenItFightsAPlayer` (body in `CaptainGameTest`).
- **Milestone, soul lava:** `summoningWellsUpSoulLavaAndDrainsIt` (in a Nether arena at 40008, 100, 40008: at least 3 sources, one at its feet, all gone when the phase ends); `noSoulLavaOutsideTheNether`.
- **Milestone `CaptainGameTest`:** the phase cuts damage to a quarter, summons 1-3, ends, and comes back after 4 hits; melee within 1.5x a wither skeleton's; 100 loot rolls (1-2 shards each, a helm and bones turn up; 100 player kills: a skull turns up; no skull without a player kill); four shards craft a star; a Soulfire Blaze shoots charges, never vanilla fireballs; a charge hits harder than a fireball; charges place soul fire on soul sand and fire on netherrack; a helm-wearing mob takes nothing in soul fire and is hurt in fire (with the Soulguard tests in `SoulfireGameTest`, which also checks the helm carries Soulguard I); summoned blazes burn out on the captain's death; `summonsBlazesClearOfALowCeiling` (in a 3-high, 3-wide corridor no blaze appears inside a block); `summonedBlazeKeepsBurningWhileItsCaptainIsUnloaded` (a captain unloaded far off keeps his blaze; a removed one's blaze burns out); no captain outside a fortress.
- **Warded:** Totems & Artifacts' `WardingGameTest.pulseBreaksAWitherCaptainsSummoning`: a pulse takes a summoning captain to WARDED within 3 ticks, the summoning broken off, and it backs off.
- **Client part `captain`** (`CaptainClientGameTest`): captain-summon-front/side, soulfire-blaze, helm-front/side/close (armour stand), captain-normal, helm-icon (hotbar).

## Milestone test objectives (no test yet)

- Natural spawning in a real fortress: some wither skeleton spawns become captains, never two within 48 blocks.
- Soulfire Blazes appear naturally in soul sand valleys.
- A player (not a mob) wearing the helm takes no damage in soul fire and is hurt in fire. The current test uses pigs penned in glass, because test players don't take block effects server-side.
- Client: the soul lava tell and pools round a summoning captain in the Nether.
- A captain killed mid-phase drains its lava; one unloaded mid-phase drains it when it loads again.
- Client: the summoning pose, aura and particles, a Soulfire Blaze, and the helm worn and as an icon, at 32x too.

## Open

- Tests missing for fortress captain spawning, the 48-block spacing and soul sand valley blazes (above).
- The helm immunity test uses pigs, not a player.
- A few javadocs in `captain/` are longer than labels (B38): trim.
