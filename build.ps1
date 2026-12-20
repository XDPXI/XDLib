# Configuration
$version = "7.0.0-SNAPSHOT" # MUST BE SAME VERSION FROM GRADLE PROPERTIES
$mods = @(
    "fabric-1.19.2",
    "fabric-1.19.4",
    "fabric-1.20.1",
    "fabric-1.20.4",
    "fabric-1.20.6",
    "fabric-1.21.1",
    "fabric-1.21.4",
    "fabric-1.21.8",
    "fabric-1.21.10",
    "fabric-1.21.11",
    "fabric-26.1",
    "fabric-26.2",
    "fabric-26.3",
    "fabric-26.4",
    "neoforge-1.20.4",
    "neoforge-1.20.6",
    "neoforge-1.21.1",
    "neoforge-1.21.4",
    "neoforge-1.21.8",
    "neoforge-1.21.10",
    "neoforge-1.21.11",
    "neoforge-26.1",
    "neoforge-26.2",
    "neoforge-26.3",
    "neoforge-26.4",
    "forge-1.7.10",
    "forge-1.12.2",
    "forge-1.16.5",
    "forge-1.19.2",
    "forge-1.19.4",
    "forge-1.20.1",
    "bukkit",
    "bungeecord",
    "velocity",
    "common"
)

$rootDir = Get-Location
$buildDir = Join-Path $rootDir "build"
$tmpRoot = Join-Path $buildDir "tmp"
$finalLibs = Join-Path $buildDir "libs"
$commonJar = Join-Path $rootDir "common/build/libs/common-$version.jar"

Add-Type -AssemblyName System.IO.Compression.FileSystem

# Gradle Build
./gradlew clean build

# Forge 1.16.5 has its own Gradle 7 build, because ForgeGradle 5 does not run on Gradle 9.
# It needs a JDK 17 or older to run Gradle. Set JAVA17_HOME to choose one.
$forge116 = Join-Path $rootDir "forge/1.16.5"
$java17 = $env:JAVA17_HOME
if (-not $java17)
{
    # CI runners (Linux/macOS) set JAVA_HOME_17_X64; Windows uses the folder search below.
    $java17 = $env:JAVA_HOME_17_X64
    if (-not $java17 -and $env:USERPROFILE)
    {
        $jdkRoots = @("C:\Program Files\Eclipse Adoptium", "C:\Program Files\Java", "$env:USERPROFILE\.jdks") |
                Where-Object { Test-Path -LiteralPath $_ -PathType Container }
        if ($jdkRoots)
        {
            $java17 = Get-ChildItem -LiteralPath $jdkRoots -ErrorAction SilentlyContinue |
                    Where-Object { $_.PSIsContainer -and $_.Name -match '^(jdk-?17|temurin-17|openjdk-17)' } |
                    Select-Object -First 1 -ExpandProperty FullName
        }
    }
}
if ($java17)
{
    $previousJavaHome = $env:JAVA_HOME
    $env:JAVA_HOME = $java17
    Push-Location $forge116
    try
    {
        & ./gradlew clean build
    }
    finally
    {
        Pop-Location
        $env:JAVA_HOME = $previousJavaHome
    }
}
else
{
    Write-Warning "JDK 17 not found. Skipping forge-1.16.5. Set JAVA17_HOME to build it."
}

# Prepare directories
New-Item -ItemType Directory -Force -Path $tmpRoot, $finalLibs | Out-Null

Get-ChildItem $finalLibs -Recurse -Force -ErrorAction SilentlyContinue |
        Remove-Item -Recurse -Force

# Process mods
foreach ($mod in $mods)
{
    $modPath = $mod -replace '^(fabric|neoforge|forge)-', '$1/'
    $modLibDir = Join-Path $rootDir "$modPath/build/libs"
    $modTmpDir = Join-Path $tmpRoot $mod
    $jarName = "$mod-$version.jar"
    $modJar = Join-Path $modLibDir $jarName

    if (Test-Path $modTmpDir)
    {
        Remove-Item $modTmpDir -Recurse -Force
    }
    New-Item -ItemType Directory -Path $modTmpDir | Out-Null

    if (-not (Test-Path $modJar))
    {
        continue
    }

    [System.IO.Compression.ZipFile]::ExtractToDirectory($modJar, $modTmpDir)

    # Merge common, plus the loader common (fabric/common or neoforge/common) for fabric and neoforge mods
    $commonJars = @($commonJar)
    if ($mod -match '^(fabric|neoforge)-')
    {
        $loader = $Matches[1]
        $commonJars += Join-Path $rootDir "$loader/common/build/libs/$loader-common-$version.jar"
    }

    foreach ($jarToMerge in $commonJars)
    {
        if (-not (Test-Path $jarToMerge))
        {
            Write-Warning "Common jar not found: $jarToMerge"
            continue
        }

        $commonTmp = Join-Path $tmpRoot "common_$mod"

        if (Test-Path $commonTmp)
        {
            Remove-Item $commonTmp -Recurse -Force
        }
        New-Item -ItemType Directory -Path $commonTmp | Out-Null

        [System.IO.Compression.ZipFile]::ExtractToDirectory($jarToMerge, $commonTmp)

        Get-ChildItem $commonTmp -Recurse | ForEach-Object {
            $relative = $_.FullName.Substring($commonTmp.Length + 1)
            $dest = Join-Path $modTmpDir $relative

            if (-not (Test-Path $dest))
            {
                if ($_.PSIsContainer)
                {
                    New-Item -ItemType Directory -Path $dest | Out-Null
                }
                else
                {
                    Copy-Item $_.FullName $dest
                }
            }
        }

        Remove-Item $commonTmp -Recurse -Force
    }

    $manifest = Join-Path $modTmpDir "META-INF/MANIFEST.MF"
    if (-not (Test-Path $manifest))
    {
        New-Item -ItemType Directory -Force -Path (Split-Path $manifest) | Out-Null
        Set-Content $manifest "Manifest-Version: 1.0`r`n"
    }

    $tempJar = Join-Path $tmpRoot "$mod-$version.jar"
    $finalJar = Join-Path $finalLibs "xdlib-$mod-$version.jar"

    if (Test-Path $tempJar)
    {
        Remove-Item $tempJar -Force
    }

    Push-Location $modTmpDir
    & jar cf "$tempJar" -C "$modTmpDir" .
    Pop-Location

    Move-Item $tempJar $finalJar -Force
}
