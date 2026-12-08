<!-- dte:A3 -->
# Test world: screenshots (the test world tour)

Part of the [test world spec](README.md).

- **Run:** `./gradlew :testworldshots:runClientGameTest -PmilestoneTests` (Windows: `.\gradlew.bat`). It is a milestone test (test-lite, `specs/quality.md`) and is skipped without the flag.
  - About 50 s on the owner's PC with the mods already built (client start ~10 s, world open ~5 s, roughly 150 screenshots).
  - Screenshots land in `mods/testworldshots/build/run/clientGameTest/screenshots/NNNN_<station>_<view>.png`; the folder is wiped at the start of each run.
  - Look at them after any rebuild of the world or visible change to a station.
- **Parts (owner: split for time):** `-PclientTests=cairns,creepers` photographs only those stations. Each run still starts the client and loads the world (about 20-40 s of overhead); the `cairns` part alone took 74 s with its 30 s wait. `-PmilestoneTests` alone runs all of them. Run only the parts whose stations changed.
  - Parts: hub, preview (the hand-built cairn preview), creepers, cairns, graveyard, loot, arena, crafting, tower, gems, grounds (the testing grounds, beacons and warding), showcase, newwing (the [New Wing](new-wing.md): golems, ropes and vines, the Glimmer cave, the Wanderers plaza, lava fishing and the mining bench, with each kit chest; about 1.5 min).
- **How it works:** `mods/testworldshots` is an internal harness mod (never published, `internal=true`).
  - Its client game test loads the seven mods' built jars (`modsUnderTest` in its `build.gradle`; Gradle builds them first; Fabric Loader picks up every jar with a `fabric.mod.json` on the classpath) plus Fabric API.
  - The game loads a private copy of the jars (`snapshotModJars`, a Sync into `mods/testworldshots/build/modsUnderTest/`), not the jars in each mod's `build/libs`: another agent rebuilding a mod during a tour rewrote its jar in place and crashed the running game ("ZipFile invalid LOC header").
  - Chosen over a hand-made Modrinth-style launch because it reuses Loom's client game test run, Fabric's screenshot API and CI's existing `runClientGameTest` job unchanged. Its server game test task is switched off.
- **The world:** the test copies `testworlds/bubba-test-world` (path passed as `-Dbubba.testworld`) into the run's `saves/` and opens the copy with Fabric's `TestWorldSaveImpl`. (The public `worldBuilder()` only makes new worlds; this implementation class opens any save folder by name through `WorldOpenFlows`.) The pristine folder is never opened.
- **Camera:**
  - The player is switched to spectator (sleepers ignore spectators; no gravity; it can sit inside a wall to read signs), and the HUD is hidden (`gui.hud.toggle()`, the F1 key).
  - Each shot is a `tp` to an eye position, with yaw and pitch computed to look at a target, then waits until chunks have rendered. Night and frozen time come from the world itself.
  - Chest shots open the chest's menu on the server and take two pictures: the contents, and the first slot's tooltip (gems and effects).
  - Shots and coordinates are in `TestWorldShots.java`; update them with the [layout](layout.md) when a station moves.
- **Checks during the tour** (any failure fails the run):
  - clicks the wardrobe's Speed, Haste (checks the three tools) and Take off signs as the player, with a third-person picture in the set;
  - flips the gallery lever and checks that arrows fly;
  - clicks Reset dummies and checks there are five again;
  - summons the Juggernaut for a picture;
  - mines each stone generator's slot, puts a Soulfire Lava source back in the crying obsidian slot and pours lava in its pit, and checks what forms (`showcase_generators`, `showcase_generators_after`);
  - waits up to 300 ticks for the trap beacon to hurt the pig (Poison gems hurt steadily rather than giving the Poison effect).
- **Shot names worth knowing:**
  - creepers: `creepers_signs_north`, `creepers_signs_south`, `creepers_grove`, `creepers_open`;
  - cairns: `cairns_arrival`, `cairns_signs`, `cairns_row`, `cairns_close_11`, `cairns_close_33`, `cairns_unfinished`, `cairns_repair_before`, then 30 s of work, `cairns_repair_after`, `cairns_unfinished_after`, `cairns_vigil`, `cairns_vigil_close`;
  - beacons and warding: `beacons_yard`, `beacons_yard_4layer_signs`, `beacons_gem_chest` (+ tooltip), `beacons_trap_zone`, `beacons_trap_poisoned`, `warding_bell_lane`, `warding_light_rings`, `warding_ground_signs`, `paired_room_beam`, `paired_room_signs`, `paired_room_sleepers`;
  - showcase: `showcase_strip`, `showcase_lava`, `showcase_geyser`, `showcase_crypt_row`, `showcase_noble_yard`, `showcase_pauper_yard`, `showcase_yard_states`, `showcase_camps`, `showcase_camp_skeleton`, `showcase_camp_bogged`, `showcase_nest_cave`, `showcase_giant_grove`;
  - newwing: `newwing_overview`, `newwing_signs`, `newwing_golems_yard`, `newwing_golems_amethyst_stoker`, `newwing_golems_scuttler`, `newwing_golems_tether`, `newwing_ropes_course`, `newwing_ropes_towers`, `newwing_vines_canopy`, `newwing_glimmer_inside`, `newwing_wanderers_plaza`, `newwing_wanderers_signs`, `newwing_lava_fishing`, `newwing_mining_bench`, and the `newwing_*_chest` menus.
