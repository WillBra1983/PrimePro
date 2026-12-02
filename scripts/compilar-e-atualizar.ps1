param(
    [string]$Mensagem = 'Atualiza PrimeProFast e projeto Unity',
    [switch]$IncluirUnityAndroid,
    [switch]$Verificar
)

$ErrorActionPreference = 'Stop'
# Native exit codes are checked explicitly, including git diff's normal code 1.
if (Test-Path variable:PSNativeCommandUseErrorActionPreference) {
    $PSNativeCommandUseErrorActionPreference = $false
}
$taskRoot = Split-Path $PSScriptRoot -Parent
Push-Location -LiteralPath $taskRoot
try {
    if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Git nao encontrado.' }
    if (-not (Test-Path -LiteralPath '.\gradlew.bat')) { throw 'Gradle nao encontrado na pasta do projeto.' }
    $taskBranch = (& git branch --show-current | Out-String).Trim()
    if ($LASTEXITCODE -ne 0 -or $taskBranch -ne 'main') {
        throw 'Este comando foi preparado para main. Nenhuma troca de branch foi feita.'
    }
    & git remote get-url origin > $null
    if ($LASTEXITCODE -ne 0) { throw 'O remoto origin nao esta configurado.' }
    if ($Verificar) {
        Write-Host 'Configuracao valida. Nenhum build, commit ou envio foi executado.'
        & git status --short
        exit $LASTEXITCODE
    }

    # Recover only missing tracked splash resources, preserving other user changes.
    $taskMissingIcons = @(& git ls-files --deleted -- 'icons/apple-splash-*.png')
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel conferir os icones.' }
    if ($taskMissingIcons.Count -gt 0) {
        & git restore --source=HEAD --worktree -- @taskMissingIcons
        if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel recuperar os icones de splash.' }
        Write-Host 'Icones de splash ausentes recuperados do ultimo commit.'
    }

    & .\gradlew.bat --stop
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel encerrar os processos antigos do Gradle.' }
    & (Join-Path $PSScriptRoot 'preparar-unity-ios.ps1')
    if ($IncluirUnityAndroid) { & (Join-Path $PSScriptRoot 'preparar-unity-android.ps1') }
    & .\gradlew.bat --no-daemon --max-workers=1 :app:assembleDebug :app:bundleRelease
    if ($LASTEXITCODE -ne 0) { throw 'A compilacao falhou. Nenhum commit ou envio foi executado.' }

    # Includes Unity sources and all other project changes, respecting nested .gitignore files.
    & git add -A -- .
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel preparar os arquivos. Nada foi enviado.' }
    $taskStaged = @(& git diff --cached --name-only --diff-filter=ACM)
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel conferir os arquivos preparados.' }
    foreach ($taskPath in $taskStaged) {
        if (Test-Path -LiteralPath $taskPath -PathType Leaf) {
            if ((Get-Item -LiteralPath $taskPath).Length -ge 95MB) {
                throw "Arquivo grande demais para este envio: $taskPath. Nada foi enviado."
            }
        }
    }
    & git --no-pager diff --cached --name-status
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel revisar a lista do commit.' }
    & git diff --cached --quiet
    $taskDiffCode = $LASTEXITCODE
    if ($taskDiffCode -eq 1) {
        & git commit -m $Mensagem
        if ($LASTEXITCODE -ne 0) { throw 'O commit falhou. Nada foi enviado.' }
    } elseif ($taskDiffCode -eq 0) {
        Write-Host 'Sem alteracoes novas: nenhum commit vazio sera criado.'
    } else {
        throw 'Nao foi possivel conferir o commit. Nada foi enviado.'
    }

    & git push origin main
    if ($LASTEXITCODE -ne 0) {
        throw 'O envio falhou. O commit local foi preservado. Nenhum envio forcado foi feito.'
    }
    Write-Host 'Concluido: app compilado e fontes sincronizados com origin/main.' -ForegroundColor Green
    Write-Host 'APK: app\build\outputs\apk\debug\app-debug.apk'
    Write-Host 'AAB: app\build\outputs\bundle\release\app-release.aab'
    Write-Host 'iOS: um novo push em main dispara o workflow iOS App Store e o envio ao TestFlight.'
    Write-Host 'Acompanhe: https://github.com/WillBra1983/PrimePro/actions/workflows/ios-appstore-release.yml'
    Write-Host 'Se nao houve novo commit enviado, use Run workflow nessa pagina para gerar outro build.'
    Write-Host 'Unity iOS exportado: o workflow compila e incorpora UnityFramework ao app antes do TestFlight.'
} finally {
    Pop-Location
}
