<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: watcher spawning and leaving by day

Part of the [Reworked Mobs: creepers spec](README.md).

**Spawning (owner).**
- Vanilla's random natural creeper spawns are blocked (`SpawnStateMixin`, the same hook as the monster cap cut). Creepers from a structure's own spawn list, spawners, trial spawners, eggs and commands are untouched.
- Instead the mod spawns "natural" watchers, **spaced apart** (owner, 2026-11-29):
  - every 10 s, a try for each player (not spectators), day or night; by day only where it can't see the sky (caves, cover; [cave creepers](caves.md));
  - no spot within `WATCHER_SPACING` (48) blocks of any other mod-natural watcher (anyone's, horizontal). Spawn spots are 15-21 blocks out, so two around one standing player are at most 42 apart: a still player keeps one, and a moving one gets a new one once they've left theirs about 30 blocks behind;
  - up to 16 random tries for a spot 15-21 blocks away and outside 70 degrees of where they're looking;
  - the spot must pass vanilla's own rules (the biome's natural monster list includes creepers, the creeper's spawn placement, the light/darkness rule) and be a peek spot from the player's eyes whose hidden place is out of their sight.
  - It spawns there hidden, already watching the player, then eases out to half-hidden. A player who turns round fast can catch it half behind the tree; it ducks back when looked at.
- A watcher remembers whose it is (persistent attachment `bubbas_reworked_mobs:watcher_for`), which also marks it as mod-natural for the spacing rule (and for leaving by day). Watchers despawn like any vanilla creeper (not persistent).
- *Leaving by day:* `CreeperMind.tickLeaving` runs once a second, only for creepers with the `watcher_for` attachment, only while `Level.isBrightOutside()` **and** the creeper can see the sky (`canSeeSky`, [vanilla's definitions](caves.md#vanillas-definitions-owner-2026-11-29-vanilla-will-give-you-the-definitions-for-underground); dark again, or cover overhead, resets it), so underground it stays like a cave monster. Spawner, structure, egg and command creepers never leave.
  - A random countdown of 200-3000 ticks (10 s to 2.5 min), ticking down 2x while its player hasn't looked toward it (peekaboo cone) for 600 ticks; then it is due, and the mind goes to LEAVE ([minds](minds.md)) from any state but a flee or a hiss (those first finish).
  - LEAVE starts with a 10-tick beat, then picks a peek spot (3-23 blocks, best distance + 7) whose hidden place is out of the player's sight and sits hidden there; none found: it steps away 16 blocks at a time. Its limit (60 s) only re-decides it: while due it goes straight back to LEAVE.
  - While leaving, not hissing, and no non-spectator player within 128 blocks has a clear view (visual clip) of its eyes, middle or top: `discard()` with chance 0.2 + 0.05 per second since its player last looked toward it, per second. Hitting or startling it while it leaves works as usual; walked at, it runs off and then leaves again; shot, it keeps leaving.
  - `CreeperMind.leaveIn(ticks)` starts the countdown (tests).
- Vanilla's `spawn_mobs` and `spawn_monsters` rules and Peaceful turn it off.
- Game rule `bubbas_reworked_mobs:watcher_creepers` (default true, "Creepers spawn as watchers"): false brings vanilla's random spawns back and stops ours (for spawn-control mods). Off on the game test server (tests call the spawner directly).
