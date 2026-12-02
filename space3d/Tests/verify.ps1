param(
    [string] $Editor = 'C:/Program Files/Unity/Hub/Editor/2021.3.21f1/Editor'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$data = Join-Path $Editor 'Data'
$framework = Join-Path $data 'MonoBleedingEdge/lib/mono/4.8-api'
$dotnet = Join-Path $data 'NetCoreRuntime/dotnet.exe'
$compiler = Join-Path $data 'DotNetSdkRoslyn/csc.dll'
$mono = Join-Path $data 'MonoBleedingEdge/bin/mono.exe'
$temp = Join-Path ([IO.Path]::GetTempPath()) ('ppf-space-' + [Guid]::NewGuid())
New-Item -ItemType Directory -Path $temp | Out-Null

$references = @(
    "$framework/mscorlib.dll", "$framework/System.dll", "$framework/System.Core.dll",
    "$data/Managed/UnityEditor.dll", "$data/Managed/UnityEngine/UnityEngine.dll"
)
$references += @(Get-ChildItem -LiteralPath "$data/Managed/UnityEngine" -Filter 'UnityEngine.*Module.dll' |
    Select-Object -ExpandProperty FullName)
if (Test-Path -LiteralPath "$data/Managed/UnityEditor") {
    $references += @(Get-ChildItem -LiteralPath "$data/Managed/UnityEditor" -Filter 'UnityEditor.*Module.dll' |
        Select-Object -ExpandProperty FullName)
}
$references = @($references | ForEach-Object { "-r:$_" })
$files = @(Get-ChildItem -LiteralPath "$root/Assets" -Filter '*.cs' -Recurse | Select-Object -ExpandProperty FullName)
& $dotnet $compiler -nologo -nostdlib -target:library "-out:$temp/Game.dll" @references @files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Output "Unity C# source check passed ($($files.Count) files)."

$sources = @("$root/Assets/SpaceCampaign.cs", "$root/Assets/SectorMission.cs",
    "$root/Assets/FlightDynamics.cs", "$root/Assets/CampaignStory.cs", "$root/Assets/EarthCampaign.cs", "$root/Assets/EarthRadio.cs", "$root/Assets/EarthDriving.cs", "$root/Assets/EarthStory.cs", "$PSScriptRoot/CampaignSmoke.cs", "$PSScriptRoot/EarthSmoke.cs")
& $dotnet $compiler -nologo -nostdlib "-r:$framework/mscorlib.dll" "-out:$temp/Campaign.exe" @sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $mono "$temp/Campaign.exe"
exit $LASTEXITCODE
