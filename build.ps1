# Builds the Okey APK -> dist\Okey.apk (dist\Okey-debug.apk with -Debug)
# Needs: Android SDK (ANDROID_HOME, platform 36), JDK 17+ (JAVA_HOME).
# Signed with the permanent key in %USERPROFILE%\.okey\keystore.properties when it exists.
param([switch]$Debug, [switch]$Test)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA "Android\Sdk" }

# Gradle writes warnings to stderr; in PowerShell 5.1 that must not count as a failure
function Invoke-Gradle([string[]]$tasks) {
    $prev = $ErrorActionPreference; $ErrorActionPreference = "Continue"
    try {
        & .\gradlew.bat --no-daemon -q @tasks 2>&1 | ForEach-Object { "$_" } |
            Where-Object { $_ -notmatch 'SDK XML|SDK processing|Android Studio and the command-line tools|^\s*$' }
    } finally { $ErrorActionPreference = $prev }
    if ($LASTEXITCODE -ne 0) { throw "gradle $tasks failed" }
}

if ($Test) { Invoke-Gradle @("testReleaseUnitTest") }

$task = if ($Debug) { "assembleDebug" } else { "assembleRelease" }
Invoke-Gradle @($task)

New-Item -ItemType Directory -Force dist | Out-Null
$kind = if ($Debug) { "debug" } else { "release" }
$apk = Get-ChildItem "app\build\outputs\apk\$kind" -Filter *.apk | Select-Object -First 1
$out = if ($Debug) { "dist\Okey-debug.apk" } else { "dist\Okey.apk" }
Copy-Item $apk.FullName $out -Force
Write-Host ("APK: {0} ({1:N0} KB)" -f (Resolve-Path $out), ((Get-Item $out).Length / 1KB))
