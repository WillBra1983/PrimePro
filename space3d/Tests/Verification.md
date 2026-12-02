# Verificação do prólogo terrestre — 01/12/2026

## Retorno após passar da entrada

A missão não termina quando o carro passa do prédio ou para depois da vaga. O odômetro continua avançando; o traçado físico possui duas curvas de retorno de raio 20 m e uma via paralela que reconduz à mesma entrada. As curvas seguem o corredor com limite assistido. Integridade, pontuação, eliminações, tempo e estado da perseguição continuam durante a volta. Não há teletransporte ao começo da fase.

Teste integrado: cenário controlado iniciado depois da entrada, com 83% de integridade, 211 pontos e três eliminações. O carro percorreu o retorno, voltou à aproximação e estacionou. Terminou com a mesma integridade e eliminações, somando apenas os 249 pontos da vitória: total 460. Odômetro final 3.115,729 m para destino a 1.800 m. Os testes isolados verificam continuidade nas junções, nova volta quando necessário e rejeição do estacionamento na via paralela.

## Placas maiores e baixa resolução

Painéis de 28 × 6,6 m, comparados aos 11 × 2,65 m anteriores. Nome curto em maiúsculas e negrito, letra principal quatro vezes maior, seta ampliada e avisos a 900, 600, 300 e 150 m. Retorno também sinalizado fisicamente. A inspeção encontrou textos de painéis distantes aparecendo sobre os próximos; foi adicionado um material de letras que respeita a profundidade. O resultado final foi recapturado e inspecionado.

`Signs-640.png` é uma captura real em 640 × 360. Mostra a placa de saída a aproximadamente 90 m da câmera. A inspeção estática confirma o aumento e o contraste; leitura em movimento, no tamanho físico do celular, ainda precisa de teste humano no aparelho. A captura não comprova essa avaliação de velocidade.

## Trecho piloto visual e controle de escopo

Somente um quarteirão de 140 m da primeira operação recebeu a amostra de palmeiras com folíolos, vitrines recuadas, galeria e bancos. Capturas `Street-Sample-640.png` e `Earth-01.png`. O retrovisor passou a ser renderizado depois da atualização dos trechos da rua, corrigindo a imagem incompleta após reposicionar a câmera na verificação.

Não houve nova geração de imagens por IA, compra ou download de pacotes para esta rodada. Foram reutilizados os materiais existentes. A amostra continua abaixo do fotorrealismo das referências e não foi espalhada para o restante da campanha. Ela é o ponto de avaliação visual antes de ampliar o trabalho.

## Ambiente e execução

Código atual compilado: 39 arquivos C#. `Tests/verify.ps1` passou: objetivos terrestres, aceleração/frenagem, marchas, colisões, acesso ao prédio, bônus, narrativa, progresso e os testes espaciais existentes de campanha, mira, tiro automático e radar.

Teste integrado executado no Unity 6000.3.29f1, Windows/DX11, em cópia isolada do projeto. Último registro: `return-verified.log`, término com código 0. Resultados resumidos preservados em `Builds/EarthVerification/results.txt`. Foram corrigidas incompatibilidades das APIs de reflexão entre Unity 2021 e Unity 6 durante a validação. O projeto aberto do usuário não foi encerrado pelo teste.

## Direção visual e cidade

As imagens enviadas pelo usuário orientaram materiais, composição urbana e sinalização. Um atlas original de quatro fachadas foi gerado com a ferramenta integrada de imagens e aplicado aos prédios reais do cenário. [Arquivo, origem e prompt](../Assets/Resources/Urban/README.md). Capturas comerciais consultadas não foram incorporadas como cenário.

Materiais com iluminação física, sol, sombras, reflexo ambiente e detalhe de asfalto. Variação entre prédios de vidro e pedra, com comércio no embasamento. Faixas separadoras alinhadas entre as linhas do tráfego. O interior continua em primeira pessoa.

As capturas reais do Unity foram abertas e inspecionadas. A inspeção identificou um pilar de viaduto obstruindo a alça de entrada; o trecho final passou a ser construído sem esse obstáculo. A nova captura confirma o acesso livre. O tamanho das letras nas placas foi ampliado após inspeção. Uma experiência de nuvens no céu foi retirada por apresentar resultado visual inadequado; não faz parte da versão final.

A cidade ainda usa geometria modular e modelos procedurais. Não atingiu o fotorrealismo das imagens de referência. Vegetação, veículos, interiores e personagens precisam de modelos e acabamento de produção. O ambiente aéreo continua especialmente simplificado.

## Sinalização e chegada

