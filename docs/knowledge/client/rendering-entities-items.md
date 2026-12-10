<!-- dte:A2,A1 -->

# Entity, block entity and item rendering

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Entity rendering

### Renderer + render state + model  **(ran)**

```java
public class DemoEntityRenderer extends EntityRenderer<DemoEntity, DemoEntityRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("modid", "demo"), "main");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("modid", "textures/entity/demo.png");
    private final Model model;

    public static class State extends EntityRenderState { public float spin; }

    public static class Model extends EntityModel<State> {
        private final ModelPart cube;
        public Model(ModelPart root) { super(root); cube = root.getChild("cube"); }
        @Override public void setupAnim(State s) { super.setupAnim(s); cube.yRot = s.spin; }   // radians
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cube", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -16, -8, 16, 16, 16),
                PartPose.offset(0, 24, 0));
        return LayerDefinition.create(mesh, 64, 64);           // texture size
    }

    public DemoEntityRenderer(EntityRendererProvider.Context ctx) { super(ctx); model = new Model(ctx.bakeLayer(LAYER)); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(DemoEntity e, State s, float partialTicks) {
        super.extractRenderState(e, s, partialTicks);          // fills x/y/z, ageInTicks, lightCoords, outlineColor, nameTag...
        s.spin = s.ageInTicks * 0.1f;
    }
    @Override public void submit(State s, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
        ps.pushPose();
        ps.scale(-1, -1, 1); ps.translate(0, -1.501f, 0);     // standard model-space flip (as LivingEntityRenderer)
        c.submitModel(model, s, ps, model.renderType(TEXTURE), s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
        ps.popPose();
        super.submit(s, ps, c, cam);                          // name tag, leash, fire
    }
}
// ClientModInitializer:
ModelLayerRegistry.registerModelLayer(DemoEntityRenderer.LAYER, DemoEntityRenderer::createLayer);
EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.DEMO, DemoEntityRenderer::new);   // 26.4 form
```
- `EntityRenderer<T extends Entity, S extends EntityRenderState>`: `createRenderState()`, `extractRenderState(T, S, float partialTicks)`, `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`, `shouldRender(...)`, `getRenderOffset(S)`, `getShadowRadius(S)`, `getNameTag(T)`, `finalizeRenderState(T, S)`. (src: client `renderer/entity/EntityRenderer.java`)
- Living mobs: `extends MobRenderer<E, S extends LivingEntityRenderState, M extends EntityModel<? super S>>` with ctor `super(ctx, new MyModel(ctx.bakeLayer(LAYER)), shadowRadius)` and `getTextureLocation(S)`; `LivingEntityRenderer` handles the flip, body rotation, hurt overlay, layers (`addLayer(new MyLayer(this))`, `RenderLayer#submit(PoseStack, SubmitNodeCollector, int light, S, float yRot, float xRot)`). `AgeableMobRenderer` for baby models.
- `LivingEntityRenderState` fields commonly used: `walkAnimationPos`, `walkAnimationSpeed`, `yRot` (head yaw, degrees), `xRot` (pitch, degrees), `bodyRot`, `ageInTicks`, `isBaby`, `hasRedOverlay`. Convert degrees with `Mth.DEG_TO_RAD` (the fabric-docs MiniGolem uses `RAD_TO_DEG`, which is wrong).
- Keyframe animations: `AnimationDefinition` + `KeyframeAnimation anim = DEF.bake(root)`; in `setupAnim`: `anim.apply(state.someAnimationState, state.ageInTicks)`; copy `AnimationState` in extract with `state.animState.copyFrom(entity.animState)`.
- `EntityRenderers.register(Registry<EntityRendererProvider<?>>, EntityType<? extends T>, EntityRendererProvider<T>)` is vanilla (public through Fabric's transitive AW); 26.4 added the registry argument: pass `BuiltInClientRegistries.ENTITY_RENDERER`. `EntityRendererRegistry` (Fabric) is `@Deprecated` and forwards.
- Entities that must reach the client must not be `Marker`-like: vanilla `Marker` throws `"Markers should never be sent"` when tracked.
- `EntityRendererProvider.Context`: `bakeLayer(loc)`, `getModelSet()`, `getItemModelResolver()`, `getBlockModelResolver()`, `getEntityRenderDispatcher()`, `getEquipmentRenderer()`, `getEquipmentAssets()`, `getAtlas(id)`, `getSprites()`, `getFont()`, `getResourceManager()`, `getPlayerSkinRenderCache()`, `getMapRenderer()`.
- Add a layer to vanilla/other renderers: `LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, ctx) -> { if (renderer instanceof AvatarRenderer r) helper.register(new MyLayer(r)); })` (was `LivingEntityFeatureRendererRegistrationCallback`). Players render via `AvatarRenderer`.
- Armor for custom armor items: `ArmorRenderer.register((poseStack, collector, stack, humanoidState, slot, light, contextModel) -> ..., items)`; armor model layers: `ModelLayerRegistry.registerArmorModelLayers(ArmorModelSet<ModelLayerLocation>, provider)`. Vanilla equipment textures/models: `assets/<ns>/equipment/<id>.json` (`EquipmentClientInfo`) referenced from the `equippable` component's `asset_id`.
- Cape toggle: `LivingEntityFeatureRenderEvents.ALLOW_CAPE_RENDER` `(AvatarRenderState) -> boolean`.

### Block entity renderers

(src: client `renderer/blockentity/BlockEntityRenderer.java`, `CampfireRenderer.java`; compiled, not registered in the run)
```java
public class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public String label = "";
    }
    private final Font font; private final ItemModelResolver items;
    public PedestalRenderer(BlockEntityRendererProvider.Context ctx) { font = ctx.font(); items = ctx.itemModelResolver(); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(PedestalBlockEntity be, State s, float partialTicks, Vec3 cameraPos,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, cameraPos, breakProgress); // blockPos, lightCoords, breakProgress
        items.updateForTopItem(s.item, be.getItem(), ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
        s.label = be.getLabel();
    }
    @Override public void submit(State s, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
        ps.pushPose();
        ps.translate(0.5f, 1.2f, 0.5f);
        ps.rotate(Axis.YP.rotationDegrees(45));                // NOT mulPose(quaternion)
        s.item.submit(ps, c, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        ps.rotateDegrees(Axis.XP, 180); ps.scale(1 / 48f, 1 / 48f, 1 / 48f);
        c.submitText(ps, -font.width(s.label) / 2f, -20, Component.literal(s.label).getVisualOrderText(), false,
                Font.DisplayMode.NORMAL, s.lightCoords, 0xFFFFFFFF, 0, 0);
        ps.popPose();
    }
}
// ClientModInitializer:
BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
        ModBlockEntities.PEDESTAL, PedestalRenderer::new);   // 26.4 form
```
- Interface methods: `createRenderState()`, `extractRenderState(T, S, float, Vec3 cameraPos, CrumblingOverlay)`, `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`, `shouldRenderOffScreen()`, `getViewDistance()` (default 64), `shouldRender(T, Vec3)`.
- `BlockEntityRendererProvider.Context` record: `blockEntityRenderDispatcher()`, `blockModelResolver()`, `itemModelResolver()`, `entityRenderer()`, `entityModelSet()`, `font()`, `sprites()`, `playerSkinRenderCache()`, `bakeLayer(loc)`.
- `BlockEntityRendererRegistry` (Fabric) is `@Deprecated`; `BlockEntityRenderers.register(registry, type, provider)` is public via transitive AW.
- `submitText(PoseStack, x, y, FormattedCharSequence, dropShadow, Font.DisplayMode NORMAL|SEE_THROUGH|POLYGON_OFFSET, light, argb, backgroundArgb, outlineArgb)`; `submitModel(model, state, ps, renderType, light, overlay, outlineColor)` or the 9-arg form `(..., tint, @Nullable UvMapping, outline)` or `(model, state, ps, light, overlay, tint, SpriteId, SpriteGetter, outline)`; `submitModelPart(...)`, `submitBlockModel(...)`, `submitMovingBlock(...)`, `submitShapeOutline(ps, VoxelShape, renderType, argb, width, afterTerrain)`, `submitItem(...)`, `submitNameTag(...)`, `submitShadow(...)`, `submitCustomGeometry(ps, renderType, (pose, vc) -> ...)`. `collector.order(int)` returns an ordered sub-collector for layering within a phase. (src: client `renderer/OrderedSubmitNodeCollector.java`)
- Sodium: block entities are collected per chunk section; to skip rendering conditionally use Sodium's `BlockEntityRenderHandler.instance().addRenderPredicate(type, predicate)` (`rendering-sodium-iris.md`).

### Model layers

`ModelLayerRegistry.registerModelLayer(ModelLayerLocation, TexturedLayerDefinitionProvider)` (`LayerDefinition createLayerDefinition()`); was `EntityModelLayerRegistry` (src: fapi:fabric-rendering-v1 `ModelLayerRegistry.java`). Bake with `ctx.bakeLayer(loc)` / `Minecraft.getInstance().getEntityModels().bakeLayer(loc)`. Duplicate registration throws.

## Item rendering outside GUI, special item renderers

- Render an item stack in world/BER: `ItemModelResolver#updateForTopItem(ItemStackRenderState, ItemStack, ItemDisplayContext, @Nullable Level, @Nullable ItemOwner, int seed)` during extraction, then `state.submit(poseStack, collector, light, overlay, outlineColor)`; also `updateForLiving`, `updateForNonLiving`.
- Special (code-driven) item renderers referenced by `{"type": "minecraft:special", "base": "<model for particles/transforms>", "model": {"type": "modid:foo", ...}}` in the item model definition: implement `SpecialModelRenderer<T>` (`submit(@Nullable T arg, PoseStack, SubmitNodeCollector, int light, int overlay, boolean hasFoil, int outlineColor)`, `getExtents(Consumer<Vector3fc>)`, `@Nullable T extractArgument(ItemStack)`) plus a `SpecialModelRenderer.Unbaked<T>` record with a `MapCodec` (`bake(BakingContext ctx)` with `ctx.entityModelSet()`, `ctx.sprites()`, `ctx.playerSkinRenderCache()`; `type()` returns the codec). Register the codec in client init: `Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Identifier.fromNamespaceAndPath("modid", "foo"), MyUnbaked.MAP_CODEC);` (26.4; `SpecialModelRenderers.ID_MAPPER` is gone). Vanilla types: `bell, banner, book, conduit, chest, copper_golem_statue, head, player_head, shulker_box, shield, trident, decorated_pot, end_cube`. (src: client `renderer/special/*`; fabric-docs `item/shield/GuiditeShieldSpecialRenderer.java` - its 10-arg `submitModel(..., null)` call does not match 26.3; use the 9-arg sprite overload.)
- Built-in block models (non-JSON block rendering, e.g. heads, banners; used for blocks rendered as moving blocks, in minecarts, item frames): `BuiltInBlockModelsCallback.EVENT.register(builder -> ...)` with `BuiltInBlockModels.special(unbakedSpecial[, transformation])`, `createAir(builder, block)` (src: fapi:fabric-rendering-v1 `BuiltInBlockModelsCallback.java`, client `renderer/block/BuiltInBlockModels.java`).
