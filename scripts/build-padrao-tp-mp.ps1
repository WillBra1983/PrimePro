# Compila e executa scripts/padrao_tp_mp.cpp (requer GMP no MSYS2 ou NDK)
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$cpp = Join-Path $root "scripts\padrao_tp_mp.cpp"
$out = Join-Path $root "scripts\padrao_tp_mp.exe"
$gmpInc = Join-Path $root "app\src\main\cpp\gmp\include"
$gmpLib = Join-Path $root "app\src\main\cpp\gmp\lib"

$gpp = $null
foreach ($c in @("g++", "C:\msys64\mingw64\bin\g++.exe", "C:\msys64\ucrt64\bin\g++.exe")) {
    $f = Get-Command $c -ErrorAction SilentlyContinue
    if ($f) { $gpp = $f.Source; break }
}

if (-not $gpp) {
    Write-Host "g++ nao encontrado. Instale MSYS2: pacman -S mingw-w64-ucrt-x86_64-gcc mingw-w64-ucrt-x86_64-gmp"
    Write-Host "Ou rode no Mac/Linux com: g++ -O2 -I.../gmp/include -L.../gmp/lib -lgmp -lgmpxx scripts/padrao_tp_mp.cpp -o padrao_tp_mp"
    exit 1
}

# Tentar lib GMP do Android (pode nao linkar no Windows) — preferir gmp do MSYS2
$libs = @("-lgmp", "-lgmpxx")
$inc = @("-I$gmpInc")
$libDirs = @()

$msysGmp = "C:\msys64\ucrt64\lib"
if (Test-Path $msysGmp) {
    $libDirs += "-L$msysGmp"
    $inc = @("-IC:\msys64\ucrt64\include")
}

& $gpp -std=c++17 -O2 $inc $libDirs $cpp -o $out $libs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n=== Execucao ===`n"
& $out @args
