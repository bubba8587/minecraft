<!-- dte:A2,A1 -->

# Entity spawning, projectiles, events, rendering pointers

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Spawning

### Manual

```java
MyMob mob = ModEntityTypes.MY_MOB.create(level, EntitySpawnReason.TRIGGERED);   // nullable
mob.snapTo(x, y, z, yRot, xRot);  level.addFreshEntity(mob);           // snapTo replaced moveTo (also snapTo(Vec3), snapTo(BlockPos, yRot, xRot))
ModEntityTypes.MY_MOB.spawn(serverLevel, pos, EntitySpawnReason.COMMAND);         // create + finalizeSpawn + add
```

### Natural spawns (Fabric biome API)

```java
// src: fapi fabric-biome-api-v1 BiomeModifications.addSpawn
BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE, ModEntityTypes.MINI_GOLEM, 10, 1, 3); // weight, min, max
// selectors: all(), vanilla(), foundInOverworld(), foundInTheNether(), foundInTheEnd(), tag(TagKey<Biome>), includeByKey(...), excludeByKey(...), spawnsOneOf(...)
// full API: BiomeModifications.create(id).add(ModificationPhase.ADDITIONS, selector, ctx -> ctx.getMobSpawnSettings().addSpawn(category, new MobSpawnSettings.SpawnerData(type, IntProvider count), weight))
```
Data-driven alternative (fabric biome modifiers, registry `fabric:biome_modifier`): `BiomeModifiers.addSpawns(HolderSet<Biome>, List<Weighted<MobSpawnSettings.SpawnerData>>)`, `removeSpawns(biomes, HolderSet<EntityType<?>>)` generated via datagen (fapi testmod WorldgenProvider). Vanilla 26.3 also lets datapacks set spawns through the `minecraft:gameplay/natural_mob_spawns` environment attribute (worldgen/datapack doc).

### Spawn placement (where a natural spawn may be placed)

Either `FabricEntityType.Builder.createMob(...).spawnPlacement(type, heightmap, predicate)` (`entities.md#registering-an-entity-type`) or:
```java
SpawnPlacements.register(ModEntityTypes.MINI_GOLEM, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
        Animal::checkAnimalSpawnRules);   // widened to public by fabric-transitive-access-wideners-v1
// SpawnPlacementTypes: NO_RESTRICTIONS, IN_WATER, IN_LAVA, ON_GROUND; predicates: Mob::checkMobSpawnRules, Monster::checkMonsterSpawnRules, Animal::checkAnimalSpawnRules
```
Animals also need the spawn block in `#minecraft:animals_spawnable_on` (data) for `checkAnimalSpawnRules`.

### Spawn egg

`new Item.Properties().spawns(ModEntityTypes.MINI_GOLEM).dispensed(DispenseBehaviorIds.SPAWN_EGG)` with `SpawnEggItem::new`, add to `CreativeModeTabs.SPAWN_EGGS` (`items.md#spawn-eggs-block-items-buckets-misc-item-types`).

## Projectiles

```java
// docsref/projectile/HotTaterEntity.java + HotTaterItem.java (signatures checked on 26.4)
public class HotTaterEntity extends ThrowableItemProjectile {   // ...projectile.throwableitemprojectile
    public HotTaterEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) { super(type, level); }
    public HotTaterEntity(Level level, LivingEntity owner, ItemStack stack) { super(ModEntityTypes.HOT_TATER, owner, level, stack); }
    public HotTaterEntity(Level level, double x, double y, double z, ItemStack stack) { super(ModEntityTypes.HOT_TATER, x, y, z, level, stack); }
    @Override protected Item getDefaultItem() { return ModItems.HOT_TATER; }
    @Override protected void onHitEntity(EntityHitResult hit) { super.onHitEntity(hit); if (!level().isClientSide()) hit.getEntity().igniteForSeconds(5); }
    @Override protected void onHitBlock(BlockHitResult hit) { super.onHitBlock(hit); }
    @Override protected void onHit(HitResult hit) { super.onHit(hit); if (!level().isClientSide()) discard(); }   // else it lies there forever
}
// type: EntityType.Builder.<HotTaterEntity>of(HotTaterEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10)

public class HotTaterItem extends Item implements ProjectileItem {            // + .dispensed(DispenseBehaviorIds.DEFAULT_PROJECTILE) on its Properties => dispenser support
    @Override public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction dir) {
        return new HotTaterEntity(level, pos.x(), pos.y(), pos.z(), stack);
    }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
            Projectile.spawnProjectileFromRotation(HotTaterEntity::new, sl, stack, player, 0.0F, 1.5F, 1.0F); // (factory, level, stack, shooter, yOffset, power, uncertainty)
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
```
Other bases: `ThrowableProjectile`, `AbstractArrow` (`projectile.arrow`), `AbstractHurtingProjectile` (`projectile.hurtingprojectile`, fireballs). `Projectile.spawnProjectileUsingShoot(...)`, `spawnProjectile(projectile, level, stack[, Consumer])`. Client: `EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntityTypes.HOT_TATER, ThrownItemRenderer::new)` (26.4) (client/renderer/entity/EntityRenderers.java, access-widened by Fabric).

