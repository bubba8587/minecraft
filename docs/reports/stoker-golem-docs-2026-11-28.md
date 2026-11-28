# Stoker Golem: builder's docs report (2026-11-28)

For the orchestrator / docs agent to merge into `specs/world-tweaks.md` ("Stoker Golem"), `specs/vanilla-subsystems.md` and the player vault, then delete. Governing leaf: C8.

## Player-facing (player-docs, World Tweaks page)

- **Build:** a carved pumpkin or jack o'lantern on one **chiseled polished blackstone**. No new blocks.
- **What it does:** it works the furnaces, smokers and blast furnaces within about 32 blocks across (8 up and down), fed from the chests near it (chests, trapped chests and copper chests).
  - Everything cookable in those chests gets cooked. Anything that isn't cookable but burns is fuel (coal, charcoal, blaze rods, lava buckets, planks, sticks...). **Logs are cooked into charcoal, never burned.**
  - Food goes to a smoker and ores and armour to a blast furnace when one is free, otherwise to a plain furnace.
  - It only fuels a furnace that has something to cook, and only about as much fuel as that batch needs.
  - Finished items go into a chest (one already holding that item first, else any chest with room). Empty buckets left by lava fuel are put away too.
  - Cooked items that can be cooked again are cooked again (cobblestone → stone → smooth stone). To keep something out of the loop, pull it out of the chest with a hopper.
  - It carries up to 16 items at a time, like the copper golem, and opens chest lids while it works them.
- **Looks:** a stocky blackstone golem. While it's working (and for 30 seconds after it last fed or emptied a furnace) its furnace belly and eyes glow and it puffs a little smoke. Poses: shovelling into a furnace, digging in a chest, arms out in front carrying, a slow breath when idle.
- **Drops:** nothing (it drops whatever it was carrying).
- Fire immune. 20 health. Spawn egg in the Spawn Eggs tab.

## Spec facts (specs/world-tweaks.md, "Stoker Golem", as built)

