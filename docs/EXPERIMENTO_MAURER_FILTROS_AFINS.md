# Maurer/Pocklington: filtros afins e recursão compartilhada (experimento)

O objetivo é comparar por amostras repetidas, não pelo melhor tempo isolado.
Não modifica os geradores Android/iOS nem o plugin.

## Filtros antes de construir N

Para N = 2qR+1 e primo auxiliar q, cada primo pequeno p que não divide
2q exclui uma única classe de R módulo p. Com W = 3*5*7*11*13 = 15015,
foram enumeradas 5760 classes admissíveis quando q é distinto dos primos
da roda. A escolha uniforme de um índice entre as classes admissíveis no
intervalo exato de R evita rejeição de classe e viés de bordas. Não é
distribuição uniforme entre todos os primos de N bits: é uniforme
condicionalmente ao q e à faixa de R dentro desta construção. Uma corrida
paralela também pode favorecer trajetórias que terminam mais cedo.

Para um produto P dos demais primos pequenos, coprimo a 2q,
mdc(2qR+1,P) = 1 equivale a mdc(R+(2q)^(-1) mod P,P) = 1.
Assim evita-se multiplicar números grandes para os R rejeitados.
Se q estiver no produto, é retirado, pois N = 1 mod q.

Validação mecânica: enumeração exaustiva de 100.001 inteiros (123–100123),
38.361 admissíveis, todos coincidentes com os índices da roda. Teste com
20.000 valores R fixos e mesmo q (4098 bits, coprimo aos produtos; não
precisa ser primo neste teste de filtros):
 
| Filtro | Aceitos | Tempo (s) |
|---|---:|---:|
| Original experimental n e mdc primorial até 997 | 3249 | 0,530921 |
| Afim até 997 | 3249 | 0,179919 |
| Afim até 10000 | 2421 | 2,281570 |
| Afim até 65536 | 2005 | 7,791980 |

O primeiro par selecionou exatamente os mesmos candidatos, verificado
individualmente; filtros maiores somente eliminaram outros candidatos.
O ganho de 2,95x é do filtro, não do tempo integral para encontrar um primo.
O filtro maior custa mais, mas pode evitar testes modulares caros. Os custos
são medidos no Windows, GMP 6.3.0, g++ -O3, 4 CPUs lógicas.

## Variantes de geração

- original: núcleo de sorteio e filtros atuais (GMP 25 até 8192 bits).
- fast: protótipo Pocklington anterior, q de pouco mais da metade dos bits,
  filtro primorial até 997 e pré-teste GMP 2 antes da prova.
- affine: sorteio direto de R admissível e mdc afim, q independente por worker.
- shared: a cada nível recursivo, os workers competem para encontrar um
  único q comprovado, que é compartilhado na próxima etapa; a cada nova
  consulta, toda a cadeia é construída novamente, sem cache de q.
  Todas as variantes certificadas verificam Pocklington até primos pequenos
  e exportam o certificado.

500 sorteios independentes de 128 bits (affine, filtro 10000):
500 distintos, todos verificados por prova matemática; distribuição pelos
dez segmentos: 48,39,58,51,44,42,54,51,57,56. Não demonstra uniformidade
sobre todos os primos, nem qualidade para uso criptográfico.

Medida comparável: wall_s, tempo até todos os workers terminarem,
incluindo recursão e cancelamento cooperativo; verify_s é adicional.
Os contadores de amostras dos novos métodos só contam R elegíveis à roda,
enquanto os anteriores contam candidatos brutos; não comparar diretamente.
gmp_calls=0 nos modos original e fast significa não instrumentado, não
ausência de chamadas. O modo shared mede first_s até encerrar o último
nível e não separa a chegada do primeiro resultado.
Ordem rotativa entre modos a cada rodada. Limites de 5, 7, 15, 35 segundos
respectivamente para 1024, 2048, 4096, 8192; ultrapassagens possíveis por
operações GMP não preemptivas. As rodadas sem sucesso são registradas
como censuradas, não como tempos de descoberta.

### Resultados até 4096 bits

Medianas de wall_s, em segundos; todos os testes concluídos.

| Bits | Threads | Rodadas por modo | Original | Fast | Afim | Compartilhado |
|---:|---:|---:|---:|---:|---:|---:|
| 1024 | 1 | 7 | 0,035409 | 0,057207 | 0,094504 | 0,077555 |
| 2048 | 1 | 5 | 0,670282 | 1,353710 | 0,548661 | 1,111345 |
| 4096 | 4 | 3 | 2,758971 | 2,350067 | 5,090555 | 7,954978 |

Em 1024/2048/4096, a versão afim e compartilhada utilizou o limite 10000.
Original e fast mantêm seus próprios filtros independentemente do
parâmetro bound exibido. Em 4096, os intervalos de tempos observados
se sobrepõem: original 1,707397–6,245330; fast 1,878529–14,778317;
afim 2,460969–8,327044; compartilhado 1,915828–8,042588.
Em 2048, a mediana afim é menor que a original nesta amostra,
mas não estabelece superioridade estatística. A verificação independente
dos certificados foi feita após cada geração, e o tempo não está incluído
nessas medianas.

### 8192 bits, quatro threads, dois rounds (prazo 35 s)

Para afim/compartilhado foi usado limite 65536. Valores wall_s, incluindo
encerramento de todos os workers; primeiro resultado original chegou
em 3,118949 e 24,052404 segundos.

