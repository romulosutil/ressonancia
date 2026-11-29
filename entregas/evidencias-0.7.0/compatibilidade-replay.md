# Arena e replay no Android

## Inimigos maiores no replay · 0.7.0-beta.18

28/11/2026 · build 66. As miniaturas da mão ficam mais baixas no replay, e os intervalos entre seções passam de 8 para 4 dp. O palco usa a altura recuperada para ampliar os inimigos com os pés no piso. A carta central mantém as dimensões e o banner fica em sua própria faixa. A mão que o jogador usa para planejar continua com a apresentação da tela de combate.

APK debug assinado com Android Debug v2. SHA-256 `7db9834add0f190876ba988c8a99f273e8f20bce3182b3d482c2d6bc8ebdad6d`. Instalação via `adb -s <serial> install -r <arquivo.apk>`. [Baixar beta.18](../../.tooling/p37/ressonancia-0.7.0-beta.18-debug.apk) · [SHA-256](compatibilidade-replay/apk-sha256-build66.txt) · [Assinatura](compatibilidade-replay/apksigner-build66.txt).

Em 360 × 640 dp, a carta ocupou a mesma escala em ataque e apoio que no build 65. A comparação dos recortes da carta acompanhou seu deslocamento vertical de 30 dp, com a largura e a altura preservadas. O dano aparece junto do Kael e o banner tem sua própria área. [Impacto do Alvorecer](compatibilidade-replay/build66/api-36/replay-ataque.png) · [Elo de Inspiração](compatibilidade-replay/build66/api-36/replay-apoio.png).

A 320 × 568 dp, o teste confirmou espaço para a pose do Kael e o encaixe da carta abaixo do sprite. A altura da imagem do Kael em repouso, estimada pela correspondência da arte com as duas capturas de apoio de 640 × 1136 px, passou de cerca de 72 para 138 pixels. [Impacto em 320 dp](compatibilidade-replay/build66/api-36/replay-ataque-320dp.png) · [Apoio em 320 dp](compatibilidade-replay/build66/api-36/replay-apoio-320dp.png) · [Log da tela compacta](compatibilidade-replay/build66/api-36/fluxo-320dp.txt).

Passaram 28 casos nas APIs 26–32 e 16 no API 36, incluindo 320 × 568 dp, fonte a 150%, movimento reduzido e impacto. As primeiras rodadas em API 28 e 36 tiveram tempo limite na captura de quadros. Os retestes passaram após liberar a memória do daemon ocioso de compilação. [Matriz de emuladores](compatibilidade-replay/build66/) · [Reteste no API 28](compatibilidade-replay/build66-reteste/api-28/instrumentacao.txt) · [Reteste do fluxo no API 36](compatibilidade-replay/build66/api-36/fluxo-reteste.txt) · [Efeitos no API 36](compatibilidade-replay/build66/api-36/efeitos.txt).

App com 387 testes JVM aprovados. Motor com 694 aprovados e sete ignorados e servidor com 51 aprovados, com resultados reaproveitados para os dois módulos. Goldens 18/18, lint com 0 erros e nove avisos, Floorplan com 430/430 arquivos descritos. O Galaxy estava desconectado do ADB. A medição em aparelho dessa revisão permanece pendente.

## Carta em destaque · 0.7.0-beta.17

28/11/2026 · build 65. No replay a 360 × 640 dp com fonte padrão, a altura da carta passa de cerca de 77 para 104 dp. A moldura tem espaço para o título. O palco reserva mais altura para a carta e adapta o encaixe à altura da tela e ao tamanho da fonte. [Elo de Inspiração no API 36](compatibilidade-replay/build65/api-36/replay-apoio.png).

APK debug assinado com Android Debug v2. SHA-256 `c1aab6cf252b1eae82422c646697d5230f8485e38d05246c479c0d7d933d7e1d`. Instalação via `adb -s <serial> install -r <arquivo.apk>`. [Baixar beta.17](../../.tooling/p37/ressonancia-0.7.0-beta.17-debug.apk) · [SHA-256](compatibilidade-replay/apk-sha256-build65.txt) · [Assinatura](compatibilidade-replay/apksigner-build65.txt).

