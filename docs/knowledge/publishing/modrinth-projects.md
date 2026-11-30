<!-- dte:A2,A1 -->

# Modrinth projects: types, versions, categories, environment, creating one

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## Project types

`GET /v2/tag/project_type` currently returns `["mod","modpack","resourcepack","shader","plugin","datapack","minecraft_java_server"]`. `minecraft_java_server` is new: server listings with their own category set.

**The project type is derived from the loaders on your versions, not set directly.** `POST /project` accepts only `project_type: "mod" | "modpack"`.
- A version whose only loader is `datapack` gives a **datapack** project.
- A version whose only loader is `minecraft` gives a **resourcepack** project.
- Versions with `iris`, `optifine`, `canvas` or `vanilla` give a **shader** project.
- `.mrpack` files give a **modpack** project.
- Loaders such as `paper`, `spigot` or `velocity` give a **plugin** project.
- If you mix in `fabric` or another mod loader, the project shows as **mod**. Terralith ships `datapack` + `fabric` + `neoforge` versions and is `project_type: "mod"`, with `loaders: ["datapack","fabric","forge","neoforge","quilt"]`.

Moderation template `versions/incorrect-project-type/datapack.md`: "Data Packs must only be uploaded with the 'Data Pack' loader selected." That applies when you intend a pure datapack project. Selecting `fabric` on a zip by mistake reclassifies the project.

Loader tags and the project types they allow (`GET /v2/tag/loader`):
- `fabric`: mod, modpack
- `quilt`: mod, modpack
- `neoforge`: mod, modpack
- `forge`: mod, modpack
- `datapack`: datapack, mod
- `minecraft`: resourcepack (this is the "Resource Pack" loader)
- `iris`, `optifine`, `canvas`, `vanilla`: shader
- `paper`, `spigot`, `bukkit`, `folia`, `purpur`, `sponge`, `velocity`, `waterfall`, `bungeecord`, `geyser`: plugin
- Legacy and other: `legacy-fabric`, `ornithe`, `babric`, `bta-babric`, `java-agent`, `liteloader`, `modloader`, `nilloader`, `rift`

## Game version tags

`GET /v2/tag/game_version` already lists `26.3` (release, 2026-09-15), plus `26.3-rc-N`, `26.3-pre-N`, `26.3-snapshot-N` and `26.4-snapshot-1..8`. The format is year-based and the strings are exactly those. Do not invent `1.26.3`.

## Categories (live `GET /v2/tag/category`)

- **mod** (datapacks use these too; there is no separate datapack category set): adventure, cursed, decoration, economy, equipment, food, game-mechanics, library, magic, management, minigame, mobs, optimization, social, storage, technology, transportation, utility, worldgen
- **resourcepack categories**: combat, cursed, decoration, modded, realistic, simplistic, themed, tweaks, utility, vanilla-like
- **resourcepack features**: audio, blocks, core-shaders, entities, environment, equipment, fonts, gui, items, locale, models
- **resourcepack resolutions**: 8x-, 16x, 32x, 48x, 64x, 128x, 256x, 512x+
- **modpack**: adventure, challenging, combat, kitchen-sink, lightweight, magic, multiplayer, optimization, quests, technology
- **shader**: has its own categories, features and performance-impact headers

Loaders are shown as categories in search results. That is display only; do not put `fabric` in `categories`. `categories` holds the featured tags (up to 3 in the UI); the rest go in `additional_categories`.

## Environment: the new system (it replaces client_side/server_side)

Announced 2025-08-28 ("new environments"). It is now visible in API v2:
- The **project** object has `environment: [...]`, an array computed across versions. For example `fabric-api` gives `["client_or_server_prefers_both"]`, `sodium` gives `["client_only"]`, and `terralith` gives `["server_only"]`.
- The **version** object has `environment: "<value>"`. It defaults to `"unknown"` until it is set.
- `client_side` and `server_side` (`required|optional|unsupported|unknown`) are still returned but are **deprecated** in the create-project docs ("use environment").
- Environment is **set per version**. The moderation message links to `/project/<id>/settings/versions` and offers "apply environment to all versions".

Values (version `environment`; also the Minotaur `environment`; mod-publish-plugin uses upper-case enum names such as `CLIENT_ONLY`):

