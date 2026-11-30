<!-- dte:C1,B15,B17,B18 -->
# Spiders: milestone test objectives

Part of the [Reworked Mobs: spiders spec](README.md).

- Nests generate only at the tops of tall cave rooms, made of cobwebs.
- A player walking under a nest makes a sleeper drop on its thread. A miss turns it into a normal spider. A hit latches and reels the player up into the nest.
- Spun webs are hit only at their strands (`GiantSpiderGameTest.webHitsOnlyTheStrands`, also core `spunWebHitsOnlyTheStrands`): a crosshair pick through a gap, from inside or outside the span, hits nothing; aiming at a strand hits the web there; a pig behind a gap gets hit; an arrow through a gap misses and one along a strand's line hits.
- Giant spiders spawn only in old-growth taiga, at the larger scale. They spin webs between trees as they roam, snatch nearby livestock into their webs before going for players, and summon small, weak spiders when fought.
- A giant hauls its catch to the hub of its own nearest web, ignoring a nearer web another spider spun; the cocoon hangs within 1 block of the hub (`GiantSpiderGameTest.haulsToItsOwnWebCentre`). It remembers its webs across a save and load (`remembersItsWebsAcrossSaves`).
- A giant with a cocoon comes down to the ground, strolls 3+ blocks from its perch, walks back and feeds (`leavesItsPerchAndComesBackToFeed`).
