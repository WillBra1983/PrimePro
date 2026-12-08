# Jogo dos Primos: áudio e metas

As metas agora são o dobro da fórmula anterior: fase 1 = 1.800 pontos,
fase 24 = 8.240 pontos. A quantidade de jogadas foi mantida. Atingir a
meta libera a conquista sem encerrar a partida; a pontuação pode continuar
aumentando até acabarem as jogadas, atualizando o recorde da fase.

Há três efeitos originais por evento: toque, primo, composto, sequência,
poder, nova geração e vitória. A seleção evita repetir a mesma variante
imediatamente. Os 21 WAVs mono ocupam aproximadamente 450 KB por plataforma.
Podem ser recriados com `python scripts/generate_match_sounds.py`.
São efeitos sintetizados, não gravações de voz nem música de fundo.

O reprodutor está preparado para clipes expressivos opcionais chamados
`ppf_voice_uau.wav`, `ppf_voice_incrivel.wav` e
`ppf_voice_sensacional.wav`. Esses clipes ainda não estão incluídos.
Não há substituição por fala robotizada. Ao adicioná-los ao iOS, também
será necessário incluí-los nos recursos do projeto Xcode.

Teste no aparelho: compare combinações comuns, primos e sequências;
experimente os poderes; confira volume, botão de som e interrupções;
alcance a meta com jogadas disponíveis e confira que a partida continua
e que a recompensa não é concedida duas vezes.

Nenhum pacote iOS, APK ou AAB é gerado por essa alteração.
