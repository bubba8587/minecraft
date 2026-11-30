<!-- dte:A2,A1 -->

# `GameTestHelper` cheat sheet

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

All positions are relative to the structure; convert with `absolutePos` and `relativePos`. Full list: `grep -n "public " common/net/minecraft/gametest/framework/GameTestHelper.java`.

- **Finish**:
  - `succeed()`
  - `succeedIf(Runnable)`: checks now and succeeds or fails.
  - `succeedWhen(Runnable)`: retries every tick until the assertion stops throwing.
  - `succeedOnTickWhen(int tick, Runnable)`
  - `succeedWhenBlockPresent(Block, pos)`
  - `succeedWhenEntityPresent` / `succeedWhenEntityNotPresent`
  - `succeedWhenEntityData(pos, type, accessor, value)`
  - `fail(String|Component[, BlockPos|Entity])`
  - `failIf(Runnable)`
  - `failIfEver(Runnable)`: runs the check on every remaining tick.
  - `assertionException(...)` builds an exception to throw yourself.
- **Scheduling**:
  - `runAfterDelay(ticks, r)`, `runAtTickTime(tick, r)`, `onEachTick(r)`, `runBeforeTestEnd(r)`, `getTick()`
  - Gotcha: `runAtTickTime`/`runAfterDelay` store runs in an `Object2LongMap<Runnable>` keyed by the Runnable (`GameTestInfo.runAtTickTimeMap`), so scheduling the same Runnable object at several ticks runs it only once, at the last tick given. Wrap it in a fresh lambda per tick (`() -> r.run()`).
  - `startSequence()` returns a `GameTestSequence`, with `.thenWaitUntil([delay,] r)`, `.thenWaitAtLeast(min, r)`, `.thenIdle(n)`, `.thenExecute(r)`, `.thenExecuteAfter(n, r)`, `.thenExecuteFor(n, r)`, `.thenSucceed()`, `.thenFail(supplier)`, `.thenTrigger()`
- **Blocks**:
  - `setBlock(pos|xyz, Block|BlockState[, Direction])`, `getBlockState`, `destroyBlock`, `placeBlock`
  - `useBlock(pos[, player[, hit]])`, `useItemOnBlock(player, item, pos)`, `placeAt(player, stack, pos, face)`
  - `pressButton`, `pullLever`, `pulseRedstone(pos, duration)`, `randomTick`, `tickBlock`, `setBiome`, `tickPrecipitation`
  - `getBlockEntity(pos, Class)`, `forEveryBlockInStructure`
- **Block assertions**:
  - `assertBlockPresent` / `assertBlockNotPresent(Block, pos)`, `assertBlock(pos, Predicate<Block>, Function<Block,Component>)`
  - `assertBlockState(pos, expected | predicate, msg)`, `assertBlockProperty(pos, Property, value)`, `assertBlockTag(TagKey, pos)`
  - `assertBlockEntityData(...)`, `assertRedstoneSignal(pos, dir, IntPredicate, Supplier<Component>)`
  - `assertSameBlockState(s)`
  - `assertContainerContains` / `assertContainerContainsSingle` / `assertContainerEmpty(pos[, item])`
  - `assertAtTickTimeContainerContains|Empty`
- **Entities**:
  - `spawn(type, pos|xyz|Vec3[, amount|reason])`, `spawnWithNoFreeWill(...)`
  - Builders: `spawnEntity(type, pos)` returns `GameTestEntityBuilder` (`.spawnReason(..).rotation(..).requirePersistence(..).spawn()`); `spawnMob(type, pos)` returns `GameTestMobBuilder` (`.withNoFreeWill().spawn()`)
  - `spawnItem(item, pos)`, `findOneEntity`, `findClosestEntity`, `findEntities`, `getEntities`
  - `kill`, `discard`, `hurt(e, DamageSource, amount)`, `killAllEntities`, `killAllEntitiesOfClass`
  - `moveTo(mob, pos)`, `walkTo(mob, pos, speed)`, `withLowHealth(e)`, `makeAboutToDrown(e)`
