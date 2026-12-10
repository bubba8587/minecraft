<!-- dte:A2,A1 -->

# Content and data libraries

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

## Cardinal Components API (CCA) vs Fabric Data Attachment API

**CCA 8.1.0 (OK).** Modules: `cardinal-components-base` (always), plus `-entity`, `-block`, `-chunk`, `-item`, `-level`, `-leveldata`, `-scoreboard`. **8.0 renamed modules to Mojmap:** old `-world` is now `-level`, and old `-level` (level properties) is now `-leveldata`. The aggregate `cardinal-components-api` maven artifact is empty, so depend on the individual modules.
```groovy
repositories { maven { url = 'https://maven.ladysnake.org/releases' } }  // already in fabric-mod.gradle
dependencies {
    implementation include("org.ladysnake.cardinal-components-api:cardinal-components-base:8.1.0")
    implementation include("org.ladysnake.cardinal-components-api:cardinal-components-entity:8.1.0")
}
```
The component interface changed. The README still shows `ComponentV3`/`readFromNbt(CompoundTag)`, which is wrong for 8.x. In 8.x the base is `org.ladysnake.cca.api.v8.component.CardinalComponent` with `readData(ValueInput)` / `writeData(ValueOutput)`. `org.ladysnake.cca.api.v3.component.Component` is `@Deprecated(since="8.0.0")` and just extends it (src: CCA 26.3 `cardinal-components-base/.../api/v8/component/CardinalComponent.java`).
```java
public interface ManaComponent extends CardinalComponent { int get(); void set(int v); }
public final class PlayerMana implements ManaComponent, AutoSyncedComponent {
    private final Player owner; private int mana;
    public PlayerMana(Player p) { owner = p; }
    public int get() { return mana; }
    public void set(int v) { mana = v; MyComponents.MANA.sync(owner); }
    @Override public void readData(ValueInput in) { mana = in.getIntOr("mana", 0); }   // vanilla net/minecraft/world/level/storage/ValueInput.java
    @Override public void writeData(ValueOutput out) { out.putInt("mana", mana); }
}
public final class MyComponents implements EntityComponentInitializer {
    public static final ComponentKey<ManaComponent> MANA =
        ComponentRegistry.getOrCreate(Identifier.fromNamespaceAndPath("mymod", "mana"), ManaComponent.class);
    @Override public void registerEntityComponentFactories(EntityComponentFactoryRegistry r) {
        r.registerForPlayers(MANA, PlayerMana::new, RespawnCopyStrategy.ALWAYS_COPY);
        // r.beginRegistration(Monster.class, KEY).after(OTHER).respawnStrategy(...).impl(Impl.class).end(e -> new Impl());
        // r.registerFor(Zombie.class, KEY, factory); r.registerFor(cls -> ..., KEY, factory)
    }
}
```
```json
"entrypoints": { "cardinal-components": [ "com.example.MyComponents" ] },
"custom": { "cardinal-components": [ "mymod:mana" ] }
```
Every component ID **must** be listed under `custom.cardinal-components`. Read with `MyComponents.MANA.get(player)`. Sync with `KEY.sync(provider)` or `KEY.sync(provider, writer, predicate)`. The other interfaces are `ServerTickingComponent`, `ClientTickingComponent`, `ServerLoadAwareComponent`, `ClientLoadAwareComponent` and `RespawnableComponent`. The item module now only offers `registerItemComponentMigrations(ItemComponentMigrationRegistry)` to migrate old item components to vanilla `DataComponentType`s. For item data, use vanilla data components.

**Fabric Data Attachment API (`fabric-data-attachment-api-v1`, in Fabric API).** Targets are `Entity`, `BlockEntity`, `ServerLevel`, `ChunkAccess` and `GlobalAttachments` (server-wide; get it via `Level#globalAttachments()` / `MinecraftServer#globalAttachments()`). Source: fabric-api `fabric-data-attachment-api-v1/.../AttachmentTarget.java`, `GlobalAttachments.java`.
```java
public static final AttachmentType<Integer> MANA = AttachmentRegistry.create(
    Identifier.fromNamespaceAndPath("mymod", "mana"),
    b -> b.initializer(() -> 0).persistent(Codec.INT).copyOnDeath()
          .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));   // all() / targetOnly() / allButTarget()
int m = player.getAttachedOrCreate(MANA);  player.setAttached(MANA, m + 1);  player.modifyAttached(MANA, v -> v + 1);
// also: createPersistent(id, codec), createDefaulted(id, supplier), getAttached, hasAttached, removeAttached, onAttachedSet(type)
```
Gotcha: if you mutate a mutable attachment in place on a `BlockEntity` or `ChunkAccess`, call `be.setChanged()` / `chunk.markUnsaved()` yourself. `setAttached` does it for you.

