# Operação Manhattan → M1

Projeto Unity **6000.3.29f1**. A campanha começa em uma cidade fictícia inspirada em Manhattan, passa por um combate de carro contra sentinelas aéreas e termina com resgate por uma nave e entrada na primeira missão espacial existente, **M1**. As campanhas e os recordes anteriores continuam disponíveis.

## Abrir e jogar

1. No Unity Hub, abra a pasta `space3d` com a versão indicada.
2. Abra `Assets/Manhattan/ManhattanDrive.unity` ou use **Prime War > Manhattan > Abrir cena**.
3. Pressione Play. A cidade é gerada ao iniciar; a cena vazia e a mensagem “No cameras rendering” durante a edição são esperadas.
4. Escolha **Iniciar operação** ou **Explorar cidade**. Se a luta já tiver sido vencida, **Continuar resgate e seguir para M1** retoma a extração.

Pare o Play antes de atualizar scripts e inicie novamente para reconstruir a cidade com as alterações.

## Campanha terrestre

- Primeira onda: três sentinelas.
- Reforços: quatro sentinelas mais resistentes.
- Comandante: uma nave de ataque protegida por duas escoltas. Destrua as escoltas antes de atacar o comandante.
- A mira assistida prioriza alvos visíveis e escoltas vulneráveis. Prédios e veículos bloqueiam disparos.
- O canhão reutiliza o sistema de aquecimento das fases espaciais. Disparos e pulso gastam energia; energia e escudo se recuperam com o tempo.
- Caixas verdes reparam blindagem e escudo. Impactos laterais fortes também podem danificar o veículo durante o combate.
- Em caso de derrota, reinicie a operação ou volte à exploração. O botão Reiniciar repete a luta desde o início.
- O tráfego civil é retirado durante a operação. No modo livre, permanece ativo.

Após destruir os dez inimigos, siga a rota de extração até o **Riverside Park**, no quarteirão a leste da avenida de coordenada x = 80. A entrada com rampa fica em z = 40. A praça H fica em x = 120, z = 40. Espere a nave pousar, pare dentro da área azul e mantenha o carro parado por dois segundos. O jogador embarca, acompanha a subida e segue automaticamente para M1. O resgate pode ser pulado após o início do embarque; a luta e o trajeto até a extração não podem ser pulados.

M1 abre com os controles e instruções do sistema espacial existente. Os controles de nave são diferentes dos controles de carro; a tela da missão apresenta as opções de continuação. O progresso espacial desbloqueado e seus recordes não são apagados.

## Controles do carro e combate

| Entrada | Ação |
| --- | --- |
| W / seta cima | Acelerar |
| S / seta baixo | Freio de serviço |
| A/D ou setas | Esterçar |
| Espaço | Segurar freio de mão |
| R | Alternar D/R, com carro parado |
| N / P | Neutro / estacionamento |
| I / L | Motor / faróis |
| Q/E / F | Setas / pisca-alerta |
| H / V | Buzina / limpadores |
| B / Z / X | Olhar atrás / esquerda / direita |
| Ctrl | Segurar disparo |
| 1 / 2 / 3 | Canhão / duplo / dispersão |
| J | Pulso de energia |
| T | Alternar mira assistida |
| M | Alternar minimapa |

No computador, a interface começa sem botões virtuais: use teclado e o botão **MENU**. No celular, os controles essenciais ficam menores nas bordas inferiores, deixando o centro livre. Em **MENU > Carro**, ative ou desative **Botões na tela**, selecione D/R/N/P e ajuste motor, faróis, limpadores e freio de mão. **MENU > Combate / imagem** reúne mira assistida, tiro automático, mapa e qualidade. O modo Inclinação calibra o centro na posição atual do aparelho.

