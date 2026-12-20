# Rodada 1 · Frontend (Android/Compose): diagnóstico

Somente leitura, 20/12/2026. Caminhos relativos a `android/app/src/main/kotlin/br/com/ressonancia/prototype/`. Tentei rodar `:app:testDebugUnitTest` (DuoBreak, CombatPresentation e VfxStyleGuardrail) com `--no-daemon`. A execução falhou em `:core:compileKotlin`, que não conseguiu apagar `core/build/classes` (trava de arquivo, provavelmente de outro build simultâneo). **Nenhum teste foi executado por mim** e nada ficou rodando.

## (a) Achados

| # | Sev. | Achado | Evidência |
|---|---|---|---|
| A1 | **Alta** | Cada passo da reprodução grava o save inteiro em disco, na thread principal: JSON do `SaveSnapshot` e do relatório, dois `fsync` e duas trocas atômicas. O avanço automático chama isso a cada passo. É um candidato forte aos picos de `max_gap` de 150 a 250 ms do P37. Falta medir. | `ui/BattlePlaybackScreen.kt:235` → `ui/RessonanciaViewModel.kt:706-721` → `persistAndCommitUiState` `:2074-2148` → `persistence/SaveRepository.kt:157-195` (`fos.fd.sync()` :195). O mesmo vale para cada edição do plano (`updateActiveHeroPlan` :1432-1453). Nenhum `Dispatchers.IO` no VM. |
| A2 | **Alta** | Uma mecânica nova custa caro. A J.5 tocou **22 arquivos do app** (+290/−55), espalhados em VM, save, MainActivity, remoto, palco, HUD do chefe, diálogos, apresentação, efeitos e VFX. Cada evento novo do motor precisa entrar à mão em 4 ou 5 `when` com `else ->` silencioso. | `git diff --stat -- app/`. `is CombatDomainEvent.` aparece 120× em `CombatPresentation.kt`, 34× em `BattleEffects.kt` e 15× em `VfxEngine.kt`. |
| A3 | **Alta** | A reprodução refaz o estado do motor num redutor próprio da UI (`project`). Um evento sem valor final obriga a UI a deduzir a regra, e um evento esquecido cai em `else -> state` sem erro de compilação nem teste. | `ui/CombatPresentation.kt:312-407`. Na J.5, `EnemyBlowBroken` não traz o estado resultante e a UI copia a regra de `core/.../DuoBreakRules.kt:142` em `CombatPresentation.kt:330-341`. |
| A4 | Média | Arquivos de responsabilidade única ficaram enormes. O `RessonanciaViewModel` tem **2.247 linhas e 89 funções** e mistura preferências, perfil e economia, jornada e narrativa, quebra-cabeça, planejamento, bot, reprodução, persistência e telemetria. O estado de tela é um único `RessonanciaUiState` com cerca de 35 campos. `CombatPlanningScreen` é **um só composable de cerca de 1.055 linhas**, com 47 `remember`/`mutableStateOf`. | `RessonanciaViewModel.kt:64-145`, `:217-2247`; `CombatScreen.kt:165-1220`. |
| A5 | Média | Todo o `uiState` desce para o combate. Uma mudança no toast, no índice do passo ou no Diamante gera um `RessonanciaUiState` novo, e todos os leitores recompõem (strong skipping do Kotlin 2.0.21 compara por instância). | `CombatScreen.kt:86-150` repassa `uiState` e `visibleState` inteiros. |
| A6 | Média | O fluxo de combate não tem teste de UI na JVM: não há Robolectric/Roborazzi. Os fluxos só são provados no emulador (44 classes em `androidTest/.../ui`), que é lento e depende do AVD. Também não há módulo de macrobenchmark nem de baseline profile, nem métricas do compilador Compose, então o P37 depende de medição manual com Perfetto. | `app/build.gradle.kts:129-133`. |
| A7 | Média | Regras e números da J.5 fora do motor. Três casos: (1) a fórmula do corte do Especial está copiada; (2) a regra "Quebrar só com golpe carregado aberto" vive só na UI e no VM, e o motor aceita o sinal sempre que o ruleset tem a Quebra; (3) a falta de um acerto por herói é deduzida na UI. | (1) `CombatPlaybackAndHelpComponents.kt:357-359` e `CombatPresentation.kt:207` repetem `core/.../EnemyRules.kt:665-668`. (2) `ui/DuoBreakPresentation.kt:45-52` contra `core/.../DuoBreakRules.kt:19`. (3) `DuoBreakPresentation.kt:58-63`. |
| A8 | Baixa | Textos fixos no código, com `strings.xml` de uma linha só. É o padrão do projeto e não bloqueia o APK em PT. Ficam nomes de inimigo fixos, como "Lobo Alfa". | `DuoBreakPresentation.kt:93`, `CombatPresentation.kt:204`. |

