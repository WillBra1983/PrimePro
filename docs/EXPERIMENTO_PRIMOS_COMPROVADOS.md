# Experimento isolado de geração de primos matematicamente comprovados

Objetivo: distinguir evidência probabilística de certificado de primalidade.
Nenhuma alteração em produção, Android, iOS ou plugin nesta etapa.

## Método

Protótipo experimental C++/GMP 6.3.0, inspirado na geração recursiva de
Maurer, com certificado de Pocklington. Gera-se de forma independente um
primo comprovado q, com q² > n, e sorteia-se R no intervalo exato de bits;
n = 2Rq + 1. O candidato só é aceito quando existe uma base a com
a^(n-1) = 1 (mod n) e mdc(a^((n-1)/q)-1,n) = 1. Certificados recursivos
terminam em primos de até 32 bits comprovados por divisão tentativa.
O verificador não usa GMP probabilístico como critério de aceitação.
Referência: Ueli M. Maurer, Fast Generation of Prime Numbers and Secure
Public-Key Cryptographic Parameters, Journal of Cryptology 8, 123–155 (1995),
https://crypto.ethz.ch/publications/files/Maurer95a.pdf.
Não é uma reprodução integral do algoritmo nem se reivindica sua distribuição.

Primeira variante: comprimento de q escolhido aleatoriamente entre pouco
mais da metade e 5/8 dos bits de n; crivo por mdc com primorial até 997,
potenciação modular dividida. Variante fast: q no menor comprimento
permitido, pré-filtro GMP antes de certificar. O teste provável é somente
um filtro na variante fast, não uma prova.

A família n-1 com fator primo maior que sqrt(n), e a restrição de testemunha a=2, não cobrem todos os primos:
portanto não equivale ao sorteio uniforme de candidatos ímpares do motor
original. A distribuição amostral abaixo não prova uniformidade.
Cada resultado gera q novo; amostras independentes podem coincidir.
Não usar este protótipo para chaves criptográficas sem auditoria específica.

Benchmark isolado no Windows (4 CPUs lógicas, g++ -O3, GMP 6.3.0).
Compara núcleo do motor original (filtro, sorteio aproximado e parâmetros
GMP atuais: 25 até 8192 bits e 2 acima) com protótipo; não inclui JNI,
arquivos de saída do app ou renderização. Um worker por thread, finalização
do primeiro resultado; ordem alternada por rodada. first_s mede chegada
do primeiro resultado; wall_s inclui parada dos workers. Timeout cooperativo,
potenciações modulares em andamento podem ultrapassar o prazo. Certificados
salvos em build/card-audit/provable_certificates.txt. O verificador de arquivo
tests/provable_prime_certificate_test.cpp também executa a função real de
primalidade do app.

## Aleatoriedade e validação

- 13 bits: 1.000 sorteios, 410 valores distintos; a população contém 464
  primos, e o número esperado de distintos em 1.000 sorteios uniformes
  independentes é 410,36. Contagem por décimo: 106,93,105,88,118,100,104,103,83,100.
- 128 bits: 500 sorteios, 500 distintos; contagem por décimo:
  56,42,59,47,39,57,48,51,49,52; qui-quadrado diagnóstico 7,4.
  Finais 1,3,7,9: 127,127,125,121.
- Todas as 1.500 amostras tiveram certificados verificados (13 bits: prova
  elementar). Testes de adulteração de número, base e subcertificado rejeitados.
  São diagnósticos da amostra, não demonstração de uniformidade.

## Tempos iniciais (segundos, até primeiro resultado)

| Bits | Threads | Rodada | Original | Certificado (variante inicial) |
|---:|---:|---:|---:|---:|
| 1024 | 1 | 1 | 0,101620 | 0,082133 |
| 1024 | 1 | 2 | 0,060253 | 0,072202 |
| 1024 | 1 | 3 | 0,046662 | 0,061148 |
| 2048 | 1 | 1 | 0,057824 | 0,993021 |
| 2048 | 1 | 2 | 0,563655 | 1,530649 |
| 2048 | 1 | 3 | 0,223167 | 0,041160 |
| 4096 | 1 | 1 | 4,859211 | 3,952170 |
| 4096 | 1 | 2 | 7,334762 | 5,694438 |

Medianas de 1024: 0,060253 e 0,072202; 2048: 0,223167 e 0,993021.
4096: 2 observações, média/mediana de 6,096987 e 4,823304.
Amostras pequenas; dispersão aleatória elevada, não permitem generalização.

## Tamanhos grandes: prazo cooperativo

| Bits | Threads | Rodada | Original: primeiro resultado ou timeout (s) | Certificado: primeiro resultado ou timeout (s) |
|---:|---:|---:|---|---|
| 8192 | 4 | 1 | 22,149119 (encontrado) | 25,099170 (timeout) |
| 8192 | 4 | 2 | 25,269445 (timeout) | 25,054452 (timeout) |
| 8192 | 8 | 1 | 25,625062 (timeout) | 25,106528 (timeout) |
| 8192 | 1 | 1 | 25,136407 (timeout) | 25,017868 (timeout) |
| 16384 | 4 | 1 | 22,622399 (timeout) | 20,087528 (timeout) |
| 32768 | 4 | 1 | 35,734682 (timeout) | 20,260201 (timeout) |

