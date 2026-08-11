$ErrorActionPreference = 'Stop'

$token = $env:TRADECYCLE_MODRINTH_TOKEN
$headers = @{
    Authorization = $token
    'User-Agent' = 'TradeCycleFinderPublisher/1.0'
}

try {
    $user = Invoke-RestMethod -Uri 'https://api.modrinth.com/v2/user' -Headers $headers
    $project = Invoke-RestMethod -Uri 'https://api.modrinth.com/v2/project/tradecycle-finder' -Headers $headers

    try {
        $versions = @(Invoke-RestMethod -Uri "https://api.modrinth.com/v2/project/$($project.id)/version" -Headers $headers)
    } catch {
        $versions = @()
    }

    [PSCustomObject]@{
        Username = $user.username
        UserId = $user.id
        ProjectId = $project.id
        Slug = $project.slug
        Status = $project.status
        RequestedStatus = $project.requested_status
        SourceUrl = $project.source_url
        ExistingVersions = $versions.Count
    } | Format-List
} finally {
    $token = $null
}
