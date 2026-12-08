<!-- dte:C8,B15,B17 -->
# World Tweaks: Stoker Golem (built)

Part of the [Bubba's World Tweaks spec](README.md).

A walking furnace that works the furnaces, smokers and blast furnaces near it from nearby chests, the way the copper golem sorts chests.

**Design (owner):**

- **Built (a tough black block):** a carved pumpkin (or jack o'lantern) on **chiseled polished blackstone** (builder's pick from the owner's list).
- **As simple as possible:** it cooks everything cookable. Fuel is only what can't be cooked (coal, charcoal, blaze rods, lava buckets, planks, sticks...). Logs are cooked into charcoal, never burned. Players keep items out of the loop with hoppers.
- Each item goes to a furnace that can cook it (food to a smoker, ores to a blast furnace, else a furnace); finished output goes to a chest.
- **Look:** variant B, "the tall one with the hat": a furnace body on stubby legs, a brick chimney-stack head with slit eyes and a crown cap (owner's pick of three).

**As built:**

- Entity `bubbas_world_tweaks:stoker_golem`, `golem.stoker.StokerGolem` (`AbstractGolem`, goal-based). Hitbox 0.8 x 1.4, eyes 1.05; speed 0.2, step height 1, 20 health, knockback resistance 0.4, fire immune. Spawn egg after the Amethyst Golem's.
- Registration and build: `golem.stoker.StokerGolems`, `mixin/CarvedPumpkinStokerGolemMixin` (same hook as the Amethyst Golem), `aisle("^", "#")` on `minecraft:chiseled_polished_blackstone`.
- **Work loop** (`golem.stoker.StokerWork`, recipes in `StokerCooking`). With no trip and its cooldown up, it scans block entities in the loaded chunks round it (the copper golem's way: `ChunkPos.rangeClosed` over `getBlockEntities()`) within `STOKER_SEARCH_RADIUS` 32 / `STOKER_SEARCH_HEIGHT` 8, keeps unlocked, unblocked chests (`ChestBlockEntity`: chests, trapped and copper chests; not barrels) and furnaces (`AbstractFurnaceBlockEntity`), nearest first, and picks one trip:
  1. **Empty a furnace** whose output has items and input is empty, or whose output reached `STOKER_OUTPUT_BATCH` 8 (or is full); also takes a non-fuel item from the fuel slot (an empty bucket), and an input this furnace type will never cook (dirt put in by hand, beef in a blast furnace, Synthetic Diamond Ore), which would otherwise block it forever; one that cooks elsewhere is loaded there from the chest later. Output always goes to a chest (one holding that item first, else any with room).
  2. **Fuel a furnace** that is short: burn ticks needed = input count x cook time - progress, minus the flame left and the fuel in the slot; brings ceil(short / burn time) pieces (max 16) of a fuel that fits.
  3. **Load a furnace** with a cooking input from a chest (max `STOKER_CARRY` 16).
  4. **Deposit (owner: deposit results):** with nothing above to do, it empties any furnace's finished output into a chest, even short of a batch.
  - Already holding something: input goes to a furnace that takes it, fuel to one short of fuel, anything else to a chest.
- **Stays put (owner: hang around more):** its home (vanilla `Mob.setHomeTo`, saved with the entity) is where it was built, then the furnace it last worked, radius `STOKER_HOME_RADIUS` 6. Strolling (`WaterAvoidingRandomStrollGoal`, speed 0.6) stays inside it and `MoveTowardsRestrictionGoal` walks it back; work trips aren't limited. Leashing uses vanilla's own home; after unleashing it takes its spot as home.
- **Input or fuel:** input if any furnace type here has a recipe for it, asked the furnace's own way (`RecipeManager.getRecipeFor` with the stack itself, so components count and any mod's refusal is honoured: Extra Recipes' Synthetic Diamond Ore is never loaded while natural Deepslate Diamond Ore is). The answer is cached per item plus components (`StokerCooking`), cleared on datapack reload and server stop; fuel only if not cookable and it has the `cooking_fuel` component (26.3's fuel; no `FuelValues`). Burn time from the furnace's own `getBurnDuration` (`mixin/AbstractFurnaceStokerAccessor`).
- **Routing:** furnaces whose recipe type cooks the item and whose input is empty or the same item with room: smokers and blast furnaces first, then an empty input, then nearest. A busy smoker sends the next food to a plain furnace.
- **Loop rule:** output goes to a chest and everything cookable there is input, so chains run to the end (cobblestone, stone, smooth stone). An item whose chain comes back to itself (followed `STOKER_CHAIN_DEPTH` 8 steps) is never input. Inputs take turns: after loading one item it prefers a different cookable item next.
- **Cooldowns:** next plan at once after a finished trip (or after giving one up); with nothing to do it looks again after `STOKER_IDLE_COOLDOWN` 140 (vanilla's transport cooldown), or `STOKER_BUSY_COOLDOWN` 40 while a nearby furnace burns.
- **Can't get there** (`Attempts`): a place it can't path to `STOKER_PATH_TRIES` 1 time (vanilla's transport gives up at the first) is skipped for `STOKER_UNREACHABLE_TICKS` 6000 (vanilla's memory time); so is one whose trip runs past `STOKER_TRIP_TICKS` 600.
- **Its target gone** (broken, moved, locked, its chunk unloaded, or a chest blocked by a block or cat on the lid, as vanilla's transport re-checks): checked every tick on the way and while working; it gives up at once. **Giving up:** it stops, looks at the spot `STOKER_GIVE_UP_TICKS` 15 with the copper golem's "no item" sound, then plans again; what it holds it keeps, and the next plan routes it (a furnace that takes it, else a chest).
- **At a container:** walks to within 1 block (vanilla's transport reach), faces it, works `STOKER_WORK_TICKS` 20, then items move. Chest lids open and close via `Container.startOpen/stopOpen` with the golem as `ContainerUser` (the copper golem's way). Furnace XP stays in the furnace for the next player (as with hoppers).
- **Sounds:** iron golem hurt and death, basalt steps, furnace fire crackle when it feeds a furnace, copper golem item get/drop at chests.
- **Visual state:** synced `lit` (worked a furnace in the last `STOKER_LIT_TICKS` 600) and `action` (none / stoking / rummaging). Glow layer `LivingEntityEmissiveLayer` with `RenderTypes::eyes`, alpha = glow blend; the door bars are real holes over a painted firebox, so the base layer stays cutout. Smoke from the crown's flue (1.4 above the feet) while lit. Held items sit upright between both hands at 0.85 scale (`translateToHand` in `StokerGolemAnimations`). Walk: the copper golem's strength and pace (walk speed x 2.5, capped at 1; a 0.8 s step cycle): legs swing 0.95 rad, arms 1.1, body twists and rolls, head counter-rolls. The furnace door sits 0.1 px off the body face so they don't z-fight. Poses: carry (arms out), stoke (door `belly.xRot` 1.4, lying open, small lean), rummage, idle breath.
- **Model** (`client/golem/stoker/StokerGolemModel`): `root` > `body` (12x10x10 furnace) > `head` (6x7x6 chimney stack) > `chimney` (8x2x8 crown cap), `belly` (door, bottom hinge), arms; `root` > legs. 22 px tall. Texture 64x64 (32x 128x128), generator `tools-local/make_stoker_golem_textures.py`; polished blackstone, gilded blackstone gold, furnace fire colours.
- Drops what it carries, nothing else. Tuning: `WorldTweaksTuning.STOKER_*`.
- **Not vanilla** (also in `specs/vanilla-subsystems.md`): `TransportItemsBetweenContainers` isn't reused as a behavior (its target scan only takes `ChestBlockEntity` and its pickup and drop rules are private and fixed, so it can't fill furnace slots); the Stoker reuses its pieces instead (chunk block-entity scan, `TransportItemTarget.tryCreatePossibleTarget`, `ChestBlock.isChestBlockedAt`, the lock check, its cooldown, memory time, carry size, reach and lid handling). Goals instead of a Brain (one activity; matches the Amethyst Golem). It reads chest and furnace contents from where it stands instead of visiting chests blind, since it must know what's cookable and what each furnace needs before choosing a trip.

## Mind

`StokerGolem`'s states are a `Phases` (`specs/mob-behavior.md`); `StokerWork` picks trips and moves items, `StokeGoal` only holds the body while a trip runs. It works for players and doesn't watch them.

| State | Breaks, moves or locks a chest or furnace it's using | Walls in it or its target | Leashes or boats it | Hits or shoots it | Its chunk unloads | Anything else (walks away, stands by, sneaks, hides, creative or spectator, a second player, day or night, dies or logs out, takes items from its chests) |
|---|---|---|---|---|---|---|
| IDLE | its next scan sees the site as it is | rests; a place it can't reach is skipped | HELD | STARTLED | saved; plans when loaded | nothing; each plan reads the chests as they are |
| GOING | checked every tick: GIVING_UP, keeps what it holds | a path that can't reach: place skipped, GIVING_UP; 30 s limit: place skipped, GIVING_UP | HELD, trip dropped, keeps its stack | STARTLED, trip dropped | the target's: GIVING_UP; its own: saved without the trip, plans again | nothing; it takes what's left at the chest |
| WORKING | checked every tick: GIVING_UP, lid shut | carries on (it's there); pushed out of reach: GOING | HELD, lid shut | STARTLED, lid shut | as GOING | nothing |
| GIVING_UP | stands and looks, then plans | stands and looks, then plans | HELD | STARTLED | saved; plans when loaded | nothing |
| STARTLED | runs, then plans again | runs, then plans again | runs on the lead, then HELD | keeps running (the 3 s don't restart) | saved; ends at its limit | nothing |
| HELD | re-planned once let go | re-planned once let go | let go: IDLE, plans at once | STARTLED (runs on the lead), then HELD | saved with the lead | nothing |

Per state (limit and fallback, beat, what it re-checks):

- **IDLE**: open-ended (strolls by its home until it looks for work again). No beat. Plans when its cooldown is up.
- **GOING**: `STOKER_TRIP_TICKS` 600, then IDLE (the place skipped, then GIVING_UP). No beat. Every tick: lead or boat, its target still there; its path every 20 ticks (`Attempts`).
- **WORKING**: twice `STOKER_WORK_TICKS` (40), then IDLE; the items move at 20. No beat (the work itself is the pause between trips). Every tick: target there, still in reach.
- **GIVING_UP**: `STOKER_GIVE_UP_TICKS` 15, then IDLE and plans at once. Beat 15 (the whole state): stops and looks at the spot.
- **STARTLED** (anything in vanilla's `panic_causes` tag; fire can't hurt it): `GOLEM_STARTLED_TICKS` 60, then IDLE and plans at once. Beat 8: stops and looks at the attacker; then vanilla's `PanicGoal` at the copper golem's speed (1.5).
- **HELD** (on a lead or riding): open-ended (a player is moving it). Every tick: let go, then IDLE.
