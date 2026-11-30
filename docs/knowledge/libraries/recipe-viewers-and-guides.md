<!-- dte:A2,A1 -->

# Recipe viewers and in-game guide books

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

## Recipe viewers

**EMI is not available on 26.x.** Its newest branch is `1.21` (MC 1.21.1, EMI 1.1.24, last commit 2026-10-31). On 26.3 the choices are **REI** (stable), **JEI** (beta, now requires MezzConfig) and **RRV**, a newer viewer that's popular on 26.x and that WTHIT integrates with. Write integration code against `compileOnly` APIs and gate it behind a `FabricLoader.getInstance().isModLoaded(...)` check or an optional entrypoint, so your mod runs without the viewer.

### REI (Roughly Enough Items) - OK, 26.3.824

It requires **Cloth Config** and **Architectury API** at runtime.
```groovy
repositories { maven { url = 'https://maven.shedaniel.me/' } }    // already in fabric-mod.gradle (same repo as architectury mirror)
dependencies {
    compileOnly "me.shedaniel:RoughlyEnoughItems-api-fabric:26.3.824"
    localRuntime "me.shedaniel:RoughlyEnoughItems-fabric:26.3.824"     // dev-only runtime; or runtimeOnly
}
```
Entrypoints (src: REI 26.3 `fabric/.../PluginDetectorImpl.java`): `rei_client` (`REIClientPlugin`), `rei_server` (`REIServerPlugin`), `rei_common` (`REICommonPlugin`).
```java
public class MyReiClient implements me.shedaniel.rei.api.client.plugins.REIClientPlugin {
    static final CategoryIdentifier<MyDisplay> MY = CategoryIdentifier.of("mymod", "grinding");
    @Override public void registerCategories(CategoryRegistry r) { r.add(new MyCategory()); r.addWorkstations(MY, EntryStacks.of(MyBlocks.GRINDER)); }
    @Override public void registerDisplays(DisplayRegistry r) { /* r.add(new MyDisplay(...)); or r.beginFiller(...) */ }
    // also registerScreens, registerExclusionZones, registerEntries, registerEntryRenderers, registerCollapsibleEntries, registerFavorites
}
// REICommonPlugin: registerDisplaySerializer(DisplaySerializerRegistry), registerDisplays(ServerDisplayRegistry), registerItemComparators, registerFluidSupport
```
In 1.21.2+, recipes no longer sync to the client, so REI has displays generated server-side and needs `registerDisplaySerializer` for custom displays. This is UNVERIFIED in detail; see `api/.../common/display/DisplaySerializerRegistry.java`.

### JEI - BETA, 31.17.0.113

The Fabric build requires **MezzConfig** (Modrinth `mezzconfig` 0.7.1, beta) and has MezzConfigGUI as an optional extra.
```groovy
repositories { maven { url = 'https://maven.blamejared.com/' } }
dependencies {
    compileOnly "mezz.jei:jei-26.3-common-api:31.17.0.113"
    compileOnly "mezz.jei:jei-26.3-fabric-api:31.17.0.113"
    localRuntime "mezz.jei:jei-26.3-fabric:31.17.0.113"
    localRuntime "maven.modrinth:mezzconfig:0.7.1"
}
```
The Fabric entrypoint key is **`jei_mod_plugin`** (src: JEI 26.3 `Fabric/.../FabricPluginFinder.java`). The `@JeiPlugin` annotation is for NeoForge only.
```java
public class MyJei implements mezz.jei.api.IModPlugin {
    public static final IRecipeType<MyRecipe> GRINDING = IRecipeType.create("mymod", "grinding", MyRecipe.class);
    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath("mymod", "jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration r) { r.addRecipeCategories(new MyCategory(r.getJeiHelpers().getGuiHelper())); }
    @Override public void registerRecipes(IRecipeRegistration r) { r.addRecipes(GRINDING, list); r.addIngredientInfo(MyItems.RUBY, Component.literal("...")); }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) { r.addCraftingStation(GRINDING, MyBlocks.GRINDER); } // (IRecipeType<?>, ItemLike...)
}
// IRecipeCategory<T>: getRecipeType(), getTitle(), getWidth(), getHeight(), getIcon(), setRecipe(IRecipeLayoutBuilder, T, IFocusGroup),
//   draw(T, IRecipeSlotsView, GuiGraphicsExtractor g, double mx, double my)   <- 26.x vanilla renamed GuiGraphics -> GuiGraphicsExtractor
// For vanilla RecipeType: IRecipeType.create(RecipeType<R>) returns IRecipeHolderType<R>
```
(src: JEI 26.3 `Common/src/api/java/mezz/jei/api/IModPlugin.java`, `recipe/category/IRecipeCategory.java`, `recipe/types/IRecipeType.java`; `GuiGraphicsExtractor` exists at client `net/minecraft/client/gui/GuiGraphicsExtractor.java`.)

### RRV (Reliable Recipe Viewer) - OK, 8.11.3+26.3-fabric

Rebuilt from EIV ("Extended Item View"). Fabric API is its only dependency. Get it from Modrinth maven (`maven.modrinth:rrv:8.11.3+26.3-fabric`). Its plugin API wasn't reviewed (UNVERIFIED; source at github.com/cassiancc/ReliableRecipeViewer).

## In-game documentation / guide books

- **Patchouli: NOT available on 26.3.** The latest is `26.1-94-beta`, and its `fabric.mod.json` pins `"minecraft": ">=26.1 <26.2"`. The repo's only 26.x branch is `26.1`.
- **Lavender (wisp-forest, owo-based): NOT available.** The latest is 0.1.15+1.21.4.
- **GuideME (AE2's guide system):** NeoForge-only (26.3.7-alpha).
- **Modonomicon: OK, 2.20.1 for 26.3.** It's the only maintained Fabric guide-book library on 26.3. The jar is a single file holding API and implementation. It optionally integrates with JEI.
```groovy
repositories { maven { url = 'https://dl.cloudsmith.io/public/klikli-dev/mods/maven/'; content { includeGroup 'com.klikli_dev' } } }
dependencies { implementation("com.klikli_dev:modonomicon-26.3-fabric:2.20.1") { transitive = false } }
```
Books are data-driven under `data/<ns>/modonomicon/books/<book_id>/` (src: `api/ModonomiconConstants.java` `MODONOMICON_DATA_PATH = "modonomicon/books"`, plus `modonomicon/multiblocks`, `modonomicon/research`). Layout, from the 26.3 branch's generated demo:
```
book.json                      {"name":"book.mymod.guide.name","generate_book_item":true,"display_mode":"node","model":"modonomicon:modonomicon_green", "creative_tab":"modonomicon:modonomicon", ...}
theme.json
categories/<cat>.json          {"name":"...","icon":{"id":"minecraft:paper"},"display_mode":"node","sort_number":0,"background":"modonomicon:textures/gui/dark_slate_seamless.png",...}
entries/<cat>/<entry>.json     {"type":"modonomicon:content","category":"mymod:<cat>","name":"...","icon":{"id":"..."},"x":0,"y":0,"condition":{"type":"modonomicon:none"},...}
entries/<cat>/<entry>/pages/<page>.json  {"type":"modonomicon:text","title":"...","text":"...","sort_number":0}
```
Datagen providers live in `com.klikli_dev.modonomicon.api.datagen.*`. Gotcha from the docs: if Fabric datagen starts emitting Modonomicon's own files, restrict it with `fabricApi { configureDataGeneration { modId = "<your_mod_id>" } }`. Page JSON shapes beyond `modonomicon:text` are UNVERIFIED here; read `common/.../book/page/` in the repo.
