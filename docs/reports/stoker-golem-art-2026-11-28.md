# World Tweaks: Stoker Golem art, three variants (2026-11-28)

Art agent's report for `specs/world-tweaks.md` (Stoker Golem) and `docs/art-todo.md`. Governs: C8 (World Tweaks), B16 (16x + 32x).

Owner asked for "a couple varying ideas for art": three clearly different designs, all from the owner's material family (polished blackstone, blackstone bricks, chiseled polished blackstone's carved frame, gilded blackstone's gold). The owner picks one; the other two are then dropped.

## The three variants (player-facing)

- **A, stocky stoker** (`StokerGolemModel`, `stoker_golem_a*.png`): a squat, broad-shouldered worker about 1.1 blocks tall. Big round ember eyes, a small smile, a barred furnace door in its belly with fire glowing through three slots, heavy brick forearms ending in flat shovel hands with gold rivets, and a little stovepipe on its back.
- **B, walking furnace** (`StokerGolemModelB`, `stoker_golem_b*.png`): a furnace block on stubby legs (about 1.4 blocks tall with its chimney). Its body is the furnace: a barred door with the fire behind it, the chiseled polished blackstone carving above the door and big on its back, brick sides with a gold fleck. Its head is a brick chimney stack with two glowing slit eyes peeping from a dark vent and a wide crown cap on top (the flue glows). Short arms with block hands.
- **C, beehive kiln** (`StokerGolemModelC`, `stoker_golem_c*.png`): a low, wide stepped dome of blackstone bricks (under a block tall) with a flue on top, a brow block with slit eyes over an arched oven door with horizontal bars, stubby arms with gold knuckles, gold flecks in the bricks and the chiseled frame on its back.

All three: the furnace door glows (fire, coals and flame tips through the bars, a hot rim on B's and C's bars), the eyes and the chimney mouth glow, only while lit. Unlit, the eyes still show amber and the firebox shows dull embers.

Spawn egg (one for now, A-style): a dark blackstone egg with ember eyes, a glowing barred furnace mouth, gold rivets, a stovepipe. Redo to match the picked variant.

## Models (spec facts)

All three keep the contract part names: root > `body` > (`head`, `left_arm`, `right_arm`, `belly`), root > `left_leg`, `right_leg`, plus `chimney` (public field `chimney` on every model). Mesh translated 24 down like the Amethyst Golem, so part offsets are measured up from the feet (negative y is up). Texture 64x64 (128x128 at 32x).

A (18 px tall, arms span 17 px):
- `body` pivot (0, -4, 0) at the hips: trunk 8x7x6 plus shoulder mantle 10x2x7.
- `head` (child of body) pivot (0, -8, -1.25): 7x6x5, sunk a pixel into the mantle.
- `belly` pivot (0, -1, -3), the door's bottom hinge on the trunk front: 7x4x1. `belly.xRot` positive swings it open forward and down (1.4 rad = lying open, checked in shots).
- `chimney` (child of body) pivot (2.5, -9, 2.5): 2x3x2 stovepipe on the back of the mantle. Smoke comes out of its top (about y -12 body-local).
- `right_arm` / `left_arm` pivot (-5 / 5, -8, 0) under the mantle ends: upper arm 3x4x3, forearm 4x5x4, shovel hand 4x2x6 (front-heavy) reaching 2 px off the ground.
- `right_leg` / `left_leg` pivot (-2.25 / 2.25, -4, 0): 4x4x5.

B (22 px tall with the crown):
- `body` pivot (0, -3, 0): 12x10x10 furnace block.
- `head` pivot (0, -10, 0.5): 6x7x6 chimney stack; `chimney` is a **child of `head`** here, pivot (0, -7, 0): 8x2x8 crown cap; smoke from its top centre.
- `belly` pivot (0, -1, -5): 8x5x1 door, bottom hinge, xRot positive opens.
- arms pivot (-6 / 6, -9, 0): upper 2x6x2, hand 3x3x3.
- legs pivot (-3 / 3, -3, 0): 4x3x4.

C (17 px tall with the flue, 19 wide with its arms):
- `body` pivot (0, -3, 0): base 12x6x10, dome courses 10x2x8, 8x2x6, 4x1x4.
- `head` pivot (0, -6, -3): 6x4x3 brow block on the base top, overhanging the front by a pixel.
- `belly` pivot (0, -1, -5): 6x4x1 door, bottom hinge, xRot positive opens.
- `chimney` pivot (0, -11, 0): 3x3x3 flue on the dome top; smoke from its top.
- arms pivot (-6 / 6, -5, 0): upper 3x3x3, fist 4x3x4.
- legs pivot (-3.5 / 3.5, -3, 0): 4x3x4.

## Renderer instructions (for the builder)

