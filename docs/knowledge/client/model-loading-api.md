<!-- dte:A2,A1 -->

# Fabric Model Loading API (fabric-model-loading-api-v1)

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

Package `net.fabricmc.fabric.api.client.model.loading.v1`. Note from the 26.1 blog: this module (and FRAPI) lagged at 26.1 launch; on 26.3 it is present and functional. (src: fapi:fabric-model-loading-api-v1 client + testmodClient `ModelTestModClient.java`)

## Plugins

```java
public static final ExtraModelKey<BlockStateModel> HALF_RED_SAND = ExtraModelKey.create(() -> "modid:half_red_sand");

ModelLoadingPlugin.register(ctx -> {
    // extra model, baked alongside everything else
    ctx.addModel(HALF_RED_SAND, SimpleUnbakedExtraModel.blockStateModel(Identifier.fromNamespaceAndPath("modid", "half_red_sand")));

    // supply blockstate models in code instead of a blockstate JSON
    ctx.registerBlockStateResolver(ModBlocks.MY_CROP, rc -> {
        BlockStateModel.UnbakedRoot m = new SingleVariant.Unbaked(new Variant(Identifier.fromNamespaceAndPath("modid", "block/crop"))).asRoot();
        for (BlockState s : rc.block().getStateDefinition().getPossibleStates()) rc.setModel(s, m);
    });

    // modify vanilla / other mods
    ctx.modifyBlockModelOnLoad().register(ModelModifier.OVERRIDE_PHASE, (model, mc) ->
            mc.state().is(Blocks.OAK_FENCE) ? model : model);
    ctx.modifyBlockModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, mc) ->
            mc.state() == Blocks.GOLD_BLOCK.defaultBlockState() ? new MyWrapper(model) : model);
    ctx.modifyItemModelOnLoad().register(ModelModifier.WRAP_PHASE, (clientItem, mc) ->
            mc.itemId().equals(ItemIds.BONE_MEAL.identifier())
                ? new ClientItem(ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath("modid", "item/emerald")), clientItem.properties(), clientItem.registrySwapper())
                : clientItem);
});
```
- `Context`: `registerBlockStateResolver(Block, BlockStateResolver)`, `addModel(ExtraModelKey<T>, UnbakedExtraModel<T>)`, events `modifyModelOnLoad()` (`UnbakedModel`, ctx `id()`), `modifyBlockModelOnLoad()` / `modifyBlockModelBeforeBake()` (`BlockStateModel.UnbakedRoot`, ctx `state()`[, `baker()`]), `modifyBlockModelAfterBake()` (`BlockStateModel`, ctx `state()`, `sourceModel()`, `baker()`), `modifyItemModelOnLoad()` (`ClientItem`, ctx `itemId()`), `modifyItemModelBeforeBake()` (`ItemModel.Unbaked`, ctx `itemId()`, `bakingContext()`, `transformation()`), `modifyItemModelAfterBake()` (`ItemModel`, + `sourceModel()`).
- Phases: `ModelModifier.OVERRIDE_PHASE` -> `DEFAULT_PHASE` -> `WRAP_PHASE` -> `WRAP_LAST_PHASE`.
- `PreparableModelLoadingPlugin.register(DataLoader<T>, (data, ctx) -> ...)` to load data (e.g. JSON from resources) asynchronously before the plugin runs.
- `SimpleUnbakedExtraModel.blockStateModel(id[, ModelState])` or `new SimpleUnbakedExtraModel<>(id, (resolvedModel, baker) -> T)`; custom `UnbakedExtraModel<T>`: `resolveDependencies(Resolver)` + `T bake(ModelBaker)`.
- Wrappers: `WrapperBlockStateModel` (override `emitQuads`, `createGeometryKey`, ...), `WrapperUnbakedModel`, `WrapperUnbakedRootBlockStateModel`, `WrapperUnbakedItemModel`, `WrapperBakedItemModel`; `CompositeBlockStateModel`.
- Hooking a reload listener after models: `ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id, listener)` + `addListenerOrdering(ResourceReloaderKeys.Client.MODELS, id)` (fabric-resource-loader-v1).

## Custom JSON model formats (`UnbakedModel`)

