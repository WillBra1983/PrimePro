param([switch]$Forcar)
$ErrorActionPreference='Stop'
$taskRoot=Split-Path $PSScriptRoot -Parent
$taskProject=Join-Path $taskRoot 'space3d'
$taskOutput=Join-Path $taskProject 'Builds/AndroidLibrary'
$taskEditor='C:/Program Files/Unity/Hub/Editor/6000.3.29f1/Editor/Unity.exe'
$taskStamp=Join-Path $taskOutput 'source.sha256'
$taskSources=@(Get-ChildItem (Join-Path $taskProject 'Assets'),(Join-Path $taskProject 'Packages'),(Join-Path $taskProject 'ProjectSettings') -Recurse -File | Sort-Object FullName)
$taskHashText=($taskSources | ForEach-Object { $_.FullName.Substring($taskProject.Length)+':'+(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash }) -join "`n"
$taskHasher=[Security.Cryptography.SHA256]::Create()
try {$taskFingerprint=([BitConverter]::ToString($taskHasher.ComputeHash([Text.Encoding]::UTF8.GetBytes($taskHashText)))).Replace('-','')}
finally {$taskHasher.Dispose()}
if(-not $Forcar -and (Test-Path -LiteralPath (Join-Path $taskOutput 'unityLibrary/build.gradle')) -and (Test-Path -LiteralPath $taskStamp) -and (Get-Content -LiteralPath $taskStamp -Raw).Trim() -eq $taskFingerprint){Write-Host 'Campanha Unity ja atualizada.';return}
if(Get-Process Unity -ErrorAction SilentlyContinue){throw 'Feche o Unity antes de compilar o app com a campanha 3D.'}
if(-not(Test-Path -LiteralPath $taskEditor)){throw 'Instale Unity 6000.3.29f1 com Android Build Support no Unity Hub.'}
New-Item -ItemType Directory -Path $taskOutput -Force > $null
$taskLog=Join-Path $taskOutput 'export.log'
Write-Host 'Preparando Manhattan, prologo terrestre e fases espaciais para o mesmo APK. Aguarde a exportacao do Unity.'
$taskArgs=@('-batchmode','-quit','-projectPath',('"'+$taskProject+'"'),'-job-worker-count','1','-buildTarget','Android','-executeMethod','PrimePro.Space3D.MobileLibraryBuild.Export','-logFile',('"'+$taskLog+'"'))
$taskProcess=Start-Process -FilePath $taskEditor -ArgumentList $taskArgs -WindowStyle Hidden -PassThru -Wait
if($taskProcess.ExitCode -ne 0 -or -not(Test-Path -LiteralPath (Join-Path $taskOutput 'unityLibrary/build.gradle'))){throw "A exportacao Unity falhou. Consulte $taskLog. Nenhum APK novo foi gerado."}
# Only mark the export current after success. Changes during export cause a safe extra export next time.
Set-Content -LiteralPath $taskStamp -Value $taskFingerprint -Encoding ASCII
Write-Host 'Biblioteca Unity preparada para inclusao no app.'
