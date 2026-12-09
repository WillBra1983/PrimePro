param(
    [string]$Mensagem = 'Atualiza PrimeProFast completo',
    [switch]$Verificar
)

$ErrorActionPreference = 'Stop'
if (Test-Path variable:PSNativeCommandUseErrorActionPreference) {
    $PSNativeCommandUseErrorActionPreference = $false
}
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskRequired = @(
    'gradlew.bat', 'build.gradle', 'settings.gradle', 'gradle.properties',
    'app/build.gradle', 'ios/CMakeLists.txt',
    '.github/workflows/ios-appstore-release.yml',
    'scripts/build-ios-native.sh', 'scripts/build-gmp-ios.sh',
    'tests/arcade_rules_test.cpp', 'tests/prime_match_test.cpp',
    'tests/ResultTextPagesTest.java', 'app/src/main/java/com/primeprofast/app/ResultTextPages.java',
    'tests/shooter_campaign_test.cpp', 'tests/prime_chain_test.cpp', 'app/src/main/cpp/ppf_chain.inc',
    'app/src/main/java/com/primeprofast/app/PrimeChainView.java',
    'app/src/main/cpp/ppf_arcade.cpp', 'app/src/main/cpp/ppf_shooter.inc',
    'app/src/main/cpp/ppf_c_api.h', 'app/src/main/cpp/ppf_match.cpp',
    'app/src/main/cpp/ppf_prime_cards.cpp',
    'app/src/main/java/com/primeprofast/app/ArcadeShooterView.java',
    'ios/PrimeProFast/PrimeProFast/UI/Features/PrimeArcadeView.swift',
    'shared/primeprofast-tutorials.json'
)
foreach ($taskName in @('player','scout','interceptor','gunship','boss_core','boss_wing','coast','city','orbit','cloud')) {
    $taskRequired += "shared/arcade/shooter/$taskName.png"
}