## Fabric entity events (fapi fabric-entity-events-v1)

- `ServerLivingEntityEvents`: `ALLOW_DAMAGE` (`boolean allowDamage(LivingEntity, DamageSource, float)`), `AFTER_DAMAGE` (`(entity, source, baseDamageTaken, damageTaken, blocked)`), `ALLOW_DEATH`, `AFTER_DEATH` (`(entity, source)`), `MOB_CONVERSION`.
- `ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY`.
- `ServerEntityLevelChangeEvents.AFTER_ENTITY_CHANGE_LEVEL` / `AFTER_PLAYER_CHANGE_LEVEL` (renamed from `ServerEntityWorldChangeEvents`).
- `ServerPlayerEvents`: `COPY_FROM`, `AFTER_RESPAWN`, `JOIN`, `LEAVE`, `ALLOW_DEATH`.
- `EntitySleepEvents` (10 events: `ALLOW_SLEEPING`, `START_SLEEPING`, `STOP_SLEEPING`, `ALLOW_BED`, `ALLOW_NEARBY_MONSTERS`, `ALLOW_RESETTING_TIME`, `MODIFY_SLEEPING_DIRECTION`, `ALLOW_SETTING_SPAWN`, `SET_BED_OCCUPATION_STATE`, `MODIFY_WAKE_UP_POSITION`), `EntityElytraEvents.ALLOW` / `CUSTOM`.
- `effect/ServerMobEffectEvents`: `ALLOW_ADD`, `BEFORE_ADD`, `AFTER_ADD`, `ALLOW_EARLY_REMOVE`, `BEFORE_REMOVE`, `AFTER_REMOVE`.
- Interaction: `UseEntityCallback`, `AttackEntityCallback` (fabric-events-interaction-v0). Lifecycle load/unload: `ServerEntityEvents.ENTITY_LOAD` / `ENTITY_UNLOAD` `(entity, level)` (fabric-lifecycle-events-v1).

## Client rendering pointers (see client doc)

- `EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, Renderer::new)` in a `ClientModInitializer` (26.4 form).
- Model layers: `ModelLayerRegistry.registerModelLayer(ModelLayerLocation, TexturedLayerDefinitionProvider)` (renamed from `EntityModelLayerRegistry` in 26.1).
- Renderers use render states: `MobRenderer<E, S extends LivingEntityRenderState, M>` with `createRenderState()`, `extractRenderState(entity, state, partialTick)`, `getTextureLocation(S)` (docsref client `entity/renderer/MiniGolemEntityRenderer.java`). Baby/adult model split changed in 26.1 (primer "Entity Textures and Adult/Baby Models").
- Textures `assets/<ns>/textures/entity/...`; extra layers: `LivingEntityRenderLayerRegistrationCallback` (renamed from `LivingEntityFeatureRendererRegistrationCallback`).

## Data-driven entity content (no code)

Mob variants (`wolf_variant`, `pig_variant`, `cat_variant`, `cow_variant`, `chicken_variant`, `frog_variant`, `zombie_nautilus_variant`), sound variants (`*_sound_variant`, 26.1), painting variants, sulfur cube archetypes (26.2), trial spawner configs, damage types, loot tables, entity tags. Adding a variant for a vanilla mob = JSON only (datapack doc). A custom mob with its own variant registry = `DynamicRegistries.registerSynced(...)` + a data component/synced data holding `Holder<YourVariant>`.
