# Prévia web: Resgate Espacial

Versão independente para navegador. Não altera os binários, o armazenamento
nem o processo de publicação do Android ou do iOS.

Na raiz do projeto, execute `node web-preview/build.mjs` com Node.js e um
compilador C++17 (`CXX` permite selecionar o compilador). O gerador importa
os dados do núcleo nativo e copia os recursos do app para `web-preview/dist`.
A simulação e a entrada do navegador são implementadas em JavaScript; os
sorteios usam amostras geradas pelo núcleo C++, não o sorteio nativo em tempo real.

Para verificar: `node --test web-preview/flight.test.mjs`.
Para jogar no Windows, execute `python -m http.server 8139 --bind 127.0.0.1 --directory web-preview/dist`
e abra [localhost:8139](http://localhost:8139/).
Sirva `dist` por HTTPS ou por `localhost` para testar a instalação e o modo
offline. A primeira abertura requer conexão. A prévia não compartilha
recordes ou progresso com o app nativo.
