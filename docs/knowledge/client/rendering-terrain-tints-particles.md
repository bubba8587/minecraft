<!-- dte:A2,A1 -->

# Chunk render layers, tints, particles, fluids, atlases

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Chunk (terrain) render layers: solid / cutout / translucent

- 26.1+: the `ChunkSectionLayer` (`SOLID`, `CUTOUT`, `TRANSLUCENT`) is chosen **per baked quad** from the pixels of the sprite region the quad uses: any partially-alpha pixel -> TRANSLUCENT; only fully transparent + opaque pixels -> CUTOUT; opaque -> SOLID (src: client `renderer/chunk/ChunkSectionLayer.java#byTransparency`, `resources/model/cuboid/FaceBakery.java#computeMaterialTransparency`, `com/mojang/blaze3d/platform/Transparency.java`). There is no `BlockRenderLayerMap`/`ChunkSectionLayerMap` in Fabric API 26.3.
- Force translucency in the model's texture map (vanilla stained glass does this):
```json
"textures": {
  "pane": { "sprite": "minecraft:block/light_blue_stained_glass", "force_translucent": true }
}
```
  (`Material` codec: either a plain id string or `{"sprite": id, "force_translucent": bool}`; src: client `resources/model/sprite/Material.java`, assets `models/block/*stained_glass*.json`.) There is no "force cutout": make the texture fully opaque/fully transparent.
- In code (FRAPI): `MutableQuadView#chunkLayer(ChunkSectionLayer)`; `materialBake(material, flags)` computes it automatically.
- Leaves: `Options#cutoutLeaves()` makes leaves cutout or opaque; FRAPI `FabricBlockStateModel#emitQuads` forces `SOLID` when `ModelBlockRenderer.forceOpaque(...)` says so.
- Item rendering picks `Sheets.cutout*/translucent*ItemSheet` render types the same way.
- Block also needs `BlockBehaviour.Properties#noOcclusion()` (common side) for see-through blocks, otherwise neighbor faces get culled.

## Block and item tints

- Blocks: `BlockColorRegistry.register(List<BlockTintSource> layers, Block... blocks)` (list index = model `tintindex`), or `BlockColorRegistry.register(BlockTintsFactory factory, Block...)` for fully dynamic per-position lists. Was `ColorProviderRegistry.BLOCK`. (src: fapi:fabric-rendering-v1 `BlockColorRegistry.java`, testmodClient `CustomColorResolverTest.java`)
```java
BlockColorRegistry.register(List.of(new BlockTintSource() {
    @Override public int color(BlockState state) { return 0xFF3366FF; }                       // item/particle/no-level
    @Override public int colorInWorld(BlockState s, BlockAndTintGetter level, BlockPos pos) {
        return level.getBlockTint(pos, BiomeColors.GRASS_COLOR_RESOLVER); }
    @Override public Set<Property<?>> relevantProperties() { return Set.of(); }              // properties the tint depends on
}), ModBlocks.MY_BLOCK);
```
  Vanilla helpers: `BlockTintSources.grass()`, `grassBlock()`, `foliage()`, `dryFoliage()`, `water()`, `doubleTallGrass()`, `constant(argb)` (src: client `color/block/BlockColors.java`). Custom biome-blended resolver: `ColorResolverRegistry.register(ColorResolver)` then `level.getBlockTint(pos, resolver)`. Terrain-particle tint opt-out: `ParticleRenderEvents.ALLOW_TERRAIN_PARTICLE_TINT`.
- Items: no Java registry. Tints are declared in the item model definition, `"tints": [ {"type": "minecraft:dye", "default": -6265536}, ... ]`; types: `constant` (`value`), `dye`, `grass` (`temperature`, `downfall`), `firework`, `potion`, `team`, `custom_model_data` (`index`, `default`) (src: client `color/item/ItemTintSources.java`). Custom item tint types: implement `ItemTintSource` (+ `MapCodec`) and `Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, MAP_CODEC)` in client init (26.4; the `ID_MAPPER`s are gone). Same pattern for custom item-model properties (`CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`, `RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE`, `SELECT_ITEM_MODEL_PROPERTY_TYPE`) and item model types (`ITEM_MODEL_TYPE`).

## Particles (fabric-particles-v1, client)

