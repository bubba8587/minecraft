<!-- dte:C1,B15,B17,B18 -->
# Spiders: milestone test objectives

Part of the [Reworked Mobs: spiders spec](README.md).

- Nests generate only at the tops of tall cave rooms, made of cobwebs.
- A player walking under a nest makes a sleeper drop on its thread. A miss turns it into a normal spider. A hit latches and reels the player up into the nest.
- Spun webs are hit only at their strands (`GiantSpiderGameTest.webHitsOnlyTheStrands`, also core `spunWebHitsOnlyTheStrands`): a crosshair pick through a gap, from inside or outside the span, hits nothing; aiming at a strand hits the web there; a pig behind a gap gets hit; an arrow through a gap misses and one along a strand's line hits.
- Giant spiders spawn only in old-growth pine and spruce taiga and jungle (`GiantSpiderGameTest.giantsSpawnOnlyInTheirForests`), at the larger scale. They spin webs between trees as they roam, up to the area cap (`spinningStopsAtTheAreaCap`), snatch nearby livestock into their webs before going for players, and summon small, weak spiders when fought. Fire burns a web (`fireBurnsAWeb`); webs tear with age (`websTearWithAge`); a broken grip during a haul drops the animal (`aBrokenGripDropsTheAnimal`).
- A giant hauls its catch to the hub of its own nearest web, ignoring a nearer web another spider spun; the cocoon hangs within 1 block of the hub (`GiantSpiderGameTest.haulsToItsOwnWebCentre`). It remembers its webs across a save and load (`remembersItsWebsAcrossSaves`).
- A giant with a cocoon comes down to the ground, strolls 3+ blocks from its perch, walks back and feeds (`leavesItsPerchAndComesBackToFeed`).
- Spider minds have a way out ([giants](giants.md#the-giants-mind), [nests](nests.md#the-nest-spiders-mind)): a giant walled off from its perch gives up within its tries and never climbs through blocks, and after three give-ups in a row leaves its cocoon (`walledOffFromItsPerchGivesUp`); a held or cocooned player who goes creative is let go within a second (`SpiderGameTest.heldPlayerGoingCreativeIsLetGo`, `cocoonedPlayerGoingCreativeIsLetOut`).
- A giant wanders at the owner's playtest spot (a low web between a short and a tall tree) without spinning on the spot (`wandersAtItsWebWithoutSpinning`; numbers in the `giant-turning` report), and rests in its web by day, coming down at nightfall (`restsInItsWebByDay`).
