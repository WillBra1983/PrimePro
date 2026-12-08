# Resgate Espacial — campanha arcade 2D

## Direção

Substitui a apresentação anterior do Resgate Espacial no app nativo Android e
iOS. Não usa Unity, não altera a Corrida Prima nem o Jogo dos Primos.
Referência estudada: [Raiden, apresentação oficial da HAMSTER](https://www.arcadearchives.com/en/title/aca-163/),
especialmente variedade de fases e melhorias de armas. Arte, código, nomes,
formações e missões desta implementação são próprios; nenhum sprite, música
ou fase dos jogos comerciais foi copiado.

## Campanha inicial implementada

| Missão | Cenário | Chefe |
|---|---|---|
| Costa Esmeralda | Litoral, ilhas, estrada e nuvens | Leques de projéteis |
| Cidade sitiada | Quarteirões e ruas | Rajadas apontadas à posição da nave |
| Estação orbital | Estrelas, estruturas e planeta que passa pelo cenário | Leques oscilantes |

Cada percurso dura 150 segundos de tempo efetivamente jogado antes do chefe.
A missão termina ao destruir os três módulos dele ou esgotar as três vidas;
atingir uma pontuação nunca encerra a fase. Os testes com piloto automático
terminaram as missões em aproximadamente 161, 169 e 181 segundos. Isso não
substitui medir dificuldade e diversão com jogadores reais.

## Controles e leitura do jogo

- Tela vertical; arrasto relativo em qualquer área livre, sem salto da nave ao tocar.
- Tiro automático. Leque, laser e mísseis trocados nos botões inferiores.
- Três pulsos por missão: removem projéteis e causam dano nos inimigos.
- Pilotar e usar um botão com o segundo dedo é permitido.
- Escudo absorve impactos antes do casco. Perder o casco consome uma vida;
  reaparição tem proteção temporária e perde só um nível de arma.
- Itens: ↑ aumenta arma (máximo 4); S recupera escudo; + repara casco.
- Cápsulas numeradas não são destruídas pelos tiros. Resgatar primos dá pontos
  e escudo; compostos são registrados sem tirar vida ou pontos.
- Avisos explicam a coleta. O resultado mostra pontos, inimigos abatidos,
  acertos de primos, compostos coletados e recorde local.
- Pausa e saída ao segundo plano congelam a simulação. Continuar é explícito.
- Vitória abre a próxima missão. Rejogar e escolher missão ficam no resultado.

As instruções são exibidas antes de iniciar e na pausa. O tutorial compartilhado
também foi atualizado; não há inclinação, cabine, mira separada ou 52 fases
nesta campanha inicial. Os antigos dados de progresso permanecem em outro
espaço de preferências e não desbloqueiam acidentalmente a campanha nova.

## Arte e desempenho

Sprites e cenários originais em `shared/arcade/shooter`, criados por
`scripts/generate_shooter_art.py` (Pillow). Há quatro naves, módulos de chefe,
três cenários e nuvens. Os dois apps carregam os mesmos PNGs. A pasta arcade
já é incluída no Android por sourceSets e no Xcode como recurso de pasta.
Há desenho vetorial de reserva caso um PNG não seja encontrado.

A simulação é C++ compartilhada, com passo fixo de 1/60 s, até 256 entidades,
sem alocações por quadro. Retoma sem avançar o tempo gasto em segundo plano.
Android desenha com Canvas; iOS com Core Graphics/UIKit e CADisplayLink.
Não há 3D, rede, downloads nem biblioteca de jogos adicional.

## Validação

`tests/shooter_campaign_test.cpp` cobre início parado, limites de movimento,
abertura sem inimigos, pausa, inventário, armas, reinício, bloqueio de avanço,
equivalência de 30/60 Hz, coleta certa/errada e vitória nas três missões com um
piloto de teste que respeita colisões e vidas. O teste foi incluído no workflow
iOS, mas este trabalho não executa o workflow nem envia pacotes.

No Windows:

```powershell
& C:/msys64/mingw64/bin/g++.exe -std=c++17 -O1 tests/shooter_campaign_test.cpp app/src/main/cpp/ppf_arcade.cpp app/src/main/cpp/ppf_prime_cards.cpp -o build/shooter_campaign_test.exe
if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar o teste' }
& ./build/shooter_campaign_test.exe
if ($LASTEXITCODE -ne 0) { throw 'Falha no teste da campanha' }
```

Ainda é necessário jogar em Android e iPhone para avaliar precisão do arrasto,
legibilidade, som, desempenho e dificuldade. A tela Swift não pode ser
compilada com Xcode neste computador Windows. A prévia da arte não é uma
captura de execução no aparelho. Não foram gerados APK, AAB ou pacote iOS.

## Contrato do snapshot C

Coordenadas lógicas 360×640, Y para baixo. Cabeçalho com 64 floats:
0 estado (0 instruções, 1 jogo, 2 pausa, 3 vitória, 4 derrota); 1 missão;
2 segundos; 3–4 nave XY; 5 pontos; 6 vidas; 7 escudo; 8 casco;
9 arma; 10 nível; 11 pulsos; 12 abates; 13 acertos; 14 erros;
15 chefe iniciado; 16–17 vida atual/total do chefe; 18 proteção;
19 duração do pulso; 20 entidades; 21–22 evento/serial para som;
23 quantidade de números coletados; 24–26 aviso/duração/valor;
32–55 números coletados (positivo = primo, negativo = composto).

Cada entidade tem oito floats: tipo, X, Y, raio, vida, vida máxima,
variante e número. Tipos: 1 inimigo, 2 tiro aliado, 3 tiro inimigo,
4 cápsula numerada, 5 melhoria, 6 explosão, 7 módulo de chefe.
