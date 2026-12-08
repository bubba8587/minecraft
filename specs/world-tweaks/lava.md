<!-- dte:C8,B15,B17 -->
# World Tweaks: lava bubbles and lava geysers (owner's design)

Part of the [Bubba's World Tweaks spec](README.md).

- **Lava bubbles:** a **magma block under lava** makes bubbles on the lava surface nearby: the lava version of magma making bubble columns in water (B17: reuse that idea).
  - Each bubble is a **little half-dome on the surface** that swells, then pops with a **goopy "plop"**. Crisp pixel art in a vanilla palette, lit like lava.
  - Owner: bubbles are **slow and sparse**.
  - No new blocks (B15): the magma block and the lava are vanilla.
- **Lava geysers:** now and then a bubbling spot releases **a stream of black smoke**, reusing the look of 26.3's **sulfur geyser** (`PotentSulfurBlockEntity` eruption and its geyser particles) in soot.
- **Lift:** **sulfur geysers and lava geysers both push players up and give a little speed boost.**
  - Vanilla sulfur geysers already launch entities upward (`GEYSER_BASE_LAUNCH_SPEED` 0.3, `GEYSER_LAUNCH_FORCE` 0.2). This mod adds the speed boost to both, and the same launch to lava geysers.
  - It's made for the Glider (Bubba's Extra Recipes): circle a geyser to climb, so the Glider works for Nether travel. It must work without the Glider installed too.
- **Worldgen: none needed** (owner). Vanilla's `ore_magma` already places magma blobs at y 27-36 in the Nether (4 per chunk), around the lava sea surface at y 31, so bubbles and geysers appear naturally along lava sea shores and shallows.
- **Prior art:** Lava Particles | More (client-only boiling bubbles, LGPL, no 26.3 build, no geysers or lift). Nothing does lift.

## As built

**(builder)** marks the builder's choices. Numbers are in `WorldTweaksTuning`.

### Lava bubbles

- Where a magma block sits under lava (up to 4 deep, `MAGMA_DEPTH`), the surface above it bubbles.
- **Rate:** 6 % per lava display tick over magma (`BUBBLE_CHANCE` 0.06), only where there's air above the lava. Owner: 18 % was "much too fast and frequent", and 0.6 % read as no bubbles at all in play. The client shots spawn their own bubbles, so they don't show the rate; the owner judges that in play.
- **Life:** swells for 50 + 0-30 ticks (2.5-4 s; `BUBBLE_SWELL_TICKS`, `BUBBLE_LIFE_SPREAD`), then bursts over 6 ticks (`BUBBLE_POP_TICKS`) into a ring of droplets.
- **Sound (builder):** vanilla's lava pop at half pitch, volume 0.55 (`PLOP_PITCH`, `PLOP_VOLUME`).
- **Shape:** the particle faces the camera and is centred on the surface, so the lava hides its lower half from the side (a half-dome), and from above it reads as a round blister. **(builder):** a dome turned only around the vertical axis looked squashed from above.
- **Code:** display only. `mixin/LavaFluidBubbleMixin` at the tail of `LavaFluid.animateTick` (client display tick) spawns `lava_bubble` (`client/LavaBubbleParticle`, 7 frames). Nothing runs on the server.

### Lava geysers

The vent model, after vanilla's sulfur geysers (owner):

- **Every magma block under lava is a vent** (up to `MAGMA_DEPTH` + 1 = 5 lava blocks deep, air above). Each keeps its own steady rhythm, the way every vanilla potent sulfur block keeps its own timer (`PotentSulfurBlockEntity`, positional random from the world seed).
  - Owner: every magma block counts (no grid of candidate columns).
  - No spacing between vents (owner): neighbouring vents can erupt together; only one eruption per spot at a time.
