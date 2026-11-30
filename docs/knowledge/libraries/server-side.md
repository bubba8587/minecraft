<!-- dte:A2,A1 -->

# Server-side (vanilla-client compatible) stack: Patbox / Nucleoid

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

All of these are at `https://maven.nucleoid.xyz/` (already in fabric-mod.gradle). Jar-in-jar them with `include`. They work on dedicated servers and in singleplayer, and clients need no mod.

## Polymer 0.18.7+26.3 (all modules OK)

Artifacts (all `eu.pb4:<artifact>:0.18.7+26.3`, maven 200):
| Artifact | Purpose |
|---|---|
| `polymer-common` | shared base (pulled in transitively) |
| `polymer-core` | server-side items, blocks, block entities, entities, item groups, `/polymer` commands |
| `polymer-blocks` | textured server-side blocks via resource-pack model swaps on spare vanilla block states (`PolymerTexturedBlock`, `PolymerBlockResourceUtils`, `BlockModelType`) |
| `polymer-resource-pack` | builds a resource pack from mod assets (`PolymerResourcePackUtils`) |
| `polymer-resource-pack-extras` | extra RP helpers (UNVERIFIED specifics) |
| `polymer-autohost` | hosts and sends the generated RP to players |
| `polymer-virtual-entity` | packet-only display/interaction entities (`ElementHolder`, `BlockDisplayElement`, `ItemDisplayElement`, `TextDisplayElement`, attachments `ChunkAttachment`/`EntityAttachment`/`BlockBoundAttachment`) |
| `polymer-networking` | versioned custom packets that work with optional client mods |
| `polymer-reg-sync-manipulator` | keeps polymer entries out of Fabric registry sync |
| `polymer-sound-patcher` | sound helpers (UNVERIFIED) |
| `polymer-bundled` | all of the above in one artifact |
```groovy
dependencies {
    implementation include("eu.pb4:polymer-core:0.18.7+26.3")
    implementation include("eu.pb4:polymer-resource-pack:0.18.7+26.3")
    implementation include("eu.pb4:polymer-blocks:0.18.7+26.3")
    implementation include("eu.pb4:polymer-virtual-entity:0.18.7+26.3")
}
```
API (src: polymer dev/26.3 `polymer-core/.../api/item/PolymerItem.java`, `api/block/PolymerBlock.java`):
```java
// Item with a custom model sent to vanilla clients (model from the item_model component; RP provides it)
public class Ruby extends SimplePolymerItem { public Ruby(Item.Properties p) { super(p, Items.EMERALD); } } // SimplePolymerItem(Properties[, Item polymerItem[, boolean useModel]])
// or implement PolymerItem:  Item getPolymerItem(ItemStack stack, PacketContext ctx);
//    optional: Identifier getPolymerItemModel(ItemStack, PacketContext, HolderLookup.Provider); void modifyBasePolymerItemStack(ItemStack out, ItemStack stack, PacketContext, HolderLookup.Provider)
// Block shown as a vanilla state:
public class MyBlock extends Block implements PolymerBlock {
    @Override public BlockState getPolymerBlockState(BlockState state, @Nullable PacketContext ctx) { return Blocks.STONE.defaultBlockState(); } }
// Textured block (polymer-blocks):
static final BlockState MODEL = PolymerBlockResourceUtils.requestBlock(BlockModelType.FULL_BLOCK, PolymerBlockModel.of(Identifier.fromNamespaceAndPath("mymod", "block/ruby_block")));
public class RubyBlock extends Block implements PolymerTexturedBlock { public BlockState getPolymerBlockState(BlockState s, PacketContext c) { return MODEL; } }
// Resource pack:
PolymerResourcePackUtils.addModAssets("mymod"); PolymerResourcePackUtils.markAsRequired();
// Server-side creative tab: PolymerItemGroupUtils.builder()... ; PolymerItemGroupUtils.registerPolymerItemGroup(id, group)
```
Polymer rules from its docs: code must be thread-safe (it can run on the network thread), never implement Polymer interfaces on vanilla classes via mixin, and never add block states to non-polymer blocks. Polymer's markdown docs still use Yarn names (`ServerPlayerEntity`, `ItemGroup`, `getNbt`). Use the Mojang names from the source.

## Placeholder API (Text Placeholder API) 3.2.0+26.3 - OK

Text formatting (QuickText/Simplified Text Format tags) plus `%namespace:placeholder%` placeholders. **The 3.x API changed**: there are separate server and common registries.
```java
Placeholders.registerServer(Identifier.fromNamespaceAndPath("mymod", "mana"),
    (ServerPlaceholderContext ctx, String arg) -> ctx.hasServerPlayer() ? PlaceholderResult.value(String.valueOf(Mana.get(ctx.serverPlayer()))) : PlaceholderResult.invalid("no player"));
// ServerPlaceholderContext.of(ServerPlayer | MinecraftServer | ServerLevel | CommandSourceStack | Entity | GameProfile+server); PlaceholderContext has hasPlayer()/player(), hasLevel(), hasEntity()...
// common (client+server): Placeholders.registerCommon(id, (PlaceholderContext ctx, String arg) -> ...)
Component c = NodeParser.builder().quickText().serverPlaceholders().build()
    .parseComponent("<red>Mana:</red> %mymod:mana%", ServerPlaceholderContext.of(player).asParserContext());
Component simple = TagParser.QUICK_TEXT.parseComponent("<b>hi</b>", ParserContext.of());
```
(src: TextPlaceholderAPI 26.3 `api/Placeholders.java`, `api/Placeholder.java` `Handler<Ctx,Arg>#onPlaceholderRequest`, `src/testmod/.../TestMod.java`.) Other parsers: `TagParser.SIMPLIFIED_TEXT_FORMAT`, `TagParser.QUICK_TEXT_WITH_STF`, `TagParser.DEFAULT`, `MarkdownLiteParserV1`, `LegacyFormattingParser`.

