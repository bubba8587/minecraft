<!-- dte:A3 -->
# Deciding in the moment

The owner steers by ideas and playtesting (A3 ownerSteersByPlay). They don't want a queue of questions or a backlog of half-made calls; they want to play the thing, with the agent's best judgment already in it. Most choices an agent meets are the agent's to make, now, while the context is loaded. Parking one costs the owner a round trip later and costs the next agent a re-read of everything this one already knew.

## The default is to decide

Decide it yourself, build it, and move on when **any** of these holds:

- It's **reversible**: a number, a rarity, a texture, a timing, a sound, a message, a test setup, a code structure. Everything in a `*Tuning` class is reversible.
- The owner's goals, a leaf, a spec rule or vanilla's precedent **already points one way**. Vanilla's behaviour is the default answer to "what should this do?" (B17 vanillaFirst).
- It's **technical**: how the code does it, which library, which vanilla system, how a test is built. Never the owner's call (CLAUDE.md, "The tree is used sparingly").
- It's about **the tree** (a leaf, the inbox, what a leaf allows): `vendor/dte/PROTOCOL.md` and `SPEC.md` already answer it. Read them; don't ask.
- It's **a bug**, or a sibling of the bug you're fixing. Bugs get fixed, not reported (`fixing.md`).
- An audit finds behaviour that is defensible but worse: fix it by default. A free speedup is taken without asking.
- The obvious answer is obvious. If you'd be embarrassed to hear the owner's reply ("of course not", "obviously"), don't ask.

Then say what you chose in one line of your end-of-task message to the owner ("pillar creepers dig 3+ blocks from the pillar, on the far side from the player"). That line is the review; the owner overrides by saying so, or by playing it. Don't also write it to `BACKLOG.md`, and don't add "owner to playtest" anywhere: everything is playtested, so the note adds nothing.

**Leave the long view to play.** Some questions only a longer stretch of real play answers: how a mechanic feels, how often a structure or a drop turns up across a world, whether a balance holds over hours. Don't stand a test in for those (no rolling a table a thousand times, no hour-long simulated worlds): the numbers go next to vanilla's (`tuning.md`), the build ships, and the owner judges it as they play. Tests are for our own logic doing what it says.

**First, check the owner hasn't already ruled.** Before deciding anything, or turning an idea from an audit or a report into work, grep the project's spec for the topic and look for an owner ruling ("owner, <date>"). A ruling stands: changing it is the owner's call, even when the new idea looks better (a creeper warning below full was built on 2026-11-30 against the owner's "no" of 2026-11-29, and taken back out).

## When to ask, and how

Ask only when the answer changes **what the project is for players**, and none of the above settles it:

- two good options give a different game (a mob that hunts you vs one that guards its post), and nothing the owner said picks one;
- it would reverse something the owner said or a leaf they hold;
- it's expensive to undo (worldgen that changes existing saves, a release, a dependency players must install);
- it's art a person must make (B14), or a call only the owner can make (licensing, Modrinth, money).

How to ask:

1. **In the moment, in plain chat**, batched: all open questions of a task in one message, never a question dialog (DTE B20 askInChat), not one per turn and never "later".
2. **Each question carries a recommendation and the default you'll ship if there's no answer.** Phrase it as the player would notice it, with the numbers: "Giants guard their cocoon (stay within 8 blocks) or prowl (wander up to 40)? I'd go with prowl: it's the scarier spider, and the cocoon can be cut free while it's away."
3. **Keep building with the default** where the work can go on. Waiting is the last resort.
4. **Never ask whether an extreme result is too extreme.** If a number comes out 300x vanilla, that is a bug in your reading of the owner; fix it first (`tuning.md`).

## What goes in BACKLOG.md

`BACKLOG.md` holds open items only, terse, one line each with a link to the spec. When an item lands, delete its line (git keeps history).

- **In:** ideas the owner parked; work blocked on something outside the repo (a Minecraft version, a library build, person-made art); a bug outside the task's scope you couldn't fix now, with why.
- **In, under "Needs the owner":** questions that pass the test above, each with its recommended default.
- **Out:** "owner to playtest" lines, builder's choices, "consider", "maybe later", flaky tests (they go in `specs/quality.md`, "Flaky tests", after an investigation), anything this task should have finished, and anything already done (check the code before writing a line, and delete stale ones you find).

If an agent's task leaves something unfinished, that is a TODO for the next agent (`BACKLOG.md`, under the project, "Agent work"), not a question for the owner.

## Builder's choices in specs

A spec may list the choices a builder made that a player would notice, so the owner can find them when playing. Keep it to that: one line each, under "Builder's choices", in the part of the spec it belongs to. A choice the owner has played with and not objected to is just the spec: drop the "(builder)" mark when you next edit that section.