**When to use which:**
- Fabric attachments are the default: there's no extra dependency, they use Codec/StreamCodec, they persist and sync, they support global/server-wide data, and the mod stays vanilla-compatible on the server.
- Use CCA when you need things attachments don't have: scoreboard/team components, `LevelData` components, per-component ticking (server and client), load/unload callbacks, custom sync packets with `PlayerSyncPredicate`, fine-grained `RespawnCopyStrategy` (ALWAYS_COPY / INVENTORY / LOSSLESS_ONLY / NEVER_COPY), component ordering (`after`), or an interface-typed component API that other mods implement. Also use it when interoperating with mods that already expose CCA components.
- For per-ItemStack data, use neither. Use vanilla `DataComponentType` (see the items knowledge file).

## GeckoLib 5 - OK, 5.5.7

Keyframe animation engine for Blockbench models (entities, blocks/BEs, items, armor). **The maven group is now `com.geckolib`** (the 26.x artifact is `geckolib-fabric-26.3`; the old `software.bernie.geckolib` group 404s for 26.3), and the Java package is `com.geckolib.*`.
```groovy
repositories { exclusiveContent { forRepository { maven { url = 'https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/' } }; filter { includeGroupAndSubgroups('com.geckolib') } } }
dependencies { implementation "com.geckolib:geckolib-fabric-26.3:5.5.7" }
```
Entity (src: geckolib main `common/src/main/java/com/geckolib/`):
```java
public class Drake extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(DefaultAnimations.genericWalkIdleController());          // uses "move.walk" / "misc.idle"
        controllers.add(new AnimationController<>("attack", 5, test ->
            test.isMoving() ? test.setAndContinue(RawAnimation.begin().thenLoop("walk")) : PlayState.STOP));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
// client: EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, MY_TYPE, ctx -> new GeoEntityRenderer<>(ctx, MY_TYPE));  // class GeoEntityRenderer<T extends Entity & GeoAnimatable, R extends EntityRenderState>
//     or new GeoEntityRenderer<>(ctx, new DefaultedEntityGeoModel<>(Identifier.fromNamespaceAndPath("mymod", "drake")))
```
Asset layout for `DefaultedEntityGeoModel(mymod:drake)`: `assets/mymod/geckolib/models/entity/drake.geo.json`, `assets/mymod/geckolib/animations/entity/drake.animation.json`, `assets/mymod/textures/entity/drake.png` (src: `cache/GeckoLibResources.java` `MODELS_PATH = geckolib/models`, `ANIMATIONS_PATH = geckolib/animations`; `model/DefaultedGeoModel.java`). `RawAnimation` methods: `begin()`, `thenPlay`, `thenLoop`, `thenWait(ticks)`, `thenPlayAndHold`, `thenPlayXTimes`, `then(name, LoopType)`. The handler returns `PlayState.CONTINUE`, `PAUSE` or `STOP`. GeckoLib 5 renders through render states (`EntityRenderState`). Its wiki pages "What's a RenderState?" and "Updating from GeckoLib4" are at wiki.geckolib.com/docs/geckolib5.

## AzureLib - OK, 4.1.8

A GeckoLib 4 fork with a rewritten "Az" API: animators and commands instead of in-entity controllers.
```groovy
repositories { maven { url = 'https://maven.azuredoom.com/mods' } }
dependencies { implementation "mod.azure.azurelib:azurelib-fabric-26.3:4.1.8" }
```
```java
public class DrakeAnimator extends AzEntityAnimator<Drake> {           // mod.azure.azurelib.animation.impl
    @Override public void registerControllers(AzAnimationControllerContainer<Drake> c) { c.add(AzAnimationController.builder(this, "base_controller").build()); } // UNVERIFIED builder shape
    @Override public Identifier getAnimationLocation(Drake d) { return Identifier.fromNamespaceAndPath("mymod", "animations/entity/drake.animation.json"); }
}
static final AzCommand WALK = AzCommand.create("base_controller", "walking", AzPlayBehaviors.LOOP);
WALK.sendForEntity(drake);     // trigger from tick (client side)
public class DrakeRenderer extends AzEntityRenderer<Drake> {
    public DrakeRenderer(EntityRendererProvider.Context ctx) {
        super(AzEntityRendererConfig.<Drake>builder(GEO, TEX).setAnimatorProvider(DrakeAnimator::new).build(), ctx); }
}
```
(src: AzureLib 26.3 `docs/azurelib/entities/entities.mdx`, `animation/AzAnimator.java`.) Use GeckoLib unless you need AzureLib's extras: hitboxes, limb health, Better Combat hooks.

## Trinkets / Accessories (accessory slots)

