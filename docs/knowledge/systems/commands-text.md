<!-- dte:A2,A1 -->

# Commands, permissions and text Components on 26.4

Part of [Systems](README.md): scope, sources and the other parts are there.

Scope: Brigadier commands via fabric-command-api-v2, vanilla permission sets, fabric-permission-api-v1, client commands, `Component`/`Style`/`ClickEvent`/`HoverEvent` for MC 26.4 / Fabric API 0.169.3+26.4. Verified against decompiled 26.4 (`net/minecraft/commands/**`, `net/minecraft/server/permissions/**`, `net/minecraft/network/chat/**`) and the fabric-command-api-v2 4.0.4 jar (26.4); text sections first checked on 26.3.

## Registering server commands

```java
CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
    // dispatcher: CommandDispatcher<CommandSourceStack>; buildContext: CommandBuildContext (registry access for args)
    // selection: Commands.CommandSelection (ALL / DEDICATED / INTEGRATED); fields includeDedicated / includeIntegrated (widened by Fabric)
    dispatcher.register(Commands.literal("home")
        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ALL))
        .executes(ctx -> goHome(ctx.getSource(), ctx.getSource().getPlayerOrException()))
        .then(Commands.literal("set")
            .executes(ctx -> setHome(ctx.getSource())))
        .then(Commands.argument("target", EntityArgument.player())
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .executes(ctx -> goHome(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))));
});
```
(src: fabric-api fabric-command-api-v2 api/command/v2/CommandRegistrationCallback.java: `void register(CommandDispatcher<CommandSourceStack>, CommandBuildContext, Commands.CommandSelection)`)
- `Commands.literal(String)` and `Commands.argument(String, ArgumentType<T>)` (src: common net/minecraft/commands/Commands.java:375-381). Static-import them.
- Return value of `executes` = result int; `Command.SINGLE_SUCCESS` (1). Throw `CommandSyntaxException` for user errors (`new SimpleCommandExceptionType(Component.literal("...")).create()`, `DynamicCommandExceptionType`).
- Fires on every datapack reload (`/reload`) as well as server start, so registration must be idempotent and side-effect free.
- Redirects/aliases: `CommandNode<CommandSourceStack> node = dispatcher.register(...); dispatcher.register(Commands.literal("h").redirect(node));` (redirect does not carry `executes` for zero-arg; add `.executes` on the alias too).
- A `.requires(...)` on an argument node hides it from sources that fail the check: `/home <target>` from a non-op then fails to parse with `CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument()`, while `/home` alone still runs. Testing from a gametest: `Commands.getDispatcher()` is gone in 26.4; parse with `server.getCommands().parseBox().parse("home x", ParseContext.of(source)).unpack()` (throws for an unknown or forbidden command) and run with `getCommands().performPrefixedCommand(source, "home x")`; the result value comes through `source.withCallback(...)` (`gradle/shared-gametest` `TestCommands.parse`/`run` wrap both); sources: `player.createCommandSourceStack()` (that player's permissions) and `server.createCommandSourceStack()` (all permissions), plus `.withSuppressedOutput()` (verified by refmod gametest `statsCommandPrintsAndGatesOtherPlayers`).
- `EntityArgument.player()`/`players()` reject a UUID: a UUID selector sets `includesEntities`, so it fails with "Only players may be affected by this command, but the provided selector includes entities". Use a name or an `@a[...]`/`@p` selector (src: common commands/arguments/selector/EntitySelectorParser.java `parseNameOrUUID`, EntityArgument.java:116).

### CommandSourceStack essentials (src: common net/minecraft/commands/CommandSourceStack.java)

`getServer()`, `getLevel()` (ServerLevel), `getPosition()` (Vec3), `getRotation()`, `getEntity()` (@Nullable), `getEntityOrException()`, `getPlayer()` (@Nullable ServerPlayer), `getPlayerOrException()`, `isPlayer()`, `permissions()` (PermissionSet), `withPermission(...)`, `withPosition/withLevel/withEntity...`.
Feedback: `sendSuccess(Supplier<Component> msg, boolean broadcastToOps)`, `sendFailure(Component)`, `sendSystemMessage(Component)`.

### Common argument types (26.4 names)

Server commands are serialized in 26.4: every argument must be a vanilla `SerializableArgument` and every `.suggests` a `CustomSuggestion`. A raw Brigadier `IntegerArgumentType`/`StringArgumentType`/... or a bare suggestion lambda compiles, then stops the server at startup (`Invalid argument type` / `Invalid suggestion type`; `tools/vanilla-lint.py` rule `command-arg`). (src: common commands/arguments/SerializableArgument.java `castOrThrow`, commands/suggestions/CustomSuggestion.java)

Numbers and strings (`net.minecraft.commands.arguments`): `IntegerArgument.integer([min[, max]])` / `getInteger`, `LongArgument.longArg(...)` / `getLong`, `FloatArgument.floatArg(...)` / `getFloat`, `DoubleArgument.doubleArg(...)` / `getDouble`, `BooleanArgument.bool()` / `getBool`, `StringArgument.word() / string() / greedyString()` / `getString`.
Vanilla (`net.minecraft.commands.arguments`): `EntityArgument.entity()/entities()/player()/players()` + `getEntity/getEntities/getPlayer/getPlayers`; `GameProfileArgument.gameProfile()` + `getGameProfiles` (returns `Collection<NameAndId>`); `coordinates.BlockPosArgument.blockPos()` + `getLoadedBlockPos(ctx, name)` / `getBlockPos`; `coordinates.Vec3Argument.vec3()` + `getVec3`; `item.ItemArgument.item()` + `getItem` (ItemInput); `blocks.BlockStateArgument.block()`; `ComponentArgument.textComponent()` + `getResolvedComponent`; `DimensionArgument.dimension()` + `getDimension` (ServerLevel); `IdentifierArgument.id()` + `getId` (was ResourceLocationArgument); `ResourceArgument.resource(Registries.X)` + `getResource`/`getSummonableEntityType`; `ResourceOrTagArgument.resourceOrTag(Registries.X)`, `UuidArgument.uuid()`, `TimeArgument`, `MessageArgument.message()`, `CompoundTagArgument`, `NbtPathArgument`, `ParticleArgument`, `HexColorArgument`, `StringRepresentableArgument`.

### Suggestions

```java
Commands.argument("size", StringArgument.word())
    .suggests(SuggestLiteralString.suggestLiteral("small", "grand"))       // fixed list, sent to the client
Commands.argument("warp", StringArgument.word())
    .suggests(((ServerOnlyCustomSuggestion) (server, ctx, builder) ->
        SuggestionContext.suggest(WarpData.get(server).names(), builder)).toBrigadier())   // computed on the server
// same thing: SuggestionProviders.serverOnly((server, ctx, builder) -> ...)
// ids: SuggestionContext.suggestResource(Iterable<Identifier>, builder)
```
(src: common commands/suggestions/SuggestLiteralString.java, ServerOnlyCustomSuggestion.java, SuggestionProviders.java, SuggestionContext.java:219-360; `SharedSuggestionProvider` is gone). A `ServerOnlyCustomSuggestion` serializes as `AskServer`, so it works with vanilla clients (in-tree: `bubbas_infused_gems` `ModCommands`, `bubbas_totems_artifacts` `RelicCommand`).

### Custom argument types

Fabric's `ArgumentTypeRegistry` is gone in 26.4 (not in fabric-command-api-v2 4.0.4). A server argument is a vanilla `SerializableArgument<T>` (`parse(StringReader, ParseContext)`, `listSuggestions(...)`, `type()`; use it through `toBrigadier()`) whose `SerializableArgument.Type` (map codec + stream codec; `singletonType(instance)` for no parameters) is registered in `BuiltInRegistries.COMMAND_ARGUMENT_TYPE`, as `SerializableArgumentTypes.bootstrap` does for vanilla's. (src: common commands/arguments/SerializableArgument.java, SerializableArgumentTypes.java; not yet used in this repo)
- The registry is synced into the command tree sent to clients: clients without your mod cannot connect (Fabric registry sync disconnects vanilla clients). Prefer vanilla arguments (e.g. `StringArgument.word()` + custom parsing + a suggestion).

Entity selector options: `EntitySelectorOptionRegistry.register(Identifier, Component description, EntitySelectorOptions.Modifier, Predicate<EntitySelectorParser> canUse)` / `registerNonRepeatable(...)`; `FabricEntitySelectorParser` (was FabricEntitySelectorReader).

## Vanilla permissions in 26.x (no more int levels)

(src: common net/minecraft/server/permissions/)
- `PermissionLevel` enum: `ALL(0), MODERATORS(1), GAMEMASTERS(2), ADMINS(3), OWNERS(4)`; `isEqualOrHigherThan`, `byId(int)`, `CODEC` (names), `INT_CODEC`.
- `Permission`: `Permission.HasCommandLevel(PermissionLevel)`, `Permission.Atom.create("name")` / `create(Identifier)`. Constants in `Permissions`: `COMMANDS_MODERATOR, COMMANDS_GAMEMASTER, COMMANDS_ADMIN, COMMANDS_OWNER, COMMANDS_ENTITY_SELECTORS, CHAT_SEND_MESSAGES, CHAT_SEND_COMMANDS, CHAT_RECEIVE_PLAYER_MESSAGES, CHAT_RECEIVE_SYSTEM_MESSAGES`.
- `PermissionSet` (`boolean hasPermission(Permission)`, `NO_PERMISSIONS`, `ALL_PERMISSIONS`, `union`); `PermissionSetSupplier` (`PermissionSet permissions()`) implemented by `CommandSourceStack` and `ServerPlayer`.
- `PermissionCheck` (`check(PermissionSet)`, data-driven via `BuiltInRegistries.PERMISSION_CHECK_TYPE`): `CommandPermissionLevels.LEVEL_ALL / LEVEL_MODERATORS / LEVEL_GAMEMASTERS / LEVEL_ADMINS / LEVEL_OWNERS` (in `Commands` before 26.4).
- Usage:
```java
.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))  // vanilla commands use this
.requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
if (serverPlayer.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) { ... }
server.getProfilePermissions(nameAndId)  // LevelBasedPermissionSet for offline profiles; .level()
```
- Old `source.hasPermission(2)` / `player.hasPermissions(2)` do not exist: replace with the above.

## fabric-permission-api-v1 (new in 26.x Fabric API)

Purpose: a provider-agnostic permission node API (like LuckPerms' fabric-permissions-api, now in Fabric API). Mods CHECK permissions; permission/claim mods PROVIDE answers via an event. Without any provider every check returns your default. (src: fabric-api fabric-permission-api-v1 api/permission/v1/*, package-info.java)

- `PermissionContextOwner` is interface-injected on `Entity`/`Player` and `CommandSourceStack` (decompiled `CommandSourceStack implements ..., PermissionContextOwner`). Methods:
  - `TriState checkPermission(Identifier)`
  - `boolean checkPermission(Identifier, boolean defaultValue)`
  - `boolean checkPermission(Identifier, PermissionLevel defaultLevel)` (default = vanilla op level check)
  - `<T> T checkPermission(PermissionNode<T>)` / `checkPermission(node, T default)`
  - `getPermissionContext()`
- Typed nodes: `PermissionNode.of(Identifier | ns, path)` (Boolean), `ofInteger(...)`, `ofString(...)`, `ofCustom(id, Codec<T>, Class<T> | Predicate<Object>)`.
- Command predicate helpers: `PermissionPredicates.require(Identifier[, boolean default | PermissionLevel])`, `require(PermissionNode<Boolean>[, default | PermissionLevel])`.
- Context: `PermissionContext` keys `NAME, POSITION, BLOCK_POSITION, ENTITY, COMMAND_SOURCE_STACK, LEVEL, SERVER`; `PermissionContext.Type {PLAYER, ENTITY, SYSTEM, OTHER}`; `context.mutable().set(KEY, value)` for location-specific checks; `PermissionContext.create(uuid, type, PermissionLevel)`; `PermissionContext.offlinePlayer(uuid|NameAndId, server)` -> `CompletableFuture<MutablePermissionContext>`; custom keys `PermissionContext.key(Identifier)`.
- Providers: `PermissionEvents.ON_REQUEST.register((context, node) -> value or null)` (first non-null wins); `PermissionEvents.PREPARE_OFFLINE_PLAYER` to load offline data asynchronously.

```java
static final PermissionNode<Boolean> HOME_OTHERS = PermissionNode.of("mymod", "command/home/others");
static final PermissionNode<Integer> MAX_HOMES = PermissionNode.ofInteger("mymod", "max_homes");

dispatcher.register(Commands.literal("home")
    .requires(PermissionPredicates.require(Identifier.fromNamespaceAndPath("mymod", "command/home"), true))
    .then(Commands.argument("target", EntityArgument.player())
        .requires(PermissionPredicates.require(HOME_OTHERS, PermissionLevel.GAMEMASTERS))
        .executes(...)));

int max = player.checkPermission(MAX_HOMES, 3);
boolean ok = player.getPermissionContext().mutable()
        .set(PermissionContext.BLOCK_POSITION, pos)
        .checkPermission(Identifier.fromNamespaceAndPath("mymod", "build"), true);
```
Note: `require(PermissionNode<Boolean>, PermissionLevel)` evaluates the vanilla level as the default; `require(Identifier)` with no default denies when no provider answers.

## Client commands (fabric-command-api-v2 client)

```java
ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
    dispatcher.register(ClientCommands.literal("coords")
        .requires(FabricClientCommandSource::attended)   // only when the user typed it (not via a server-sent ClickEvent)
        .executes(ctx -> {
            FabricClientCommandSource src = ctx.getSource();
            src.sendFeedback(Component.literal(src.getPlayer().blockPosition().toShortString()));
            return 1;
        }));
});
```
(src: fabric-api fabric-command-api-v2/src/client/.../ClientCommands.java, FabricClientCommandSource.java)
- `ClientCommands` (was `ClientCommandManager`): `literal`, `argument`, `getActiveDispatcher()`, `refreshCommandCompletions()`.
- Client command arguments are not serialized: Brigadier types (`IntegerArgumentType.integer()`, `StringArgumentType.greedyString()`) still work there (Fabric's own client `help` command uses `StringArgumentType.greedyString()` in 26.4). The server rule above applies only to `CommandRegistrationCallback` commands.
- `FabricClientCommandSource` (extends `SuggestionContext` in 26.4): `sendFeedback`, `sendError`, `getClient()`, `getPlayer()` (LocalPlayer), `getLevel()` (ClientLevel), `getEntity()`, `getPosition()`, `getRotation()`, `getMeta(String)`, `attended()`.
- Client commands run on the client game thread (keep them light). Precedence between a client command and a same-named server command is explicitly unspecified (Fabric intends server commands to win in future): pick unique names. Gate destructive/privileged client commands with `attended()`. (src: ClientCommands.java javadoc)

## Text: Component, Style, events

(src: common net/minecraft/network/chat/Component.java, MutableComponent.java, Style.java, ClickEvent.java, HoverEvent.java)

Factories: `Component.literal(s)`, `translatable(key)`, `translatable(key, Object... args)` (args may be Components), `translatableWithFallback(key, fallback[, args])`, `translatableEscape`, `empty()`, `keybind(name)`, `nbt(...)`, `score(...)`, `selector(...)`, `object(ObjectInfo[, fallback])` (sprite/player-head object components), `nullToEmpty(s)`, `translationArg(Date|UUID|Identifier|ChunkPos|URI|Message)`. Shared: `CommonComponents` (`EMPTY`, `NEW_LINE`, `SPACE`, `GUI_DONE`, `GUI_YES`, ...), `ComponentUtils`.

MutableComponent: `append(String|Component)`, `withStyle(ChatFormatting...)`, `withStyle(UnaryOperator<Style>)`, `withStyle(Style)`, `withColor(int rgb | TextColor)`, `withoutShadow()`, `setStyle`, `copy()` (on Component).
Style: `Style.EMPTY.withColor(ChatFormatting|int|TextColor)`, `withShadowColor(argb)`, `withBold/withItalic/withUnderlined/withStrikethrough/withObfuscated(Boolean)`, `withClickEvent(ClickEvent)`, `withHoverEvent(HoverEvent)`, `withInsertion(String)`, `withFont(FontDescription)`, `applyFormat(ChatFormatting)`.

ClickEvent / HoverEvent are sealed-style interfaces with records (since 1.21.5), not `new ClickEvent(Action, String)`:
```java
MutableComponent link = Component.literal("[Teleport]").withStyle(s -> s
        .withColor(ChatFormatting.AQUA)
        .withClickEvent(new ClickEvent.RunCommand("/home"))
        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("mymod.tooltip.home"))));
```
- `ClickEvent.OpenUrl(URI)`, `OpenFile(String path)` (client-only, not allowed from server), `RunCommand(String)`, `SuggestCommand(String)`, `ChangePage(int)`, `CopyToClipboard(String)`, `ShowDialog(Holder<Dialog>)`, `Custom(Identifier id, Optional<Tag> payload)`.
- `HoverEvent.ShowText(Component)`, `ShowItem(ItemStackTemplate)` (not ItemStack in 26.x), `ShowEntity(HoverEvent.EntityTooltipInfo(EntityType<?>, UUID, @Nullable Component name))`.
- JSON (datapacks, `/tellraw`): snake_case keys `click_event` / `hover_event` with `"action"`; e.g. `{"text":"x","click_event":{"action":"run_command","command":"/home"},"hover_event":{"action":"show_text","value":"hi"}}`; `open_url` uses `"url"`, `change_page` `"page"`, `copy_to_clipboard` `"value"`, `show_dialog` `"dialog"`, `custom` `"id"` + `"payload"`; `show_entity` uses `"id"`, `"uuid"`, `"name"`. (Style codec fields: `color, shadow_color, bold, italic, underlined, strikethrough, obfuscated, click_event, hover_event, insertion, font`.)
- Codecs: `ComponentSerialization.CODEC`, `ComponentSerialization.STREAM_CODEC`.
- `RunCommand` from chat/books/dialogs runs as the clicking player via `ClientPacketListener#sendUnattendedCommand`: the client shows a confirmation screen when the command fails to parse, needs a signature (signed message args), or needs elevated permissions (`multiplayer.confirm_command.*`). (src: client multiplayer/ClientPacketListener.java:2565) Client commands gated by `.requires(FabricClientCommandSource::attended)` will not run from server-sent click events.
- Translations: put keys in `assets/<modid>/lang/en_us.json`. On server-only mods clients do not have your lang file: send `Component.literal`, or use `translatableWithFallback(key, fallback)`, or a server-side translation library.

## Where to look

- Vanilla command implementations: `net/minecraft/server/commands/*.java` (e.g. `TeleportCommand`, `GiveCommand`) for idiomatic argument use.
- fabric-api `fabric-command-api-v2/src/testmod/.../CommandTest.java`, `CustomArgumentTest.java`, `EntitySelectorGameTest.java`; `testmodClient/.../ClientCommandTest.java`.
- fabric-api `fabric-permission-api-v1/src/testmod/.../PermissionTestMod.java`, `example/PermissionMap.java` (example provider).
- fabric-docs `develop/commands/{basics,arguments,suggestions}.md`, `develop/text-and-translations.md`.
