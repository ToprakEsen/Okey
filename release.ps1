# Publishes a new version: runs the engine tests, builds the APK, checks it, commits it as
# apk\Okey.apk, pushes to github.com/ToprakEsen/Okey and creates a release on
# github.com/ToprakEsen/Okey-releases. Every phone with Okey picks it up as an update by itself
# (Updater.java checks that repo's latest release).
# Usage:  .\release.ps1 -Version 1.1.0 [-Notes "What changed"]
param(
    [Parameter(Mandatory = $true)][string]$Version,
    [string]$Notes = ""
)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
[Environment]::CurrentDirectory = $PSScriptRoot

if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw "Version must look like X.Y.Z (e.g. 1.1.0)." }
$tag = "v$Version"
$repo = "ToprakEsen/Okey-releases"

function Invoke-Native([scriptblock]$cmd) {
    $prev = $ErrorActionPreference; $ErrorActionPreference = "Continue"
    try { & $cmd 2>&1 | ForEach-Object { "$_" } } finally { $ErrorActionPreference = $prev }
}

$gh = (Get-Command gh -ErrorAction SilentlyContinue).Source
if (-not $gh) { $gh = "$env:ProgramFiles\GitHub CLI\gh.exe" }
if (-not (Test-Path $gh)) { throw "GitHub CLI (gh) not found." }

# ---- checks before building
$ksProps = Join-Path $env:USERPROFILE ".okey\keystore.properties"
if (-not (Test-Path $ksProps)) { throw "No permanent signing key ($ksProps): APKs without it cannot update each other." }
if (git status --porcelain) { throw "Uncommitted changes: commit first (the release must match the code)." }
Invoke-Native { & $gh release view $tag --repo $repo } | Out-Null
if ($LASTEXITCODE -eq 0) { throw "$tag is already published." }

$gp = [IO.File]::ReadAllText("$PSScriptRoot\gradle.properties", [Text.Encoding]::UTF8)
$current = [regex]::Match($gp, 'appVersion=(\S+)').Groups[1].Value
$first = -not (Invoke-Native { git tag --list "v*" })
if (-not $first -and [Version]$Version -le [Version]$current) { throw "The new version ($Version) must be higher than $current." }

# ---- build with the new version number (tests first)
$gp = $gp -replace 'appVersion=\S+', "appVersion=$Version"
[IO.File]::WriteAllText("$PSScriptRoot\gradle.properties", $gp, (New-Object Text.UTF8Encoding $false))
Remove-Item -Recurse -Force "app\build" -ErrorAction SilentlyContinue
& "$PSScriptRoot\build.ps1" -Test
$apk = "dist\Okey.apk"

# ---- verify: right version, permanent key, no secrets
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$bt = Get-ChildItem "$env:ANDROID_HOME\build-tools" -Directory | Sort-Object Name -Descending | Select-Object -First 1
$badging = Invoke-Native { & "$($bt.FullName)\aapt2.exe" dump badging $apk } | Select-Object -First 1
if ($badging -notmatch "versionName='$([regex]::Escape($Version))'") { throw "APK version is not $Version : $badging" }
$cert = Invoke-Native { & cmd /c "`"$($bt.FullName)\apksigner.bat`" verify --print-certs `"$apk`"" } | Where-Object { $_ -match 'certificate DN' } | Select-Object -First 1
if ($cert -notmatch 'CN=Okey') { throw "APK is not signed with the permanent key: $cert" }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $apk))
try {
    foreach ($e in $zip.Entries | Where-Object { $_.FullName -match '\.(dex|txt|json|xml|properties)$|^assets/' }) {
        $ms = New-Object IO.MemoryStream; $s = $e.Open(); $s.CopyTo($ms); $s.Close()
        $t = [Text.Encoding]::GetEncoding(28591).GetString($ms.ToArray())
        if ($t -match 'storePassword|keyPassword') { throw "SECURITY: $($e.FullName) looks like it holds the key password. Release stopped." }
    }
} finally { $zip.Dispose() }

New-Item -ItemType Directory -Force dist-release | Out-Null
Copy-Item $apk "dist-release\Okey.apk" -Force
$sha = (Get-FileHash "dist-release\Okey.apk" -Algorithm SHA256).Hash.ToLower()
[IO.File]::WriteAllText("$PSScriptRoot\dist-release\Okey.apk.sha256", "$sha  Okey.apk`n")
Write-Host "Checked: version $Version, signed CN=Okey, SHA256 $sha"

# ---- record the version and publish (apk\Okey.apk in the code repo = the latest release)
New-Item -ItemType Directory -Force apk | Out-Null
Copy-Item "dist-release\Okey.apk" "apk\Okey.apk" -Force
Invoke-Native { git add gradle.properties apk/Okey.apk } | Out-Null
Invoke-Native { git commit -q -m "Version $Version" } | Out-Null
Invoke-Native { git tag $tag } | Out-Null
if (Invoke-Native { git remote }) {
    Invoke-Native { git push -q origin HEAD $tag }
    if ($LASTEXITCODE -ne 0) { throw "git push failed." }
}

if (-not $Notes) { $Notes = "Okey $Version" }
$Notes += "`n`n**Kurulum:** ``Okey.apk`` dosyasını telefona indirip kur. Uygulamayı kullananlar bu sürümü uygulama açılınca kendiliğinden alır."
Invoke-Native { & $gh release create $tag "dist-release\Okey.apk" "dist-release\Okey.apk.sha256" --repo $repo --title "Okey $Version" --notes $Notes }
if ($LASTEXITCODE -ne 0) { throw "Could not create the GitHub release." }
Write-Host ""
Write-Host "Published: https://github.com/$repo/releases/tag/$tag"
