<!-- dte:C8,B15,B17 -->
# World Tweaks: Amethyst Golem (built)

Part of the [Bubba's World Tweaks spec](README.md).

A small built golem that records note block tunes and sings them back in amethyst.

**Design (owner):**

- **Built only:** never spawns naturally. A carved pumpkin (or jack o'lantern) on **one amethyst block** (copper golem size), by hand or dispenser. No new blocks (B15).
- **Recording:** right-click it and it listens; every note block played nearby is stored (pitch and timing) until it's right-clicked again. Nothing heard between the clicks wipes the recording.
- **Singing in amethyst:** it plays its recording back in amethyst at the recorded pitches, not with note block instruments.
- **Tuning:** right-click with an amethyst shard (not used up) to step the song up a semitone, wrapping round like a note block.
- **Jukebox as workstation:** the nearest jukebox is its spot, like a villager's job block; one golem per jukebox (a choir is several jukeboxes side by side). It stands on it and sings its song non-stop; if a jukebox nearby plays a disc, it dances (like an allay).
- **Synced starts:** a song only starts on a fixed beat of the day clock, so golems with the same song stay in step.
- **Wind chime:** a golem with no recording chimes at every vibration at or above a numeric floor of vanilla's vibration frequency, pitched by the frequency. The floor is the only filter.
- **Noise:** its sounds are ordinary; nothing special-cased for Reworked Mobs.
- **Drops:** never more amethyst than it was built from (drops nothing).

**As built:**

- Entity `bubbas_world_tweaks:amethyst_golem`, `golem.AmethystGolem extends AbstractGolem implements VibrationSystem`. `MobCategory.MISC`, 0.49 x 0.98, eye height 0.8125, tracking range 10, 12 health, speed 0.2, step height 1 (the copper golem's numbers). Spawn egg after the Copper Golem's in Spawn Eggs.
- Goals: float; startled (vanilla's panic, after its beat); hold still while listening; hold the body while it walks to or stands on its jukebox (the mind paths, [Mind](#mind)); water-avoiding stroll; look at player; random look.
- Build: `mixin/CarvedPumpkinAmethystGolemMixin` at HEAD of `CarvedPumpkinBlock.trySpawnGolem` and RETURN of `canSpawnGolem` (dispensers); `aisle("^", "#")` on `minecraft:amethyst_block`; spawns through vanilla's `spawnGolemInWorld` (`mixin/CarvedPumpkinBlockInvoker`) at the amethyst block's position.
- **Listening:** one plain `GameEventListener` (`SongListener`, no vibration travel delay), radius = `NOTE_BLOCK_PLAY`'s notification radius (16, the allay's range). Pitch from the note block's `NOTE` state; a non-tunable instrument (mob head) records as note 12. `JUKEBOX_PLAY` / `JUKEBOX_STOP_PLAY` drive dancing like the allay; every 20 ticks it checks the disc jukebox is within 10 blocks and still has a record.
- **Recording** (`golem/GolemSong`): `tick << 5 | note` ints, ticks from the first note, sorted. Cap `GOLEM_RECORD_CAP_TICKS` 6000 (5 min, then it stops itself), `GOLEM_MAX_NOTES` 4096. Saved as `song`, `tuning` (0-24), `jukebox`; a recording in progress isn't saved.
- **Voice:** sound event `bubbas_world_tweaks:entity.amethyst_golem.sing` = vanilla `block/amethyst/resonate1` only (owner: vanilla's four resonate recordings sit at different pitches, so a random pick made notes wander; the amethyst chime, shimmer at 0.2 volume, was nearly inaudible and didn't sound like a note even at full volume). Pitch `NoteBlock.getPitchFromNote(note)`, volume `GOLEM_CHIME_VOLUME` 1.0, NEUTRAL, plus a `NOTE` particle colored `note / 24`. Tuning transposes the whole song together across the 0–24 range (`GolemSong.shiftSteps` / `shiftOffset` / `tunedNote`) without breaking melody intervals: shifting up steps the whole song up by a semitone until its highest note hits 24, then wraps to place its lowest note at 0. Wind-chime notes wrap `(note + tuning) mod 25`.
- **Beat clock:** the dimension's day clock (`Level.getDefaultClockTime()`), or game time on ticks where it stood still (`advance_time` false, no clock). `GOLEM_BEAT_TICKS` 20 (owner: the first 1000-tick hour beat left golems silent most of the time). A song starts only when the clock is a multiple of its period = length rounded up to whole beats, so every golem with the same song is on the same bar and a newcomer joins at the next start of the song.
- **Wind chime:** vanilla `VibrationSystem` (like the allay and sculk sensor), radius `GOLEM_CHIME_RADIUS` 8 (builder: sculk sensor range rather than the allay's 16). Only with no song and not recording, frequency >= `GOLEM_CHIME_FLOOR` 2 (footsteps are 1). Vanilla's rules still apply (sneaking, wool, spectators) and the vibration particle shows. Note = `round((frequency - 1) * 24 / 14)` + tuning; holds the singing pose 10 ticks.
- **No feedback loops:** chimes, cues and particles are plain `level.playSound` / particles with no game event, so nothing hears them as a vibration; it only records note blocks.
- **Jukebox claim:** POI `bubbas_world_tweaks:golem_jukebox` on all jukebox states, 1 ticket, via vanilla `PoiTypes.register` (Fabric's `PoiHelper` is deprecated for removal). Every `GOLEM_JUKEBOX_CHECK_TICKS` 100 (staggered) it checks its claim exists within 32 blocks, or claims the nearest free one within `GOLEM_JUKEBOX_RADIUS` 16 (`PoiManager.findClosest` + `take`). Released on death or discard, and in the old dimension when it goes through a portal (it arrives with no jukebox and finds one there); kept while unloaded. Jukeboxes the saved POI data doesn't list (placed before the mod was installed) are added when their chunk loads: `mixin/PoiManagerJukeboxMixin` runs `AmethystGolems.indexJukeboxes` after vanilla's `PoiManager.checkConsistencyWithBlocks`, scanning only sections whose palette may hold a jukebox (`maybeHas`, as vanilla's own check). Singing needs the jukebox (builder's choice: a golem off its jukebox is silent and wanders). A jukebox broken under its claim is let go at once; one it can't path to the top of `GOLEM_PATH_TRIES` 4 times (a path every second, or a walk past `GOLEM_WALK_TICKS` 400) is let go and skipped for `GOLEM_UNREACHABLE_TICKS` 1200 (`Attempts`), so it neither tugs at it forever nor holds it from another golem.
- **Cues:** start recording `AMETHYST_BLOCK_RESONATE` pitch 1.2 + note particles; stop with a song: the sing sound at pitch 1.6 + happy-villager sparkles; stop with nothing heard `AMETHYST_CLUSTER_BREAK` pitch 0.6 + smoke.
- Loot table `entities/amethyst_golem.json` empty.
- **Animation sync:** synced flags `dancing`, `singing` (song in progress or within 10 ticks of a wind chime), `waiting` (has a song, on its jukebox, between songs), `recording`. Every chime sends `level.broadcastEntityEvent(golem, 100 + note)` (events 100-124; vanilla uses up to 72): one tiny packet per note per tracking player, nothing per tick. Chords count once and keep the highest pitch.
- **Poses** (`client/golem/AmethystGolemAnimations`): note envelope 1.5-tick attack, 5.5-tick quadratic decay (fast passages keep the mouth fluttering); jaw `0.55 rad x envelope` (+0.12 held while performing); the four crystals ring with a damped flick and the cluster swells up to 14 %; head tips back 0.2 + 0.3 x pitch; body and head sway to alternate sides about every 12 ticks of notes. Waiting: head bowed, hands folded in front. Dance (arms up, rocking) and listen (head cocked, hand to the head) take priority. Sing and wait blend over 5 ticks.
- **Cost (server):** idle vibration ticker, an index pointer into the sorted notes, a block read every 20 ticks while dancing, a POI lookup every 100 ticks. On chunk load, a palette check per section and a scan only of sections holding a jukebox.
- **One look** (owner, 2026-12-03: the Fork, Shardback and Choir name-tag looks were dropped): 23 px tall with its crystal crown, the copper golem's hitbox. Client part `golem-looks` (only when named) shows it from every side, singing and dancing, at 16x and 32x.
- **Model and art:** in `docs/art-todo.md`; generator `tools-local/make_amethyst_golem_textures.py` (`--preview DIR`, `--dark-eyes` for the earlier dark-eyed face) paints it. It reads box sizes, UV offsets and part rotations from `AmethystGolemModel.java`, stops on overlapping UVs, and works out each crystal face's in-game light from vanilla's entity lighting (`Lighting.DIFFUSE_LIGHT_0/1`, `light.glsl`: 0.4 ambient + 0.6 per light) to choose white or lilac, so a new crystal angle needs no measuring. Lilac amethyst-cluster palette only, white eyes, crystal crown on its head (`crystals` > `crystal_center/left/right/back`, separate parts for the animation), a geode hole in its belly, `jaw` hinged at its back top edge (xRot positive opens). Body 16 px tall, crown to 23 px. Entity faces render at 100 % (top), 74 % (front/back), 50 % (sides), so whites are placed per face (cream up, cool white front/back, lilac-white sides); truly unshaded whites would need an emissive layer.
- **Not vanilla:** the jukebox POI (vanilla has none). Vanilla indexes a section's POIs only on its first scan (no saved POI section, or one marked not valid) or a block change, and never rescans a valid section when a new POI type appears, so the mod adds missing jukeboxes after vanilla's chunk-load check (above). Test: `GolemActionGameTest.amethystFindsAJukeboxFromBeforeTheMod`.

## Mind

Where it is and what holds it is a `Phases` (`specs/mob-behavior.md`): IDLE, GOING (to its jukebox), ON_JUKEBOX, LISTENING (recording or dancing, both modes with their own ends), STARTLED, HELD. Singing and the wind chime run on their own clocks beside it.

| State | Breaks or moves its jukebox | Walls in it or its jukebox | Leashes or boats it | Hits or shoots it | Its chunk unloads | Right-clicks it, plays a disc nearby | Anything else (walks away, stands by, sneaks, hides, creative or spectator, a second player, day or night, dies or logs out) |
|---|---|---|---|---|---|---|---|
| IDLE | claims the nearest free one within 16 at its next check (5 s) | a jukebox it can't reach was let go and is skipped a while | HELD | STARTLED | saved; carries on | LISTENING | nothing |
| GOING | checked every tick: lets go, IDLE | 4 paths that can't reach: lets go, skipped a while, IDLE; 20 s limit counts as a try | HELD | STARTLED | saved; walks on | LISTENING | nothing |
| ON_JUKEBOX | falls off, lets go, IDLE | stays (it's there); pushed off: GOING | HELD | STARTLED | saved; next song starts on the beat | LISTENING | nothing; sings to no one too |
| LISTENING | keeps listening; dancing stops when the disc's jukebox stops (checked every second) | stays | HELD, recording goes on | STARTLED, recording goes on while it runs | a recording in progress isn't saved | right-click again ends recording; the disc ending ends dancing; then back to its jukebox | nothing |
| STARTLED | runs, then back to its jukebox | runs, then as IDLE | runs on the lead, then HELD | keeps running (the 3 s don't restart) | saved; ends at its limit | recording goes on; listens again after | nothing |
| HELD | re-checked once let go | re-checked once let go | let go: IDLE | STARTLED (runs on the lead), then HELD | saved with the lead | recording goes on | nothing |

Per state (limit and fallback, beat, what it re-checks):

- **IDLE**: open-ended (no jukebox to stand on: strolls). Every tick: a jukebox claimed, recording or dancing.
- **GOING**: `GOLEM_WALK_TICKS` 400, then IDLE (a failed try). No beat. Every tick: lead or boat, the jukebox still there, on it yet; a path every 20 ticks (`Attempts`).
- **ON_JUKEBOX**: open-ended (sings, or waits for the beat). Every tick: still on it, jukebox still there.
- **LISTENING**: open-ended (recording stops itself at `GOLEM_RECORD_CAP_TICKS`; dancing is re-checked every second). Holds still.
- **STARTLED** (anything in vanilla's `panic_causes` tag): `GOLEM_STARTLED_TICKS` 60, then IDLE. Beat 8: stops and looks at the attacker; then vanilla's `PanicGoal` at the copper golem's speed (1.5).
- **HELD** (on a lead or riding): open-ended (a player is moving it). Every tick: let go, then IDLE.