Os pedais e comandos mantidos têm resposta visual e aceitam múltiplos toques. O painel informa pausa, motor desligado, marcha neutra e freio de mão acionado. D/R/P só engatam abaixo de 0,6 m/s. A velocidade aproximada máxima é 108 km/h para frente e 20 km/h em ré. Ao perder foco ou suspender o aplicativo, os comandos mantidos são liberados; no celular, use Retomar.

A pausa oferece as páginas Jogo, Carro e Combate / imagem. Jogo reúne Retomar, Reiniciar, Explorar cidade, contrarrelógio, Central e Encerrar. Esc alterna pausa, exceto no contrarrelógio, onde cancela a tentativa. Durante o resgate, pausa e pular continuam disponíveis inclusive nas transições escuras. Durante a luta ficam apenas mira, objetivo curto, blindagem/escudo e avisos necessários; porcentagens dos pedais, lista de equipamentos e configurações não ocupam a pista. O mapa começa oculto e pode ser alternado com M ou pela pausa.

## Exploração e contrarrelógio

Explorar cidade mantém o carro e o trânsito sem combate. Use **Missão terrestre** para voltar à operação. O contrarrelógio opcional tem cinco pontos ordenados e um recorde próprio; G inicia/cancela e Esc cancela. Colisões laterais fortes acrescentam três segundos. Pausa suspende o relógio e Repor encerra a tentativa.

O minimapa mostra ruas, direção do carro, percurso, inimigos e área de extração conforme o modo. O mapa se recolhe em janelas menores que 680×480 para preservar os comandos. A extração usa orientação pelas ruas do grid; não é um navegador para destinos livres.

## Cidade, visual e limites

Mapa limitado a aproximadamente 580×580 metros (1,9 vez a área anterior), com sete avenidas, sete ruas, 49 cruzamentos, três praças abertas e um parque de extração. As praças têm pavimento nivelado e corredores de acesso sem meio-fio, para manobrar durante o combate. Fachadas com atlas original do projeto, lojas, marquises, cornijas, caixas d'água, calçadas, travessias, semáforos, postes, bancos, árvores geométricas, hidrantes, bueiros, entrada cenográfica de metrô e doze carros estacionados. Há dez veículos de trânsito no modo livre. Não há pedestres ou interiores de edifícios jogáveis.

O carro tem suspensão por quatro WheelColliders, rodas animadas, painel moldado em mesh contínuo, capela arredondada com mostradores e ponteiros, console embutido e volante com aro liso. O para-brisa tem curvatura, inclinação, transparência discreta, faixa superior e acabamento nas bordas; colunas e teto acompanham o vidro. Os elementos internos não usam os blocos altos do protótipo anterior. A revisão é de modelagem e apresentação; não altera o torque ou os parâmetros da suspensão. Há áudio sintetizado e retrovisor central por câmera. Espelhos laterais são decorativos. Os veículos externos usam três níveis de detalhe. A carroceria recebeu mais seções curvas e recortes de roda, teto arqueado, vidros inclinados, molduras, vincos de porta, aros de liga, projetores, assinatura vermelha traseira, saídas de escape e difusor. O carro do Corrida Prima é apenas referência de acabamento: nenhum arquivo desse jogo foi alterado. O transporte de resgate possui modelo procedural e cabine de embarque.

O cenário é ficcional e procedural; não é reconstrução geográfica nem fotorealismo AAA. A procedência do atlas existente está documentada em `Assets/Resources/Urban/README.md`. Nenhum asset comercial ou imagem de outro jogo foi incorporado nesta integração. Não há conjunto completo de texturas PBR, gravações profissionais de motor, vozes gravadas, iluminação baked, sistema de manutenção, combustível ou multijogador.

Mantido o renderizador **Built-in** existente. Os shaders próprios estão em Resources para serem incluídos nos builds. URP não foi instalado: migrar exigiria adaptar os shaders e verificar também as campanhas espaciais.

## Qualidade e dispositivos

