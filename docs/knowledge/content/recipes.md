<!-- dte:A2,A1 -->

# Recipes

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Model (26.1+)

```java
// src: common world/item/crafting/Recipe.java
public interface Recipe<T extends RecipeInput> {
    boolean matches(T input, Level level);
    ItemStack assemble(T input);                       // 26.1: no HolderLookup.Provider param
    boolean showNotification();  String group();       // no longer default (26.1)
    RecipeSerializer<? extends Recipe<T>> getSerializer();
    RecipeType<? extends Recipe<T>> getType();
    PlacementInfo placementInfo();                     // PlacementInfo.NOT_PLACEABLE / create(ingredients)
    RecipeBookCategory recipeBookCategory();
    default boolean isSpecial() { return false; }      // true = not shown in recipe book
    default List<RecipeDisplay> display() { return List.of(); }
}
public record RecipeSerializer<T extends Recipe<?>>(MapCodec<T> codec, @Deprecated StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {}
```
Helper bases: `NormalCraftingRecipe` (takes `Recipe.CommonInfo` + `CraftingRecipe.CraftingBookInfo`, implement `createPlacementInfo()`), `CustomRecipe` (special crafting, no-arg ctor), `SimpleSmithingRecipe`, `SingleItemRecipe`, `AbstractCookingRecipe` (`CookingBookInfo`). Shared info records `Recipe.CommonInfo(boolean showNotification)` with `MAP_CODEC`/`STREAM_CODEC`, `Recipe.BookInfo.mapCodec(...)`. Results are `ItemStackTemplate` (codec `ItemStackTemplate.CODEC`, net `ItemStackTemplate.STREAM_CODEC`), `template.create()` -> ItemStack. Vanilla serializers live in `RecipeSerializers` (not `RecipeSerializer.*`).

Inputs: implement `RecipeInput` (`ItemStack getItem(int)`, `int size()`); vanilla `CraftingInput`, `SingleRecipeInput`, `SmithingRecipeInput`, `BrewingInput`.

## Custom recipe type (docsref/recipe/, verified against 26.3 APIs)

```java
public record UpgradingRecipeInput(ItemStack base, ItemStack upgrade) implements RecipeInput {
    @Override public ItemStack getItem(int i) { return i == 0 ? base : i == 1 ? upgrade : ItemStack.EMPTY; }
    @Override public int size() { return 2; }
}
public class UpgradingRecipe implements Recipe<UpgradingRecipeInput> {
    public static final MapCodec<UpgradingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
        Ingredient.CODEC.fieldOf("base").forGetter(r -> r.base),
        Ingredient.CODEC.fieldOf("upgrade").forGetter(r -> r.upgrade)).apply(i, UpgradingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradingRecipe> STREAM_CODEC = StreamCodec.composite(
        ItemStackTemplate.STREAM_CODEC, r -> r.result, Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
        Ingredient.CONTENTS_STREAM_CODEC, r -> r.upgrade, UpgradingRecipe::new);
    // matches -> base.test(in.base()) && upgrade.test(in.upgrade()); assemble -> result.create()
    // placementInfo -> PlacementInfo.NOT_PLACEABLE; isSpecial -> true; recipeBookCategory -> a registered category
}
public static final RecipeSerializer<UpgradingRecipe> UPGRADING_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
        ExampleMod.id("upgrading"), new RecipeSerializer<>(UpgradingRecipe.CODEC, UpgradingRecipe.STREAM_CODEC));
public static final RecipeType<UpgradingRecipe> UPGRADING_TYPE = Registry.register(BuiltInRegistries.RECIPE_TYPE,
        ExampleMod.id("upgrading"), new RecipeType<UpgradingRecipe>() {});
public static final RecipeBookCategory UPGRADING_BOOK = Registry.register(BuiltInRegistries.RECIPE_BOOK_CATEGORY,
        ExampleMod.id("upgrading"), new RecipeBookCategory());   // empty class implementing ExtendedRecipeBookCategory
```
Query (server only): `serverLevel.recipeAccess()` returns `RecipeManager`; `getRecipeFor(RecipeType<T>, I input, Level)` -> `Optional<RecipeHolder<T>>`; `byKey(ResourceKey<Recipe<?>>)`. `RecipeHolder` is a record `(ResourceKey<Recipe<?>> id, T value)`. `Level#recipeAccess()` on the client is a limited `RecipeAccess` (recipes are **not** synced to clients since 1.21.2).

Client sync of full recipes: `RecipeSynchronization.synchronizeRecipeSerializer(UPGRADING_SERIALIZER)` (fapi fabric-recipe-api-v1 `recipe/v1/sync/`) then read them client-side via `SynchronizedRecipes`. Custom ingredients: `CustomIngredient`/`CustomIngredientSerializer`, built-ins in `DefaultCustomIngredients` (`all`, `any`, `difference`, `components(Ingredient, DataComponentPatch)`, `customData`).

Ingredient from a tag at init: `Ingredient.of(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ITEM).getOrThrow(tag))`; in datagen use the provider's `HolderGetter<Item>`. `Ingredient.of(ItemLike...)`.

## Recipe book categories

`RecipeBookCategory` is a registry object (`BuiltInRegistries.RECIPE_BOOK_CATEGORY`, vanilla in `RecipeBookCategories`). Showing a custom tab in a vanilla-style recipe book UI needs enum extension of `RecipeBookType`/client screen work; fabric-docs leaves this as TODO (docsref `mixin/class_tweakers/RecipeBookTypeMixin.java`). For non-book recipes return any registered category and `isSpecial() = true`.

## Recipe datagen (26.3)

```java
// src: fapi fabric-data-generation-api-v1 FabricRecipeProvider + testmod DataGeneratorTestEntrypoint
public class ModRecipeProvider extends FabricRecipeProvider {
    public ModRecipeProvider(FabricPackOutput out, CompletableFuture<HolderLookup.Provider> reg) { super(out, reg); }
    @Override protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries,
            BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        return new RecipeProvider(recipes, advancements) {
            @Override public void buildRecipes() {
                shapeless(RecipeCategory.MISC, ModItems.RUBY, 9).requires(ModBlocks.RUBY_BLOCK)
                    .unlockedBy("has_ruby_block", has(ModBlocks.RUBY_BLOCK)).save(this.output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBY_BLOCK).define('#', ModItems.RUBY)
                    .pattern("###").pattern("###").pattern("###").unlockedBy("has_ruby", has(ModItems.RUBY)).save(this.output);
            }
        };
    }
    @Override public String getName() { return "Recipes"; }
}
```
`withConditions(output, ResourceCondition...)` for conditional recipes. Builders take `ItemStackTemplate` for results (26.1), `oreSmelting/oreBlasting` take a `CookingBookCategory`, cooking builders no longer take a `RecipeSerializer`. Full datagen setup: `../toolchain/datagen.md`.
