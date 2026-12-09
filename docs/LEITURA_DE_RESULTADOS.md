# Apresentação de resultados e alternativa de leitura

## Caminho normal

Android prepara um arquivo e tenta abri-lo pelo MIME correto com um visualizador
instalado. HTML continua disponível para relatórios formatados. Acima de
500.000 caracteres, os resultados comuns são gravados diretamente em TXT,
evitando a conversão para HTML. Tutoriais HTML são preservados como HTML.
Preparação e gravação acontecem fora da interface.

O app tenta abrir o arquivo diretamente, com URI do FileProvider e permissão
de leitura. Não depende de `resolveActivity`, que pode não listar um leitor
devido às regras de visibilidade de aplicativos. Nunca apresenta HTML bruto
disfarçado de TXT: se não houver leitor de HTML, prepara um TXT real e tenta
esse formato antes de recorrer à visualização interna.

No iOS, o visualizador de arquivo que já existia continua sendo a primeira
opção. Arquivos grandes (acima de 500.000 bytes UTF-8) passam a TXT, sem
conversão para HTML. A gravação dos relatórios e do resultado por intervalo
ocorre fora da interface. Não é necessário instalar um aplicativo de HTML/TXT
no iPhone para essa visualização de arquivo.

## Exceções

Se não houver visualizador Android ou o lançamento falhar, a leitura interna
mostra o resultado. O botão **Não abriu? Ler no aplicativo** permite recuperar
um resultado quando outro app aceita abrir o arquivo, mas não consegue exibi-lo;
Android não informa ao app se o leitor externo de fato mostrou o documento.

A apresentação interna formatada também oferece leitura em texto. Se o
componente de páginas não estiver disponível ou falhar, é usado o leitor
nativo paginado. No iOS, falhas do carregamento HTML ou do processo de conteúdo
levam ao texto; o usuário também pode solicitar esse modo pelo botão correspondente.

O leitor de texto é criado apenas na exceção ou por solicitação. Exibe páginas
de até 24.000 unidades UTF-16, sem cortar pares de caracteres substitutos e sem
truncar o relatório. Os números continuam acessíveis nas páginas seguintes.
O modo de texto é para ler; salvar/compartilhar arquivos depende das opções
de exportação e dos destinos oferecidos pelo sistema.

## Tempo e validação

A orientação sobre HTML/TXT aparece em Primos por Intervalo. A redução de
trabalho vem de evitar formatação de listas extensas e de não preparar o
leitor alternativo no caminho normal. O limite escolhido é uma heurística;
não é uma garantia de tempo ou comparação medida com outros aplicativos.
Velocidade total também depende do cálculo, do volume de números e do leitor.

`tests/ResultTextPagesTest.java` verifica relatório vazio, resultado pequeno,
caractere Unicode no limite de página e resultado extenso, reconstruindo o
conteúdo integral. Está incluído no script de compilação/commit quando há
JDK local. Ainda é necessário testar aparelhos com e sem leitores compatíveis,
além do iOS com Xcode. Nenhum pacote ou envio é executado por esta alteração.
