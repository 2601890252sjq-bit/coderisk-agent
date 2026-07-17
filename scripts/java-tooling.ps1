function Get-CodeRiskMavenCommand {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Root
    )

    $localJavaHome = Join-Path $Root ".tools\jdk-21"
    $localMaven = Join-Path $Root ".tools\maven\bin\mvn.cmd"
    if ((Test-Path $localJavaHome) -and (Test-Path $localMaven)) {
        $env:JAVA_HOME = $localJavaHome
        return $localMaven
    }

    $maven = Get-Command "mvn.cmd" -ErrorAction SilentlyContinue
    if (!$maven) {
        $maven = Get-Command "mvn" -ErrorAction SilentlyContinue
    }
    if (!$maven) {
        throw "Java tooling not found. Install JDK 21 and Maven, or provide .tools\jdk-21 and .tools\maven."
    }
    return $maven.Source
}