Placas verdes físicas a 900, 600, 300 e 150 metros, com nome do destino e seta. Alça pavimentada com bordas, pátio fora da avenida, edifício de recepção, marquise e vaga. Parar na avenida principal não encerra a missão.

Os testes isolados rejeitam chegada com perseguição ativa ou fora do estacionamento. As duas rotas integradas foram concluídas com perseguição resolvida, frenagem e parada dentro do pátio, seguida pela cena no interior do prédio. Há uma verificação adicional de que a vitória ocorreu fora da avenida. A chegada exige menos de 1,4 m/s e freio mantido por 1,2 segundo.

## Perseguição, colisão e bônus

Teste dianteiro: integridade 75,77499, separação 4,65 m e velocidade limitada a 8 m/s. Teste traseiro: integridade 88, separação −4,65 m e carro parado. O tráfego continua presente depois da colisão.

Teste de ataque: integridade 82, um perseguidor eliminado pelo contra-ataque aliado e perseguição encerrada após o intervalo de segurança. Ícaro e Noa são aliados controlados pelo jogo; não há cooperação online.

As etapas de carro não criam a coleção de módulos flutuantes. Os módulos azuis também foram retirados dos tetos dos carros civis. A identificação luminosa da escolta permanece. Ultrapassagens próximas, sem contato, rendem 31 pontos; a cada três, quatro segundos de proteção contra disparos e recarga da cobertura. Despistar perseguidores rende 127 pontos.

Os testes rejeitam bônus por colisão e passagem distante, verificam o vencimento da proteção e confirmam no componente de jogo que ela absorve disparos, mantendo o dano de colisões físicas.

## Interface e história

Durante a condução terrestre, foram retiradas caixas de objetivos, distância, destino e comunicações do HUD padrão. Velocidade, marcha e integridade aparecem nos instrumentos do carro; uma lâmpada âmbar indica proteção temporária. Pedais ficam disponíveis no celular. As legendas de rádio são opcionais na pausa e começam desativadas.

Os seis capítulos mantêm introdução e encerramento. O briefing da primeira operação explica placas, pátio e bônus. As cenas têm interlocutor, revelação progressiva e continuação/pulo. Não há dublagem, caminhada livre no prédio ou personagens de produção.

As capturas do verificador incluem a câmera e os instrumentos 3D, sem os menus e controles desenhados pelo OnGUI. Legibilidade final, toques, formatos de tela e sensores ainda precisam de validação manual em aparelhos. O ajuste de zoom da GameView permanece disponível no menu Prime War.

## Rotas completas da versão final

| Operação | Integridade | Telemetria coletada | Inimigos derrotados |
| --- | ---: | ---: | ---: |
| Terra 01 | 91 | 0 | 3 |
| Terra 02 | 82 | 0 | 4 |
| Terra 03 | 100 | 6 | 14 |
| Terra 04 | 100 | 7 | 15 |
| Terra 05 | 100 | 7 | 22 |
| Terra 06 | 100 | 7 | 23 |

Não foram injetadas vitórias nas rotas. O piloto automático controla direção, acelerador, freio, cobertura e ataque; não possui dono de perfil e não grava o progresso do jogador.

Capturas em `Builds/EarthVerification`: Earth-01 a Earth-06, Road-Attack, SafeHouse-01/02, Road-Access com 550, 350, 240, 200, 100 e 10 metros restantes, Return-Drive, Signs-640 e Street-Sample-640.

## Desempenho e plataformas

Geometria do tráfego e da escolta combinada por material, além dos trechos urbanos. Atlas limitado a 1024 px, com mipmaps, BC7 no computador e ASTC 6×6 no Android/iOS; não legível pela CPU. Reflexo de céu compacto em 32 px. Retrovisor de 256×96 a até dez atualizações por segundo. Sombras reduzidas em aparelhos identificados como mais limitados. Iluminação, reflexos e qualidade anteriores são restaurados ao sair das operações.

Essas medidas não substituem medição de FPS, memória, temperatura e bateria. Não houve build, teste de toque/inclinação ou execução em Android/iOS nesta rodada. Os shaders foram validados no DX11; Metal/Vulkan e compatibilidade dos aparelhos permanecem pendentes. O aplicativo nativo não foi modificado.

## Preservação

Campanha espacial M1–M52 e perfis separados mantidos. Backup anterior confirmado por SHA256: `2eb6db257df411b462a4144c5297db5b6120a589f7ec2910c590af3184c91bd9`, arquivo `Archives/space-before-earth-20261201-011917.zip`. Alterações e exclusões alheias ao projeto Unity não foram modificadas.
