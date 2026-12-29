# Pendências da auditoria — prova, fatoração e intervalos

## Implementado nesta rodada
- Fatoração no card de primalidade usando divisões por primos pequenos, raiz quadrada,
  Pollard p-1 e Brent/Pollard rho. Só fatores comprovados entram na decomposição;
  o cofator exibido é o quociente exato pelo produto dos fatores comprovados.
  Após aproximadamente 3 s de fatoração, pausa cooperativa e escolha entre resultado
  parcial e busca completa. Cancelamento preserva fatores e cofator. A busca completa
  não tem prazo garantido; não promete fatorar sem limite computacional.
- Prova elíptica local por curvas CM com os nove discriminantes de classe um, implementada
  em GMP sem biblioteca nova. Verifica ponto sobre curva não singular, ordem prima
  comprovada e limite de Hasse. Busca limitada; não é fastECPP geral. O relatório
  identifica o método de prova quando concluído.
- Intervalos com largura superior a 10 milhões: crivo gera TXT incremental, reserva de
  disco, cancelamento e remoção de arquivo incompleto; leitura paginada diretamente
  do arquivo, exportação TXT. O limite numérico de 50 bilhões não foi reduzido.
- Aulas compartilhadas atualizadas: intervalo e teste de primalidade.

## Validação local
- ecpp_factor_test: 16/16 primos consecutivos de 65 bits aceitos pela busca elíptica,
  com fatores de ordem verificados por teste determinístico de 64 bits. Fatorações
  exatas de 360, 1000000016000000063 e 18446744073709551615; pausa/retomada e
  pausa/cancelamento testadas com tempo reduzido de teste e cofator exato.
- interval_stream_test: 70.435 primos em [1.000.000, 2.000.000], sequência idêntica
  ao crivo de referência e cancelamento remove o arquivo incompleto.
- primality_proof_test: números pequenos, primos de 64/65/127/128 bits e
  pausa/retomada/cancelamento nas provas de Mersenne.
- Dois números reais de 8.192 bits do iPhone (relatórios 12:42:56, original,
  e 12:24:04, Maurer) analisados sem reutilizar certificado: pausaram em
  16,50 s e 15,80 s de tempo total no Windows, respectivamente. Ambos
  retornaram primo provável após cancelamento, não prova concluída. O
  limite de 15 s conta a busca de prova após triagem e é cooperativo.

## Ainda não concluído
- APR-CL e ECPP geral/fastECPP. A busca elíptica limitada não substitui um
  algoritmo geral: pode não encontrar uma cadeia. PARI/GP (GPLv2+) e FLINT
  (LGPLv3+) têm implementações de referência; precisam de decisão de licença,
  obtenção das fontes e dependências para Android/iOS, integração de interrupção
  cooperativa e validação. Nenhuma dessas bibliotecas foi incluída.
- Testes completos nas interfaces Android/iOS, desempenho em celular e binários
  de produção. Não gerar APK/AAB ou enviar TestFlight antes da decisão do usuário.
- A auditoria histórica inclui melhorias adicionais de progresso/cancelamento
  em estatísticas, Legendre e Mersenne, e verificação de segurança. Não são
  declaradas concluídas por esta rodada. Plugin continua em etapa separada.
