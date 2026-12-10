<!-- dte:C1,B15,B17,B21 -->
# Monster camps: stables (owner, 2026-11-25)

Part of the [Reworked Mobs: monster camps spec](README.md).

- **Bigger camps get a stable:** every large camp and about half of medium camps (`CampTuning.MEDIUM_STABLE_CHANCE` 0.5, from the plan seed); none in small camps or Nether outposts.
  - Planned after the lean-tos and before the towers, from its own random stream (`seed ^ 0x57AB1E`), so the rest of the layout stream is unchanged; footprint `stable` 7 x 5 (`CampPiece.STABLE_HALF`, `STABLE_DEPTH`), 80 tries, its front `r - 4` to `r` from the centre, facing the fire. Every large plan in 160 sampled has one.
  - Built (`CampPiece.stable`) in the kind's wood: log corner posts, a plank back wall, a fence rail round the sides and front with a fence gate (`CampKind.fenceGate()`) in the middle facing the fire, a slab roof 4 up over the whole footprint, a levelled trodden floor, a hay bale (sometimes two) in the back corners and the tether post (a fence against the back wall) between them. The rails and post carry their sides preset, so the fence tidy keeps them across a chunk edge.
- **In it:** 1 to `STABLE_MOUNTS_MAX` (2) mounts, stocked with the roster (`CampRoster.mounts`) only when the stable has none and its tether post stands, like the hoglin pen. Each is the kind's undead mount half the time (`STABLE_UNDEAD`; `CampKind.undeadMount()`: zombie horse for zombie and Frostbite; skeleton horse for skeleton, stray and bogged; camel husk for husk), else a captive donkey (`STABLE_DONKEY` 0.3) or horse.
  - All are leashed to the post's knot (a player takes every lead at once by clicking the knot, vanilla), persistent, tagged livestock (`CampRoster.LIVESTOCK_TAG`), not on the roster and not counted for clearing.
  - Undead mounts don't burn: the roof keeps the sky light under it below 15 (vanilla's burn rule). Led out into the sun, a zombie horse burns as vanilla's.
- `CampSite.hasStable()` (saved as `stable`) tells patrols the camp can send riders; the stable's post is the last of `CampPiece.tetherPosts()` (saved as `pens`).
