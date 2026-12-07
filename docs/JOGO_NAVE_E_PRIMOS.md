# Voo, combate e identificação de primos

## Objetivo da missão

1. Interceptar os batedores.
2. Avançar pelo corredor, destruir obstáculos e enfrentar duas ou três ondas de reforços.
3. Derrubar o comandante, eliminando suas escoltas quando houver escudo.
4. Recuperar a quantidade exigida de núcleos primos e alcançar a saída.

Os sinais numerados fazem parte do cenário. Todos têm a mesma apresentação: a cor não revela a resposta. Para recuperar um sinal, o jogador mira e dispara TIRO/Espaço ou PULSO. Um número primo dá 75 pontos e recuperação de escudo; um composto tira 25 pontos e mostra uma fatoração. Não há tela de perguntas que suspenda o voo. O tiro automático combate as naves, mas seus projéteis não respondem aos sinais. Os disparos manuais continuam sendo responsabilidade do jogador, inclusive se atingirem um composto durante o combate.

A abertura usa três primos como objetivo mínimo. Nas fases posteriores, o mínimo aumenta para quatro. Há mais primos disponíveis do que o mínimo para permitir exploração, recuperação de erros e busca da melhor medalha. Três estrelas exigem pelo menos seis primos e nenhum composto atingido; uma vitória com até um erro dá duas, e as demais vitórias dão uma. A melhor medalha fica registrada por fase.

O resultado final contém um relatório com números recuperados corretamente, compostos atingidos (com fatoração), primos deixados para trás e precisão dos disparos de identificação. O relatório da última partida fica salvo no perfil. Números apenas coletados como carga de combate não entram como identificação correta.

## Voo físico em escala de jogo

A Terra, a Lua e Ares têm posições fixas no mundo e colisores esféricos. São modelos em escala de jogo, para que o jogador possa aproximar-se, passar ao lado, deixá-los para trás ou colidir em intervalos perceptíveis. Não são imagens ligadas à câmera. Somente o fundo de estrelas acompanha o observador, como um céu distante. Origem flutuante desloca todos os corpos e a nave igualmente quando necessário, preservando distâncias.

WASD/inclinação controla a nave. +/− controla a potência; FREIO/X reduz velocidade; IMPULSO/B acelera. DESTINO escolhe Terra, Lua ou Ares e APROXIMAR oferece navegação assistida com parada antes da superfície. No voo manual, avançar contra a superfície causa impacto, perda de escudo/casco e rebote. A aproximação assistida não resolve os desafios dos primos.

ROTA é uma assistência opcional para o percurso e SEGUIR acompanha um inimigo. Mover a direção ou frear cancela a assistência. A missão exige confronto e identificação, não somente percorrer uma distância. Os rastros decorativos foram reduzidos e aparecem apenas em alta velocidade; os postes azuis do corredor foram removidos.

## Validação

`PrimePro.Space3D.FreeFlightVerification.Run` isola voo, colisão, projéteis e regras matemáticas no motor do Unity. Mede aproximação física, movimento da câmera e a passagem da Terra para trás da nave; verifica disparos reais contra obstáculos e naves, ondas, identificação intencional, bloqueio do tiro automático e relatório persistente. Gera capturas antes/depois da aproximação.

`PrimePro.Space3D.FreeFlightVerification.RunThenPlay` acrescenta uma partida real em Play Mode. O piloto de teste envia apenas os eixos de direção, potência e disparo. Não altera posição/rotação da nave e não usa invencibilidade. As escolhas numéricas desse piloto pertencem somente à ferramenta do Editor; não fazem parte do controle automático do jogo.

Os resultados e capturas ficam em Builds/FreeFlightVerification e Builds/FlightPlayVerification. Esta etapa não gera nem atualiza pacotes iOS.

## Resultado desta validação

Os testes isolados passaram para aproximação e colisão com Terra, Lua e Ares, passagem da Terra para trás da nave, destruição de obstáculos e naves por projéteis, retorno de fogo inimigo, todas as ondas e persistência do relatório/medalhas. Acertar 13, 17 e 19 e errar 15 produziu o relatório esperado, incluindo 15 = 3 × 5.

M1 foi concluída também em Play Mode com um piloto que fornece apenas eixos, potência e disparo, sem alterar posição/rotação ou ativar invencibilidade: cerca de 56 segundos de simulação, quatro primos recuperados, um composto atingido e quatro primos não recuperados. O teste comprova o funcionamento integrado; diversão, dificuldade nas fases posteriores e controles físicos do celular ainda precisam de avaliação jogando. A captura de tela completa por ScreenCapture não gerou arquivo no Editor em batch mode; as imagens disponíveis são capturas da câmera do jogo. O relatório JSON foi verificado e salvo.

Os valores mudam com as fases: são gerados primos e compostos adequados ao estágio, mantendo os primeiros números simples na abertura. O comando Sinal seguinte permite localizar outro candidato, sem indicar a resposta.
