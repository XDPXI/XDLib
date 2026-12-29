# Configuration
$version = "7.0.0-SNAPSHOT"
$group = "dev.xdpxi"
$mavenRepoUrl = "https://maven.xdpxi.net/releases"
$modrinthProjectId = "yDe2kPBC"
$modrinthApiUrl = "https://api.modrinth.com/v2"
$curseforgeProjectId = "1893302"
$curseforgeProjectSlug = "xdlib"
$curseforgeApiUrl = "https://minecraft.curseforge.com/api"
$buildLibsDir = Join-Path (Get-Location) "build/libs"

# Publishing flags
$publishToMaven = $true
$publishToModrinth = $true
$publishToCurseforge = $true

# Credentials (use environment variables for security)
$mavenUsername = $env:MAVEN_USERNAME
$mavenPassword = $env:MAVEN_PASSWORD
$modrinthToken = $env:MODRINTH_TOKEN
$curseforgeToken = $env:CURSEFORGE_TOKEN

if (-not $mavenUsername -or -not $mavenPassword)
{
    Write-Error "MAVEN_USERNAME and MAVEN_PASSWORD environment variables must be set"
    exit 1
}

# Game versions for bungeecord and bukkit
$bGameVersions = @(
    "1.8", "1.8.1", "1.8.2", "1.8.3", "1.8.4", "1.8.5", "1.8.6", "1.8.7", "1.8.8", "1.8.9",
    "1.9", "1.9.1", "1.9.2", "1.9.3", "1.9.4",
    "1.10", "1.10.1", "1.10.2",
    "1.11", "1.11.1", "1.11.2",
    "1.12", "1.12.1", "1.12.2",
    "1.13", "1.13.1", "1.13.2",
    "1.14", "1.14.1", "1.14.2", "1.14.3", "1.14.4",
    "1.15", "1.15.1", "1.15.2",
    "1.16", "1.16.1", "1.16.2", "1.16.3", "1.16.4", "1.16.5",
    "1.17", "1.17.1",
    "1.18", "1.18.1", "1.18.2",
    "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4",
    "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6",
    "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11",
    "26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"
)
# Velocity also supports 1.7
$velocityGameVersions = @("1.7.2", "1.7.4", "1.7.5", "1.7.6", "1.7.7", "1.7.8", "1.7.9", "1.7.10") + $bGameVersions

