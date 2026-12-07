# Materiais urbanos estilizados

As fachadas de Manhattan e do prólogo usam o shader procedural CityFacade e quatro cores compartilhadas. Janelas são desenhadas em escala de metros, sem atlas fotográfico e sem mapas de normal ou reflexão. O antigo Facades-v1.png e seu meta foram removidos junto com as duas referências de carregamento.

ManhattanSurface usa cores sólidas e juntas largas de calçada. ManhattanLit usa iluminação Blinn-Phong com brilhos amplos nos veículos; a geração de cubemap e o probe exclusivo dos carros foram removidos. Os modelos dos carros, suas colisões, armas e interiores continuam em uso.

Esta etapa altera a direção visual e reduz recursos do cenário. Não aumenta a área navegável nem comprova ganho de FPS ou tamanho final do aplicativo: esses valores precisam ser medidos no aparelho e após a compilação iOS/Android.


## Veículos e cabines

`VehicleSurfaces-v1.png` é um atlas original gerado com a ferramenta integrada de imagens em 06/12/2026, para uso nos modelos 3D do projeto. Contém couro, metal fosco, alumínio e fibra de carbono; não contém uma fotografia de cockpit aplicada sobre a câmera. A importação limita o atlas a 1024 px, com mipmaps e compressão ASTC 6x6 no celular.

O cenário mantém iluminação simples; carros e superfícies selecionadas das naves usam VehicleFinish com resposta física e um ambiente de reflexão de 64 px compartilhado por cena. Não há captura de reflexos por quadro. Isso substitui a simplificação inicial de todos os materiais e concentra mais custo visual nos veículos. As costuras, armações e painéis fixos do cockpit são agrupados para reduzir chamadas de desenho; volante e controles móveis permanecem separados.

O antigo shader CabinAlloy foi removido após a migração de seus chamadores. Os modelos são construídos por malhas e materiais próprios, sem modelos AAA licenciados. A referência enviada orienta modelagem e acabamento; não representa uma captura do jogo.


## Modelo de carro com interior

A versão atual usa também `Resources/Vehicles/PrimeConcept.glb`, adaptação do Car Concept de Eric Chadwick, copyright 2024 Darmstadt Graphics Group GmbH, CC BY 4.0. Consulte `Resources/Vehicles/ATTRIBUTION.txt` e os créditos no menu de pausa. A origem intacta está em `ArtSources/CarConcept`; o arquivo usado pelo jogo omite as malhas de emblema e placa e desativa a textura emissiva de marcas. O importador oficial Unity glTFast 6.21.0 gera os recursos nativos no Editor, sem baixar modelos durante o jogo. Carros próximos usam esse modelo e os distantes usam a silhueta procedural. A física do jogador mantém a configuração anterior; as rodas visuais são adaptadas à suspensão.

O painel de referência enviado pelo usuário continua sendo uma direção de arte, não uma captura ou promessa de equivalência do resultado no celular.
