# Takes a screenshot of the running emulator/device into the given PNG (for testing).
param([Parameter(Mandatory = $true)][string]$Out)
$adb = Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"
& $adb shell screencap -p /sdcard/okey-shot.png | Out-Null
& $adb pull /sdcard/okey-shot.png $Out | Out-Null