# Maps loader type to its loaders and game versions
function Get-VersionMapping
{
    param([System.IO.FileInfo[]]$jars)

    $mapping = @{ }
    $order = @()

    foreach ($jar in $jars)
    {
        $name = $jar.Name

        # Skip common JAR
        if ($name -match "xdlib-common-")
        {
            continue
        }

        # Parse JAR name: xdlib-<loader>[-<mcversion>]-<version>.jar
        if ($name -match "xdlib-bungeecord-$version\.jar")
        {
            $displayName = "$version-bungee"
            $order += $displayName
            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("bungeecord", "waterfall")
                gameVersions = $bGameVersions
                dependencies = @()
            }
        }
        elseif ($name -match "xdlib-velocity-$version\.jar")
        {
            $displayName = "$version-velo"
            $order += $displayName
            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("velocity")
                gameVersions = $velocityGameVersions
                dependencies = @()
            }
        }
        elseif ($name -match "xdlib-bukkit-$version\.jar")
        {
            $displayName = "$version-bukkit"
            $order += $displayName
            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("paper", "folia", "spigot", "purpur", "bukkit")
                gameVersions = $bGameVersions
                dependencies = @()
            }
        }
        elseif ($name -match "xdlib-neoforge-(\d+\.\d+(?:\.\d+)?)-$version\.jar")
        {
            $mcVersion = $matches[1]
            $displayName = "$version-neo-$mcVersion"
            $order += $displayName

            # Map neoforge versions to supported game versions
            $gameVersions = @()
            if ($mcVersion -eq "1.20.4")
            {
                $gameVersions = @("1.20.4")
            }
            elseif ($mcVersion -eq "1.20.6")
            {
                $gameVersions = @("1.20.5", "1.20.6")
            }
            elseif ($mcVersion -eq "1.21.1")
            {
                $gameVersions = @("1.21", "1.21.1")
            }
            elseif ($mcVersion -eq "1.21.4")
            {
                $gameVersions = @("1.21.4")
            }
            elseif ($mcVersion -eq "1.21.8")
            {
                $gameVersions = @("1.21.6", "1.21.7", "1.21.8")
            }
            elseif ($mcVersion -eq "1.21.10")
            {
                $gameVersions = @("1.21.9", "1.21.10")
            }
            elseif ($mcVersion -eq "1.21.11")
            {
                $gameVersions = @("1.21.11")
            }
            elseif ($mcVersion -eq "26.1")
            {
                $gameVersions = @("26.1", "26.1.1", "26.1.2")
            }
            elseif ($mcVersion -eq "26.2")
            {
                $gameVersions = @("26.2")
            }
            elseif ($mcVersion -eq "26.3")
            {
                $gameVersions = @("26.3")
            }
            elseif ($mcVersion -eq "26.4")
            {
                $gameVersions = @("26.4", "26.4.1")
            }

            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("neoforge")
                gameVersions = $gameVersions
                dependencies = @()
            }
        }
        elseif ($name -match "xdlib-forge-(\d+\.\d+(?:\.\d+)?)-$version\.jar")
        {
            $mcVersion = $matches[1]
            $displayName = "$version-forge-$mcVersion"
            $order += $displayName

            # Map forge versions to supported game versions
            $gameVersions = @()
            if ($mcVersion -eq "1.7.10")
            {
                $gameVersions = @("1.7.10")
            }
            elseif ($mcVersion -eq "1.12.2")
            {
                $gameVersions = @("1.12.2")
            }
            elseif ($mcVersion -eq "1.16.5")
            {
                $gameVersions = @("1.16.5")
            }
            elseif ($mcVersion -eq "1.19.2")
            {
                $gameVersions = @("1.19.1", "1.19.2")
            }
            elseif ($mcVersion -eq "1.19.4")
            {
                $gameVersions = @("1.19.4")
            }
            elseif ($mcVersion -eq "1.20.1")
            {
                $gameVersions = @("1.20", "1.20.1")
            }

            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("forge")
                gameVersions = $gameVersions
                dependencies = @()
            }
        }
        elseif ($name -match "xdlib-fabric-(\d+\.\d+(?:\.\d+)?)-$version\.jar")
        {
            $mcVersion = $matches[1]
            $displayName = "$version-fabric-$mcVersion"
            $order += $displayName

            # Map fabric versions to supported game versions
            $gameVersions = @()
            if ($mcVersion -eq "1.19.2")
            {
                $gameVersions = @("1.19.1", "1.19.2")
            }
            elseif ($mcVersion -eq "1.19.4")
            {
                $gameVersions = @("1.19.4")
            }
            elseif ($mcVersion -eq "1.20.1")
            {
                $gameVersions = @("1.20", "1.20.1")
            }
            elseif ($mcVersion -eq "1.20.4")
            {
                $gameVersions = @("1.20.4")
            }
            elseif ($mcVersion -eq "1.20.6")
            {
                $gameVersions = @("1.20.5", "1.20.6")
            }
            elseif ($mcVersion -eq "1.21.1")
            {
                $gameVersions = @("1.21", "1.21.1")
            }
            elseif ($mcVersion -eq "1.21.4")
            {
                $gameVersions = @("1.21.4")
            }
            elseif ($mcVersion -eq "1.21.8")
            {
                $gameVersions = @("1.21.6", "1.21.7", "1.21.8")
            }
            elseif ($mcVersion -eq "1.21.10")
            {
                $gameVersions = @("1.21.9", "1.21.10")
            }
            elseif ($mcVersion -eq "1.21.11")
            {
                $gameVersions = @("1.21.11")
            }
            elseif ($mcVersion -eq "26.1")
            {
                $gameVersions = @("26.1", "26.1.1", "26.1.2")
            }
            elseif ($mcVersion -eq "26.2")
            {
                $gameVersions = @("26.2")
            }
            elseif ($mcVersion -eq "26.3")
            {
                $gameVersions = @("26.3")
            }
            elseif ($mcVersion -eq "26.4")
            {
                $gameVersions = @("26.4", "26.4.1")
            }

            $fabricApiDep = @{
                version_id = $null
                project_id = "P7dR8mSH"
                file_name = $null
                dependency_type = "embedded"
                slug = "fabric-api"
            }

            $mapping[$displayName] = @{
                jar = $jar
                loaders = @("fabric", "quilt")
                gameVersions = $gameVersions
                dependencies = @($fabricApiDep)
            }
        }
    }

    # Sort by desired order: bukkit, forge versions, neo versions, fabric versions
    $sortedMapping = [ordered]@{ }
    $forgeVersions = @("1.7.10", "1.12.2", "1.16.5", "1.19.2", "1.19.4", "1.20.1")
    $neoVersions = @("1.20.4", "1.20.6", "1.21.1", "1.21.4", "1.21.8", "1.21.10", "1.21.11", "26.1", "26.2", "26.3", "26.4")
    $fabricVersions = @("1.19.2", "1.19.4", "1.20.1", "1.20.4", "1.20.6", "1.21.1", "1.21.4", "1.21.8", "1.21.10", "1.21.11", "26.1", "26.2", "26.3", "26.4")

    # BungeeCord first
    if ( $mapping.Contains("$version-bungee"))
    {
        $sortedMapping["$version-bungee"] = $mapping["$version-bungee"]
    }

    # Velocity
    if ( $mapping.Contains("$version-velo"))
    {
        $sortedMapping["$version-velo"] = $mapping["$version-velo"]
    }

    # Bukkit
    if ( $mapping.Contains("$version-bukkit"))
    {
        $sortedMapping["$version-bukkit"] = $mapping["$version-bukkit"]
    }

    # Forge versions in order
    foreach ($mcVer in $forgeVersions)
    {
        $key = "$version-forge-$mcVer"
        if ( $mapping.Contains($key))
        {
            $sortedMapping[$key] = $mapping[$key]
        }
    }

    # NeoForge versions in order
    foreach ($mcVer in $neoVersions)
    {
        $key = "$version-neo-$mcVer"
        if ( $mapping.Contains($key))
        {
            $sortedMapping[$key] = $mapping[$key]
        }
    }

    # Fabric versions in order
    foreach ($mcVer in $fabricVersions)
    {
        $key = "$version-fabric-$mcVer"
        if ( $mapping.Contains($key))
        {
            $sortedMapping[$key] = $mapping[$key]
        }
    }

    return $sortedMapping
}

