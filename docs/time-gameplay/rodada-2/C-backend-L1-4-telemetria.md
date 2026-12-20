# Trilha C · L1-4 · Telemetria local de ritmo e retenção (MOB-1 ≡ PR-1)

Data: 20/12/2026 · Trabalhador: backend, trilha C · Base: `main` em `9657b15`, com outros trabalhadores editando em paralelo. Sem commit.

## Resumo

O app agora mede sessões, retorno D1/D3/D7, o funil das jornadas por ato, as lutas, o planejamento e a reprodução de cada turno e os passes do aparelho na dupla. Tudo fica num **arquivo próprio do aparelho**, fora do save da jornada. Ele só entra no relatório **no momento da exportação**, no campo `productTelemetry`. Não há rede, permissão nova nem dado pessoal: só datas, durações e ids do jogo. Nenhuma regra, RNG, bot ou prévia lê esses dados, e o save sai byte a byte igual com ou sem o registro (teste abaixo).

## Eventos e campos medidos

| O quê | Como é medido | Onde fica |
|---|---|---|
| Primeira abertura | Primeiro `ON_START` com o registro vazio | `firstOpenEpochMs`, `firstOpenDay` |
| Dias ativos | Dia local (epoch day, fuso do aparelho) de cada sessão e de cada marco | `activeDays[]` |
| Sessões | `ON_START` abre e `ON_STOP` fecha. Uma volta em menos de 30 min retoma a mesma sessão (rotação, troca rápida de app). Se o processo morre em primeiro plano, a sessão fecha na abertura seguinte com o último instante gravado (`recovered`) | `sessionCount`, `sessions[]` (`startEpochMs`, `startDay`, `endEpochMs`, `foregroundMs` monotônico) |
| D1/D3/D7 | Retorno clássico: houve sessão exatamente no dia 1, 3 ou 7 depois da primeira abertura. Fica `PENDING` até o dia terminar | Calculado na exportação: `d1`, `d3`, `d7` |
| Jornada iniciada, concluída ou abandonada | Chave = `adventureId`. Concluída: fase `FINISHED` (jornada) ou nó `ENCERRAMENTO` (aventura clássica). Abandonada: outra aventura ou cenário de referência substituiu o save antes do fim. Inativa: `STARTED` sem atividade há 24 h ou mais, calculada só no resumo, porque ainda pode ser retomada | `journeys[]`: modo, herói humano, ruleset, `stage` ("ato N" ou código do nó), `actIndex`/`actsTotal`, `lastScreen` (ponto de abandono, ex. `ADVENTURE_SCENE/PUZZLE`), lutas iniciadas, vencidas e perdidas |
| Luta | Chave = `adventureId|combatId|attemptId`. O resultado vem da fase `VICTORY`/`DEFEAT`. Uma tentativa que some sem resultado conta como `ABANDONED` | `fights[]`: modo, ato, início e fim, `turns[]`, passes |
| Planejamento por turno | `planningWallMs`: tempo com a tela de combate em planejamento aberta. Não conta reprodução, passe, descarte, outra tela nem app em segundo plano. Também guarda o `planningDurationMs` do relatório, só dos heróis humanos (`rhenPlanningMs`/`ilsaPlanningMs`; null para o bot) | `turns[]` |
| Reprodução assistida ou pulada | Começa quando o resultado do turno aparece e termina no último quadro, no "Pular" ou ao fechar. Registra `replayWallMs`, `replaySkipped`, `replaySpeed`, `replayStepsSeen` e `replayStepsTotal`. Se o app sai no meio, a reprodução não é medida | `turns[]` |
| Passes do aparelho (dupla) | Da tela "Passe o aparelho" até o desbloqueio, na luta e no voto da cena. Se o app vai para segundo plano, o tempo fora não conta | `journeys[].devicePassWaitsMs[]`; `fights[].devicePasses`/`devicePassWaitMs` |

O resumo exportado (`ProductTelemetrySummary`) traz:

- Contagem de sessões, mediana e total.
- D1, D3 e D7.
- Jornadas iniciadas, concluídas, substituídas, inativas há 24 h e em curso.
- `abandonedAt`: onde as jornadas pararam ("ato 2 · COMBAT" → n).
- Jornadas por modo.
- Lutas por resultado.
- Medianas de planejamento e de reprodução, e a taxa de "Pular".
- Passes e a espera mediana.
- O registro bruto em `log`.

