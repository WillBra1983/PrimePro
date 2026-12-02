# Jogos Unity no PrimeProFast Android

O app possui jogos clássicos próprios (Corrida Prima e Resgate Espacial) e uma campanha Unity. São implementações diferentes. Apenas versionar `space3d/` não inclui o motor ou as cenas no APK.

## Compilar incluindo a campanha

Feche o Unity e execute na raiz:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\compilar-e-atualizar.ps1 -IncluirUnityAndroid
```

O script encerra os daemons antigos do Gradle, exporta a biblioteca Unity quando os fontes mudam, compila APK/AAB, cria o commit se necessário e envia para origin/main. A exportação inicial pode demorar. Falhas de exportação interrompem a sequência antes do Gradle; arquivos de uma compilação antiga não significam que o novo APK ficou pronto.

Instale Unity 6000.3.29f1 com Android Build Support, SDK/NDK/OpenJDK. O APK integrado usa ARM64 e exige Android 7.1/API 25 ou superior. A exportação local fica em `space3d/Builds/AndroidLibrary` e não entra no Git. Outra máquina precisa exportá-la novamente.

`settings.gradle` inclui `unityLibrary` quando a exportação existe. Para conferir somente o Java do app, sem Unity, pode-se usar `-PwithUnity=false`; isso **não valida o APK integrado**. Executar Gradle diretamente em uma máquina sem a biblioteca não inclui a campanha.

## Entradas no menu

- Manhattan 3D: cidade, carro e batalha.
- Prólogo terrestre 3D: missão terrestre inicial da campanha anterior.
- Campanha espacial 3D: voo Unity a partir de M1.

As entradas iniciam `UnityPlayerActivity` no mesmo APK, em processo Android separado. O extra `ppf_entry` é consumido por `MobileAppEntry`. Não se apagam os progressos das versões clássicas, que são independentes dos perfis Unity.

O Resgate Espacial clássico agora habilita a inclinação por padrão quando há sensor e guarda a preferência de Toque/Inclinação. Sua movimentação continua sendo a implementação clássica; o voo tridimensional pertence à Campanha espacial 3D. O Corrida Prima permanece sem alterações.

## Validação necessária

A compilação Java e a mesclagem do manifesto sem a biblioteca foram verificadas. Os scripts C# e PowerShell foram verificados separadamente. Esses resultados não comprovam a exportação, a montagem do APK com Unity, o funcionamento dos sensores reais ou a passagem entre os jogos no aparelho.

Após gerar o APK integrado, testar as três entradas, voltar ao app, abrir uma entrada diferente, direção/inclinação e toque simultâneo com tiro, pausa/retomada, morte/reinício, resgate e passagem para M1. Não desinstalar a versão anterior para atualizar, pois isso remove os dados locais.

Referência de integração: https://docs.unity.com/en-us/engine/6000.3/manual/platform-specific/android/developing/unityasa-library

## TestFlight / iOS

A opcao -IncluirUnityAndroid afeta somente Android. O fluxo .github/workflows/ios-appstore-release.yml compila o projeto Swift nativo e e disparado manualmente (workflow_dispatch). Push/commit sozinho nao gera nem envia uma nova versao ao TestFlight. A campanha Unity ainda nao esta integrada no projeto iOS. A correcao de inclinacao do Resgate Espacial nativo exige um novo build desse workflow.