# CurseForge uses different loader names than Modrinth
$curseforgeLoaderNames = @{
    "bungeecord" = "BungeeCord"
    "waterfall"  = "Waterfall"
    "velocity"   = "Velocity"
    "bukkit"     = "Bukkit"
    "spigot"     = "Spigot"
    "paper"      = "Paper"
    "purpur"     = "Purpur"
    "folia"      = "Folia"
    "forge"      = "Forge"
    "neoforge"   = "NeoForge"
    "fabric"     = "Fabric"
    "quilt"      = "Quilt"
}

# These loaders run on a server only, so CurseForge must not list them as client files
$curseforgeServerOnlyLoaders = @(
    "bungeecord", "waterfall", "velocity", "bukkit", "spigot", "paper", "purpur", "folia"
)

# Modrinth dependency types mapped to CurseForge relation types
$curseforgeRelationTypes = @{
    "embedded"     = "embeddedLibrary"
    "required"     = "requiredDependency"
    "optional"     = "optionalDependency"
    "incompatible" = "incompatible"
    "tool"         = "tool"
}

# Convert the Modrinth loader list to the CurseForge loader names
function Get-CurseforgeLoaderNames
{
    param([string[]]$loaders)

    $names = @()
    foreach ($loader in $loaders)
    {
        if ($curseforgeLoaderNames.ContainsKey($loader))
        {
            $names += $curseforgeLoaderNames[$loader]
        }
    }
    return $names
}

