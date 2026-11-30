<!-- dte:A2,A1 -->

# Gradle publishing plugins

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## mod-publish-plugin (recommended)

Fabric API 26.3 publishes with it: `build-logic/.../fabric-api.root-publishing.gradle`, version 2.0.1 at the time. The Stonecutter template wires it too. It supports Modrinth, CurseForge, GitHub Releases and Discord webhooks, with a dry-run mode.

Root `build.gradle` (declare the version once, next to Loom):
```groovy
plugins {
	id 'net.fabricmc.fabric-loom' version "${loom_version}" apply false
	id 'me.modmuss50.mod-publish-plugin' version '2.2.1' apply false
}
```
Root `settings.gradle` already has `gradlePluginPortal()` in `pluginManagement`.

`mods/<modid>/build.gradle`:
```groovy
plugins {
	id 'net.fabricmc.fabric-loom'
	id 'me.modmuss50.mod-publish-plugin'
}
apply from: rootProject.file('gradle/fabric-mod.gradle')

publishMods {
	file = tasks.named('jar').flatMap { it.archiveFile }   // 26.x: jar, NOT remapJar
	additionalFiles.from(tasks.named('sourcesJar').flatMap { it.archiveFile })
	changelog = providers.environmentVariable('CHANGELOG').orElse('See CHANGELOG.md')
	type = STABLE                                  // BETA, ALPHA
	version = project.version.toString()           // default anyway
	displayName = "${project.mod_id} ${project.version}"
	modLoaders.add('fabric')
	dryRun = providers.environmentVariable('MODRINTH_TOKEN').getOrNull() == null

	modrinth {
		accessToken = providers.environmentVariable('MODRINTH_TOKEN')
		projectId = project.modrinth_id            // put modrinth_id=XXXXXXXX in the mod's gradle.properties
		minecraftVersions.add(project.minecraft_version)
		environment = CLIENT_AND_SERVER            // CLIENT_ONLY, SERVER_ONLY, SINGLEPLAYER_ONLY, ...
		requires('fabric-api')                     // slug or id; also optional(), incompatible(), embeds()
		// requires { id = 'P7dR8mSH'; version = 'IIJJKKLL' }
		// projectDescription = providers.fileContents(layout.projectDirectory.file('README.md')).asText  // needs PROJECT_READ+WRITE
	}

	github {
		accessToken = providers.environmentVariable('GITHUB_TOKEN')
		repository = providers.environmentVariable('GITHUB_REPOSITORY').orElse('OWNER/REPO')
		commitish = providers.environmentVariable('GITHUB_SHA').orElse('main')
		tagName = providers.environmentVariable('GITHUB_REF_NAME').orElse('dryrun')  // option name UNVERIFIED; Fabric API passes commitish only
	}
}
```

Other options:
- `minecraftVersionRange { start = "26.1"; end = "latestRelease"; includeSnapshots = false }`
- `minecraftVersionList("26.1, 26.1.1, 26.1.2")`
- `additionalFile(sourcesJar) { type = SOURCES_JAR }`
- `maxRetries` (default 3)

Tasks: `publishMods` publishes to every configured platform. Per-platform tasks such as `publishModrinth` and `publishGithub` exist (exact names UNVERIFIED; run `./gradlew :mymod:tasks --group publishing`).

Dry run writes the release assets under `build/publishMods/` (Fabric API uploads that folder as a CI artifact).

Use `providers.environmentVariable` (lazy) so a configuration-cached build doesn't embed secrets.

## Minotaur (official Modrinth plugin)

- `id "com.modrinth.minotaur" version "2.10.0"`. Pin it exactly; the README suggests `2.+`, but pinning is safer.
- 2.10.0 (2026-09-16) adds `environment`. 2.9.0 adds file types for `additionalFiles`.
- Loader auto-detection: if a `loom` extension exists, it adds `fabric` (or `loom.platform`). This works with `net.fabricmc.fabric-loom` 1.19.
- Game version auto-detection: reads the `minecraft` configuration's dependency version, which gives `26.3`.
- Gradle 9.8 and configuration-cache compatibility is **UNVERIFIED**; the releases page lists no Gradle notes. The build does not enable the configuration cache (`gradle.properties` has only `org.gradle.caching`).

```groovy
plugins { id 'com.modrinth.minotaur' version '2.10.0' }

modrinth {
	token = System.getenv('MODRINTH_TOKEN')    // default: env MODRINTH_TOKEN
	projectId = 'my-mod'                       // slug or id
	versionNumber = project.version.toString() // default: project.version
	versionName = "My Mod ${project.version}"
	versionType = 'release'                    // release | beta | alpha
	uploadFile = jar                           // 26.x: jar (README's "remapJar" is for obfuscated MC)
	additionalFiles = [sourcesJar]
	gameVersions = [project.minecraft_version] // auto-detected from Loom
	loaders = ['fabric']                       // auto-detected from Loom
	environment = 'client_and_server'          // upper-cased to the Environment enum internally
	changelog = rootProject.file('CHANGELOG.md').text   // or extracted section
	dependencies {
		required.project 'fabric-api'          // scopes: required, optional, incompatible, embedded
		optional.version 'modmenu', '21.0.1'   // type: project | version
	}
	syncBodyFrom = rootProject.file('README.md').text
	debugMode = false                          // true: print payload, don't upload
	failSilently = false
}
tasks.modrinth.dependsOn(tasks.modrinthSyncBody)  // optional: sync body every publish
```
- Tasks: `modrinth` (upload) and `modrinthSyncBody`.
- In the README, content between `<!-- modrinth_exclude.start -->` and `<!-- modrinth_exclude.end -->` is not synced.
- Body sync cannot be undone; check it with `debugMode` first.
- After an upload: `tasks.modrinth.uploadInfo` / `errorInfo` / `wasUploadSuccessful()`.

## Alternatives

- **mc-publish** (`Kir-Antipov/mc-publish@v3.3.2`): a GitHub Action that reads metadata from `fabric.mod.json` and uploads to Modrinth, CurseForge and GitHub.
  - Inputs: `modrinth-id`, `modrinth-token`, `curseforge-id`, `curseforge-token`, `github-token`, `files`, `loaders`, `game-versions`, `version-type`, `dependencies`. The inputs are from memory: UNVERIFIED for v3.3.2.
  - Releases continue (3.3.0, 3.3.1, then 3.3.2 on Oct 22). Its Node runtime status under GitHub's Node 24 migration is UNVERIFIED.
  - Minotaur's README states Modrinth does not support mc-publish.
  - It has to guess game versions from `fabric.mod.json`'s `"~26.3"`; set `game-versions` explicitly.
- **Raw curl** from CI (3.1): zero dependencies, which suits datapacks and resource packs that are not built with Gradle.
- **CLIs**: Modrinth has no official CLI. Third-party tools: `packwiz` (modpack authoring and `.mrpack` export), `ferium` (mod manager), `mrpack-install` (server install from `.mrpack`). These are pointers only, not verified for 26.x.
- **Modrinth Maven** (for consuming dependencies, not publishing): `maven { url 'https://api.modrinth.com/maven' }` with `maven.modrinth:<slug>:<version>`. The repo already declares it.