function Test-RequiredFiles {
    foreach ($taskFile in $taskRequired) {
        if (-not (Test-Path -LiteralPath $taskFile -PathType Leaf) -or
            (Get-Item -LiteralPath $taskFile).Length -eq 0) {
            throw "Arquivo necessario ausente ou vazio: $taskFile. Nenhum commit ou envio foi feito."
        }
        & git check-ignore --quiet -- $taskFile
        if ($LASTEXITCODE -eq 0) { throw "Arquivo necessario ignorado pelo Git: $taskFile. Corrija o .gitignore antes de enviar." }
        if ($LASTEXITCODE -ne 1) { throw "Falha ao verificar $taskFile no Git." }
    }
    # Includes all shared resources, beyond the explicitly required shooter files.
    foreach ($taskResource in Get-ChildItem -LiteralPath 'shared' -File -Recurse) {
        $taskRelative = $taskResource.FullName.Substring($taskRoot.Length + 1).Replace('\','/')
        & git check-ignore --quiet -- $taskRelative
        if ($LASTEXITCODE -eq 0) { throw "Recurso compartilhado ficou ignorado: $taskRelative" }
        if ($LASTEXITCODE -ne 1) { throw 'Falha ao conferir recursos compartilhados.' }
    }
}

Push-Location -LiteralPath $taskRoot
try {
    if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Git nao encontrado.' }
    $taskBranch = (& git branch --show-current | Out-String).Trim()
    if ($LASTEXITCODE -ne 0 -or $taskBranch -ne 'main') { throw 'Execute na branch main. Nenhuma troca de branch foi feita.' }
    & git remote get-url origin > $null
    if ($LASTEXITCODE -ne 0) { throw 'O remoto origin nao esta configurado.' }
    Test-RequiredFiles
    if ($Verificar) {
        Write-Host 'Arquivos obrigatorios e recursos conferidos. Nenhum build, staging, commit ou envio executado.'
        exit 0
    }

    # Stage the whole project, including new tests, scripts and shared assets.
    # Build outputs and credentials remain excluded by .gitignore.
    & git add -A -- .
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar todos os arquivos. Nada foi enviado.' }
    foreach ($taskFile in $taskRequired) {
        & git cat-file -e ":$taskFile"
        if ($LASTEXITCODE -ne 0) { throw "Arquivo ficou fora do commit: $taskFile. Nada foi enviado." }
    }
    $taskIndex = @(& git ls-files --stage)
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao conferir o indice do Git.' }
    if ($taskIndex | Where-Object { $_ -match '^160000 ' }) {
        throw 'Ha um repositorio aninhado/submodulo no indice. Seus arquivos nao seriam enviados como fontes. Nenhum commit foi criado.'
    }
    # Check blob sizes in the actual pending commit, including already staged files.
    $taskObjects = @(& git ls-files --format='%(objectname)')
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao listar os arquivos do commit.' }
    $taskSizes = @($taskObjects | & git cat-file --batch-check='%(objectsize)')
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao conferir tamanhos dos arquivos.' }
    if ($taskSizes | Where-Object { [long]$_ -ge 95MB }) {
        throw 'Ha arquivo de 95 MB ou mais no commit. Nada foi enviado; revise git diff --cached --stat.'
    }

    # Run the same native rules tests as CI when a local C++ compiler is available.
    $taskCompiler = Get-Command 'g++' -ErrorAction SilentlyContinue
    if (-not $taskCompiler -and (Test-Path -LiteralPath 'C:/msys64/mingw64/bin/g++.exe')) {
        $taskCompiler = Get-Item -LiteralPath 'C:/msys64/mingw64/bin/g++.exe'
    }
    if ($taskCompiler) {
        $taskCompilerPath = if ($taskCompiler.Source) { $taskCompiler.Source } else { $taskCompiler.FullName }
        $taskTestDir = Join-Path $env:TEMP ("PrimeProFast-tests-" + [guid]::NewGuid().ToString('N'))
        New-Item -ItemType Directory -Path $taskTestDir | Out-Null
        foreach ($taskTest in @('arcade_rules','shooter_campaign','prime_match','prime_chain')) {
            $taskEngine = if ($taskTest -in @('prime_match','prime_chain')) { 'ppf_match.cpp' } else { 'ppf_arcade.cpp' }
            $taskExe = Join-Path $taskTestDir "$taskTest.exe"
            & $taskCompilerPath '-std=c++17' '-O1' "tests/${taskTest}_test.cpp" "app/src/main/cpp/$taskEngine" 'app/src/main/cpp/ppf_prime_cards.cpp' '-o' $taskExe
            if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar o teste $taskTest. Nenhum commit criado." }
            & $taskExe
            if ($LASTEXITCODE -ne 0) { throw "Teste $taskTest falhou. Nenhum commit criado." }
        }
    } else {
        Write-Warning 'C++ de testes nao encontrado. Os testes compartilhados serao executados no workflow iOS.'
    }

    $taskJavac = Get-Command javac -ErrorAction SilentlyContinue
    $taskJava = Get-Command java -ErrorAction SilentlyContinue
    if ($taskJavac -and $taskJava) {
        $taskJavaTests = Join-Path $env:TEMP ("PrimeProFast-text-tests-" + [guid]::NewGuid().ToString('N'))
        New-Item -ItemType Directory -Path $taskJavaTests | Out-Null
        & $taskJavac.Source -encoding UTF-8 -d $taskJavaTests app/src/main/java/com/primeprofast/app/ResultTextPages.java tests/ResultTextPagesTest.java
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar teste do leitor de resultados. Nenhum commit criado.' }
        & $taskJava.Source -cp $taskJavaTests com.primeprofast.app.ResultTextPagesTest
        if ($LASTEXITCODE -ne 0) { throw 'Falha no teste do leitor de resultados. Nenhum commit criado.' }
    }

    & .\gradlew.bat --stop
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao encerrar processos antigos do Gradle.' }
    & .\gradlew.bat --no-daemon --max-workers=1 clean :app:assembleDebug :app:bundleRelease
    if ($LASTEXITCODE -ne 0) { throw 'Compilacao falhou. Arquivos preparados foram preservados, sem commit nem envio.' }
    foreach ($taskArtifact in @('app/build/outputs/apk/debug/app-debug.apk','app/build/outputs/bundle/release/app-release.aab')) {
        if (-not (Test-Path -LiteralPath $taskArtifact) -or (Get-Item -LiteralPath $taskArtifact).Length -eq 0) {
            throw "Build sem o arquivo esperado: $taskArtifact. Nenhum commit criado."
        }
    }
    & git diff --quiet -- .
    if ($LASTEXITCODE -ne 0) { throw 'Fontes mudaram durante a compilacao. Salve/feche os editores e rode novamente; nenhum commit foi criado.' }
    $taskNew = @(& git ls-files --others --exclude-standard)
    if ($LASTEXITCODE -ne 0 -or $taskNew.Count -gt 0) { throw 'Surgiram arquivos novos durante a compilacao. Rode novamente para inclui-los; nenhum commit criado.' }
    & git --no-pager diff --cached --stat
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao revisar o commit.' }
    & git diff --cached --quiet
    $taskDiffCode = $LASTEXITCODE
    if ($taskDiffCode -eq 1) {
        & git commit -m $Mensagem
        if ($LASTEXITCODE -ne 0) { throw 'Commit falhou. Nada foi enviado.' }
    } elseif ($taskDiffCode -eq 0) {
        Write-Host 'Sem mudancas novas; nenhum commit vazio sera criado.'
    } else { throw 'Falha ao verificar o commit.' }
    # Hooks must not silently leave part of the project out of the commit.
    $taskRemaining = @(& git status --porcelain --untracked-files=all)
    if ($LASTEXITCODE -ne 0 -or $taskRemaining.Count -gt 0) { throw 'Restaram alteracoes fora do commit. Nada foi enviado; confira git status.' }
    & git push origin main
    if ($LASTEXITCODE -ne 0) { throw 'Envio falhou. Commit local preservado; nenhum envio forcado foi feito.' }
    Write-Host 'Concluido: compilacao limpa, APK/AAB e fontes completos enviados.' -ForegroundColor Green
    Write-Host 'APK: app/build/outputs/apk/debug/app-debug.apk'
    Write-Host 'AAB: app/build/outputs/bundle/release/app-release.aab'
    Write-Host 'APK/AAB permanecem locais. O push pode disparar o workflow iOS/TestFlight configurado no repositorio.'
} finally {
    Pop-Location
}
