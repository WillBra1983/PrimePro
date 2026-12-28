# Trilha dos Primos

Atividade independente do Jogo dos Primos existente. Corrida Prima e Resgate
Espacial foram retirados dos menus Android/iOS, com os arquivos preservados.

## Regras definidas com o usuário

1. Arrastar acumula apenas peças iguais ao valor original, encostadas pela
   lateral, acima ou abaixo. Sem diagonais, saltos, espaços vazios ou repetição
   da mesma peça. Voltar ao penúltimo quadrado desfaz o último trecho.
2. Ao passar por seis peças de 4, a soma cresce 4, 8, 12, 16, 20, 24.
   As peças continuam precisando valer 4 durante todo esse arrasto. Ao soltar,
   elas viram uma peça de 24; essa operação não pontua.
3. Para tentar formar um primo, tocar em uma peça e depois em outra. Essa
   operação pode usar peças distantes e números diferentes, inclusive negativos.
4. As duas peças da tentativa desaparecem. Se a soma for prima, o jogador
   ganha o valor do primo em pontos e vê um raio. Se não for prima, perde as
   duas peças, sem novos pontos. A pontuação já obtida permanece.
5. Exemplos: 24 + 7 = 31 (31 pontos), 6 + (−1) = 5 (5 pontos),
   24 + 9 = 33 (perde as peças, sem pontos). Não fica uma peça de 33.

## Prática e orientação

Quadro 4×5 que usa o espaço disponível da tela, sem rolagem da partida.
As 20 posições são preenchidas, e novas peças caem após as jogadas para
completá-las. Uma fila mostra as próximas três.
O início permite experimentar o arrasto de seis peças de 4 e combinar 24 com 7.
Há peças pares, ímpares e negativas. A faixa de valores cresce a cada cinco
primos formados. Uma soma ímpar não é necessariamente prima; o feedback mostra
uma fatoração simples quando possível. Inteiros menores que 2 não são primos.

Sem cronômetro, derrota por tempo, meta que encerre a sessão ou itens pagos.
Desfazer recupera a última jogada (inclusive valores e sequência de reposição).
Misturar reorganiza sem substituir valores ou alterar pontos. Dica seleciona
uma possibilidade de primo, quando disponível. Novo quadro pede confirmação,
zera a sessão e conserva o recorde. Quadro, fila, pontuação e recorde são salvos
localmente. O histórico recente mostra os cálculos da sessão.

## Implementação e validação

Regras e reposição compartilhadas em `app/src/main/cpp/ppf_chain.inc`, incluído
pelo núcleo `ppf_match.cpp`. Android: `PrimeChainView.java`, componentes nativos
e Canvas para peças, trilha e efeitos. iOS: `PrimeChainView` e sua sessão em
`PrimeMatchView.swift`, já listado pelo projeto Xcode. Os efeitos sonoros leves
do app são reutilizados. Não há novos áudios de voz nem serviço de rede.

Valores e pontos são inteiros de 64 bits. Há limite explícito de magnitude
de 1 trilhão para cada peça/resultado; excedê-lo rejeita a jogada sem perdas.
Zero é representado separadamente de um espaço vazio. O estado salvo é
validado antes de ser aceito; uma gravação inválida não derruba o aplicativo.

`tests/prime_chain_test.cpp` cobre adjacência, igualdade original, repetição,
seis peças de 4, soma com negativo, resultado primo, perda por soma não prima,
zero, limite numérico, desfazer e restauração. Foi incluído no workflow e no
script completo de compilação/commit, junto dos novos arquivos obrigatórios.

O iOS precisa de compilação Xcode e teste no aparelho; não há Xcode no Windows.
Ainda é necessário avaliar conforto do arrasto e legibilidade em telas pequenas.
Não foram gerados ou enviados pacotes nesta alteração.

## Contrato de persistência

Snapshot de 64 int64: 0 versão; 1 máscara de ocupação; 2 pontos; 3 primos;
4 faixa; 5 jogadas; 6 gerador aleatório; 7–9 operandos/resultado;
10 operação (1 acúmulo, 2 primo, 3 não primo); 11 pode desfazer;
12 primos até a próxima faixa; 16–35 valores; 40–42 fila;
44–45 índices de uma dica ou −1. A ocupação nunca depende do valor ser zero.


## Correções de 9 de dezembro de 2026

A tela do Jogo dos Primos original estava acessando `board[row][col]` antes
que o `onAppear` criasse o tabuleiro. Agora o desenho aguarda uma matriz
completa; durante a inicialização é mostrada uma indicação de carregamento.
Essa correção precisa ser confirmada no aparelho iOS, pois não há Xcode aqui.

A reposição da Trilha usava apenas os bits baixos de um gerador linear e
mantinha somente 12 espaços ocupados. A combinação podia concentrar a fila
em algumas colunas. Agora a escolha usa bits altos, prioriza as colunas
mais baixas e preenche todas as 20 posições. Partidas antigas são compactadas
e completadas ao carregar, sem descartar os valores ocupados ou os pontos.
Um teste de 2.000 jogadas, com desfazer e misturar, verifica a ausência de
colunas vazias. Também há um caso de migração de um quadro com buracos internos.

Android e iOS usam uma tela dedicada; o quadro cresce no espaço restante e
as células ajustam altura e largura ao aparelho. Histórico, instruções, som
e reinício ficam nas opções; desfazer, dica e misturar permanecem acessíveis.


### Tela simplificada

Durante a partida ficam apenas a pontuação, o botão de som e o acesso aos
detalhes. O tabuleiro ocupa o restante da tela. Recorde, primos formados,
faixa, próximas peças, mensagens, histórico, ajuda, desfazer, dica, misturar,
reiniciar e voltar ao menu foram concentrados no painel de detalhes, que
abre sobre o jogo. Fechá-lo mantém o quadro e a partida como estavam.

Após cada tentativa de formar um primo, um aviso não interativo aparece sobre o quadro por 2,2
segundos, mostrando a conta e o resultado. Tentativas exibem “Primo” com os
pontos ou “Composto” sem pontos; valores menores que 2 exibem “Não é primo”.
O arrasto de iguais mostra o acumulado somente na própria peça, sem aviso
extra. Uma nova tentativa substitui o aviso anterior e reinicia sua duração,
sem bloquear o toque nem reservar área da tela.