- **Entity assertions**:
  - `assertEntityPresent` / `assertEntityNotPresent(type[, pos|AABB|xyz][, distance])`, `assertEntitiesPresent(type, n)`
  - `assertEntityInstancePresent`, `assertEntityTouching` / `assertEntityNotTouching`
  - `assertEntityData(pos, type, Predicate)`, `assertEntityProperty(e, fn, expected, Component)`
  - `assertEntityIsHolding`, `assertEntityInventoryContains`, `assertLivingEntityHasMobEffect(e, Holder<MobEffect>, amp)`
  - `assertItemEntityPresent` / `assertItemEntityNotPresent`, `assertItemEntityCountIs`
- **Values**:
  - `assertTrue` / `assertFalse(cond, String|Component)`
  - `assertValueEqual(value, expected, name)`: note the argument order.
  - `assertValueInBetween(lo, v, hi, name)`
- **Players**:
  - `makeMockPlayer(GameType)`: an anonymous `Player`, not on a connection.
  - `makeMockServerPlayer(GameType)`: declared return type is `Player` (cast to `ServerPlayer`); not in the level and `connection` is null, so anything that sends it packets (`ServerPlayNetworking.send`, `sendSystemMessage`) NPEs.
  - `makeMockServerPlayerInLevel()`: a real `ServerPlayer` joined through `PlayerList#placeNewPlayer` on an embedded connection (packets work, attachment sync works). It is **always creative** (its `gameMode()` is overridden to `CREATIVE`, so `gameMode.destroyBlock` drops nothing; use `makeMockServerPlayer(GameType.SURVIVAL)` for survival breaking/drops), and it is `@Deprecated(forRemoval = true)` in 26.3 with no replacement yet. Walking it with `player.setOnGround(true); player.move(MoverType.SELF, vec)` emits real `step` game events (and `setShiftKeyDown(true)` makes them sneaking steps). It stays in the player list after the test: call `helper.getLevel().getServer().getPlayerList().remove(player)`. A **survival player in the level** (connected, so overlay messages work, and taking real durability damage): copy its body without the `gameMode()` override (`CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false)`, `new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation())`, `new EmbeddedChannel(new Connection(PacketFlow.SERVERBOUND))`, `placeNewPlayer(connection, player, cookie)`), then `player.setGameMode(GameType.SURVIVAL)` (bubbas_reworked_mobs `LootDisplayGameTest#player`). Every mock player is named `test-mock-player`, so select a specific one in commands by tag (`player.addTag(..)` + `@a[tag=..,limit=1]`), not by name.
  - Breaking as a player (fires `PlayerBlockBreakEvents`): `serverPlayer.gameMode.destroyBlock(helper.absolutePos(pos))`. Respawn: `getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED)`.
  - Looking: for a living entity, `Entity#pick`, `getViewVector` and `getLookAngle` use the **head** yaw (`LivingEntity#getViewYRot` returns `yHeadRot`), so `snapTo(x, y, z, yRot, xRot)` alone leaves it looking along its old head yaw (south, 0, for a new player); also call `player.setYHeadRot(yRot)` (src: common `world/entity/LivingEntity.java` `getViewYRot`; bit `LootDisplayGameTest#displayCommandPlacesAtPositionAndWhereYouLook`).
  - Projectiles: throw them like the game does, from a mock player positioned with `player.snapTo(x, y, z, yRot, xRot)` and `Projectile.spawnProjectileFromRotation(Factory::new, level, stack, player, 0, 1.5F, 0)`. In refmod a hand-built owner-less `new Snowball(level, x, y, z, stack)` with `setDeltaMovement(0, -1, 0)` dropped through a pig onto the block below without hitting it (cause not traced, UNVERIFIED); the player-thrown version hits.
- **World**: `getLevel()` (a `ServerLevel`), `setTime(ticks)`, `getHeight(Heightmap.Types, x, z)`, `getBounds()`, `getTestRotation()`, `getTestDirection()`.

Name changes that bite you: assertions throw `GameTestAssertException(Component, int tick)`, not the old `GameTestException(String)`. Use `helper.assertionException("translation.key", args)` or `Component.literal`.
