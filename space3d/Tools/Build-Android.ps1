param(
    [ValidateSet('apk','aab')][string]$Format='apk',
    [string]$UnityEditor='C:\Program Files\Unity\Hub\Editor\6000.3.29f1\Editor\Unity.exe'
)
$ErrorActionPreference='Stop'
$gameRoot=Split-Path -Parent $PSScriptRoot
if(-not(Test-Path -LiteralPath $UnityEditor)) {throw "Unity não encontrado: $UnityEditor"}
$outputFolder=Join-Path $gameRoot 'Builds\Manhattan\Android'
New-Item -ItemType Directory -Path $outputFolder -Force | Out-Null
$buildMethod=if($Format -eq 'aab') {'PrimePro.Manhattan.ManhattanBuild.AndroidAppBundle'} else {'PrimePro.Manhattan.ManhattanBuild.Android'}
$buildLog=Join-Path $outputFolder ('build-'+$Format+'.log')
$arguments=@('-batchmode','-quit','-projectPath',('"'+$gameRoot+'"'),'-job-worker-count','2','-buildTarget','Android','-executeMethod',$buildMethod,'-logFile',('"'+$buildLog+'"'))
Write-Host 'Feche o Unity interativo antes de iniciar. O processo aguardará a compilação terminar.'
$buildProcess=Start-Process -FilePath $UnityEditor -ArgumentList $arguments -WindowStyle Hidden -PassThru -Wait
if($buildProcess.ExitCode -ne 0) {throw "A compilação falhou. Consulte $buildLog"}
$artifact=Join-Path $outputFolder ('Manhattan.'+$Format)
if(-not(Test-Path -LiteralPath $artifact)) {throw "A compilação não produziu o arquivo esperado. Consulte $buildLog"}
Write-Host ('Gerado: '+$artifact)
