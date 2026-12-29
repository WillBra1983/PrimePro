# Auditoria de equivalência e desempenho — Android / iOS

## Escopo

Android Galaxy M31 (SM-M315F, ARM64, Exynos 9611, Android 12). APK de diagnóstico isolado: `com.primeprofast.app.diagnostic`. O aplicativo de produção `com.primeprofast.app` 1.0.5 permaneceu instalado. Nenhuma alteração nas bibliotecas de produção. O APK é um diagnóstico independente, não uma compilação da interface completa (Gradle offline não resolveu AGP 8.10.1).

O código compartilhado usa `ppf_iniciar_primos_aleatorios_job_com_threads`, `arc4random_buf`, candidatos ímpares do tamanho solicitado, o filtro moderado original e `mpz_probab_prime_p(...,25)` para 13–8192 bits. Acima de 8192 bits permanece a rota original. O APK 1.0.9 usa a mesma API C do iOS, liberação de strings, polling de 250 ms, seleção 1–8 (padrão 6) e cancelamento com `join`. O iOS local está configurado para `PPF_IOS_PRIME_SEARCH_MODE=0`; não foi possível examinar o binário instalado no iPhone. O APK mede adicionalmente tempo de CPU por worker, tentativa/corte, espera de cancelamento e PSS.

## Diferença da biblioteca

* Android empacotado: GMP 6.3.0, 64 bits por limb; cabeçalho registra `-fPIC` sem `-O`, e desassembly de `__gmpn_addmul_1` mostra código genérico com acessos repetidos à pilha.
* Receita iOS: GMP 6.3.0, ARM64, `-O3`, `--disable-assembly`, `--with-pic`.
* Alternativa preexistente no projeto: GMP 6.3.0, 64 bits por limb, `-O2 -pedantic -march=armv8-a`, com rotinas assembly ARM64. Não foi utilizada em produção. O APK 1.0.9 mantém símbolos dos arquivos estáticos privados e passou na verificação sem TEXTREL.

SHA256 original: `BBFD33A16F81ED9863858A09FE42B29AE92429E652A82EC84862821241ECC3EE`.

SHA256 alternativa: `4AEB6A6043BADC4B09363F695DB8E76BAE22A721829F0FD1F0DE66843CA4B6EC`.

## Lotes controlados via ADB (mesma sequência e filtro)

| Bits | Threads | Candidatos | Original (s) | Alternativa (s) | GMP chamadas | Primos prováveis |
|---:|---:|---:|---:|---:|---:|---:|
| 1024 | 4 | 1024 | 1,152487 | 0,087003 | 325 | 3 |
| 8192 | 4 | 128 | 18,460063 | 1,502492 | 39 | 0 |
| 8192 | 8 | 128 | 13,309792 | 1,075469 | 39 | 0 |

Todos os hashes da sequência de candidatos e dos veredictos coincidiram entre as variantes (FNV-1a, diagnóstico; não é prova formal). A comparação de lotes mede a classificação completa, não o tempo até o primeiro primo. Log: `build/gmp-android-audit/20261228-153256/comparacao.txt`.

## APK 1.0.8 versus 1.0.9, 8192 bits, busca de 50 primos, corte aos 20 s

| Threads | Tentativas antigo | Tempo antigo (s) | Tentativas novo | Tempo novo (s) | Espera do cancelamento novo (ms) |
|---:|---:|---:|---:|---:|---:|
| 1 | 15 | 23,884 | 339 | 20,547 | 496 |
| 2 | 85 | 24,730 | 601 | 21,065 | 1028 |
| 3 | 96 | 24,605 | 928 | 20,551 | 489 |
| 4 | 175 | 24,599 | 898 | 20,897 | 826 |
| 5 | 156 | 25,199 | 1116 | 20,736 | 674 |
| 6 | 121 | 25,571 | 1125 | 21,005 | 930 |
| 7 | 144 | 22,503 | 1406 | 20,487 | 450 |
| 8 | 129 | 25,806 | 1395 | 20,558 | 520 |

