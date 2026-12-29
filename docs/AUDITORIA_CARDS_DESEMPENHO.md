# Auditoria dos cards — desempenho e paridade Android/iOS

## 1. Alteração validada: intervalo e estatísticas

O motor anterior usava crivo simples até 10 milhões, divisão por primos até 100 milhões e, acima disso, crivo segmentado seguido de nova divisão tentativa dos sobreviventes. Agora os dois cards usam o mesmo crivo segmentado de ímpares, com blocos de até 524.288 candidatos. A lista mantém a ordem e não retém um vetor de primos. A representação decimal é produzida diretamente.

Benchmark de tempo de parede no Windows (g++ -O3), incluindo geração da string, não em telefone. A primeira versão da nova rotina usava to_chars; a versão final usa conversão decimal direta compatível com C++14. Uma execução por caso, sem alegação de mediana.

| N | Quantidade | Original (s) | Final (s) |
|---:|---:|---:|---:|
| 1.000.000 | 78.498 | 0,0203 | 0,0121 |
| 10.000.000 | 664.579 | 0,1635 | 0,0580 |
| 20.000.000 | 1.270.607 | 3,5710 | 0,1239 |
| 100.000.001 | 5.761.455 | 21,4722 | 0,5475 |

Cada lista tem o mesmo número de primos, tamanho e fingerprint FNV-1a 64-bit do payload decimal do motor anterior. O teste também compara limites pequenos com divisão tentativa independente. tests/interval_sieve_test.cpp e a suíte existente tests/prime_cards_test.cpp passaram.

Não se deve extrapolar para o celular nem para o limite de 50 bilhões. O cálculo já evita o vetor de primos, mas ainda materializa a lista decimal inteira e a transporta via JNI/C API, podendo esgotar memória. O fluxo TXT também recebe uma string completa. Próxima alteração necessária: escrita incremental em arquivo, pré-verificação de espaço, cancelamento cooperativo e paginação diretamente do arquivo, sem reduzir silenciosamente o limite atual. Estatísticas não precisa armazenar a lista e usa apenas agregados.

## 2. Demais módulos: inspeção de código, não benchmark móvel

| Card | Implementação observada | Próxima ação |
|---|---|---|
| Primos Aleatórios | Motor dedicado no Android, GMP otimizado; iOS usa motor compartilhado com seleção de threads. | Preservar melhorias em andamento; testes reais e cancelamento após próxima compilação. |
| Primos Especiais | Crivo e amostragem uniforme por reservatório até 10 milhões; acima disso, sorteio e Miller-Rabin determinístico de 64 bits, limitado a até 4 milhões de sorteios. | Medir famílias separadamente, estudar pré-filtros simultâneos para os dois termos, preservar unicidade e distinguir amostragem de enumeração. |
| Legendre | Teste exato em 64 bits, GMP 25 repetições acima; busca limitada, retomada do próximo n. | Avaliar pré-filtro em lote e cancelamento no interior do trabalho nativo; não confundir ausência de testemunha com refutação. |
| Mersenne | Lucas-Lehmer, redução especializada, filtros de primalidade e referências GIMPS; teste local limitado. | Medir lista e expoentes individuais; evitar testes redundantes sem substituir prova por probabilidade; adicionar cancelamento cooperativo, não ampliar limites sem medição. |
| Perfeitos | Verificação de divisores até 1 trilhão; forma Euclides-Euler em pares maiores; busca ímpar em lotes de 64 com retomada. | Medir fatoração/soma de divisores e latência dos lotes; preservar avanço exato e inconclusividade para entradas ímpares maiores. |
| Teste de Primalidade | Miller-Rabin determinístico até 64 bits; GMP com 25 repetições acima; fatoração completa até 15 dígitos, parcial acima. | Medir primalidade e fatoração separadas; estudar Pollard Rho e cache de primos para fatoração; nunca atribuir fatores não verificados. |
| Estatísticas | Crivo compartilhado e acumuladores exatos até 10 bilhões, além de aproximações. | Crivo validado localmente; medir limites maiores e adicionar progresso/cancelamento; não alterar estimativas. |
| Segurança Digital | APIs criptográficas da plataforma nos demos e geração nativa distinta para primos RSA. | Validar hashes, ida/volta, assinatura adulterada e cancelamento; não substituir RNG criptográfico por sorteio didático nem alterar parâmetros para ganhar tempo. |
| Jogo dos Primos / Trilha dos Primos | Mecânicas de jogo com núcleo próprio. | Revisar estabilidade, fluidez e persistência separadamente. |

## 3. Ordem de trabalho recomendada

1. Finalizar fluxo de intervalo de listas grandes (memória, arquivo e cancelamento).
2. Benchmark fixo por card, com entradas idênticas e verificações matemáticas.
3. Otimizar os gargalos comprovados, inclusive fatoração e busca especial se o teste justificar.
4. Melhorar cancelamento e impedir cálculos concorrentes acidentais nas telas.
5. Compilar um só APK cumulativo e testar no Android conectado; posteriormente compilar/testar iOS.
6. Gerar AAB e publicar somente após validação. Não foi gerado APK nesta auditoria.

