<!-- dte:C8,B17 -->
# World Tweaks: Brewing Stand Recipe Book (built)

Part of [Bubba's World Tweaks](README.md).

Adds a vanilla-styled Recipe Book toggle button and side panel to the Brewing Stand screen for all registered `BrewingRecipe`s (vanilla potions, Infused Gems, and any other modded brewing recipes).

- **Toggle & layout:** vanilla green Recipe Book button (`RecipeBookComponent.RECIPE_BUTTON_SPRITES`) inside `BrewingStandScreen` (`BrewingStandRecipeBookMixin`); opening shifts the Brewing Stand right by 77 px and renders `textures/gui/recipe_book.png` (147×166) on the left.
- **Tabs, search, filter:** three left-edge tabs (**All Brewing**, **Potions**, **Gems & Modded**), a live search box matching output/input/reagent names, and a **Showing Brewable / Showing All** toggle that highlights recipes whose ingredients are in the player's inventory or Brewing Stand.
- **Click to fill & preview:** hovering shows `Output` + `Input + Reagent`; clicking previews the reagent and bottle as translucent ghosts in empty Brewing Stand slots and sends `BrewingBook.FillPayload` to move 1 reagent + 1 matching input bottle (or Shift-click for up to 3 bottles and stacked reagent).
- **Sync:** `BrewingBook` (`brewing/BrewingBook.java`) collects every `BrewingRecipe` from `RecipeManager` and sends `BrewingBook.SyncPayload` on player join and datapack reload.