# Convert the Modrinth dependency list to CurseForge project relations
function Get-CurseforgeRelations
{
    param([object[]]$dependencies)

    $relations = @()
    foreach ($dep in $dependencies)
    {
        if (-not $dep.slug)
        {
            continue
        }

        $relationType = $curseforgeRelationTypes[$dep.dependency_type]
        if (-not $relationType)
        {
            $relationType = "embeddedLibrary"
        }

        $relations += @{
            slug = $dep.slug
            type = $relationType
        }
    }
    return $relations
}

# Read the CurseForge game version list and map each version name to its id
function Get-CurseforgeGameVersionMap
{
    try
    {
        $headers = @{ "X-Api-Token" = $curseforgeToken }
        # Assign before use. Invoke-RestMethod returns a JSON array as one object, so @(...) does not unroll it
        $types = Invoke-RestMethod -Uri "$curseforgeApiUrl/game/version-types" -Headers $headers -ErrorAction Stop
        $versions = Invoke-RestMethod -Uri "$curseforgeApiUrl/game/versions" -Headers $headers -ErrorAction Stop

        # One name can exist in many version types (for example Bukkit). A mod project accepts only these types
        $typeIds = @($types | Where-Object { $_.slug -match "^(minecraft-|modloader$|environment$)" } | ForEach-Object { $_.id })

        $map = @{ }
        foreach ($v in $versions)
        {
            if ($v.name -and $typeIds -contains $v.gameVersionTypeID -and -not $map.ContainsKey($v.name))
            {
                $map[$v.name] = $v.id
            }
        }
        return $map
    }
    catch
    {
        Write-Warning "Could not read the CurseForge game version list: $( $_.Exception.Message ). Sending game version names instead of ids."
        return $null
    }
}

function Write-CurseforgeText
{
    param([System.IO.MemoryStream]$stream, [string]$text)

    $bytes = [System.Text.Encoding]::UTF8.GetBytes($text)
    $stream.Write($bytes, 0, $bytes.Length)
}

