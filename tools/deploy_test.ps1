param(
    [string]$InstanceName = "1.21.1",
    [string]$PrismInstancesRoot = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

$modsDir = Join-Path (Join-Path $PrismInstancesRoot $InstanceName) "minecraft\mods"
if (-not (Test-Path $modsDir)) { throw "Test profile mods folder not found: $modsDir" }

# Ensure Minecraft is closed before touching JARs.
$running = Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match "minecraft|PrismLauncher|net\.fabricmc" }
if ($running) {
    throw "Minecraft appears to be running. Close it before deploying."
}

$repoRoot = Split-Path -Parent $PSScriptRoot
$woJar = Get-ChildItem (Join-Path $repoRoot "gradle\build\release\Whiteout-*.jar") -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$echoJar = Get-ChildItem (Join-Path $repoRoot "echo-addon\build\libs\*.jar") -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-dev*" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1

if (-not $woJar) { throw "Whiteout JAR not found. Run tools\build_whiteout_and_echo.ps1 first." }
if (-not $echoJar) { throw "Echo JAR not found. Run tools\build_whiteout_and_echo.ps1 first." }

$existingWo = @(Get-ChildItem $modsDir -Filter "Whiteout-*.jar" -ErrorAction SilentlyContinue)
$existingEcho = @(Get-ChildItem $modsDir -Filter "Echo-*.jar" -ErrorAction SilentlyContinue)
if ($existingWo.Count -gt 1) { throw "Duplicate Whiteout JARs found in $modsDir" }
if ($existingEcho.Count -gt 1) { throw "Duplicate Echo JARs found in $modsDir" }

$backupRoot = Join-Path (Join-Path $PrismInstancesRoot $InstanceName) "minecraft\archive_mod"
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupDir = $backupRoot

$woSrcHash = (Get-FileHash $woJar.FullName -Algorithm SHA256).Hash
$echoSrcHash = (Get-FileHash $echoJar.FullName -Algorithm SHA256).Hash

Write-Host "Target : $modsDir" -ForegroundColor Cyan
Write-Host "Backup : $backupDir"
Write-Host "New WO : $($woJar.Name) ($woSrcHash)"
Write-Host "New E  : $($echoJar.Name) ($echoSrcHash)"

if ($DryRun) {
    Write-Host "[DRY-RUN] No files were modified." -ForegroundColor Yellow
    return
}

foreach ($src in @($woJar,$echoJar)) {
    $isEcho = $src.Name -like "Echo-*"
    $old = if ($isEcho) { $existingEcho } else { $existingWo }
    $dir = if ($isEcho) { Join-Path $backupRoot "Echo" } else { $backupRoot }
    $dest = Join-Path $modsDir $src.Name
    $hash = (Get-FileHash -LiteralPath $src.FullName).Hash
    if ($old -and $old.Name -eq $src.Name -and (Get-FileHash -LiteralPath $old.FullName).Hash -eq $hash) { continue }
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    $stage = Join-Path $dir "$($src.Name).$stamp.tmp"
    Copy-Item -LiteralPath $src.FullName -Destination $stage
    if ((Get-FileHash -LiteralPath $stage).Hash -ne $hash) { throw "Copy verification failed" }
    if ($old) {
        $prior = Join-Path $dir "$($old.BaseName)_$stamp.jar"
        Move-Item -LiteralPath $old.FullName -Destination $prior
    }
    try { Move-Item -LiteralPath $stage -Destination $dest }
    catch {
        if ($old) { Move-Item -LiteralPath $prior -Destination $old.FullName }
        throw
    }
    if (!$isEcho) {
        Get-ChildItem -LiteralPath $dir -File -Filter "Whiteout-*.jar" |
            Sort-Object LastWriteTime -Descending | Select-Object -Skip 3 |
            ForEach-Object { Remove-Item -LiteralPath $_.FullName }
    }
}

$woDest = Join-Path $modsDir $woJar.Name
$echoDest = Join-Path $modsDir $echoJar.Name



$woDstHash = (Get-FileHash $woDest -Algorithm SHA256).Hash
$echoDstHash = (Get-FileHash $echoDest -Algorithm SHA256).Hash
if ($woSrcHash -ne $woDstHash) { throw "SHA-256 mismatch after copying Whiteout JAR!" }
if ($echoSrcHash -ne $echoDstHash) { throw "SHA-256 mismatch after copying Echo JAR!" }

Write-Host "Deployed and verified Whiteout + Echo successfully!" -ForegroundColor Green