<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: lighting (dark like an ancient city, owner) and the look's builder's choices

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

**Light sources:**
- **The dripper** (the main glow above): its shroomlight glands and spine, and the crying obsidian tip (light 10) over the pad.
- **The teleporter pad** (the main glow on the deck): the lamp ring (5 of 8 lit, light 15 each) and its crying obsidian ring (light 10).
- **The paired beacons:** light 15 each (vanilla). The floor beacon lights its own corner of the deck.
- **Faint, sparse accents:**
  - roof mass shroomlight 0.3 %; none in the chains or the dripper's collar and strands;
  - small dripper tips (crying obsidian on about 20 %);
  - soul lanterns: the deck's 2 front corner posts, 1 in the office, 1 on the window ledge;
  - candles: 2 by the floor beacon, 2 by the entrance, 2 in the office;
  - the soul fire pit under the deck;
  - sculk's own faint glow.
- **Unlit:** the deck's 6 redstone lamps, the face frame's 10 lamps, and the lamp under the Warden. No lanterns hang by the face wall.

**Block light measured** (`python3 tools/report.py mobs fabricatorLight`):

<!-- report:fabricator-light -->
Block light in a freshly built zombie Ancient Fabricator (40 ticks after prepare, light settled; ancient city deck target: dark, <= 7 in the outer cavern, face wall, office and tunnel).

| Spot | Block light |
|---|---|
| pad middle | 8 |
| deck centre | 8 |
| deck back-left | 7 |
| deck front-right | 6 |
| deck front edge | 8 |
| face wall middle | 2 |
| beside the floor beacon | 14 |
| office | 6 |
| window ledge | 7 |
| under the dripper tip | 11 |
| cavern floor west | 5 |
| cavern floor east | 0 |
| tunnel | 0 |
| west terrace | 4 |
| causeway | 2 |
| intake chamber | 7 |
<!-- /report:fabricator-light -->

- The deck's middle and the pad are bright.
- The face wall, the cavern floor, the tunnel and most of the roof are 0-5, so hostile mobs could spawn in the darkest spots (vanilla needs block light 0).
- The face reads faintly from the deck and properly with a torch.
- Everything else in the secrets and lower city is unlit (unlit candles).

**Screenshots:** shots in `docs/previews/factories/` are taken **without night vision**, as in play, except those labelled `-nightvision` (detail views of dark spots). Best views: crimson streaks `fabricator-overview.png`, `fabricator-side.png`; chains `fabricator-chains.png`; sculk `fabricator-platform.png`, `fabricator-sculk-deck.png`.

## Builder's choices (look)

1. **Light:** the floor beacon's own light (15) keeps one corner of the deck bright (it's part of the paired beacon, so it stays). The face wall stays dark until a player brings light; two lit lamps at the top of its frame would make it loom out of the dark, if wanted.
2. **Dripper tip:** crying obsidian (real purple drips). Alternatives if it doesn't read: a shroomlight tip (glowing, no drip) or a sculk catalyst tip (ties it to the sculk; blooms when things die nearby).
3. **Mob types:** zombie, skeleton, creeper, spider, enderman (their faces read best). Witch, husk and stray are easy to add with the tool.
4. **The floor beacon sits off to the left of the deck** (not in front of the face), so the beam never blocks the face.
5. **The drop point is the teleporter pad:** mobs fall onto the pad and are sent from it, so the dripper hangs precisely over it and the chains curl in to it.
6. **Reinforced deepslate in the pad ring** (unbreakable, like an ancient city's portal frame). Taking over doesn't need to break it.
7. **Shriekers can't summon** (one Warden per factory, F8).
8. **Rare blocks used as decoration** that a player could mine: lodestone (1), crying obsidian, iron blocks. Fine for a dangerous structure, in the builder's view.