# POST one JAR to the CurseForge upload endpoint as a multipart form
function Send-CurseforgeFile
{
    param([string]$projectId, [string]$filePath, [hashtable]$metadata)

    $jarName = Split-Path $filePath -Leaf
    $boundary = [guid]::NewGuid().ToString()
    $memoryStream = [System.IO.MemoryStream]::new()
    $metadataJson = $metadata | ConvertTo-Json -Depth 8 -Compress

    Write-CurseforgeText $memoryStream "--$boundary`r`n"
    Write-CurseforgeText $memoryStream "Content-Disposition: form-data; name=`"metadata`"`r`n`r`n"
    Write-CurseforgeText $memoryStream $metadataJson
    Write-CurseforgeText $memoryStream "`r`n"

    Write-CurseforgeText $memoryStream "--$boundary`r`n"
    Write-CurseforgeText $memoryStream "Content-Disposition: form-data; name=`"file`"; filename=`"$jarName`"`r`n"
    Write-CurseforgeText $memoryStream "Content-Type: application/java-archive`r`n`r`n"

    $fileBytes = [System.IO.File]::ReadAllBytes($filePath)
    $memoryStream.Write($fileBytes, 0, $fileBytes.Length)

    Write-CurseforgeText $memoryStream "`r`n--$boundary--`r`n"

    $bodyBytes = $memoryStream.ToArray()
    $memoryStream.Close()

    $uploadUrl = "$curseforgeApiUrl/projects/$projectId/upload-file"

    return Invoke-WebRequest -Uri $uploadUrl `
        -Method Post `
        -Headers @{ "X-Api-Token" = $curseforgeToken } `
        -ContentType "multipart/form-data; boundary=$boundary" `
        -Body $bodyBytes `
        -ErrorAction Stop
}

# Run build
Write-Host "Running build..."
./build.ps1
if ($LASTEXITCODE -ne 0)
{
    Write-Error "Build failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}

Write-Host "Build completed successfully. Publishing JARs..."

# Verify build/libs exists
if (-not (Test-Path $buildLibsDir))
{
    Write-Error "Build libs directory not found: $buildLibsDir"
    exit 1
}

# Get all JARs from build/libs
$jars = Get-ChildItem $buildLibsDir -Filter "*.jar"
if ($jars.Count -eq 0)
{
    Write-Error "No JARs found in $buildLibsDir"
    exit 1
}

# Create Maven credentials
$mavenAuthHeader = "Basic " + [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes("${mavenUsername}:${mavenPassword}"))

# PUT a file to Maven. Reads the file into memory so the body is sent in one piece.
function Send-MavenFile
{
    param([string]$url, [string]$filePath)

    $bytes = [System.IO.File]::ReadAllBytes($filePath)
    Invoke-WebRequest -Uri $url -Method Put -Body $bytes -Headers @{ Authorization = $mavenAuthHeader } -ContentType "application/octet-stream" -ErrorAction Stop | Out-Null
}

# Generate POM file content
function Generate-PomContent
{
    param([string]$groupId, [string]$artifactId, [string]$versionStr)

    $pomContent = @"
<?xml version="1.0" encoding="UTF-8"?>
<project xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd" xmlns="http://maven.apache.org/POM/4.0.0"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <modelVersion>4.0.0</modelVersion>
  <groupId>$groupId</groupId>
  <artifactId>$artifactId</artifactId>
  <version>$versionStr</version>
</project>
"@
    return $pomContent
}

# Fetch existing maven-metadata.xml from repository
function Get-ExistingMetadata
{
    param([string]$metadataUrl)

    try
    {
        $response = Invoke-WebRequest -Uri $metadataUrl -Method Get -Headers @{ Authorization = $mavenAuthHeader } -ErrorAction Stop
        return [xml]$response.Content
    }
    catch
    {
        return $null
    }
}

# Generate maven-metadata.xml content with version history
function Generate-MetadataContent
{
    param([string]$groupId, [string]$artifactId, [string]$versionStr, [string]$timestamp, [xml]$existingMetadata)

    $versions = @()

    # If we have existing metadata, preserve existing versions
    if ($existingMetadata -and $existingMetadata.metadata.versioning.versions)
    {
        $versionList = @($existingMetadata.metadata.versioning.versions.version)
        foreach ($v in $versionList)
        {
            if ($v -and $versions -notcontains $v)
            {
                $versions += $v
            }
        }
    }

    # Add new version if not already present
    if ($versions -notcontains $versionStr)
    {
        $versions += $versionStr
    }

    # Sort versions (simple string sort, should work for semantic versioning)
    $versions = $versions | Sort-Object

    # Build version entries
    $versionEntries = ""
    foreach ($v in $versions)
    {
        $versionEntries += "        <version>$v</version>`n"
    }

    # Latest and release are the current version
    $metadataContent = @"
<?xml version="1.0" encoding="UTF-8"?>
<metadata>
    <groupId>$groupId</groupId>
    <artifactId>$artifactId</artifactId>
    <versioning>
        <latest>$versionStr</latest>
        <release>$versionStr</release>
        <versions>
$versionEntries    </versions>
        <lastUpdated>$timestamp</lastUpdated>
    </versioning>
</metadata>
"@
    return $metadataContent
}

