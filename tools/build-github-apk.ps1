param(
    [string]$Gradle,
    [string[]]$GradleArgs = @()
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (-not $Gradle) {
    $Gradle = Join-Path $root 'gradlew.bat'
}

Push-Location -LiteralPath $root
try {
    & $Gradle @GradleArgs :nanotimer:assembleRelease -PgithubUpdates
    if ($LASTEXITCODE -ne 0) {
        throw "GitHub APK build failed (Gradle exit code $LASTEXITCODE)."
    }

    $apkDir = Join-Path $root 'nanotimer/build/outputs/apk/release'
    $metadata = Get-Content -Raw -LiteralPath (Join-Path $apkDir 'output-metadata.json') | ConvertFrom-Json
    $entries = @($metadata.elements)
    if ($metadata.variantName -ne 'release' -or $metadata.applicationId -ne 'com.cube.nanotimer' -or
        $entries.Count -ne 1 -or $entries[0].filters.Count -ne 0 -or $entries[0].versionCode -le 0) {
        throw 'Expected one universal Cubench release APK.'
    }
    $entry = $entries[0]
    $output = Join-Path $root 'build/github-release'
    New-Item -ItemType Directory -Force -Path $output | Out-Null
    $asset = Join-Path $output "Cubench-$($entry.versionCode).apk"
    Copy-Item -LiteralPath (Join-Path $apkDir $entry.outputFile) -Destination $asset -Force
    Write-Output "Release tag: v$($entry.versionName)"
    Write-Output "Upload this APK: $asset"
} finally {
    Pop-Location
}
