# Prime War: Mersenne Security

Abra a pasta `space3d` no Unity 6000.3.29f1 e a cena `Assets/Manhattan/ManhattanDrive.unity`. Em **Play**, a **Operação Manhattan** apresenta a cidade, o combate terrestre contra duas ondas e um comandante, o resgate por nave e a passagem para **M1**, a primeira fase espacial. Consulte [o guia da cidade e campanha](Assets/Manhattan/README.md) para controles e builds. O menu **Prime War > Manhattan > Compilar campanha completa Windows** inclui as duas cenas.

A **Central da campanha**, disponível pela pausa da cidade e pela cena `SectorEntry`, preserva as seis operações terrestres anteriores e o acesso às fases **M1–M52**. O aplicativo publicado ainda não incorpora este módulo Unity; esta entrega não publica nas lojas. Os controles abaixo são os das naves.

| Entrada | Ação |
| --- | --- |
| Setas ou WASD | Girar a nave nos eixos horizontal e vertical |
| Shift / Ctrl esquerdo | Aumentar / reduzir a potência |
| Q / E | Rolar sobre o eixo da nave |
| B / X | Impulso / freio |
| Espaço | Disparar |
| Botão direito do mouse / toque no para-brisa | Ajustar a mira manual |
| M / F | Alternar mira automática / tiro automático |
| G | Disparar pulso de energia |
| O | Ativar/desativar assistência orbital |
| T | Perseguir o contato do radar ou voltar ao voo manual |
| R | Repetir após o fim do confronto |
| Esc | Pausar ou continuar |
| Inclinação (celular) | Pilotar; **Calibrar** redefine a posição neutra |
| Área inferior esquerda (celular) | Controle alternativo por toque |

As teclas de voo ficam na própria cabine. Clique ou toque para acioná-las; a tecla afunda, e os indicadores acendem enquanto a função estiver ativa. O indicador âmbar sinaliza a recarga do pulso ou o resfriamento do canhão. O teclado continua funcionando; os menus de pausa e de missões permanecem separados.

Os instrumentos da cabine mostram velocidade, distância percorrida, casco, escudo, energia e temperatura do canhão. O céu distante permanece no lugar durante o voo em linha reta; a poeira próxima cruza o para-brisa conforme o deslocamento da nave. O ajuste de movimento reduzido desliga a poeira.

A operação da mira não gira a nave. Com a assistência ligada, ela procura um alvo diante da cabine, com alcance e cone de aquisição limitados. Sem assistência, o jogador pode deslocar a mira dentro de um cone de 16°. O tiro automático dispara mesmo sem alvo travado: segue a mira manual ou a direção da nave enquanto a assistência procura um alvo. Se o canhão superaquecer, o modo continua ligado e dispara novamente após o resfriamento. Rochas bloqueiam projéteis.

O radar é relativo à sua nave, exibida no centro e apontada para a parte superior. A seta indica o eixo de manobra mais curto, e os graus mostram a correção entre o nariz da nave e a posição atual do alvo. Em **0°**, o nariz está alinhado ao alvo; o ponto de interceptação da mira ainda pode ser diferente. O painel também mostra a distância.

A tecla **SEGUIR** mantém o contato selecionado mesmo fora da tela e usa a propulsão para se aproximar de um ponto atrás dele. Não liga mira nem canhão. Pilotar, frear ou desligar a tecla devolve o controle manual. O voo manual também tem velocidade suficiente para alcançar interceptadores em fuga.

O planeta pode ser contornado em voo livre. O botão **Órbita** ajuda na aproximação, mantém altitude e conta a volta apenas depois que a nave entra na trajetória. Pilotar ou frear devolve o controle manual. Asteroides e destroços podem ser destruídos por tiros ou pelo pulso; os maiores resistem a mais impactos. Planetas, anéis, luas e estações continuam sólidos.

## Campanha