O APK conferiu pelo SHA-256 em todos os AVDs. Passaram 28 casos nas APIs 26–32 e 16 no API 36. A rodada do API 36 incluiu fonte a 150%, movimento reduzido e dois casos a 320 × 568 dp. A carta ficou entre os inimigos e a faixa de turno nos casos de ataque e apoio. Três regiões expostas da pintura mantiveram os mesmos pixels entre as capturas de ataque e apoio. Em 320 × 568 dp, o palco dos inimigos tem menos altura. [Logs do build 65](compatibilidade-replay/build65/) · [Fluxo em 320 dp](compatibilidade-replay/build65/api-36/fluxo-320dp.txt) · [Apoio em 320 dp](compatibilidade-replay/build65/api-36/replay-apoio-320dp.png).

App com 387 testes JVM aprovados. Motor com 694 aprovados e 7 ignorados e servidor com 51 aprovados, com resultados reaproveitados para os dois módulos. Goldens 18/18 e lint sem erros, com nove avisos. Floorplan com 430/430 arquivos descritos.

A rodada da beta.17 usou emuladores. O Galaxy estava desconectado do ADB e os números de fluidez abaixo pertencem à beta.16.

## Carta no centro · 0.7.0-beta.16

28/11/2026 · build 64. A carta ativa entra no centro, entre os inimigos e o banner de turno, com a moldura pintada sobre a arena. Os controles do replay dividem uma linha para abrir espaço à carta. A dupla aparece nos retratos e a pintura continua fixa.

O APK debug tem assinatura Android Debug v2 e SHA-256 `f9de6e767824e17fda705876091817f3ba3a6edda1c45eff3d529f33e3aa79e6`. Para instalar, execute `adb -s <serial> install -r <arquivo.apk>`. [Baixar beta.16](../../.tooling/p37/ressonancia-0.7.0-beta.16-debug.apk) · [SHA-256](compatibilidade-replay/apk-sha256-build64.txt) · [Verificação da assinatura](compatibilidade-replay/apksigner-build64.txt).

As capturas de ataque e apoio no API 36 mostram a carta abaixo do sprite. Três regiões livres da pintura tiveram pixels idênticos entre os dois quadros. [Ataque de Rhen](compatibilidade-replay/build64/api-36/replay-ataque.png) · [Apoio de Ilsa](compatibilidade-replay/build64/api-36/replay-apoio.png).

### Fluidez com a carta central

Três amostras no Galaxy S25 Ultra (API 37), com o mesmo turno a 1× e a mesma janela de 4,3 s. Em duas delas, a partida avançou após o resultado. Os toques extras vieram mais de oito segundos após o início do trace, fora da janela analisada. O perfil original do aparelho foi restaurado e conferido pelo SHA-256. [Conclusão dos turnos](compatibilidade-replay/s25-build64/comprovacao-turnos.txt).

| Amostra | FPS médio | p95 | p99 | Maior intervalo | Intervalos > 16,67 ms | Entrada |
|---|---:|---:|---:|---:|---:|---:|
| 1 | 100,38 | 8,32 ms | 82,80 ms | 133,16 ms | 10 | 247,74 ms |
| 2 | 104,55 | 8,32 ms | 70,24 ms | 99,87 ms | 10 | 195,95 ms |
| 3 | 104,29 | 8,32 ms | 49,93 ms | 108,19 ms | 11 | 201,96 ms |

A carta central manteve o p95 de 8,32 ms. A entrada variou de 196 a 248 ms e ainda concentrou trabalho de composição e medição do layout. A cadência média no S25 Ultra ficou acima de 60 FPS, com interrupções nos piores quadros. A medição em um aparelho intermediário permanece pendente. [Amostra 1](compatibilidade-replay/s25-build64/1-resumo.csv) · [Amostra 2](compatibilidade-replay/s25-build64/2-resumo.csv) · [Amostra 3](compatibilidade-replay/s25-build64/3-resumo.csv).

### Testes com a carta central

