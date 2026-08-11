param(
    [string]$Project = "tradecycle-finder",
    [string]$Release = "1.3.0",
    [switch]$WhatIf,
    [switch]$SkipProject,
    [switch]$SkipVersions
)

$ErrorActionPreference = "Stop"
$api = "https://api.modrinth.com/v2"
$token = $env:TRADECYCLE_MODRINTH_TOKEN

if ([string]::IsNullOrWhiteSpace($token)) {
    $secure = Read-Host "Modrinth personal access token" -AsSecureString
    $token = [System.Net.NetworkCredential]::new("", $secure).Password
}

$headers = @{
    Authorization = $token
    "User-Agent" = "tradecycle-finder-publisher/1.0 (Modrinth release automation)"
}

function Invoke-ModrinthJson {
    param(
        [Parameter(Mandatory)] [string]$Method,
        [Parameter(Mandatory)] [string]$Uri,
        [object]$Body
    )

    $arguments = @{
        Method = $Method
        Uri = $Uri
        Headers = $headers
        TimeoutSec = 30
    }
    if ($null -ne $Body) {
        $arguments.ContentType = "application/json"
        $arguments.Body = $Body | ConvertTo-Json -Depth 12 -Compress
    }
    Invoke-RestMethod @arguments
}

function Get-GameVersionsForArtifact {
    param([Parameter(Mandatory)] [string]$Minecraft)

    if ($Minecraft -eq "26.1.x") {
        return @("26.1", "26.1.1", "26.1.2")
    }

    return @($Minecraft)
}

function Send-ModrinthVersion {
    param(
        [Parameter(Mandatory)] [hashtable]$Data,
        [Parameter(Mandatory)] [System.IO.FileInfo]$File
    )

    Add-Type -AssemblyName System.Net.Http
    $client = [System.Net.Http.HttpClient]::new()
    $client.Timeout = [TimeSpan]::FromMinutes(2)
    $multipart = [System.Net.Http.MultipartFormDataContent]::new()
    $stream = $null
    $fileContent = $null
    try {
        $client.DefaultRequestHeaders.TryAddWithoutValidation("Authorization", $token) | Out-Null
        $client.DefaultRequestHeaders.TryAddWithoutValidation("User-Agent", $headers["User-Agent"]) | Out-Null

        $json = $Data | ConvertTo-Json -Depth 12 -Compress
        $dataContent = [System.Net.Http.StringContent]::new($json, [Text.Encoding]::UTF8, "application/json")
        $multipart.Add($dataContent, "data")

        $stream = [System.IO.File]::OpenRead($File.FullName)
        $fileContent = [System.Net.Http.StreamContent]::new($stream)
        $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::new("application/java-archive")
        $multipart.Add($fileContent, "file", $File.Name)

        $response = $client.PostAsync("$api/version", $multipart).GetAwaiter().GetResult()
        $responseText = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if (-not $response.IsSuccessStatusCode) {
            throw "Modrinth upload failed ($([int]$response.StatusCode)): $responseText"
        }
        if (-not [string]::IsNullOrWhiteSpace($responseText)) {
            return $responseText | ConvertFrom-Json
        }
    }
    finally {
        if ($null -ne $fileContent) { $fileContent.Dispose() }
        if ($null -ne $stream) { $stream.Dispose() }
        $multipart.Dispose()
        $client.Dispose()
    }
}

try {
    $root = Split-Path -Parent $PSScriptRoot
    $dist = Join-Path $root "dist"
    $descriptionPath = Join-Path $root "MODRINTH_DESCRIPTION.md"
    $changelogPath = Join-Path $root "CHANGELOG.md"

    if (-not (Test-Path -LiteralPath $descriptionPath)) { throw "Missing $descriptionPath" }
    if (-not (Test-Path -LiteralPath $changelogPath)) { throw "Missing $changelogPath" }

    $artifacts = @(Get-ChildItem -LiteralPath $dist -File | Where-Object {
        $_.Name -match ('^tradecycle-finder-' + [regex]::Escape($Release) + '-mc(.+)\.jar$')
    } | ForEach-Object {
        [pscustomobject]@{
            File = $_
            Minecraft = [regex]::Match($_.Name, '-mc(.+)\.jar$').Groups[1].Value
        }
    } | Sort-Object Minecraft)

    if ($artifacts.Count -eq 0) { throw "No release JARs found in $dist" }

    $projectData = Invoke-ModrinthJson -Method GET -Uri "$api/project/$Project"
    $existingVersions = @(Invoke-ModrinthJson -Method GET -Uri "$api/project/$($projectData.id)/version")
    $body = Get-Content -LiteralPath $descriptionPath -Raw
    $summary = "Automatically cycles TradeCycle librarian offers until the selected enchanted book, level, and optional emerald-price condition appears."
    $projectPatch = @{
        description = $summary
        body = $body
        client_side = "required"
        server_side = "unsupported"
    }

    if ($SkipProject) {
        Write-Host "Skipping project description update."
    } elseif ($WhatIf) {
        Write-Host "Would update Modrinth project $($projectData.slug) ($($projectData.id))."
    } else {
        Invoke-ModrinthJson -Method PATCH -Uri "$api/project/$($projectData.id)" -Body $projectPatch | Out-Null
        Write-Host "Updated project description."
    }

    if ($SkipVersions) {
        return
    }

    $fabricApi = Invoke-RestMethod -Uri "$api/project/fabric-api" -Headers @{ "User-Agent" = $headers["User-Agent"] }
    $tradeCycle = Invoke-RestMethod -Uri "$api/project/tradecycle" -Headers @{ "User-Agent" = $headers["User-Agent"] }
    $changelog = (Get-Content -LiteralPath $changelogPath -Raw) -replace '(?s)^# Changelog\s*', ''

    foreach ($artifact in $artifacts) {
        $minecraft = $artifact.Minecraft
        $versionNumber = "$Release+mc$minecraft"
        $alreadyUploaded = $existingVersions | Where-Object {
            $_.version_number -eq $versionNumber -or ($_.files.filename -contains $artifact.File.Name)
        }
        if ($alreadyUploaded) {
            Write-Host "Skipping existing version $versionNumber."
            continue
        }

        $gameVersions = @(Get-GameVersionsForArtifact -Minecraft $minecraft)
        $data = @{
            name = "TradeCycle Finder $Release for Minecraft $minecraft"
            version_number = $versionNumber
            changelog = $changelog.Trim()
            dependencies = @(
                @{ project_id = $fabricApi.id; dependency_type = "required" },
                @{ project_id = $tradeCycle.id; dependency_type = "required" }
            )
            game_versions = $gameVersions
            version_type = "release"
            loaders = @("fabric")
            featured = $false
            project_id = $projectData.id
            file_parts = @("file")
            primary_file = "file"
            environment = "client_only"
        }

        if ($WhatIf) {
            Write-Host "Would upload $($artifact.File.Name) as $versionNumber for: $($gameVersions -join ', ')"
            continue
        }

        Send-ModrinthVersion -Data $data -File $artifact.File | Out-Null
        Write-Host "Uploaded $versionNumber."
    }
}
finally {
    $token = $null
    Remove-Item Env:TRADECYCLE_MODRINTH_TOKEN -ErrorAction SilentlyContinue
}
