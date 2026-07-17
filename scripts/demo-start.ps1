$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env"

if (Test-Path $envFile) {
    foreach ($line in Get-Content $envFile) {
        $trimmed = $line.Trim()
        if ($trimmed -and !$trimmed.StartsWith("#")) {
            $parts = $trimmed.Split("=", 2)
            if ($parts.Count -eq 2) {
                [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1], "Process")
            }
        }
    }
}

if (!$env:CODERISK_AI_PROVIDER) {
    $env:CODERISK_AI_PROVIDER = "deterministic"
}
if (!$env:CODERISK_RAG_PROVIDER) {
    $env:CODERISK_RAG_PROVIDER = "spring-ai"
}
if (!$env:CODERISK_RAG_VECTOR_STORE) {
    $env:CODERISK_RAG_VECTOR_STORE = "pgvector"
}

Push-Location $root
try {
    docker compose up -d --wait postgres
} finally {
    Pop-Location
}

$backend = Start-Process powershell.exe -PassThru -ArgumentList @(
    "-NoExit",
    "-ExecutionPolicy", "Bypass",
    "-File", (Join-Path $PSScriptRoot "backend-dev.ps1")
)
$frontend = Start-Process powershell.exe -PassThru -ArgumentList @(
    "-NoExit",
    "-ExecutionPolicy", "Bypass",
    "-File", (Join-Path $PSScriptRoot "frontend-dev.ps1")
)

Write-Host "Backend process: $($backend.Id)"
Write-Host "Frontend process: $($frontend.Id)"
Write-Host "Dashboard: http://127.0.0.1:5173"
Write-Host "Health: http://127.0.0.1:8080/api/v1/health"
