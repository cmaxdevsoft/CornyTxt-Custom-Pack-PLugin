param(
    [switch]$SkipIncrement
)

$ErrorActionPreference = "Stop"
$projectRoot = $PSScriptRoot
Set-Location $projectRoot

$pomPath = Join-Path $projectRoot "pom.xml"
$sourcePluginPath = Join-Path $projectRoot "src\main\resources\plugin.yml"
$rootPluginPath = Join-Path $projectRoot "plugin.yml"

$pom = [xml](Get-Content -Raw $pomPath)
$currentVersion = $pom.project.version

if (-not $SkipIncrement) {
    if ($currentVersion -notmatch '^([0-9]+)\.([0-9]+)\.([0-9]+)$') {
        throw "Unsupported project version '$currentVersion'. Use major.minor.patch."
    }

    $major = [int]$Matches[1]
    $minor = [int]$Matches[2]
    $patch = [int]$Matches[3] + 1
    $nextVersion = "$major.$minor.$patch"

    $pom.project.version = $nextVersion
    $pom.Save($pomPath)

    foreach ($pluginPath in @($sourcePluginPath, $rootPluginPath)) {
        $lines = [System.IO.File]::ReadAllLines($pluginPath)
        for ($index = 0; $index -lt $lines.Count; $index++) {
            if ($lines[$index] -match '^version:') {
                $lines[$index] = "version: '$nextVersion'"
                break
            }
        }
        [System.IO.File]::WriteAllLines($pluginPath, $lines, [System.Text.UTF8Encoding]::new($false))
    }

    Write-Host "Incremented plugin version: $currentVersion -> $nextVersion"
}

$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;C:\Users\VNFSTUDIOS\.maven\maven-3.9.15\bin;$env:PATH"

mvn clean package -q
