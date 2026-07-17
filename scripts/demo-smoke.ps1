$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

Push-Location $root
try {
    docker compose up -d --wait postgres
    & (Join-Path $PSScriptRoot "backend-test.ps1")

    Push-Location (Join-Path $root "frontend")
    try {
        npm ci
        npm test
        npm run build
    } finally {
        Pop-Location
    }
} finally {
    Pop-Location
}

Write-Host "CodeRisk demo smoke checks passed."
