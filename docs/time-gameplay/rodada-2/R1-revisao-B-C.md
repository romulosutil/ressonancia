# Rodada 2 · Revisão R1 · Trilhas B (L1-2, L1-6 core) e C (L1-4)

20/12/2026 · Revisor do time de gameplay · Base `9657b15`, mudanças sem commit. Li o código e os testes, não só os relatórios `B-backend-L1-2-L1-6-core.md` e `C-backend-L1-4-telemetria.md`. Fora do escopo: a UI da trilha A (`CombatScreen`, `BattlefieldStage`, `EnemyStaging`, `BattleHud`, `CombatQuickSelection`, `HomeAndAdventureScreens`, `CoopSignals`) e `DecisionProbe*` (trilha D).

## Veredito

| Item | Veredito |
|---|---|
| **Trilha B · L1-2 (core)**: `planOutcome`, `PlanOutcomeRules`, `announcedThreatOn` e as extrações `walkOwnPlan` e `resolveHeroActions` | **APROVADO** |
| **Trilha B · L1-6 (core)**: `EnemyForecast` e a extração de `EnemyRules.chargeAndRevealForNewTurn` | **APROVADO** |
| **Trilha C · L1-4**: telemetria local de ritmo e retenção | **APROVADO COM CORREÇÕES**: C-1 (média) antes de entregar o APK a testadores |

Nenhum achado de severidade alta.

## 1. Trilha B: a extração é equivalente

Li o diff de `GameEngine.kt` (417 linhas) e o de `EnemyRules.kt` linha a linha.

### 1.1 `resolveHeroActions` (fase dos heróis de `resolveTurn`)

O corpo é uma cópia literal do trecho removido de `resolveTurn`. Confere em:

- o `state.copy(planRhen/planIlsa confirmados, eloResolvedThisTurn=false, inspirationResolvedBy=∅, ultimatesResolvedThisTurn=0, anyHeroLostHpThisTurn=false)`;
- a mesma ordem: 4a com o M da Iniciativa e depois o do parceiro, e 4b com os slots 1/1, 2/2, 3/3, Iniciativa primeiro;
- os mesmos `break` em `phase != PLANNING`;
- `isPreviewSimulation = false`;
- a mesma lista `events`, passada por referência.

`resolveTurn` continua a partir do estado devolvido. Ordem de efeitos, eventos e consumo de RNG ficam idênticos, porque o RNG viaja no próprio `CombatState`.

### 1.2 `chargeAndRevealForNewTurn` (transição de turno)

O código saiu sem mudança. Usa `state.initiative` e `state.turnNumber` como `nextInitiative`/`nextTurnNumber`. Isso só é válido se o estado de entrada já estiver avançado, e está: em `completeTurnTransitionToNextTurn` (`GameEngine.kt:2062-2084`), o `copy(turnNumber = nextTurnNumber, initiative = nextInitiative, …)` e o `OverloadRules.advanceMeter` rodam antes da chamada.

As demais partes conferem:

- `state.rhen`/`state.ilsa` e `DuoBreakRules.announce(state.enemies, …)` são os mesmos objetos que o original lia em `currentState`;
- o RNG vem de `state.rng`, passa pelos inimigos na mesma ordem e volta no `copy(rng = …)`;
- o evento `BossChargeChanged` é idêntico e vai para o mesmo `eventsOut`.

### 1.3 `walkOwnPlan` (`preview`, `stateBeforePaidSlot`, `planOutcome`)

Há duas diferenças de forma. Nenhuma muda o resultado.

1. **PASS:** o `preview` antigo pulava o PASS com `continue`; o laço novo chama `executeSingleAction` também para ele. A função devolve o estado intacto e sem eventos (`GameEngine.kt:1096-1114`), inclusive com herói Caído, porque o `ActionFailed` só sai para verbo diferente de PASS. A linha da prévia de PASS sai antes de qualquer cálculo (`paidActionPreviewDetail`), como antes.
2. **Momento do cálculo:** `computeSingleActionDamagePreview` e `publicRiskWarnings` passaram a rodar depois da execução, mas sobre `before`, o mesmo estado imutável de antes da ação. O primeiro argumento de `publicRiskWarnings` continua sendo o `state` original do `preview`.

`stateBeforePaidSlot` com `paidSlotsToRun = stopBeforePaidSlot` é o laço antigo. A lista de eventos descartada não tem efeito.