- Base layer: the model default `entityCutout`. The door bars are real holes (alpha 0) so the firebox painted on the body behind shows through; keep a cutout render type (not `entitySolid`).
- Glow layer: `new LivingEntityEmissiveLayer<>(this, s -> GLOW_TEXTURE, (s, age) -> s.lit ? 1.0F : 0.0F, new <Model>(ctx.bakeLayer(LAYER)), RenderTypes::eyes, false)`, as vanilla's copper golem does for its eyes. `eyes` draws the overlay unshaded and full bright, which is what makes the fire read in daylight and at night; partial alpha in the overlay (door heat, flame tips, flue rim) is intended.
- A second model instance for the glow layer must use the same layer so it follows animations (`setupAnim` runs on it with the same state).
- Texture names in this worktree are `stoker_golem_{a,b,c}.png` / `_glow.png`. Once the owner picks, rename the picked set to `stoker_golem.png` / `stoker_golem_glow.png` (and its 32x twins), move its `createBodyLayer()` into `StokerGolemModel` (for B, `chimney` lives under `head`; the model constructor handles both), and delete the other two variants, `StokerGolemModelB/C`, the stub entity types `stoker_golem_b` / `stoker_golem_c` and their lang lines. The generator's `VARIANTS` table then keeps one entry (change the save paths).
- Smoke particles (builder's choice): from the chimney top while lit.

## Textures

- Generator: `mods/bubbas_world_tweaks/tools-local/make_stoker_golem_textures.py` writes all three variants (entity + glow, 16x + 32x) and the egg; `--preview DIR` writes enlarged UV previews.
- Palette: vanilla polished blackstone's six shades with two lighter edge shades added (98,94,108 and up to 150,145,162) for lit edges, so the black body reads in normal light; vanilla blackstone's brown-black grain pixel; gilded blackstone's four golds; furnace/campfire fire colours for fire and eyes. No vanilla or CF32J pixels are copied, so no `CREDITS.md` entry.
- Every box has a lit top edge (top faces are brightest in game), a darker bottom edge and one-shade mottling; bricks with staggered joints on sides/forearms/legs; the chiseled block's raised rim, dark groove and inner plate on A's back and head top, B's front and back, C's back.
- 32x: A drawn at 32x (thin one-pixel bevels and seams, two-pixel grain clumps, hand-drawn face, door and furnace front). B and C use the same procedural faces at 32x but some grids (faces, doors) are doubled 16x grids: good enough to compare, needs a proper 32x pass for the picked one.
- `python3 tools/texcheck.py bubbas_world_tweaks`: OK.

## Choices the owner might want to tweak

- Ember eyes rather than white eyes (a furnace golem glowing from inside); A's are big and round (most charming), B's and C's are slits.
- Gold kept to small flecks and rivets; a first try with 3x3 gold veins read as rust blotches.
- A's door has three vertical slots: an earlier two-slot door read as a second face on the belly.
- No blush on A's face (dark red pixels read as dirt).

## Client test shots (part "stoker")

`StokerGolemClientGameTest` (stub): per variant `stoker-<v>-34`, `-front`, `-side`, `-back`, `-face`, `-top`, `-34-unlit`, `-belly-open`, `-34-32x`; then `stoker-lineup` (+`-32x`, `-front`, `-far`), `stoker-lineup-night` (glow on) and `-night-unlit`, with a lit furnace (right) and a chiseled polished blackstone block (left); the egg at 16x and 32x. In the lineup shots A is on the left, B in the middle, C on the right.

## Final: variant B, integrated (2026-11-28)

The owner picked **B, the walking furnace** ("the tall one with the hat"). A and C are gone (no `StokerGolemModelB/C`, no `stoker_golem_{a,b,c}` textures, no stub entity types). Everything below supersedes the variant notes above where they differ.

- **Model:** B's geometry is now `StokerGolemModel.createBodyLayer()` (develop's constructor and `setupAnim` kept). New public field `chimney` (the crown cap, child of `head`). Proportions as listed for B above: 22 px tall with the crown, 12 px wide body (16 with arms), 10 deep.
- **Hitbox (spec fact):** `sized(0.8, 1.4)`, eyes at 1.05 (was 0.6 x 1.1, eyes 0.9 for the placeholder). The body is 0.75 wide, the crown top is 1.375 up, the slit eyes about 1.03 up.
- **Smoke** comes out of the crown's flue: 1.4 above the feet, centred (half a pixel back).
- **Animations (`StokerGolemAnimations`, tuned for B's short arms and stubby legs):**
  - Carry: arms out at -1.2 rad, turned in 0.42; the carried stack stands upright between the two block hands, facing forward, at 0.85 scale (`translateToHand` now places it at the midpoint of both hands in body space and cancels the item layer's own offsets, instead of following one arm).
  - Stoke: the furnace door swings open (`belly.xRot` 1.4, lying flat) while it shovels, so the fire shows; body lean cut to 0.06-0.14 rad and head 0.1 (B's tall body read as toppling at the old 0.38).
  - Rummage: body lean 0.12, head 0.15 (was 0.3 / 0.35).
  - Head look pitch halved (a chimney tipping far looks broken); leg swing 0.9 (was 1.1).
- **Textures:** generator cut down to B; writes `stoker_golem.png`, `stoker_golem_glow.png` and the egg (16x + 32x). 32x pass: door (round 2-px bars with a lit left edge, gold latch on the top rail), stack face (slit eyes with a lit lintel and sill), hands (2-px gold rivets) drawn at 32x instead of doubled; crown top redrawn as a lit rim and stepped inner wall into the flue at both sizes; firebox embers and coal bed in 2-px clumps at 32x. 16x: door top rail one shade darker (it read as a white bar).
- **Spawn egg** redone to the 26.x rule (`specs/textures.md` "Spawn eggs"): a blackstone egg (12 px wide, 13 tall with the neck) with the chimney and crown cap as its signature feature on top, the mob's own slit ember eyes in a dark vent, and a glowing firebox window below. Compared at 12x beside the copper golem, iron golem, snow golem, allay, warden, creeper, blaze and sniffer eggs.
- **Client test shots (part `stoker`, appended to the builder's):** `stoker-profile`, `-above`, `-face`, `-far` (16x and 32x, next to the builder's front/side/close/back), `stoker-night-lit`, `stoker-door-open-night`, `stoker-door-open` (16x and 32x), `stoker-carry-profile`, `stoker-carry-front`.
- `python3 tools/texcheck.py bubbas_world_tweaks`: OK.
