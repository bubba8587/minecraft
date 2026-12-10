<!-- dte:A2,A1 -->

# Uploading versions

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## API v2 `POST /v2/version` (multipart/form-data)

Auth header: `Authorization: mrp_xxx...` (the PAT itself, **no `Bearer`**). Scope `VERSION_CREATE`.
- Part `data`: a JSON string.
- One part per file, with arbitrary names that are listed in `file_parts`.
- File types accepted: `.jar`, `.zip`, `.mrpack`, `.litemod`.

```json
{
  "project_id": "AABBCCDD",
  "file_parts": ["file"],
  "primary_file": "file",
  "name": "My Mod 1.2.0 for 26.4",
  "version_number": "1.2.0+26.4",
  "changelog": "### Added\n- ...",
  "game_versions": ["26.3"],
  "version_type": "release",
  "loaders": ["fabric"],
  "featured": true,
  "status": "listed",
  "requested_status": null,
  "environment": "client_and_server",
  "dependencies": [
    { "project_id": "P7dR8mSH", "version_id": null, "file_name": null, "dependency_type": "required" }
  ],
  "file_types": { "file": null }
}
```

Fields:
- **Required:** `project_id`, `file_parts`, and at least one file unless `status: "draft"`.
- `version_type`: `release | beta | alpha`.
- `status`: `listed | archived | draft | unlisted | scheduled | unknown`.
- `dependency_type`: `required | optional | incompatible | embedded`. Give `project_id` for "any version of X", `version_id` to pin one version, or `file_name` for a dependency that is not on Modrinth.
- `file_types` per part: `required-resource-pack | optional-resource-pack | sources-jar | dev-jar | javadoc-jar | signature | unknown` (or null).
- `loaders` by artifact:

  | Artifact | `loaders` |
  |---|---|
  | Fabric mod | `["fabric"]` (add `"quilt"` only if you actually test on Quilt) |
  | Datapack zip | `["datapack"]` |
  | Resource pack zip | `["minecraft"]` |
  | Shader | `["iris"]` etc. |

Errors: `400 {"error":"invalid_input","description":...}`; `401 unauthorized` for a wrong scope.

curl (with a unique User-Agent; see `uploading-versions.md#rate-limits-and-user-agent`):
```bash
curl -sS -X POST https://api.modrinth.com/v2/version \
  -A "OWNER/REPO-publisher/1.0" \
  -H "Authorization: $MODRINTH_TOKEN" \
  -F 'data={"project_id":"AABBCCDD","file_parts":["file"],"primary_file":"file","version_number":"1.2.0+26.3","name":"1.2.0","game_versions":["26.3"],"version_type":"release","loaders":["fabric"],"featured":true,"environment":"client_and_server","dependencies":[{"project_id":"P7dR8mSH","dependency_type":"required"}]};type=application/json' \
  -F "file=@mods/mymod/build/libs/mymod-1.2.0+26.3.jar"
```

Related endpoints:
- `POST /v2/version/{id}/file`: add files.
- `PATCH /v2/version/{id}`: edit metadata, e.g. set `environment` on old versions.
- `DELETE /v2/version/{id}`
- `GET /v2/project/{id}/version?loaders=["fabric"]&game_versions=["26.3"]`: list versions (URL-encode the JSON arrays).
- `GET /v2/version_file/{sha1}?algorithm=sha1`: look up a version by file hash.
- Staging server for dry runs: `https://staging-api.modrinth.com/v2`. It needs a separate staging account and token. Minotaur's `apiURL` and mod-publish-plugin both accept a custom endpoint (mod-publish option name UNVERIFIED).

## Tokens (PAT) and scopes

- Create a token at modrinth.com, Settings, "PATs" (account settings). It is shown once and starts with `mrp_`.
- Scope names (src: labrinth `models/v3/pats.rs`): `PROJECT_CREATE`, `PROJECT_READ`, `PROJECT_WRITE`, `PROJECT_DELETE`, `VERSION_CREATE`, `VERSION_READ`, `VERSION_WRITE`, `VERSION_DELETE`, `USER_READ`, `NOTIFICATION_READ`, `ANALYTICS`, `ORGANIZATION_*`, `COLLECTION_*`, and others.
- Minimum for CI publishing: **Create versions** (`VERSION_CREATE`). Body sync also needs **Read projects** and **Write projects** (`PROJECT_READ` + `PROJECT_WRITE`). Minotaur's README calls these `CREATE_VERSION`/`PROJECT_WRITE`, which are the UI labels.
- A missing scope produces 401, which Minotaur reports as "Invalid Authentication Credentials".
- Store the token as GitHub secret `MODRINTH_TOKEN`. Never commit it. Give it an expiry and narrow scopes.
- Old GitHub-token auth "will stop working once API v3 is generally available".