Pontos que funcionam e servem de apoio: `CombatActions` (`ui/CombatActions.kt`) já separa as ações local e remota. A prévia usa `GameEngine.preview` e `stateBeforePaidSlot` sem regra própria. O VFX da J.5 (`vfx/VfxRenderers.kt:806-833`) usa só o kit e sprites, conforme o guardrail.

## (b) Propostas

**FE-1 · Tirar o disco da thread principal na reprodução e no rascunho do plano.** Esforço **M**.
- Problema: A1.
- Mudança: na reprodução, gravar no disco só o passo "featured" e o fim. Entre esses pontos, o índice fica em memória, e a retomada já tolera voltar ao passo anterior. Nos rascunhos do plano, gravação coalescida em `viewModelScope` + `Dispatchers.IO`, com fila serial e último valor vence. A confirmação do turno (`resolveAndPersistTurn`) continua síncrona e "disco antes da tela".
- Arquivos: `RessonanciaViewModel.kt`, `SaveRepository.kt`.
- Teste que prova: unitário com repositório que conta escritas (uma reprodução de N passos grava no máximo k vezes); `PersistenceAndContinuityTest` e `*ContinuityTest` continuam verdes; Perfetto `bloco-c-replay` antes e depois.
- Risco: retomada no meio da reprodução. Deixar documentado que ela volta ao último passo marcado.

**FE-2 · Eventos que trazem o valor final e `when` exaustivo.** Esforço **M**, com o backend.
- Problema: A2 e A3.
- Mudança: todo evento que muda estado traz o valor resultante, como já fazem `remainingHp` e `newCharge`. Exemplos: `EnemyBlowBroken.newSpecialMitigationPoints` e `cancelledEnemyIds`. A alternativa é o `TurnPlaybackBuilder` expor o estado por passo. O `project` deixa de ter `else`: classifica cada subtipo de `CombatDomainEvent` como "muda estado" ou "só celebra".
- Arquivos: `core/model/EventsAndResults.kt`, `CombatPresentation.kt`.
- Teste que prova: novo teste em `CombatPresentationTest` que percorre `CombatDomainEvent::class.sealedSubclasses` e falha se algum não estiver classificado; teste de paridade com `project(...)` do último passo == `result.nextState`, nos campos de inimigo e herói.
- Risco: mudança de formato do evento no save e no servidor. Precisa de valores padrão e do `LegacyViewCompat`.

**FE-3 · Ganchos de mecânica: um ponto de registro para HUD, reprodução e VFX.** Esforço **M**.
- Problema: A2.
- Mudança: uma interface `CombatMechanicPresenter`, com `enemyLine(state, enemy)`, `planPreview(state, plan)`, `tip(uiState)`, `frameTitle(ev)`, `frameDetail(ev, rules)` e `vfxKind(ev)`, e uma lista por ruleset. A J.5 vira o primeiro presenter (`DuoBreakPresentation`). As telas iteram a lista em vez de receber `breakLine` ou `breakPreviewPt` um a um.
- Arquivos: `DuoBreakPresentation.kt`, `BattlefieldStage.kt`, `CombatScreen.kt`, `CombatDecisionDialogs.kt`, `BattlePlaybackScreen.kt`, `vfx/VfxEngine.kt`.
- Teste que prova: `DuoBreakViewModelTest` e `DuoBreakCaptureTest` sem mudança de comportamento; contagem de arquivos tocados na próxima mecânica.
- Risco: abstração prematura. Fazer só depois da segunda mecânica nova, aproveitando a J.5 como molde.

**FE-4 · Dividir a tela de planejamento e criar um `CombatUiState` derivado.** Esforço **G**.
- Problema: A4 e A5.
- Mudança: extrair `PlanningHud`, `HandArea`, `ActionQueueArea`, `PlanningDialogsHost` e `TipOrPreviewSlot` de `CombatPlanningScreen`. O combate passa a receber um `CombatUiState` (combate, plano, preferências de movimento, dica e prévias) derivado por `StateFlow.map{}.distinctUntilChanged()`. O VM delega a um `CombatController` interno, sem mudar a API de `CombatActions`.
- Teste que prova: `ApprovedCombatLayoutTest`, `FinishLayoutTest`, goldens 18/18 e os `*ContinuityTest`; Layout Inspector com a contagem de recomposições em um passo da reprodução.
- Risco: regressão visual. Fazer em passos pequenos, um componente por entrega.