## Adendo: intervalo com limite inicial opcional

Benchmark Windows, g++ -O3, 21 execuções por método, ordenação rotativa, medianas em milissegundos. A medição inclui materialização do payload decimal; não inclui JNI, gravação, renderização ou hardware móvel.

| Faixa desejada | Gerar toda a lista até N | Gerar tudo e descartar | Crivar desde 2 e descartar durante a geração | Crivo direto na faixa |
|---|---:|---:|---:|---:|
| 1.000.000 a 2.000.000 | 12,942 | 28,083 | 9,587 | 7,369 |
| 9.000.000 a 10.000.000 | 57,611 | 182,180 | 33,098 | 6,706 |

70.435 e 62.090 primos, respectivamente. Em cada rodada, as três modalidades de intervalo reproduziram exatamente o conteúdo da lista integral recortada. Testes independentes por divisão tentativa verificaram intervalos pequenos, um intervalo próximo à fronteira de bloco e uma faixa de 1.001 inteiros próxima ao limite de 50 bilhões.

Implementação: campo de limite inicial opcional abaixo do limite máximo, em Android e iOS. Vazio ou 1 preserva a chamada existente. Limites são inclusivos; a faixa direta usa o crivo a partir do primeiro ímpar pertinente, sem materializar números anteriores. Exportação TXT identifica a faixa no nome. Código de teste: tests/interval_range_benchmark.cpp.

Ainda não houve compilação ou teste visual móvel. O limite de armazenamento da lista integral permanece uma questão separada.

## Adendo: primos especiais (velocidade e aleatoriedade)

Preservada a distinção entre busca exata até 10 milhões e sorteio por amostragem
acima desse limite. As seis famílias mantêm a semântica existente. Fermat continua
listando os cinco conhecidos; não é uma busca aleatória.

- Crivo de ímpares compactado (cerca de 0,625 MB em 10 milhões); pares admissíveis
  enumerados pela roda de 30.030. Palíndromos são construídos pelos prefixos, não
  convertendo todos os primos da faixa para decimal.
- Para as faixas grandes, cada candidato admissível tem uma posição única na roda;
  o sorteio uniforme por índice inclui explicitamente os pequenos primos que
  dividem o módulo. Os dois termos são filtrados simultaneamente por primos até 97.
  Miller-Rabin determinístico de 64 bits continua verificando os resultados.
- Reservatório uniforme nas faixas exatas, sem repetição dentro da consulta. Para
  as grandes, rejeição e conjunto de resultados únicos. A semente usa oito palavras
  de random_device. Não se impõe distância mínima, pois isso enviesaria o sorteio.
- Não se promete nunca repetir um primo em consultas independentes; isso seria
  especialmente impossível para a família de palíndromos com população pequena.

Medianas de 9 execuções por caso, quantidade 100, g++ -O3 no Windows, segundos.
Não inclui interface nem celular.

| Limite | Família | Antes (s) | Depois (s) |
|---:|---|---:|---:|
| 1.000.000 | Gêmeos | 0,008053 | 0,003114 |
| 1.000.000 | Sophie Germain | 0,006864 | 0,001926 |
| 1.000.000 | Cousins | 0,005897 | 0,002125 |
| 1.000.000 | Sexy | 0,005755 | 0,003358 |
| 1.000.000 | Palíndromos | 0,007982 | 0,001899 |
| 10.000.000 | Gêmeos | 0,069361 | 0,025066 |
| 10.000.000 | Sophie Germain | 0,077653 | 0,024000 |
| 10.000.000 | Cousins | 0,077928 | 0,025410 |
| 10.000.000 | Sexy | 0,075865 | 0,029097 |
| 10.000.000 | Palíndromos | 0,093066 | 0,018495 |
| 1.000.000.000.000 | Gêmeos | 0,057767 | 0,011313 |
| 1.000.000.000.000 | Sophie Germain | 0,066776 | 0,010802 |
| 1.000.000.000.000 | Cousins | 0,063861 | 0,011936 |
| 1.000.000.000.000 | Sexy | 0,036179 | 0,011890 |
| 1.000.000.000.000 | Palíndromos | 0,002654 | 0,002182 |
| 9.223.372.036.854.775.807 | Gêmeos | 0,203485 | 0,035641 |
| 9.223.372.036.854.775.807 | Sophie Germain | 0,199326 | 0,035135 |
| 9.223.372.036.854.775.807 | Cousins | 0,229056 | 0,040209 |
| 9.223.372.036.854.775.807 | Sexy | 0,106348 | 0,040968 |
| 9.223.372.036.854.775.807 | Palíndromos | 0,007491 | 0,006590 |

