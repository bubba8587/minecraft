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
- Goals: float; hold still while recording or dancing; stand on its jukebox (paths to the block above, re-paths every 20 ticks, then holds MOVE); water-avoiding stroll; look at player; random look.
- Build: `mixin/CarvedPumpkinAmethystGolemMixin` at HEAD of `CarvedPumpkinBlock.trySpawnGolem` and RETURN of `canSpawnGolem` (dispensers); `aisle("^", "#")` on `minecraft:amethyst_block`; spawns through vanilla's `spawnGolemInWorld` (`mixin/CarvedPumpkinBlockInvoker`) at the amethyst block's position.
- **Listening:** one plain `GameEventListener` (`SongListener`, no vibration travel delay), radius = `NOTE_BLOCK_PLAY`'s notification radius (16, the allay's range). Pitch from the note block's `NOTE` state; a non-tunable instrument (mob head) records as note 12. `JUKEBOX_PLAY` / `JUKEBOX_STOP_PLAY` drive dancing like the allay; every 20 ticks it checks the disc jukebox is within 10 blocks and still has a record.
- **Recording** (`golem/GolemSong`): `tick << 5 | note` ints, ticks from the first note, sorted. Cap `GOLEM_RECORD_CAP_TICKS` 6000 (5 min, then it stops itself), `GOLEM_MAX_NOTES` 4096. Saved as `song`, `tuning` (0-24), `jukebox`; a recording in progress isn't saved.
- **Voice:** sound event `bubbas_world_tweaks:entity.amethyst_golem.sing` = vanilla `block/amethyst/resonate1` only (owner: vanilla's four resonate recordings sit at different pitches, so a random pick made notes wander; the amethyst chime, shimmer at 0.2 volume, was nearly inaudible and didn't sound like a note even at full volume). Pitch `NoteBlock.getPitchFromNote(note)`, volume `GOLEM_CHIME_VOLUME` 1.0, NEUTRAL, plus a `NOTE` particle coloured `note / 24`. Tuning: `(note + tuning) mod 25` per note (builder: literal "like a note block"; a melody over the top gets a note two octaves down).
- **Beat clock:** the dimension's day clock (`Level.getDefaultClockTime()`), or game time on ticks where it stood still (`advance_time` false, no clock). `GOLEM_BEAT_TICKS` 20 (owner: the first 1000-tick hour beat left golems silent most of the time). A song starts only when the clock is a multiple of its period = length rounded up to whole beats, so every golem with the same song is on the same bar and a newcomer joins at the next start of the song.
- **Wind chime:** vanilla `VibrationSystem` (like the allay and sculk sensor), radius `GOLEM_CHIME_RADIUS` 8 (builder: sculk sensor range rather than the allay's 16). Only with no song and not recording, frequency >= `GOLEM_CHIME_FLOOR` 2 (footsteps are 1). Vanilla's rules still apply (sneaking, wool, spectators) and the vibration particle shows. Note = `round((frequency - 1) * 24 / 14)` + tuning; holds the singing pose 10 ticks.
- **No feedback loops:** chimes, cues and particles are plain `level.playSound` / particles with no game event, so nothing hears them as a vibration; it only records note blocks.
- **Jukebox claim:** POI `bubbas_world_tweaks:golem_jukebox` on all jukebox states, 1 ticket, via vanilla `PoiTypes.register` (Fabric's `PoiHelper` is deprecated for removal). Every `GOLEM_JUKEBOX_CHECK_TICKS` 100 (staggered) it checks its claim exists within 32 blocks, or claims the nearest free one within `GOLEM_JUKEBOX_RADIUS` 16 (`PoiManager.findClosest` + `take`). Released on death or discard; kept while unloaded. Singing needs the jukebox (builder's choice: a golem off its jukebox is silent and wanders).
- **Cues:** start recording `AMETHYST_BLOCK_RESONATE` pitch 1.2 + note particles; stop with a song: the sing sound at pitch 1.6 + happy-villager sparkles; stop with nothing heard `AMETHYST_CLUSTER_BREAK` pitch 0.6 + smoke.
- Loot table `entities/amethyst_golem.json` empty.
- **Animation sync:** synced flags `dancing`, `singing` (song in progress or within 10 ticks of a wind chime), `waiting` (has a song, on its jukebox, between songs), `recording`. Every chime sends `level.broadcastEntityEvent(golem, 100 + note)` (events 100-124; vanilla uses up to 72): one tiny packet per note per tracking player, nothing per tick. Chords count once and keep the highest pitch.
- **Poses** (`client/golem/AmethystGolemAnimations`): note envelope 1.5-tick attack, 5.5-tick quadratic decay (fast passages keep the mouth fluttering); jaw `0.55 rad x envelope` (+0.12 held while performing); the four crystals ring with a damped flick and the cluster swells up to 14 %; head tips back 0.2 + 0.3 x pitch; body and head sway to alternate sides about every 12 ticks of notes. Waiting: head bowed, hands folded in front. Dance (arms up, rocking) and listen (head cocked, hand to the head) take priority. Sing and wait blend over 5 ticks.
- **Cost (server):** idle vibration ticker, an index pointer into the sorted notes, a block read every 20 ticks while dancing, a POI lookup every 100 ticks. No world scans.
- **Model and art:** in `docs/art-todo.md`; generator `tools-local/make_amethyst_golem_textures.py` (`--preview DIR`, `--dark-eyes` for the earlier dark-eyed face). Lilac amethyst-cluster palette only, white eyes, crystal crown on its head (`crystals` > `crystal_center/left/right/back`, separate parts for the animation), a geode hole in its belly, `jaw` hinged at its back top edge (xRot positive opens). Body 16 px tall, crown to 23 px. Entity faces render at 100 % (top), 74 % (front/back), 50 % (sides), so whites are placed per face (cream up, cool white front/back, lilac-white sides); truly unshaded whites would need an emissive layer.
- **Not vanilla:** the jukebox POI (vanilla has none). Vanilla indexes POIs only on a section's first scan or a block change, so a jukebox placed before the mod was installed counts only after it's broken and replaced (fix if the owner wants: a one-time section rescan).