| value | meaning | typical for |
|---|---|---|
| `client_only` | works on the client and with vanilla servers | HUD, rendering, keybind, resource-only mods |
| `server_only` | server only, no client install; also works in singleplayer | datapacks, worldgen, server-logic mods that use only vanilla content |
| `dedicated_server_only` | dedicated servers only, not singleplayer | admin tools |
| `client_and_server` | required on both sides | anything that registers blocks, items or entities, or uses custom payloads |
| `server_only_client_optional` | server required; client adds extras | |
| `client_only_server_optional` | client required; server adds extras | |
| `client_or_server_prefers_both` | works on either side alone, best on both | libraries like Fabric API |
| `client_or_server` | either side, no benefit from both | |
| `singleplayer_only` | singleplayer only | |

Gotchas:
- A mod that registers new content (blocks, items, entity types) or registry entries that sync is `client_and_server`. Registry sync rejects clients without it.
- A datapack is `server_only`.
- A resource pack is not required to set an environment. `requiresEnvironmentInfo` is true only for project types `mod` and `modpack` (src: moderation `utils.ts`).
- The moderators' checklist has "Environment Metadata inaccurate" and "mixed" issue templates, so a wrong environment is a review finding.

## Creating a project

### Web UI (recommended for the first time)

1. Go to modrinth.com, click "Create a project", and pick a name, a slug, visibility, and a summary.
2. Fill in the settings: description (body), icon (square PNG, human-made), links, license, tags, and environment (per version).
3. Upload a version (see `uploading-versions.md`).
4. Fill in content disclosures.
5. Submit for review.
6. Copy the **project id** (8 chars, e.g. Fabric API is `P7dR8mSH`) from the project page for build scripts. The slug also works in most endpoints.

### API v2 `POST /v2/project` (multipart)

Scope `PROJECT_CREATE`. Parts: `data` (JSON), plus an optional `icon` file (`.png/.jpg/.jpeg/.bmp/.gif/.webp/.svg/.svgz/.rgb`).

```json
{
  "slug": "my-mod",
  "title": "My Mod",
  "description": "One-line summary, no title, no formatting.",
  "body": "# My Mod\nLong markdown description...",
  "categories": ["utility"],
  "additional_categories": [],
  "client_side": "required",
  "server_side": "required",
  "license_id": "MIT",
  "license_url": null,
  "project_type": "mod",
  "is_draft": true,
  "initial_versions": [],
  "source_url": "https://github.com/OWNER/REPO",
  "issues_url": "https://github.com/OWNER/REPO/issues",
  "wiki_url": null,
  "discord_url": null,
  "donation_urls": []
}
```
- `client_side`/`server_side`, `initial_versions`, `is_draft` (docs say always `true`) and `gallery_items` are deprecated, but older servers may still require them.
- Set `environment` per version afterwards.
- Edit fields later with `PATCH /v2/project/{id|slug}` (JSON body with any of the fields, e.g. `{"body": "..."}`, `{"license_id": "MIT"}`). Scope `PROJECT_WRITE`.
- Icon: `PATCH /v2/project/{id}/icon?ext=png` with a raw image body.
- Submitting for review via the API is UNVERIFIED; it is probably `PATCH` with `{"requested_status":"approved","status":"processing"}`. Use the web UI.

### Gallery

`POST /v2/project/{id|slug}/gallery?ext=png&featured=true&title=...&description=...&ordering=0`
- Body: the raw image bytes. Max **5 MiB**. Scope `PROJECT_WRITE`. Returns 204.
- `ext` and `featured` are required query parameters.
- Change an image with `PATCH /v2/project/{id}/gallery?url=<image url>&...`; delete with `DELETE ...?url=` (the `url` param form is UNVERIFIED).
- Gallery images must not be AI-generated and must not misrepresent the content (§5.5).

### Body Markdown

Modrinth renders GitHub-flavoured Markdown, with sanitised HTML (no scripts or iframes, except allowed embeds such as YouTube). Rules: no image-only body, no headers used as paragraphs, and include an English version. Keep the body in `README.md` and sync it (Minotaur `syncBodyFrom`, or mod-publish `projectDescription`). Both overwrite the remote body with no undo.