Validação: tests/special_random_distribution_test.cpp, 23.000 resultados de
460 consultas independentes (50 resultados cada). Comparação com crivo de
referência para 1 milhão e 10.000.019; 3.000 resultados no teto de 64 bits
validados também com GMP (25 repetições). Todas as consultas produziram conjuntos
distintos dentro de cada família e limite. Sem duplicatas dentro da consulta.
Cobertura de todos os estratos com população válida nos limites comparados
com o crivo de referência; estatística qui-quadrado diagnóstica ficou entre
0 e 13,034. Gêmeos no teto: 73,76,57,59,55,57,52,54,46,71 por décimo da faixa (600
pares). Palíndromos até 1 milhão: apenas 113 existentes, todos de até cinco
dígitos; 876 coincidências somadas em 39 pares de consultas consecutivas,
esperadas quando se selecionam 50 de 113. Isso não é duplicação dentro de
uma consulta. Sophie Germain tem p menor ou igual a (limite-1)/2, e por isso
a distribuição usa somente a metade inferior quando se considera p, não 2p+1.

Também passaram os testes existentes dos cards. O teste estatístico é
diagnóstico, não garantia criptográfica. Código compartilhado Android/iOS;
compilação e teste de aparelho ainda não realizados.

Teste adicional de carga (tests/special_max_count_test.cpp): 10.000 resultados
distintos por família no limite INT64_MAX, uma execução por família. Gêmeos:
4,168420 s; Sophie: 4,520800 s; Cousins: 4,469590 s; Sexy: 3,635890 s;
Palíndromos: 0,708603 s. Todos completaram 10.000 sem duplicatas dentro da
consulta. Este teste adicional verifica quantidade/unicidade, não faz a
revalidação GMP independente dos 50.000 resultados (feita nas amostras
menores acima).

## Adendo: Legendre, números perfeitos e aulas dos cards

### Legendre

Listagens completas: uso do crivo segmentado compartilhado, com distribuição dos primos em seus intervalos de quadrados consecutivos, evitando duas varreduras da faixa. A lógica da busca de testemunhas (GMP) permanece original: uma roda experimental de 30.030 foi testada, mas os ganhos nos tamanhos grandes foram pequenos ou inconsistentes; a mudança foi descartada. Em 4.096 bits apenas uma de sete testemunhas foi encontrada em ambas as variantes dentro do orçamento original. Isso não é evidência contra a conjectura.

Medianas de sete execuções (Windows, g++ -O3, segundos; inclui construção do relatório, não inclui interface do app):

| Faixa de n | Antes (s) | Depois (s) | Hash FNV-1a do relatório (igual nas duas versões) | Bytes |
|---|---:|---:|---:|---:|
| 100 a 190 | 0,001900 | 0,000795 | 16293295229883228437 | 23.773 |
| 100.000 a 100.019 | 0,087728 | 0,049610 | 7528224083673343872 | 2.259.128 |
| 1.000.000 | 0,044958 | 0,041430 | 3433674591338889441 | 1.086.298 |

As três saídas tiveram o mesmo hash e tamanho antes/depois. Testes existentes dos cards aprovados (tests/prime_cards_test.cpp). O benchmark tests/legendre_benchmark.cpp valida também as testemunhas encontradas por GMP e sua posição no intervalo.

### Busca de perfeitos ímpares

Para um inteiro perfeito n, a soma de todos os divisores é sigma(n)=2n. A função sigma é multiplicativa para fatores coprimos. Ao concluir a fatoração de uma potência prima, se o produto parcial das somas não divide 2n, o candidato não pode ser perfeito. Se o cofator restante é primo (teste determinístico de 64 bits), sua contribuição exata é cofator+1. São atalhos matemáticos exatos, não filtros probabilísticos. Sem mudança nas faixas, salvas, quantidade examinada ou ponto de retomada.

Cinco execuções por faixa, mediana; 10.000 candidatos ímpares por caso, lotes de até 64, segundos, mesmo computador:

| Faixa | Antes (s) | Depois (s) |
|---|---:|---:|
| 1 a 20.000 | 0,014240 | 0,012154 |
| 999.000.000 a 999.020.000 | 0,097951 | 0,025633 |
| 999.999.980.000 a 999.999.999.999 | 1,455820 | 0,181114 |

Nenhum encontrado nos casos; quantidade/ponto de retomada conferidos. Benchmark isolado: tests/odd_perfect_benchmark.cpp. O símbolo de primalidade gigante não usado pelo benchmark é um stub que aborta se invocado; a busca ímpar usa o teste real de 64 bits. Validação independente pela soma dos divisores: tests/odd_perfect_reference_test.cpp. Aprovados 10.201 candidatos, incluindo 200 sorteados e o limite máximo ímpar, além do ponto de retomada.

### Aulas

Revisão de 11 aulas ativas no JSON compartilhado, quatro seções por card, com definições, exemplos, passos, limites e exercícios de resposta expansível quando pertinente. Estilo responsivo claro/escuro e índice clicável em Android e iOS. Tutoriais dos dois minijogos inativos foram preservados. Sem alteração de regras dos jogos nem dos parâmetros de segurança. Não houve compilação móvel ou teste visual nesta etapa.
