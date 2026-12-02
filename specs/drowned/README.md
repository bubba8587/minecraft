<!-- dte:C1,B17,B18,B19 -->
# Reworked Mobs: drowned (spec)

**Status: built.** A segment of Bubba's Reworked Mobs (C1). "The lurker" and "Owner answers" are the owner's design as given; the other parts describe what the code does.

## Parts

- [The mind, player actions, numbers, and builder's choices](mind.md): `DrownedMind` (`Phases`), shore spots, staring/sinking, lunging, hunting swimmers, player-action tables, restless lurking, cost, tuning numbers, and non-vanilla hooks.
- [Grip, poses, and meters](grip-and-poses.md): upright/lying postures, land crawl, ankle hold, riding mechanics, grip meter, death times, extra holders, and HUD/world meters.
- [Tests and station idea](tests.md): core, milestone, and client test objectives, plus the planned test world station.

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
  - A drowned doesn't have to spawn at its lurk spot: it can spawn deeper and **swim to a lurk spot**. A lurk spot is a shallow spot near the shore where **a standing drowned's head just breaks the surface** (water about 2 deep over a floor, by the shore). There it **floats with just its head slightly above the water**.
- **D2 Staring:** stared at, it **sinks right below the water** (the creeper peekaboo mechanic in reverse: it hides by sinking). It waits for you to come close to the water and turn your back.
- **Two poses:**
  - **Lying down** while crawling on land (a **sidewinding, staggered crawl**) and while swimming.
  - **Upright** while lurking in a lurk spot and while drowning a grabbed player.
- **The grab:** once it has you it **only moves backwards**, dragging you toward **the deepest water**. Periodically it hits you for a small amount of damage, and **that hit makes your breath drain faster**.
- **D3 Breaking the grip:** a visible meter (like the creeper's startle meter, B19: no hidden timers). **Lots of fast hits, or hits with the right things, loosen it**: axes and Impaling heavily, Knockback helps, Riptide yanks you free. Respiration, Water Breathing, and Conduit Power only buy time.
- **D4 Who:** they grab **players and passive mobs**.
- **D6 Tridents:** no trident throwing; **tridents move into buried treasure loot** as a rare item.
- **D7 Vanilla:** zombie-to-drowned conversion stays; a low rate of random natural spawns stays (like the other undead).
- **D8 No drowned sleepers** in open water. The one exception is the shipwreck crew (owner), in `specs/undead/shipwrecks.md` "Drowned sleepers in shipwrecks"; they wake as plain vanilla drowned (flagged vanilla like spawner drowned, so none of this spec applies to them).
- **Drowned must be dangerous, and the grip meter visible** (owner): see [grip-and-poses.md](grip-and-poses.md#the-grip).

## Setup

- **No new entity type.** Every vanilla `Drowned` gets the behavior through `mixin/DrownedMixin` (natural spawns, zombies that drowned, eggs, commands). Code: `drowned/` package; all numbers in `DrownedTuning`.
- **Goals:**
  - Vanilla's trident goal, melee chase (`DrownedAttackGoal`), night beach walk (`DrownedGoToBeachGoal`), and every target goal are wrapped in `VanillaOnlyGoal`: they run only on a drowned that stays vanilla (below). The melee chase also runs while the mind hunts a swimmer ([mind.md](mind.md#the-mind)).
  - `DrownedLurkGoal` (priority 0, MOVE/LOOK/JUMP) holds movement while the mind steers (every state except IDLE and the hunt's chase).
  - When the mind is idle, vanilla's daytime "go to water", swim-up, stroll, and look-around goals run.
- **Spawner drowned stay vanilla** (owner, "for now"):
  - `DrownedAccess.brm$makeVanilla()` permanently turns the rework off: vanilla goals and targeting, vanilla attributes (20 health, 2 armor, speed 0.23), vanilla gear (tridents included).
  - Called at the head of `Drowned.finalizeSpawn` when `EntitySpawnReason.isSpawner(reason)` (spawners and trial spawners). Saved as `bubbas_reworked_mobs:vanilla`.
  - Lives in `DrownedMixin`'s own hook, not the shared `MobFinalizeSpawnMixin`, because it must run before vanilla picks the drowned's gear.
- **Attributes** (via `Drowned.createAttributes`): 60 health, 6 armor, 0.6 knockback resistance, speed 0.23. On land a transient -40% speed modifier (it crawls).
- **No tridents:**
  - Drowned don't spawn holding one (removed after vanilla's equipment roll; fishing rods stay).
  - One picked up off the ground is held, never thrown.
  - Buried treasure gets one extra pool rolling a trident at 10% (Fabric `LootTableEvents.MODIFY`, skipped when a datapack replaced the table).

## Spawning

- Owner's aim: "a handful of them if you're travelling near the ocean".
- Vanilla's rules apply: water, depth, darkness, 1 in 40 (1 in 15 in river-type biomes).
- Drowned are `MONSTER`, so the natural monster cap cut (`SpawnStateMixin` → `MonsterCap.allows`) applies to their natural spawns. The cut checks `type.getCategory() == MONSTER`, with no type list.
- **Their own allowance past the cut:** once the cut cap is full, a natural drowned may still spawn while fewer than 5 drowned are within 48 blocks of the spot (`MonsterCap.allows`, `DrownedTuning.NATURAL_NEAR_*`). Without it, land monsters fill the cut cap at night and drowned are very rare.
- Zombie-to-drowned conversion is untouched (vanilla zombies only; our woken zombies never convert).

## Bogged

Bogged lurk and ambush like the drowned, in swamp water and mud by reeds, but never grab: `bogged/BoggedLurk`. Spec and numbers in `specs/undead/variants.md` "Undead variants".

## Open

- Owner to playtest the numbers (all in `DrownedTuning`): health and armor, drag speed, the grip's rise and the per-hit points, the death times.
- Owner to review the builder's choices in [mind.md](mind.md#builders-choices-the-owner-may-want-to-change-these), in particular: when it leaves the water (only to reach a victim at the edge), someone staring keeps everyone safe, it lurks day and night, and the danger counting from grip 50.
- Owner: grab by the feet is built; a flailing or lying-on-the-back pose for the held victim is not (say if wanted).
- Test world "drowned shore" station: not built; build it when the owner wants to playtest drowned there.
- Compatibility: Armored Foes (gives mobs armor) with the stronger drowned, before release.