Cenários de referência ficam fora (são ferramenta de teste). Tetos do arquivo: 200 sessões, 100 jornadas, 300 lutas e 200 esperas por jornada. Os contadores (`sessionCount`) continuam contando além do teto. Os números ficam em `ProductTelemetryCatalogue`.

## Onde ficam os dados no aparelho

`files/ressonancia_data/ressonancia_product_log_v1.json`, ao lado de `ressonancia_save_v1.json` e `ressonancia_prefs_v1.json`. A gravação é atômica: temporário, fsync e `Files.move(ATOMIC_MOVE)`. Ela usa trava própria e não passa pelos injetores de falha do save. O arquivo só é gravado em marcos:

- abertura e fechamento de sessão;
- jornada nova, mudança de ato ou etapa, fim ou abandono;
- início e fim de luta.

A gravação roda numa única thread de fundo, de prioridade mínima, que grava só o retrato mais recente. Durante o combate, cada confirmação faz apenas comparações em memória. A reprodução quadro a quadro não grava nada.

## Como exportar e ler

A exportação que já existia ("Opções e relatório" → compartilhar/copiar/arquivos em `files/ressonancia_data/exports/`) agora inclui:

- no JSON, o objeto `productTelemetry` com o resumo e o registro bruto;
- no Markdown, a seção **"Ritmo e retenção (registro local deste aparelho)"**, com D1/D3/D7, sessões, funil, onde pararam, lutas, planejamento, reprodução e passes.

Não há tela nova nem pedido de exportação; isso fica para o Lote 2. Leitura direta em aparelho de debug: `adb shell run-as br.com.ressonancia.game.debug cat files/ressonancia_data/ressonancia_product_log_v1.json` (`applicationId` + sufixo `.debug`, de `app/build.gradle.kts`).

## Arquivos mudados

