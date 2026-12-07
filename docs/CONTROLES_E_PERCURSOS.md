# Controles em voo e percursos

Carro: os comandos D/R, N, P, motor, mira, tiro automático, arma, faróis, limpador, direção por inclinação/setas, indicadores, pisca-alerta, reposição e mapa ficam nas laterais da partida. Pedais, direção, freio de mão, buzina e olhar atrás continuam acessíveis. A troca D/R mantém o bloqueio de segurança do câmbio quando o carro está em movimento. O menu fica para pausa, créditos e preferências.

Nave: MIRA, AUTO, TIRO, PULSO, velocidade −/+, FREIO, IMPULSO, ÓRBITA, SEGUIR, ROTA, CENTRAR e INÉRCIA são comandos da cabine. ROTA não é SEGUIR: navega pelo percurso e atende a escolta/balizas; SEGUIR acompanha o inimigo. Movimento manual ou freio cancela a navegação automática. As assistências não interrompem o jogo.

A campanha usa seis famílias de cenário, com sementes, curvas, alturas, extensão e oposição variadas entre os 52 níveis. Não são 52 cenários feitos individualmente:

- Órbita da Terra: horizonte planetário e estação.
- Costa terrestre: terreno, mar, nuvens e transporte a escoltar.
- Cordilheira: vale de montanhas e reconhecimento de três balizas.
- Destroços: obstáculos ao longo do corredor de interceptação.
- Fronteira de Íon: navegação de balizas em céu violeta.
- Anéis: interceptação junto a um planeta com anéis.

Cada percurso tem sete trechos e entre 6 e 9,6 km de extensão longitudinal; as curvas aumentam um pouco a distância real. É necessário alcançar o destino e derrotar o comandante, além do objetivo de reconhecimento/escolta quando presente. O transporte de escolta acompanha a rota e reduz a marcha quando o jogador se afasta; nesta versão não tem sistema próprio de dano. Os batedores alternam interceptação e fuga; o comandante avança pela rota. Não são teletransportados em volta do jogador.

O mundo usa origem flutuante, preservando as posições relativas de terreno, balizas, inimigos e percurso. A paisagem é estilizada: texturas planetárias procedurais 256×128 (Terra: mapa compartilhado de 512 px, com cores simplificadas), terreno de cerca de quatro mil triângulos e nuvens agrupadas. Os modelos detalhados de veículos e os materiais das naves permanecem. Fontes astronômicas antigas ficam em ArtSources/LegacyAstronomy e não entram no aplicativo; EarthDay permanece em 512 px para a cena terrestre e as fases orbitais da Terra.

## Validação

Compilação isolada dos scripts de jogo e das ferramentas do Editor, usando o compilador e referências da instalação Unity 6000.3.29f1. Isso verifica C#, não substitui Play Mode, compilação dos shaders ou teste físico no iPhone.

Com o Unity fechado, a verificação visual pode ser executada com `PrimePro.Space3D.OrbitalVisualVerification.Capture` em batch mode, definindo `PPF_ORBITAL_CAPTURES` para a pasta das capturas. Ela verifica oito níveis, deslocamento dos inimigos, origem flutuante, comandos, terreno e shaders. Precisa de validação visual após executar.

Depois de validar no Unity, `scripts/compilar-e-atualizar.ps1` precisa regenerar a exportação iOS porque o pacote anterior não contém estes percursos. Não reutilizar o workflow de um commit antigo. A medição do tamanho final e o desempenho no aparelho dependem desse novo build.

## Correção da visibilidade junto à Terra

M1 e M51 mantêm o planeta Terra na vista espacial. O enquadramento coloca o globo na lateral da janela, acima do painel, com a rota livre à frente. Halo atmosférico, Lua e estrelas ajudam a perceber a orientação e o deslocamento. O material de asteroides foi restaurado para eliminar objetos cor-de-rosa. A rotação de voo normaliza os quaternions para evitar deriva numérica em curvas prolongadas.

Validação em Unity: shaders e materiais de nove níveis, percurso completo e extração nas fases orbitais, origem flutuante e avanço dos perseguidores. Os testes de voo usam proteção contra dano para isolar navegação e conclusão; não comprovam o balanceamento de combate no aparelho. Não foi gerado pacote iOS.

A evolução atual de voo físico, combate e identificação de primos está descrita em JOGO_NAVE_E_PRIMOS.md. A navegação por si só não conclui mais uma missão sem a identificação exigida.
