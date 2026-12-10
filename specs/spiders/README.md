<!-- dte:C1,B15,B17,B18 -->
# Reworked Mobs: spiders (spec)

**Status:** all built: cave nests with dropping sleeper spiders, giant spiders and their lairs, spun webs, cocoons, walls and ceilings through Stormie's Spiders.

Owner's design. Ordinary spiders stay **mostly vanilla**. What's new is a ceiling ambush in caves, and giant spiders living in web-choked lairs in the tall forests.

## Walls and ceilings (owner, 2026-11-22)

- **Spiders walk on walls and ceilings** through **Stormie's Spiders** (Modrinth `stormies-spiders`, LGPL-2.1+, on 26.3, a fork of Spiders 2.0): a **required dependency** of Reworked Mobs (owner chose the dependency over building our own, B9). It goes in `fabric.mod.json` `depends` and the Modrinth version's dependency list.
- Our spiders must play well with it: nest sleepers stay still until they drop; a spider that becomes normal after a missed drop scuttles off up the walls or across the ceiling; giant spiders climb trunks and along branches to their webs. How it's wired in: [Stormie's Spiders](stormies.md).

## Parts

- [Cave nests](nests.md): the owner's design and step 1 as built: sleeper spiders that drop on a thread, latch and reel the victim up; the nest spider's mind and player-action table.
- [Spun webs](webs.md): pixel-art strand tangles as an entity, and their strand-only hitboxes.
- [Cocoons](cocoons.md): victims are wrapped and poisoned, cut free from inside or out; the giant's perch pose; harder to escape.
- [Giant spiders](giants.md): the owner's design and step 2 as built: roaming, spinning, snatching livestock, little spiders, waiting and prowling, own webs, resting in its web by day; its mind and player-action table.
- [Lairs](lairs.md): where giants come from: a ring of vanilla's giant trees with a web roof high over a glade, woken by a player, a new giant while a web stands, cleared for good when every web is down.
- [Stormie's Spiders, rear-first reel, fall fix](stormies.md).
- [Territories](territories.md): a giant claims 2x2 chunks of forest (3x3 round a lair) with a home web and four subsidiary webs where small spiders settle.
- [Milestone test objectives](tests.md); each part also lists its own tests and objectives without a test.

## Open

- **Giant spider drop:** vanilla drops, more of them (default); a unique drop later? (owner: "idk").
- **Block vs entity sleepers:** nest sleepers are entities (builder's call, avoids a new block under B15); fine?
- **Playtest numbers:** nest frequency, trigger area, drop speed, reel speed, refill rate, grip and cocoon toughness (tables in the parts).
- **Still to do:** a screenshot of Stormie's wall and ceiling climbing (its navigator refuses scripted paths; bait it with prey at night).
- **Milestone objectives without tests:** listed under each part's Tests.
- Territories: [their open questions](territories.md#open).

## Milestone test objectives

In [tests.md](tests.md), plus each part's Tests section.