`UnbakedModelDeserializer.register(Identifier.fromNamespaceAndPath("modid", "builtin_mesh"), new MyDeserializer())`; any model JSON with `"fabric:type": "modid:builtin_mesh"` is parsed by `UnbakedModel deserialize(JsonObject, JsonDeserializationContext)`. A common pattern (testmod `SimpleUnbakedModelDeserializer`) returns `new CuboidModel(UnbakedGeometry elements, GuiLight, Boolean ao, ItemTransforms, TextureSlots.Data, Identifier parent)` with custom `UnbakedGeometry` whose `QuadCollection bake(TextureSlots, ModelBaker, ModelState, ModelDebugName)` builds a FRAPI mesh (`model-loading-api.md#fabric-renderer-api-frapi-meshes`).
```json
{ "fabric:type": "modid:builtin_mesh", "parent": "block/block",
  "textures": { "frame": "block/obsidian", "particle": "#frame" }, "mesh": "frame" }
```

## Custom blockstate model types (`CustomUnbakedBlockStateModel`)

`CustomUnbakedBlockStateModel.register(Identifier.fromNamespaceAndPath("modid", "biome_dependent"), MyUnbaked.CODEC)`; the unbaked record implements `CustomUnbakedBlockStateModel` (`codec()`, `resolveDependencies(Resolver)`, `BlockStateModel bake(ModelBaker)`), and nested vanilla variants decode with `BlockStateModel.Unbaked.CODEC`. Used in blockstate JSON:
```json
{ "variants": { "": {
    "fabric:type": "modid:biome_dependent",
    "regular_model": { "model": "block/stone" },
    "biome_model":   { "model": "block/gold_block" },
    "biome_tag": "is_river" } } }
```
The baked `BlockStateModel` implements `emitQuads(QuadEmitter, BlockAndTintGetter, BlockPos, BlockState, RandomSource, Predicate<Direction> cullTest)` (FRAPI default method on vanilla interface), `createGeometryKey(...)` (return a value-equal key for caching identical geometry or null), `particleMaterial(level, pos, state)`, `materialFlags(...)`, plus vanilla `collectParts(RandomSource, List<BlockStateModelPart>)`, `particleMaterial()`, `materialFlags()`. Full example: fapi:fabric-renderer-api-v1 testmodClient `BiomeDependentBlockStateModel.java`, `FrameBlockStateModel.java`, `PillarBlockStateModel.java`.

## Fabric Renderer API (FRAPI) meshes

Package `net.fabricmc.fabric.api.client.renderer.v1` (src: fapi:fabric-renderer-api-v1 client + testmodClient `PillarGeometry.java`).
```java
public record PillarGeometry() implements UnbakedGeometry {
    @Override public QuadCollection bake(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
        MutableMesh mesh = Renderer.get().mutableMesh();
        QuadEmitter e = mesh.emitter();
        e.pushTransform(ModelStateHelper.asQuadTransform(state, baker.materials()));     // apply blockstate rotation
        Material.Baked mat = baker.materials().get(Objects.requireNonNull(textures.getMaterial("pillar")), name);
        for (Direction side : Direction.values()) {
            e.square(side, 0, 0, 1, 1, 0).materialBake(mat, MutableQuadView.BAKE_LOCK_UV).emit();
        }
        e.popTransform();
        return new MeshQuadCollection(mesh.immutableCopy());
    }
}
```
- `Renderer.get()`: `mutableMesh()`, `quadEmitter(Consumer<MutableQuadView>)`, `altModelBlockRenderer(ao, cull, blockColors)`. Indigo is the default implementation; Sodium registers its own (`Renderer.register`).
- `QuadEmitter`/`MutableQuadView`: `pos(i, x, y, z)`, `uv(i, u, v)`, `uvUnitSquare()`, `color(i, argb)`, `multiplyColor`, `normal(i, ...)`, `lightmap(i, packed)`, `minLightmap`, `square(face, left, bottom, right, top, depth)`, `nominalFace`, `cullFace`, `materialBake(Material.Baked, flags)` (sets sprite UVs, atlas, animated flag, chunk layer, item render types), `chunkLayer(ChunkSectionLayer)`, `emissive(bool)`, `shadeMode(ShadeMode.VANILLA|ENHANCED)`, `ambientOcclusion(TriState)`, `shadeDirectionOverride(Direction)`, `tintIndex(i)`, `foilType(...)`, `tag(int)`, `copyFrom`, `fromBakedQuad(BakedQuad)`, `emit()`, `pushTransform(QuadTransform)`/`popTransform()` (a `QuadTransform` returning false drops the quad). Bake flags: `BAKE_LOCK_UV`, `BAKE_ROTATE_90/180/270`, `BAKE_NORMALIZED`, `BAKE_FLIP_U/V`.
- `ModelHelper`, `ModelStateHelper`, `SpriteFinder` (`SpriteFinderGetter`), `FabricBlockModelRenderState`/`FabricLayerRenderState` for item/block render-state hooks.
- Compatibility: Sodium implements FRAPI, so FRAPI models render the same with and without Sodium; Iris handles FRAPI quads via Sodium.
