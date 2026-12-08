# Prime Match por gerações

- Peças comuns continuam combinando pela cor original.
- A soma prima de peças comuns pontua e forma uma peça preta G1.
- As peças G1 não são coringas e só combinam com G1; G2 só com G2, e assim sucessivamente. Cada grupo tem ao menos três peças na mesma linha ou coluna, como no tabuleiro existente.
- Uma soma prima entre peças de geração pontua e promove o resultado: G1 → G2 → G3 etc.
- Uma soma composta entre peças de geração estoura o grupo, não dá pontos e mantém uma peça com o total exato na mesma geração/cor. Exemplo: G1 3 + 3 + 3 → G1 9, sem pontos. Depois G1 9 + 3 + 5 → G2 17.
- Uma soma composta de peças comuns conserva a regra anterior: abre espaço, sem pontos e sem criar uma geração.
- G1 é preta; G2 turquesa; G3 laranja; G4 azul acinzentado; G5 magenta; G6 verde-lima. Gerações seguintes têm cores calculadas e identificação textual G7, G8 etc. A combinação depende do identificador da geração, nunca apenas da semelhança visual da cor.
- Não há explosões de entorno/tabuleiro provocadas pelas gerações. Martelo, raios, lapidação e cópia de cor não destroem nem alteram peças de geração. Trocas e embaralhamento preservam seus valores e gerações.
- O resultado da soma e a geração ficam no histórico. Valores das peças usam inteiros de 64 bits no Android e iOS; somas que excedem esse limite são rejeitadas, preservando as peças, em vez de gerar um primo incorreto por truncamento. A pontuação mantém o limite anterior de inteiro de 32 bits.

## Verificações

O núcleo C++ compartilhado foi testado com grupos de três/quatro/cinco peças, rejeição de misturas entre gerações, promoção por soma prima, conservação do total composto na mesma geração, ausência de explosões cruzadas e valores acima de 32 bits. A compilação Java e C++ Android passou. A tela SwiftUI usa o mesmo núcleo e foi revisada; a compilação Xcode e a validação visual no iPhone não foram executadas neste ambiente Windows. Não foi gerado pacote iOS.
