<!-- dte:A2,A1 -->

# Language, mixin and dev tooling; misc libraries

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

## Language, mixin and dev tooling

### Fabric Language Kotlin 1.14.2+kotlin.2.4.21 - OK

```groovy
plugins { id 'org.jetbrains.kotlin.jvm' version '2.4.21' }   // plugin portal pom verified 200
dependencies { implementation "net.fabricmc:fabric-language-kotlin:1.14.2+kotlin.2.4.21" }
```
```json
"entrypoints": { "main": [ { "adapter": "kotlin", "value": "com.example.MyMod" } ] },
"depends": { "fabric-language-kotlin": ">=1.14.2+kotlin.2.4.21" }
```
It bundles the Kotlin stdlib and common kotlinx libraries. `value` can be a class, an `object`, `pkg.MyModKt::init` (top-level function) or a field reference. Our toolchain is Java 25, so set Kotlin `jvmTarget` to 25 to match (UNVERIFIED that Kotlin 2.4.21 accepts JVM 25 as a target; fall back to 21 if it doesn't). Fzzy Config needs FLK at runtime.

### MixinExtras - bundled

Fabric Loader 0.20.1 bundles `io.github.llamalad7:mixinextras-fabric:0.5.5` and `net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7` (src: maven.fabricmc.net `fabric-loader-0.20.1.json`). Use `@WrapOperation`, `@ModifyExpressionValue`, `@WrapMethod`, `@Local`, `@Share` and the rest without adding a dependency.

### MixinSquared 0.3.8 - OK

Lets you mixin into other mods' mixin handlers, or cancel their mixins. Not tied to an MC version.
```groovy
repositories { maven { url = 'https://maven.bawnorton.com/releases' } }
dependencies { implementation include(annotationProcessor("com.github.bawnorton.mixinsquared:mixinsquared-fabric:0.3.8")) }
```
`@TargetHandler(mixin = "com.other.mixin.FooMixin", name = "handlerMethod")` on your injector, with `@Mixin(value = TargetClass.class, priority = 1500)`. To cancel another mod's mixin, implement `com.bawnorton.mixinsquared.api.MixinCanceller#shouldCancel(List<String> targetClassNames, String mixinClassName)` and register it under the **`mixinsquared`** entrypoint (src: MixinSquared `fabric/.../MixinSquaredApiImplLoader.java`).

### DevAuth (log in with a real Microsoft account in dev)

- **DevAuth Neo 1.2.0 (26.3, recommended):** `localRuntime "net.litetex.mcm:dev-auth-neo:1.2.0"` (Maven Central, 200) or `maven.modrinth:dev-auth-neo:1.2.0`. Enable it with `-Ddevauth.enabled=1` (or env `DEVAUTH_ENABLED`). It defaults to an embedded-browser auth-code flow, which downloads CEF (~150 MB) into `~/.dev-auth-neo/jcef`. Tokens are cached in `~/.dev-auth-neo/microsoft_accounts.json`.
- **Original DevAuth `me.djtheredstoner:DevAuth-fabric:1.2.2`** (Azure DevOps maven): its README lists Fabric 1.14 through 1.21.11. Its only mixin targets `net.minecraft.client.main.Main#main` with `remap=false`, so it may work on 26.x (UNVERIFIED). Enable with `-Ddevauth.enabled=true`.
- Dev-only: `localRuntime` doesn't end up in the published POM or jar. Never `include` it.

## Misc libraries

### LambDynamicLights 4.13.0+26.3 - OK

```groovy
repositories { maven { url = 'https://maven.gegy.dev/releases/' } }
dependencies { compileOnly "dev.lambdaurora.lambdynamiclights:lambdynamiclights-api:4.13.0+26.3" }
```
- **Data-driven (preferred; needs no code or dependency).** Ship item light sources in a resource pack: `assets/<ns>/dynamiclights/item/<name>.json` with `{"match":{"items":["mymod:glow_wand"]},"luminance":10}`. Entity sources go in `dynamiclights/entity/` (src: `assets/lambdynlights/dynamiclights/item/blaze.json`, `resource/LightSourceLoader.java`).
- **Code:** use the entrypoint key `"lambdynlights:initializer"` with `DynamicLightsInitializer#onInitializeDynamicLights(DynamicLightsContext ctx)`. Then use `ctx.itemLightSourceManager()`, `ctx.entityLightSourceManager()` and `ctx.dynamicLightBehaviorManager()` (src: `api/src/main/java/dev/lambdaurora/lambdynlights/api/`). It's incompatible with Sodium Dynamic Lights and RyoamicLights.

### Player Animation Library (PAL, ZigyTheBird) 1.2.9 - BETA

This is the 26.x successor to KosmX playerAnimator, which has no 26.x build. Better Combat 3.2.2+26.3 requires it. It's a merged Fabric+NeoForge jar. Pin by version ID: `implementation "maven.modrinth:player-animation-library:lQIjpkZc"`. API not reviewed (UNVERIFIED).

### Pehkui - NOT available

The last release is for 1.21.1 (2024-06). Use the vanilla attribute **`minecraft:scale`** instead (`Attributes.SCALE`, range 0.0625-16.0, syncable; src: common `net/minecraft/world/entity/ai/attributes/Attributes.java`). Set it with an `AttributeModifier` or with `/attribute @s minecraft:scale base set 2`.

### Origins / Apoli - NOT available

The latest is `1.13.0-pre.4+mc.1.21.1` (2026-10-18). Development is still on 1.21.1.

### Create - NOT available on Fabric 26.3

Create Fabric (Fabricators of Create) is at 6.0.8.1 for 1.20.1 (2025-12). Main Create is 6.0.10 for NeoForge 1.21.1. Neither has 26.x.

### Cloth API - dead

Not on Modrinth (404). The last maven publish (`me.shedaniel.cloth.api:cloth-api` 4.0.65) is from 2022, and branches end at 1.19. Use Fabric API events instead. Don't confuse it with Cloth Config, which is alive.