Prazo de 25 s para 8192, 20 s para 16384 e 32768.
Em 8192/4 a primeira busca original encontrou e passou na verificação
normal do app (1,248554 s adicional), 1281 candidatos; o encerramento de
todos os workers levou 22,613627 s. Em 8192, a variante certificada inicial
teve apenas 97–396 candidatos no nível superior por rodada; seus contadores
totais incluem trabalho recursivo e não são comparáveis diretamente ao
contador da geração original. Em 16384 e 32768, a variante inicial nem
chegou ao nível superior dentro do prazo. O prazo de 32768 original
foi excedido em 15,7 s porque a operação GMP não é preemptiva.
A máquina tem 4 CPUs lógicas; 8 threads não medem escalabilidade real de
um dispositivo com 8 núcleos. Timeout não significa ausência de primos.
Não há evidência de superioridade para substituir o motor atual.

### Variante fast

8192 bits, quatro threads, prazo 45 s: timeout em 45,230886 s, 2618
candidatos no nível superior e 11074 incluindo recursão. A taxa bruta
superior melhorou em relação à variante inicial, porém não houve resultado
dentro do prazo; não se pode calcular ganho de tempo por primo.
A amostra de distribuição anterior refere-se à variante inicial, não à fast.

Verificação independente dos certificados persistidos antes da última
rodada: 8 certificados (3 de 1024, 3 de 2048, 2 de 4096), 71 nós
recursivos, todos passaram tanto na prova exata quanto na função de
primalidade do app com parâmetro 25.

Comandos (PowerShell, diretório do projeto; requer g++ e GMP do computador):
```powershell
g++ -O3 -std=c++17 tests/provable_prime_benchmark.cpp -lgmpxx -lgmp -o build/card-audit/provable_prime_benchmark.exe
g++ -O3 -std=c++17 tests/provable_prime_certificate_test.cpp -lgmpxx -lgmp -o build/card-audit/provable_prime_certificate_test.exe
& build/card-audit/provable_prime_benchmark.exe distribution 128 500
& build/card-audit/provable_prime_benchmark.exe 8192 4 25 2
& build/card-audit/provable_prime_benchmark.exe 8192 4 60 1 fast-only
& build/card-audit/provable_prime_certificate_test.exe build/card-audit/provable_certificates.txt
```

Resultados detalhados em build/card-audit/provable-large-results.txt e
build/card-audit/provable-validation.txt. O arquivo de certificados é
acumulativo; alguns tamanhos não produziram nenhum valor dentro do prazo.

Última rodada fast: 8192 bits, quatro threads, prazo 60 s: timeout
em 60,286957 s, 2752 candidatos no nível superior e 10933 no total.
Revalidação dos oito certificados anteriores: 8/8, 71 nós aprovados.
Nenhum certificado de 8192 foi obtido nas seis buscas certificadas
limitadas (quatro da variante inicial e duas da fast).

Decisão: manter o gerador de produção. A geração certificada não demonstrou
latência competitiva em 8192 neste computador e sua amostragem é restrita.
Não há falhas de primalidade observadas nas saídas validadas; isso não
prova que a geração probabilística jamais possa aceitar um composto.
Próxima linha sugerida: harmonizar e medir a validação probabilística do
gerador e do teste externo, sem prometer certeza absoluta, e investigar
um modo de certificação separado (ou certificação de candidatos já sorteados)
antes de alterar o padrão de sorteio. A fatoração rápida/continuável ainda
não foi modificada nesta etapa.

## Pós-validação de números gerados pelo motor original

Sete valores de 8192 bits previamente gerados no Android e preservados em
build/gmp-android-audit/full-app-ui/verify-1.txt a verify-7.txt.
Compilação C++17 -O3 GMP 6.3.0 no Windows, 4 CPUs lógicas.
Não houve nova geração, nem alteração do motor de produção.

| Amostra | GMP 25 (s) | 4 Miller-Rabin adicionais, 4 threads (s) | Bits do produto dos fatores conhecidos de n-1 |
|---:|---:|---:|---:|
| 1 | 1,696691 | 0,656432 | 7 |
| 2 | 1,664702 | 0,755270 | 50 |
| 3 | 1,604243 | 0,763324 | 24 |
| 4 | 1,630842 | 0,860037 | 14 |
| 5 | 2,030660 | 0,679792 | 18 |
| 6 | 1,331579 | 0,882378 | 8 |
| 7 | 1,822321 | 0,741895 | 47 |

Medianas: 1,664702 s GMP 25 e 0,755270 s para quatro bases novas
sorteadas por rejeição e testadas em paralelo. Inclui sorteio das bases
e criação/encerramento das threads. Todas as amostras passaram em ambas
as verificações; dois pseudoprimos conhecidos (3215031751 e
3825123056546413051) foram rejeitados pelo conjunto de bases de controle.
Quatro testes adicionais são uma comparação experimental, não um
parâmetro final recomendado, e não constituem prova de primalidade.

A divisão exata de n-1 por todos os primos até 1.000.000 levou
0,081115–0,108434 s. O produto F dos fatores conhecidos teve 7–50 bits,
insuficiente para o critério de Pocklington F² > n. Todos os cofatores
restantes foram classificados como compostos pelo GMP; nenhum dos
sete números recebeu certificado exato por essa tentativa parcial.
Isso não impede certificação por outros algoritmos.

ECPP (Atkin–Morain) é apropriado para certificação de inteiros arbitrários
já gerados. PARI/GP documenta primecert e primecertisvalid:
https://pari.math.u-bordeaux.fr/dochtml/html-stable/Arithmetic_functions.html
Não há executável PARI/GP disponível para este teste; não foi medido ECPP.
O tempo dessa certificação não pode ser inferido do teste probabilístico.

Código: tests/prime_postvalidation_benchmark.cpp
Log: build/card-audit/prime_postvalidation_results.txt
