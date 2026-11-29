# Refinamento visual 2.5D

28/11/2026 · `0.7.0-beta.18` · build 66 · debug local

O replay usa a tela inteira para desenhar os efeitos. A luz sai da moldura da carta, do retrato ou da mão medida. Eco-Lobo, Sentinela e Kael avançam em profundidade e o golpe fica ligado ao retrato atingido. A Guarda pinta uma barreira na lente, com aparência própria para bloqueio completo e dano parcial.

Pântano e Circuito ganharam molduras, terreno em relevo, marcos e feixes dos poderes. Selos e Antenas ganharam engrenagens, runas e setas desenhadas. O acabamento se adapta à era. A pintura do combate é compartilhada na passagem do planejamento para o replay, e as fases da Jornada mantêm uma transição curta.

## Instalação

O [APK debug assinado](../../.tooling/refinamento-25d/ressonancia-0.7.0-beta.18-refinamento-debug.apk) tem 56.422.120 bytes. A assinatura debug foi verificada com `apksigner`.

```powershell
adb install -r .tooling/refinamento-25d/ressonancia-0.7.0-beta.18-refinamento-debug.apk
```

O identificador do app é `br.com.ressonancia.game.debug`. SHA-256 do APK `44154FA1956D4F7E34226DEFED1A50EB88A800536A0B8D07E23C4994652EDA6A`.

## Validação na JVM e lint

| Tarefa | Aprovados | Ignorados | Falhas |
|---|---:|---:|---:|
| `:core:test` | 694 | 7 opt-in | 0 |
| `:server:test` | 51 | 0 | 0 |
| `:app:testDebugUnitTest` | 396 | 0 | 0 |

O `:app:lintDebug` terminou com 0 erros e 30 avisos.

O Floorplan foi atualizado por `scripts/floorplan.ps1`. O mapa cobre 440 arquivos e tem 440 descrições.

## Emulador Android API 26

O APK entregue passou em oito testes focados em 360 × 640 dp. A bateria exercitou o Canvas de software, os três golpes de NPCs, a Guarda, a vitória, o movimento reduzido, a manipulação dos anéis e as Provas em Solvarra e Voltéria com fonte 1,5×.

- [Eco-Lobo](refinamento-25d/api26/lente-eco-lobo.png) · [Sentinela](refinamento-25d/api26/lente-sentinela.png) · [Kael](refinamento-25d/api26/lente-kael.png)
- [Guarda completa](refinamento-25d/api26/lente-guarda.png) · [Guarda parcial](refinamento-25d/api26/lente-guarda-parcial.png) · [Movimento reduzido](refinamento-25d/api26/lente-guarda-parcial-reduzido.png)
- [Pântano](refinamento-25d/api26/prova-solvarra-pantano.png) · [Selos](refinamento-25d/api26/prova-solvarra-selos.png) · [Circuito](refinamento-25d/api26/prova-volteria-pantano.png) · [Antenas](refinamento-25d/api26/prova-volteria-selos.png)
- [Projétil de gelo](refinamento-25d/api26/prova-solvarra-projetil-gelo.png) · [Vitória](refinamento-25d/api26/vitoria-lente.png)

## Emulador Android API 36

As 13 verificações focadas passaram no APK entregue, com a tela configurada em 360 × 640 dp. Os testes compilaram os shaders de câmera e de materiais e também exercitaram o fallback Canvas. As capturas incluem fonte 1,5× e movimento reduzido.

- [Carta ativa](refinamento-25d/api36/01-rhen-gatilho.png) · [Brasa no impacto](refinamento-25d/api36/01b-impacto-brasa.png) · [Fusão](refinamento-25d/api36/04-fusao-prata.png) · [Promoção](refinamento-25d/api36/05-elo-ouro.png) · [Ponte](refinamento-25d/api36/06-ponte.png)
- [Eco-Lobo](refinamento-25d/api36/lente-eco-lobo.png) · [Sentinela](refinamento-25d/api36/lente-sentinela.png) · [Kael](refinamento-25d/api36/lente-kael.png) · [Vitória](refinamento-25d/api36/vitoria-lente.png)
- [Guarda completa](refinamento-25d/api36/lente-guarda.png) · [Guarda parcial](refinamento-25d/api36/lente-guarda-parcial.png) · [Movimento reduzido](refinamento-25d/api36/lente-guarda-parcial-reduzido.png)
- [Pântano](refinamento-25d/api36/prova-solvarra-pantano.png) · [Selos](refinamento-25d/api36/prova-solvarra-selos.png) · [Circuito](refinamento-25d/api36/prova-volteria-pantano.png) · [Antenas](refinamento-25d/api36/prova-volteria-selos.png) · [Projétil de gelo](refinamento-25d/api36/prova-solvarra-projetil-gelo.png)