- Entity `bubbas_world_tweaks:stoker_golem`, `golem.stoker.StokerGolem` (an `AbstractGolem`, goal-based). Hitbox 0.8 × 1.4, eyes at 1.05 (set by the art pass to fit the walking-furnace model; copper golem is 0.49 × 0.98). Movement 0.2, step height 1, 20 health, knockback resistance 0.4, fire immune.
- Registration and the build pattern: `golem.stoker.StokerGolems`; pumpkin hook `mixin/CarvedPumpkinStokerGolemMixin` (same hook as the Amethyst Golem). Spawn egg after the Amethyst Golem's in the Spawn Eggs tab.
- **The work loop** (`golem.stoker.StokerWork`, recipes in `StokerCooking`):
  - When it has no trip and its look cooldown is up, it scans the block entities in the loaded chunks around it (the copper golem's way: `ChunkPos.rangeClosed` over `getBlockEntities()`), keeps chests (`ChestBlockEntity`, unlocked, not blocked) and furnaces (`AbstractFurnaceBlockEntity`), nearest first, and picks one trip in this order:
    1. **Empty a furnace** whose output slot has items and whose input is empty, or whose output reached 8 (or is full); also takes a non-fuel item left in the fuel slot (an empty bucket). Output always goes to a chest.
    2. **Fuel a furnace** that is short: burn ticks still needed = input count × cook time − cook progress, minus the flame left and the fuel already in the slot. It brings ceil(short / burn time of the fuel) pieces (max 16) of a fuel stack that fits the fuel slot.
    3. **Load a furnace** with a cooking input from a chest (max 16, as many as fit).
  - Holding something when it plans: a cooking input goes to a furnace that takes it, fuel goes to a furnace short of fuel, anything else to a chest.
  - **Input or fuel:** an item is input if any furnace type here has a recipe for it; it is fuel only if it is not cookable and has the `cooking_fuel` data component (26.3's fuel; there is no `FuelValues` any more). Burn time comes from the furnace's own `getBurnDuration` (accessor `mixin/AbstractFurnaceStokerAccessor`).
  - **Routing:** among furnaces whose recipe type cooks the item and whose input slot is empty or holds the same item with room: smokers and blast furnaces first, then an empty input slot, then the nearest. So a busy smoker sends the next food to a plain furnace.
  - **Loop rule:** output always goes to a chest, and everything cookable in a chest is input, so chains run to their end (cobblestone → stone → smooth stone). An item whose cooking chain comes back to itself (followed up to 8 steps) is never taken as input. Inputs take turns: after loading an item, the next load prefers a different cookable item when there is one, so a steady feed of one item can't starve the rest.
  - **Cooldowns:** after a finished trip it plans the next at once; with nothing to do it looks again after 140 ticks (vanilla's transport cooldown), or 40 while a furnace near it is burning. A place it can't path to is skipped for 6000 ticks (vanilla's memory time); a trip gives up after 600 ticks.
  - **At a container:** it walks until within 1 block of it (vanilla's transport reach), stops, faces it and works 20 ticks, then items move. Chest lids open and close with `Container.startOpen/stopOpen` and the golem as `ContainerUser`, as the copper golem does. Furnace XP stays in the furnace for the next player who takes from it (as with hoppers).
- **Visual state:** synced `lit` flag (worked a furnace — load, fuel or empty — in the last 600 ticks) and `action` byte (none / stoking at a furnace / rummaging at a chest). Client blends: stoking, rummaging, glow. Glow layer: `LivingEntityEmissiveLayer` with `RenderTypes::eyes` and the glow texture, alpha = glow blend. Held items render with `ItemInHandLayer` between its hands. Poses in `client/golem/stoker/StokerGolemAnimations`.
- Tuning: `WorldTweaksTuning.STOKER_*` (search radius 32/8, carry 16, work 20 ticks, cooldowns 140/40, lit 600, output batch 8, unreachable 6000, trip 600, chain depth 8).

### Not vanilla, and why (for specs/vanilla-subsystems.md "Exceptions" and the World Tweaks spec)

- **`TransportItemsBetweenContainers` is not reused as a behavior.** Its target scan only accepts `ChestBlockEntity`, and its pickup/drop rules (first stack, any chest with a match or empty) are private and fixed, so it can't take from chests and put into furnace slots. The Stoker reuses its pieces instead: the same chunk block-entity scan, `TransportItemTarget.tryCreatePossibleTarget` (double chests), `ChestBlock.isChestBlockedAt`, the locked check, the 140-tick idle cooldown, the 6000-tick unreachable memory, the 16-item carry, the reach distance, and the copper golem's chest-lid `ContainerUser` handling.
- **Goals instead of a Brain.** One goal does the trip; simpler than a brain with one activity and matches the Amethyst Golem.
- **It reads chest and furnace contents from where it stands** instead of visiting chests one by one like the copper golem. It needs to know what's cookable and what each furnace needs before choosing a trip; visiting blind would mean many wasted trips.

## Milestone test objectives (for the spec's list)

Core tests (in `BubbasWorldTweaksCoreGameTest`, helpers in `StokerGolemGameTest`): `pumpkinOnBlackstoneBuildsAStoker`, `stokerSmeltsIronChestToChest` (raw iron + coal → ingot back in the chest, chest closed after), `stokerLogBecomesCharcoal` (logs only: loaded to cook, no fire; coal added: 2 charcoal in the chest; a log never in the fuel slot), `stokerFoodGoesToSmoker` (beef goes to a smoker though a plain furnace is nearer).

Milestone objectives, no test yet:
- Ores go to a blast furnace when one is free; a busy smoker sends the next food to a plain furnace.
- Inputs take turns: with cobblestone and raw iron in the chest and one furnace, the second load is iron.
- Cobblestone ends as smooth stone after two passes; an item whose recipe cooks back into itself (test datapack recipe) is never taken.
- Fuel amount: 16 raw iron get 2 coal, not 16; a furnace with no input gets no fuel.
- A lava bucket fuels a furnace and the empty bucket ends up in a chest.
- A full chest: output goes to another chest; with no room anywhere it keeps holding and retries.
- An unreachable chest is skipped and the golem works the reachable ones.
- Killing it drops what it carries and nothing else.
- Client (`-PclientTests=stoker`): placeholder art renders and faces the camera; the glow shows only while lit; the carried stack sits between its hands; walking to a furnace carrying and loading it.

## Builder's choices (owner may change)

- Build block: chiseled polished blackstone (as in the spec). Jack o'lantern also works (vanilla's pumpkin rule).
- Chests it uses: chests, trapped chests and copper chests (all `ChestBlockEntity`); not barrels. Copper golems and stokers can share chests: a copper golem can sort a stoker's output out of a copper chest.
- 20 health, fire immune, knockback resistance 0.4; iron golem hurt/death sounds, basalt steps; `furnace fire crackle` when it feeds a furnace, copper golem item get/drop sounds at chests.
- Furnaces still cooking are only emptied once 8 items are waiting, so it doesn't run back for every single ingot.

## Art (art-todo)

My textures are placeholders (`stoker_golem.png`, `stoker_golem_glow.png`, `stoker_golem_spawn_egg.png`, 16x and 32x); the Stoker art agent replaces them and the model geometry and owns the `docs/art-todo.md` rows. Model contract kept: root > body > (head, left_arm, right_arm, belly), root > left_leg, right_leg; `belly` is the furnace mouth. `translateToHand` lives in `StokerGolemAnimations` so the art agent's geometry doesn't need to carry it (adjust the hand offset there if the arms change length).

## CLAUDE.md

Add `stoker` to the World Tweaks client test part names when the docs pass lists them.
