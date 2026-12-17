<!-- dte:B22 -->
# The grand strings, and the gaps between them (2026-12-07)

A high-level read of all eight mods as one set (B22 oneModSet): the threads that already run through several mods, and the places where a thread stops short.

**Owner, 2026-12-07: "none of those string ideas".** The design ideas below (A runes as words, B Wanderite as explorer currency, C light table, D in-game teaching, E per-player payouts, F trophy loop) are declined: don't propose them again. Only the tooling gaps G (playtest mirror) and H (tick budget) are being built.

## The strings

1. **The dark is alive, and sound and light are how you deal with it.** Sleeping undead hear game events (sneaking, wool), watcher creepers startle, drowned lurk and sink when stared at, nest spiders drop, Fabricators keep a Warden. Light calms sleepers, fire is a weak ward, a lit fire quiets a camp, bells wake. The Glimmer settles light; Warding totems and statues hold mobs out.
2. **Exploration pays in clues, not just loot.** Cartographers sell maps to camps, graveyards and Fabricators; relic map shreds become relic maps to rune-locked vaults; the Totem of Seeking points the way; Wanderings puts small puzzles everywhere and pays Wanderite; wandering visitors arrive at trader posts.
3. **The beacon is home base.** One item slot takes gems, totems (Warding, Gathering, North Wind, Beginning), the Fabricator Heart; statues are the small, local version.
4. **An old written language.** The Chisel carves the enchanting table's runes; rune panels open relic vaults; Wanderings rune patterns sit in caves; lit runes send enchanting glyphs to the vault.
5. **Getting around is a toy.** Glider, ropes and swinging vines, North Wind boosts, geyser lifts, the Tether Golem, Phasing.
6. **Slower, richer resources.** Reworked Mining's plateau, rare finds in stone, gems from brewing, lava fishing, stone generators, quartz gear, Wanderite.
7. **The soul-fire Nether.** Soulfire burning, Soulfire Lava, the Wither Captain, Soulfire Blazes, the Boss Piglin and Nether outposts.

## Gaps worth plucking

**A. The runes don't say anything yet.** The 26 runes are the Standard Galactic letters a-z (`specs/totems-artifacts/chisel.md`). Rune codes on relic panels and Wanderings patterns could spell short real words (a vault's name, "open", "deep"), so a player who learns the alphabet can read the world, and a relic map's code becomes a word to carve. Crypts, Fabricators and vault walls could carry a few carved words as lore. Pluck: make relic panel codes words from a small list; keep puzzles solvable without knowing the alphabet. *(Design: owner's call.)*

**B. Wanderite flows one way.** It is earned only from puzzle sites and spent only at the visitors' trade tier. Discovery items elsewhere still cost emeralds (cartographer maps to camps, graveyards, Fabricators, relic shreds). Pluck: let Wanderite buy the set's own discovery items (a relic shred, a camp or crypt map at the Explorer), so puzzles feed the exploration loop instead of a side shop. *(Design.)*

**C. Light means different things to different mobs.** Sleepers calm in light, camps quiet with a lit fire, watchers come at night, the Glimmer makes light. Whether a Glimmer's light, a lantern or a Soulfire glow counts for each of these is decided mob by mob. Pluck: one written "light table" (like the noise table) saying what each light does to each dark-dweller, then make the code match it; likely finds small inconsistencies, no new features. *(Mostly technical; any change in behaviour goes to the owner.)*

**D. No in-game way to learn the systems.** Noise meters, statues, the Chisel, rune panels, gem sockets, rope swinging are explained in player-docs, outside the game. Advancement descriptions carry some of it. Pluck: make each mod's first advancements a short guided path (do X, see Y), and check every non-obvious mechanic has a tooltip or advancement that names it. *(Copy: owner's call on tone.)*

**E. Multiplayer is untested and some rules assume one player.** Wanderings sites pay once for the whole world (first player takes it); camps reset daily for everyone; per-player features (watchers, Fabricator debuffs, Seeking, Keeping) haven't been run with two players (BACKLOG, Repo). Pluck: the two-player dedicated-server smoke test already in the backlog, then decide per feature whether it's per player. *(Test first: technical. Per-player payout: design.)*

**F. Endgame rewards don't point anywhere.** The Fabricator ("why challenge it" is parked), Wither Captain, Boss Piglin and deep-sea fortresses each drop their own thing, but nothing asks for those things together. Pluck: one late recipe or beacon use that needs a trophy from each (a Captain's Helm shard, a Fabricator Heart, a fortress find), so the big fights form a loop. *(Design.)*

**G. The playtest loop has no mirror.** Today's longest detour (Cristel Lib) came from not being able to see the owner's world. Pluck: a `tools/probe.py --seed --pos --facing --mods <list>` that rebuilds the owner's world with their mod list and returns a screenshot plus every structure and site near that spot. *(Technical: built as `tools/probe.py`, specs/quality.md "Which test".)*

**H. No tick budget.** Two lag spikes today were vanilla's first-pickup cost made worse by our code stacking work on the same tick. Pluck: a "busy scene" report with every mod loaded (a camp at night, sleepers, a Fabricator, golems working) that prints server ms per tick, and a milestone check that fails on a spike over a set budget. *(Technical: build it.)*