- M1 a M51 mais M52 como missão bônus. A M51 se passa na Terra. A vitória contra o comandante libera a fase seguinte; a pontuação é um recorde separado.
- Cada setor tem patrulhas. Nas fases seguintes, a escolta protege o comandante. Os oponentes fazem passagens de ataque, se afastam antes de retornar e abrem curvas com velocidade limitada. Também desviam de projéteis previstos, evitam obstáculos e atacam apenas se estiverem apontados para o alvo.
- As naves de comando têm casco segmentado, propulsores, ponte com vidro semitransparente e tripulantes em 3D nos postos. A proa e a popa têm superfícies de colisão próprias.
- Os setores variam em visibilidade, reforços e padrões do comandante. Perseguidores, interceptadores e guardiões têm movimentos e silhuetas diferentes.
- Cada setor tem três balizas opcionais. Para registrar uma, passe a até 25 m, abaixo de 52 m/s, por tempo suficiente para o anel de progresso completar. O melhor resultado de exploração é salvo separadamente; não é necessário visitar balizas para avançar.
- Os primos restauram a proteção e aumentam a potência de tiro na missão. Bônus de arma, peças de casco e vidas reservas coletados seguem para a fase seguinte após uma vitória. Rejogar uma fase não reduz o melhor equipamento já salvo nem o recorde.
- Progresso, fase selecionada e equipamento são locais, em um perfil próprio. Pausar mantém a partida em memória; fechar e reabrir volta ao início da missão selecionada. Não há migração automática dos dados antigos.

O pulso usa 36% da mesma energia que alimenta a propulsão e tem recarga própria. O painel avisa sobre projéteis em rota de colisão. **Pausa → Ajustes** reúne sensibilidade, eixo vertical, voo assistido ou inercial, volume, HUD simples e movimento reduzido. As opções confirmadas ficam salvas.

## Arquitetura e migração

O jogo publicado usa Android Canvas e iOS SpriteKit, com uma projeção compartilhada no C++. A nova versão troca essa base por posições e velocidades 3D, câmera ligada a uma cabine modelada em 3D, colisões da Unity e simulação em passos fixos. Os corpos do setor mantêm suas posições independentemente da orientação do jogador; a esfera de estrelas distantes acompanha apenas a posição da câmera, não sua rotação.

## Créditos visuais

As texturas ficam em `Assets/Resources/Astro` e são carregadas sem conexão durante o jogo. As posições e escalas são adaptadas à campanha; não representam um mapa astronômico em escala.

