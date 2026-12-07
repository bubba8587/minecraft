---
name: wrap-up
description: Finish a task or session in this repo: reconcile docs with what landed, prune the backlog, run the checks, commit and push, clean worktrees, and write the owner a plain-language summary. Use at the end of every task that changed code or docs, and before ending a session.
---

# Wrap up

1. **Docs say what stands now** (reconcile, don't append): update the spec section the change touched (how it works now, numbers from reports, no history paragraphs: history is git); merge any `docs/reports/*.md` into its spec and delete the report; player-facing changes go on the project's page in `player-docs/` (B11).
2. **Backlog:** delete the lines this work landed and any stale line you noticed (check against the code). Add only what `docs/process/deciding.md` allows: parked owner ideas, blocked work, out-of-scope bugs with a reason, questions for the owner with a default. Never "owner to playtest".
3. **Checks:**
   - `python3 tools/docs-check.py` (dead links and anchors, the docs index, CLAUDE.md's budget)
   - `python3 tools/vanilla-lint.py --check`
   - `python3 tools/texcheck.py` if textures changed
   - `python3 tools/recipe-unlocks.py --check` if recipes changed (a new recipe needs its gate in `tools/recipe-unlocks.json`; CI fails without it)
   - `DTE_RING=B python3 tools/dte.py validate --as B` (subagents: `--as C`)
   - the build and tests for what you touched (`./gradlew :<mod>:build`)
4. **Commit and push** on `develop` (CLAUDE.md, Branch model): message says what changed for players and which leaf governs it. Unfinished snapshot commits carry the skip-CI marker; finished work never does. In worktree batches: merge, verify, push from the main checkout, then `git worktree remove`, `git branch -d`, `git worktree prune`, and check `git worktree list`.
5. **Tell the owner,** plainly, no code terms: what they can now do or see in game; the key numbers next to vanilla's; the choices you made that they'd notice (one line each); anything still open, each with your recommended default; and a one-line speed note if a build or test step got faster or slower.
