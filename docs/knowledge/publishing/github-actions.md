<!-- dte:A2,A1 -->

# GitHub Actions

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

Verified latest majors on 2026-11-14 (by `git ls-remote --tags`):
- `actions/checkout` v7.0.1. v7 blocks fork PR checkout under `pull_request_target` and `workflow_run`.
- `actions/setup-java` v6.3.0
- `gradle/actions` v6.4.1
- `actions/upload-artifact` v7.0.2
- `actions/download-artifact` v8.0.2
- `softprops/action-gh-release` v3.0.4

Fabric API's own CI (branch 26.3) still uses checkout@v6, setup-java@v5 and upload-artifact@v7, so either generation works.

`gradle/actions/setup-gradle@v6` gotchas:
- The default cache provider is "enhanced", a proprietary `gradle-actions-caching` library. It is free for public repos and a "Free Preview" for private repos. Set `cache-provider: basic` (MIT, built on `actions/cache`) to avoid licensing questions. Basic's key hashes `**/*.gradle*`, `**/gradle-wrapper.properties`, `gradle/*.versions.toml` and `**/versions.properties` with no restore keys, so versions kept in `gradle.properties` (ours) never change it; we use `cache-provider: external` with `actions/cache/restore` and `save` (v6) keyed on `gradle.properties` too.
- `setup-gradle` **validates the wrapper by default** (`validate-wrappers`), so a separate `wrapper-validation` step is optional.
- Use `cache-read-only` on non-default branches (the default already does this for non-default branches).

## `.github/workflows/build.yml`: build and test on push and PR

```yaml
name: Build
on:
  push:
    branches: [main]
  pull_request:
  workflow_dispatch:

concurrency:
  group: build-${{ github.event.pull_request.number || github.ref }}
  cancel-in-progress: true

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '25'
      - uses: gradle/actions/setup-gradle@v6
        with:
          cache-provider: basic
      # `build` -> `check` -> `test` (JUnit) + `runGameTest` (server gametests, via fabricApi.configureTests)
      - run: ./gradlew build --stacktrace
      - name: Upload reports on failure
        if: failure()
        uses: actions/upload-artifact@v7
        with:
          name: reports
          path: |
            **/build/reports/
            **/build/test-results/
            **/build/run/gameTest/logs/
            **/build/run/gameTest/crash-reports/
      - uses: actions/upload-artifact@v7
        with:
          name: jars
          path: mods/*/build/libs/*.jar
          if-no-files-found: error

  client-gametest:
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '25'
      - uses: gradle/actions/setup-gradle@v6
        with:
          cache-provider: basic
      - run: sudo apt-get update && sudo apt-get install -y xvfb mesa-vulkan-drivers
      # Loom 1.19 wraps client run tasks in `xvfb-run -a` automatically when CI is set, on Linux, with xvfb-run on PATH.
      - run: ./gradlew runClientGameTest --stacktrace
      - if: ${{ !cancelled() }}
        uses: actions/upload-artifact@v7
        with:
          name: client-gametest-screenshots
          path: mods/*/build/run/clientGameTest/screenshots/
```
See `../testing-debugging/README.md` for the gametest details. `runClientGameTest` runs every mod's client tests: an unqualified task name runs in every project that has it.

## `.github/workflows/release.yml`: publish on tag

Tag convention for this multi-mod repo: `<modid>-v<mod_version>`, e.g. `refmod-v0.2.0`. The job derives the Gradle project from the tag. It also checks that the tag matches `mod_version` in `mods/<modid>/gradle.properties`, so a stale property cannot publish under the wrong number.

```yaml
name: Release
on:
  push:
    tags: ['*-v*']

permissions:
  contents: write   # GitHub release

jobs:
  publish:
    runs-on: ubuntu-24.04
    environment: release            # optional: add required reviewers in repo settings
    steps:
      - uses: actions/checkout@v7
        with:
          fetch-depth: 0
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '25'
      - uses: gradle/actions/setup-gradle@v6
        with:
          cache-provider: basic
          cache-read-only: true
      - name: Resolve mod from tag
        id: mod
        run: |
          tag="${GITHUB_REF_NAME}"
          modid="${tag%-v*}"; ver="${tag##*-v}"
          test -f "mods/${modid}/build.gradle" || { echo "::error::no mods/${modid}"; exit 1; }
          prop=$(grep -E '^mod_version=' "mods/${modid}/gradle.properties" | cut -d= -f2)
          [ "$prop" = "$ver" ] || { echo "::error::tag $ver != mod_version $prop"; exit 1; }
          echo "modid=$modid" >> "$GITHUB_OUTPUT"
          echo "version=$ver" >> "$GITHUB_OUTPUT"
      - name: Extract changelog section
        run: |
          f="mods/${{ steps.mod.outputs.modid }}/CHANGELOG.md"
          if [ -f "$f" ]; then
            awk -v v="${{ steps.mod.outputs.version }}" '
              $0 ~ "^## \\[?"v"\\]?" {p=1; next} p && /^## / {exit} p {print}' "$f" > CHANGELOG.part
          else echo "No changelog provided" > CHANGELOG.part; fi
          { echo 'CHANGELOG<<EOF'; cat CHANGELOG.part; echo EOF; } >> "$GITHUB_ENV"
      - run: ./gradlew ":${{ steps.mod.outputs.modid }}:build" ":${{ steps.mod.outputs.modid }}:publishMods" --stacktrace
        env:
          MODRINTH_TOKEN: ${{ secrets.MODRINTH_TOKEN }}
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
          # CURSEFORGE_TOKEN: ${{ secrets.CURSEFORGE_TOKEN }}
      - uses: actions/upload-artifact@v7
        with:
          name: release-${{ steps.mod.outputs.modid }}
          path: mods/${{ steps.mod.outputs.modid }}/build/libs/*.jar
```
- If you don't configure `github {}` in `publishMods`, add a `softprops/action-gh-release@v3` step: `with: { files: mods/<modid>/build/libs/*.jar, body_path: CHANGELOG.part }`.
- With Minotaur, replace the Gradle task with `:<modid>:modrinth`.
- Do not run `publishMods` on `pull_request`: secrets are not available to forks, and a dry run happens anyway.

## Changelog into Gradle (alternative to the awk step)

```groovy
def changelogSection = providers.provider {
	def f = file('CHANGELOG.md'); if (!f.exists()) return 'No changelog provided'
	def out = []; boolean on = false
	for (line in f.readLines()) {
		if (line.startsWith('## ')) { if (on) break; on = line.contains(project.mod_version) ; continue }
		if (on) out << line
	}
	out.join('\n').trim() ?: 'No changelog provided'
}
publishMods { changelog = providers.environmentVariable('CHANGELOG').orElse(changelogSection) }
```
