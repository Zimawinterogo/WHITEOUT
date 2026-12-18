param(
    [string]$InstanceName = "WHITEOUT-SOLO-Key",
    [string]$PrismInstancesRoot = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

# Safety guard: NEVER allow accidental deployment to the main profile.
if ($InstanceName -eq "1.21.1" -or $InstanceName -match "(?i)^main$") {
    throw "Refusing to deploy to main profile '$InstanceName'. Use a dedicated test profile (default: WHITEOUT-SOLO-Key)."
}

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

$backupRoot = Join-Path (Join-Path $PrismInstancesRoot $InstanceName) "minecraft\mods_backups"
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupDir = Join-Path $backupRoot $stamp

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

New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
foreach ($old in ($existingWo + $existingEcho)) {
    Copy-Item $old.FullName (Join-Path $backupDir $old.Name) -Force
    Remove-Item $old.FullName -Force
}

$woDest = Join-Path $modsDir $woJar.Name
$echoDest = Join-Path $modsDir $echoJar.Name
Copy-Item $woJar.FullName $woDest -Force
Copy-Item $echoJar.FullName $echoDest -Force

$woDstHash = (Get-FileHash $woDest -Algorithm SHA256).Hash
$echoDstHash = (Get-FileHash $echoDest -Algorithm SHA256).Hash
if ($woSrcHash -ne $woDstHash) { throw "SHA-256 mismatch after copying Whiteout JAR!" }
if ($echoSrcHash -ne $echoDstHash) { throw "SHA-256 mismatch after copying Echo JAR!" }

Write-Host "Deployed and verified Whiteout + Echo successfully!" -ForegroundColor Green