# World Tweaks: Scuttler Golem art pass (2026-11-28)

Art agents' report for `specs/world-tweaks.md` (Scuttler Golem) and `docs/art-todo.md`. Governs: C8 (World Tweaks), B16 (16x + 32x).

The owner asked for "a couple varying ideas for art" mid-pass, so there are three designs (A, B, C) for the owner to pick from. All three use only vanilla sculk, sculk sensor, sculk catalyst and shrieker colours, carry a real barrel block on their back, and have an emissive glow overlay (eyes, tendril tips, a few pores) like vanilla spider and enderman eyes.

> The three-variant sections below are history (branch `worktree-agent-a67c23790aaea4063`, commit 9d7bd41, not merged). The owner asked for "something that merges A and C": see **Final design** at the end, which is what ships.

## The three designs (player-facing)

- **A, crab (recommended).** A low, wide sculk crab, about a block and a half tall with its barrel. The barrel sits in a tray on its back, edged with a pale catalyst-bone lip, and six bone ribs curl up its sides like fingers holding it. A low head peeks out in front under the barrel, with two glowing cyan sensor eyes, a dark shrieker-like mouth between two bone fangs, and two glowing sensor-tendril feelers. Three pairs of crab legs with bone knees and bone claw tips. Without a barrel the back is an empty bone-rimmed nest with glowing pores.
- **B, stilt tick.** A small round sculk body slung high on four pairs of long stilt legs; the knees rise up beside the barrel. A glowing sensor-teal sac hangs underneath, a small head with four eyes, long glowing feelers and a tendril tail. The eeriest of the three; without a barrel it reads very spider-like. About 1.8 blocks tall with the barrel, 2.5 blocks across the legs.
- **C, walking catalyst.** A chunky sculk block with catalyst-bone jaws curling up its sides, a face plate with big glowing eyes and a bone jaw, two bone claws hugging the barrel, little sensor tufts, and three pairs of stubby legs poking out sideways. The cutest; next to a real sculk catalyst with a barrel on it, it looks very close to those two blocks stacked (see `scuttler-compare`), which may or may not be wanted.

## Model (spec facts)

All three: model space y down, ground at 0 (`mesh.transformed(translated(0, 24, 0))`), texture 128x64 (32x twin 256x128). The `cargo` part is an empty anchor at the barrel's bottom centre; the barrel is a full 16x16x16 block and clears the head in all three.

### A crab (`ScuttlerGolemModelA`)
- `root` > `body` (pivot 0,-6,0): shell 18x3x18 (top = tray floor at y -8), belly 14x2x12, 1 px bone lip round the tray.
  - `cargo` (body-relative 0,-2,0; world y -8).
  - `left_rib_0/1`, `right_rib_0/1` (pivot body-relative +-8,-3,-4/+4, zRot +-0.22 flared outward), `back_rib_0/1` (pivot +-4,-3,8, xRot -0.22): bone, 2x4x2 + 1x3x2, 7 px tall.
  - `head` (pivot 0,0,-9 on the body front; box 10x5x5): `left_antenna`/`right_antenna` (crossed 4x6 tendril planes, pivot +-3,-3,-2.5, xRot 0.3, zRot +-0.35), `left_mandible`/`right_mandible` (1x2x3 bone fangs, pivot +-2,1,-5, xRot 0.3, yRot +-0.45).
- `root` > `left_leg_0..2`, `right_leg_0..2` (front to back; hip pivot +-7,-6, z -5/0/5; yRot splay +-0.55/0/-+0.55) > `thigh` (5x2x2, zRot -+0.6 up and out) > `shin` (2x9x2 at the knee, zRot +-0.2624, reaches the ground exactly).
- Fields: `body, head, cargo, leftAntenna, rightAntenna, leftMandible, rightMandible, leftRibs[2], rightRibs[2], backRibs[2], leftLegs/rightLegs[3], leftThighs/rightThighs[3], leftShins/rightShins[3]`.

