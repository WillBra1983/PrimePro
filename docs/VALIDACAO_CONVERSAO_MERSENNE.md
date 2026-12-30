# Conversão decimal de números de Mersenne

## Histórico

O commit `1da945f` conserva o código Java anterior em `MainActivity.java`:
`BigInteger.ONE.shiftLeft(p).subtract(BigInteger.ONE)`. O relatório antigo
convertia o número para string mais de uma vez e ainda chamava um teste de
primalidade. A tabela então terminava em p = 82.589.933 (24.862.048 dígitos).
O tempo de cinco segundos lembrado pelo usuário não foi recuperado de um log.

O commit `a41c136` usa GMP, com `mpz_setbit` e `get_str`; o relatório
limitava a expansão decimal a p = 1.000.000.

## Experimento local (Windows, GMP)

Conversão em memória, sem escrita; os resultados das versões paralelas
foram comparados integralmente à string serial:

| Expoente | Serial | 2 threads | 4 threads | 8 threads |
| --- | ---: | ---: | ---: | ---: |
| 82.589.933 | 13,2123 s | 6,43867 s | 7,14621 s | 7,8946 s |
| 136.279.841 | 26,5843 s | 16,5175 s | — | — |

O cálculo binário isolado levou 0,0231 s e 0,0192 s, respectivamente.

## Implementação

Para conversões com pelo menos dois milhões de dígitos, em máquinas
com mais de um núcleo disponível (ou contagem de núcleos desconhecida),
dividir N exatamente por 10^k obtém quociente Q e resto R. Os valores são
convertidos simultaneamente. Escrever Q e depois R com zeros à esquerda
até k dígitos produz a expansão decimal exata de N, sem concatenar um
novo buffer gigante. Se a preparação paralela falhar, a escrita ainda
não começou e usa-se a rotina serial GMP original. Conversões menores
continuam seriais. A geração e a primalidade dos demais cards não mudam.

Teste da rotina real de conversão e escrita TXT:

| Expoente | Dígitos | Execução 1 | Execução 2 |
| --- | ---: | ---: | ---: |
| 1.000.000 | 301.030 | 0,0750 s | 0,0527 s |
| 7.000.000 | 2.107.210 | 0,3744 s | 0,3609 s |
| 82.589.933 | 24.862.048 | 6,9357 s | 9,4276 s |
| 136.279.841 | 41.024.320 | 11,9131 s | 12,5000 s |

O teste verifica a igualdade decimal integral até 7 milhões de bits,
e a quantidade de dígitos e o resíduo modular do arquivo completo para
os dois recordes. O benchmark em memória verifica a igualdade integral
nos dois recordes. Conversão decimal não equivale a uma prova de primalidade.

Os resultados correspondem ao computador, não a tempos medidos no Android
ou iOS. As duas plataformas compartilham o mesmo código C++; ainda é
necessário testar o uso de memória e a velocidade nos aparelhos.

Referência do recorde: https://www.mersenne.org/primes/press/M136279841.html
