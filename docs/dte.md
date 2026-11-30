<!-- dte:A2 -->
# The decision tree (DTE): how this repo uses it

This repo keeps its decisions as a Decision Tree Engineering tree in `decisions/`. The tool is `python3 tools/dte.py` (`--help` lists every command). DTE's own rules are vendored in `vendor/dte/` (`PROTOCOL.md` for agents, `SPEC.md` for the format); read `PROTOCOL.md` once per session, and never edit `vendor/dte/`. This page is what this repo adds on top.

## Use the tree sparingly (the owner's standing instruction, and very important to them)

**The tree is for decisions with stakes: critical, product-direction-altering calls that must be preserved through all the tweaking around them. Everything that describes how a system works, or how something is built, is a spec.**

- Most work creates **no leaf at all**. Technical choices go in the relevant spec under `specs/` and can change whenever a better or faster way is found.
- The owner will usually say when something should be a leaf. When they haven't, the default is spec.
- The test: would flipping it change what the project *is* or *is for*, for players or for the owner? A leaf. Would it only change how the code does it? A spec, even if the choice is significant. Example from the owner: "are static undead a real block or not" totally depends on what the best, most performant code system is. Switching it is technical, so it's a spec (`specs/undead/README.md`), not a leaf.
- Don't record the owner's design bullets one leaf per bullet. A project gets one leaf for its direction (e.g. C1 reworkedMobs); its details live in its spec.
- **A new feature is never a new leaf.** Building a mob, an item, a structure or a mechanic, and every choice in its design, goes in its spec. That the owner asked for the feature is the whole authorization.
- When in doubt, write the spec and mention in chat that it could be a leaf if the owner wants it preserved.

A hook checks every `dte.py new` against this section before the leaf is made (`.claude/settings.json`).

## Rings and who holds them

- `A`: the project's goals. The owner's.
- `B`: repo-wide product calls (platform, target version, licensing, release channel, design rules the owner sets). The orchestrating agent's ring until the owner says otherwise.
- `C`: one leaf per project for its direction. Subagents work at C or deeper (`python3 tools/dte.py brief C` heads their instructions; `DTE_RING=C`).
- Deeper rings only for a project-direction call the owner wants preserved.

## Editing leaves

- **Unratified leaves may be edited freely** (owner, 2026-11-30): a leaf with an empty `ratified_by` can be reworded, corrected or repointed by an agent at its ring without asking, even when a person made it. Record a wording-only sweep with `python3 tools/dte.py editorial --by <you> --note "<what>"` (add `--authorized-by bubba8587` when the tool asks, for a human-made leaf).
- A **ratified** leaf (`ratified_by` names the owner) changes only with the owner's go-ahead for that change.

## Everyday use

- **Session start:** `python3 tools/dte.py outbox` and `python3 tools/dte.py inbox`; act on every item.
- **Cite what you build:** the first line of a file is its `dte:` citation (`// dte:C7`, `<!-- dte:C1 -->`); `python3 tools/dte.py cite <file> <ID>`. A spec's `covers:` line cites every file it matches.
- **Ask the tree:** `show <ID>`, `find <text>`, `trace <path>` (why does this file exist), `blast <ID>` (what does changing this touch).
- **A leaf that turned out to be mechanics** becomes spec text: `python3 tools/dte.py to-spec <ID> specs/<file>.md --by <you>` (a human-held leaf also needs the owner's go-ahead).
- **Finish:** `DTE_RING=B python3 tools/dte.py validate --as B` (subagents `--as C`) prints `OK`.

## Where knowledge lives

DTE's B38 commentsMigrate: the WHY of a call goes in its leaf, the HOW of a system in its spec, and code comments only label WHAT a section is. History (what was tried, what was reverted) lives in git; specs say what stands now.
