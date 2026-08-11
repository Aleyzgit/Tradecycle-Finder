$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$descriptionPath = Join-Path $root "MODRINTH_DESCRIPTION.md"
$payload = @{
    description = "Automatically cycles TradeCycle librarian offers until the selected enchanted book, level, and optional emerald-price condition appears."
    body = [System.IO.File]::ReadAllText($descriptionPath, [System.Text.Encoding]::UTF8)
    client_side = "required"
    server_side = "unsupported"
}
$output = Join-Path $root "build\modrinth-project-payload.json"
$json = $payload | ConvertTo-Json -Depth 5
[System.IO.File]::WriteAllText($output, $json, [System.Text.UTF8Encoding]::new($false))
Write-Output $output