### 1.4 Ramos J.1/J.2/J.4/J.5

Nenhum ramo de ruleset foi tocado:

- `DuoBreakRules.settleAction` continua dentro de `executeSingleAction`;
- a torção da Sobrecarga (J.2) e o `DuoBreakRules.announce` (J.5) continuam na mesma posição dentro do bloco extraído.

Os 18 goldens provam isso por digest (§4): Ruleset, J4, Behavior, Journey, Volteria, BotUtility e Narrator passam, e `src/test/resources` não tem diff.

### 1.5 Prova independente do `PlanPreviewGoldenTest`

O teste diz ter gravado os digests no código de `9657b15`. Conferi isso. Extraí `9657b15` (`git archive`, só `android/core` e o Gradle) para o scratchpad, copiei só `PlanOutcomeFixtures.kt` e `PlanPreviewGoldenTest.kt` (que usam apenas APIs já existentes em `9657b15`) e rodei lá. O código antigo dá **os mesmos 6 digests** que o código novo:

- `preview`: T.1 `fc4c22f8…`, J.2 `9a7fc9ff…`, J.4 `5e93caf9…`, J.5 `b179a708…`;
- estados parciais: J.4 `faf51386…`, J.5 `f7aabed5…`.

A saída do `preview` e de `stateBeforePaidSlot` está inalterada, por medição e não só por leitura.

### 1.6 Prenúncio (L1-6): sem tabela paralela e sem RNG real

`EnemyForecast.projectNextTurn` roda numa cópia:

- `EnemyRules.resolveEnemyActions`, com `damageComponents` esvaziados;
- o avanço de turno;
- o `chargeAndRevealForNewTurn` extraído.

As alternativas usam as próprias funções do motor: `applyControlToEnemy`, `reduceBossCharge` e a queda do Alfa via `DuoBreakRules.callerOf`. Não há tabela de ciclo nova. O RNG lido é o `state.rng` de uma cópia imutável, e nada é devolvido ao estado real. O único perfil que sorteia na revelação é Kael, que fica fora da lista.

Conferi as dependências da revelação (`revealByProfile`, `DuoBreakRules.announce`, `OverloadRules.withIntentionTwist`). O id e o nome da intenção dependem de `cycleStep`, Carga, Alfa vivo e skin, nunca da Vida do inimigo ou do herói. Por isso o prenúncio não erra quando os heróis causam dano, que é o caso não exercitado pelo teste.

- `nextTurnIsOverload = false` só altera `guardGain`, que não entra em `ForecastStep`.
- A Quebra em Dupla de golpe não Especial cancela a intenção, e isso não mexe no ciclo dos comuns. Num Especial, só leva a mitigação ao máximo; a Carga fica.
- `ignoreResistance = true` na alternativa `CONTROL` está certo, porque a Ressonância ignora Resistência (`DamageAndEffectsRules.kt:614`).

### 1.7 L1-2: leitura e regra de dano

`planOutcome` = `walkOwnPlan` (o executor em modo prévia) + `PlanOutcomeRules.between`, que só compara antes e depois. `announcedThreatOn` soma `basePlusFuriaDamage` com os alvos de `EnemyRules.resolveRedirectedComponents`, a função da resolução. `isInactive` espelha a condição de `resolveEnemyActions:505`. Não há segunda regra de dano.

Nada é `@Serializable` e `PlanPreview` não mudou, então o protocolo remoto e o save ficam intactos. O plano do parceiro não é lido: o percurso só executa `ownPlan`, e a paridade é contra o parceiro passando.

## 2. Trilha C: telemetria local