Tentativas são candidatos iniciados; não são todos testes completos do GMP. Como o contador é antes do filtro, candidatos rejeitados também contam. O APK novo registra o corte e o tempo de `join` separadamente, permitindo evitar a confusão com a taxa durante a busca. Comparação aleatória, uma rodada por configuração; os lotes controlados são evidência mais forte da diferença da biblioteca. As três buscas adicionais com 8 threads (mesmo processo) retornaram 1403/20,789 s, 1614/20,753 s e 1680/20,764 s. Espera do cancelamento: 713, 564, 559 ms. A temperatura da bateria foi de 38,1 a 38,7 °C nesta série; não houve queda progressiva de tentativas nessa pequena amostra. PSS da série repetida 62815, 63606, 64567 KiB (não prova ausência de vazamento).

Logs: `build/android-diagnostic/20261228-151824-8692b6` e `build/android-diagnostic/20261228-153619-98f9a2`. APK 1.0.9 e manifesto de hashes na segunda pasta.

## Afinidade (ADB, biblioteca alternativa, mesmos candidatos em cada semente)

| Semente | 4 CPUs 0–3 | 4 CPUs 4–7 | 8 CPUs 0–7 |
|---:|---:|---:|---:|
| 314159 | 8,136441 s | 4,505113 s | 3,345276 s |
| 271828 | 6,269573 s | 4,507929 s | 2,539071 s |

256 candidatos de 8192 bits por execução; hashes de candidatos e veredictos coincidiram dentro de cada semente. CPU 0–3 e 4–7 são grupos físicos distintos (sysfs e `/proc/cpuinfo`); afinidade aplicada somente aos executáveis de diagnóstico, não ao aplicativo nem ao sistema. A disponibilidade/performance dos grupos justifica ganhos não lineares mesmo com o algoritmo correto. Log: `build/gmp-android-audit/20261228-153256/afinidade.txt`.

## Decisão preliminar

Preservar algoritmo, filtro, aleatoriedade e política de threads do iOS. A biblioteca Android otimizada é uma candidata forte para substituir a não otimizada, mas ainda é experimental. Para distribuição, preferir um build GMP reproduzível, ARM64, com PIC e otimização verificadas, validar primos e compostos e executar testes das demais funcionalidades que usam GMP. Não prometer tempos idênticos em hardwares diferentes. A espera `join` continua sendo o mesmo comportamento do iOS; melhorou substancialmente com a biblioteca, sem alteração do algoritmo.

Validação adicional: o fixture fixo com o primo provável de 8192 bits encontrado na sequência de 256 candidatos (semente 314159), dois compostos de 8192 bits e dois compostos conhecidos foi criado e revalidado no GMP 6.3.0 do computador (5/5; primo também validado com parâmetro 50 durante a criação). `build/gmp-android-audit/20261228-153256/validacao-desktop.txt`. Os verificadores Android de ambas as bibliotecas estão compilados; a execução deles no dispositivo foi adiada porque o usuário relatou resfriamento artificial em congelador. O teste físico somente deve continuar após o aparelho retornar naturalmente à temperatura ambiente e estar seco.
## Continuação: três bibliotecas, validação no Android

Após o usuário confirmar que o telefone estava seco e à temperatura ambiente, a conexão USB foi restabelecida. A terceira biblioteca (Android ARM64, GMP 6.3.0, NDK 29, `-O3 -fPIC`, `--disable-assembly --with-pic ABI=64`) foi compilada a partir da fonte local, seguindo as opções principais da receita iOS. Arquivos e logs: `build/gmp-android-audit/20261228-153256/ios-recipe`. SHA256 libgmp.a: `9CD0E618B3FDBC71CFDFC213C2C5F8C521CB134F587F19147DB94A5AF2F7C0D9`. APK 1.0.10 experimental gerado e assinatura verificada (não instalado).

Validação do mesmo primo provável de 8192 bits e quatro compostos no Galaxy M31: todas as três bibliotecas passaram 5/5, usando o parâmetro 25. Tempos do teste de primalidade do primo fixo: original 27,5263 s; receita iOS 5,6304 s; ARM64 otimizada 2,34164 s. Não confundir com o tempo aleatório para encontrar um primo. Log: `validacao-android-tres-bibliotecas.txt` no diretório da auditoria.

