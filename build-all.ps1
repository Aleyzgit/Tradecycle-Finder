$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$outputDirectory = Join-Path $projectRoot 'dist'
$modVersion = (Select-String -Path (Join-Path $projectRoot 'gradle.properties') -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value
New-Item -ItemType Directory -Force $outputDirectory | Out-Null

$targets = @(
    @{ Minecraft = '1.21';    Api = '0.102.0+1.21';    Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.1';  Api = '0.116.15+1.21.1'; Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.2';  Api = '0.106.1+1.21.2';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.3';  Api = '0.114.1+1.21.3';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.4';  Api = '0.119.4+1.21.4';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.5';  Api = '0.128.2+1.21.5';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.6';  Api = '0.128.2+1.21.6';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.7';  Api = '0.129.0+1.21.7';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.8';  Api = '0.136.1+1.21.8';  Line = 'mc1_21_legacy' },
    @{ Minecraft = '1.21.9';  Api = '0.134.1+1.21.9';  Line = 'mc1_21_9' },
    @{ Minecraft = '1.21.10'; Api = '0.138.4+1.21.10'; Line = 'mc1_21_9' },
    @{ Minecraft = '1.21.11'; Api = '0.141.6+1.21.11'; Line = 'mc1_21_11' }
)

foreach ($target in $targets) {
    Write-Host "Building Minecraft $($target.Minecraft)..."
    $gradleArguments = @(
        "-Ptarget_minecraft=$($target.Minecraft)",
        "-Ptarget_fabric_api=$($target.Api)",
        "-Pcompatibility_line=$($target.Line)",
        "-Pminecraft_constraint=~$($target.Minecraft)",
        'clean',
        'build'
    )

    & (Join-Path $projectRoot 'gradlew.bat') @gradleArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Build failed for Minecraft $($target.Minecraft)"
    }

    $jarName = "tradecycle-finder-$modVersion-mc$($target.Minecraft).jar"
    Copy-Item (Join-Path $projectRoot "build\libs\$jarName") (Join-Path $outputDirectory $jarName) -Force
}

$targets26 = @(
    @{
        Minecraft = '26.1'
        Api = '0.145.1+26.1'
        Line = 'mc26_1'
        Constraint = '>=26.1 <26.2'
        Output = "tradecycle-finder-$modVersion-mc26.1.x.jar"
    },
    @{
        Minecraft = '26.2'
        Api = '0.157.0+26.2'
        Line = 'mc26_2'
        Constraint = '~26.2'
        Output = "tradecycle-finder-$modVersion-mc26.2.jar"
    },
    @{
        Minecraft = '26.3'
        Api = '0.166.2+26.3'
        Line = 'mc26_2'
        Constraint = '~26.3'
        Output = "tradecycle-finder-$modVersion-mc26.3.jar"
    },
    @{
        Minecraft = '26.4'
        Api = '0.169.3+26.4'
        Line = 'mc26_4'
        Constraint = '~26.4'
        Output = "tradecycle-finder-$modVersion-mc26.4.jar"
    }
)

foreach ($target in $targets26) {
    Write-Host "Building Minecraft $($target.Minecraft)..."
    $gradleArguments = @(
        '-p', (Join-Path $projectRoot 'mc26'),
        "-Ptarget_minecraft=$($target.Minecraft)",
        "-Ptarget_fabric_api=$($target.Api)",
        "-Pcompatibility_line=$($target.Line)",
        "-Pminecraft_constraint=$($target.Constraint)",
        'clean',
        'build'
    )

    & (Join-Path $projectRoot 'gradlew.bat') @gradleArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Build failed for Minecraft $($target.Minecraft)"
    }

    $builtJar = Join-Path $projectRoot "mc26\build\libs\tradecycle-finder-$modVersion-mc$($target.Minecraft).jar"
    Copy-Item $builtJar (Join-Path $outputDirectory $target.Output) -Force
}

$bundle = Join-Path $outputDirectory "tradecycle-finder-$modVersion-all-client-versions.zip"
Get-ChildItem -LiteralPath $outputDirectory -Filter "tradecycle-finder-$modVersion-mc*.jar" |
        Compress-Archive -DestinationPath $bundle -Force

Write-Host "All client builds completed: $outputDirectory"

