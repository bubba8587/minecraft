<!-- dte:A2,A1 -->
# Publishing and shipping (Modrinth, CurseForge, GitHub, CI, multi-version)

Scope: getting a Fabric mod, datapack or resource pack from this repo onto Modrinth (and optionally CurseForge or GitHub Releases), with CI, versioning, licensing and moderation rules. Verified 2026-11-14 against Minecraft 26.3, Loom 1.19.4, Gradle 9.8.2, the live Modrinth API v2, Modrinth's moderation source (`modrinth/code` `packages/moderation`), Fabric API 26.3 build scripts, and the Gradle plugin portal.

Repo context: `mods/<modid>/` subprojects share `gradle/fabric-mod.gradle`. Version is already `${mod_version}+${minecraft_version}`, so for example `0.1.0+26.4`. Publishing runs through Minotaur (`specs/releasing.md`), and every mod is MIT (B12 mitLicense). **Do not publish anything until the license and author decisions are made.**

## Parts

- [modrinth-projects.md](modrinth-projects.md): Modrinth project types, game version tags, categories, the new environment system, and creating a project (web UI, API, gallery, body).
- [licenses-and-content-rules.md](licenses-and-content-rules.md): Licenses and their tradeoffs, and Modrinth's content rules and moderation, including the generative-AI rule and what actually gets rejected.
- [uploading-versions.md](uploading-versions.md): Uploading versions: API v2 `POST /v2/version`, tokens and scopes, rate limits, versioning conventions, datapacks and resource packs.
- [gradle-plugins.md](gradle-plugins.md): Gradle publishing plugins: mod-publish-plugin (recommended), Minotaur, alternatives.
- [github-actions.md](github-actions.md): GitHub Actions: build and test on push and PR, publish on tag, changelog into Gradle.
- [curseforge-and-github-releases.md](curseforge-and-github-releases.md): CurseForge (only if the owner wants it) and GitHub Releases.
- [multi-version.md](multi-version.md): Multi-version support: the 1.21.x / 26.x split, Stonecutter 0.10, multiloader.

## TL;DR recommendations

| Need | Use | Version (verified 2026-11-14) |
|---|---|---|
| Publish from Gradle to Modrinth, CurseForge and GitHub | `me.modmuss50.mod-publish-plugin` (Fabric API itself uses it) | **2.2.1** |
| Official Modrinth-only Gradle plugin | `com.modrinth.minotaur` | **2.10.0** (2026-09-16; adds the `environment` field) |
| GitHub Action instead of Gradle | `Kir-Antipov/mc-publish` | v3.3.2. Works, but Modrinth gives no support for it |
| Multi-version from one source tree | Stonecutter `dev.kikugie.stonecutter` with `dev.kikugie.loom-back-compat` | **0.10** and **0.4.3** |
| CI actions | `actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `actions/upload-artifact@v7`, `actions/download-artifact@v8`, `softprops/action-gh-release@v3` | latest tags from `git ls-remote` |

On 26.x, **the file to upload is the output of `jar`, not `remapJar`.** Loom 1.19 with `net.fabricmc.fabric-loom` does no remapping. Every old guide, and Minotaur's own README, still says `remapJar`. (src: Loom `task/prod/AbstractProductionRunTask.java`: "if dontRemapOutputs → jar task")

## Pre-publish checklist (agent-runnable)

1. The owner has decided the license, author and namespace (`decisions/inbox`). The root `LICENSE` is filled in, `fabric.mod.json` `license` matches the Modrinth `license_id`, and the license file is included in the jar (the build already copies `LICENSE` as `LICENSE_<modid>`).
2. `./gradlew :<mod>:build` is green, including server gametests. `runClientGameTest` passes. A headless dedicated server smoke test passes (see `../testing-debugging/README.md`).
3. The jar contains no dev-only classes. Gametests live in the `gametest` source set (`createSourceSet = true`), so they are excluded. No shaded libraries without need. No obfuscation.
4. `fabric.mod.json`:
   - `depends.minecraft` is `~26.4` (from `${minecraft_dependency}`); `fabricloader` and `fabric-api` match.
   - `environment` matches the Modrinth environment: `"*"` means both sides, `"client"` means client_only.
   - `contact.sources` and `contact.issues` are set.
   - Icon is human-made.
5. Modrinth page:
   - Plain-text English description with no hype.
   - Real in-game screenshots.
   - Content disclosures filled in, **including AI-generated content where it applies**.
   - Environment set on every version.
   - Dependencies listed (Fabric API `P7dR8mSH` required, and every Bubba's mod in `depends` as required: the build adds those, `specs/releasing.md`).
   - `source_url` set if the license is copyleft.
6. Token scopes: `VERSION_CREATE` (+ `PROJECT_READ`/`PROJECT_WRITE` for body sync). The secret is stored in GitHub, and a dry run has been done (`publishMods` without a token, or Minotaur `debugMode = true`).

## Where to look

- Modrinth API docs: https://docs.modrinth.com/api/ (pages `createproject`, `createversion`, `addgalleryimage`).
- Live tags: `https://api.modrinth.com/v2/tag/{category,loader,game_version,license,project_type,side_type,donation_platform,report_type}`.
- Moderation messages: https://github.com/modrinth/code/tree/main/packages/moderation/src/data/messages/checklist/messages
- Rules: https://modrinth.com/legal/rules (last modified 2026-08-13).
- New environments: https://modrinth.com/news/article/new-environments
- Fabric API publishing reference: `/tmp/claude-0/mcsrc/fabric-api/build-logic/src/main/groovy/fabric-api.root-publishing.gradle`, `/tmp/claude-0/mcsrc/fabric-api/.github/workflows/{build,release}.yml`
- mod-publish-plugin docs: https://modmuss50.github.io/mod-publish-plugin/
- Minotaur: https://github.com/modrinth/minotaur
- Stonecutter template: https://github.com/stonecutter-versioning/stonecutter-template-fabric
