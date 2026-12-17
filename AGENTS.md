<!-- dte:A2 -->
# Agents: read CLAUDE.md first

This repo's standing orders, commands and docs map live in `CLAUDE.md`. Read it in full before any work, whichever agent or harness you are; everything in it applies to you.

The step-by-step skills live in `.claude/skills/<name>/SKILL.md`. Harnesses that don't load them on their own: read the matching one before you start.

- `build-feature`: idea to playable (new feature, mob, item, block, structure or mod)
- `fix-bug`: any bug, playtest report, flaky test or backlog line
- `mob-behavior`: design, fix or debug a mob's AI
- `tune-numbers`: change or check any gameplay number
- `look`: screenshots and contact sheets after any visible change
- `wrap-up`: the end of every task (docs, backlog, checks, commit, push)

Claude Code also runs a hook before `python3 tools/dte.py new`: other harnesses, read `docs/dte.md` first. A new feature never gets a new leaf.
