param(
    [string]$JavaHome = "",
    [string]$GradleUserHome = "$env:USERPROFILE\.gradle",
    [switch]$Online,
    [string]$TestWorld = "",
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"

function Resolve-Jdk21([string]$Requested) {
    if ($Requested -and (Test-Path (Join-Path $Requested "bin\javac.exe"))) { return $Requested }
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\javac.exe")) -and (Test-Path (Join-Path $env:JAVA_HOME "release")) -and ([System.IO.File]::ReadAllText((Join-Path $env:JAVA_HOME "release")) -match 'JAVA_VERSION="21\.')) { return $env:JAVA_HOME }
    $candidates = @()
    foreach ($root in @("F:\Program Files\Java", "C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "F:\Users\jabac\.jdks")) {
        if (Test-Path $root) {
            $candidates += Get-ChildItem $root -Directory -Filter "jdk-21*" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
        }
    }
    foreach ($c in $candidates) {
        if (Test-Path (Join-Path $c "bin\javac.exe")) { return $c }
    }
    throw "Working JDK 21 not found. Pass -JavaHome <path-to-jdk-21>."
}

$JavaHome = Resolve-Jdk21 $JavaHome
$env:JAVA_HOME = $JavaHome
$env:Path = "$JavaHome\bin;$env:Path"

if ($GradleUserHome -and (Test-Path $GradleUserHome)) {
    $env:GRADLE_USER_HOME = $GradleUserHome
} elseif (Test-Path "F:\Users\jabac\.gradle") {
    $env:GRADLE_USER_HOME = "F:\Users\jabac\.gradle"
} else {
    Write-Warning "Gradle cache directory not found at '$GradleUserHome'. Continuing with default."
}

$repoRoot = Split-Path -Parent $PSScriptRoot
$gradleDir = Join-Path $repoRoot "gradle"
$echoDir = Join-Path $repoRoot "echo-addon"
$gradlew = Join-Path $gradleDir "gradlew.bat"
$logDir = Join-Path $PSScriptRoot "logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$logFile = Join-Path $logDir ("build-" + (Get-Date -Format "yyyyMMdd-HHmmss") + ".log")

Start-Transcript -Path $logFile -Force | Out-Null
try {
    if (-not (Test-Path $gradlew)) { throw "gradlew.bat not found at: $gradlew" }

    Write-Host "=== Environment ===" -ForegroundColor Cyan
    Write-Host "JAVA_HOME       : $env:JAVA_HOME"
    Write-Host "GRADLE_USER_HOME: $env:GRADLE_USER_HOME"
    Write-Host "Offline mode    : $(-not $Online)"
    & "$JavaHome\bin\java.exe" -version

    if (-not $SkipTests) {
        Write-Host "`n=== Pure-Java Policy Tests (JDK 21) ===" -ForegroundColor Cyan
        $tmp = Join-Path $env:TEMP "whiteout-policy-tests"
        if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
        New-Item -ItemType Directory -Path $tmp | Out-Null
        Push-Location $gradleDir
        try {
            $sources = @(
                "src\main\java\dev\whiteout\power\LoopPolicy.java",
                "src\main\java\dev\whiteout\power\InteractionGlow.java",
                "src\main\java\dev\whiteout\power\LakeStoryPolicy.java",
                "src\main\java\dev\whiteout\power\SoloReplayPolicy.java",
                "src\main\java\dev\whiteout\power\ReplayRecoveryPolicy.java",
                "src\main\java\dev\whiteout\power\SoloFinalePolicy.java",
                "src\main\java\dev\whiteout\power\AtmosphereSoundPolicy.java",
                "src\main\java\dev\whiteout\power\GeneratorSoundWatchdog.java",
                "src\main\java\dev\whiteout\power\ZoneMusicContinuity.java",
                "src\main\java\dev\whiteout\power\DuoReliabilityPolicy.java"
            ) | Where-Object { Test-Path $_ }
            $tests = @(
                "tests\LoopPolicyTest.java",
                "tests\InteractionGlowTest.java",
                "tests\LakeStoryPolicyTest.java",
                "tests\SoloReplayPolicyTest.java",
                "tests\ReplayRecoveryPolicyTest.java",
                "tests\SoloFinalePolicyTest.java",
                "tests\AtmosphereSoundPolicyTest.java",
                "tests\GeneratorSoundWatchdogTest.java",
                "tests\ZoneMusicContinuityTest.java",
                "tests\DuoReliabilityPolicyTest.java"
            ) | Where-Object { Test-Path $_ }
            if ((Test-Path "src\main\java\dev\whiteout\power\SaveIntegrityPolicy.java") -and (Test-Path "tests\SaveIntegrityPolicyTest.java")) {
                $sources += "src\main\java\dev\whiteout\power\SaveIntegrityPolicy.java"
                $tests += "tests\SaveIntegrityPolicyTest.java"
            }
            $sources += @("src\main\java\dev\whiteout\power\AudioHorrorDirectorPolicy.java", "src\main\java\dev\whiteout\power\DeadFrequencyPolicy.java", "src\main\java\dev\whiteout\power\DispatchOfficePolicy.java", "src\main\java\dev\whiteout\power\TransformerNetworkPolicy.java", "src\main\java\dev\whiteout\power\WeatherStationPolicy.java", "src\main\java\dev\whiteout\power\CorrespondencePolicy.java", "src\main\java\dev\whiteout\power\SideQuestPolicy.java", "src\main\java\dev\whiteout\power\HintEscalationPolicy.java", "src\main\java\dev\whiteout\power\PropInteractionCatalog.java")
            $tests += @("tests\AudioHorrorDirectorPolicyTest.java", "tests\DeadFrequencyPolicyTest.java", "tests\DispatchOfficePolicyTest.java", "tests\TransformerNetworkPolicyTest.java", "tests\WeatherStationPolicyTest.java", "tests\CorrespondencePolicyTest.java", "tests\SideQuestPolicyTest.java", "tests\HintEscalationPolicyTest.java", "tests\PropInteractionCatalogTest.java", "tests\Session02LifecycleTest.java")
            & "$JavaHome\bin\javac.exe" --release 21 -encoding UTF-8 -d $tmp @sources @tests
            if ($LASTEXITCODE -ne 0) { throw "Policy test compilation failed." }
            foreach ($t in $tests) {
                $cls = [System.IO.Path]::GetFileNameWithoutExtension($t)
                $testArgs = @()
                if ($TestWorld) { $testArgs += "-Dwhiteout.testWorld=$TestWorld" }
                & "$JavaHome\bin\java.exe" @testArgs -cp $tmp $cls
                if ($LASTEXITCODE -ne 0) { throw "Test failed: $cls" }
            }
        } finally {
            Pop-Location
        }
    }

    $gradleFlags = @("--no-daemon")
    if (-not $Online) { $gradleFlags += "--offline" }

    Write-Host "`n=== Building Whiteout ===" -ForegroundColor Cyan
    Push-Location $gradleDir
    try {
        & $gradlew assembleWhiteout @gradleFlags
        if ($LASTEXITCODE -ne 0) { throw "Whiteout build failed with exit code $LASTEXITCODE" }
    } finally {
        Pop-Location
    }

    $woJar = Get-ChildItem (Join-Path $gradleDir "build\release\Whiteout-*.jar") | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $woJar) { throw "Built Whiteout JAR not found in gradle\build\release" }

    # Verify required entries inside Whiteout JAR
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($woJar.FullName)
    try {
        foreach ($req in @("fabric.mod.json", "assets/whiteout/shaders/winter.fsh", "assets/whiteout/shaders/snow.frag")) {
            if (-not $zip.GetEntry($req)) { throw "Missing required resource in Whiteout JAR: $req" }
        }
    } finally { $zip.Dispose() }

    Write-Host "`n=== Building Echo Addon against $($woJar.Name) ===" -ForegroundColor Cyan
    & $gradlew -p $echoDir build "-PwhiteoutJar=$($woJar.FullName)" @gradleFlags
    if ($LASTEXITCODE -ne 0) { throw "Echo addon build failed with exit code $LASTEXITCODE" }

    $echoJar = Get-ChildItem (Join-Path $echoDir "build\libs\*.jar") | Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-dev*" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $echoJar) { throw "Echo release JAR not found in echo-addon\build\libs" }

    $woHash = (Get-FileHash $woJar.FullName -Algorithm SHA256).Hash
    $echoHash = (Get-FileHash $echoJar.FullName -Algorithm SHA256).Hash
    Write-Host "`n=== Build Artifacts ===" -ForegroundColor Green
    Write-Host "Whiteout: $($woJar.FullName)"
    Write-Host "SHA-256 : $woHash"
    Write-Host "Echo    : $($echoJar.FullName)"
    Write-Host "SHA-256 : $echoHash"
    Write-Host "Log     : $logFile"
} finally {
    Stop-Transcript | Out-Null
}