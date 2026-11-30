<!-- dte:A2 -->
# Parallel agents: worktrees, merging, docs reports

How several agents build at once without colliding. A solo session needs none of this.

- **Parallel builders work in their own git worktrees (owner's instruction).** When more than one agent builds at a time, each gets an isolated worktree (the Agent tool's `isolation: "worktree"`), commits there, and the orchestrator merges finished branches into the main checkout, verifies, then pushes and installs from the main checkout only.
- Worktrees don't contain gitignored folders: read the decompiled Minecraft source from the main checkout's `build/mcsrc/`, and never run the install script or the test world build from a worktree.
- **Clean up (owner):** once a worktree's branch is merged (or abandoned), remove the worktree and delete its branch (`git worktree remove <path>`, `git branch -d <branch>`, `git worktree prune`); worktrees hold full build folders and fill the disk otherwise. Check `git worktree list` at the end of each batch.
- **Builders build; docs are merged separately (owner's instruction).** A builder agent doesn't spend time on live player docs or spec prose: it writes what the docs need (player-facing changes, spec facts, numbers, owner decisions, its own choices) into `docs/reports/<project>-docs-<date>.md` and commits that. The orchestrator or a docs agent merges reports into `specs/` and `player-docs/`, then deletes merged reports (`tools/docs-check.py --sizes` lists reports older than three days).
- Exceptions a builder does write itself: API contracts other builders need, `covers:` lines, generated data and reports (`tools/report.py` blocks, `tools/gem-balance.py` output), and the one table of `specs/mob-behavior.md` a mind it moved onto `Phases` belongs in.
- **Subagents never push**; the orchestrator does after checking. Subagents work at DTE ring C or deeper (`python3 tools/dte.py brief C`).
- **Builds:** the cloud container has 4 cores and 15 GB; two Gradle builds with game tests at once is the most it takes well. Split work so builders touch different mods or different files of one mod.
