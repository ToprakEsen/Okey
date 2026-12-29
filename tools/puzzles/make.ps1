# Finds new puzzles and writes app\src\main\res\raw\puzzles.txt (see PuzzleMaker.java).
param([int]$Seconds = 25, [int]$Each = 12)
$jdk = if ($env:JAVA_HOME) { "$env:JAVA_HOME\bin\" } else { "" }
$root = Split-Path (Split-Path $PSScriptRoot)
$out = Join-Path $env:TEMP "okey-puzzles"
New-Item -ItemType Directory -Force $out | Out-Null
& "${jdk}javac" -encoding UTF-8 -d $out "$PSScriptRoot\PuzzleMaker.java" @(Get-ChildItem "$root\app\src\main\java\io\github\toprakesen\okey\game\*.java" | ForEach-Object FullName)
if ($LASTEXITCODE -eq 0) { & "${jdk}java" -cp $out io.github.toprakesen.okey.game.PuzzleMaker "$root\app\src\main\res\raw\puzzles.txt" $Seconds $Each }