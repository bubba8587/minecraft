<!-- dte:C1,B15,B17,B18 -->
# Reworked Mobs: spiders (spec)

**Status:** all built: cave nests with dropping sleeper spiders, giant spiders, spun webs, cocoons, walls and ceilings through Stormie's Spiders.

Owner's design. Ordinary spiders stay **mostly vanilla**. What's new is a ceiling ambush in caves, and a giant variant in old forests.

## Walls and ceilings (owner, 2026-11-22)

- **Spiders walk on walls and ceilings** through **Stormie's Spiders** (Modrinth `stormies-spiders`, LGPL-2.1+, on 26.3, a fork of Spiders 2.0): a **required dependency** of Reworked Mobs (owner chose the dependency over building our own, B9). It goes in `fabric.mod.json` `depends` and the Modrinth version's dependency list.
- Our spiders must play well with it: nest sleepers stay still until they drop; a spider that becomes normal after a missed drop scuttles off up the walls or across the ceiling; giant spiders climb trunks and along branches to their webs. How it's wired in: [Stormie's Spiders](stormies.md).

## Parts

- [Cave nests](nests.md): the owner's design and step 1 as built: sleeper spiders that drop on a thread, latch and reel the victim up.
- [Spun webs](webs.md): pixel-art strand tangles as an entity, and their strand-only hitboxes.
- [Cocoons](cocoons.md): victims are wrapped and poisoned, cut free from inside or out; the giant's perch pose; harder to escape.
- [Giant spiders](giants.md): the owner's design and step 2 as built: roaming, spinning, snatching livestock, little spiders, waiting and prowling, own webs.
- [Stormie's Spiders, rear-first reel, fall fix](stormies.md).
- [Territories](territories.md): a giant claims 2x2 chunks of forest with a home web and four subsidiary webs where small spiders settle.
- [Milestone test objectives](tests.md); each part also lists its own tests and objectives without a test.

## Open

- **Giant spider drop:** vanilla drops, more of them (default); a unique drop later? (owner: "idk").
- **Giants by day:** builder made them attack players only in the dark (like vanilla) but take livestock any time; owner to confirm.
- **Block vs entity sleepers:** nest sleepers are entities (builder's call, avoids a new block under B15); fine?
- **Playtest numbers:** nest frequency, trigger area, drop speed, reel speed, refill rate, grip and cocoon toughness (tables in the parts).
- **Still to do:** a screenshot of Stormie's wall and ceiling climbing (its navigator refuses scripted paths; bait it with prey at night).
- **Milestone objectives without tests:** listed under each part's Tests.
- **Giants away from the cocoon (owner to decide):** a prowling giant walks 1 block off the perch and the cocoon hangs low, so a player can reach under it and cut the catch free while the spider is away (intended?). Owner may want it to stay closer or guard. Tasks aren't saved: a giant reloaded mid-prowl roams again (its cocoon stays). In `BACKLOG.md`.
- Territories: [their open questions](territories.md#open).

## Milestone test objectives

In [tests.md](tests.md), plus each part's Tests section.
