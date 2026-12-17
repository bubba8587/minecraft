<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: numbers and builder's choices

Part of the [Reworked Mobs: creepers spec](README.md).

## Numbers (all in `CreeperTuning`; builder's starting values, owner to playtest)

| | Value |
|---|---|
| Meter full / decay | 100 / 0.25 a tick (5/s) |
| Being chased | +1 a tick while running from a player, up to 60, no drain meanwhile |
| One attack | +40 (three hits set it off; one calms in ~8 s; one hit after a chase sets it off); a projectile counts once (hit or near-miss) |
| Fast movement | horizontally faster than 0.24 blocks/tick (walk 0.216, sprint 0.28), +20 % per level of the mover's Speed effect, or vertically faster than 0.5, within 6 blocks: +8 per 4-tick scan per mover (sprinting circles set it off in ~3.3 s) |
| Near-miss | path within 2 blocks, +25 once per projectile (four snowballs) |
| After defusing | meter 60 |
| Defuse range | 7 blocks (vanilla); only hits after the hiss starts stop a defuse, not the one that lights it |
| Time limits | SEEK 400, APPROACH 300, FLEE 300, HIDE 600, BACK_OFF 100, CLOSE_IN 200, BUILD 900, LEAVE 1200, HISS 60 ticks; beats 5 (SEEK, FLEE, HIDE, BACK_OFF, CLOSE_IN), 10 (LEAVE) |
| Field of view / notice speed / watch range | 120 degrees / 0.03 blocks/tick / 24 blocks (vanilla's visibility: sneaking 80 %, invisible ~2, creeper head 50 %); paths up to 32 while watching, vanilla's 16 otherwise |
| Non-player watched for | 15 s |
| Open ground | only after 3 empty searches in a row; holds / backs off under / edges back to when looked at: 12 / 10 / 16 blocks; a step back is 6 blocks (best of 5 away-spots), ends at 12 (16) |
| Pillar site | 6-18 blocks from target, best near clamp(distance, 8, 12); every column within 6 of the creeper; lone-block bonus 3, looked-at penalty 6 |
| Pillar dig blocks | 2-4 from the pillar on its far side (within ~72 degrees of straight away from the target), 2 spares; reach 1.6 (2.6 once the walk ends); pauses: take 12 ticks, place 8 ticks |
| Pillar job | walks 300 ticks and 2 failed tries per block or stand cell; caught: frozen up to 60 ticks (3 s); whole job 900 ticks; next pillar 6000 ticks (5 min) after one is built; a given-up site skipped 600 (30 s); no site found: next search after 600 |
| First peek spot | 3-22 blocks from target (best near min(distance, 15)); dropped outside 2-24; every cell within 5 of the creeper plus 72 random ones up to 22 blocks' walk |
| Cover sweep | 32 rays, ±75 degrees, 2 bisections; 24 edge + 16 other evaluations |
| Half-hide inset | 0.12 blocks |
| Closest peek spot | 2 blocks (`APPROACH_MIN_DISTANCE`, owner) |
| Creeping closer | not looked at 3 s; tries every 5-8 s; at least 2 closer, prefers 6 closer; 4 candidates; 6 route points |
| Approach noticed | 2 blocks closer in 1 s (not sneaking), within 20; sneaking 0.3 in 1 s within 18 |
| Running off | x1.4 speed (0.35 b/t); farther by 3-14 (best 7), max 23; no new approach for 10 s after |
| Leaving | day and under the sky only; starts 10 s-2.5 min after daylight (2x faster if not looked at for 30 s); gone with 20 % + 5 % per second since last looked at, per second, when no player within 128 sees it |
| Peekaboo look cone | 25 degrees round any of 5 body points |
| Slide speed | 0.08 blocks a tick |
| Sneak notice | 18 blocks; hides at least 8 from the player (running there when the sneaker is within 4); with no cover, backs off to 16 and holds |
| Watcher spawning | every 10 s per player; at night anywhere vanilla allows, by day only out from under the sky (caves, cover); 15-21 blocks, outside 70 degrees of view, never within 48 blocks of another watcher |
| Unreachable spot skipped | after 2 failed path tries (10-tick pause between) or its state's limit: 200 ticks (10 s), `FAILED_SPOT_TICKS` |

## Builder's choices (the owner may change these)

1. **Creative players are watched and startle creepers** (`IGNORE_CREATIVE_PLAYERS = false`), so the owner can try it in creative; vanilla's targeting ignores creative players. Flying fast in creative near a creeper startles it (it can't hurt the player there).
2. Fast movement needs line of sight but not the field of view (a sprint behind it still startles it); noticing something to watch needs both.
3. Only damage with an attacker startles; environmental damage doesn't.
4. A blinded creeper ignores hits too, and blinding it mid-hiss defuses it ("all of the above is disabled").
5. Creepers never watch or startle each other (no chain reactions from a backing-up creeper), and another creeper's blast doesn't startle them either.
6. Defusing drops the meter to 60 rather than 0, so a defused creeper is still jumpy (no cooldown, B19: just a meter value).
7. The meter isn't saved; a reloaded creeper starts calm.
8. The fuse target is whoever startled it last (the last attacker, mover or shooter), else what it watches.
9. Sneaking means holding sneak (`isShiftKeyDown`), checked every tick during the hiss.
10. Replaced by the owner's decision (2026-11-29): watchers spawn day and night; by day only out from under the sky ([cave creepers](caves.md)).
11. *(Decided by the owner: approaching needs sight; see Running off in [watching](watching.md).)*
12. Only players trigger running off and creeping closer's peekaboo; a watched animal never makes it flee.
13. A teleport toward it counts as an approach.
14. "Seen by a player" for vanishing is a clear line from any player's eyes, whatever they face; "looked at" for the leave timing is the peekaboo cone.
15. Leaving creepers that lose their player (beyond 24 blocks) still vanish once unseen.
16. The half-hide inset is 0.12 so it is visible at a window.
17. *Pillars:* the carried block sits on top of its head at 0.55 scale, turning and tilting with the head (in screenshots it can make the creeper look bent mid-carry).
18. *(Decided by the owner, 2026-11-30: looked at mid-build it freezes for up to 3 s, then drops the block and backs off; see [pillars](pillars.md).)*
19. *Pillars:* one finished pillar per creeper per 5 minutes (owner, 2026-11-30); a site whose job was given up is skipped 30 s, and with no site found it searches again after 30 s.
20. *Pillars:* its own block tag `creeper_pillar` (natural terrain full cubes) instead of `caretaker_liftable`, which holds TNT, pumpkins and melons.
21. *(Decided by the owner, 2026-11-30: it digs on the far side of the pillar from the player, 2+ blocks out.)*
