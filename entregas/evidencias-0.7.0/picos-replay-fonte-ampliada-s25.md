# Picos do replay e fonte ampliada no Galaxy S25 Ultra

27 de novembro de 2026 · debug `0.7.0-beta.8` (build 56) · Galaxy S25 Ultra SM-S938B, API 37

## Confirmar ações com fonte 1,5

O SHA-256 do APK no aparelho coincidiu com o APK debug 56 entregue. O teste instrumentado `longPlanKeepsBothButtonsVisibleAtLargeFontSize` passou com a fonte do Android em 1,5. A revisão abriu com três ações e 18 avisos simulados. **Editar** e **Confirmar ações** apareceram ao abrir o plano. O teste tocou em **Confirmar ações** e verificou uma única chamada de confirmação. [Saída da instrumentação](confirmacao-replay-s25/fonte-150-galaxy-instrumentacao.txt)

Na interface normal do jogo, um perfil de teste abriu a revisão do turno final da Matilha na vila usando só toques. Os dois botões ficaram inteiros no rodapé assim que a janela abriu. Na escala 1,5, o rótulo quebra a palavra **Confirmar** entre o «m» e o «a». O botão aceitou o toque e iniciou o replay, que terminou em 12/12 etapas com vitória. A fonte voltou a 1,0 e o save original foi restaurado e conferido arquivo a arquivo por SHA-256. [Captura com fonte ampliada](confirmacao-replay-s25/confirmar-acoes-fonte-150.png)

## Replay de referência

Três retomadas do mesmo turno final, a 1× e com a fonte em 1,0, da taverna à vitória. O comando `gfxinfo` contou os quadros da janela completa em cada rodada. O FrameTimeline do Android permitiu localizar os quadros na entrada e no decorrer do replay. O trace da retomada 1 alcançou os primeiros 3,0 s. As retomadas 2 e 3 registraram também a conclusão. [FrameTimeline do Android](https://perfetto.dev/docs/data-sources/frametimeline)

| Retomada | Quadros fora do prazo em `gfxinfo` | p95 / p99 em `gfxinfo` | Primeiro quadro do replay no FrameTimeline | Maior quadro após 500 ms no trecho gravado |
| --- | ---: | ---: | ---: | ---: |
| 1 | 16/435 (3,68%) | 30 / 61 ms | 327 ms | 44 ms |
| 2 | 15/440 (3,41%) | 25 / 77 ms | 407 ms | 41 ms |
| 3 | 14/439 (3,19%) | 25 / 57 ms | 268 ms | 59 ms |

- **Entrada.** O primeiro quadro foi o maior nas três retomadas. A thread principal passou de 215 a 355 ms no primeiro `doFrame`. Dentro dos primeiros 500 ms, houve oito decodificações de imagem na interface, somando de 68 a 152 ms por rodada. Entre elas estavam o fundo da vila (768 × 1376) e a arte do Eco-Lobo (1142 × 1378). O primeiro desenho da `RenderThread` levou de 47 a 66 ms e incluiu o envio de texturas à GPU. O cache do build 56 reaproveita as ilustrações das cartas. O cenário e os inimigos usam carregadores separados.
- **Depois da entrada.** Houve atrasos pontuais nas transições, inclusive trechos de recomposição de 24 a 27 ms no início de novas etapas. O maior quadro observado depois dos primeiros 500 ms variou de 41 a 59 ms. As sincronizações individuais de arquivos F2FS na interface chegaram a 2,9 ms. O trace mede essa etapa da gravação. O custo total de preparar e serializar o save ficou sem medição isolada.
- **Conclusão.** Nas duas retomadas com trace até o fim, a abertura do botão dourado de vitória coincidiu com uma decodificação de 23,5 a 25,0 ms na thread principal. A imagem de 1983 × 793 tem a dimensão de `ui_solvarra_button.webp`. Na captura anterior do mesmo build ela levou 29 ms na conclusão.

## Replay ao confirmar no combate

A primeira captura desse caminho alcançou cerca de um segundo de replay. A entrega do toque de confirmação ocupou 75,5 ms na interface e o primeiro quadro levou 196 ms. A decodificação do fundo e do Eco-Lobo apareceu nesse quadro também.

Uma segunda rodada capturou as 12 etapas, com a janela de `gfxinfo` iniciada imediatamente antes do toque. Foram 13 de 445 quadros fora do prazo (2,92%), p95 de 25 ms e p99 de 61 ms. O FrameTimeline mediu 347 ms no primeiro quadro. Entre o fim dos primeiros 500 ms e a chegada do botão de vitória, o maior quadro levou 44 ms. O quadro do botão levou 72 ms, com 30,4 ms de decodificação da imagem de 1983 × 793 na interface. [Resumo do trace completo](confirmacao-replay-s25/perfetto-confirmacao-integral.csv)
