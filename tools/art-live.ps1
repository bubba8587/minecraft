# dte:A3
# Live art editing: two folder resource packs in a Modrinth App profile whose contents are links to the repo's own
# texture and model folders. Edit a PNG or model in the repo, press F3+T in game, see it.
#
#   pwsh tools/art-live.ps1                      # profile "mod testing"
#   pwsh tools/art-live.ps1 -Profile "other"
#   pwsh tools/art-live.ps1 -Remove              # take the live packs out again
#
# bubbas_art_live      the 16x set (each mod's assets), switched on above everything else
# bubbas_art_live_32x  the 32x set, left off: switch it on in the Resource Packs screen when working on 32x
param(
	[string]$Profile = "mod testing",
	[switch]$Remove
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$profileDir = Join-Path $env:APPDATA "ModrinthApp\profiles\$Profile"
if (-not (Test-Path $profileDir)) { throw "No Modrinth profile named '$Profile'." }
$packDir = Join-Path $profileDir "resourcepacks"
$options = Join-Path $profileDir "options.txt"
$allowFile = Join-Path $profileDir "allowed_symlinks.txt"
$allowLine = "[prefix]" + (Join-Path $root "mods") + "\"
$live16 = "bubbas_art_live"
$live32 = "bubbas_art_live_32x"

# Remove a live pack: links first, so nothing in the repo is touched
function Remove-LivePack([string]$name) {
	$dir = Join-Path $packDir $name
	if (-not (Test-Path $dir)) { return }
	$assets = Join-Path $dir "assets"
	if (Test-Path $assets) {
		Get-ChildItem $assets -Force | ForEach-Object {
			if (-not $_.LinkType) { throw "$($_.FullName) is a real folder, not a link: not removing it." }
			[IO.Directory]::Delete($_.FullName)
		}
	}
	Remove-Item $dir -Recurse -Force -Confirm:$false
}

# A real symlink where Windows allows it, a junction otherwise
function New-FolderLink([string]$path, [string]$target) {
	try {
		New-Item -ItemType SymbolicLink -Path $path -Target $target -ErrorAction Stop | Out-Null
		return "symlink"
	} catch {
		New-Item -ItemType Junction -Path $path -Target $target | Out-Null
		return "junction"
	}
}

function New-LivePack([string]$name, [string]$description, [hashtable]$namespaces) {
	$dir = Join-Path $packDir $name
	$assets = Join-Path $dir "assets"
	New-Item -ItemType Directory -Force $assets | Out-Null
	$format = (Get-Content (Join-Path $root "resourcepacks\bubbas_32x\pack.mcmeta") -Raw | ConvertFrom-Json).pack
	$meta = @{ pack = @{ description = $description; min_format = $format.min_format; max_format = $format.max_format } }
	Set-Content -Path (Join-Path $dir "pack.mcmeta") -Value (ConvertTo-Json $meta) -Encoding utf8NoBOM
	$kinds = @()
	foreach ($ns in ($namespaces.Keys | Sort-Object)) { $kinds += New-FolderLink (Join-Path $assets $ns) $namespaces[$ns] }
	Write-Output ("  resourcepacks\$name  ({0} folders, {1})" -f $namespaces.Count, (($kinds | Sort-Object -Unique) -join "/"))
}

# Switch a pack on (last = on top) or off in options.txt
function Set-PackEnabled([string[]]$on, [string[]]$off) {
	if (-not (Test-Path $options)) { Write-Output "  No options.txt yet: switch the pack on in the Resource Packs screen."; return }
	$running = Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='java.exe'" -ErrorAction SilentlyContinue |
		Where-Object { $_.CommandLine -and $_.CommandLine.Contains($profileDir) }
	if ($running) { Write-Output "  Minecraft is running on '$Profile': switch the pack on or off in the Resource Packs screen."; return }
	$lines = @(Get-Content $options)
	$i = [array]::FindIndex($lines, [Predicate[string]] { param($l) $l.StartsWith("resourcePacks:") })
	$packs = if ($i -ge 0) { @(ConvertFrom-Json $lines[$i].Substring("resourcePacks:".Length)) } else { @("vanilla", "fabric") }
	$new = @($packs | Where-Object { $_ -notin $on -and $_ -notin $off }) + $on
	$line = "resourcePacks:" + (ConvertTo-Json @($new) -Compress)
	if ($i -ge 0) { $lines[$i] = $line } else { $lines += $line }
	Set-Content -Path $options -Value $lines -Encoding utf8NoBOM
}

Remove-LivePack $live16
Remove-LivePack $live32
if ($Remove) {
	Set-PackEnabled @() @("file/$live16", "file/$live32")
	if (Test-Path $allowFile) {
		$kept = @(Get-Content $allowFile | Where-Object { $_ -ne $allowLine })
		if ($kept.Count) { Set-Content -Path $allowFile -Value $kept -Encoding utf8NoBOM } else { Remove-Item $allowFile -Confirm:$false }
	}
	Write-Output "Live art packs removed from '$Profile'."
	return
}

# Every mod's asset namespaces, 16x and 32x
$set16 = @{}; $set32 = @{}
foreach ($mod in Get-ChildItem (Join-Path $root "mods") -Directory) {
	$props = Join-Path $mod.FullName "gradle.properties"
	if ((Test-Path $props) -and ((Get-Content $props) -match '^\s*internal\s*=\s*true\s*$|^\s*disabled\s*=\s*\S')) { continue }
	foreach ($pair in @(
		@{ set = $set16; assets = Join-Path $mod.FullName "src\main\resources\assets" },
		@{ set = $set32; assets = Join-Path $mod.FullName "src\main\resources\resourcepacks\$($mod.Name)_32x\assets" })) {
		if (-not (Test-Path $pair.assets)) { continue }
		foreach ($ns in Get-ChildItem $pair.assets -Directory) {
			if ($pair.set.ContainsKey($ns.Name)) { Write-Output "  Skipped $($ns.FullName): '$($ns.Name)' is already linked from another mod."; continue }
			$pair.set[$ns.Name] = $ns.FullName
		}
	}
}

New-Item -ItemType Directory -Force $packDir | Out-Null
Write-Output "Live art packs in '$Profile':"
New-LivePack $live16 "Bubba's Mods: live art from the repo (16x)" $set16
New-LivePack $live32 "Bubba's Mods: live art from the repo (32x)" $set32

# Minecraft's own allow list for linked folders
$allow = if (Test-Path $allowFile) { @(Get-Content $allowFile) } else { @() }
if ($allow -notcontains $allowLine) { Set-Content -Path $allowFile -Value ($allow + $allowLine) -Encoding utf8NoBOM }

Set-PackEnabled @("file/$live16") @("file/$live32")
Write-Output "Edit files under mods\<mod>\src\main\resources, then press F3+T in game."