# Publish to Maven
if ($publishToMaven)
{
    Write-Host "`nPublishing to Maven" -ForegroundColor Cyan
    $mavenSuccessCount = 0
    $mavenFailCount = 0
    $timestamp = Get-Date -Format "yyyyMMddHHmmss"

    foreach ($jar in $jars)
    {
        $jarName = $jar.Name
        $jarPath = $jar.FullName

        # Extract artifact name from jar name
        # xdlib-fabric-1.21.1-7.0.0-SNAPSHOT.jar -> fabric-1.21.1
        $artifact = $jarName -replace "xdlib-", "" -replace "-$version.jar", ""
        $artifactId = "xdlib-$artifact"

        # Convert group to path (dev.xdpxi -> dev/xdpxi)
        $groupPath = $group -replace "\.", "/"

        # Base URL for this artifact version
        $baseUrl = "$mavenRepoUrl/$groupPath/$artifactId/$version"

        Write-Host "Publishing $jarName to Maven..."

        # Upload JAR file
        try
        {
            $jarUrl = "$baseUrl/$jarName"
            Send-MavenFile -url $jarUrl -filePath $jarPath
            Write-Host "  Uploaded JAR successfully" -ForegroundColor Green
            $mavenSuccessCount++
        }
        catch
        {
            Write-Host "  Failed to upload JAR: $( $_.Exception.Message )" -ForegroundColor Red
            $mavenFailCount++
            continue
        }

        # Generate and upload POM file
        try
        {
            $pomContent = Generate-PomContent -groupId $group -artifactId $artifactId -versionStr $version
            $pomFileName = "$artifactId-$version.pom"
            $pomPath = Join-Path $env:TEMP $pomFileName

            Set-Content -Path $pomPath -Value $pomContent -Encoding UTF8

            $pomUrl = "$baseUrl/$pomFileName"
            Send-MavenFile -url $pomUrl -filePath $pomPath
            Write-Host "  Uploaded POM successfully" -ForegroundColor Green

            Remove-Item $pomPath -Force
            Start-Sleep -Milliseconds 100
        }
        catch
        {
            Write-Host "  Failed to upload POM: $( $_.Exception.Message )" -ForegroundColor Red
        }

        # Generate and upload maven-metadata.xml
        try
        {
            $metadataUrl = "$mavenRepoUrl/$groupPath/$artifactId/maven-metadata.xml"
            $existingMetadata = Get-ExistingMetadata -metadataUrl $metadataUrl

            $metadataContent = Generate-MetadataContent -groupId $group -artifactId $artifactId -versionStr $version -timestamp $timestamp -existingMetadata $existingMetadata
            $metadataFileName = "maven-metadata.xml"
            $metadataPath = Join-Path $env:TEMP $metadataFileName

            Set-Content -Path $metadataPath -Value $metadataContent -Encoding UTF8

            Send-MavenFile -url $metadataUrl -filePath $metadataPath
            Write-Host "  Uploaded maven-metadata.xml successfully" -ForegroundColor Green

            Remove-Item $metadataPath -Force
            Start-Sleep -Milliseconds 100
        }
        catch
        {
            Write-Host "  Failed to upload maven-metadata.xml: $( $_.Exception.Message )" -ForegroundColor Red
        }

        Start-Sleep -Milliseconds 500
    }
}
else
{
    $mavenSuccessCount = 0
    $mavenFailCount = 0
    Write-Host "`nSkipping Maven publishing" -ForegroundColor Yellow
}

# Publish the Gradle plugin with the same version as the library
if ($publishToMaven)
{
    Write-Host "`nPublishing the Gradle plugin to Maven" -ForegroundColor Cyan
    ./gradlew -p gradle-plugin publish "-PpluginVersion=$version"
    if ($LASTEXITCODE -ne 0)
    {
        Write-Host "  Failed to publish the Gradle plugin" -ForegroundColor Red
        $mavenFailCount++
    }
    else
    {
        $mavenSuccessCount++
    }
}

# Release notes shared by Modrinth and CurseForge
$changelog = @(
    "Automated release"
) -join "`n"

# One mapping drives both mod sites, so both publish in the same order
$versionMapping = Get-VersionMapping -jars $jars

