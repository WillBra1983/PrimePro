# PrimeProFast — política de threads Android (21/12/2026)

## Decisão

Padronizar a busca nativa Android em quatro workers quando quatro ou mais CPUs estiverem disponíveis ao processo. Em aparelhos com capacidade inferior, limitar a 1–3 workers; pedidos explícitos menores são respeitados. O orçamento é independente do tamanho e quantidade dos primos. A afinidade fornecida pelo Android limita a contagem lógica; caso a capacidade seja desconhecida, usar uma thread. Não houve alteração de filtros, distribuição dos candidatos, parâmetro GMP ou gerenciamento da fila de resultados. A política histórica permanece para iOS, desktop e plugin (o motor-fonte é compartilhado). Primos curtos de até 12 bits continuam na rota especializada.

## Diagnóstico pareado antes da alteração

`tests/android_thread_policy_benchmark.cpp` / `tests/android-thread-policy-results.txt`: 2.720 candidatos (contados uma vez por conjunto de tamanho/semente), 41 execuções; 3 conjuntos por faixa até 8192 bits e 2 conjuntos acima. Mesmos candidatos e mesma classificação em cada comparação. O diagnóstico reproduz o filtro original e GMP 25 até 8192 bits; acima utiliza o parâmetro 2 já existente nessa rota. Os candidatos nas faixas grandes foram compostos nas listas desta amostra; os tempos medem a classificação integral de uma carga, não a geração completa de um primo. Máquina Windows com quatro CPUs lógicas; não é benchmark de bateria/temperatura de telefone.

| Bits | 1 thread | 2 threads | 3 threads | 4 threads | Política anterior |
|---:|---:|---:|---:|---:|---:|
| 1024 | — | 0,036773 s | — | 0,030197 s | 4 |
| 2048 | — | 0,167732 s | — | 0,125801 s | 4 |
| 4096 | — | 0,767436 s | — | 0,587771 s | 4 |
| 8192 | — | 2,474313 s | 1,578957 s | 1,538733 s | 3 |
| 16384 | — | 2,508450 s | — | 1,977630 s | 4 nesta máquina (limite 8) |
| 32768 | — | 11,248535 s | — | 9,957480 s | 2 |
| 33000 | 20,438925 s | 14,905635 s | — | 13,887165 s | 1 |

Quatro workers tiveram a melhor média em cada faixa testada. Não ganharam todas as execuções: em 8192 bits uma rodada com 3 workers foi mais rápida; em 33000 bits a segunda rodada com apenas dois candidatos após o filtro favoreceu 1 worker. A amostra grande é pequena e não autoriza garantir ganhos em todo hardware.

## Latência para um primo

`tests/android_first_prime_latency.cpp` / `tests/android-first-prime-results.txt`: 4 posições para um primo provável conhecido na lista compartilhada, 3 repetições por posição, 2 e 4 threads, dois tamanhos = 48 medições. O único resultado aceito foi o primo previsto em todas. Tempos médios até a descoberta / encerramento:

| Bits | 2 threads, primeiro | 4 threads, primeiro | 2 threads, fim | 4 threads, fim |
|---:|---:|---:|---:|---:|
| 1024 | 0,012156 s | 0,011665 s | 0,012749 s | 0,012699 s |
| 2048 | 0,079321 s | 0,068889 s | 0,082855 s | 0,073969 s |

Em 1024 bits houve empate prático (6/12 vitórias no tempo final); em 2048, quatro workers venceram 8/12. A alternativa do plugin candidato (limitar a duas threads para um único primo de até 2048 bits) não foi superior em média no motor original Android; portanto não foi adotada. A seleção continua restrita à capacidade real do dispositivo, sem interferir no plugin.

## Regressão depois da alteração

`tests/android_thread_policy_test.cpp` / `tests/android-thread-policy-validation.txt`: capacidades sintéticas 0–12 CPUs e 12 limites de tamanho aprovados. Quatro buscas reais do motor Android compilado para Windows: 1024 bits ×1 (0,047 s), ×4 (0,246 s), ×12 (0,291 s), 2048 bits ×4 (1,236 s). Todos os 21 resultados com tamanho exato, sem repetição dentro do lote e rechecados com GMP 50. Cancelamento de uma busca de 8192 bits confirmou seleção de quatro threads em vez das três originais. Compilação do arquivo modificado para Android ARM64 API 24 com NDK 29 aprovada. Sem telefone conectado ao ADB: desempenho térmico e consumo reais ainda pendentes. Nenhum AAB publicado nem incremento de versão solicitado nesta etapa.

