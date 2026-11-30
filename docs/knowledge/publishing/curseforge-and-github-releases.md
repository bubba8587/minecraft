<!-- dte:A2,A1 -->

# CurseForge and GitHub Releases

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## CurseForge (only if the owner wants it)

- Separate account. Projects are created and moderated in the web UI (authors.curseforge.com) before any upload works.
- Upload API (legacy authors API on the game site):
  - Get version ids: `GET https://minecraft.curseforge.com/api/game/versions`, header `X-Api-Token: <token>`. Returns `id`, `name`, `slug`. Game version, loader ("Fabric") and Java version are all "game versions" by id.
  - Upload: `POST https://minecraft.curseforge.com/api/projects/{projectId}/upload-file` as multipart, with `metadata` (JSON) and `file`.
  - `metadata` fields:
    - `changelog`
    - `changelogType` (`text|html|markdown`)
    - `displayName`
    - `gameVersions` (array of ids)
    - `releaseType` (`alpha|beta|release`)
    - `parentFileID` (for additional files; then omit `gameVersions`)
    - `relations.projects[]`: `{slug, projectID?, type}`, where `type` is one of `embeddedLibrary|incompatible|optionalDependency|requiredDependency|tool`
  - (src: CurseForge support article "CurseForge Upload API")
- mod-publish-plugin: `curseforge { projectId = "123456"; projectSlug = "my-mod"; accessToken = providers.environmentVariable("CURSEFORGE_TOKEN"); minecraftVersions.add("26.3"); client = true; server = true; requires("fabric-api") }`. Fabric API sets `client`/`server` and `curseforge_minecraft_versions`.
- Whether CurseForge accepts the `26.3` version string is UNVERIFIED. Fabric API keeps a separate `curseforge_minecraft_versions` property, which suggests CurseForge naming can differ.
- CurseForge has its own project-level rules, distribution toggles for third-party launchers, and an AI policy (UNVERIFIED).

## GitHub Releases

- Cheapest distribution, and it doubles as proof of "transparent automation" for Modrinth moderators.
- `gh release create refmod-v0.2.0 mods/refmod/build/libs/*.jar --title "refmod 0.2.0+26.3" --notes-file CHANGELOG.part` (needs `contents: write`).
- Or use `softprops/action-gh-release@v3`, or mod-publish `github {}`.
- Attach the sources jar too. Link the Modrinth `source_url` to the repo, which must be public for that to count as source.
