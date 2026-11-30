<!-- dte:C1,B17,B18,B19,D2 -->
# Reworked Mobs: endermen (spec)

**Status: built.** Caretakers, cairns (seven forms), cairn spawning, the vigil, trading at cairns, sneak + middle-click placing, and the ripple and pulse for Totems & Artifacts.

Endermen are the world's **caretakers and builders** (owner's design): they put the land back toward how it first generated, and they build enderman cairns out of End blocks, spawning at the cairns instead of at random.

## Design rules (owner)

The owner's design applies to every part and lives in [design.md](design.md): the two jobs, the target world (natural terrain plus every cairn, fixed at worldgen and never stored), the cairn look, cairns as their home (D2), and the owner's E1-E4 answers (what they touch, protection, shutting a nexus down, hostility). Its builder's interpretation is in [numbers and builder's choices](numbers-and-choices.md).

## Parts

- [The owner's design](design.md).
- [How it's built](how-its-built.md): caretaker endermen, the target world (`TargetWorld`, `TerrainOracle`, `TerrainKinds`), leaving builds alone, jobs, commands, cost.
- [The caretaker's mind](minds.md): its states on `Phases`, the player-action table, can't-get-there, not vanilla and why.
- [Cairn sites, designs and forms](cairns.md): where sites are, what a design holds, the worldgen stub, the seven forms.
- [Spawning, builders and fillers](spawning.md): the growth-paced spawn rule, home cairns, setting blocks down, fillers for holes.
- [Vigil, pearls, particles, hostility, wards](vigil-and-hostility.md).
- [Cairn gifts, the ripple and the pulse](ripple-and-pulse.md): Reworked Mobs' half of the Totems of the Beginning and the End.
- [Trading at cairns](trading.md): the trade pad, the stare and the answer table.
- [Numbers and builder's choices](numbers-and-choices.md).
- [Milestone test objectives](tests.md).

## Test world station

"Cairns and endermen" (`specs/testworld/layout.md`): three finished cairns from fixed seeds, a yard with an unfinished cairn and its `cairn builders` builders, and a repair corner. In the test world the builders finished the trunk within 40 s.

## Open

- Owner to playtest the numbers (all in `EndermanTuning`), the cairn pace and the vigil refill.
- Owner to review the builder's choices (1-13, cairn forms 1-4); in particular whether builders' carried End blocks should vanish on death (choice 13) and whether canopy cairns are too slow to finish (forms choice 2).
- Trading at cairns (builder's choices to review): the answer table, the pad's look (purpur plinth with end stone brick slabs), the 2-4 s stare and the 4-10 s return, the 16-block "nobody near" range, and existing finished cairns counting as unfinished until their pad is built.
- **E1 versus "leave builds alone":** the owner's E1 answer says unnatural blocks (planks, glass, bricks) are touched at a small chance. Since caretakers were made to leave builds alone, they never take planks, glass or bricks outside a cairn's footprint; only the few unnatural blocks in `caretaker_liftable` (TNT, carved pumpkins, Nether stone, nylium) get the 5 % chance. Owner to confirm this is the intended end state.

## Milestone test objectives

In [tests.md](tests.md): core, `EndermanGameTest`, `EndermanMindsGameTest`, `EndermanTotemsGameTest`, `CairnTradeGameTest`, client parts, and objectives not yet tested.
