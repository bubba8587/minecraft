---
name: build-feature
description: Build a new feature, mechanic, mob, item, block, structure or whole mod in this repo, from the owner's idea to something they can play. Use when the owner describes something new to add, or asks for a new mod, datapack or resource pack.
---

# From idea to playable

1. **Read the ground:** the project's spec (`specs/`), `docs/glossary.md` for its words, `specs/vanilla-subsystems.md`, and the relevant `docs/knowledge/` notes (index: `docs/knowledge/README.md`). Check names against the decompiled source (`./gradlew :<mod>:genSources && python3 tools/mcsrc.py`, then grep `build/mcsrc/`): memory of older Minecraft versions is wrong more often than right.
2. **Prior art** (B9): `python3 tools/prior-art.py "<idea>"` and a GitHub search (`specs/prior-art.md`). If a mod or library already does most of it, tell the owner what ours would add before building.
3. **Fewer new blocks** (B15): items, existing-block variants and display entities first (`docs/knowledge/no-new-blocks/README.md`); a new block needs a reason told to the owner first.
4. **Write the spec section first:** what the player sees, the numbers (in a `*Tuning` class), and for any mob its player-action table (`specs/mob-behavior.md`). Decide the details yourself (`docs/process/deciding.md`); batch the questions only the owner can answer into one message, each with your recommended default, and keep building with the defaults.
5. **Build**, vanilla systems first, shared helpers where they exist (`gradle/shared-main/`).
   - **A screen or recipe viewer page:** the player-action table covers it too (search, tabs, a narrow window, fill vs ghost slots, armor and offhand left alone); text through lang keys, never `Component.literal`; a client part that clicks the widgets, not only opens the screen; JEI and EMI each alone and both together (no doubled pages), EMI files under `assets/emi/` (`specs/compat.md`).
6. **Verify with the fastest tool for each question** (`specs/quality.md`, "Which test"): unit tests for maths, a report for numbers next to vanilla's (the `tune-numbers` skill), one core smoke test per mechanic, milestone tests or written objectives for the rest, one client part for anything visible (the `look` skill). `python3 tools/vanilla-lint.py --check`, `python3 tools/texcheck.py` for textures (16x and 32x, B16), and a row in `docs/art-todo.md` for each agent-made asset.
7. **Hand over** with the `wrap-up` skill: what the owner can now do in game, the key numbers next to vanilla's, the choices you made that a player would notice (one line each), and the questions you still need answered with their defaults.
