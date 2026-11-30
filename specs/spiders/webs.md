<!-- dte:C1,B15,B17,B18 -->
# Spiders: spun webs (owner, 2026-11-22: "we should try, at least, to make something really outstanding looking there")

Part of the [Reworked Mobs: spiders spec](README.md).

- Real designed webs, not just cobweb blocks: **a tangle of thick strings stretched diagonally between many random anchor points** (owner: not an orb web, for Minecraft fitting-in reasons), drawn as **crisp pixel art in the cobweb texture's own palette, lit by world light** (owner: smooth strands looked out of place; the pixel version "MUCH better, keep at this angle"), a little sag, torn and ragged in older webs. An entity type (not a block, so B15 doesn't apply; visual effects are fine as entities) with a custom renderer.
- Used for the **cave nests** (spanning the top of the room round the cobweb core) and the **giant spider's webs between trees** (and the webs it spins as it roams).
- Gameplay: **strands slow you like a vanilla cobweb** (owner: same stuck movement), and attacks, shears or fire cut them.
- It must stay cheap: culled when out of view, simple geometry, bounded strand counts.
- Checked from several angles, in daylight and in a dark cave, at 16x and 32x. This is a showpiece: iterate on the look until it is genuinely striking.

## Owner decisions made during the build

- **Spun webs replace the plain cobweb spans** round the cave nests and between trees. The nests keep their cobweb core.
- **Not an orb web** (no hub, spokes or spiral): "for minecraft fitting-in reasons", a tangle of thick strings stretched diagonally between many random anchor points, criss-crossing through the space. Seeded per site, so it's stable.
- **Big webs are thick and clearly visible**, but not too thick (owner: "probably too thick").
- **Pixelated, not smooth:**
  - Smooth strands "look out of place next to vanilla webs" and went "much yellower in shadow".
  - The pixel version: "MUCH better, keep at this angle".

## Player-facing (as built)

- **What they are:** a tangle of strands between points on trunks, branches, leaves, the ground, and cave ceilings and walls.
- **How they look:** drawn in pixels in the cobweb texture's own white and greys, lit like the cobwebs around them. A few strands are heavier guy-lines, two pixels wide.
- **Tie-offs:** where a giant's strands meet a trunk, it ties them off with a real cobweb block. A cave nest's tangle runs out from its cobweb core to the ceiling and walls.
- **In play:** walking through strands slows you exactly like a cobweb block; spiders aren't slowed. 3 hits bring a web down, shears cut it cleanly for 2 string, and fire burns it away.
- **Ageing:** webs tear over time and turn ragged after about 5 in-game days. Torn strands hang loose from where they're tied.

## Builder's choices

- **(builder) Spun webs are an entity (`spun_web`), not blocks (B15).** The client draws each strand as a stepped line of opaque square pixels:
  - Snapped to the world grid at the loaded cobweb texture's texel size: 1/16 with vanilla, 1/32 with a 32x pack such as Faithful, so they always match the cobweb blocks beside them.
  - Coloured with the three colours of vanilla's cobweb texture.
  - Lit per pixel (sky and block light), refreshed every 2 s, with no glow floor, so they don't turn yellow in shadow.
  - Cost: pixels worked out once per web; a web has at most a few dozen strands (about two thousand pixel quads), frustum-culled over its span. Server side, one entity box query a tick over the web's own box.
- **The drop thread** (orchestrator, passing on the owner's rule): drawn the same way as the webs, as a crisp one-texel pixel line in the cobweb palette, lit by world light, taut from the spider's back to where it's tied in the nest. Shared code: `client/spider/PixelStrands`.
- **(builder) How strands are chosen:**
  - Random rays from the site's centre find anchors on blocks.
  - Strands join pairs of anchors at least 2.5 apart, with a clear line between them, passing near the centre, so they cross each other.
  - Each anchor holds at most 3 strands; 30% are heavy two-pixel strands.
  - Strands sag about 6% of their length, less when steep.

## Not vanilla, and why

- **Strand anchors** come from random rays out of a web's centre (`SpunWeb.spin`): web geometry, not a place for a mob to go, so `tools/vanilla-lint.py`'s random-spot hit there stays in its baseline.

## Strand hitboxes

- The `SpunWeb` entity box still spans all its strands, but only for culling and entity searches (`getEntities`). Hits never use the box.
- Hit test: `SpunWeb.strandClip(from, to)` finds the closest points between the ray segment and each strand segment; a hit within `SpiderTuning.WEB_PICK_RADIUS` (0.3), hit point where the ray enters that radius.
- `mixin/ProjectileUtilWebMixin` hooks vanilla's three entity picks in `ProjectileUtil`: the view pick (`getEntityHitResult(Entity, ...)`, used by the client crosshair in `LocalPlayer.pick`: melee, shears, use); the move pick (`getEntityHitResult(Level, ...)`: arrows, throwables, fireballs, rockets); and `getManyEntityHitResult` (attack-range weapons). For a web the box clip is replaced by the strand clip, and both the pick-from-inside-the-box check and the margin hit are off.
- Not multipart: 26.3's parts are specific to the ender dragon (`EnderDragonPart`, the level's dragon-part list), not a general API, and up to 16 strand parts per web would add entities.
- Open (cosmetic): F3+B debug hitboxes still draw the whole span box.
