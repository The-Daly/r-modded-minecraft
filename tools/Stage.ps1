param([switch]$CoreOnly, [string]$SourceDirectory)
$ErrorActionPreference = 'Stop'
$entries = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'dependencies.json') -Raw | ConvertFrom-Json
$selected = @($entries | Where-Object { !$CoreOnly -or $_.core })
$expected = if ($CoreOnly) { 2 } else { 8 }
if ($selected.Count -ne $expected) { throw 'Incomplete dependency list.' }
$custom = @(Get-ChildItem -LiteralPath $PSScriptRoot -File -Filter '*.jar')
if ($custom.Count -ne 1) { throw 'Extract the kit into its own empty folder.' }
$label = if ($CoreOnly) { 'Core' } else { 'Terrain' }
$destination = Join-Path $PSScriptRoot "REMMY-$label"
if (Test-Path -LiteralPath $destination) { throw 'Output already exists. Extract into a fresh folder.' }
$temp = Join-Path $PSScriptRoot ([guid]::NewGuid().ToString())
$mods = Join-Path $temp 'mods'
New-Item -ItemType Directory -Path $mods -Force | Out-Null
foreach ($item in $selected) {
    if ($item.file -notmatch '^[a-zA-Z0-9+_.-]+\.jar$' -or $item.download -cnotmatch '^https://(cdn\.modrinth\.com|edge\.forgecdn\.net)/') { throw 'Unexpected dependency.' }
    $out = Join-Path $mods $item.file
    Write-Host "Checking $($item.file)"
    if ($SourceDirectory) {
        Copy-Item -LiteralPath (Join-Path $SourceDirectory $item.file) -Destination $out
    } else {
        Invoke-WebRequest -UseBasicParsing -Uri $item.download -OutFile $out
    }
    if ((Get-FileHash -LiteralPath $out -Algorithm SHA512).Hash -ne $item.sha512) { throw "Checksum mismatch for $($item.file). Do not install." }
}
Copy-Item -LiteralPath $custom[0].FullName -Destination $mods
if (@(Get-ChildItem -LiteralPath $mods -File).Count -ne ($expected + 1)) { throw 'Unexpected file count.' }
[System.IO.Directory]::Move($temp, $destination)
Write-Host "Ready. Copy the JAR files from $destination/mods into a new test profile."
