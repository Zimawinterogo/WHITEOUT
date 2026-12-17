# Run from a dedicated checkout, never an active Minecraft installation.
[CmdletBinding()]
param(
    [string]$WhiteoutVersion = '3.26.0',
    [string]$EchoVersion = '1.4.0',
    [string]$WhiteoutMusicSource = ''
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
function Invoke-Checked {
    param([string]$Executable, [string[]]$Arguments)
    Write-Host ">> $Executable $($Arguments -join ' ')"
    & $Executable @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $Executable" }
}
$wrapper = Join-Path $root 'gradle/gradlew.bat'
$world = Join-Path $root 'saves/world'
$qa = Join-Path $root 'docs/handoff/qa-release-jars.py'
$preflight = Join-Path $root 'docs/handoff/qa-solo-preflight.mjs'
$mainJar = Join-Path $root "gradle/build/release/Whiteout-$WhiteoutVersion-1.21.1.jar"
$echoJar = Join-Path $root "echo-addon/build/libs/Echo-$EchoVersion.jar"
if ($WhiteoutMusicSource) {
    $WhiteoutMusicSource = (Resolve-Path -LiteralPath $WhiteoutMusicSource).Path
}
Push-Location $root
try {
    Invoke-Checked -Executable 'git' -Arguments @('rev-parse','HEAD')
    Invoke-Checked -Executable 'node' -Arguments @($preflight,$world)
    Invoke-Checked -Executable 'node' -Arguments @((Join-Path $root 'docs/handoff/qa-grid-preflight.mjs'),$world)
    $mainArgs = @('clean','build')
    if ($WhiteoutMusicSource) { $mainArgs += "-PwhiteoutMusicSource=$WhiteoutMusicSource" }
    Push-Location (Join-Path $root 'gradle')
    try { Invoke-Checked -Executable $wrapper -Arguments $mainArgs }
    finally { Pop-Location }
    if (-not (Test-Path -LiteralPath $mainJar -PathType Leaf)) {
        throw "Missing complete Whiteout release: $mainJar"
    }
    Push-Location (Join-Path $root 'echo-addon')
    try {
        Invoke-Checked -Executable $wrapper -Arguments @("-PwhiteoutJar=$mainJar",'clean','build')
    } finally { Pop-Location }
    if (-not (Test-Path -LiteralPath $echoJar -PathType Leaf)) { throw "Missing Echo release: $echoJar" }
    Invoke-Checked -Executable 'python' -Arguments @($qa,$mainJar,$echoJar,'--whiteout-version',$WhiteoutVersion,'--echo-version',$EchoVersion)
    Write-Host 'BUILD AND STATIC PREFLIGHT PASSED. No game launch or installation was performed.'
    Get-FileHash -Algorithm SHA256 -LiteralPath $mainJar,$echoJar | Format-List
} finally { Pop-Location }