Build nativo completo ARM64/CMake/Ninja: 15/15 etapas concluídas, incluindo link das bibliotecas `libsuper_primos.so` e `libsuper_primos_exe.so`. O compilador emitiu um aviso preexistente relativo ao uso de infinito com opções de ponto flutuante em `ppf_arcade.cpp:462`, fora da geração de primos e não alterado nesta tarefa. Não foi produzido APK/AAB nesta etapa.

## Experimento adicional: 4 versus 8 threads

Executar ambos os diagnósticos com `--eight`. Arquivos `tests/android-eight-throughput-results.txt` (36 medições, 2.720 candidatos distintos por conjunto de tamanho/semente, classificações idênticas em cada par) e `tests/android-eight-first-prime-results.txt` (48 medições, todas encontraram o primo previsto). Máquina com quatro CPUs lógicas: 8 workers compartilham essa capacidade. A configuração de produção não foi modificada.

| Bits | 4 threads | 8 threads | Variação com 8 (redução de tempo) |
|---:|---:|---:|---:|
| 1024 | 0,028726 s | 0,034929 s | -21,59% |
| 2048 | 0,112860 s | 0,108908 s | 3,50% |
| 4096 | 0,445954 s | 0,416652 s | 6,57% |
| 8192 | 1,868787 s | 1,621150 s | 13,25% |
| 16384 | 2,700960 s | 2,877270 s | -6,53% |
| 32768 | 10,141880 s | 9,906635 s | 2,32% |
| 33000 | 14,536250 s | 13,302270 s | 8,49% |

Na latência média de conclusão de um único primo: 1024 bits, 4 = 0,014560 s e 8 = 0,014567 s; 2048 bits, 4 = 0,091491 s e 8 = 0,098011 s. Até a primeira descoberta, 1024 bits = 0,013287 / 0,011861 s e 2048 bits = 0,086622 / 0,091191 s. Em 8192 bits oito venceram as três rodadas de classificação; em 32768 e 33000 ganharam uma de duas. As médias não comprovam ganho sustentado em um telefone octa-core nem justificam mudar a política Android de quatro threads sem ensaio no dispositivo, incluindo consumo e temperatura.

## Teste físico via USB/ADB em Samsung SM-M315F (Galaxy M31)

Android API 31, ARM64, oito CPUs lógicas, afinidade 0–7 para o processo ADB. `tests/android_usb_benchmark.cpp` foi compilado pelo NDK 29, vinculado ao GMP/ARM64 do projeto. Para testar oito workers na rotina real, utilizou-se uma cópia descartável do motor com apenas o teto de threads alterado de 4 para 8. Nenhuma alteração no aplicativo instalado ou na configuração de produção. O executável e o arquivo temporário de resultados decimais foram removidos do celular após os testes; os tempos estão em `tests/android-usb-benchmark-results.txt`.

28 medições pareadas, 704 candidatos em oito conjuntos, duas rodadas/tamanho, classificação idêntica para todos os modos. GMP 25. Médias:

| Bits | 1 thread | 2 threads | 4 threads | 8 threads | Redução 8 vs 4 |
|---:|---:|---:|---:|---:|---:|
| 1024 | 0,478116 s | 0,258190 s | 0,173811 s | 0,132610 s | 23,70% |
| 2048 | 2,409013 s | 1,262689 s | 0,662474 s | 0,533200 s | 19,51% |
| 4096 | 14,537714 s | 7,843095 s | 3,958260 s | 2,820164 s | 28,75% |
| 8192 | — | — | 9,331303 s | 7,565434 s | 18,92% |

Geração aleatória real, tempos reportados pelo motor (uma execução/configuração): 1024 bits ×4, 1 thread 3,738 s / 2 threads 5,817 s / 4 threads 1,799 s / 8 threads 1,860 s; 2048 bits ×1, 4 threads 9,216 s (1478 tentativas) / 8 threads 2,116 s (518 tentativas). Todos os 18 resultados revalidados com GMP 50, tamanho exato e sem duplicatas dentro de cada lote. Pico RSS observado aproximadamente 6,7 MiB (processo nativo de teste, não o aplicativo inteiro). Bateria carregando, 17%, 29,7 °C antes e 29,0 °C ao concluir; temperatura da bateria não mede diretamente os núcleos do SoC nem consumo energético. Não foram realizadas gerações completas de 4096/8192 bits nesta etapa, somente cargas controladas. O processo shell pode receber prioridades e afinidade diferentes da UI em produção. A política de produção continua de quatro threads; o resultado sugere uma opção de oito threads em aparelhos com capacidade, após confirmação em execução no aplicativo e testes prolongados de bateria/temperatura.
