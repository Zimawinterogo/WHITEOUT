param(
    [string]$JavaHome = "F:\Program Files\Java\jdk-21.0.12.1",
    [string]$GradleUserHome = ""
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path "$JavaHome\bin\java.exe")) {
    throw "JDK 21 not found at: $JavaHome"
}

$env:JAVA_HOME = $JavaHome
$env:Path = "$JavaHome\bin;$env:Path"

if ($GradleUserHome -ne "") {
    New-Item -ItemType Directory -Force -Path $GradleUserHome | Out-Null
    $env:GRADLE_USER_HOME = $GradleUserHome
}

$repoRoot = Split-Path -Parent $PSScriptRoot
$gradleDir = Join-Path $repoRoot "gradle"
$echoDir = Join-Path $repoRoot "echo-addon"
$gradlew = Join-Path $gradleDir "gradlew.bat"

if (-not (Test-Path $gradlew)) {
    throw "gradlew.bat not found at: $gradlew"
}

Write-Host "=== Java Version ===" -ForegroundColor Cyan
& "$JavaHome\bin\java.exe" -version

Write-Host "`n=== Building Whiteout ===" -ForegroundColor Cyan
Push-Location $gradleDir
try {
    & $gradlew clean assembleWhiteout check
    if ($LASTEXITCODE -ne 0) { throw "Whiteout build failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}

$woJar = Get-ChildItem (Join-Path $gradleDir "build\release\Whiteout-*.jar") | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $woJar) {
    throw "Built Whiteout JAR not found in gradle\build\release"
}

Write-Host "`n=== Building Echo Addon against $($woJar.Name) ===" -ForegroundColor Cyan
& $gradlew -p $echoDir clean build "-PwhiteoutJar=$($woJar.FullName)"
if ($LASTEXITCODE -ne 0) { throw "Echo addon build failed with exit code $LASTEXITCODE" }

$echoJar = Get-ChildItem (Join-Path $echoDir "build\libs\*.jar") | Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-dev*" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1

Write-Host "`n=== Build Artifacts ===" -ForegroundColor Green
$woHash = (Get-FileHash $woJar.FullName -Algorithm SHA256).Hash
Write-Host "Whiteout: $($woJar.FullName)"
Write-Host "SHA-256 : $woHash"

if ($echoJar) {
    $echoHash = (Get-FileHash $echoJar.FullName -Algorithm SHA256).Hash
    Write-Host "Echo    : $($echoJar.FullName)"
    Write-Host "SHA-256 : $echoHash"
} else {
    Write-Warning "Echo release JAR not found in echo-addon\build\libs"
}

Write-Host "`nDone. Install manually to a TEST Prism instance first (do NOT overwrite main 1.21.1 until verified)." -ForegroundColor Yellow