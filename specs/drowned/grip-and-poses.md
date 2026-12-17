<!-- dte:C1,B17,B18,B19 -->
<!-- covers: tools/drowned-danger.py -->
# Reworked Mobs: drowned — grip, poses, and meters

Part of the [drowned spec](README.md).

## Postures

- Owner: upright or lying. Vanilla's synced swimming flag is the posture: the server sets it (lying unless lurking or dragging in water).
- Client (`DrownedRendererMixin`, `DrownedModelMixin`, `client/drowned/DrownedPoses`): vanilla's 10-degree swim tilt is replaced by lying flat like a swimming player (85 degrees in water, 90 on land).
- **The crawl on land:** a sidewinding, staggered drag, a fast pull then a slow drag in each cycle, 0.55 cycles per block.
  - The body yaws 22 degrees side to side, rolls 12 degrees onto each shoulder, and shifts its hips 0.12 blocks.
  - The arms reach ahead and pull alternately, the legs drag splayed, the head looks ahead.
  - Armor and the outer layer use the same model, so they follow.
- A crawling drowned makes no step sounds or step vibrations (vanilla skips both for swimming entities).

## Held by the ankles

Owner: the victim is held by the feet, not the shoulders.

- **Upright** (lurk spot, dragging in water): the victim's soles sit at the drowned's outstretched hands, 0.72 in front of it and 1.2 above its feet. That is vanilla's zombie arm pose, about 80 degrees forward from hanging, hands at about 1.25 above its feet. The victim floats above and in front of it and goes down feet first as it walks backwards into deep water.
- **Lying** (crawling on land): the victim's feet are at its hands on the ground, 1.2 in front of it (its arms reach past its head).
- Between the two postures the hold follows the drowned's swim amount (the posture easing in and out). Client and server both tick it, so it needs no syncing.
- Numbers in `DrownedTuning`: `HOLD_FORWARD` 0.72, `HOLD_UP` 1.2, `HOLD_LYING_FORWARD` 1.2, `HOLD_LYING_UP` 0 (code: `DrownedMixin.getPassengerAttachmentPoint`). No arm-pose code: vanilla's drowned arm pose already reaches the ankles, and the crawl's arms already reach ahead.
- Crosshair targeting still works for a held player: the drowned is below and behind them, and they look down at it (the drowned's box is clear of their eyes).
- In the 2-deep shallows a freshly grabbed player's head is above the water for a moment; they go under as it backs into deeper water. In 3-deep or deeper water they're under at once.
- Not done: the victim keeps a standing pose (no flailing arms, no lying-on-the-back pose when dragged over land).

## Why the victim rides the drowned

Player movement is client-authoritative. Riding makes the position exact on both sides with no rubber-banding: each side computes the passenger's place from the vehicle (`getPassengerAttachmentPoint` override, no syncing), the passenger can't swim, and vanilla's air rules keep running. The alternative, server-sent motion every tick, is a spring the client fights and lags at high ping. What riding needs:

- `PlayerGripMixin`: sneaking doesn't dismount from a drowned (`Player.wantsToStopRiding`).
- `ProjectileUtilGripMixin`: vanilla's crosshair pick skips your own vehicle; a drowned is never "your ride", so a held player can hit it.
- `DrownedMixin`:
  - no controlling passenger (a held villager would otherwise take over its movement goals);
  - lets go where the victim is (not on top of its head);
  - throws off a passenger it doesn't hold (from a save).
- Client:
  - a held player or humanoid isn't drawn sitting (`HeldVictimPoseMixin`);
  - the "Press Shift to dismount" hint becomes `"A drowned has you! Hit it hard and fast to break free."` (`GrabbedHintMixin`, lang key `bubbas_reworked_mobs.drowned.grabbed`).
- Logging out while held saves you with the drowned (vanilla saves a player's vehicle); on return it lets go at once.

## The grip

Owner: drowned must be dangerous, and the grip meter visible.

- **Grip, 0-100 (`DrownedMind.grip`):**
  - Starts at **50** when a drowned grabs.
  - **Rises 0.25 a tick** while it drags (5 a second: half to full in 10s if nobody fights).
  - **At 0 you're free:** every holder lets go and recoils. Riptide frees at once.
- **Hits loosen it** by 6 + 3 per point of damage (before armor):
  - axes x1.5;
  - +12 per level of Impaling, +10 per level of Knockback;
  - a hit on any holder counts, and so does anyone's hit (B18).
- **The danger follows the grip** (B19: the grip is the visible state; no drag timer). At 50 or less its hits use the start values; at 100, the full values; in between, a straight line. Its hits are a chance each tick (no fixed rhythm, B19):

| | grip 50 or less | grip 100 |
|---|---|---|
| Hit chance per tick | 1/50 (about every 2.5s) | 1/10 (about every 0.5s) |
| Damage per hit | 2 | 4 |
| Air knocked out per hit | 45 (1.5 bubbles) | 90 (3 bubbles) |

- **Air loss:** Respiration divides it by 1 + the victim's oxygen bonus. Water Breathing, Conduit Power, and Breath of the Nautilus stop it (vanilla's "can't lose air" test). Otherwise drowning is vanilla's air rule: the victim's eyes are under water and they can't swim up.
- **What players see and hear as it tightens:**
  - more and harder hits;
  - a squeeze sound with each (the drowned's water ambient) that gets louder and lower;
  - bubbles stream off a victim under water every 2 ticks: 1, rising to 7 at full grip;
  - with the game rule on, the grip itself as a blue bar ([Meter look](#meter-look)).
- Numbers in `DrownedTuning`: `GRIP_START`, `GRIP_RISE_PER_TICK`, `GRIP_RISE_PER_HELPER`, `HIT_CHANCE_PER_TICK`/`_FULL`, `HIT_DAMAGE`/`_FULL`, `HIT_AIR_LOSS`/`_FULL`, `ESCALATION_BUBBLES`.

## Death times

If the victim panics (nobody hits back), from `tools/drowned-danger.py`, a Monte Carlo over vanilla's air, drowning, armor, and hurt-time rules with the numbers above. Medians, with the middle 80% in brackets:

| Victim | 1 drowned | 2 drowned | 3 drowned |
|---|---|---|---|
| Unarmored | 8.5s (7.2-9.8) | 6.0s (5.2-6.9) | 4.9s (4.2-5.5) |
| Full iron | 12.7s (11.6-14.1) | | |
| Full diamond | 17.6s (15.9-19.6) | | |
| Unarmored, Respiration III | 8.9s (7.5-11.0) | | |
| Diamond, Respiration III | 24.3s (21.4-27.5) | | |

The model assumes the victim is under water from the start; in 2-deep shallows their head is above water for the first second or two.

**Getting out** (fresh grab):

- One drowned: two iron axe hits (49.5 each) about a second apart; three or four iron sword hits (24 each, 1.6 a second) in about 2s; fists (9 a hit, at most 2 a second through vanilla's hurt time) in about 4s. All well inside the 8.5s.
- Two holding: an axe takes about 4 hits (3.5s), a sword about 3s; fists can't win alone.
- Three holding: an axe takes about 5s, against about 5s to death. You need a friend.

## Others join in

Owner's call.

- **Joining:** a dragging drowned looks once a second (one box query, 16 blocks) for drowned already there and free: not vanilla, not riding, and idle, traveling, or lurking. The nearest swim over (state JOIN: lying, 0.15 blocks a tick) and grab the other leg (state HELP).
  - At most 2 extras, so 3 holders in all.
  - No drowned are spawned for this.
  - Works on any victim the same way (passive mobs too, B18).
- **How it fits the riding hold (one vehicle):**
  - The first drowned stays the vehicle and is the only one that moves the victim.
  - Each extra holds a grip point at the victim's feet from the side (90 degrees around from the first one's grip, one on each side), level with the first. A spring keeps it there, facing the victim, upright in water, following as the first one drags.
  - Pulled more than 3 blocks off its point, it swims back.
- **Each extra holder:**
  - makes the grip rise 50% faster (+0.125 a tick per extra);
  - divides hit points by 1 + 0.6 per extra (two holders: /1.6, three: /2.2);
  - makes the drag 35% faster;
  - rolls its own hits on the same grip value, so more hits land.
- **Letting go:** there's one shared meter, held by the first drowned. When it reaches 0 (or Riptide fires, or the first one dies) everyone lets go and the extras recoil too. An extra lets go on its own if the first one stops dragging, the victim is gone, or it gives up swimming over (24 blocks away). Killing an extra removes it.
- Numbers in `DrownedTuning`: `DRAG_SPEED_PER_HELPER`, `GRIP_EXTRA_HOLDER_DIVISOR`, `JOIN_*`.

## Meter look

Owner: like the XP bar.

- Vanilla's boss-bar sprites, blue for the drowned grip and red for the creeper startle, with the 20-notch overlay: the XP bar's notched shape in vanilla colors, no new textures.
- Shown only with the game rule `bubbas_reworked_mobs:show_meters` on (default off). `meter/Meters.sync` keeps a mob's shown value (kind and 1-100) in the entity attachment `bubbas_reworked_mobs:meter`, written only while the rule is on and only when its whole-number value changes, and removed when it empties (or the rule goes off). Fabric's attachment sync sends it to every player tracking the mob, including one who starts tracking later (walks up, logs in) while the meter holds steady; the client bars read the attachment.
- HUD bar under the crosshair (drawn like the boss bar).
- Above-head bars: small camera-facing quads (1 x 0.1 block, full-bright, within 32 blocks). A holding drowned's bar sits over its victim's head.
