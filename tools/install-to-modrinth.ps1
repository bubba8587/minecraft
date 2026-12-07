# dte:A3
# Build the playable mods and install them into a local Modrinth App profile for hands-on testing.
#
#   pwsh tools/install-to-modrinth.ps1                      # profile "mod testing"
#   pwsh tools/install-to-modrinth.ps1 -Profile "other"     # another profile (must be Fabric on the repo's Minecraft version)
#   pwsh tools/install-to-modrinth.ps1 -ResetWorld          # also write over the test worlds (flat and natural) with fresh copies (no old copy kept)
#
# Also copies the test world (testworlds/bubba-test-world) into the profile's saves as "Bubba Test World" when missing.
# Game settings (video, keybinds, sound) are never touched; the only options.txt line it edits is the resource pack list.
#
# Uses a JDK from JAVA_HOME if set, otherwise the Java 25 runtime the Modrinth App downloaded (Gradle fetches a full
# JDK 25 for compiling by itself). Replaces older copies of our jars in the profile; leaves every other mod alone.
param(
	[string]$Profile = "mod testing",
	[string[]]$Mods = @("bubbas_reworked_mobs", "bubbas_extra_recipes", "bubbas_infused_gems", "bubbas_reworked_beacons", "bubbas_totems_artifacts", "bubbas_reworked_mining", "bubbas_world_tweaks", "bubbas_wanderings"),
	[switch]$ResetWorld
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$modrinth = Join-Path $env:APPDATA "ModrinthApp"
$profileDir = Join-Path $modrinth "profiles\$Profile"
$target = Join-Path $profileDir "mods"
if (-not (Test-Path $profileDir)) { throw "No Modrinth profile named '$Profile'." }

$gameRunning = Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='java.exe'" -ErrorAction SilentlyContinue |
	Where-Object { $_.CommandLine -and $_.CommandLine.Contains($profileDir) }
if ($gameRunning) {
	throw "Minecraft is running on '$Profile'. Close the game first so jars, resource packs and worlds can be updated cleanly."
}

if (-not $env:JAVA_HOME) {
	$jre = Get-ChildItem (Join-Path $modrinth "meta\java_versions") -Directory -ErrorAction SilentlyContinue |
		Where-Object Name -match '25' | Select-Object -First 1
	if (-not $jre) { throw "No Java 25 found: set JAVA_HOME, or launch a 26.x profile once so the Modrinth App downloads one." }
	$env:JAVA_HOME = $jre.FullName
}

Push-Location $root
try {
	$tasks = @($Mods | ForEach-Object { ':' + $_ + ':assemble' })
	& .\gradlew.bat @tasks --no-build-cache --console=plain -q
	if ($LASTEXITCODE -ne 0) { throw "Build failed." }
} finally { Pop-Location }

New-Item -ItemType Directory -Force $target | Out-Null
# Only jars for the checkout's Minecraft version: build/libs keeps jars from other versions' builds.
$gradleProps = Get-Content (Join-Path $root "gradle.properties")
$mcVersion = (($gradleProps | Where-Object { $_ -match '^minecraft_version\s*=' }) -split '=', 2)[1].Trim()
$fapi = (($gradleProps | Where-Object { $_ -match '^fabric_api_version\s*=' }) -split '=', 2)[1].Trim()
foreach ($m in $Mods) {
	Get-ChildItem $target -Filter "$m-*.jar" | Remove-Item -Confirm:$false
	Get-ChildItem (Join-Path $root "mods\$m\build\libs") -Filter "$m-*.jar" |
		Where-Object { $_.Name -notmatch "sources" -and $_.Name -like "*+$mcVersion.jar" } |
		Copy-Item -Destination $target
}

# Cristel Lib's auto structure config saves each mod's structure spacing on first launch and applies it ever after,
# so a rebuilt jar's spacing never takes effect. Drop our saved copies; it writes fresh ones from the new jars.
$cristel = Join-Path $profileDir "config\cristellib"
if (Test-Path $cristel) {
	Get-ChildItem $cristel -Directory | Where-Object { $_.Name -like "bubbas_*" } | ForEach-Object {
		Remove-Item $_.FullName -Recurse -Force -Confirm:$false
		"Cleared Cristel Lib's saved structure config for $($_.Name)"
	}
}

$ua = @{ 'User-Agent' = 'minecraft-repo-local-setup' }
# Fabric API matching gradle.properties, from Modrinth (SHA-512 checked), replacing outdated copies.
$existingFapi = @(Get-ChildItem $target -Filter "fabric-api-*.jar")
$hasMatchingFapi = $existingFapi | Where-Object { $_.Name -like "*$fapi*" }
if (-not $hasMatchingFapi) {
	$q = [uri]::EscapeDataString("[`"$mcVersion`"]"); $l = [uri]::EscapeDataString('["fabric"]')
	$v = (Invoke-RestMethod "https://api.modrinth.com/v2/project/P7dR8mSH/version?game_versions=$q&loaders=$l" -Headers $ua) |
		Where-Object version_number -eq $fapi | Select-Object -First 1
	if (-not $v) { throw "Fabric API $fapi for Minecraft $mcVersion not found on Modrinth." }
	$f = $v.files | Where-Object primary | Select-Object -First 1
	if (-not $f) { $f = $v.files | Select-Object -First 1 }
	$existingFapi | Remove-Item -Confirm:$false
	$dest = Join-Path $target $f.filename
	Invoke-WebRequest $f.url -OutFile $dest -Headers $ua
	if ((Get-FileHash $dest -Algorithm SHA512).Hash.ToLower() -ne $f.hashes.sha512) { Remove-Item $dest; throw "Fabric API checksum mismatch." }
}

# Stormie's Spiders (required by Reworked Mobs), pinned by version ID in gradle/stormies-spiders.gradle.
if ($Mods -contains "bubbas_reworked_mobs") {
	$stormiesLine = (Get-Content (Join-Path $root "gradle\stormies-spiders.gradle") | Select-String 'stormies-spiders:(\w+)').Matches[0]
	if ($stormiesLine) {
		$vid = $stormiesLine.Groups[1].Value
		$sv = Invoke-RestMethod "https://api.modrinth.com/v2/version/$vid" -Headers $ua
		$sf = $sv.files | Where-Object primary | Select-Object -First 1
		if (-not $sf) { $sf = $sv.files | Select-Object -First 1 }
		$sdest = Join-Path $target $sf.filename
		if (-not (Test-Path $sdest)) {
			Get-ChildItem $target -Filter "*stormies*spiders*.jar" | Remove-Item -Confirm:$false
			Invoke-WebRequest $sf.url -OutFile $sdest -Headers $ua
			if ((Get-FileHash $sdest -Algorithm SHA512).Hash.ToLower() -ne $sf.hashes.sha512) { Remove-Item $sdest; throw "Stormie's Spiders checksum mismatch." }
		}
	}
}

Write-Output "Installed into '$Profile':"
Get-ChildItem $target -Filter "*.jar" | ForEach-Object { "  $($_.Name)" }

# Our 32x textures (B16): the combined resource pack resourcepacks/bubbas_32x, built by tools/pack.py, copied into the
# profile's resourcepacks/ (replacing only older copies of it) and switched on in options.txt, above any Faithful
# 32x (file/Faithful...) or Classic Faithful 32x Jappa (file/CF32J...) entry. Old built-in entries (bubbas_<mod>:bubbas_<mod>_32x) are dropped.
# Pack switched off in the Modrinth app (renamed to .zip.disabled): the new copy stays disabled and off in options.txt.
$packScript = Join-Path $root "tools\pack.py"
if (Get-Command python -ErrorAction SilentlyContinue) { & python $packScript build bubbas_32x } else { & py -3 $packScript build bubbas_32x }
if ($LASTEXITCODE -ne 0) { throw "Building the 32x resource pack failed." }
$packVersion = (Get-Content (Join-Path $root "resourcepacks\bubbas_32x\VERSION") -TotalCount 1).Trim()
$packZip = Join-Path $root "build\packs\resourcepacks\bubbas_32x-$packVersion.zip"
$packDir = Join-Path $profileDir "resourcepacks"
New-Item -ItemType Directory -Force $packDir | Out-Null
$packNames = @(Get-ChildItem $packDir -Filter "bubbas_32x-*" | ForEach-Object Name)
$packOff = [bool]($packNames -like "*.zip.disabled") -and -not ($packNames -like "*.zip")
Get-ChildItem $packDir -Filter "bubbas_32x-*.zip*" | Remove-Item -Confirm:$false
$packName = if ($packOff) { "bubbas_32x-$packVersion.zip.disabled" } else { "bubbas_32x-$packVersion.zip" }
Copy-Item $packZip -Destination (Join-Path $packDir $packName)
Write-Output "  resourcepacks\$packName"

$options = Join-Path $profileDir "options.txt"
if (Test-Path $options) {
	$lines = @(Get-Content $options)
	$i = [array]::FindIndex($lines, [Predicate[string]] { param($l) $l.StartsWith("resourcePacks:") })
	$packs = if ($i -ge 0) { @(ConvertFrom-Json $lines[$i].Substring("resourcePacks:".Length)) } else { @("vanilla", "fabric") }
	$entry = "file/bubbas_32x-$packVersion.zip"
	$kept = @($packs | Where-Object { $_ -notmatch '^bubbas_[a-z0-9_]+:bubbas_[a-z0-9_]+_32x$' -and $_ -notmatch '^file/bubbas_32x-.*\.zip$' })
	$cf = -1
	for ($k = 0; $k -lt $kept.Count; $k++) { if ($kept[$k] -like "file/CF32J*" -or $kept[$k] -like "file/Faithful*") { $cf = $k } }
	$new = if ($packOff) { $kept } elseif ($cf -ge 0) { @($kept[0..$cf]) + $entry + @($kept | Select-Object -Skip ($cf + 1)) } else { $kept + $entry }
	$line = "resourcePacks:" + (ConvertTo-Json @($new) -Compress)
	if ($i -ge 0) { $lines[$i] = $line } else { $lines += $line }
	Set-Content -Path $options -Value $lines -Encoding utf8NoBOM
	Write-Output ("  options.txt: $entry " + $(if ($packOff) { "left off (disabled in the Modrinth app)" } else { "switched on" }))
} else {
	Write-Output "No options.txt in '$Profile' yet: start the game once, then run this again to switch the 32x pack on."
}

# The test world (specs/testworld/README.md): copy the pristine world into saves/ if the profile has none. -ResetWorld
# writes over the owner's copy with a fresh one (owner: no old copies kept).
$pristine = Join-Path $root "testworlds\bubba-test-world"
$saves = Join-Path $modrinth "profiles\$Profile\saves"
$copy = Join-Path $saves "Bubba Test World"
if (Test-Path (Join-Path $pristine "level.dat")) {
	New-Item -ItemType Directory -Force $saves | Out-Null
	if ($ResetWorld) {
		# Owner: no old copies; a reset writes over the test world. Also clears backups left by earlier versions of this script.
		Get-ChildItem $saves -Directory -Filter "Bubba Test World (old *)" | Remove-Item -Recurse -Force
		if (Test-Path $copy) {
			Remove-Item $copy -Recurse -Force
			Write-Output "Wrote over your test world with a fresh copy"
		}
	}
	if (-not (Test-Path $copy)) {
		Copy-Item $pristine $copy -Recurse
		Write-Output "Test world copied to saves\Bubba Test World"
	} else {
		$new = Join-Path $pristine "BUILD_INFO.txt"; $have = Join-Path $copy "BUILD_INFO.txt"
		if ((Test-Path $new) -and (-not (Test-Path $have) -or (Get-Item $new).LastWriteTime -gt (Get-Item $have).LastWriteTime)) {
			Write-Output "Note: a newer test world has been built. Your copy was kept; run with -ResetWorld to write over it with the new one."
		}
	}
} else {
	Write-Output "No test world built yet (python tools/build-testworld.py); skipped."
}

# The natural test world (specs/testworld/natural-world.md "Natural world"): the same, as its own save "Bubba Natural World".
$naturalPristine = Join-Path $root "testworlds\bubba-natural-world"
$naturalCopy = Join-Path $saves "Bubba Natural World"
if (Test-Path (Join-Path $naturalPristine "level.dat")) {
	New-Item -ItemType Directory -Force $saves | Out-Null
	if ($ResetWorld -and (Test-Path $naturalCopy)) {
		Remove-Item $naturalCopy -Recurse -Force
		Write-Output "Wrote over your natural test world with a fresh copy"
	}
	if (-not (Test-Path $naturalCopy)) {
		Copy-Item $naturalPristine $naturalCopy -Recurse
		Write-Output "Natural test world copied to saves\Bubba Natural World"
	} else {
		$new = Join-Path $naturalPristine "SPOTS.txt"; $have = Join-Path $naturalCopy "SPOTS.txt"
		if ((Test-Path $new) -and (-not (Test-Path $have) -or (Get-Item $new).LastWriteTime -gt (Get-Item $have).LastWriteTime)) {
			Write-Output "Note: a newer natural test world has been built. Your copy was kept; run with -ResetWorld to write over it."
		}
	}
}