**FE-5 · Mover para o core o que ainda é regra.** Esforço **P**.
- Problema: A7.
- Mudança: `EnemyRules.specialMitigationPct(enemy, config)`, `DuoBreakRules.offeredPings(state)` e `BreakProgress.missingHeroes`. A UI só formata o texto.
- Arquivos: `DuoBreakPresentation.kt`, `CombatPlaybackAndHelpComponents.kt`, `CombatPresentation.kt`, `core/rules/*`.
- Teste que prova: testes de core para as três funções; `DuoBreakViewModelTest.counterTexts` e `breakPingOnlyWhenChargedBlowInJ5` continuam verdes.
- Risco: baixo.

**FE-6 · Testes de Compose na JVM e medição de quadros.** Esforço **M**.
- Problema: A6.
- Mudança: Robolectric com `createComposeRule` para os fluxos de planejamento (marcar carta, ver prévia, confirmar) e de reprodução, além de Roborazzi para os goldens principais. Um módulo `:macrobenchmark` com o turno de referência produz um p95 de quadro reproduzível para o P37.
- Teste que prova: o novo job roda em menos de 2 min sem emulador.
- Risco: os sprites e shaders AGSL não renderizam no Robolectric. Nesses casos, manter só a verificação de semântica.

## (c) Diff sem commit da J.5 (UI)

1. **Média.** A projeção da quebra copia a regra do motor (`CombatPresentation.kt:330-341` ↔ `DuoBreakRules.kt:142`), e a fórmula do corte aparece em dois lugares (A7). Corrigir com FE-2 e FE-5.
2. **Média.** O caminho remoto ficou sem a mesma separação. `ownBreakPreviewPt` (`CombatScreen.kt:207`), `offeredPings` e `duoBreakLineFor` rodam sobre o `combat` local mesmo com `remote != null`. Isso quebra o padrão `remote?.data?.x ?: motor`. Hoje é inócuo, porque a sala remota nunca usa J.5. Se a J.5 for para o remoto, vai mostrar uma prévia sem a mão do parceiro. Proposta: retornar `null` explícito quando `remote != null`.
3. **Média.** A prévia da quebra toma o espaço das dicas (`CombatScreen.kt:674`). Com golpe carregado e plano não vazio, nenhuma dica da primeira partida aparece. Dispensar a dica da Quebra (`dismissFirstMatchTips`) também desliga todas as dicas da primeira partida (`RessonanciaViewModel.kt:627-628`). Isso pede decisão de UX.
4. **Baixa.** `markDuoBreakTipSeen` ignora falha de gravação e marca a dica como vista na memória (`RessonanciaViewModel.kt:611-618`).
5. **Baixa.** Em `setDuoBreakEnabled` (`:776-784`), se a gravação do T.3 falhar, os dois interruptores aparecem ligados. A regra continua correta, porque o T.3 vence em `startSetupJourney`, mas a tela mente.
6. **Baixa.** `bossBreakLine` é recalculado a cada recomposição do planejamento sem `remember` (`CombatScreen.kt:539`), e o `remember(state, enemy, …)` do palco compara `CombatState` por igualdade profunda em cada inimigo (`BattlefieldStage.kt:375`). O custo é pequeno, mas cresce com a matilha.
7. **Baixa.** Textos com "Lobo Alfa" fixo (A8). Usar o nome que o evento traz.
8. **OK.** VFX `BLOW_BROKEN` só com kit e sprites e com variante de movimento reduzido. Cobertura boa: 15 testes de VM, incluindo "a prévia nunca lê o plano do parceiro", e capturas em fonte 1,5× com arenas cheias.

## (d) O que NÃO mexer

- O contrato "disco antes da tela" na **confirmação** do turno, na vitória e nas decisões da jornada (`persistAndCommitUiState` nesses caminhos). FE-1 relaxa só a reprodução e o rascunho.
- `CombatActions` e a separação local/remota. `GameEngine.preview` e `stateBeforePaidSlot` como única fonte da prévia. O bot planejando no motor.
- A pipeline de VFX (`rememberVfxRenderKit`, sprites `vfx_*`, `VfxStyleGuardrailTest`) e as otimizações do Bloco C: `LruCache`, shaders lazy, `bakedDioramas`.
- IDs físicos e donos das cartas na Ponte, determinismo e o formato do save sem migração.
- Não reescrever o `RessonanciaViewModel` de uma vez: só extrações incrementais (FE-4) com a bateria de continuidade verde a cada passo.
