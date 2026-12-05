<!-- dte:C8,B15,B17 -->
# World Tweaks: Rope & Swinging Vines (built)

Part of the [Bubba's World Tweaks spec](README.md).

Loom-woven grabbable and swingable **Rope** and **Swinging Vines**, plus natural canopy vines in dense foliage biomes.

## Design

- **Loom weaving (no new slot):** any Wool in the Loom's banner slot weaves **2 Rope**; a vanilla Vine weaves **1 Swinging Vine** (`LoomMenuBannerSlotMixin`, `LoomMenuRopeMixin`; `LoomScreenRopeMixin` stops the screen treating the result as a banner). One Rope is 8 blocks of climbing, so 1 wool makes 16 blocks (vanilla: 7 sticks make 3 ladders; 6 bamboo and 1 string make 6 scaffolding).
- **Anchoring and climbing:**
  - Use **Rope** on a Tripwire Hook (or **Swinging Vine** on a Tripwire Hook or any `#minecraft:leaves` block) to hang an 8-block line. The line is not a ladder (not `#minecraft:climbable`): you pass through it, and climb it only by grabbing it.
  - Use more on the anchor to add 8 blocks (up to 64). A rope stopped short by a block under it takes no more: the item stays in the hand. Empty hand on the anchor gathers it back, one item per 8 blocks.
  - A hook carrying a rope end is pulled down: `POWERED` for as long as the rope is on it, so it gives a steady redstone signal and its ring sits in the middle of the block, letting the rope hang dead straight from it. It is never `ATTACHED` (that would draw vanilla's string stub).
  - **Extending:** another Rope on the anchor adds `ROPE_SEGMENT_LENGTH` 8 whenever one block is free under the rope's end. A rope stopped short by a block takes no more Rope; it drops into freed space by itself (checked every `ROPE_DROP_CHECK_TICKS` 10 ticks).
  - **Vine colour:** vine textures are greyscale and take the biome's foliage colour, the same tint source as vanilla vines, both as blocks and while swinging or spanning. Span curtains are rectangles square to the vine, so their pixels turn but never skew.
  - **Breaking a hanging block cuts the rope there.** The anchor keeps the shorter length from then on, grabbed or not, and the trim drops nothing. The anchor also remembers how much rope went into it: gathering it, or breaking its top block or its anchor, gives back every item used, trimmed or not.
  - **Through water:** a rope hangs through water as it does through air (the hanging block is waterloggable, so flowing water does not wash it away), and leaves the water as it was when gathered or trimmed.
  - Pick block on a hanging block or a span gives the Rope or Swinging Vine.
- **Holding an end:** right-click the bottom end, or a span's end anchor, to hold it. Holding it you can walk, jump, climb a ladder and fly in creative: the rope only takes your weight once you are off the ground past its length plus `ROPE_HOLD_SLACK` 1 block. Walk `ROPE_LET_GO_DISTANCE` 8 blocks past that on the ground and it slips from your hand. Use another anchor while holding to tie a sagging span between the two.
- **Walking at the limit:** on the ground the rope only holds you back sideways; it never lifts you. The rope counts as carrying you only when it has gone taut while you were in the air within the last `ROPE_TAUT_MEMORY_TICKS` 6 ticks, and only then does a jump press let go (and a fragile vine count toward snapping).
- **Grip:** the rope holds you where your hands were when you last left the ground or grabbed it in the air (at least `ROPE_MIN_GRIP` 2 blocks below the anchor, at most its length plus slack), so a running jump onto a rope swings at once with its sideways speed instead of dropping to the rope's full length first. On the ground the rope pays out to its full length (`RopeGameTest.aRopeGrabbedInTheAirHoldsWhereItWasGrabbed`).
- **Swinging:** hanging, you swing on a rigid pendulum with no bounce (`RopeSwingPhysics`, `PlayerRopeMixin`).
- **Grabbing:** right-click a hanging line anywhere along it, or a span's end anchor. Grabbed in the air at the rope's very end you keep all your speed; grabbed higher you lose a share that grows in proportion, toward `ROPE_GRAB_DAMPING` 0.3 (30 %) at the anchor (0.3 x (1 - grip length / full length); half-way up an 8-block rope costs 15 %).
- **Through walls:** a rope passes through blocks as a lead does, but it never hauls its holder through one. Every pull on the player goes through vanilla's `Entity.collideBoundingBox`; stopped short, the grip stays where the block stopped it, so climbing into a ceiling or round a corner just stops (`RopeGameTest.aRopeNeverHaulsItsHolderThroughABlock`).
- **The rest of the rope:** climbing does not shorten the rope; what is below your hands hangs from them and swings as its own small pendulum (`RopeAnchorEntity.swingTail`, client only, looks only: gravity `ROPE_TAIL_GRAVITY` 0.08 a tick as a player's, keeping `ROPE_TAIL_DRAG` 0.95 of its speed a tick). It leaves the hands pointing down and curves toward where its end has swung. It carries on swinging while a let-go rope sways back.
- **Hitting a wall:** swinging into a wall hurts by vanilla's gliding rule and damage type (`flyIntoWall`): sideways speed lost in the tick, in blocks a tick, times 10, minus 3. Losing 0.3 (6 blocks a second) is free; a 0.7 swing (14 a second) stopped dead costs 4 (2 hearts).
- **Controls while hanging (scaffolding's):** hold jump to climb (`ROPE_CLIMB_UP` 0.12 blocks a tick; a ladder is 0.2), hold sneak to slide down fast (`ROPE_CLIMB_DOWN` 0.5 blocks a tick, 10 a second; a ladder is 0.15, 3 a second; you take no fall damage), stopping at `ROPE_MIN_GRIP` and at the rope's end. Sneak and jump together leap off: you keep your speed, and your upward speed is raised to a full jump's (0.42, vanilla's) if it was less, never stacked on top of a jump. The leaping player's own client applies this to its true speed and stops obeying the rope at once (`releaseLocally`, for `ROPE_LOCAL_RELEASE_TICKS` 20 while the server catches up); the server only ends the swing and never overwrites the player's speed. Holding a rope you cannot start gliding (`Player.tryToStartFallFlying` is refused), so jump climbs even in an Elytra; leap off, then press jump to glide with the speed you left with. Sneaking on the ground lets go.
- **Pumping, like a swing set:** a held direction counts only while you already move that way (faster than `ROPE_PUMP_MIN_SPEED` 0.03), or from rest within `ROPE_PUMP_START_LEAN` 0.2 (about 12 degrees) of straight down. It then adds `ROPE_SWING_PUMP` 0.01 blocks a tick on top of vanilla's 0.02 air steering (0.03 together; gravity is 0.08). Any other push is cancelled (`ROPE_AIR_STEER_CANCEL`), so you cannot hold yourself out at an angle. Hanging on a taut rope you keep `ROPE_SWING_DRAG` 0.985 of your sideways speed each tick where vanilla air keeps 0.91, so each well-timed push adds to the last: one push from rest swings to roughly 20 to 40 degrees, and pushing forward on the way out and back on the way back builds toward horizontal over several swings. Past horizontal the rope is slack and nothing is added.
  - Not vanilla, and why: the `air_drag_modifier` attribute would also speed up walking while holding a rope and lags a few ticks through sync, so the drag is corrected in `RopeSwingPhysics` on both sides.
- **Let go, it sways back:** a rope released more than 0.75 blocks off vertical sways from where it was dropped, 20 ticks a sway, dying out over 50 ticks, then hangs as blocks again. While it sways it cannot be climbed, but its loose end can be grabbed again with a right-click: the anchor entity rides the end with a 0.9 by 1.2 grab box for those 2.5 seconds, then goes back to its anchor block.
  - **No jumps between held, swaying and hanging:** the swaying rope keeps the held rope's picture: the stretch from the anchor to where the hands were sways back, and the rest still hangs straight down from that point (`hangLength()` minus the held length), so nothing changes length when it is let go or when it turns back into blocks. A rope let go past where a block stops it draws in to that length as it sways. A hanging, held or swaying cord keeps its faces square to the world as the hanging block's are (`crossAxis`), and its texture starts at the top of the first hanging block (`textureStart`), so cord, leaves and pattern line up with the blocks they turn into.
- **Natural canopy Swinging Vines:** `SwingingVineFeature` hangs sagging vines between leaf blocks with a clear line between them in Jungle, Swamp, Mangrove Swamp and Lush Caves, each with a 0, 25, 50 or 100% chance to snap after 18 ticks of hanging from it (a snapped vine drops nothing).

## Look

- Rope item: vanilla's Lead recoloured to hemp, its loop drawn a second time behind and above the first so it reads as a coil. Swinging Vine item: vanilla's Twisting Vines recoloured green. 32x from the Faithful 32x sprites (`tools/rope-textures.py`).
- Hanging blocks and spans use one texture pixel per world pixel: a 2-pixel cord, the vine a single strand of vanilla `vine.png` with a draped leaf curtain along spans. A held rope ends at the hand (`getRopeHoldPosition`), as a lead does. In first person the hand point turns with the head but does not tip with it: vanilla's lead point swings behind the camera when you look up, which is where a rope's anchor usually is. A held or swaying rope is drawn like the hanging blocks: the same straight 2-pixel cord and end knot, and for a vine the same stem with two crossed leaf planes (`rope-swaying-beside-hanging`, `vine-swaying-beside-hanging` in the `rope` client part). Only spans sag and carry the draped curtain.

## As built

- Package `rope`: `Ropes`, `RopeItem`, `HangingRopeBlock` (two registered blocks, `hanging_rope` and `hanging_vine`: the hanging line is real blocks so it can be clicked, lit and broken), `RopeAnchorEntity` (holds the length, the modes hanging, swinging, settling and spanned), `RopeSwingPhysics`, `SwingingVineFeature`.
- Client: `client/rope/{RopeAnchorRenderer,RopeAnchorRenderState}`.
- Tests: `RopeGameTest` (5), `RopeClientGameTest` (`-PclientTests=rope`, includes weaving at the loom).

## Not vanilla, and why

- The pendulum is hand-written: vanilla's `Leashable` is elastic and pulls an entity toward its holder, which bounces.
- A jump off the rope is sent from the server with the player's last known movement (`ServerPlayer.getKnownMovement`), because the server holds no velocity for a player.

## Open

- A dedicated server with `allow-flight=false` may kick a player hanging still on a rope for floating (vanilla's 80-tick check); not yet handled.
