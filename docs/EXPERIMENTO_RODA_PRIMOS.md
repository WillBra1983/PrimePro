# Experimento de sorteio por roda (PrimeProFast)

O motor sorteia um índice uniforme de todos os candidatos coprimos com 30030 (5760 resíduos), usando rejeição de índices fora da faixa. As extremidades do intervalo de bits são contabilizadas exatamente. A enumeração exaustiva de 5–17 bits e amostras até 33000 bits passaram. Isso preserva os candidatos possíveis; o primeiro resultado de múltiplos workers não é uma garantia formal de distribuição uniforme dos primos finais.

## Plugin experimental

O executável `plugin-mcp/build/ppf-worker-wheel.exe` foi compilado e usado por um cliente MCP local. O modo da roda é opcional (`PPF_FAST_WHEEL=1`); a versão candidata Docker conserva o padrão anterior de primorial e crivo por lotes, com a roda desativada (`PPF_FAST_WHEEL=0`) devido aos resultados iniciais. O plugin publicado permanece inalterado até um deploy explícito do contexto privado `plugin-mcp/experimental/release-candidate/`.

Teste comparativo local (sem Render):

```powershell
& .\plugin-mcp\experimental\test-wheel.ps1 -Bits 2048,4096,8192 -Rounds 3 -Threads 6
```

O log distingue candidatos aceitos pelo sorteio, reamostragens de índices, testes GMP e tempos de preparação/filtragem/primalidade. Em modo de lotes, candidatos pré-gerados podem não chegar ao GMP; não comparar a contagem de tentativas diretamente com a antiga.

## iOS experimental

O workflow iOS App Store aceita `prime_search_mode`:

- 0: original (padrão de compilação automática e manual).
- 1: roda + filtro original.
- 2: roda + filtros agrupados.
- 3: roda + filtros agrupados + primorial + crivo por lotes (somente mediante seleção explícita).

Somente a geração aleatória nativa moderada (13–8192 bits) tem a nova estratégia; a seleção de threads e a precisão existente são mantidas. O Android e as outras funções permanecem com a estratégia anterior. Os quatro modos passaram os testes de geração/cancelamento do motor em Windows; a compilação Xcode e as medições no aparelho ainda precisam ser executadas.

## Primeiro resultado

MCP local, 6 threads, roda + lotes: 1024 bits ×3 = 0,531 s; 2048 bits ×3 = 1,103 s; 4096 bits ×1 = 1,374 s; 8192 bits ×1 = 67,718 s. Todos revalidados com GMP50. A comparação de duas buscas independentes de 2048 bits por configuração mostrou que o método antigo agrupado foi mais rápido nessa amostra pequena; não há evidência suficiente de melhora de desempenho. Não promover o experimental como comprovadamente mais rápido.
