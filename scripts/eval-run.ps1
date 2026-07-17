$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot "java-tooling.ps1")
$maven = Get-CodeRiskMavenCommand -Root $root
& $maven `
    -f (Join-Path $root "backend\pom.xml") `
    "-Dtest=Pr42EvalHarnessTest" `
    test
