# Campanha Unity no mesmo app do TestFlight

O app iOS incorpora `UnityFramework.framework` e os dados exportados de `space3d/`. O app oferece uma única entrada Prime War. A central interna do jogo reúne o prólogo terrestre, Manhattan e as fases espaciais como uma campanha. Os jogos clássicos continuam independentes.

## Windows → GitHub → TestFlight

1. Salvar e fechar todas as janelas do Unity.
2. Na raiz do projeto, executar:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\compilar-e-atualizar.ps1
```

O comando exporta os cenários para iOS quando os fontes mudaram, prepara o APK/AAB de reserva, versiona os fontes e o pacote iOS, faz o commit e envia para main. É necessário Unity 6000.3.29f1 com iOS Build Support e Python 3.10+ no Windows. Não é necessário instalar Xcode no Windows nem ativar outro Editor Unity no runner.

O push dispara `iOS App Store`. No Mac do GitHub, o fluxo restaura o projeto Unity, confere sua integridade e correspondência com os fontes, configura os projetos Xcode, compila UnityFramework e depois compila/assina PrimeProFast. Antes do upload, verifica que o framework e seus dados estão dentro do app assinado. Se qualquer etapa falhar, não envia outro app sem a campanha Unity.

Depois de `Upload TestFlight` concluir, aguardar o processamento e a disponibilidade para o grupo de testes no App Store Connect/TestFlight. Esse envio não faz publicação na loja.

## Por que existe um pacote iOS no Git

A exportação Xcode é feita no Windows com o Unity já instalado e licenciado. O GitHub recebe o projeto exportado, sem precisar executar/ativar o Editor Unity no Mac. A biblioteca nativa do motor ultrapassa o limite de tamanho de arquivo do GitHub; por isso a exportação é comprimida em partes de até 32 MiB em `ios/UnityExport/package/`, com hashes SHA-256. Esses arquivos são artefatos necessários para este fluxo e devem entrar no commit junto dos fontes.

A exportação solta continua em `space3d/Builds/iOSLibrary`, ignorada pelo Git. Não editar manualmente as partes. Não incluir licenças do Editor, chaves Apple ou certificados no pacote. A exportação pode aumentar o tamanho do repositório; somente é refeita quando os fontes/configurações Unity mudarem.

## Integração e ciclo de vida

`scripts/integrar-unity-ios.rb` configura a pasta Data como recurso do UnityFramework, o identificador `com.unity3d.framework`, a ponte Objective-C++, o link e a incorporação/assinatura do framework no app nativo.

O menu grava o destino solicitado e inicia o framework. `MobileAppEntry` consome o destino no Unity e abre a cidade, a primeira missão terrestre ou M1. O botão **Voltar ao app** descarrega o runtime Unity e restaura a janela nativa. O progresso dos jogos clássicos não é apagado; os perfis Unity usam suas próprias chaves.

## Validação

`python tests/unity_ios_package_test.py` verifica reconstrução em várias partes, diferenças CRLF/LF entre Windows e Mac, fontes desatualizados, corrupção e caminhos inseguros. O workflow também verifica os arquivos reais antes/depois da compilação.

A exportação no Windows não comprova compilação no Xcode, assinatura ou execução no iPhone. Essas etapas só são confirmadas pelo workflow e pelo aparelho. Testar as três entradas, rotação/inclinação, direção e disparo simultâneos, pausa, retorno ao app, nova abertura de outro modo, resgate e passagem para M1. Atualizar pelo TestFlight sem desinstalar para preservar os dados locais.

A correspondencia dos fontes usa caminhos canonicos e objetos normalizados pelo Git (`git-clean-v1`), incluindo fontes novos antes do staging e excluindo arquivos locais ignorados. O manifesto registra os hashes por arquivo; divergencias reais listam os arquivos alterados. A integridade das partes binarias continua sendo conferida com SHA-256.

## Inicializacao no aparelho

A ponte nativa mostra carregamento ate receber a confirmacao da interface Unity. A retomada da janela chama explicitamente pause(false). Erros gerenciados sao encaminhados a uma tela nativa com Copiar diagnostico, em vez de permanecer uma tela preta sem informacao. Um limite de 60 segundos mostra a ultima etapa recebida se a interface nao responder.

As fontes Inter e sua licenca acompanham o player em Resources/Fonts; os paineis criados em runtime nao dependem mais da fonte do Editor. As rotinas de interface usam GameScreen.SafeArea, com alternativa para a tela inteira quando o UIKit ainda retornar area vazia/invalida ou da orientacao anterior. O link.xml preserva os callbacks e modulos de interface usados por mundos criados em codigo.