A tarefa `:app:connectedDebugAndroidTest` passou em 13 de 13 casos focados, no APK entregue. A primeira tentativa com a suíte completa pelo Gradle foi interrompida pelo reinício do Android do primeiro AVD.

A suíte completa do APK entregue rodou via ADB em um AVD API 36 isolado. Dos 211 casos, 208 passaram na primeira execução, dois opt-in ficaram ignorados e um expirou ao encerrar a atividade de teste. `TechniqueCutInTest` passou em dois de dois casos na reexecução, completando a validação dos 209 casos ativos. [Gradle focado](../../.tooling/refinamento-25d/api36-gradle-compacto.log) · [Suíte completa](../../.tooling/refinamento-25d/api36-final-todos.log) · [Reexecução](../../.tooling/refinamento-25d/api36-reexecucao-tecnica.log).

## Abertura e medição do replay

O APK entregue abriu pela atividade principal no API 36, sem registro de crash ou ANR do app na abertura. Pela opção **Continuar aventura**, retomou um turno de referência em andamento e reproduziu suas 12 etapas até a vitória. O perfil do emulador foi restaurado e conferido por SHA-256. [Turno e resultado](refinamento-25d/medicao-api36/turnos.txt) · [Perfil restaurado](refinamento-25d/medicao-api36/perfil.txt).

A 360 × 640 dp e fonte 1,5×, o `gfxinfo` registrou 494 quadros, p95 de 89 ms e 13,36% de quadros com atraso enquanto outra suíte rodava na mesma máquina. Na segunda amostra, com um emulador e sem outra suíte, o replay concluiu as mesmas 12 etapas e registrou 546 quadros, p95 de 85 ms e 8,79% de quadros com atraso. Os percentis do `gfxinfo` medem latência de produção dos quadros. [Primeira medição](refinamento-25d/medicao-api36/1-gfxinfo.txt) · [Medição isolada](refinamento-25d/medicao-api36-isolada/1-gfxinfo.txt) · [Configuração](refinamento-25d/medicao-api36-isolada/ambiente.txt).

## Galaxy S25 Ultra via ADB Wi-Fi

O Galaxy SM-S938B (Android API 37) rodou com resolução de 1440 × 3120, densidade de 600 dpi, fonte 1× e animações ativas. O teste confirmou o SHA-256 de cada APK instalado e retomou a reprodução a 1× pelo botão **Continuar aventura**. O intervalo mediano entre quadros foi de cerca de 8,32 ms, equivalente a 120 Hz.

O Perfetto ligou os quadros da janela do jogo às apresentações no SurfaceFlinger. A janela de comparação vai do toque de retomada à última gravação do cursor do replay, conferida no save após cada execução. No replay, duas amostras por APK retomam o turno 3 desde a etapa 0 e chegam à vitória na etapa 12. As amostras de golpe reproduzem turnos confirmados com Eco-Lobo, Sentinela Lasca e Kael, além de Guarda integral contra Eco-Lobo e parcial contra a Sentinela. [Método do FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline) · [Coletor](../../.tooling/refinamento-25d/s25/medir.ps1) · [Consulta SQL](../../.tooling/refinamento-25d/s25/frames.sql).

### Diagnóstico e ajuste

O APK original ficou em 52,2 fps no Eco-Lobo e 51,2 fps na Sentinela. A thread da interface decodificou imagens durante os golpes e a saída do replay. Nas Guardas, a decodificação síncrona chegou a 36,5 ms. A recomposição do Compose chegou a 135,4 ms. A Sentinela também teve um pico de 75,5 ms em `CreateGraphicsPipeline` na thread de renderização. Os picos do pipeline Vulkan dependem do estado do cache gráfico de cada amostra. [Trace do Eco-Lobo](refinamento-25d/s25-original-eco-lobo/1-frames.csv) · [Trace da Sentinela](refinamento-25d/s25-original-sentinela/1-frames.csv) · [Trace da Guarda parcial](refinamento-25d/s25-original-guarda-parcial/1-frames.csv).

