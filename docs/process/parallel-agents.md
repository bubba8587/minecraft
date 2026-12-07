<!-- dte:A2 -->
# Parallel agents: worktrees, merging, docs reports

How several agents build at once without colliding. A solo session needs none of this.

- **Parallel builders work in their own git worktrees (owner's instruction).** When more than one agent builds at a time, each gets an isolated worktree (the Agent tool's `isolation: "worktree"`), commits there, and the orchestrator merges finished branches into the main checkout, verifies, then pushes and installs from the main checkout only.
- Worktrees don't contain gitignored folders: read the decompiled Minecraft source from the main checkout's `build/mcsrc/`, and never run the install script or the test world build from a worktree.
- **Clean up (owner):** once a worktree's branch is merged (or abandoned), remove the worktree and delete its branch (`git worktree remove <path>`, `git branch -d <branch>`, `git worktree prune`); worktrees hold full build folders and fill the disk otherwise. Check `git worktree list` at the end of each batch.
- **A builder edits its own spec section in its branch** (owner, 2026-11-30, replacing the docs-report flow of 2026-11-16): code and the spec text that describes it land in one commit, and the orchestrator reviews both when merging. Player-facing changes still update the project's page in `player-docs/` with the change (B11; owner, 2026-11-30: "updating docs is usually the fast part").
- **Reports only when builders share a spec:** when several builders at once would edit the same spec file, each writes what that spec needs (player-facing changes, facts, numbers, owner decisions, its own choices) into `docs/reports/<project>-docs-<date>.md` instead, and the orchestrator merges the reports and deletes them (`tools/docs-check.py --sizes` lists reports older than three days).
- **Subagents never push**; the orchestrator does after checking. Subagents work at DTE ring C or deeper (`python3 tools/dte.py brief C`).
- **Builds:** the cloud container has 4 cores and 15 GB; two Gradle builds with game tests at once is the most it takes well. **At most 3 builder agents at a time (owner, 2026-12-07: "you'll crash your VM")**; five at once hit 13 of 15 GB and a load of 19. Queue the rest and start one when one finishes. Split work so builders touch different mods or different files of one mod.