| Critério | Resultado | Onde |
|---|---|---|
| Arquivo próprio fora do save | OK. `ressonancia_product_log_v1.json`, com repositório, trava e temporário próprios. O save não ganha campo | `SaveRepository.kt:268-310` |
| `@EncodeDefault(NEVER)` no campo novo | OK. `productTelemetry` com padrão `null`; relatório sem o campo sai byte a byte igual (`ProductTelemetryReportTest`) | `PlaytestReport.kt:124-125` |
| Gravação fora da thread principal ou em marcos | OK. Uma thread daemon de prioridade mínima grava só o retrato mais recente (`AtomicReference`). `observe` só compara em memória. Exceção: a leitura inicial do arquivo (C-2) | `ProductTelemetryStore.kt:348-367` |
| Nada lido por regra, RNG, bot ou prévia | OK. Só `app` (VM, Activity, exportação) e `core/replay` referenciam os tipos; nenhuma referência em `core/rules`, `bot` ou `narrator`. O VM só passa estado: `observe(_uiState.value)` não devolve nada | grep `ProductTelemetry` |
| Ganchos no VM e na Activity sem mudar fluxo | OK. São 24 linhas, todas `productTelemetry?.…` depois de commits já feitos. `onReplaySkipped` vem antes do `updateTurnPlaybackStepIndex` que já existia. O `DisposableEffect` é próprio; o `ON_START` duplicado ao re-registrar é ignorado (`foregroundStartMono != null`) | `RessonanciaViewModel.kt` (diff), `MainActivity.kt:153-165` |
| Erro de IO | OK. `guarded` = `synchronized` + `runCatching`. A gravação devolve `Result`, que é ignorado, e apaga o temporário. A leitura usa `runCatching` e devolve `null`. `currentSummary` também usa `runCatching`, e `writer.execute` está dentro de um. O save não é tocado: arquivo e trava são outros e não passam pelos injetores de falha | `ProductTelemetryStore.kt:291-293, 352-354, 384` |
| Privacidade | OK. Nenhuma permissão nem dependência nova. `INTERNET` continua só em `src/debug/AndroidManifest.xml`. `ressonancia_data` já está excluído de backup e transferência (`data_extraction_rules.xml`, `backup_rules.xml`, `allowBackup=false`). São gravados só epoch ms, epoch day, ids do jogo, modo e herói. A saída do aparelho só acontece pela exportação que o jogador aciona | manifests, `res/xml` |

## 3. Achados

### Média

- **C-1 · O registro bruto do aparelho inteiro entra na exportação em texto e pode estourar o limite do `Intent`.**
  - **O problema:** `ProductTelemetrySummary.log` (`PlaytestReport.kt:281`, preenchido em `TelemetryRecorder.kt:386`) leva o registro bruto de todas as jornadas do aparelho, não só da aventura atual, até 300 lutas com todos os turnos. O JSON é *pretty print*. `ReportExporter.shareReportAsText` (`ReportExporter.kt:69-78`) junta Markdown + JSON num único `EXTRA_TEXT`. O chamador (`HomeAndAdventureScreens.kt:1062-1063`) não tem `runCatching`.
  - **A estimativa:** cerca de 400 bytes por `TurnPaceRecord` indentado. Com 300 lutas de aproximadamente 8 turnos, o bloco passa de 1 MB, acima do limite de transação do Binder. Isso derrubaria o app com `TransactionTooLargeException` ao compartilhar. A prévia JSON na tela (`HomeAndAdventureScreens.kt:909-910`) também cresce na mesma medida.
  - **O contexto:** é o risco "crescimento do relatório" da tabela do Lote 1. A estimativa é de ordem de grandeza: não medi um registro cheio.
  - **Correção pedida, escolher uma:**
    - (a) deixar `log` fora do texto compartilhado e da prévia, mantendo-o só no arquivo de `exports/`;
    - (b) limitar o bruto exportado às N lutas mais recentes, com N em `ProductTelemetryCatalogue`;
    - (c) no mínimo, envolver o compartilhamento em `runCatching`, com aviso.
  - **Teste:** um teste JVM com o registro no teto que confira o tamanho do texto compartilhado.

### Baixa

