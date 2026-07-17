$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$env:JAVA_HOME = Join-Path $root ".tools\jdk-21"
& (Join-Path $root ".tools\maven\bin\mvn.cmd") `
    -f (Join-Path $root "backend\pom.xml") `
    "-Dtest=Pr42EvalHarnessTest" `
    test
