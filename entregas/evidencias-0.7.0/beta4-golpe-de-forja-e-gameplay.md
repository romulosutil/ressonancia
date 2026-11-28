# Beta.4 · Golpe de Forja e capturas de gameplay

26/11/2026 · `0.7.0-beta.4` · `versionCode 52`.

- O pedido de retirar “Golpe da força” foi aplicado à **ilustração do Golpe de Forja**, nome da carta no catálogo. A arte base e as imagens próprias de Bronze e Ouro saíram do app. A carta usa a ilustração provisória do Impacto do Alvorecer em todos os níveis. As três imagens ficam [arquivadas](../arte-flow-0.7.0/arquivadas-golpe-de-forja/) para o retrabalho. As 26 variantes das outras 13 cartas continuam no pacote.
- Na Coleção, o detalhe da carta mostra “Arte provisória” e os efeitos por nível. No AAB 52, os três arquivos retirados estão ausentes e a arte de Impacto do Alvorecer está presente. [Captura do detalhe no debug 52](golpe-de-forja-provisorio-52.png)
- Foram preparados [sete PNGs de gameplay para a loja](../play-store-0.7.0/gameplay/LEIA-ME.md). Cinco mostram partidas registradas no build 50 e dois mostram a montagem de baralho e a arte por nível do release 52. As imagens são capturas reais, em 1080 × 1920, conferidas visualmente.

## Verificação

- Gradle gerou o AAB e os APKs debug, release e de testes. `jarsigner` verificou o AAB, e `apksigner` verificou os APKs debug e release. O AAB tem 41.935.739 bytes e SHA-256 `D4056013CA8964253168A0490B6897555608782EBD1C02BB30F108201D48DE6E`. Os binários estão em `.tooling/alpha-52-release/`.
- JVM: app 379 testes, servidor 51 e motor 13 testes de resultados de referência (`*DigestGoldenTest`), sem falhas. A bateria completa do motor foi interrompida para priorizar o empacotamento. `lintRelease`: zero erros e sete avisos. A compilação dos testes Android exigiu corrigir o nome de um parâmetro e importar a asserção de visibilidade em `LargeFontWordSafeLabelsTest`.
- Emulador API 36: debug 52 instalado e detalhe do Golpe de Forja aberto. Release 52 instalado por atualização do release 51, com o mesmo horário da primeira instalação e a partida existente visível na tela inicial. Coleção, prévia da Muralha Rubra e montagem de baralho foram navegadas no release 52. Os quatro testes de `CardTierArtUiTest` passaram. A beta.4 teve navegação e captura em emulador. As partidas das capturas de combate são da beta.2 e o teste da beta.4 em aparelho físico segue pendente.

## Envio à Google Play

- Em 26/11/2026, cerca de 15h04 (Brasília), o build 52 e a mudança das capturas da ficha `pt-BR` foram enviados juntos para revisão. O upload do AAB foi iniciado no próprio [Teste fechado Alpha](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/tracks/4700794464944448341). A Console aceitou o pacote com SDK de destino 36 e mapeamento ReTrace.
- A ficha recebeu as sete capturas, na ordem do [conjunto de gameplay](../play-store-0.7.0/gameplay/LEIA-ME.md). As sete foram rotuladas por conterem arte produzida com IA, seguindo o critério adotado na beta.2. O ícone e o gráfico de recursos mantiveram seus rótulos.
- A [Visão geral da publicação](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/publishing) mostrou as duas mudanças em análise. A [página de pré-lançamento](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/pre-launch-report/overview) ainda não apresentou resultados do 52 na primeira consulta. O [registro do envio](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/publishing/submission-activity/2/details) confirmou a publicação das duas mudanças em 26/11 às 15h18 (Brasília). A faixa Alpha mostra o build 52 ativo e a ficha está no ar com as sete capturas. A nova consulta ao relatório continuava sem resultados, e a lista **Teste fechado MVP** permanecia desmarcada.
