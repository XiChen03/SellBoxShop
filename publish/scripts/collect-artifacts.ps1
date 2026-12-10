param(
    [Parameter(Mandatory = $true)]
    [string]$Version
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$out = Join-Path $root "publish/artifacts/$Version"
New-Item -ItemType Directory -Force -Path $out | Out-Null
$hashFile = Join-Path $out 'SHA256SUMS.txt'
if (Test-Path $hashFile) { Remove-Item $hashFile -Force }

$files = @(
    @{ Src = "forge-1.20.1/build/libs/SellBoxShop-$Version-Forge-1.20.1.jar"; Name = "SellBoxShop-$Version-Forge-1.20.1.jar" },
    @{ Src = "neoforge-1.21.1/build/libs/SellBoxShop-$Version-NeoForge-1.21.1.jar"; Name = "SellBoxShop-$Version-NeoForge-1.21.1.jar" }
)

foreach ($f in $files) {
    $src = Join-Path $root $f.Src
    if (!(Test-Path $src)) {
        throw "缺少构建产物: $src"
    }
    Copy-Item $src (Join-Path $out $f.Name) -Force
    $hash = (Get-FileHash $src -Algorithm SHA256).Hash.ToLower()
    "$hash  $($f.Name)" | Out-File -Append -Encoding utf8 (Join-Path $out 'SHA256SUMS.txt')
    Write-Host "已复制 $($f.Name)"
}

Write-Host "输出目录: $out"
