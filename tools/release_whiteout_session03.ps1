param(
    [string]$PrismModsDir = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances\1.21.1\minecraft\mods",
    [string]$JavaHome = "",
    [string]$GradleUserHome = "F:\Users\jabac\.gradle",
    [switch]$Online,
    [switch]$SkipLoopTest,
    [switch]$NoInstall,
    [switch]$NoBundle
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
try {
    Write-Host "=== 1. Git Status & Version Check ===" -ForegroundColor Cyan
    $branch = (git -c safe.directory=$repoRoot rev-parse --abbrev-ref HEAD).Trim()
    $commit = (git -c safe.directory=$repoRoot rev-parse --short HEAD).Trim()
    $dirty = git -c safe.directory=$repoRoot status --short --untracked-files=no
    Write-Host "Branch : $branch ($commit)"
    if ($dirty) {
        Write-Warning "Uncommitted tracked changes detected:"
        Write-Host $dirty
    }

    $woVerLine = Select-String -Path "gradle\build.gradle" -Pattern "version\s*=\s*'([^']+)'" | Select-Object -First 1
    $ecVerLine = Select-String -Path "echo-addon\build.gradle" -Pattern "version\s*=\s*'([^']+)'" | Select-Object -First 1
    $woVer = if ($woVerLine) { $woVerLine.Matches[0].Groups[1].Value } else { "unknown" }
    $ecVer = if ($ecVerLine) { $ecVerLine.Matches[0].Groups[1].Value } else { "unknown" }
    Write-Host "Whiteout version : $woVer"
    Write-Host "Echo version     : $ecVer"

    Write-Host "`n=== 2. Running Unit Tests ===" -ForegroundColor Cyan
    $jdk = if ($JavaHome -and (Test-Path (Join-Path $JavaHome "bin\javac.exe"))) {
        $JavaHome
    } elseif ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\javac.exe"))) {
        $env:JAVA_HOME
    } else {
        "F:\Program Files\Java\jdk-21.0.12.1"
    }
    $javac = Join-Path $jdk "bin\javac.exe"
    $java = Join-Path $jdk "bin\java.exe"
    if (-not (Test-Path $javac)) { throw "JDK 21 javac not found at $javac" }

    $tmp = Join-Path $env:TEMP "whiteout-release-tests"
    if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $tmp | Out-Null

    $sources = @(
        "gradle\src\main\java\dev\whiteout\power\AtmosphereSoundPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\AudioHorrorDirectorPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\DeadFrequencyPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\DispatchOfficePolicy.java",
        "gradle\src\main\java\dev\whiteout\power\TransformerNetworkPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\WeatherStationPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\CorrespondencePolicy.java",
        "gradle\src\main\java\dev\whiteout\power\SideQuestPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\HintEscalationPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\PropInteractionCatalog.java",
        "gradle\src\main\java\dev\whiteout\power\LakeStoryPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\DuoReliabilityPolicy.java",
        "gradle\src\main\java\dev\whiteout\power\SoloReplayPolicy.java"
    )
    $tests = @(
        "gradle\tests\AtmosphereSoundPolicyTest.java",
        "gradle\tests\AudioHorrorDirectorPolicyTest.java",
        "gradle\tests\DeadFrequencyPolicyTest.java",
        "gradle\tests\DispatchOfficePolicyTest.java",
        "gradle\tests\TransformerNetworkPolicyTest.java",
        "gradle\tests\WeatherStationPolicyTest.java",
        "gradle\tests\CorrespondencePolicyTest.java",
        "gradle\tests\SideQuestPolicyTest.java",
        "gradle\tests\HintEscalationPolicyTest.java",
        "gradle\tests\PropInteractionCatalogTest.java",
        "gradle\tests\LakeStoryPolicyTest.java",
        "gradle\tests\Session02LifecycleTest.java"
    )
    if (-not $SkipLoopTest) {
        if ((Test-Path "gradle\src\main\java\dev\whiteout\power\LoopPolicy.java") -and (Test-Path "gradle\tests\LoopPolicyTest.java")) {
            $sources += "gradle\src\main\java\dev\whiteout\power\LoopPolicy.java"
            $tests += "gradle\tests\LoopPolicyTest.java"
        }
    } else {
        Write-Warning "Skipping LoopPolicyTest explicitly via -SkipLoopTest."
    }

    & $javac --release 21 -encoding UTF-8 -d $tmp @sources @tests
    if ($LASTEXITCODE -ne 0) { throw "Test compilation failed." }
    $testWorldDir = Join-Path $repoRoot "saves\world"
    foreach ($t in $tests) {
        $cls = [System.IO.Path]::GetFileNameWithoutExtension($t)
        & $java "-Dwhiteout.testWorld=$testWorldDir" -cp $tmp $cls
        if ($LASTEXITCODE -ne 0) { throw "Test failed: $cls" }
    }

    Write-Host "`n=== 3. Building Whiteout & Echo ===" -ForegroundColor Cyan
    $buildArgs = @("-ExecutionPolicy", "Bypass", "-File", "tools\build_whiteout_and_echo.ps1", "-SkipTests", "-JavaHome", $jdk, "-GradleUserHome", $GradleUserHome)
    if ($Online) { $buildArgs += "-Online" }
    & powershell @buildArgs
    if ($LASTEXITCODE -ne 0) { throw "Build script failed." }

    $woJar = Get-ChildItem "gradle\build\release\Whiteout-*.jar" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    $ecJar = Get-ChildItem "echo-addon\build\libs\*.jar" | Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-dev*" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $woJar) { throw "Built Whiteout JAR not found." }
    if (-not $ecJar) { throw "Built Echo JAR not found." }

    $woHash = (Get-FileHash $woJar.FullName -Algorithm SHA256).Hash
    $ecHash = (Get-FileHash $ecJar.FullName -Algorithm SHA256).Hash

    if (-not $NoInstall) {
        Write-Host "`n=== 4. Backup & Install to Prism Launcher ===" -ForegroundColor Cyan
        if (-not (Test-Path $PrismModsDir)) { throw "Prism mods directory not found: $PrismModsDir" }
        $minecraftDir = Split-Path -Parent $PrismModsDir
        $bakDir = Join-Path $minecraftDir ("mods_backups\" + (Get-Date -Format "yyyyMMdd-HHmmss"))
        New-Item -ItemType Directory -Force -Path $bakDir | Out-Null

        $existingMods = @()
        $existingMods += Get-ChildItem (Join-Path $PrismModsDir "Whiteout-*.jar") -ErrorAction SilentlyContinue
        $existingMods += Get-ChildItem (Join-Path $PrismModsDir "Echo-*.jar") -ErrorAction SilentlyContinue
        foreach ($f in $existingMods) {
            Copy-Item $f.FullName -Destination $bakDir -Force
            if (-not (Test-Path (Join-Path $bakDir $f.Name))) {
                throw "Backup failed for $($f.Name); aborting without modifying $PrismModsDir."
            }
        }
        Write-Host "Backed up $($existingMods.Count) existing mod file(s) to: $bakDir"

        try {
            foreach ($f in $existingMods) {
                Remove-Item $f.FullName -Force
            }
            Copy-Item $woJar.FullName, $ecJar.FullName -Destination $PrismModsDir -Force

            $instWo = Join-Path $PrismModsDir $woJar.Name
            $instEc = Join-Path $PrismModsDir $ecJar.Name
            $instWoHash = (Get-FileHash $instWo -Algorithm SHA256).Hash
            $instEcHash = (Get-FileHash $instEc -Algorithm SHA256).Hash
            if ($instWoHash -ne $woHash) { throw "Installed Whiteout SHA-256 mismatch!" }
            if ($instEcHash -ne $ecHash) { throw "Installed Echo SHA-256 mismatch!" }
        } catch {
            Write-Warning "Install failed ($($_.Exception.Message)). Restoring previous mods from backup..."
            Remove-Item (Join-Path $PrismModsDir $woJar.Name), (Join-Path $PrismModsDir $ecJar.Name) -Force -ErrorAction SilentlyContinue
            foreach ($f in $existingMods) {
                $bakFile = Join-Path $bakDir $f.Name
                if (Test-Path $bakFile) { Copy-Item $bakFile -Destination $PrismModsDir -Force }
            }
            throw
        }

        Write-Host "Verified installed JARs in: $PrismModsDir"
        Get-FileHash $instWo, $instEc -Algorithm SHA256 | Format-Table -AutoSize
    }

    if (-not $NoBundle) {
        Write-Host "`n=== 5. Creating Clean Tester Bundle ===" -ForegroundColor Cyan
        $stamp = Get-Date -Format "yyyyMMdd-HHmmss"
        $bundleRoot = Join-Path $repoRoot "release\session03-$stamp"
        $bundleMods = Join-Path $bundleRoot "mods"
        New-Item -ItemType Directory -Force -Path $bundleMods | Out-Null
        Copy-Item $woJar.FullName, $ecJar.FullName -Destination $bundleMods -Force

        $readme = @(
            "WHITEOUT Session 03 Tester Bundle"
            "================================="
            "Branch   : $branch ($commit)"
            "Whiteout : $($woJar.Name) (v$woVer)"
            "  SHA-256: $woHash"
            "Echo     : $($ecJar.Name) (v$ecVer)"
            "  SHA-256: $ecHash"
            ""
            "Installation:"
            "1. Back up your existing Whiteout-*.jar and Echo-*.jar."
            "2. Copy the JAR files from mods/ into your Minecraft 1.21.1 Fabric mods folder."
            "3. No personal saves, credentials, or world editors are included in this bundle."
        ) -join "`r`n"
        Set-Content -Path (Join-Path $bundleRoot "README.txt") -Value $readme -Encoding UTF8

        $zipPath = "$bundleRoot.zip"
        if (Test-Path $zipPath) { Remove-Item $zipPath -Force }
        Compress-Archive -Path (Join-Path $bundleRoot "*") -DestinationPath $zipPath -CompressionLevel Optimal
        $zipHash = (Get-FileHash $zipPath -Algorithm SHA256).Hash
        Write-Host "Tester bundle created: $zipPath"
        Write-Host "Bundle SHA-256       : $zipHash"
    }

    Write-Host "`n=== Release Complete ===" -ForegroundColor Green
} finally {
    Pop-Location
}