## Rate limits and User-Agent

- **300 requests/minute per IP**, with or without a token. Headers: `X-Ratelimit-Limit`, `X-Ratelimit-Remaining`, `X-Ratelimit-Reset` (verified live).
- A **uniquely identifying User-Agent is required.** Generic agents (`okhttp/x`, `curl/x`, `python-requests`) are likely to be blocked.
- The docs' format is `github_username/project_name/1.56.0 (contact)`. Contact info is recommended, not required. Do not put the owner's email in it without asking.
- Deprecated API versions return **410**.

## Versioning conventions

- Use `<mod semver>+<mc version>`, e.g. `1.2.0+26.3`, which the repo already does. `+build` metadata is ignored for ordering by Fabric Loader's SemVer and Modrinth's sort, and it keeps file names unique across MC ports.
- Separate files for the same mod version across loaders can share `version_number`. Terralith has three versions all numbered `2.6.5+26.3`, for datapack, neoforge and fabric. Minotaur's README note "will fail if Modrinth has this version already" is stale.
- File names must be unique **within** a version.
- `version_type`: `alpha` for snapshot (`26.4-snapshot-N`) builds, `beta` for pre-1.0 or experimental builds, and `release` otherwise.
- `fabric.mod.json` `depends.minecraft`: the repo uses `"${minecraft_dependency}"` (`gradle/fabric-mod.gradle`, default `~<minecraft_version>`), which for `26.4` means `>=26.4 <26.5`; on a pre-release set `minecraft_dependency=~26.4-` in `gradle.properties` (Fabric normalises `26.4-pre-1` to `26.4-pre.1`, which `~26.4` refuses). Use `">=26.4 <26.5"` for explicit ranges, or `"26.4.x"`. Patch releases like `26.4.1` usually work, but list them in `game_versions` only after testing.
- Changelogs: keep `CHANGELOG.md` in Keep-a-Changelog format (`## [1.2.0] - 2026-11-14` / `### Added|Changed|Fixed|Removed`). Extract the current section in Gradle (see `github-actions.md#changelog-into-gradle-alternative-to-the-awk-step`) and pass it as the Modrinth changelog (Markdown).

## Uploading datapacks

A zip layout (no wrapping folder):
```
mypack-1.0.0+26.3.zip
├── pack.mcmeta      {"pack":{"description":"...","min_format":121,"max_format":121}}
├── pack.png         (optional, 64x64 or larger, square)
└── data/<namespace>/...
```
- 26.4 data pack format is **129.0** (26.3 was 121.0); use `"min_format": 129, "max_format": 129` (src: 26.4 `version.json` `pack_version.data_major=129`).
- The old `pack_format` and `supported_formats` keys are pre-1.21.9.
- On Modrinth: loaders `["datapack"]`, `game_versions ["26.3"]`, environment `server_only`. Categories come from the mod list (e.g. `worldgen`, `game-mechanics`).

**Can one thing be both a datapack and a Fabric mod?** Yes, as two artifacts in one project (the Terralith pattern):
- Version A: `mypack-1.0.0+26.3.zip` with loaders `["datapack"]`.
- Version B: `mypack-1.0.0+26.3.jar` with loaders `["fabric"]`. It is a jar with `fabric.mod.json` and the same `data/` folder. Fabric's resource loader exposes a mod's `data/` as a built-in datapack that is always enabled, so a `pack.mcmeta` in the jar is not needed. It should declare `depends: fabric-resource-loader-v1` (or `fabric-api`), and Modrinth gets a `required` dependency on Fabric API.
- The project then becomes `project_type: "mod"`. That is accepted, and the datapack zip is still downloadable.
- Upload them as **separate versions** with one loader each. Do not tag one zip with `["datapack","fabric"]`.
- One hybrid file can technically work in both places: a jar is a zip, so a jar with `pack.mcmeta` at the root works when dropped into `datapacks/`. On Modrinth, however, a version's primary file is either a datapack or a mod, so ship two files.

## Uploading resource packs

- Zip with `pack.mcmeta` (`"min_format": 104, "max_format": 104` for 26.4, resource pack format 104.0 per `version.json` `resource_major=104, resource_minor=0`; 26.3 was 97.1) and `assets/`.
- Modrinth loaders `["minecraft"]`, with resource pack categories and features plus one `resolutions` tag.
- Don't bundle unmodified vanilla assets.
- A mod can declare a resource pack dependency with `file_types: {"pack": "required-resource-pack"}` on an additional file. That field exists for server resource-pack style setups; most mods put assets in the jar instead.
