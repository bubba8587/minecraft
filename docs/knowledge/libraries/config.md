<!-- dte:A2,A1 -->

# Config libraries

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

## Mod Menu (TerraformersMC) - OK, 21.0.1

Adds the mod list screen and the "Config" button. It's a dependency of almost every config library.
```groovy
repositories { maven { url = 'https://maven.terraformersmc.com/' } }   // already in fabric-mod.gradle
dependencies { implementation "com.terraformersmc:modmenu:21.0.1" }    // or compileOnly to avoid a hard dep
```
- Mod Menu 21.x jar-in-jars Placeholder API (Modrinth lists it as "required", but it is bundled via `compileOnly include("eu.pb4:placeholder-api:3.2.0+26.3")`). Its `fabric.mod.json` depends on `fabric-resource-loader-v1`, `fabric-screen-api-v1`, `fabric-key-mapping-api-v1`, `fabric-lifecycle-events-v1` and `minecraft >=26.3-`.
- API (src: ModMenu 26.3 `com/terraformersmc/modmenu/api/`). Use the `modmenu` entrypoint:
```java
public class MyModMenu implements com.terraformersmc.modmenu.api.ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> MyConfigScreens.create(parent);   // ConfigScreenFactory<S extends Screen> { @Nullable S create(Screen parent); }
    }
    // also: getProvidedConfigScreenFactories(), getUpdateChecker(), attachModpackBadges(Consumer<String>)
}
```
```json
"entrypoints": { "modmenu": [ "com.example.client.MyModMenu" ] },
"custom": { "modmenu": { "links": { "modmenu.discord": "https://..." }, "badges": [ "library" ], "parent": "mymod" } }
```
Badges you can declare are `library` and `deprecated`. Others are ignored. Put this class in the `client` source set.

## YetAnotherConfigLib (YACL) - OK, 3.9.7+26.3-fabric

The most popular modern config GUI. It has a builder API and an annotation "autogen" config, with a Gson/JSON5 serializer. Its only declared dependency is Fabric API. Note that 3.9.8+ are built for the 26.4 snapshots, so stay on `3.9.7+26.3-fabric`.
```groovy
repositories { maven { url = 'https://maven.isxander.dev/releases' } }  // already in fabric-mod.gradle
dependencies { implementation "dev.isxander:yet-another-config-lib:3.9.7+26.3-fabric" }
```
Config class with autogen (src: YACL port/26.3 `src/testmod/.../AutogenConfigTest.java`, package `dev.isxander.yacl3.config.v2.api`):
```java
public class MyConfig {
    public static final ConfigClassHandler<MyConfig> HANDLER = ConfigClassHandler.createBuilder(MyConfig.class)
        .id(Identifier.fromNamespaceAndPath("mymod", "config"))
        .serializer(c -> GsonConfigSerializerBuilder.create(c)
            .setPath(FabricLoader.getInstance().getConfigDir().resolve("mymod.json5"))
            .setJson5(true).build())
        .build();

    @AutoGen(category = "general") @SerialEntry(comment = "Enable the thing")
    public boolean enabled = true;
    @AutoGen(category = "general") @IntSlider(min = 0, max = 10, step = 1) @SerialEntry
    public int power = 5;
}
// init:   MyConfig.HANDLER.load();   read: MyConfig.HANDLER.instance().enabled;   write: MyConfig.HANDLER.save();
// screen: MyConfig.HANDLER.generateGui().generateScreen(parent)
```
Builder API (src: `GuiTest.java`):
```java
YetAnotherConfigLib.create(MyConfig.HANDLER, (defaults, config, builder) -> builder
    .title(Component.literal("My Mod"))
    .category(ConfigCategory.createBuilder().name(Component.literal("General"))
        .option(Option.<Boolean>createBuilder()
            .name(Component.literal("Enabled"))
            .description(OptionDescription.of(Component.literal("...")))
            .binding(defaults.enabled, () -> config.enabled, v -> config.enabled = v)
            .controller(BooleanControllerBuilder::create)
            .build())
        .build()))
  .generateScreen(parent);
```
Autogen annotations live in `dev.isxander.yacl3.config.v2.api.autogen`: `TickBox`, `Boolean`, `IntSlider`, `LongSlider`, `FloatSlider`, `DoubleSlider`, `IntField`, `LongField`, `FloatField`, `DoubleField`, `StringField`, `ColorField`, `EnumCycler`, `Dropdown`, `ItemField`, `ListGroup`, `MasterTickBox`, `Label`, `CustomName`, `CustomDescription`, `CustomImage`, `CustomFormat`, `FormatTranslation`.

## Cloth Config - OK, 26.3.159

An older builder GUI plus AutoConfig (annotation config with Gson, Jankson or Toml4j serializers). REI requires it. Maven version strings have no `+fabric` suffix: `26.3.159`.
```groovy
dependencies { implementation("me.shedaniel.cloth:cloth-config-fabric:26.3.159") { exclude group: 'net.fabricmc.fabric-api' } }
```
AutoConfig (src: ClothConfig v26.3 `common/.../autoconfig/example/ExampleInits.java`):
```java
@Config(name = "mymod")
public class MyConfig implements ConfigData { public boolean enabled = true; @ConfigEntry.BoundedDiscrete(min = 0, max = 10) public int power = 5; }
ConfigHolder<MyConfig> holder = AutoConfig.register(MyConfig.class, GsonConfigSerializer::new); // also JanksonConfigSerializer, Toml4jConfigSerializer, PartitioningSerializer.wrap(...)
MyConfig cfg = holder.getConfig();      // or AutoConfig.getConfigHolder(MyConfig.class).getConfig()
Screen s = AutoConfigClient.getConfigScreen(MyConfig.class, parent).get();   // client-only class me.shedaniel.autoconfig.AutoConfigClient (moved out of AutoConfig)
```
Manual builder: `ConfigBuilder b = ConfigBuilder.create().setParentScreen(parent).setTitle(...); ConfigEntryBuilder e = b.entryBuilder(); b.getOrCreateCategory(Component.literal("General")).addEntry(e.startBooleanToggle(Component.literal("Enabled"), cfg.enabled).setDefaultValue(true).setSaveConsumer(v -> cfg.enabled = v).build()); b.setSavingRunnable(holder::save); return b.build();`