Common: `SimpleParticleType T = FabricParticleTypes.simple();` + `Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, T)`. Resource: `assets/<ns>/particles/<path>.json` = `{"textures": ["<ns>:<sprite>", ...]}` with PNGs in `assets/<ns>/textures/particle/` (atlas `particles.json` = directory source `particle`).
Client (renamed `ParticleFactoryRegistry` -> `ParticleProviderRegistry`, `FabricSpriteProvider` -> `FabricSpriteSet`):
```java
ParticleProviderRegistry.getInstance().register(ModParticles.SPARKLE, EndRodParticle.Provider::new);   // (ran) reuse vanilla behaviour
ParticleProviderRegistry.getInstance().register(ModParticles.GLOW, sprites ->
        (options, level, x, y, z, xa, ya, za, random) -> new GlowParticle(level, x, y, z, sprites.get(random)));

class GlowParticle extends SingleQuadParticle {
    GlowParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite); this.lifetime = 20; }
    @Override protected SingleQuadParticle.Layer getLayer() { return SingleQuadParticle.Layer.TRANSLUCENT; }
}
```
- `ParticleProvider<T>`: `@Nullable Particle createParticle(T options, ClientLevel, x, y, z, xAux, yAux, zAux, RandomSource random)` (26.x added the trailing `RandomSource`). `SpriteSet`: `get(RandomSource)`, `get(index, max)`, `first()`. `SingleQuadParticle.Layer`: `OPAQUE`, `TRANSLUCENT`, `OPAQUE_TERRAIN`, `TRANSLUCENT_TERRAIN`, `OPAQUE_ITEMS`, `TRANSLUCENT_ITEMS`, or `new Layer(translucent, atlasId, pipeline[, oitSet])`. Animate with `setSpriteFromAge(spriteSet)` in `tick()` (`SingleQuadParticle#setSpriteFromAge`; see `SimpleAnimatedParticle`).
- Custom particle groups/render types: `ParticleGroupRegistry.register(ParticleRenderType, engine -> group)`, `registerOrdering(...)` (was `ParticleRendererRegistry`).
- Spawn client-side: `level.addParticle(options, x, y, z, xd, yd, zd)`; server-side `ServerLevel#sendParticles(...)`.

## Fluid rendering (fabric-rendering-fluids-v1)

26.1 introduced vanilla `FluidModel`; most fluids need only a model:
```java
FluidRenderingRegistry.register(ModFluids.ACID_FLUID, new FluidModel.Unbaked(   // 26.4: one fluid, no flowing twin
        new Material(Identifier.fromNamespaceAndPath("modid", "block/acid_still")),
        new Material(Identifier.fromNamespaceAndPath("modid", "block/acid_flow")),
        null,                                   // @Nullable overlay material (e.g. behind glass)
        _ -> 0xFF55FF55));                      // @Nullable BlockTintSource (functional: color(BlockState))
```
- Overloads (26.4): `register(fluid, model[, FluidRenderHandler])`; the `(still, flow, ...)` forms are gone with flowing fluid types. `FluidRenderHandler#renderFluid(FluidRenderer, BlockPos, BlockAndTintGetter, FluidRenderer.Output, BlockState, FluidState)` only for custom geometry (default delegates to vanilla). `setBlockTransparency(block, bool)` controls overlay texture use next to a block. Layer comes from sprite transparency or `Material` `forceTranslucent`. (src: fapi:fabric-rendering-fluids-v1, testmodClient `FabricFluidRenderingTestModClient.java`, client `renderer/block/FluidModel.java`)
- Sodium depends on `fabric-rendering-fluids-v1` and honors registered handlers.

## Texture atlases and sprite sources

- Vanilla atlases are defined by `assets/minecraft/atlases/<name>.json` (`blocks`, `items`, `gui`, `particles`, `paintings`, `map_decorations`, `banner_patterns`, `shield_patterns`, `chests`, `shulker_boxes`, `decorated_pot`, `celestials`); mods add sprites by shipping a same-named file in their own namespace with extra `sources` (e.g. `{"sources": [{"type": "minecraft:directory", "source": "entity/mymob", "prefix": "entity/mymob/"}]}`), or simply by placing PNGs in directories already covered (`textures/block/`, `textures/item/`, `textures/gui/sprites/`, `textures/particle/`). Source types include `directory`, `single`, `filter`, `unstitch`, `paletted_permutations`.
- Custom atlas: `AtlasRegistry.register(new AtlasManager.AtlasConfig(textureId, definitionId, createMipmaps[, Set<MetadataSectionType<?>> extraMetadata]))` with `textureId = AtlasRegistry.generateTextureLocation(definitionId)`; definition JSON at `assets/<ns>/atlases/<path>.json`; fetch sprites with `Minecraft.getInstance().getAtlasManager().get(new SpriteId(textureId, spriteId))`; custom `.mcmeta` sections via `sprite.contents().getAdditionalMetadata(type)`. Custom sprite source types: `SpriteSourceRegistry.register(id, MapCodec<? extends SpriteSource>)` (was `AtlasSourceRegistry`). (src: fapi:fabric-rendering-v1 `AtlasRegistry.java`, testmodClient `AtlasTests.java`, `CustomSpriteSourcesTest.java`; client `resources/model/sprite/AtlasManager.java`)
- `SpriteId` (the atlas+sprite pair that 1.21.x Mojang mappings called `Material`; `Material` is now sprite + `forceTranslucent`) = `(Identifier atlasTexture, Identifier sprite)`; `SpriteGetter` resolves them; `Sheets.*_MAPPER` helpers build chest/shield/sign sprite ids.