O APK instalado conferiu com o SHA-256 do arquivo em cada API de 26 a 32. Passaram 28 casos, quatro por API, cobrindo replay confirmado, cooperativo, movimento reduzido e Canvas de compatibilidade para fogo e gelo. [API 26](compatibilidade-replay/build64/api-26/instrumentacao.txt) · [API 27](compatibilidade-replay/build64/api-27/instrumentacao.txt) · [API 28](compatibilidade-replay/build64/api-28/instrumentacao.txt) · [API 29](compatibilidade-replay/build64/api-29/instrumentacao.txt) · [API 30](compatibilidade-replay/build64/api-30/instrumentacao.txt) · [API 31](compatibilidade-replay/build64/api-31/instrumentacao.txt) · [API 32](compatibilidade-replay/build64/api-32/instrumentacao.txt).

No API 36, 14 casos passaram. O teste de fluxo verificou o centro horizontal da carta e o espaço entre a carta, os inimigos, as intenções e o banner. A regressão de efeitos passou com fonte a 150% e movimento reduzido. [Fluxo e interação](compatibilidade-replay/build64/api-36/fluxo.txt) · [Efeitos e poses](compatibilidade-replay/build64/api-36/efeitos.txt).

App com 387 testes JVM aprovados. Motor com 694 aprovados e 7 ignorados e servidor com 51 aprovados, com resultados reaproveitados. Os 18 digests de referência conferem. Lint com 0 erros e 15 avisos, seis deles em sugestões de atualização de dependências. Floorplan com 430/430 arquivos descritos.

## Arena fixa · 0.7.0-beta.15

28/11/2026 · build 63 · APK debug assinado com Android Debug (v2).

[Baixar o APK](../../.tooling/p37/ressonancia-0.7.0-beta.15-debug.apk) · [SHA-256](compatibilidade-replay/apk-sha256-build63.txt) · [Verificação da assinatura](compatibilidade-replay/apksigner-build63.txt)

SHA-256: `ef87cf1feee6adffe249f82d73984eaebc40505a5ad150dd2acfffaa2fb320fb`. O Android aceita a atualização sobre a beta.14 com a mesma assinatura debug. Para instalar via USB ou emulador, execute `adb -s <serial> install -r <arquivo.apk>`.

## Ajustes da arena

Rhen e Ilsa aparecem nos retratos junto à vida e à Guarda. A pintura usa escala uniforme e mantém o mesmo ponto de apoio do piso durante o encontro. Inimigos, carta ativa e impactos se movem em suas camadas. No replay, a leitura do tempo dos golpes passou para o desenho e as transformações das camadas. O Compose continua atualizando o HUD quando muda a etapa ou o estado exibido.

No API 36, três regiões expostas do cenário tiveram pixels idênticos entre as capturas de ataque e apoio. Os retratos e os nomes dos heróis ficaram abaixo da faixa de turno. [Ataque de Rhen](compatibilidade-replay/build63/api-36/replay-ataque.png) · [Apoio de Ilsa](compatibilidade-replay/build63/api-36/replay-apoio.png).

## Fluidez no Galaxy S25 Ultra

O Galaxy S25 Ultra (SM-S938B, API 37) rodou os dois APKs debug na resolução de 1440 × 3120, fonte padrão e tela observada a 120 Hz. Cada amostra reproduziu a 1× o turno 3 de um salvamento preparado, com 12 etapas até a vitória. Cada APK teve duas amostras completas, coletadas sem gravar a tela. Amostras com interação adicional ou sem confirmação do fim foram descartadas. O perfil original foi restaurado e conferido por SHA-256.

