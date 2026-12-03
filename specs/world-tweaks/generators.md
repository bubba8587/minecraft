<!-- dte:C8,B15 -->
# World Tweaks: stone generators (owner's design)

Part of the [Bubba's World Tweaks spec](README.md).

Vanilla's basalt generator, extended: the block lava forms when it meets water or blue ice depends on the block under it (the floor) or the dimension, so stone that is otherwise non-renewable comes from a generator (owner, 2026-11-30). Trades and barters don't count as renewable (owner, 2026-11-24; `specs/extra-recipes.md`), so soul sand gets a generator although piglins barter it. Vanilla's generators are unchanged on any floor not listed. No new blocks (B15).

## Rules

The floor is the block under the spot where the new block forms.

| Fluids | Vanilla makes | Condition | Makes instead |
|---|---|---|---|
| flowing lava + water | cobblestone | bedrock floor | cobbled deepslate |
| flowing lava + water | cobblestone | in the End | end stone |
| lava flowing down into water | stone | bedrock floor | deepslate |
| lava flowing down into water | stone | in the End | end stone |
| lava + blue ice | basalt (soul soil floor only) | soul soil floor | basalt (vanilla) |
| lava + blue ice | nothing | magma block floor | blackstone |
| lava + blue ice | nothing | any other floor | netherrack |
| Soulfire Lava + blue ice | nothing | soul sand floor | soul sand |
| Soulfire Lava + blue ice | nothing | any other floor | soul soil |

- Bedrock wins over the End (bedrock in the End is only in the exit portal and gateways).
- Soulfire Lava's rules live in [Soulfire Lava](soulfire-lava.md) (`SoulfireLavaBlock`): blue ice turns the Soulfire Lava itself (source or flowing) into soul sand or soul soil.
- Crying Obsidian generation moved to [Soulfire Lava](soulfire-lava.md): regular lava meeting a Soulfire Lava source forms Crying Obsidian, Soulfire Lava meeting a regular lava source forms Obsidian, and flowing + flowing forms Magma Block.
- Blue ice reacts like vanilla's basalt rule, with a lava source or flowing lava. A build where lava touches blue ice now makes netherrack.
- Lava + water never works in the Nether (water evaporates); the blue-ice generators work in every dimension.

## How it's built

- `generator/StoneGenerators`: the rule table (`forFloor`), and `replace` (reads the floor and the dimension).
- `LiquidBlockGeneratorMixin`: in `LiquidBlock.shouldSpreadLiquid`, the soul soil check reads true, so the blue-ice branch runs over any floor; both `setBlockAndUpdate` calls (water branch, blue-ice branch) place `StoneGenerators.replace`.
- `LavaFluidGeneratorMixin`: the same for `LavaFluid.spreadTo` (lava flowing down into water).
- **Not vanilla, and why:** vanilla's fluid interactions are hardcoded in those two methods and Fabric API has no fluid-interaction registry, so the mod wraps vanilla's own calls rather than adding a system beside them. Prior art on Modrinth (2026-11-30: Deepslate Generator, Cobblestone Generator Tweak) has no 26.3 build.

## Tests

- Core: `bedrockGeneratorMakesCobbledDeepslate`.
- Milestone `StoneGeneratorGameTest`: every row of the table, vanilla unchanged on other floors (cobblestone, obsidian, stone, basalt), packed ice does nothing, and the End rules through `forFloor` (game tests run in the Overworld).
- Test world: a row per generator in the Showcase, x 40..45, z 96..106 ([layout](../testworld/layout.md)); the tour's `showcase` part mines each slot and checks what forms ([screenshots](../testworld/screenshots.md)).
