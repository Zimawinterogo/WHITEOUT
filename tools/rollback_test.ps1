param(
    [string]$InstanceName = "WHITEOUT-SOLO-Key",
    [string]$PrismInstancesRoot = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances",
    [string]$BackupName = "",
    [switch]$Force
)

$ErrorActionPreference = "Stop"

if ($InstanceName -eq "1.21.1" -or $InstanceName -match "(?i)^main$") {
    throw "Refusing to rollback main profile '$InstanceName'."
}

$instanceDir = Join-Path $PrismInstancesRoot $InstanceName
$modsDir = Join-Path $instanceDir "minecraft\mods"
$running = Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match "minecraft|PrismLauncher|net\.fabricmc" }
if ($running) {
    throw "Minecraft appears to be running. Close it before rolling back."
}
$backupRoot = Join-Path $instanceDir "minecraft\mods_backups"
if (-not (Test-Path $backupRoot)) { throw "No backups folder found at: $backupRoot" }

$backups = @(Get-ChildItem $backupRoot -Directory | Sort-Object Name -Descending)
if ($backups.Count -eq 0) { throw "No backup snapshots found in: $backupRoot" }

if (-not $BackupName) {
    Write-Host "Available backups:" -ForegroundColor Cyan
    foreach ($b in $backups) {
        $files = (Get-ChildItem $b.FullName -Filter "*.jar" | Select-Object -ExpandProperty Name) -join ", "
        Write-Host "  - $($b.Name) : $files"
    }
    $BackupName = Read-Host "Enter backup name to restore"
}

$chosen = Join-Path $backupRoot $BackupName
if (-not (Test-Path $chosen)) { throw "Backup not found: $chosen" }

$restoreJars = @(Get-ChildItem $chosen -Filter "*.jar")
if ($restoreJars.Count -eq 0) { throw "No JAR files inside backup: $chosen" }

foreach ($j in $restoreJars) {
    $hash = (Get-FileHash $j.FullName -Algorithm SHA256).Hash
    Write-Host "Will restore: $($j.Name) ($hash)"
}

if (-not $Force) {
    $confirm = Read-Host "Proceed with rollback to '$BackupName'? (yes/no)"
    if ($confirm -ne "yes") { Write-Host "Cancelled."; return }
}

# Save current JARs before rollback
$preDir = Join-Path $backupRoot ("pre-rollback-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
New-Item -ItemType Directory -Force -Path $preDir | Out-Null
foreach ($cur in (Get-ChildItem (Join-Path $modsDir "*") -Include "Whiteout-*.jar","Echo-*.jar" -File -ErrorAction SilentlyContinue)) {
    Copy-Item $cur.FullName (Join-Path $preDir $cur.Name) -Force
    Remove-Item $cur.FullName -Force
}

foreach ($j in $restoreJars) {
    $dest = Join-Path $modsDir $j.Name
    Copy-Item $j.FullName $dest -Force
    if ((Get-FileHash $j.FullName -Algorithm SHA256).Hash -ne (Get-FileHash $dest -Algorithm SHA256).Hash) {
        throw "SHA-256 verification failed restoring $($j.Name)!"
    }
}

Write-Host "Rollback to '$BackupName' completed. Previous JARs saved at: $preDir" -ForegroundColor Green