A interface prepara poses e máscaras de luz em segundo plano. As ilustrações das cartas do turno salvo começam a ser preparadas na tela inicial. O limite do cache de imagens da arena passou de 48 para 64 MiB. As transições de legenda e controles conservam o efeito de entrada e saída com menos trabalho de redimensionamento da arena. O diff da otimização fica nos cinco arquivos de interface.

O [APK otimizado e assinado](../../.tooling/refinamento-25d/ressonancia-0.7.0-beta.18-s25-debug.apk) mantém `0.7.0-beta.18`, build 66. Tem 56.429.197 bytes e SHA-256 `5E3D9E14444F7FF9116D991A58F75FC90DFB4E120B91D95DA2DB7E3002360B19`. A assinatura debug v2 foi verificada com `apksigner`.

### Comparação em aparelho

| Cenário | FPS médio original → otimizado | Intervalo p95 original → otimizado | Maior intervalo original → otimizado |
|---|---:|---:|---:|
| Replay, amostra 1 | 97,3 → 101,2 | 16,65 → 8,32 ms | 174,79 → 133,17 ms |
| Replay, amostra 2 | 97,3 → 98,5 | 8,32 → 16,64 ms | 216,40 → 158,13 ms |
| Eco-Lobo | 52,2 → 74,4 | 44,11 → 24,97 ms | 83,23 → 208,08 ms |
| Sentinela | 51,2 → 79,3 | 54,93 → 16,65 ms | 241,36 → 58,26 ms |
| Kael | 65,1 → 81,1 | 48,27 → 24,97 ms | 274,63 → 58,27 ms |
| Guarda integral | 61,2 → 75,5 | 58,26 → 16,64 ms | 249,68 → 58,25 ms |
| Guarda parcial | 64,8 → 71,1 | 37,46 → 16,65 ms | 241,37 → 66,58 ms |

Todos os cenários do APK otimizado ficaram acima de 60 fps na média da janela medida. A meta de 60 fps sustentados segue em P37. O Eco-Lobo e Kael ainda têm p95 de 24,97 ms, e a maior pausa do Eco-Lobo piorou na amostra otimizada. O Kael ainda teve uma decodificação na interface de 39 ms. Nas outras quatro amostras de golpe, o contador de decodificação síncrona ficou em zero na janela analisada até 450 ms após o último checkpoint. [CSV comparativo](refinamento-25d/s25-comparacao.csv) · [Replay otimizado](refinamento-25d/s25-otimizado-replay/1-frames.csv) · [Eco-Lobo otimizado](refinamento-25d/s25-otimizado-eco-lobo/1-frames.csv) · [Kael otimizado](refinamento-25d/s25-otimizado-kael/1-frames.csv).

O perfil do Galaxy foi restaurado e conferido por SHA-256. O APK otimizado ficou instalado e abriu novamente com o perfil restaurado. Duas tentativas foram interrompidas antes da captura quando a janela do jogo ainda estava sem foco. As coletas seguintes concluíram os mesmos casos com a espera de foco ajustada. [Última restauração](refinamento-25d/s25-otimizado-guarda-parcial/perfil.txt).

No APK recompilado, a JVM registrou 396 testes aprovados no app. Os resultados de motor e servidor foram reaproveitados pelo Gradle, com 694 e 51 aprovados e sete opt-in ignorados no motor. O lint teve 0 erros e 33 avisos. No emulador API 36 a 360 × 640 dp, 11 testes focados passaram, incluindo replay, golpes, Guarda, shader, Canvas e movimento reduzido com fonte ampliada. O Floorplan cobre 440 de 440 arquivos. [Testes de interface do APK otimizado](../../.tooling/refinamento-25d/s25/testes-visuais-api36.log).

## Reteste da pausa do Eco-Lobo no S25 Ultra