- **Rhythm:** quiet for 80 s + 0-100 s (fixed per vent from the world seed and its position) + 5 s per extra lava block above it, then erupts for 3 s (`VENT_QUIET_BASE`, `VENT_QUIET_SPREAD`, `VENT_QUIET_PER_DEPTH`, `GEYSER_DURATION_TICKS` 60). Owner asked for these slower, shorter eruptions ("two bumps down").
- **Nothing is stored:** the phase comes from the seed, the position and the game time.
- **Checks:** every 40 ticks, each player's loaded chunks within 64 blocks (`GEYSER_SEARCH_RADIUS`), from the dimension's bottom up to 8 blocks above the player (so gliders high over a lava sea can see and dive toward eruptions), deduplicating chunk sections across nearby players and skipping sections that hold no magma (vanilla `LevelChunkSection.maybeHas`).
- **Effects:** a column of black smoke (`lava_geyser_plume`, `client/LavaGeyserPlumeParticle`: vanilla's sulfur geyser plume motion, our soot sprites, plus large smoke, spawned with `addAlwaysVisibleParticle` so plumes stay visible past 32 blocks from the air), lava sparks, and a low rumble.
- **Code:**
  - `lava/LavaGeyser`: an invisible, never-saved marker entity at the surface; the client draws its effects (`LavaGeyserEffects`).
  - `lava/LavaGeysers`: the entity type and the per-player check on `ServerTickEvents.END_LEVEL_TICK`.

### Lift and boost

- **Lift:** over an erupting lava geyser, players are pushed up the way vanilla's sulfur geyser pushes: a column 14 high and half-width 0.8, +0.2 a tick while rising slower than 0.9 (`GEYSER_HEIGHT`, `GEYSER_RADIUS`, `LIFT_PUSH`, `LIFT_MAX_RISE`). Each tick it lifts a player it also resets vanilla's floating count (`HeldAloft`), so a rider bobbing at the top of the column isn't kicked for flying on a server with `allow-flight=false` ([ropes](ropes-and-vines.md), the same reset).
- **Boost:** over an erupting lava **or sulfur** geyser (sulfur within 16 blocks below), horizontal speed grows 6 % a tick, up to 1.4 blocks a tick (`BOOST_FACTOR`, `BOOST_MAX`, `SULFUR_SEARCH_DEPTH`).
  - Circle a geyser to climb and gain speed.
  - Works on foot, falling, with an elytra or the Glider; nothing needs the Glider.
  - Not for spectators or creative fliers (like vanilla).
- **Code:** `lava/GeyserLift` runs from a `Player.tick` mixin (`PlayerGeyserMixin`) on both sides, because a player's own movement is decided on their client (vanilla's geyser launch works the same way). The sulfur boost reads the erupting `PotentSulfurBlock.STATE` under the player instead of hooking vanilla's lambda ticker.

### Tests

- **Core:** `lavaGeyserLiftsAndBoosts` (body in `LavaGameTest`): nothing without an eruption; lift and boost with one; no second geyser on the same spot.
- **Milestone** (`LavaGameTest`): `magmaUnderLavaIsABubblingSpot`; `sulfurGeyserBoosts` (boost, no extra lift).
- **Milestone** (`VentRhythmGameTest`): `everyVentKeepsItsOwnSteadyRhythm` (steady per-vent rhythms, slower under deeper lava); `aLoneMagmaBlockErupts` (a lone magma block under a pool erupts through the real check).
- **Client** (`BubbasWorldTweaksClientGameTest`): the shots under "Art" below. The bubble scene fills a whole pool with magma, so it's denser than a natural lava sea.

### Art

Owner feedback: bubbles must look like lava's own texture, with no outlines. Made by `tools-local/make_lava_bubble_textures.py` (both rows in `docs/art-todo.md`; texcheck OK). The mod icon isn't made yet (B14: person-made; on `docs/art-todo.md`).

- **Bubbles** (`lava_bubble`, 7 frames, 16x and 32x): a swelling of the lava surface.
  - Every pixel comes from vanilla lava's own colour ramp: `lava_still.png` for 16x and `lava_flow.png` for 32x, picked by how often each colour appears.
  - Brightest on top, with a small soft highlight at lava's brightest yellow, slightly darker toward the base.
  - The lava texture's own grain is mixed in. No outline, no dark crust.
  - Burst frames are droplets in lava's bright yellows.
  - A crisp pixel-art half-dome, lit full bright.
  - 32x: the same method, on the 32px lava ramp and grain (owner picked this over a less grainy, brighter-topped variant).
- **Smoke** (`lava_geyser_plume_01..08`): vanilla's plume sprites with their three shades (193/210/224) recoloured to soot (36/52/70), drawn untinted and lit by the world like vanilla's. 32x adds an in-between shade at edges. Next to a vanilla geyser it reads as the same kind of puffy, shaded plume, in soot. (Multiplying vanilla's sprites nearly to black flattened them into featureless shapes.)
- **Art client shots** (`runClientGameTest -PmilestoneTests`, each at 16x and 32x, all looked at):
  - `lava-bubble-close`, `lava-bubble-side` (half-domes at surface level), `lava-bubbles-patch` (medium distance);
  - `lava-geyser-vs-sulfur`: our geyser beside vanilla's geyser particle over a water pit. A `potent_sulfur[state=continuous]` block alone didn't erupt in the test, so the shot spawns vanilla's `GEYSER` particle there.
- The bubbles blend in so well that from a medium distance they're subtle. That's by design, per the owner's feedback; easy to brighten if the owner wants them more visible.