- Econômico: alvo 30 FPS, sem sombras, retrovisor e fachos de farol; câmera a 240 m.
- Equilibrado: alvo 60 FPS, sombras a 45 m, MSAA 2× e retrovisor de 256×128 a 5 atualizações/s.
- Alto: alvo 60 FPS, sombras a 100 m, MSAA 4× e retrovisor a 10 atualizações/s.

Esses valores são metas, não medições em aparelhos. Geometria estática usa batching, veículos têm LOD e os efeitos de combate reutilizam pools limitados a 96 projéteis e 20 impactos. Há no máximo quatro inimigos vivos simultaneamente. O mapa inteiro permanece em memória; não há streaming de quarteirões. Ainda são necessários testes de desempenho, temperatura, memória, área segura e multitouch em Android/iOS reais.

A escolha inicial é Econômico em máquinas com menos de 6 GB de RAM ou menos de 1,5 GB de memória gráfica. O jogador pode alterar o perfil durante a sessão. O detalhe fino do asfalto é atenuado à distância para reduzir cintilação.

## Builds e cenas

As duas cenas necessárias estão em Build Settings: ManhattanDrive e SectorEntry. O menu **Prime War > Manhattan** oferece:

- **Compilar campanha completa Windows**: executável em `Builds/Manhattan/Windows/OperacaoManhattan.exe`.
- **Build Android APK**: Development Build, IL2CPP e ARM64 em `Builds/Manhattan/Android/Manhattan.apk`. Instale Android Build Support com SDK/NDK/OpenJDK pelo Hub.
- **Exportar iOS Xcode**: projeto em `Builds/Manhattan/iOS`. A compilação, assinatura e instalação final precisam de Mac, Xcode e credenciais próprias.
- **Configurar cenas da campanha**: inclui as duas cenas e preserva outras entradas já configuradas.
- **Capturar visão do motorista**: salva a câmera em `Tests/Manhattan-Driver.png`, sem a interface OnGUI.

Os comandos preservam as opções globais alteradas ao terminar. A exportação antiga de SectorBuild também inclui a cena da cidade e a Central oferece acesso à Operação Manhattan. Não há publicação em lojas nem configuração de pagamento ou assinatura de distribuição nesta entrega.

## Progresso e validação

A luta concluída e a pontuação terrestre usam chaves próprias `ppf.manhattan.campaign.cleared.v1` e `ppf.manhattan.campaign.score.v1`. O contrarrelógio usa `ppf.manhattan.trial.v1.best`. A passagem para M1 é uma intenção temporária consumida apenas na troca de cena, sem apagar as campanhas anteriores.

Testes independentes do Editor:

- `Tests/ManhattanCampaignSmoke.cs`: 18.210 verificações de ondas, dano/escudo, energia, derrota, retomada, resgate e caminhos entre todos os 49 cruzamentos.
- `Tests/ManhattanTrialSmoke.cs`: 17 verificações do percurso.
- `Tests/ManhattanDriveTrainSmoke.cs`: 28 verificações de câmbio.
- `Tests/ManhattanButtonSmoke.cs`: 10 verificações do estado dos comandos mantidos.

`PrimePro.Manhattan.ManhattanCampaignVerification.Begin` executa a integração em uma única sessão batch do Unity, com o Editor interativo fechado. Testa movimento e freios, combate com projéteis reais, rampa do parque, embarque, ascensão e entrada em M1. Os perfis de campanha são copiados e restaurados. Eventos, resultado e capturas ficam em `Builds/CampaignVerification`; a presença de código de teste não significa que a execução passou: consulte `result.txt`.

Para conferir manualmente: complete a luta, teste derrota/reinício e pausa, alcance a praça, acompanhe o resgate e confirme M1. Em Android/iOS, teste disparo e direção simultâneos, suspensão/retomada, rotação, recortes e pelo menos dez minutos de desempenho sustentado. Não abra editores simultâneos em máquinas com pouca memória.

### Armas e batalha urbana