## owo-lib (wisp-forest) - **NOT available for 26.3**

owo-lib provides owo-config (annotation-processor generated config wrappers), owo-ui (declarative/XML UI), registration helpers and networking. The latest build is `0.13.1+26.2` (2026-08-19). There's no 26.3 branch (branches: `26.1`, `26.1-Neo`, `26.2`). The 26.2 jar's `fabric.mod.json` declares `"minecraft": ">=26.1"`, so Loader will try to load it on 26.3, but it's untested (UNVERIFIED, and owo is mixin-heavy). Don't build on it for 26.3. Maven: `io.wispforest:owo-lib:0.13.1+26.2` at `https://maven.wispforest.io/releases`.

## Fzzy Config - OK, 0.7.7+fix3+26.3

A Kotlin-based config library. It does auto GUI, server-to-client sync, validation (`ValidatedInt`, `ValidatedDouble`, ...) and permissions. **It requires Fabric Language Kotlin at runtime** (a Modrinth dep). It can be used from Java through `ConfigApiJava`.
```groovy
repositories { maven { url = 'https://maven.fzzyhmstrs.me/' } }
dependencies { implementation "me.fzzyhmstrs:fzzy_config:0.7.7+fix3+26.3"; runtimeOnly "net.fabricmc:fabric-language-kotlin:1.14.2+kotlin.2.4.21" }
```
```java
public class MyConfig extends me.fzzyhmstrs.fzzy_config.config.Config {
    public MyConfig() { super(Identifier.fromNamespaceAndPath("mymod", "main")); }  // open class Config(identifier, subfolder="", folder=ns, name=path)
    public boolean enabled = true;
    public ValidatedInt power = new ValidatedInt(5, 10, 0);   // ctor (defaultValue, maxValue, minValue[, WidgetType]) - src: validation/number/ValidatedInt.kt
}
public static final MyConfig CONFIG = ConfigApiJava.registerAndLoadConfig(MyConfig::new, RegisterType.BOTH); // BOTH = synced + GUI; SERVER; CLIENT
```
(src: fconfig master `api/ConfigApiJava.kt`, `api/RegisterType.kt`, `config/Config.kt`; master is the 26.3 branch, `minecraftVersion = 26.3`.)

## MidnightLib - OK, 1.10.0+26.3-fabric

Very small. It's a single-class config with static fields and an auto-generated screen that registers itself with Mod Menu. Its only dependency is Fabric API.
```groovy
repositories { maven { url = 'https://maven.midnightdust.eu/releases' } }
dependencies { implementation include("eu.midnightdust:midnightlib:1.10.0+26.3-fabric") }
```
```java
public class MyConfig extends eu.midnightdust.lib.config.MidnightConfig {
    @Entry(category = "general") public static boolean enabled = true;          // fields MUST be public static
    @Entry(category = "general", min = 0, max = 10, isSlider = true) public static int power = 5;
    @Entry(category = "general", idMode = 0) public static Identifier item = Identifier.withDefaultNamespace("diamond");
}
MidnightConfig.init("mymod", MyConfig.class);          // in onInitialize
Screen s = MidnightConfig.getScreen(parent, "mymod");   // manual open
```
Annotations: `@Entry(width, min, max, name, selectionMode, idMode, isColor, isSlider, precision, category)`, `@Client`, `@Server`, `@Hidden`, `@Comment`, `@Condition` (src: `eu/midnightdust/lib/config/MidnightConfig.java`).

## Forge Config API Port (FCAP) - OK, 26.3.1

Gives you NeoForge's `ModConfigSpec` (TOML via NightConfig) on Fabric. Use it for multiloader mods or when a dependency needs it (Puzzles Lib does). The current API package is `fuzs.forgeconfigapiport.fabric.api.v5`.
```groovy
repositories { maven { url = 'https://raw.githubusercontent.com/Fuzss/modresources/main/maven/' } }
dependencies { implementation "fuzs.forgeconfigapiport:forgeconfigapiport-fabric:26.3.1" }
```
```java
ModConfigSpec.Builder b = new ModConfigSpec.Builder();                  // net.neoforged.neoforge.common.ModConfigSpec
ModConfigSpec.BooleanValue ENABLED = b.comment("Enable").define("enabled", true);
ModConfigSpec SPEC = b.build();
ConfigRegistry.INSTANCE.register("mymod", ModConfig.Type.COMMON, SPEC);  // net.neoforged.fml.config.ModConfig
// client: ConfigScreenFactoryRegistry.INSTANCE.register("mymod", (modId, parent) -> ...);  events: ModConfigEvents
```
It also accepts the legacy `net.minecraftforge.fml.config.IConfigSpec`.
