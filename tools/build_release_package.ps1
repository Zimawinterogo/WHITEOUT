param(
    [string]$OutputDir = "",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
if (-not $OutputDir) {
    $OutputDir = Join-Path $repoRoot ("release\whiteout-pkg-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
}

$woJar = Get-ChildItem (Join-Path $repoRoot "gradle\build\release\Whiteout-*.jar") -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$echoJar = Get-ChildItem (Join-Path $repoRoot "echo-addon\build\libs\*.jar") -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-dev*" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1

if (-not $woJar -or -not $echoJar) {
    Write-Warning "Built JARs missing. Run tools\build_whiteout_and_echo.ps1 before final packaging."
}

Write-Host "Release package target: $OutputDir" -ForegroundColor Cyan
Write-Host "Docs: README_PLAYER.md, RELEASE_CHECKLIST.md, KNOWN_ISSUES.md, BUILD_MANIFEST.json"
Write-Host "Excludes: logs, caches, temp files, old builds, local absolute paths, tokens, dev tools."

if ($DryRun) {
    Write-Host "[DRY-RUN] No files written." -ForegroundColor Yellow
    return
}

New-Item -ItemType Directory -Force -Path (Join-Path $OutputDir "mods") | Out-Null
foreach ($doc in @("README_PLAYER.md", "RELEASE_CHECKLIST.md", "KNOWN_ISSUES.md", "BUILD_MANIFEST.json")) {
    $src = Join-Path $repoRoot $doc
    if (Test-Path $src) { Copy-Item $src (Join-Path $OutputDir $doc) -Force }
}
if ($woJar) { Copy-Item $woJar.FullName (Join-Path $OutputDir "mods\$($woJar.Name)") -Force }
if ($echoJar) { Copy-Item $echoJar.FullName (Join-Path $OutputDir "mods\$($echoJar.Name)") -Force }

$manifestPath = Join-Path $OutputDir "BUILD_MANIFEST.json"
if ((Test-Path $manifestPath) -and $woJar -and $echoJar) {
    $m = Get-Content $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
    $m.components.whiteout.sha256 = (Get-FileHash $woJar.FullName -Algorithm SHA256).Hash
    $m.components.echo.sha256 = (Get-FileHash $echoJar.FullName -Algorithm SHA256).Hash
    [System.IO.File]::WriteAllText($manifestPath, ($m | ConvertTo-Json -Depth 5), [System.Text.UTF8Encoding]::new($false))
}

Write-Host "Release package prepared at: $OutputDir" -ForegroundColor Green