Canhão concentra 25 de dano; duplo lança dois projéteis de 13; dispersão lança cinco de 6 em leque de 16 graus. Todos usam o mesmo orçamento de energia e cadência, além do aquecimento compartilhado com FlightWeapons das naves. O pulso mantém 110 de dano, custo de 36 e recarga de seis segundos. Troque em MENU > Combate / imagem > Arma, ou 1/2/3 no teclado. Mira assistida e tiro automático permanecem opcionais. Os pods no capô têm lentes de disparo animadas; drones receberam naceles, radiadores, canhões e sensores. A quantidade de inimigos e a passagem para M1 foram preservadas.

Os materiais automotivos usam reflexo urbano compartilhado em cubemap de 64 pixels, sem captura em tempo real por carro. O modo Econômico continua sem sombras e sem retrovisor em tempo real; o acabamento final e o desempenho em Android/iOS precisam ser avaliados no aparelho.


## Cidade viva e perseguições

- O interior usa um painel arredondado contínuo, tela integrada, capô inclinado e portas contornadas. A carroceria dos veículos usa vidro curvo, teto baixo e retrovisores arredondados.
- Árvores de Manhattan têm tronco, ramificações e folhas em malhas compartilhando materiais, em vez de copas esféricas. Os modelos continuam estilizados e gerados por código.
- Há 18 pedestres e quatro cães, com movimentos simples nas calçadas e no parque. A animação é procedural; não são personagens realistas com captura de movimento. Ficam ocultos além de 110 metros, não bloqueiam tiros nem dirigem a missão e não usam simulação de multidões.
- O relógio começa às 15h e completa um dia em 24 minutos de jogo. Nuvens se deslocam, o sol e a lua acompanham o horário e as estrelas aparecem à noite. A iluminação ambiente e os faróis ajudam na visibilidade noturna. O modo Econômico usa um farol sem sombra; os demais usam dois.
- Para conferir a noite: Menu → Combate / imagem → Horário, que avança seis horas. Pausar interrompe o relógio e os moradores.
- O primeiro batedor, os reforços da segunda onda e o comandante fogem por cruzamentos conectados. A direção e a distância aparecem em uma indicação curta de perseguição. Alvos distantes reduzem velocidade para continuar alcançáveis, sem teletransporte. As escoltas ainda protegem o comandante; eliminá-las permite concluir a batalha e chamar o resgate para M1.
- Validação: `PrimePro.Manhattan.ManhattanLivingVerification.Run` no Editor em batch mode testa carro, rotas de perseguição, moradores, árvores e céu; grava capturas em `Builds/LivingCityVerification`. Desempenho e controles físicos no iPhone precisam ser conferidos no TestFlight.


## Cockpit detalhado e veículos externos

A visão frontal usa um cockpit híbrido em camadas de arte original, com para-brisa transparente, volante animado e instrumentos em tempo real. A cidade, os veículos, as armas e a física continuam em 3D; não há cenário pintado nos vidros. Ao olhar para os lados ou para trás, a câmera retorna ao interior 3D. Os carros próximos usam a adaptação licenciada de Car Concept. A suspensão, os freios e o câmbio usam a física anterior; o modelo visual acompanha esses comandos. A malha móvel usa cerca de 64 mil triângulos, ante 213 mil na fonte. Carros distantes usam a silhueta leve. Os créditos e a licença estão no menu de pausa, em Jogo → Créditos dos modelos.

O importador Unity glTFast 6.21.0 prepara o prefab e seus materiais no Editor; o jogo não faz downloads em tempo de execução. O `.glb` já adaptado está versionado. A regeneração opcional da arte usa `python scripts/preparar-modelo-carro.py` a partir da raiz do repositório e requer Node/npm; não é necessária para compilar ou jogar. A fonte e a licença ficam fora de Assets em `ArtSources/CarConcept`, sem entrar no aplicativo.