| Modo | Rodada 1 (s) | Rodada 2 (s) | Completas |
|---|---:|---:|---:|
| Original | 3,330653 | 24,277344 | 2/2 |
| Fast | 35,201437 (timeout) | 35,346758 (timeout) | 0/2 |
| Afim | 35,355895 (timeout) | 35,101492 (timeout) | 0/2 |
| Compartilhado | 35,445713 (timeout) | 6,520688 | 1/2 |

A rodada compartilhada de 6,520688 s produziu certificado completo
Pocklington de 8192 bits, verificado em mais 0,807069 s
(7,327757 s geração + verificação interna, no computador). Foram 93
valores admissíveis de R no nível superior (31 chamadas GMP);
1879 valores R no total de níveis instrumentados. A primeira rodada
de 35,445713 s tinha examinado 1200 R admissíveis no nível superior
(324 chamadas GMP). Portanto, foi uma execução favorável de sorteio,
não tempo constante ou mediana de duas execuções bem-sucedidas.
Há evidência de viabilidade em 8192, não de superioridade.
Os dois primeiros protótipos haviam terminado as buscas de 8192 por
timeout em todas as rodadas até então.

Não substituir o motor original por enquanto; manter a linha
experimental compartilhada e repetir com maior número de rodadas e
prazo planejado, comparando sucessos e censuras. Não selecionar um
método só pelo melhor tempo isolado.

## Teste com custo fixo: filtros + GMP, mesmos candidatos

256 candidatos de 8192 bits construídos com o mesmo q de teste (coprimo
aos produtos) e mesmos R. Apenas classificação provável GMP 2,
sem demonstração, para medir o custo de triagem independentemente da sorte.
Todos os quatro modos encontraram o mesmo candidato provável;
a igualdade foi verificada individualmente.

| Filtro | Chamadas ao GMP | Tempo (s) |
|---|---:|---:|
| Antigo 997 | 36 | 10,04750 |
| Afim 997 | 36 | 9,67611 |
| Afim 10000 | 26 | 7,09238 |
| Afim 65536 | 22 | 7,24371 |

O filtro 10000 reduziu o tempo em 29,41% nesta amostra, enquanto o filtro
65536 reduziu mais chamadas (22 vs. 26), mas custou ligeiramente mais
tempo. A ordem não foi alternada neste microbenchmark único; os tempos
não estabelecem que 10000 é sempre superior. Recomenda-se repetir
por sementes e ordem rotativa, escolher a profundidade do filtro
baseada em medições e avaliar também 8192 compartilhado com 10000.

Verificador independente dos certificados exportados:
46/46 válidos (21 de 1024, 15 de 2048, 9 de 4096, 1 de 8192);
358 etapas recursivas; todos passaram também na função de primalidade
do aplicativo (GMP 25). Arquivos:
tests/maurer_affine_benchmark.cpp;
build/card-audit/maurer-affine-results.txt;
build/card-audit/maurer-affine-certificates.txt;
build/card-audit/maurer-affine-validation.txt;
build/card-audit/maurer-affine-fixed-gmp.txt.

A recursão compartilhada de 8192 ainda teve apenas duas rodadas e um
timeout. O resultado de 6,52 s não representa desempenho típico e não é
um resultado de celular. Nenhuma alteração do motor em produção.

## Repetição adicional: 8192 bits, quatro threads, quatro rodadas

Mesma máquina (GMP 6.3.0, quatro CPUs lógicas), três modos, ordem rotativa,
orçamento de 40 s por busca. Novas cadeias auxiliares em cada consulta,
sem reutilização de q de rodadas anteriores. Tempos wall_s, segundos.

| Rodada | Original | Compartilhado 10000 | Compartilhado 65536 |
|---:|---:|---:|---:|
| 1 | 40,330221 (timeout) | 36,195091 | 39,879363 |
| 2 | 40,161981 (timeout) | 40,274563 (timeout) | 10,710984 |
| 3 | 35,695390 | 18,048682 | 40,260782 (timeout) |
| 4 | 40,201467 (timeout) | 38,196113 | 6,944899 |
| Completas | 1/4 | 3/4 | 3/4 |

Média restrita a 40 s (min(wall_s,40), timeout contado como 40; não é
tempo médio de geração completa): original 38,923848; compartilhado
10000 33,109972; compartilhado 65536 24,383812. A censura impede inferir
os tempos reais de descoberta das rodadas não concluídas. Amostra
pequena, não estabelece superioridade. Todos os seis novos certificados
8192 passaram na conferência independente (60 nós) e no teste normal
GMP 25 do app. O resultado de 6,944899 s, mais 0,295611 s de verificação,
repete a viabilidade observada na rodada anterior de 6,520688 s.

Correção histórica: no mesmo computador, o motor original havia
encontrado 8192 bits em 3,118949 s (primeiro resultado, 3,330653 s até
encerrar workers, 1,025288 s de revalidação probabilística), e 24,052404 s
na rodada seguinte. O usuário também havia relatado aproximadamente
4 s no iPhone (relato, não teste controlado do computador). Portanto o
novo resultado certificado não é o menor tempo de geração geral,
mas é uma geração rápida que inclui prova matemática.

Arquivos: build/card-audit/maurer-affine-followup.txt,
build/card-audit/maurer_affine_followup_certificates.txt,
build/card-audit/maurer-affine-followup-validation.txt.
Código: tests/maurer_affine_benchmark.cpp, modos shared10 e shared65.
Reprodução: maurer_affine_benchmark.exe 8192 4 40 4 10000 original shared10 shared65.
Produção inalterada. Teste de dispositivos e bateria de amostras maior
são necessários antes de tornar qualquer variante padrão.
