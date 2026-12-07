# Jogos Unity retirados do aplicativo

Os acessos à campanha Unity foram retirados dos menus Android e iOS. As builds do aplicativo não incluem mais a biblioteca Android nem o UnityFramework no fluxo iOS. O script compilar-e-atualizar.ps1 não exporta Unity automaticamente.

Por decisão do usuário, todos os arquivos dos jogos continuam preservados: o projeto space3d, os modelos, cenas, scripts, testes, documentação e o pacote anterior em ios/UnityExport. Eles não foram apagados. Os scripts específicos de exportação também permanecem, mas não fazem parte da compilação normal do app.

Corrida Prima, Resgate Espacial e Jogo dos Primos nativos continuam no aplicativo. O restante das ferramentas de números primos permanece.

Nenhum commit, envio ou pacote de distribuição foi executado nesta retirada. A mudança será refletida nos aparelhos apenas quando uma nova versão do app for compilada e instalada.
