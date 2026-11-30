<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: the /gems command

Part of the [Bubba's Infused Gems spec](README.md).

**`/gems [player]`** (`registry/ModCommands`): everyone for themselves; `[player]` for gamemasters.

- Header `Gems on <player>:`, then one short line per effect (owner): the effect's name, its in-game values at their current precision, and its strength in brackets as a share of its best (worn: the effect's perfect set; hits: the cap; drawbacks: the drawback cap). E.g. `Speed +26.2% (69%)`, `Strength +1.97 damage (34%)`, `Turtle Master -72.0% damage, -81.0% speed (100%)`.
- Drawbacks: the same line in red, no extra words.
- Then `Target, on hit:` and the held weapon's per-hit plan (`Poison 1.15 HP/s for 5.5 s (48%)`).
- Sent as system messages, so it shows with `send_command_feedback` off.
- Gem tooltips show no brackets: exact percentages only on advanced tooltips ([tooltips](items-and-data.md#tooltips-owner-2026-11-25)).

**`/gems kit <effect> [material] [power]`** (owner, for testing; permission level 2):

- A full armor set (netherite unless named: leather, chainmail, copper, iron, gold, diamond, netherite) with 3 gems of the effect per piece, and a matching sword with 2 (leather: wooden, chainmail: stone).
- Gems are tier 3 at full strength at the Base Power level (1-6, default 6 = perfect), no extras.
- Worn armor goes back to the inventory or drops. Effect keys tab-complete.
- One feedback line, e.g. "Base Power V Invisibility set (netherite)".