No trace da pausa de 208,08 ms, o primeiro quadro após **Continuar aventura** ocupou 200,41 ms na thread da interface. A composição do Compose levou 89,66 ms, incluindo a verificação inicial das classes da tela de luta, e a medição da árvore levou 70,72 ms. A troca de pose do bote aconteceu depois. O novo APK com o HUD compacto foi usado como referência do reteste. Em três partidas a frio, o primeiro quadro da interface voltou a ocupar 218,84–248,09 ms. O quadro ligado ao toque apareceu em 243,86–274,32 ms. [Detalhe da pausa](refinamento-25d/s25-otimizado-eco-lobo/pausa-208ms.csv) · [Trace da referência atual](refinamento-25d/s25-hud-base-eco-lobo/1-retomada.csv).

Quando existe um replay salvo, o app prepara a arte e mede a própria cena de combate na tela inicial. A cena fica fora da apresentação até o toque e passa a ocupar a tela sem reconstruir a árvore. A primeira implementação transferia a cena entre layouts e falhou no Compose. O APK final conserva a cena no mesmo layout durante a navegação. O coletor verificou que o cursor permaneceu na etapa salva até o toque. O ajuste é de preparação e apresentação da tela, com a geometria dos oponentes grandes e os mesmos arquivos de arte.

### Eco-Lobo com a mesma amostra salva

| Medida, três execuções por APK | Referência com HUD compacto | Cena preparada |
|---|---:|---:|
| Do toque à apresentação do quadro associado à entrada | 243,86–274,32 ms | 54,67–76,24 ms |
| FPS médio, do toque à gravação do último checkpoint | 50,25–59,31 | 84,96–98,02 |
| Intervalo p95 nessa janela | 33,29–44,93 ms | 16,65–25,38 ms |
| Intervalos acima de 17,5 ms por execução nessa janela | 6–8 | 3–5 |
| Maior intervalo entre quadros na janela, após o primeiro quadro | 66,59–91,60 ms | 66,58–74,91 ms |
| Maior intervalo nos 300 ms seguintes ao último checkpoint | 158,12–166,44 ms | 83,24–124,83 ms |

Os três turnos do Eco-Lobo concluíram na etapa 1. O APK final também reproduziu as 12 etapas do turno de referência até a vitória em duas retomadas, com médias de 96,53 e 99,02 fps, p95 de 8,32 ms e pausas de 216,38 e 183,10 ms. A meta de 60 fps sustentados continua aberta. [CSV do reteste](refinamento-25d/s25-retomada-comparacao.csv) · [Turnos do Eco-Lobo](refinamento-25d/s25-cena-pronta-eco-lobo/turnos.txt) · [Turnos de referência](refinamento-25d/s25-cena-pronta-replay/turnos.txt).

Nas duas capturas iniciadas antes da abertura, o tempo de lançamento do Android passou de 969–1.019 ms para 986–999 ms. Parte do trabalho passou para a tela inicial. Antes do toque, os maiores intervalos registrados nessa tela passaram de 16,65–33,30 ms para 124,82–133,15 ms. As medições de abertura são separadas da comparação dos três replays. [Abertura de referência](refinamento-25d/s25-hud-base-abertura/1-retomada.csv) · [Abertura com cena preparada](refinamento-25d/s25-cena-pronta-abertura/1-retomada.csv).

O [APK com a retomada preparada](../../.tooling/refinamento-25d/ressonancia-0.7.0-beta.18-s25-retomada-debug.apk) tem 56.441.110 bytes e SHA-256 `CD26733648CCF71A0AC16914E0278D34F74FB404276364C79C3C240904391E41`. A assinatura debug v2 foi verificada. O APK foi instalado e aberto no S25 Ultra, com o perfil restaurado e conferido por SHA-256. [Última restauração](refinamento-25d/s25-cena-pronta-replay/perfil.txt).

A verificação do APK final teve 397 testes aprovados na JVM, lint com 0 erros e 33 avisos e 15 testes focados no emulador API 36 a 360 × 640 dp. A atividade real também retomou e concluiu um turno do Eco-Lobo no emulador. O Gradle reaproveitou os resultados dos módulos de motor e servidor, com 694 e 51 aprovados e 7 opt-in ignorados no motor. O Floorplan cobre 440 de 440 arquivos. [Testes do APK final](../../.tooling/refinamento-25d/s25/testes-cena-pronta-api36.log).