Comparação controlada adicional de 256 candidatos de 8192 bits, sem alterar filtro ou parâmetro GMP:

| Semente | Threads | ARM64 otimizada (s) | Receita iOS (s) | GMP chamadas | Primos prováveis |
|---:|---:|---:|---:|---:|---:|
| 314159 | 4 | 4,520494 | 11,819306 | 87 | 1 |
| 314159 | 8 | 4,769216 | 12,317368 | 87 | 1 |
| 271828 | 4 | 3,705499 | 9,126323 | 79 | 0 |
| 271828 | 8 | 3,662223 | 9,633394 | 79 | 0 |

Temperatura da bateria entre 33,8 e 34,1 °C. Hashes dos candidatos e veredictos idênticos para cada semente. A versão ARM64 otimizada foi 2,46 a 2,63 vezes mais rápida que a receita iOS no hardware Android. O tempo dos lotes pequenos depende, entre outros fatores, do teste final completo do candidato primo (uma operação longa em um worker), então não mede escalabilidade máxima. Log: `comparacao-otimizada-receita-ios.txt`. A vantagem da biblioteca otimizada permite preservar o algoritmo do iOS sem exigir a mesma implementação de baixo nível em arquiteturas/sistemas distintos.
## Geração aleatória real: 1 primo de 8192 bits

APK 1.0.11 experimental, mesma GMP ARM64 otimizada, assinatura v2/v3 verificada e instalado no pacote de diagnóstico. Ordem 8, 6, 6, 8, 8, 6; limite de 90 s; nenhum resultado descartado.

| Rodada | Threads | Tempo total (s) | Candidatos | Primos | Limite atingido |
|---:|---:|---:|---:|---:|---|
| 1 | 8 | 90,896 | 4127 | 0 | sim |
| 2 | 6 | 40,308 | 2144 | 1 | não |
| 3 | 6 | 54,196 | 3612 | 1 | não |
| 4 | 8 | 48,861 | 3836 | 1 | não |
| 5 | 8 | 73,799 | 5256 | 1 | não |
| 6 | 6 | 36,689 | 2340 | 1 | não |

Taxa agregada incluindo a execução interrompida e os tempos de finalização: 6 threads = 8096 / 131,193 = 61,71 candidatos/s; 8 threads = 13219 / 213,556 = 61,90 candidatos/s. Cada grupo tem somente três buscas; não é possível concluir qual gera primeiro em geral. A bateria final chegou a 36,5 °C. Durante a rodada 4, `/proc/PID/status` informou `Cpus_allowed_list: 0-7`, o processo estava em `top-app` e a política do grupo 4-7 informou frequência máxima de 1,768 GHz (em medições anteriores 2,314 GHz). Não foi determinada a causa dessa limitação. Nenhuma configuração de CPU foi alterada.

Logs: `build/android-diagnostic/20261228-180730-eae851/one-prime-run-*.txt` e `one-prime-summary.csv`. O APK de diagnóstico foi fechado ao final da série, sem alterar o aplicativo de produção instalado.

## Paridade no código da interface Android

Na fonte do aplicativo completo, a chamada anterior encaminhava zero threads à API C (política automática Android). Foi alterada para encaminhar exatamente 1–8, com padrão 6, última escolha persistida após início válido, seletor desabilitado durante execução e aviso após 120 segundos. O seletor também encaminha a opção para a rota de primos curtos, como no iOS, e para a confirmação de tamanhos maiores. Outras operações conservam a política de threads anterior. Verificação de sintaxe NDK de `ppf_engine.cpp`, `ppf_c_api.cpp`, `super_primos.cpp`: 3/3. O aplicativo completo ainda não foi instalado nem a biblioteca GMP de produção substituída.
### Integração nativa e empacotamento completo