# Publish to Modrinth
if ($publishToModrinth)
{
    Write-Host "`nPublishing to Modrinth" -ForegroundColor Cyan

    if (-not $modrinthToken)
    {
        Write-Warning "MODRINTH_TOKEN environment variable not set. Skipping Modrinth publishing."
        $modrinthSuccessCount = 0
        $modrinthFailCount = 0
    }
    else
    {
        $modrinthSuccessCount = 0
        $modrinthFailCount = 0

        foreach ($displayName in $versionMapping.Keys)
        {
            $mapping = $versionMapping[$displayName]
            $jar = $mapping.jar
            $loaders = $mapping.loaders
            $gameVersions = $mapping.gameVersions
            $dependencies = $mapping.dependencies

            $jarPath = $jar.FullName
            $jarName = $jar.Name

            Write-Host "Publishing $jarName to Modrinth..."

            try
            {
                # Prepare multipart form data for Modrinth API
                $boundary = [guid]::NewGuid().ToString()
                $encoding = [System.Text.Encoding]::UTF8
                $memoryStream = [System.IO.MemoryStream]::new()

                # Build JSON data object
                $versionData = @{
                    project_id = $modrinthProjectId
                    name = $displayName
                    version_number = $displayName
                    changelog = $changelog
                    loaders = $loaders
                    game_versions = $gameVersions
                    dependencies = $dependencies
                    version_type = "release"
                    featured = $false
                    file_parts = @("file")
                } | ConvertTo-Json -Compress

                # Helper function to write string to stream
                function Write-ToStream
                {
                    param([System.IO.MemoryStream]$stream, [string]$text)
                    $bytes = $encoding.GetBytes($text)
                    $stream.Write($bytes, 0, $bytes.Length)
                }

                # Add data field
                Write-ToStream $memoryStream "--$boundary`r`n"
                Write-ToStream $memoryStream "Content-Disposition: form-data; name=`"data`"`r`n`r`n"
                Write-ToStream $memoryStream $versionData
                Write-ToStream $memoryStream "`r`n"

                # Add file field
                Write-ToStream $memoryStream "--$boundary`r`n"
                Write-ToStream $memoryStream "Content-Disposition: form-data; name=`"file`"; filename=`"$jarName`"`r`n"
                Write-ToStream $memoryStream "Content-Type: application/java-archive`r`n`r`n"

                # Append binary file content
                $fileBytes = [System.IO.File]::ReadAllBytes($jarPath)
                $memoryStream.Write($fileBytes, 0, $fileBytes.Length)

                # Add closing boundary
                Write-ToStream $memoryStream "`r`n--$boundary--`r`n"

                $bodyBytes = $memoryStream.ToArray()
                $memoryStream.Close()

                # Upload to Modrinth
                $uploadUrl = "$modrinthApiUrl/version"

                $headers = @{
                    "Authorization" = $modrinthToken
                }

                $response = Invoke-WebRequest -Uri $uploadUrl `
                    -Method Post `
                    -Headers $headers `
                    -ContentType "multipart/form-data; boundary=$boundary" `
                    -Body $bodyBytes `
                    -ErrorAction Stop

                Write-Host "  Published successfully" -ForegroundColor Green
                $modrinthSuccessCount++
            }
            catch
            {
                Write-Host "  Failed to publish: $( $_.Exception.Message )" -ForegroundColor Red
                try
                {
                    $errorResponse = $_.ErrorDetails.Message
                    if ($errorResponse)
                    {
                        Write-Host "    Error: $errorResponse" -ForegroundColor Gray
                    }
                }
                catch
                {
                }
                $modrinthFailCount++
            }
        }
    }
}
else
{
    $modrinthSuccessCount = 0
    $modrinthFailCount = 0
    Write-Host "`nSkipping Modrinth publishing" -ForegroundColor Yellow
}

# Publish to CurseForge
if ($publishToCurseforge)
{
    Write-Host "`nPublishing to CurseForge ($curseforgeProjectSlug)" -ForegroundColor Cyan

    if (-not $curseforgeToken)
    {
        Write-Warning "CURSEFORGE_TOKEN environment variable not set. Skipping CurseForge publishing."
        $curseforgeSuccessCount = 0
        $curseforgeFailCount = 0
    }
    else
    {
        $curseforgeSuccessCount = 0
        $curseforgeFailCount = 0

        # Read the version list once; CurseForge uploads need version ids
        $curseforgeGameVersionMap = Get-CurseforgeGameVersionMap

        foreach ($displayName in $versionMapping.Keys)
        {
            $mapping = $versionMapping[$displayName]
            $jar = $mapping.jar
            $loaders = $mapping.loaders
            $gameVersions = $mapping.gameVersions
            $dependencies = $mapping.dependencies

            $jarPath = $jar.FullName
            $jarName = $jar.Name

            Write-Host "Publishing $jarName to CurseForge..."

            try
            {
                $curseforgeLoaders = Get-CurseforgeLoaderNames -loaders $loaders
                $relations = Get-CurseforgeRelations -dependencies $dependencies

                # CurseForge needs the game versions, the loader names and the environment
                $versionNames = @($gameVersions) + @($curseforgeLoaders)
                $hasServerLoader = $false
                foreach ($loader in $loaders)
                {
                    if ($curseforgeServerOnlyLoaders -contains $loader)
                    {
                        $hasServerLoader = $true
                    }
                }

                if ($hasServerLoader)
                {
                    $versionNames += "Server"
                }
                else
                {
                    $versionNames += @("Client", "Server")
                }

                $metadata = @{
                    changelog = $changelog
                    changelogType = "markdown"
                    displayName = $displayName
                    releaseType = "release"
                    isMarkedForManualRelease = $false
                }

                if ($curseforgeGameVersionMap -and $curseforgeGameVersionMap.Count -gt 0)
                {
                    $versionIds = @()
                    $missingNames = @()
                    foreach ($name in $versionNames)
                    {
                        if ($curseforgeGameVersionMap.ContainsKey($name))
                        {
                            $versionIds += $curseforgeGameVersionMap[$name]
                        }
                        else
                        {
                            $missingNames += $name
                        }
                    }

                    if ($missingNames.Count -gt 0)
                    {
                        Write-Host "  CurseForge has no game version named: $( $missingNames -join ', ' )" -ForegroundColor Yellow
                    }

                    $metadata["gameVersions"] = $versionIds
                }
                else
                {
                    $metadata["gameVersionNames"] = $versionNames
                }

                if ($relations.Count -gt 0)
                {
                    $metadata["relations"] = @{ projects = @($relations) }
                }

                Send-CurseforgeFile -projectId $curseforgeProjectId -filePath $jarPath -metadata $metadata | Out-Null

                Write-Host "  Published successfully" -ForegroundColor Green
                $curseforgeSuccessCount++
            }
            catch
            {
                Write-Host "  Failed to publish: $( $_.Exception.Message )" -ForegroundColor Red
                try
                {
                    $errorResponse = $_.ErrorDetails.Message
                    if ($errorResponse)
                    {
                        Write-Host "    Error: $errorResponse" -ForegroundColor Gray
                    }
                }
                catch
                {
                }
                $curseforgeFailCount++
            }
        }
    }
}
else
{
    $curseforgeSuccessCount = 0
    $curseforgeFailCount = 0
    Write-Host "`nSkipping CurseForge publishing" -ForegroundColor Yellow
}

Write-Host "`nPublish Summary" -ForegroundColor Cyan
Write-Host "Maven:"
Write-Host "  Successful: $mavenSuccessCount"
Write-Host "  Failed: $mavenFailCount"
Write-Host "Modrinth:"
Write-Host "  Successful: $modrinthSuccessCount"
Write-Host "  Failed: $modrinthFailCount"
Write-Host "CurseForge:"
Write-Host "  Successful: $curseforgeSuccessCount"
Write-Host "  Failed: $curseforgeFailCount"