### B stilt tick (`ScuttlerGolemModelB`)
- `root` > `body` (pivot 0,-11,0): 14x4x14 + 10x2x10 sac underneath. `cargo` (body 0,-2,0; world y -13). `tail_tendril` (4x6 plane, pivot 0,3,5, xRot 0.6). `head` (pivot 0,0.5,-6, xRot 0.25; box 8x4x5) > `left_antenna`/`right_antenna` (crossed 4x8 planes, zRot +-0.45).
- `root` > `left_leg_0..3`, `right_leg_0..3` (hip +-6,-11, z -5/-1.7/1.7/5; splay 0.8/0.27/-0.27/-0.8) > `thigh` (9x2x2, zRot -+1.0) > `shin` (2x20x2, zRot +-0.5669, touches the ground).

### C walking catalyst (`ScuttlerGolemModelC`)
- `root` > `body` (pivot 0,-4,0; 16x8x16). `cargo` (body 0,-8,0; world y -12). `left_claw`/`right_claw` (1x6x6 bone, pivot +-8,-5,0, half on the body side, half on the barrel side). `head` (face plate 10x6x1 on the front, pivot 0,-4,-8) > `jaw` (8x2x2, hinged at the plate bottom), `left_antenna`/`right_antenna` (single 4x4 tuft planes).
- `root` > `left_leg_0..2`, `right_leg_0..2` (3x5x3, hip +-7.5,-5, z -5/0/5, zRot -+0.3 out, splay 0.35/0/-0.35).

Legs are children of `root` in all three, so a body bob doesn't lift the feet.

## Renderer instructions (for the builder)

