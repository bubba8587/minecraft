<!-- dte:A2,A1 -->

# Recommendations for 26.3

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

| Need | Default pick | Fallback | Why |
|---|---|---|---|
| Config file + screen | **YACL 3.9.7+26.3-fabric** plus **Mod Menu 21.0.1** (`compileOnly`/optional) | **MidnightLib** for tiny configs (static fields, auto Mod Menu). **Cloth Config** if REI is already present. **Fzzy Config** if you need server-synced, validated config and accept the Kotlin runtime. FCAP for multiloader TOML. | YACL is actively maintained, has both autogen and a builder, JSON5 with comments, and only needs Fabric API. owo-config is not on 26.3. |
| Persistent data on entities/BEs/chunks/levels/server | **Fabric Data Attachment API** (in Fabric API) | **Cardinal Components API 8.1.0** when you need ticking, scoreboard/team/LevelData targets, respawn strategies, custom sync or interface-typed components. ItemStacks: vanilla data components. | No extra dependency, Codec-based persistence and StreamCodec sync, global attachments. CCA is still maintained for the advanced cases. |
| Animated entities/blocks/items | **GeckoLib 5.5.7** (`com.geckolib:geckolib-fabric-26.3`) | **AzureLib 4.1.8**. Player animations: **Player Animation Library 1.2.9** (beta). | GeckoLib has the largest user base, a 26.3 build and a maintained wiki. AzureLib is a viable fork with a different API. |
| Recipe viewer integration | **REI 26.3.824** (stable): `compileOnly` the API, plugin via `rei_client`/`rei_common` | **JEI 31.17.0.113** (beta, needs MezzConfig), entrypoint `jei_mod_plugin`. Also consider RRV. | EMI doesn't exist on 26.x. REI is the only stable mainstream viewer. Supporting REI plus JEI covers most packs. Keep all integrations optional. |
| Server-side-only content (vanilla clients) | **Polymer 0.18.7+26.3** (`polymer-core` + `-resource-pack` + `-blocks` + `-virtual-entity` + `-autohost`), with **sgui** for menus, **Placeholder API** for text and **Server Translations API** for i18n | Plain vanilla mechanics (data packs, display entities, dialogs) where they're enough | It's the only mature server-side content stack, it's maintained in lockstep with MC releases, and all modules have 26.3 builds. |
| In-game guide book | **Modonomicon 2.20.1** | Vanilla written books / dialogs via data pack, or a web wiki | Patchouli (stops at 26.1), Lavender (1.21.4) and GuideME (NeoForge-only) aren't on Fabric 26.3. |
| Permissions | **Fabric `fabric-permission-api-v1`** (in Fabric API): `PermissionNode`, `PermissionPredicates.require(...)` | lucko **fabric-permissions-api 0.7.0** (`include` it) for compatibility with v0-only providers or older mods | No extra dependency, typed values, and LuckPerms 5.5.85 implements it (and bundles v0 too). |
| Accessory/trinket slots | **Trinkets Updated 4.2.1+26.3** (`eu.pb4:trinkets`) | none on Fabric 26.3 | The original Trinkets and Accessories have no 26.x builds. |
| Block/entity tooltip overlay | **Jade 26.3.5** (entrypoint `jade`) | **WTHIT 21.0.0** (`waila_plugins.json`) | Jade has about 17x WTHIT's downloads. Both have 26.3 builds. |
| Dynamic lights | **LambDynamicLights** data-driven JSON (no dependency) | LDL API entrypoint `lambdynlights:initializer` | The JSON works without a compile dependency. |
| Kotlin | **Fabric Language Kotlin 1.14.2+kotlin.2.4.21** + Kotlin Gradle plugin 2.4.21 | - | The only Kotlin adapter. |
| Dev login | **DevAuth Neo 1.2.0** (`localRuntime`) | original DevAuth 1.2.2 (UNVERIFIED on 26.x) | The fork targets 26.3 explicitly. |

## Not available for 26.3 (do not plan on these)

EMI, Patchouli, Lavender, owo-lib (26.2 only), Trinkets (original `dev.emi`), Accessories, Moonlight Lib (Fabric), ModernFix (Fabric), Indium (obsolete), Pehkui, Origins/Apoli, Create (Fabric), YUNG's API (Fabric), playerAnimator (KosmX), Curios (NeoForge-only anyway), GuideME (NeoForge-only), Cloth API (dead).

## Where to look for more

- Live availability: `curl -sG https://api.modrinth.com/v2/project/<slug>/version --data-urlencode 'loaders=["fabric"]' --data-urlencode 'game_versions=["26.3"]'`.
- Available maven versions: `curl -s <repo>/<group/as/path>/<artifact>/maven-metadata.xml`.
- Library source for 26.3: GitHub branches are `26.3` (ModMenu, Architectury, REI, JEI, Balm, LDL, AzureLib, CCA), `v26.3` (ClothConfig), `port/26.3` (YACL), `dev/26.3` (Polymer, WTHIT), `26.3-fabric` (Jade), `version/26.3` (Modonomicon), `26.3.x` (FCAP, Puzzles Lib), `main` (GeckoLib, sgui, Server-Translations, Trinkets Updated), `master` (Fzzy Config).
- Fabric API modules referenced here: `/tmp/claude-0/mcsrc/fabric-api/fabric-data-attachment-api-v1/` and `/tmp/claude-0/mcsrc/fabric-api/fabric-permission-api-v1/` (testmods show usage).
