<!-- dte:C8,B17 -->
# World Tweaks: Brewing Stand recipe book (built)

Part of [Bubba's World Tweaks](README.md). Player page: `player-docs/Projects/Bubba's World Tweaks/Brewing Recipe Book.md`.

The Brewing Stand screen gets vanilla's green recipe book button and a book beside the stand listing every brewing recipe the server has: vanilla potions, Infused Gems' infusions and inversion, and any other mod's or datapack's `BrewingRecipe`.

## What the player does

| Player action | What happens |
|---|---|
| Clicks the green book button | The book opens beside the stand (the stand moves right, vanilla's offsets); clicking it again closes it. The open state is remembered between screens. |
| Narrow window (GUI-scaled width under 379, vanilla's `widthTooNarrow`) | The book opens centred over the stand instead, and the stand's slots are hidden, as vanilla's book does. A click outside the book closes it. |
| Clicks a tab | **All Brewing**, **Potions** (the `minecraft` namespace), **Gems & Modded** (any other namespace). |
| Clicks the search box and types | The box takes focus (a click anywhere else drops it); the list narrows to recipes whose output, bottle or reagent name contains the text. Keys go to the box while it has focus, so E doesn't close the screen; Esc leaves the box. A window resize keeps the text. |
| Clicks the filter button | "Showing Brewable" hides recipes the player can't start now; vanilla's "Showing All" shows them again. |
| Hovers a recipe | The output's own tooltip (effects, gem rolls), then "bottle + reagent", then "Click to fill (Shift for 3)" in green or the missing-ingredients line in grey. Green slot: brewable now; red: not. |
| Clicks a brewable recipe | The server moves 1 reagent and 1 matching bottle from the main inventory into the stand. Shift: up to 3 bottles and the rest of that reagent (same item and components) up to a full slot. A different reagent already in the stand goes back to the inventory first, as vanilla's book clears its grid, but only if it all fits. |
| Clicks a recipe that isn't brewable | Nothing moves. Vanilla's ghost slots show the reagent and bottle in the stand's empty slots (red-tinted item under a white wash). |
| The stand's slots change, or the book closes | The ghost clears. |

"Brewable" means a complete brew can start: a reagent the recipe takes (in the stand or the main inventory) and at least one bottle the recipe really matches with it (in the stand or going in). The client asks the same `BrewingBook.plan` the server runs, on its own copy of the inventory and stand, so the colour, the tooltip and what a click does always agree.

## How it's built

- **Catalog** (`brewing/BrewingBook.collectRecipes`): every `BrewingRecipe` in the `RecipeManager`, synced to each player on join and after a datapack reload (`SyncPayload`). Each entry carries the recipe itself (`Recipe.STREAM_CODEC`, so the client matches with the real recipe), a sample bottle and reagent, and the output.
- **Samples:** candidate bottles and reagents come from each ingredient's own display (`Ingredient.display()`, so Fabric custom ingredients such as `fabric:components` show their components: a stew with its effect), each potion of a potion filter applied. The entry uses the first pair the recipe's own `matches` accepts and shows what `assemble` makes from it. A recipe whose `matches` checks more than its ingredients names sample bottles by implementing `api/SampledBrewingRecipe` (Infused Gems' `InvertGemRecipe` gives a gem that really inverts). A recipe with no matching sample is left out rather than shown wrong.
- **Sampled recipes show your own bottles** (`BrewingBook.shownFor`): their result depends on the bottle, so the sample is never listed. The book lists one entry per different matching bottle in the main inventory or the stand, with what it really becomes, and nothing when there is none; a click uses that exact bottle (`bottleFor`, sent in `FillPayload`).
- **Fill** (`BrewingBook.plan`, `fillMenu`): reads only `Inventory.getNonEquipmentItems()` (the main inventory and hotbar, the extra rows included; never armour, offhand, body or saddle). The server looks the recipe up with `RecipeManager.byKey` and moves nothing unless `plan` finds a complete brew.
- **Screen** (`client/mixin/BrewingStandRecipeBookMixin`, `client/brewing/BrewingBookPanel`): layout and drawing copy `AbstractRecipeBookScreen` (stand at `177 + (width - imageWidth - 200) / 2`, book at `(width - 147) / 2 - 86`, or centred and drawn alone when narrow; book on its own stratum above the stand, then the carried item). Clicks on the book or its tabs never count as outside the stand, so a carried item isn't thrown. The search box is the book's own widget, drawn and clicked by the panel. Tabs are drawn and clicked in the same place (the selected one sticks out 2 px, as vanilla's).
- **Refresh:** the list is rebuilt when the search text, tab or filter changes, and on the container tick when the catalog, the main inventory or the stand's slots differ from the last tick's copy (`Inventory.getTimesChanged` misses the server's slot syncs on the client); never per frame.
- **Ghost:** vanilla's `GhostSlots` (`client/brewing/BrewingGhost`), filled with `SlotDisplay.ItemStackSlotDisplay`s.
- **Text:** `gui.bubbas_world_tweaks.brewing_book.*` lang keys, and vanilla's own for the search hint and "Showing All".

### Not vanilla, and why

- Vanilla's recipe book (`RecipeBookComponent`, `AbstractRecipeBookScreen`, `ServerPlaceRecipe`) needs a `RecipeBookMenu`; `BrewingStandMenu` extends `AbstractContainerMenu`. `BrewingRecipe` is `isSpecial()` and its `placementInfo()` is `PlacementInfo.NOT_PLACEABLE`, so the player's recipe book never lists or places it, and there is no brewing `RecipeDisplay`. The book is therefore our own panel with vanilla's textures, sprites, layout numbers and `GhostSlots`.
- Click-to-fill is our own packet (`FillPayload`) because vanilla's place-recipe packet only reaches recipe-book menus.

## Tests

- Core: `brewingBookFillsAStand` (Awkward Potion + Blaze Powder is in the catalog; a click moves 1 powder and 1 potion, Shift the rest).
- Milestone `BrewingBookGameTest`: `catalogSamplesMatchTheirRecipes` (every entry's recipe matches its own sample and makes the shown output), `waterAndWartFill` (every Water Bottle + Nether Wart entry plans a fill), `incompleteBrewMovesNothing`, `equipmentNeverMoves` (offhand reagent untouched), `otherReagentGoesBack`.
- Infused Gems milestone `GemInversionGameTest.brewingBookShowsRealGemBrews`: the inversion sample really inverts; stew infusions show their effect stew; a click with a plain gem moves nothing. `brewingBookInvertsTheGemsYouHave`: no gem, no inversion entry; two gems, two entries with their own results; a click uses the clicked gem.
- Client part `brewing_book`: the book open beside the stand (Water Bottle + Nether Wart brewable), a click on the search box focuses it and typing "strength" narrows the list, an unbrewable click shows the ghost and moves nothing, a brewable click fills the stand and clears the ghost, and a 700x480 window lays the book over the stand with the search kept.
- Objectives, no test yet: a datapack reload re-syncs open clients; a full inventory refuses to swap out a different reagent.