- Terra: [Blue Marble Next Generation, dezembro de 2004](https://science.nasa.gov/earth/earth-observatory/blue-marble-next-generation/base-topography-bathymetry/) e [Black Marble 2016](https://science.nasa.gov/earth/earth-observatory/earth-at-night/maps/), NASA Earth Observatory. O mapa diurno anterior é mantido como alternativa.
- Nuvens da Terra: [Solar System Scope](https://www.solarsystemscope.com/textures/), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Convertidas para uma máscara de luminosidade.
- Lua: [Moon CGI Kit, NASA Scientific Visualization Studio](https://svs.gsfc.nasa.gov/4720/), dados da Lunar Reconnaissance Orbiter.
- Céu: [The Milky Way panorama](https://www.eso.org/public/images/eso0932a/), crédito **ESO/S. Brunier**, [CC BY 4.0](https://www.eso.org/public/copyright/), reamostrado para o jogo. O [Deep Star Maps](https://svs.gsfc.nasa.gov/4851/) da NASA permanece como alternativa.
- Marte: [Solar System Scope](https://www.solarsystemscope.com/textures/), mapa reamostrado em 4096 × 2048. [Imagem Viking processada pelo USGS](https://science.nasa.gov/3d-resources/mars/), NASA/JPL-Caltech, como alternativa.
- Júpiter: [mapa cilíndrico da Cassini, PIA07782](https://science.nasa.gov/photojournal/cassinis-best-maps-of-jupiter-cylindrical-map/), NASA/JPL/Space Science Institute. O mapa Voyager anterior é mantido como alternativa.
- Saturno: [Solar System Scope](https://www.solarsystemscope.com/textures/), representação ilustrativa; a [textura ilustrativa publicada pela NASA](https://science.nasa.gov/3d-resources/saturn/) é a alternativa. Os anéis são modelados no jogo com faixas de gelo e sombra calculada.
- Estação da região da Terra: [modelo da Estação Espacial Internacional (ISS B)](https://science.nasa.gov/3d-resources/international-space-station-iss-b/), NASA / Michael D. Carbajal. Adaptado com redução de polígonos e materiais próprios.

Os caças, comandantes e suas tripulações são criações ficcionais do jogo.

## Exportação

O projeto é aberto no Unity 6.3 LTS. As opções de exportação exigem o editor licenciado e os módulos da plataforma. A integração nativa em tela cheia deve exportar `unityLibrary` para Android e `UnityFramework` para iOS. Não há dependência desses módulos no app atual. A primeira validação visual desta configuração usa o renderizador integrado e o sistema de entrada clássico; migrar renderizador ou entrada antes da distribuição exige uma rodada própria de testes.

Antes de substituir a entrada atual, testar a integração entre jogo e app: entrada com missão e progresso; saída com resultado e inventário; pausa e retorno; migração idempotente das partidas antigas. Os jogos existentes, a matemática e os números de versão do app continuam inalterados.

## Verificação

No menu do editor, **Prime War → Verificar voo** roda as verificações de curva contínua, subida, antecipação e cobertura. Em Play, verifique visualmente se é possível dar uma volta completa, reencontrar o planeta e notar que rochas próximas passam mais rápido que os corpos distantes. Em aparelhos físicos, valide as duas orientações de paisagem, movimentos corretos nos dois eixos, toque simultâneo, faixa neutra e desempenho antes de migrar a campanha.

No Windows, `.\space3d\Tests\verify.ps1` usa as ferramentas do editor 2021 para verificar o código C# e rodar os testes isolados de campanha, controles e combate sem abrir o editor. Isso não testa gráficos, áudio, sensores, colisões dentro da Unity ou exportação.

## Revisão de pilotagem e mobile — 30/11/2026

Curvas simultâneas de arfagem e guinada agora integram uma única velocidade angular local. A verificação do editor compara um segundo com cem passos de 10 ms; rolagem continua como comando separado.

Leituras inválidas do giroscópio tentam o acelerômetro. Pausa e perda de foco limpam direção e comandos momentâneos; continuar recalibra o controle. Mira e tiro automáticos preservam a seleção do jogador.

A importação agora aplica BC7 no desktop e ASTC 6×6 no Android/iOS também aos mapas de 2K, preservando mipmaps e resolução. Requer reimportação e validação em aparelhos compatíveis com ASTC; não representa medição de memória ou FPS.

A compilação isolada verifica o C#, mas não executa as verificações do menu do editor. As novas verificações de curva combinada devem ser executadas em Prime War → Verificar voo.

## Estrelas pontuais — 01/12/2026

O panorama fotográfico agora recebe uma camada decorativa de 720 estrelas com núcleo e halo calculados no shader, sem textura adicional nem luzes individuais. Um único mesh contém 2.880 vértices e 1.440 triângulos. As cores e intensidades são estáveis por setor; não há cintilação artificial. Esta camada não representa um catálogo astronômico. Ela acompanha a translação do céu, preservando a orientação no espaço e a oclusão por planetas, naves e cabine.

Os renderizadores das teclas e lâmpadas são guardados na construção do painel, evitando 22 buscas de componentes a cada atualização. Não foi medido ganho de FPS em aparelho.

O verificador visual espacial executa as verificações de voo e inclui o shader StellarPoint. O erro anterior de sintaxe desse shader foi corrigido. O verificador terrestre também verifica sua importação; a intensidade das estrelas na cabine espacial ainda merece revisão específica em Play.

## Prime War: Mersenne Security — narrativa

Pausa → História e aliados apresenta a premissa, o prólogo terrestre, o capítulo atual e os contatos Lia (criptografia), Ícaro (pilotagem) e Noa (engenharia). A história começa na Terra e avança pela órbita, pela rede fragmentada, pelos mundos aliados e pelo retorno para defender o planeta. Ícaro participa do combate aéreo no prólogo; Lia e Noa se comunicam por texto.

M1, M2 e os demais nomes identificam núcleos da rede fictícia e as missões espaciais preservadas. O prólogo tem identificadores próprios (Terra 01–06), sem renumerar os índices M1–M52 já salvos. M1 é Órbita da Terra; M51 continua sendo o retorno à Terra. A Aliança Mersenne é a organização dos aliados. A guerra envolve roubo de chaves e comprometimento de sistemas; os primos não são apresentados como segredos por si mesmos.

## Prólogo terrestre jogável — 01/12/2026

- Terra 01: Chaves em trânsito — fuga com escolta até o Complexo Mersenne e encontro no interior.
- Terra 02: A ponte de saída — perseguição até o terminal portuário e preparação da evacuação aérea.
- Terra 03: Corredor de evacuação — avião, drones hostis e cobertura de Ícaro.
- Terra 04: O sinal sequestrado — voo, recuperação de telemetria e interceptação.
- Terra 05: Última defesa — caça e defesa do perímetro de lançamento.
- Terra 06: Ruptura orbital — nave de ascensão e ligação com a M1 espacial.

No prólogo, WASD/setas controlam deslocamento lateral e altitude (nos voos). Shift aumenta a potência, X reduz, Espaço dispara, F alterna o tiro automático, M alterna a mira assistida e C recalibra. No celular, use inclinação ou a região inferior esquerda; potência, mira e tiro automático também têm controles em tela. Escape pausa. O voo do prólogo segue corredores de missão, com deslocamento lateral e vertical; o voo espacial continua livre em 3D.

Nos voos, módulos de telemetria rendem 31 pontos e reparam cinco pontos de integridade; os drones derrotados rendem 127. As etapas de carro não têm módulos flutuantes. Cada rota exige distância completa e os objetivos indicados. Ao perder o veículo ou terminar sem os objetivos, a missão deve ser repetida. Pontuação não substitui os objetivos. Os recordes não diminuem ao rejogar. Ícaro acompanha os trechos aéreos e atira no alvo acompanhado quando o jogador dispara. Lia e Noa participam por briefings e comunicações.

O progresso terrestre usa `ppf.primewar.earth.v1`, separado do perfil espacial `ppf.space3d.campaign.v1`. As operações do prólogo não renumeram M1–M52 nem convertem automaticamente os equipamentos anteriores. Ao terminar Terra 06, o botão de continuação abre a M1 pausada. Jogadores anteriores podem acessar diretamente a campanha espacial pela central. Fechar o jogo mantém a operação selecionada e os recordes, mas não retoma uma rota no meio.

Cópia local das fases anteriores: [Archives/README.md](Archives/README.md). Os cenários e veículos novos são modelos procedurais, com materiais próprios e iluminação simplificada. Esta é uma base jogável; não equivale a arte fotorrealista final. A estrada recicla trechos de cenário e os contatos/projéteis usam pools limitados. Os objetos estáticos são combinados por material durante a construção, sem criar luzes individuais.

**Prime War → Verificar e capturar prólogo terrestre**, fora do Play, verifica shaders, simula as rotas com piloto automático de teste e gera imagens de seis operações em `Builds/EarthVerification`. A verificação usa objetos temporários e restaura neblina, iluminação, reflexos, sombras e antialiasing; não grava vitórias no perfil do jogador. `Tests/verify.ps1` compila o C# e executa testes isolados de objetivos, danos, progressão e preservação de recordes, além dos testes espaciais existentes.

Ainda faltam arte final, personagens animados nas cenas terrestres, voo terrestre sem corredores, missões cooperativas, integração ao app nativo, builds e testes Android/iOS em aparelhos. Sensores, toques e desempenho mobile exigem validação física.

## Revisão da condução e da cidade — 01/12/2026

As etapas de carro usam câmera no assento do condutor, painel tridimensional, volante ligado à direção, instrumentos de velocidade, marcha e integridade. O modelo externo do veículo do jogador fica oculto nessa visão para não encobrir o para-brisa; os demais carros continuam visíveis.

O tráfego agora bloqueia pelos para-choques e pelas laterais. Colidir causa dano, reduz a velocidade até a do veículo à frente e mantém o outro carro na cena. A rota só avança pela velocidade permitida pelo contato. O acelerador em zero permite parar; veículos que chegam por trás também mantêm a separação. Não é uma simulação de deformação de carroceria.

A cidade recebeu fachadas com janelas e caixilhos, pavimentos, cornijas, coberturas recuadas, entradas comerciais, marquises, calçadas, meios-fios e postes. As fachadas compartilham um atlas original com quatro materiais fotográficos, mipmaps e repetição em coordenadas preparadas na geometria. O cenário continua ficcional e não é uma cidade fotogramétrica.

As comunicações agora seguem sequências próprias por operação e respondem ao primeiro módulo recuperado e aos impactos. O histórico fica em Pausa → Comunicações. Não há vozes gravadas nesta versão.

Os menus e controles foram centralizados na área segura. O controle por toque usa a mesma região do pad desenhado. O Editor ajusta o zoom da aba Game ao iniciar o Play; também há **Prime War → Ajustar prévia à janela (Fit)**. Um zoom de 1,3× corta a imagem da prévia, independentemente do layout renderizado no aparelho. A integração com esse controle interno do Editor é protegida por verificação de compatibilidade. Referência técnica: [código público da Unity para GameView](https://github.com/Unity-Technologies/UnityCsReference/blob/master/Editor/Mono/GameView/GameView.cs).

## Perseguição urbana e cenas de história — 01/12/2026

A condução toma como referência os pedais separados, o freio-motor e os limiares do câmbio automático do jogo nativo em `PrimeCockpitView.java` / `ppf_arcade.cpp`. A adaptação usa simulação C# própria na Unity; o jogo nativo não foi alterado. O carro começa parado: segure **W / seta para cima / Shift** ou o pedal **Acelerar**. Soltar produz desaceleração; **S / seta para baixo / X / Espaço** ou o pedal **Frear** aplicam frenagem independente. Freio tem prioridade sobre aceleração simultânea. Direção por A/D ou inclinação/toque; a resposta lateral depende da velocidade. O câmbio desta campanha é automático, de D1 a D5.

As duas operações de carro incluem perseguidores armados, escolta de Ícaro e Noa, disparos hostis, contra-ataque aliado, explosões e despiste por distância ou eliminação. **E / Pedir cobertura** reforça a escolta por sete segundos, com recarga de vinte. O retrovisor mostra uma câmera real da retaguarda, em 256×96 a até dez atualizações por segundo. Os aliados são personagens controlados pelo jogo; cooperação online entre jogadores humanos ainda não está implementada.

Completar a distância não encerra a operação de carro. Todas as ondas devem ter sido enfrentadas e a perseguição deve permanecer vazia por seis segundos. Depois é necessário sair da avenida pela alça sinalizada à direita e alinhar o veículo na vaga do pátio privado, a até dezoito metros do destino, reduzir para menos de 1,4 m/s e segurar o freio por 1,2 segundo. Passar do acesso não encerra a missão: a via de retorno leva a uma nova aproximação da mesma entrada, preservando integridade, pontuação e perseguição. Não há módulos flutuantes na rua: ultrapassagens próximas sem contato rendem 31 pontos. A cada três, há quatro segundos de proteção contra disparos e recarga da cobertura; colisões continuam causando dano. Despistar um perseguidor rende 127 pontos.

A cidade tem trechos próprios para o percurso, bairros com alturas distintas, torres recuadas, avenidas transversais, faixas de pedestres, semáforos e viadutos, além do complexo e do terminal de destino. A geometria estática é combinada por material e as partes usadas para construí-la são descartadas. A cidade é um cenário metropolitano ficcional estilizado; não é uma reprodução integral ou fotogramétrica de uma metrópole real. A condução segue o percurso da missão, sem exploração livre de todas as ruas.

Ao estacionar em segurança, a câmera faz a entrada cinematográfica no prédio. A equipe aparece no interior e o diálogo revela as informações da missão seguinte. Todos os capítulos têm introdução e encerramento com identificação do interlocutor, texto revelado progressivamente, continuação por botão / Enter / Espaço e opção de pular a cena. A vitória é salva antes do encerramento narrativo; fechar a cena não apaga o progresso. As falas são escritas, sem dublagem, e os personagens ainda usam modelos procedurais.

Capturas adicionais do verificador: `Road-Attack.png`, `SafeHouse-01.png` e `SafeHouse-02.png`. A verificação integrada exige perseguição resolvida, frenagem, parada no acesso e criação da cena interior, além de testar separadamente o dano por disparos inimigos e o contra-ataque dos aliados. As fases espaciais e o backup anterior permanecem preservados.


## Sinalização, materiais e redução do HUD — 01/12/2026

Placas verdes físicas a 900, 600, 300 e 150 metros orientam a entrada do complexo/terminal. O acesso tem pavimento, faixas e pátio próprio fora da avenida, além de marquise e vaga junto à recepção. Parar na rua principal não completa a missão. Na condução terrestre, distância, destino e caixas de objetivos saíram do HUD. Velocidade, marcha, integridade e proteção ficam no painel do veículo; pedais aparecem no celular. As legendas de rádio durante a condução são opcionais na pausa e começam desativadas. A história permanece nos briefings e nas cenas de chegada.

O acabamento usa iluminação com sol e sombras, resposta física de materiais, reflexo ambiente compacto e detalhe de asfalto. [Atlas e prompt de geração](Assets/Resources/Urban/README.md). Nenhuma captura de outro jogo foi aplicada como fundo de uma cena jogável. O atlas é importado até 1024 px e compartilhado por quatro materiais. O desempenho ainda precisa de medição em aparelhos; sombras e materiais mais complexos acrescentam custo de renderização.


## Retorno e trecho piloto — 01/12/2026

Passar da entrada não mostra derrota e não exige rejogar. Há duas curvas de retorno ligadas por uma via paralela, com pavimento, bordas e balizadores. O traçado reconduz o veículo à aproximação do prédio. O motorista continua controlando acelerador, freio e desvio lateral; as curvas seguem o corredor de condução com limite assistido. O estado da missão continua durante a volta e podem ser feitas novas voltas se necessário. O estacionamento mantém os requisitos de freio, baixa velocidade e perseguição resolvida.

Os painéis direcionais passaram de 11 × 2,65 m para 28 × 6,6 m, com nome curto em maiúsculas, letras maiores em negrito, seta maior e avisos antecipados. Textos das placas respeitam a profundidade: a mensagem de um painel distante não atravessa o painel próximo. Foram preparadas capturas em 640 × 360 para avaliar a legibilidade; leitura em movimento ainda merece teste do jogador no aparelho.

Apenas um trecho de 140 m da primeira operação recebeu a amostra de palmeiras com folíolos, vitrines recuadas, galeria e mobiliário urbano. Ele usa os materiais existentes e geometria nova, sem outra geração de imagens ou download de pacotes nesta rodada. O padrão visual não foi espalhado para as demais fases. Ainda não equivale ao fotorrealismo das referências.
