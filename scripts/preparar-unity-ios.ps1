param([switch]$Forcar)
$ErrorActionPreference='Stop'
$taskRoot=Split-Path $PSScriptRoot -Parent
$taskProject=Join-Path $taskRoot 'space3d'
$taskPython=Get-Command python -ErrorAction SilentlyContinue
if(-not $taskPython){throw 'Python 3.10+ necessario para preparar o projeto iOS.'}
$taskPack=Join-Path $PSScriptRoot 'unity_ios_package.py'
if(-not $Forcar){
    & $taskPython.Source $taskPack check --root $taskRoot *> $null
    if($LASTEXITCODE -eq 0){Write-Host 'Unity iOS atualizado e pronto para TestFlight.';return}
}
if(Get-Process Unity -ErrorAction SilentlyContinue){throw 'Salve e feche todas as janelas do Unity antes de preparar a versao iOS.'}
$taskEditor='C:/Program Files/Unity/Hub/Editor/6000.3.29f1/Editor/Unity.exe'
if(-not(Test-Path -LiteralPath $taskEditor)){throw 'Instale Unity 6000.3.29f1 com iOS Build Support no Hub.'}
$taskBuilds=Join-Path $taskProject 'Builds'
New-Item -ItemType Directory -Path $taskBuilds -Force > $null
$taskLog=Join-Path $taskBuilds 'ios-library-export.log'
$taskArgs=@('-batchmode','-quit','-projectPath',('"'+$taskProject+'"'),'-job-worker-count','1','-buildTarget','iOS','-executeMethod','PrimePro.Space3D.MobileIOSBuild.Export','-logFile',('"'+$taskLog+'"'))
Write-Host 'Exportando os jogos Unity para o iPhone. O Xcode do GitHub fara a compilacao e assinatura.'
$taskProcess=Start-Process -FilePath $taskEditor -ArgumentList $taskArgs -WindowStyle Hidden -PassThru -Wait
if($taskProcess.ExitCode -ne 0){throw "A exportacao iOS falhou. Consulte $taskLog. Nenhum commit ou envio foi feito."}
& $taskPython.Source $taskPack pack --root $taskRoot
if($LASTEXITCODE -ne 0){throw 'Nao foi possivel preparar os arquivos Unity iOS para o GitHub.'}