- **C-2 · Leitura do arquivo na thread principal.** O construtor de `ProductTelemetryStore` (`ProductTelemetryStore.kt:49`) lê o arquivo na thread principal, dentro da *factory* do VM. O arquivo é pequeno e fica dentro do teto. Para o StrictMode, convém carregar de forma preguiçosa no `writer`.
- **C-3 · Arquivo ilegível recomeça o registro sem aviso.** Um arquivo ilegível vira registro vazio, sobrescrito no primeiro marco: a primeira abertura reinicia, e D1/D3/D7 também. A gravação atômica torna isso improvável, mas não há teste para arquivo corrompido nem para falha de escrita. Pedido: 1 teste com arquivo corrompido e diretório sem escrita, sem exceção e com o save intacto.
- **C-4 · Contadores tirados de listas com teto.** `journeysStarted` e `fightsStarted` (`TelemetryRecorder.kt:367, 374`) vêm do tamanho das listas, que têm teto (100/300). `sessionCount`, ao contrário, continua contando. Depois do teto, os números deixam de ser totais. O Markdown deveria dizer isso, ou deveria haver contadores próprios.
- **C-5 · Medição perdida em rotação.** Rotação e troca rápida de app passam por `ON_STOP`, que descarta a reprodução e o passe em curso (`ProductTelemetryStore.kt:109-111`). Está documentado. Só registro.
- **C-6 · Custo de `observe` por quadro.** `observe` roda a cada commit, inclusive em cada quadro da reprodução, e percorre até 300 lutas montando a chave em *string* várias vezes. O custo é desprezível hoje; vale guardar o índice da luta corrente se o Perfetto acusar algo.
- **B-1 · Teste de pureza tautológico.** `EnemyForecastTest.forecastReadsNoRngAndChangesNothing` (`EnemyForecastTest.kt:237`) compara um estado imutável consigo mesmo. A pureza vem da construção (cópias de data class), não do teste. Não pede correção.
- **B-2 · Perguntas que a UI deve respeitar.** São contratos da L1-2, não defeitos:
  - a paridade vale só com o parceiro passando;
  - `hpAfter` não inclui o fim do turno;
  - o Especial "quebrado" não conta em `avoidedAnnouncedDamage`.

  A trilha A precisa manter o rótulo "seu plano" e "anunciado", e o texto condicional quando `isCertain == false`. Vou cobrar isso na revisão da UI.
- **B-3 · Constantes fora do catálogo.** `EnemyForecast.HORIZON_TURNS` e `PROBE_LABEL_PT` ficam fora do catálogo. Não são números de jogo; aceito.

## 4. Testes rodados pelo revisor

Todos na JVM, com a trava do scratchpad, em 20/12/2026.

| Execução | Resultado |
|---|---|
| `:core:test` no código atual, 14 classes: `PlanPreviewGoldenTest` 2, `PlanOutcomeParityTest` 2, `AnnouncedThreatTest` 2, `EnemyForecastTest` 7, `ProductTelemetryReportTest` 5, `GameEngineCharacterizationTest` 6, `PlanAssistanceParityTest` 1, `RulesetDigestRegressionTest` 2, `J4DigestGoldenTest` 3, `BehaviorDigestGoldenTest` 3, `JourneyDigestGoldenTest` 4, `VolteriaDigestGoldenTest` 1, `BotUtilityDigestGoldenTest` 2, `NarratorDecisionsGoldenTest` 1 | **41/41 verdes**. Paridade de L1-2: J.4 com 1.000 casos e 1.459 inimigos (1.013 com dano, 252 quedas, 45 cancelamentos, 122 arenas varridas), **0 divergências**; J.5 com 300 casos e 482 inimigos, **0 divergências** |
| `git status` em `android/core/src/test/resources` | Sem diff: os goldens estão byte a byte iguais |
| `PlanPreviewGoldenTest` em cópia de `9657b15` (scratchpad, só `:core`) | **2/2 verdes, com os mesmos 6 digests do código novo** |
| `:app:testDebugUnitTest`: `ProductTelemetryStoreTest` 4, `PersistenceAndContinuityTest` 13, `RandomSeedAndDeterminismTest` 5, `NarratorDecisionsViewModelTest` 7 | **29/29 verdes**, com o código da trilha A como estava às 14:14 |
| `:server:test` | **51/51** (UP-TO-DATE: o Gradle reaproveitou a execução sobre as mesmas entradas do core atual) |

Não rodei a bateria completa do `:core:test`, que tem a falha intencional de `DecisionProbeTest` da trilha D, nem `lintDebug`. Nada foi instalado nem jogado em aparelho ou emulador, nem por mim nem pelas trilhas. `ON_START`/`ON_STOP` reais, a thread de gravação no Android e o compartilhamento só foram exercitados pela JVM.

## 5. O que falta para fechar

1. Trilha C: corrigir C-1 e, se possível, cobrir C-3 com um teste. Depois disso, o item passa a APROVADO sem nova rodada completa: basta o diff da correção e o teste.
2. Trilha A: consumir `planOutcome`, `announcedThreatOn` e `EnemyForecast` com os rótulos de B-2. Revisão própria quando a UI estabilizar.
3. Coordenador, ao fechar a etapa: ROADMAP e Floorplan (nenhuma trilha atualizou, como combinado).