A janela comum de 4,3 s começa no toque que abre o replay. A média de FPS é calculada entre o primeiro e o último quadro apresentado nessa janela. Os percentis medem o intervalo entre apresentações da camada do app pelo SurfaceFlinger. O tempo de entrada mede do toque à primeira apresentação. [Método de medição do Perfetto](https://perfetto.dev/docs/data-sources/frametimeline).

| Build · amostra | FPS médio | p95 | p99 | Maior intervalo | Intervalos > 16,67 ms | Entrada |
|---|---:|---:|---:|---:|---:|---:|
| 62 · 1 | 98,89 | 16,65 ms | 50,02 ms | 149,80 ms | 13 | 253,52 ms |
| 62 · 2 | 98,93 | 16,64 ms | 58,26 ms | 133,16 ms | 12 | 242,86 ms |
| 63 · 1 | 105,50 | 8,32 ms | 61,42 ms | 99,88 ms | 9 | 185,08 ms |
| 63 · 2 | 103,58 | 8,32 ms | 68,91 ms | 124,83 ms | 10 | 188,98 ms |

O p95 da recomposição caiu de 5,58–5,77 ms para 1,31–1,47 ms. O maior marcador `DrawFrames` das duas amostras caiu de 77,24 para 33,82 ms. A medição do layout na entrada ainda chegou a 63 ms, e houve picos de recomposição entre batidas. O p99 piorou nas amostras do build 63. A cadência média ficou acima de 60 FPS no S25 Ultra, com interrupções nos piores quadros.

[Build 62, amostra 1](compatibilidade-replay/s25-baseline/1-resumo.csv) · [Build 62, amostra 2](compatibilidade-replay/s25-baseline/2-resumo.csv) · [Build 63, amostra 1](compatibilidade-replay/s25-build63-reteste/1-resumo.csv) · [Build 63, amostra 2](compatibilidade-replay/s25-build63-reteste/2-resumo.csv)

A validação de 60 FPS sustentados em um Android intermediário segue aberta em P37. O único telefone disponível foi o Galaxy S25 Ultra. A matriz de emuladores cobre execução e compatibilidade gráfica.

## Compatibilidade e regressões

Os AVDs x86_64 usam imagens oficiais Android e tela ajustada a 360 × 640 dp. A suíte cobre efeitos de ações confirmadas no replay, desenho de fogo e gelo em Canvas de software, visibilidade da carta jogada pelo parceiro e replay cooperativo com movimento reduzido. A instalação confere o SHA-256 do APK em cada AVD.

| Android | API | Casos aprovados | Log |
|---|---:|---:|---|
| 8.0 | 26 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-26/instrumentacao.txt) |
| 8.1 | 27 | 4/4 | [Instrumentação](compatibilidade-replay/build63-api27-final2/api-27/instrumentacao.txt) |
| 9 | 28 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-28/instrumentacao.txt) |
| 10 | 29 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-29/instrumentacao.txt) |
| 11 | 30 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-30/instrumentacao.txt) |
| 12 | 31 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-31/instrumentacao.txt) |
| 12L | 32 | 4/4 | [Instrumentação](compatibilidade-replay/build63/api-32/instrumentacao.txt) |

O API 27 precisou de um AVD novo. O primeiro abriu com o armazenamento compartilhado desmontado e dois casos pararam na gravação de PNG. Na instância nova, o volume montou e os quatro casos passaram.

Capturas do Canvas em execução no replay. [Brasa no API 26](compatibilidade-replay/build63/api-26/01b-impacto-brasa.png) · [Cristal no API 26](compatibilidade-replay/build63/api-26/03b-impacto-cristal.png) · [Brasa no API 32](compatibilidade-replay/build63/api-32/01b-impacto-brasa.png) · [Cristal no API 32](compatibilidade-replay/build63/api-32/03b-impacto-cristal.png).

Também passaram 14 casos no API 36. Foram seis de fluxo e interação e oito de efeitos e poses, incluindo a compilação do shader AGSL, fonte a 150% e movimento reduzido. [Fluxo e interação](compatibilidade-replay/build63/api-36/fluxo.txt) · [Efeitos e poses](compatibilidade-replay/build63/api-36/efeitos.txt).

Na JVM, app com 387 testes aprovados, motor com 694 aprovados e 7 ignorados e servidor com 51 aprovados. Gradle reaproveitou os resultados do motor e do servidor. Os 18 digests de referência conferem. Lint com 0 erros e 9 avisos. Floorplan regenerado com 430/430 arquivos descritos.