- `android/core/src/main/kotlin/br/com/ressonancia/core/replay/PlaytestReport.kt`: o campo `productTelemetry` (`@EncodeDefault(NEVER)`). Os tipos `ProductTelemetryCatalogue`, `AppSessionRecord`, `TurnPaceRecord`, `FightPaceRecord`, `ProductJourneyRecord`, `ProductTelemetryLog`, `ProductTelemetrySummary` e os enums.
- `android/core/src/main/kotlin/br/com/ressonancia/core/replay/TelemetryRecorder.kt`: `retentionMark`, `summarizeProduct`, `summarizeProductPt`, a seção no Markdown (só quando o campo existe) e `isoDateOf`.
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/persistence/SaveRepository.kt`: `saveProductLogAtomic`, `loadProductLogOrNull` e `PRODUCT_LOG_FILE_NAME`. O save e o seu schema não mudaram.
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/telemetry/ProductTelemetryStore.kt` (novo): observa o estado confirmado e o ciclo de vida, e grava em marcos. Há uma instância por processo (`obtain`) e `currentSummary()` para a exportação.
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/RessonanciaViewModel.kt`: só ganchos (24 linhas). São eles:
  - o parâmetro `productTelemetry` (padrão null, ou seja, desligado);
  - `observeTelemetry()` depois de cada commit bem-sucedido, em `navigateTo`, em `continueSavedAdventure` e no `init`;
  - `onReplaySkipped` em `skipTurnPlaybackToEnd`;
  - `onAppForegrounded`/`onAppBackgrounded`.

  Nenhum fluxo mudou.
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/MainActivity.kt`: passa `ProductTelemetryStore.obtain(storageDir)` ao ViewModel. Um `DisposableEffect` próprio liga `ON_START`/`ON_STOP` às sessões. O bloco de som não foi tocado.
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/export/ReportExporter.kt`: anexa o resumo ao relatório só na exportação (parâmetro `product`; null mantém o texto de antes).
- Testes novos:
  - `android/core/src/test/kotlin/br/com/ressonancia/core/replay/ProductTelemetryReportTest.kt`
  - `android/app/src/test/kotlin/br/com/ressonancia/prototype/telemetry/ProductTelemetryStoreTest.kt`

`HomeAndAdventureScreens.kt`, `CombatScreen.kt`, `GameEngine.kt`, as regras, o protocolo remoto e `android/server` não foram tocados.

## Testes e resultados

Todos rodaram via Gradle, na JVM, com a trava compartilhada.

- `:core:test --tests ...ProductTelemetryReportTest`: **5/5 verdes**.
  - D1/D3/D7 com dias falsos, incluindo a janela pendente.
  - Resumo com relógio falso: funil, inatividade de 24 h, medianas, taxa de pular e passes.
  - Ida e volta do relatório com `productTelemetry` pelo JSON de exportação.
  - Relatório sem o campo não muda os bytes, e um relatório antigo (JSON sem os campos novos) é lido.
  - A seção Markdown só aparece quando foi anexada.
- `:app:testDebugUnitTest --tests ...ProductTelemetryStoreTest`: **4/4 verdes**.
  - Sessões: retomada em até 30 min, sessão recuperada após morte do processo, dias ativos e D1/D3/D7, com relógio de parede e monotônico falsos.
  - Luta solo pelo ViewModel: `planningWallMs` = 15 s em todos os turnos, reprodução pulada no quadro 1 (2 s) e as demais assistidas (3 s), vitória, jornada substituída marcada `ABANDONED`. O save não contém `productTelemetry` nem `replayWallMs`, a exportação contém, e o arquivo em disco confere com a memória.
  - **Determinismo**: a mesma luta com e sem o registro gera o mesmo save byte a byte, a menos dos ids aleatórios e de `savedAtEpochMs`.
  - Dupla: espera do passe no voto (5 s) e na luta (7 s); sair do app no meio do passe não conta o tempo fora.
- `PersistenceAndContinuityTest`: **13/13 verdes**, na mesma execução da suíte acima (17 testes, 13 de persistência).
- `:core:test` completo: **783 testes, 1 falha, 11 ignorados**. A falha é `playtest/DecisionProbeTest.lockedBaselineOnFixedSeeds`, sonda em andamento da trilha D, que falha de propósito com "valores ainda não travados". Ela não envolve telemetria. Os goldens e o resto da suíte do core passaram.
- `:app:testDebugUnitTest` completo: **463 testes em 70 classes, 0 falhas**. Inclui `ProductTelemetryStoreTest` 4/4 e `PersistenceAndContinuityTest` 13/13. A execução foi em 20/12/2026, das 10:57 às 10:59, com o código dos outros trabalhadores como estava no momento.
- `:app:lintDebug`: **BUILD SUCCESSFUL**. O relatório (`app/build/reports/lint-results-debug.html`) não cita nenhum arquivo desta trilha.

## O que não foi verificado

- **Nada foi instalado nem jogado em aparelho ou emulador.** O `ON_START`/`ON_STOP` real, a thread de gravação no Android, o arquivo no aparelho e o JSON/Markdown compartilhado só foram exercitados pela JVM.
- O custo por quadro no S25 Ultra não foi medido. O desenho evita disco no caminho do combate, mas isso não substitui o Perfetto.
- Não foi medido o tempo de uma jornada inteira pelo VM (só a 1ª luta clássica e o início da dupla), nem o funil por ato numa jornada 5.0-J.4 jogada até o fim.

## Pendências e achados

1. **Achado:** no solo, `HeroTurnTelemetry.planningDurationMs` (já existente no relatório) **inclui a reprodução do turno anterior**. O relógio do plano reinicia na resolução, não ao fechar a reprodução. Na dupla, o desbloqueio do passe reinicia o relógio. Não mudei esse fluxo (ganchos só). O registro novo mede `planningWallMs` à parte, e o resumo usa esse valor. Cabe decidir se o campo antigo deve ser corrigido; seria mudança de comportamento do relatório.
2. Uma jornada já em curso quando esta versão for instalada aparece como "iniciada" na primeira observação, no meio do caminho. Afeta só testadores que atualizarem com save aberto.
3. A reprodução usa as atualizações de quadro que o VM já grava. Se o FE-1 passar a guardar o índice só em memória, o fim continua medido pelo "Pular", pelo último quadro gravado ou pelo fechamento. Convém reconferir este teste depois do FE-1.
4. Lote 2: pedido de exportação no fim da 1ª jornada e no D7 (PR-2), loja (`shop.opens`) e deck alterado (modelo 0.3 §5.2), que não entraram aqui.
5. Ao fechar a etapa: ROADMAP, README e Floorplan (fora do escopo deste trabalhador).

## Correção C-1

Esta correção responde ao achado C-1 de `R1-revisao-B-C.md`: o registro bruto entrava inteiro no texto compartilhado. Data: 20/12/2026.

**(a) Janela do registro bruto na exportação.**
- O que muda: `TelemetryRecorder.exportWindowOf` passa a montar `ProductTelemetrySummary.log`, só com os itens mais recentes. Os tetos estão em `ProductTelemetryCatalogue`:

  | Constante | Valor |
  |---|---|
  | `EXPORT_MAX_FIGHTS` | 20 lutas |
  | `EXPORT_MAX_TURNS_PER_FIGHT` | 12 turnos por luta |
  | `EXPORT_MAX_JOURNEYS` | 20 jornadas |
  | `EXPORT_MAX_PASS_WAITS_PER_JOURNEY` | 50 esperas por jornada |
  | `EXPORT_MAX_SESSIONS` | 50 sessões |

- O que continua igual: os agregados (D1/D3/D7, funil, medianas, taxa de pular, passes) são calculados sobre o arquivo inteiro, antes do corte. O arquivo do aparelho não muda.
- O que ficou fora: os campos novos `rawFightsOmitted`, `rawJourneysOmitted` e `rawSessionsOmitted` dizem quanto foi cortado. O Markdown ganha a linha "Registro bruto no JSON: só os mais recentes", quando houve corte.
- Por que estes valores:
  - 20 lutas cobrem cerca de 4 jornadas de 5 atos, o ciclo entre duas exportações.
  - 12 turnos cobrem as lutas da jornada (comuns 3–5, elite 4–6, Kael 6–8).
  - **Medido no pior caso**: todas as listas no teto, lutas de 60 turnos, números de 9 dígitos e 365 dias ativos. O texto exportado (JSON + Markdown) ficou em **228 842 bytes**, e o texto compartilhado em **228 868 bytes**. A estimativa de 400 B por turno estava baixa: o turno indentado tem cerca de 600 B. Por isso a primeira escolha (25 lutas × 20 turnos) deu 368 KB e foi reduzida.

**(b) O compartilhamento não derruba o app.**
- `ReportExporter.shareReportAsText` agora roda dentro de `runCatching` e devolve `false` em falha: texto grande demais, nenhum app ou recusa do sistema.
- O texto agora vem de `ReportExporter.shareText`, uma função pura e testável. Ela tem um teto próprio, `SHARE_TEXT_MAX_BYTES = 400 000`. Se o texto passar disso por qualquer motivo, inclusive o relatório de combate antigo numa jornada longa, vai só o Markdown, com um aviso apontando o JSON completo em `exports/`.
- O chamador em `HomeAndAdventureScreens.kt` não foi tocado. Ele ignora o retorno, então a troca de `Unit` para `Boolean` é compatível. Um aviso na tela fica para quem edita aquela tela (trilha A, ou o Lote 2).

**(c) Testes JVM no teto.**
- `ProductTelemetryReportTest`: o registro no teto gera menos de 250 KB, o resumo cobre as 300 lutas e 18 000 turnos, a janela guarda os mais recentes e o JSON volta inteiro.
- `ProductTelemetryStoreTest` (C-1): o arquivo no teto é gravado em disco e lido pelo registro. O texto compartilhado fica abaixo de 250 KB e leva o JSON. Com o bruto inteiro forçado (cerca de 7 MB), sai só o Markdown, com o aviso e dentro do teto.

**Extra, C-3 da revisão.** O teste novo cobre um arquivo de registro ilegível e uma gravação impossível (o caminho do registro é uma pasta ocupada). Nos dois casos não há exceção, o save fica intacto, a medição continua em memória e não sobra `.tmp`.

**Resultados.** Todos rodaram com a trava do Gradle.

| Execução | Resultado |
|---|---|
| `ProductTelemetryReportTest` | **6/6** |
| `ProductTelemetryStoreTest` | **6/6** |
| `PersistenceAndContinuityTest` | **13/13** |
| `:app:testDebugUnitTest` completo | **472 testes em 71 classes, 0 falhas** |
| `:app:lintDebug` | **BUILD SUCCESSFUL**, sem nenhum arquivo desta trilha no relatório |

Nada foi verificado em aparelho: o limite real do Binder e o `startActivity` com texto grande não foram exercitados.

**Ainda em aberto da revisão:**
- C-2: o arquivo ainda é lido na thread principal, na criação do VM. Ele é pequeno e tem teto.
- C-4: `journeysStarted` e `fightsStarted` ainda vêm de listas com teto. Agora o Markdown sinaliza o corte do bruto, mas os totais acima do teto continuam sem contador próprio.
- C-5: medição perdida em rotação. Já documentado.
- C-6: custo do `observe`. A medir com Perfetto.
