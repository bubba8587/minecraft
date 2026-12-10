<!-- dte:A4 -->
# Multiplayer test plan

What to try with two or more players on a dedicated server with every Bubba's mod, and what should happen (from each feature's spec). Each line is marked:

- **S**: an agent can check it with two or more connected test players in a server game test (`TestPlayers.connected`, held keys through `PlayerInput`): targeting, per-player state, shared cooldowns, logouts, advancements.
- **C**: needs real game clients on a real server: what each client sees, client-side movement, screens and packets, mod handshakes, lag.

Setup for the real test: a dedicated server and two clients, every mod on both, the natural test world (`specs/testworld/README.md`). Players A and B; one test in creative and spectator where a line says so.

## Every mod

- C: a client missing a required mod is turned away with a clear message (Reworked Beacons and Extra Recipes have a handshake; the rest rely on Fabric's mod list).
- C: every custom entity renders for both players: golems, Glimmer, wanderers, sleepers, woken undead, web strands, the Wither Captain's horns, giant spiders.
- S/C: A logs out in the middle of each feature below and back in; B keeps playing meanwhile. Nothing stays stuck, nothing duplicates.
- S: everything that "finds things near a player" (camps within 4 chunks, graveyards within 6, lava geysers, creeper and enderman spawning) works for two players far apart, each with their own loaded area.
- S: advancements go to the right player (the one who did it, or everyone in the area where the spec says so).

## Reworked Mobs

- S: **creepers** watch the first player within 24; a hit from B makes B the target (tested: `MultiplayerGameTest.aCreeperTurnsOnTheSecondPlayerWhoHitsIt`); whoever lit the hiss keeps it; one leaving by day can't vanish while either player sees it; A logging out sends it idle (tested: `aCreepersPlayerLoggingOutSendsItIdle`). Creeper spawn tries run per player.
- S: **endermen and cairns**: breaking a cairn block angers caretakers at that player only; during a trade, either player within 16 keeps it quiet; a second player changes nothing else.
- S: **drowned**: one watcher keeps both safe from a lurker; it lunges at the nearest back turned; in a hunt it keeps its victim and hunts the other after; while it drags A, B's hits count.
- S: **spiders**: a giant fighting A near its cocoon turns on B when B hits it (tested: `aGiantSpiderTurnsOnTheOtherPlayerWhoHitsIt`; found broken 2026-12-10 and fixed; roaming, it keeps vanilla's first target, as its spec says); a nest spider latches onto whoever it lands on and targets that player or the one who disturbed it; a lair wakes for any survival player within 48 and rolls a new giant only while everyone is 96+ away.
- S: **camps, patrols, outposts**: the roster appears when either player comes within 48; while fighting back a hit from the other player makes them the foe (tested: `CampMindsGameTest.aHitFromASecondPlayerMakesThemTheFoe`; found broken 2026-12-10 and fixed); tower guards take the latest hitter; a camp resets only while nobody is within 96.
- S: **trader posts**: the 3-day call cooldown is per post, so A's try counts for B too; no try while a wanderer is there; the daily trader is still sent to a post within 96 of whichever player vanilla picked.
- S: **sleeping undead**: a woken mob targets its waker only if that waker is in survival or adventure (creative steps wake but aren't targeted); husk sleepers blind any survival player within 4; an ambusher goes off when any player turns their back within 10.
- S: **Wither Captain**: both players within 32 (not spectators) see the boss bar (tested: `theCaptainsBossBarShowsToEveryPlayerNear`); its blazes target its current target.
- S: **boss piglin**: a hit from the other player makes them his foe; a warded piglin backs off from the holder only.
- S: **Fabricators** run while any non-spectator player is within 64; waking the Warden angers it at that player.
- S/C: **graveyards**: once A walks into a yard, its wisps stop showing for A but still show for B, who hasn't found it (S for the per-player state, C to see it).
- C: **drowned meters** and **soul burning** show on both clients, including for a player who logs in after it started.
- C: **woken zombie gait** looks right on the other player's client (clock-synced).

## Combat with two or more players (Reworked Mobs)

The rules every fighting mob follows, and where each is checked:

- **Who it fights:** most of our fighting mobs follow the latest fair hitter (camp mobs fighting back, a giant guarding its cocoon, the boss piglin; the first two only since 2026-12-10, found by these tests). Roaming giants and plain monsters keep vanilla's first target. A creative or spectator player never holds a mob's attention (each mind's fair-foe test).
- **Invulnerability:** vanilla's half second after a hit ignores another hit of the same strength, from any player; two players swinging together land about one hit, not two (tests space their hits 25 ticks apart).
- **Grabs:** while a giant or drowned holds a player, anyone's hits loosen its grip (S: `GiantSpiderGameTest.aSecondPlayersHitsFreeTheHeldOne`; the drowned's `DrownedGameTest` grip test frees a villager with a second player's axe).
- **Helpers:** a giant's spiderlings come for each hit's attacker; the Wither Captain's blazes take the Captain's own target, not whoever is nearest.
- **Credit:** a boss's kill advancement goes to every player who hurt it in its last minute and is within 64 when it dies (S: `aBossKillCreditsEveryoneInTheFight`; specs/advancements.md "Shared boss kills"); loot and ordinary kills stay vanilla (the killer).
- **Strength:** health doesn't scale with player count (vanilla's bosses don't either), but the helpers do: the Wither Captain summons a blaze per fighter each beat (up to 3, live cap 4 + 2 per extra) and a giant spider calls 2 little spiders per fighter (up to 6, cap 4 + 2 per extra); tests `theCaptainSummonsMoreBlazesWithMorePlayers`, `aGiantSpiderCallsMoreSpiderlingsWithMorePlayers`. The Boss Piglin stays unscaled on purpose: it's a joke fight. Judged in play (C).
- **Still to try (C):** two players knocked about by one mob at once (Wind Burst, a captain's blast); one player dying mid-fight while the other carries on; a held player whose rescuer logs out.

## Totems & Artifacts

- S: **Totem of Keeping** keeps A's items on A's death and respawn only; logging out on the death screen still works; B sees the particle burst (C).
- S: **Totem of Seeking**: each player's totem keeps its own target and found count.
- S: **relic vaults**: one vault per name per world; each player opens each vault once, like a trial vault: once the panel is solved, B uses the vault to open it for themselves (`aSolvedVaultOpensOnceForEachPlayerWhoUsesIt`).
- S: **North Wind** gusts every player gliding in the beacon's area; a vault rolls once per player.
- S: **gathering ring and warding beacon** credit every player in the area.
- C: a **warding statue**'s links show to the player who right-clicked it only, for 6 s; the ward pushes a ridden boat or minecart smoothly for its rider.
- C: the **Chisel** rune screen works for each player, and runes carved by A show up on B's client (including after B logs in); the Grave Talisman glows only for its owner.
- Spec silent (try and write down what happens): Talisman, crypts, other statues.

## World Tweaks

- S: a **Tether Golem** follows only the player who last ordered it, holds still while that player is logged out and carries on when they're back; a lead it held drops when its player leaves.
- S: a **Scuttler Golem**'s setup is per player; either player can give an empty one a new route.
- S: the **Glimmer** has one owner (whoever set it); it settles or stays lit when the owner dies or logs out; it looks at the nearest player within 10.
- S: **parasitic items** bite each holder on their own timer.
- S: **lava geysers** don't double up when both players' areas overlap.
- C: **ropes and swinging vines**: A swings on a rope while B watches (smooth for B); both on one rope at once; A leaps off and lands where A's client showed; A's client never pulls B's swing.
- C: **Amethyst Golem** notes and **Tether Golem** particles reach every nearby player.

## Wander

- S: a rebuild or placing **site** pays once per world, whoever solves it; a replayable one (rings, dives, wells, look-throughs, bells, glide rings and courses) pays each player once, its Wanderite claimed for them; every player within 16 gets the Seen It All credit.
- S: **glide courses**: progress is per player (A's rings don't count for B); landing, water, a ladder or a mount resets only that player; a course pays each player once, when they finish it (`glideArchAndCoursePayOnce`).
- S/C: a **look-through** pays each player who scopes it once; B standing in the line of sight blocks nothing (spec silent: check).
- C: wanderers' trade screens work for both players at once.

## Infused Gems, Reworked Beacons, Reworked Mining, Extra Recipes

- S: a **gem beacon**'s pulse credits each player it reaches; `/gems A` and `/gems B` each show their own.
- C: each player's own gem totals (computed on their client) match the server.
- S: **Reworked Beacons**: two players with the same beacon's screen open can't duplicate its item (an open objective).
- C: **Reworked Mining**'s no-drop cue is seen and heard by everyone in range.
- C: **the Glider** flies smoothly for its wearer and looks right to the other player (movement runs on the wearer's client).

## What an agent can mock and what it can't

- **Can (S):** every per-player decision runs on the server: targeting, who gets paid or credited, per-player progress, shared cooldowns, logout and login, two players far apart. Server game tests already create real connected players; two or three in one test cover these lines. Batch them per mod into a milestone suite (`MultiplayerGameTest`; Reworked Mobs has the first four, 2026-12-10).
- **Can partly:** one client game test joining its own integrated server with a second fake connected player on it shows what one client sees of another player (renders, particles, boss bars). It can't show the second client's own view.
- **Can't (C):** two real clients with their own movement (ropes, glider, gem totals), mod-mismatch handshakes, lag and packet timing, and what each player's screen shows. That's the real test.