## sgui 2.2.1+26.3 - OK (maven only)

Server-side GUIs built on vanilla menus: chest, anvil text input, sign, book, merchant, hotbar.
```java
SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x3, player, false);   // (MenuType<?>, ServerPlayer, boolean manipulatePlayerSlots)
gui.setTitle(Component.literal("Shop"));
gui.setSlot(0, new GuiElementBuilder(Items.DIAMOND).setName(Component.literal("Buy")).glow()
    .setCallback((index, clickType, action, g) -> { /* ... */ }));
gui.open();
// override onClick(int index, ClickType type, ContainerInput action, GuiElement element), onTick(), canPlayerClose(), onClose()
// others: AnvilInputGui, SignGui, BookGui, MerchantGui, HotbarGui, layered/*
```
(src: sgui main `api/gui/SimpleGui.java`, `src/testmod/.../SGuiTest.java`. Note the vanilla 26.x click-action type is `ContainerInput`.)

## Server Translations API 3.2.0+26.3 - OK (maven only)

`implementation include("xyz.nucleoid:server-translations-api:3.2.0+26.3")`. Put lang files in **`data/<modid>/lang/en_us.json`** (not `assets/`) and use plain `Component.translatable("key")`. Translation happens per player, using the client's language. There's no other API to call.

## Permissions: lucko `fabric-permissions-api` vs Fabric API `fabric-permission-api-v1`

**Fabric API `fabric-permission-api-v1`** (in Fabric API 26.x; src: fabric-api `fabric-permission-api-v1/src/main/java/net/fabricmc/fabric/api/permission/v1/`):
- `PermissionContextOwner` is mixed into `Entity` and `CommandSourceStack` (mixins `EntityMixin`, `CommandSourceStackMixin`). It gives you `checkPermission(Identifier)` returning `TriState`, `checkPermission(Identifier, boolean default)`, `checkPermission(Identifier, PermissionLevel default)`, and typed `checkPermission(PermissionNode<T>, T default)`.
- `PermissionNode.of(id)` / `ofInteger(id)` / `ofString(id)` / `ofCustom(id, Codec<T>, Class<T>)` give boolean, int, string and custom values (the old "options/meta" concept).
- `PermissionPredicates.require(id[, default | PermissionLevel])` for Brigadier `.requires(...)`.
- Offline players: `PermissionContext.offlinePlayer(UUID or NameAndId, server)` returns `CompletableFuture<MutablePermissionContext>`.
- Providers hook `PermissionEvents.ON_REQUEST` and `PermissionEvents.PREPARE_OFFLINE_PLAYER`.
- The vanilla level type is `net.minecraft.server.permissions.PermissionLevel` with `isEqualOrHigherThan`.
```java
static final PermissionNode<Boolean> FLY = PermissionNode.of(Identifier.fromNamespaceAndPath("mymod", "fly"));
dispatcher.register(Commands.literal("fly").requires(PermissionPredicates.require(FLY, PermissionLevel.GAMEMASTERS)).executes(...)); // PermissionLevel: ALL(0) MODERATORS(1) GAMEMASTERS(2) ADMINS(3) OWNERS(4)
if (player.checkPermission(FLY, false)) { ... }
int homes = player.checkPermission(PermissionNode.ofInteger(Identifier.fromNamespaceAndPath("mymod", "max_homes")), 3);
```
**lucko `me.lucko:fabric-permissions-api:0.7.0`** (Maven Central; fabric.mod.json id `fabric-permissions-api-v0`; package `me.lucko.fabric.api.permissions.v0`): `Permissions.check(entityOrSource, "mymod.fly"[, default | int opLevel])`, `Permissions.require("node", level)` for commands, `Options.get(...)`, plus offline-check events. The README's version matrix says 0.7.0 is for 26.1. Its Modrinth upload declares 26.1.2, 26.2 and 26.3.

**Which to use:** for new 26.3 code, use **Fabric's v1**. It needs no extra dependency and has typed values. **LuckPerms Fabric v5.5.85 implements both**: its `fabric.mod.json` depends on `fabric-permission-api-v1`, its `FabricPermissionsApiV1Listener` registers on `PermissionEvents.ON_REQUEST` and `PREPARE_OFFLINE_PLAYER`, and it jar-in-jars `me.lucko:fabric-permissions-api:0.7.0` (src: LuckPerms `fabric/build.gradle`, `fabric/src/main/resources/fabric.mod.json`). Use lucko v0 only for compatibility with older mods or providers that implement only v0. String nodes like `mymod.fly` and Identifier nodes like `mymod:fly` are different keys. Check how LuckPerms maps v1 Identifiers to node strings before you write docs for server admins (UNVERIFIED).

**LuckPerms API** (`net.luckperms:api:5.5`, Maven Central, `compileOnly`): `LuckPermsProvider.get().getUserManager().getUser(uuid)`. You rarely need it. Permission checks go through the APIs above.