- **Trinkets (emilyalexandra, `dev.emi.trinkets`) has no 26.x build.** Latest is 3.10.0 for 1.21.1 (2024-07).
- **Accessories (wisp-forest) has no 26.x build** either (latest 1.4.3-beta for 1.21.10; the newest branch is `1.21.11`).
- **Trinkets Updated (Patbox fork) is OK: `eu.pb4:trinkets:4.2.1+26.3`** at maven.nucleoid.xyz. It's a universal jar for Fabric and NeoForge. **The package changed to `eu.pb4.trinkets.api`**, so it's not source-compatible with `dev.emi.trinkets`. There's also a `trinkets-polymer` add-on (Modrinth, 4.2.0.0+26.3 beta) that makes it server-side.
```java
public class Ring extends Item implements eu.pb4.trinkets.api.callback.TrinketCallback {
    @Override public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) { ... }
    @Override public void forEachTrinketModifier(ItemStack stack, TrinketSlotAccess slot, LivingEntity e, Identifier id,
                                                 BiConsumer<Holder<Attribute>, AttributeModifier> out) {
        out.accept(Attributes.MOVEMENT_SPEED, new AttributeModifier(id.withSuffix("mymod/speed"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); }
}
TrinketEquipCallback.EVENT.register((stack, slot, entity) -> { ... });     // eu.pb4.trinkets.api.event.*
TrinketsApi.getAttachment(livingEntity); TrinketsApi.getPlayerSlots(player);
```
Data: `data/trinkets/slots/<group>/<slot>.json` (e.g. `{"icon":"trinkets:container/slots/charm"}`), `data/trinkets/entities/<file>.json`, and item tags `data/trinkets/tags/item/<group>/<slot>.json`. Client renderers implement `TrinketRenderer#submit(..., PoseStack, SubmitNodeCollector, int light, LivingEntityRenderState, ...)`, which uses the 26.x submit-based rendering (src: Patbox/trinkets `src/testmod/java/eu/pb4/trinkets/TestTrinket.java`).

## Architectury API - OK, 22.0.5

A multiloader abstraction for registries, events, networking and menus. REI depends on it.
```groovy
repositories { maven { url = 'https://maven.architectury.dev/' } }
dependencies { implementation "dev.architectury:architectury-fabric:22.0.5" }
```
`DeferredRegister<Item> ITEMS = DeferredRegister.create("mymod", Registries.ITEM); RegistrySupplier<Item> RUBY = ITEMS.register("ruby", () -> new Item(...)); ITEMS.register();`. Events are in `dev.architectury.event.events.common.*` (`LifecycleEvent`, `TickEvent`, `PlayerEvent`, `BlockEvent`, `EntityEvent`, `InteractionEvent`, `LootEvent`, `CommandRegistrationEvent`, ...). On a Fabric-only mod, prefer Fabric API directly.

## Resourceful Lib - OK, 6.0.1

Team Resourceful's multiloader utilities (registries, networking, codecs, UI). Fabric builds 6.x are for 26.3. Note that the "latest" Fabric upload on Modrinth is 4.0.2 for 26.1, posted later in time.
```groovy
repositories { maven { url = 'https://maven.teamresourceful.com/repository/maven-public/' } }
dependencies { implementation "com.teamresourceful.resourcefullib:resourcefullib-fabric-26.3:6.0.1" }
```
API not reviewed here (UNVERIFIED). It's mostly pulled in as a runtime dependency of Team Resourceful mods. Its sibling Resourceful Config is at 6.0.2.

## Puzzles Lib - OK, 26.3.18

Fuzss's multiloader library. It **requires Forge Config API Port** and Fabric API.
```groovy
repositories { maven { url = 'https://raw.githubusercontent.com/Fuzss/modresources/main/maven/' } }
dependencies { implementation "fuzs.puzzleslib:puzzleslib-fabric:26.3.18" }
```
API not reviewed here (UNVERIFIED). It's usually only needed as a runtime dependency of Fuzss mods.

## Moonlight Lib - **NOT available on Fabric 26.3**

The latest Fabric build is for 1.21.1 (3.8.3). `26.1.2-4.3.0` is NeoForge-only. Supplementaries and other MehVahdJukaar mods are therefore NeoForge-only on 26.x.

## Balm - OK, 26.3.0.3

TwelveIterations (BlayTheNinth) multiloader layer, used by Waystones, Crafting Tweaks and others.
```groovy
repositories { maven { url = 'https://maven.twelveiterations.com/repository/maven-public/' } }
dependencies { implementation "net.blay09.mods:balm-fabric:26.3.0.3" }   // 26.3.0.4-SNAPSHOT also published
```
API not reviewed (UNVERIFIED).