Linkagem ARM64 de `libsuper_primos.so` com todos os componentes nativos e GMP otimizada concluída, com `--no-undefined`, sem `TEXTREL`, símbolos JNI `MainActivity_iniciarPrimosAleatoriosJob` e `MainActivity_shortPrimesNativo` exportados. SHA256 `2C95576753EE5578BEB913247FE658D92BC394E83EF805723079F4951659DFA1`. O compilador relatou um aviso preexistente em `ppf_arcade.cpp` sobre infinito e `-ffast-math`; não foi alterado nesta auditoria.

O Gradle offline avançou com cópia do cache local de dependências, porém a primeira tentativa falhou em `compileDebugJavaWithJavac` com `AccessDeniedException` em `jetified-kotlin-stdlib-1.8.22.jar` e erros de resolução de classes presentes no projeto. Log `build/gradle-android-full-offline.log`. A opção `-PppfExperimentalGmpDir` foi adicionada e exige `-PppfDiagnostic=true`, de forma que a GMP alternativa não seja incorporada inadvertidamente a uma versão de produção. Uma nova tentativa de build não incremental foi iniciada; log `build/gradle-android-full-optimized-offline.log`. Não confundir validação da biblioteca nativa com validação do APK completo.
## Validação do card completo, via USB (versão 1.0.12-experimental)

O pacote `com.primeprofast.app.diagnostic` versão 17, atividade `MainActivity`, foi exercitado pela interface do usuário. Comprovado pelo mapa de memória do processo: `libppf_random_primes.so` e `libsuper_primos.so` foram carregadas separadamente. A versão principal instalada foi preservada.

Oito buscas de 50 primos de 8192 bits foram interrompidas pelo botão Cancelar após aproximadamente 20 segundos. Os tempos até arquivo são estimativas de ponta a ponta (ADB, toque, cancelamento, preparação e detecção do relatório HTML); diferem da antiga medição isolada de `join` de workers. O tempo total exibido é arredondado a uma casa decimal pelo aplicativo.

| Threads | Tempo total (s) | Tentativas | Primos | Toque até arquivo (s) |
|---:|---:|---:|---:|---:|
| 1 | 20,8 | 327 | 0 | 0,988 |
| 2 | 20,6 | 704 | 0 | 0,981 |
| 3 | 20,5 | 1033 | 1 | 0,896 |
| 4 | 20,6 | 1224 | 2 | 0,844 |
| 5 | 20,8 | 1265 | 0 | 1,238 |
| 6 | 21,0 | 1433 | 0 | 2,501 |
| 7 | 20,7 | 1390 | 0 | 0,954 |
| 8 | 21,6 | 1265 | 0 | 1,843 |

Todos os oito cancelamentos retornaram relatórios. Média do tempo toque-HTML 1,281 s; intervalo 0,844–2,501 s. O resultado não estabelece superioridade estatística de seis sobre oito threads, mas sustenta a configuração padrão de seis. Em duas buscas exploratórias adicionais, seis threads encontraram dois primos em 37,7 s (2293 tentativas); oito threads encontraram um primo em 23,2 s (1548 tentativas). As seis saídas decimais únicas encontradas nessas buscas e nas rodadas controladas passaram na revalidação GMP 25 no computador, todas com 8192 bits. Bateria 34,0–34,6 °C. Logs: `build/gmp-android-audit/full-app-ui/controlled-summary.csv` e `validation-interim.txt`.

Detectado detalhe de interface: ao retornar do visualizador, o card ainda mostrava o último estado de busca em andamento. Corrigido na fonte Java para publicar o resumo final e restringir o status ao painel que iniciou a busca, sem alterar o motor nem os demais cards. A correção ainda não faz parte do APK testado; compilar e testar a nova versão antes de publicar.
Teste final sem cancelamento: uma busca de 1 primo de 8192 bits, 8 threads, iniciou e terminou normalmente no card completo em 53,1 s, 3935 tentativas (74,1 candidatos/s), resultado HTML aberto automaticamente. Tempo externamente medido até o arquivo: 53,532 s. O novo candidato também entrou na revalidação final. Bateria final 34,7 °C. Logs `build/gmp-android-audit/full-app-ui/single-8192-8t.html` e `validation-final.txt`.