- Render type: the model default (`entityCutout`, no culling). The feelers/tufts/tail are zero-thickness planes with cut-out transparency; both sides are painted mirror-matched so they don't z-fight.
- Glow: an `EyesLayer` with `RenderTypes.eyes(textures/entity/scuttler_golem/scuttler_golem_glow.png)` (variant files `scuttler_golem_<v>_glow.png`).
- Barrel: like vanilla's `CarriedBlockLayer`: in extract, `BlockModelResolver.update(state.cargo, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), BlockDisplayContext.create())`; in a layer, `root.translateAndRotate`, `body.translateAndRotate`, `cargo.translateAndRotate`, then `poseStack.scale(-1, -1, 1)`, `translate(-0.5, 0, -0.5)`, `cargo.submit(poseStack, collector, light, NO_OVERLAY, outlineColor)`. Scale 1.0, no offset; checked in shots: the barrel sits flush on the tray (A), body (B) and block (C), no gaps or z-fighting.
- Shadow radius 0.7 used in the stub. Hitbox suggestion (builder's call): A about 1.2 x 1.5 with a barrel (0.6 empty), B about 1.4 x 1.8, C about 1.0 x 1.75.
- The stub renderer's variant switch (an int on the entity, three models) is for comparison only. At merge: keep the chosen `ScuttlerGolemModel<V>` as `ScuttlerGolemModel` and its textures as `scuttler_golem.png` / `scuttler_golem_glow.png` (`python3 tools-local/make_scuttler_golem_textures.py --chosen <v>` writes them), and drop the other two models and texture sets.

## Textures

- Generator: `mods/bubbas_world_tweaks/tools-local/make_scuttler_golem_textures.py` (`--preview DIR` writes enlarged UV previews). Palette: vanilla sculk ramp (13,18,23) to (7,72,87), sensor teal to cyan glow (6,38,45) to (41,223,235), catalyst/shrieker bone (64,87,108) to (209,214,182). No vanilla or CF32J pixels copied, no `CREDITS.md` entry.
- Sculk surfaces are procedural like the vanilla block (near-black base, deep teal cells, teal pores, some with a cyan core that also goes in the glow layer). Bone is pale with one-shade grain and a slate root.
- 32x: A is drawn at 32x (round 4x4 eyes with a rim and highlight, a rounded mouth, CF32J-style two-pixel grain and cell bevels); B and C faces and tendrils are doubled from the 16x grids (quick pass, per the owner's instruction that only the picked design needs full 32x quality). Sculk and bone surfaces are drawn at 32x for all three.
- Spawn egg (one, fits all three): a dark sculk egg-creature with a little barrel in a bone cradle on top, two cyan eyes and bone legs; 32x via `pixelart.render32(cf=True)`.
- `python3 tools/texcheck.py bubbas_world_tweaks`: OK.

## Client test shots (part "scuttler", `ScuttlerGolemClientGameTest`)

Per variant (`-a`, `-b`, `-c`): `34`, `front`, `side`, `back`, `face` at 16x and 32x, `top`, `low` at 16x, `34-<v>-empty` without a barrel. Then `lineup` and `lineup-front` (A, B, C left to right, each with a barrel), `compare` (variant A next to vanilla sculk with a sensor, a catalyst with a barrel and a shrieker) at 16x and 32x, `far` at 16x and 32x, `night`, and the spawn egg `egg` / `egg-32x`.

## Choices the owner might want to tweak

- Which design (A recommended: the clearest "scuttling crab carrying a barrel" silhouette from far away, its face reads well close up, and the bone ribs make the barrel look held rather than balanced).
- A's antennae read bright cyan from the front; they could be shorter or dimmer.
- B without a barrel looks like a spider; C with a barrel looks like a catalyst with a barrel on it.
- The barrel is full size (16 px) per the contract, so it dominates every design; a slightly smaller barrel (e.g. 0.875) would let the creature show more.

## Final design (merge of A and C, what ships)

### Player-facing
- The Scuttler Golem is a sculk crab about 1.6 blocks across its body and 2.5 across its legs, a bit over one block tall, carrying a full-size barrel on its back (about 1.9 blocks tall with the barrel, so it still fits a 2-high doorway).
- A chunky dark sculk carapace, wider than the barrel all round, edged with a pale catalyst-bone lip and a skirt of bone plates along its sides. Its face juts out in front of the barrel: a face plate with two big glowing cyan sensor eyes, a dark shrieker mouth, a bone jaw with a row of teeth and two small fangs, and two glowing sensor feelers.
- Two bone ribs on each side and two behind curl up onto the barrel like fingers holding it. Three pairs of crab legs with bone knees and bone claw tips.
- Without a barrel its back is an empty bone-rimmed tray with a dark socket and glowing pores, the ribs standing up round it.
- Moves: feelers sway, the ribs flex now and then, the jaw chews; walking is a six-legged tripod scuttle (three legs lift and swing forward while the other three push, the body bobs and rocks); digging in, the legs rake and it tips nose-first with its jaw open; climbing out, the legs reach up and haul; waiting at a full drop-off it taps a front leg twice now and then and tilts its head.
- Glow at night: eyes, feeler tips and pores (an emissive layer like spider and enderman eyes).
- Spawn egg (26.x egg style): a sculk egg with glowing sensor spots, a bone rib curling up each side and crab-leg claw tips at the bottom.

### Spec facts
- Model `client/golem/scuttler/ScuttlerGolemModel.java`, 128x64 texture (32x 256x128), y down, ground at 0 (`mesh.transformed(translated(0, 24, 0))`). Parts: `root` > `body` (pivot 0,-7,0; shell 20x6x19 at -10,-4,-9; belly 16x2x15; 1 px bone lip boxes round the top edge) > `cargo` (body 0,-4,1: bottom centre of the barrel), `head` (pivot 0,-1,-9; 12x7x5 face block) > `jaw` (10x2x3, pivot 0,2,-2) > `left_mandible`/`right_mandible` (1x2x1 fangs); `left_antenna`/`right_antenna` (crossed 4x5 tendril planes); `left_rib_0/1`, `right_rib_0/1` (pivot +-7.8,-4, z -2.5/4.5, 2x5x2, flared 0.1) > `tip` (1x4x2, curled in 0.5); `left_back_rib`/`right_back_rib` (pivot +-3.5,-4,8.4) > `tip` (2x4x1, curled forward 0.5). `root` > `left_leg_0..2`/`right_leg_0..2` (hip +-9,-7, z -5/1/7, splay 0.5/0/-0.5) > `thigh` (6x3x3, lifted 0.7) > `shin` (2x11x2, bent 0.45; foot on the ground). Legs are under root so the body bob doesn't lift the feet. Public fields: body, head, cargo, jaw, antennae, side ribs and rib tips (lists), back ribs, legs/thighs/shins (lists, front to back).
- Renderer: whole model drawn at `BODY_SCALE` 1.25 (`LivingEntityRenderer.scale`); the barrel (real `barrel[facing=up]` block model on `cargo`, as before) is drawn at `cargoScale / BODY_SCALE` so it stays exactly one block; it sits flush on the tray floor. `cargoScale` is 1.0; the client test sets it to 0.875 for one comparison shot only. Shadow radius 0.75 x 1.25. Sink depth raised from 1.4 to 1.9 blocks so the barrel's top goes fully under (it now stands about 1.86 blocks tall).
- Hitbox (`ScuttlerGolems`): **0.98 wide x 1.0 tall, eye height 0.75** (was 0.9 x 0.7). Kept under 1 block wide so it still paths through 1-wide gaps and doors and stands on the one-block station spots beside barrels (all 32 server game tests pass, milestone included); the body (1.6 blocks) and legs overhang the hitbox like a spider's legs. A hitbox matching the body (about 1.5 wide) would stop it going through 1-wide gaps and could wedge it against the pickup barrel; owner's call if wanted. 1.0 tall covers the body and face; the barrel stays above the hitbox, as before.
- Animations `ScuttlerGolemAnimations`: alternating tripod (L0, R1, L2 vs R0, L1, R2): hip yRot swing 0.42 x speed, foot lift (hip zRot) 0.38 and knee tuck (shin zRot) 0.35 on the forward half of each step; gait rate 1.4 x walk position; body bob 0.7 px, roll 0.05. Dig: legs churn at 1.7 rad/tick, body pitch +0.12 sinking / -0.1 surfacing, jaw open 0.35, feelers flatten, rib tips grip. Wait: front-left leg taps twice in the first 16 of every 50 ticks.
- Textures: generator rewritten for the single design (`tools-local/make_scuttler_golem_textures.py`, `--preview DIR` for enlarged UV sheets); writes `scuttler_golem.png`, `scuttler_golem_glow.png` and the egg at 16x and 32x. Same vanilla palette ramps as the variants; no vanilla or CF32J pixels copied, no `CREDITS.md` entry. Variant files were never merged to develop, so there is nothing to delete.
- `python3 tools/texcheck.py bubbas_world_tweaks`: OK.

### Takes tried for the merge
- Take 1 (rejected): unscaled, separate bone pincer arms with forward-pointing fingers pressed to the barrel's sides: from the side they read as bone hammers, and the creature looked small under the barrel.
- Take 2 (rejected): 1.25x, arms ending in V-shaped pincers: read as bone rabbit ears or a skull, especially with no barrel.
- Take 3 (kept): 1.25x, chunkier 6-tall shell with a bone skirt, A-style ribs (two a side + two behind) with curled tips gripping the barrel, C's big-eyed face plate jutting forward.

### Client shots (part "scuttler")
Builder's shots kept (`scuttler-front/side/close/back` [+`-32x`] now show the empty golem, `scuttler-egg` [+`-32x`], `scuttler-carrying*`, `scuttler-sinking*`, `scuttler-surfacing*`, `scuttler-delivered`). Added `scuttler-art-{front,side,back,34,face,top,far}` at 16x and 32x (carrying), `scuttler-art-low`, `scuttler-art-night`, `scuttler-art-walk-a/b` (moved every tick so the gait runs), `scuttler-art-34-barrel875` and `scuttler-art-front-barrel875` (barrel at 0.875, comparison only), `scuttler-art-empty-34` [+`-32x`].

### Choices the owner might want to tweak
- Size: 1.25x with a full-size barrel. Smaller barrel (0.875 comparison shots) is not committed.
- Hitbox width (see above).
- The face plate has teeth in the mouth and on the jaw; the mouth could be plain dark.
- The surfacing pose lifts the legs out of the ground ahead of the body (reads as clawing out; could be toned down).

## Revision (owner feedback on the final design, what ships now)

Owner: "I preferred old scuttler A's head and bone ribs and old scuttler C's tiny lil legs", then: "'ant' is the best theme for the scuttler, lifting bodyweight". The **Final design** section above is replaced by this one.

### What the merged design had lost, and what came back
- **A's head**: the merge swapped it for a big 12x7 face plate standing up in front of the barrel (huge eyes, teeth, a jaw). Back to A's 10x5x5 head set low under the barrel's front edge, A's face exactly (two small cyan sensor eyes, dark shrieker mouth with a bone rim, A's round 32x eyes and mouth) and A's two bone fangs angled in like ant mandibles.
- **A's ribs**: the merge made them thick two-part ribs curling inward. Back to A's thin straight bone fingers (2x4 root, 1x3 or 2x3 tip, 7 px tall) flared out 0.22 rad, two a side at z -4/+4 on the lip and two behind at x -4/+4, A's spacing.
- **C's legs**: the merge had long two-segment crab legs (2.5 blocks across). Back to C's single 3x5x3 stubby legs with bone toes, three pairs, poking out sideways from under the shell (tilted out a bit more than C, 0.55 rad, so they show past A's wider shell).
- **Body**: A's low 18x3x18 carapace with the bone lip round the barrel tray (merge's chunky 20x6x19 shell and bone skirt dropped).

### How the ant idea shaped it
- Small creature, big load: scale back to **1.0** (was 1.25), so the full-size barrel is as wide as the whole body and towers over it; the creature is about 0.5 blocks tall without the barrel and 1.5 with it.
- Feelers are elbowed ant antennae (a dark stalk, then a glowing club bent forward 1.0 rad) instead of straight tendrils.
- A small segmented sculk gaster (8x4x6, dark seams and teal ridges, a glowing pore at its tip) pokes out behind under the barrel's back edge, so from the side it reads head, thorax, gaster.
- The ribs are the "arms" holding the load; the legs take quick little shuffling steps.

### Spec facts
- `ScuttlerGolemModel`: `SCALE` 1.0 (renderer `BODY_SCALE` reads it; the barrel is drawn at 1 / SCALE, so one block). `root` > `body` (pivot 0,-6,0; shell 18x3x18, belly 14x2x12, 1 px bone lip) > `cargo` (0,-2,0), `gaster` (pivot 0,0.5,8.5, xRot -0.3), `left_rib_0/1` / `right_rib_0/1` (pivot +-8,-3,-4/+4, zRot +-0.22), `back_rib_0/1` (pivot +-4,-3,8, xRot -0.22), `head` (pivot 0,0,-9; 10x5x5) > `left_antenna`/`right_antenna` (crossed 4x4 planes, pivot +-3,-3,-2.5, xRot -0.2, zRot +-0.4) > `tip` (crossed 4x4, elbow xRot 1.0), `left_mandible`/`right_mandible` (1x2x3, A's pose). `root` > `left_leg_0..2`/`right_leg_0..2` (3x5x3, hip +-8.5,-4.8, z -5/0/5, splay +-0.45, tilt out 0.55). Public fields: body, head, cargo, gaster, antennae and antenna tips, mandibles, leftRibs/rightRibs/backRibs, leftLegs/rightLegs. Texture 128x64 (32x 256x128), UV layout from variant A plus the leg, antenna tips and gaster.
- Renderer: shadow radius 0.6, sink depth 1.6 blocks (barrel top at about 1.5 blocks). The 0.875-barrel test hook and its comparison shots are gone.
- Hitbox unchanged (0.98 x 1.0, `ScuttlerGolems`): under 1 wide so it still passes 1-wide gaps; the body (1.125 blocks) and legs (about 1.6 across) overhang slightly.
- `ScuttlerGolemAnimations`: scuttle is alternating tripods (L0, R1, L2 vs R0, L1, R2) at gait rate 2.6 x walk position: each stubby leg swings fore/aft (xRot 0.55) and kicks out on its forward half (zRot 0.35); body wobbles (zRot 0.07, yRot 0.04, bob 0.5 px), gaster swings opposite, ribs jiggle. Idle: feelers and their tips sway, fangs click now and then, ribs flex in round the barrel now and then, gaster breathes. Dig: legs paddle fast, nose down sinking / back surfacing, legs reach out while surfacing, fangs open, feelers probe, ribs grip. Waiting: front left leg taps twice every 50 ticks, head tilts.
- Generator `tools-local/make_scuttler_golem_textures.py` rewritten for this design (16x + full 32x). Spawn egg unchanged (its bone ribs and small leg tips still fit).
- `python3 tools/texcheck.py bubbas_world_tweaks`: OK.

### Choices the owner might want to tweak
- Size 1.0 (the creature is small under the barrel on purpose); 1.1 to 1.15 would make the face easier to see from afar.
- Gaster: could be bigger (more ant) or removed (pure A).
- Antenna elbow angle (1.0 rad) and the stubby legs' outward tilt.

## Abdomen (owner: "bigger abdomen")

- The flat 8x4x6 gaster is replaced by a real ant rear: a narrow **petiole** (4x3x3 waist with a 2x1x2 node, `petiole` pivot 0,-1,8 in body) and a big **gaster** child of it (pivot 0,-1,2 in petiole, droop xRot -0.25), built as a stepped oval from six overlapping boxes: core 12x8x8, wide 14x6x6, tall 8x10x6, front taper 6x6x3, rear tip 6x6x2, point 4x3x1. 14 wide x 10 tall x 12 long, about 2x the height of the carapace; from behind it is an octagon (14x6, 12x8, 8x10) with the legs still peeking out at the sides. It starts 2 px behind the barrel's back edge (clear of the back ribs and hind legs) and its underside stays about 1 px off the ground at rest. Side silhouette now reads head, thorax, waist, abdomen.
- Texture: 128x128 now (32x 256x256); gaster UVs at v 64..88. Each texel is shaded from the 3D point it maps to on an ellipsoid (light from above, left and a little behind), so faces from every side read round; overlapping plates darker at the front, dark seams at z 4.5 and 7.5 with sparse teal sculk veins, seven glowing pores scattered over the top, sides and upper rear (no single tail-light dot). Same generator, full 32x pass.
- Animation: idle breathing (gaster tilts and swells slightly via its scale), petiole drifts; walking: the gaster sways a beat behind the body wobble and bobs twice per step cycle; sinking: tucks down; surfacing: stays tucked (a lift poked its tip up out of the ground behind the barrel) and wriggles side to side; waiting: twitches.
- Hitbox unchanged (0.98 x 1.0). Entity hitboxes are square in x/z, so it can't grow in length alone; the gaster overhangs about 0.9 blocks behind it (rear end ~1.4 blocks behind centre).
- New client shots: `scuttler-art-rear`, `scuttler-art-rear34`, `scuttler-art-side-close` (16x and 32x) and `scuttler-art-walk-rear`.
- Unfinished polish (session ended): the side faces read quite dark in game (vanilla side shading on top of dark sculk), so the seams barely show there; one more pass could lift the side shade by about half a step. From straight behind the rear band shading could be stronger to sell the dome. Width 14 is narrower than the 18-wide carapace (the carapace is the barrel tray); wider hid the legs from behind.
