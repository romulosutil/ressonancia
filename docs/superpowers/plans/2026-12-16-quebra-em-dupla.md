# Quebra em Dupla (5.0-J.5) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** a dupla quebra um golpe carregado acertando o mesmo inimigo com os dois heróis no mesmo turno, num ruleset candidato `5.0-J.5` jogável só localmente.

**Architecture:** um bloco de configuração `DuoBreakConfig` liga tudo; `null` em todos os rulesets atuais. `DuoBreakRules` é o único lugar que anuncia, conta e quebra, chamado pelo mesmo executor de ação que serve resolução, prévia e bot. O bot ganha uma política nova (`bridge-9-quebra`) sobre o mesmo planejador.

**Tech Stack:** Kotlin, kotlinx.serialization, Jetpack Compose, JUnit 4, Gradle offline.

**Spec:** [docs/quebra-em-dupla-5.0-J.5.md](../../quebra-em-dupla-5.0-J.5.md). Em dúvida, a spec vence.

## Global Constraints

- T.1, T.2, J.1, J.2, J.4 e os goldens atuais ficam byte a byte iguais. Nunca regravar golden existente para fazer teste passar.
- Estado novo serializado usa `@EncodeDefault(EncodeDefault.Mode.NEVER)`.
- Números só no catálogo central (`RulesetCatalogue`/`JourneyBalance`), com os valores da §5 da spec.
- Sem segunda fórmula de dano ou de quebra em prévia, bot ou UI. Sem fonte nova de aleatoriedade.
- `5.0-J.5` entra em `candidateRulesets` e `localPlaytestRulesets`, nunca em `supportedRulesets`, até passar na §9. `closedTestJourneyRuleset` continua J.4.
- Voltéria em J.2, sala remota em J.1. `bridge-7` e `bridge-8` congeladas.
- Textos em português, curtos, sem jargão. Visual só com sprites `vfx_*` e `rememberVfxRenderKit()`; `VfxStyleGuardrailTest` verde.
- Não usar worktree nem branch nova. Não fazer commit: o autor não pediu.
- Processos: nada interativo, sempre com `timeout`, temporários só no scratchpad, nada deixado em background.
- Build: `$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"` e `.\android\gradlew.bat -p android <tarefas> --offline --no-daemon --console=plain`, a partir da raiz.

## Review Focus

1. Retomar um save no meio de um turno com golpe anunciado: contagem, aliados e quebra iguais (Task 1).
2. Herói cai no meio do turno: não há quebra depois, e nada trava (Task 1).
3. Carta de área acerta o carregado e outros: conta 1 por inimigo, e matar o Alfa dispersa a matilha (Task 1).
4. Sinal "Quebrar" num save ou sala de outro ruleset: recusado, sem quebrar o app (Tasks 1 e 3).
5. Mão sem cartas de dano: o bot cumpre o possível e não deixa ninguém cair (Task 2).

---

### Task 1: Motor, inimigos e encontros (`:core`, `:server`)

**Files:**
- Create: `android/core/src/main/kotlin/br/com/ressonancia/core/rules/DuoBreakRules.kt`
- Modify: `core/model/IdsAndEnums.kt`, `core/model/CombatModels.kt`, eventos de domínio, `core/content/{RulesetCatalogue,Journey,ThreatCatalogue,EnemySkinCatalogue}.kt`, `core/rules/{GameEngine,EnemyRules,DamageAndEffectsRules}.kt`, `core/chronicle/Echo.kt`, `core/adventure/JourneyDirector.kt`, `server/.../RoomService.kt`
- Test: `android/core/src/test/kotlin/br/com/ressonancia/core/rules/DuoBreakRulesTest.kt`, `.../rules/PackCallTest.kt`, `.../DuoBreakJourneyTest.kt`; ajustar `LocalPlaytestRulesetsTest` e os testes `RulesetT3Cand*` que fixam a lista de candidatas

**Interfaces (Produces):**

```kotlin
// RulesetConfig
val duoBreak: DuoBreakConfig? = null

data class DuoBreakConfig(
    val alphaMaxHp: Int, val alphaBiteDamage: Int, val packCallBonus: Int, val alphaBreak: Int,
    val sentinelaHeavyStrikeDamage: Int, val sentinelaBreak: Int,
    val ancestralBreak: Int, val kaelBreak: Int,
    val encounters: Map<String, JourneyEncounterOverride> // chave da luta
)
data class JourneyEncounterOverride(val enemies: List<EnemyKind>, val titlePt: String? = null, val scenePt: String? = null)

EnemyKind.LOBO_ALFA("lobo_alfa", "Lobo Alfa", false)   // último valor do enum
PingType.BREAK("Quebrar", "Vou acertar o inimigo do golpe carregado.") // último valor

// EnemyIntention, todos NEVER
val breakThreshold: Int = 0; val calledByEnemyId: String? = null; val guardTargetEnemyId: String? = null

// CombatState, NEVER
val duoBreak: DuoBreakState = DuoBreakState()
@Serializable data class DuoBreakState(
    val turnNumber: Int = 0, val hits: List<BreakHit> = emptyList(),
    val pendingEnemyIds: Set<String> = emptySet(), val brokenEnemyIds: Set<String> = emptySet())
@Serializable data class BreakHit(val heroId: HeroId, val enemyInstanceId: String, val count: Int)

// Evento
CombatDomainEvent.EnemyBlowBroken(enemyId, enemyNamePt, intentionTitlePt, finishingHeroId: HeroId, isSpecial: Boolean, dispersedEnemyIds: List<String>)

object DuoBreakRules {
    fun announce(before: List<EnemyCombatState>, state: CombatState, config: RulesetConfig): CombatState
    fun recordHit(state: CombatState, enemyInstanceId: String): CombatState
    fun settleAction(state: CombatState, heroId: HeroId, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig): CombatState
    fun chargedEnemy(state: CombatState): EnemyCombatState?
    fun progress(state: CombatState, enemyInstanceId: String): BreakProgress?
}
data class BreakProgress(val threshold: Int, val hits: Int, val byHero: Map<HeroId, Int>, val broken: Boolean, val available: Boolean)
fun PingType.Companion.availableIn(config: RulesetConfig): List<PingType> // sem BREAK quando duoBreak == null
```

Decisões:
- `recordHit` é chamado em `applyDamageToEnemy` sob as mesmas condições de `countsForSync` (≥ 1 recebido), se `config.duoBreak != null`. `settleAction` roda no fim de `executeSingleAction`, soma 1 por inimigo em `pendingEnemyIds`, limpa a lista e decide a quebra. `syncTracking` não muda.
- `announce` roda depois da revelação de todos, no `setupCombat` e na virada do turno. Ele monta o Chamado nos aliados comuns vivos (intenção `matilha_resposta`, dano fixo, `calledByEnemyId`) e devolve a eles o `cycleStep` de `before`. `OverloadRules.withIntentionTwist` não se aplica ao J.5.
- `settleAction` também cancela as respostas quando o Alfa que chamou está morto.
- Intenções do Alfa: `lobo_alfa_mordida`, `lobo_alfa_chamado`. Da Sentinela no J.5: `sentinela_cobrir` ("Cobrir"), `sentinela_golpe`, `sentinela_golpe_pesado` ("Golpe Pesado").
- Números por nível numa tabela nova de `JourneyBalance`, aplicada por `deriveConfig` só quando `duoBreak != null`; ela também troca Guarda e Golpe da Sentinela (§5 da spec).
- `effectiveAct(adventure, …)` aplica `encounters` pela chave `combatKey`, lendo o ruleset da aventura. Todo leitor de composição (narrador, orçamento, telemetria, textos) passa por essa fonte.
- Se um teste de esquema de fio congelado recusar campo novo em `EnemyIntention`, mover os três campos para `DuoBreakState`, mantendo a API de `DuoBreakRules`.

- [ ] **Step 1: Testes que falham**, com estes nomes e asserções:
  - `oneHitFromEachHeroBreaksThresholdTwo`: intenção cancelada, `hasShatter`, um `EnemyBlowBroken`
  - `sameHeroAloneNeverBreaks`: 3 acertos de Rhen, N = 2, sem quebra
  - `guardAbsorbedHitCounts`; `reflectionResonanceAndDelayedStrikeDoNotCount`; `multiHitCardCountsOnce`; `areaCardCountsOncePerEnemy`; `ultimateCounts`
  - `finishingCardDoesNotGetItsOwnShatterButNextAttackDoes`
  - `specialLosesFortyPercentAndKeepsCharge`: nível 5, Fase 1 causa 18/7; Fase 2 causa 22/11; Marco nível 4 causa 18/9; Carga não muda na quebra
  - `breakAndRewriteDestinyNeverExceedFortyPercent`
  - `frozenAlphaBrokenStillDisperses`; `frozenBossBrokenOnlyGetsShatter`; `breakIgnoresAndDoesNotGrantResistance`
  - `fallenHeroDisablesBreak`; `noBreakWhenHeroFallsMidTurn`; `breaksOncePerTurn`; `countResetsNextTurn`
  - `packCallTurns`: Chamado nos turnos 2, 5 e 8; três ataques de 15 no nível 2 com a mesma presa
  - `respondersKeepTheirCycle`; `killingAlphaDisperses`; `killingResponderRemovesOnlyItsHit`; `freezingAlphaKeepsResponses`; `provokeRedirectsWholePack`; `preyTieUsesInitiative`
  - `coverGuardsOtherEnemyOrSelf`
  - `neverTwoChargedBlows`: cada luta da §4, 12 turnos passando a vez com Vida alta, no máximo 1; em ravinas, Golpe Pesado em 4 e 9
  - `saveMidTurnRoundTripsAndResolvesEqual`
  - `oldRulesetsSerializeWithoutNewFields`; `breakPingRefusedOutsideJ5`
  - `journeyJ5UsesNewEncountersAndJ4DoesNot`; `volteriaAndRemoteStayUnchanged`; `j5IsLocalCandidateOnly`
- [ ] **Step 2:** rodar `:core:test --tests "*DuoBreak*" --tests "*PackCall*"`. Esperado: não compila ou falha.
- [ ] **Step 3:** implementar as interfaces acima.
- [ ] **Step 4:** rodar `:core:test :server:test --rerun-tasks`. Esperado: tudo verde, nenhum golden alterado (`git status` mostra só os arquivos da tarefa).

---

### Task 2: Bot e perfis simulados (`:core`)

**Files:**
- Create: `core/content/BreakCoordinationCatalogue.kt`, `core/src/test/.../bot/utility/UtilityBreakTest.kt`, `core/src/test/.../playtest/DuoBreakMeasurementHarness.kt`
- Modify: `core/bot/BotPolicies.kt`, `core/bot/utility/UtilityBotPlanner.kt`, `core/src/test/.../playtest/PlayerProfiles.kt`

**Interfaces:**
- Consumes: `DuoBreakRules.chargedEnemy`, `progress`, `PingType.BREAK`
- Produces: `BotPolicyId.UTILITY_9("bridge-9-quebra")`; `BotPolicies.soloDefaultFor(config: RulesetConfig): BotPolicyId` (`UTILITY_9` se `duoBreak != null`, senão `SOLO_DEFAULT`)

Decisões:
- Meta do bot: `ceil(N / 2)`. Com `BREAK` nos sinais do parceiro, o plano ganha `breakShortfall = max(0, meta − acertos próprios)`, comparado depois de quedas e coordenação e antes de atraso de promoção e utilidade.
- Sem `BREAK` e com `ATTACK`, a utilidade soma `BREAK_WEIGHT × min(acertos, meta) / meta` (peso T, no catálogo novo). Sem nenhum dos dois, o plano é o da `bridge-8`.
- O bot nunca envia `BREAK`. `UTILITY_8` não muda nem quando usada no J.5.

- [ ] **Step 1: Testes que falham:** `signalMakesBotReserveHalfRoundedUp` (N = 2, 3 e 5 → 1, 2 e 3), `botFallsGateBeatsBreak`, `botWithoutDamageCardsStillPlansLegally`, `botNeverSendsBreak`, `withoutSignalsPlanEqualsBridge8`, `bridge8UnchangedInJ4`, `sameStateSamePlan`, `soloDefaultForPicksByRuleset`
- [ ] **Step 2:** rodar e ver falhar. **Step 3:** implementar. **Step 4:** `:core:test --rerun-tasks` verde.
- [ ] **Step 5: Harness opt-in** `DUO_BREAK_MEASURE=1`, semente pareada J.4 × J.5, escrevendo `entregas/evidencias-0.8.0/quebra-em-dupla-medicao.md`. Duplas: `coop+coop`, `ego+ego`, `nov+nov`, `bot+bot`, `nov(R)+bot(I)`, `bot(R)+nov(I)`. Lutas da §4 nos seus níveis, mais jornadas completas para a derrota de `nov+nov` em Kael na 1ª tentativa. Uma linha por critério da §9 com valor, alvo e PASSA/FALHA. `coop` sinaliza e tenta quebrar; `ego` ignora.

---

### Task 3: App (`:app`)

**Files:**
- Modify: `ui/{CombatScreen,BattlefieldStage,EnemyVisualSpec,WorldVisualAssets,PlaytestRules,RessonanciaViewModel,HomeAndAdventureScreens,JourneyScreens}.kt`, `MainActivity.kt`, apresentação e reprodução de eventos do combate
- Test: `android/app/src/test/kotlin/br/com/ressonancia/prototype/DuoBreakViewModelTest.kt` e um teste de captura em `androidTest` no padrão de `BattleFeedbackCaptureTest`

**Interfaces:** Consumes `DuoBreakRules.progress`, `PingType.availableIn`, `BotPolicies.soloDefaultFor`, `EnemyBlowBroken`.

Textos fixos:
- Contador: `Quebra 0/3 · falta Rhen e Ilsa`; com um lado cumprido, `Quebra 2/3 · falta Ilsa`; quebrado, `Golpe quebrado`
- Prévia: `Seu plano: 2 de 3 acertos. O resto depende de Ilsa.`
- Dica única: `Golpe carregado! Acertem este inimigo juntos, com pelo menos uma carta de cada um, para quebrar o golpe. Use o sinal Quebrar para chamar seu parceiro.`
- Interruptor: `Quebra em Dupla (teste)` — `Regras novas, só em jornadas novas de Solvarra neste aparelho.`

- [ ] **Step 1: Testes que falham:** `toggleStartsSolvarraJourneyInJ5`, `toggleOffStartsJ4`, `volteriaIgnoresToggle`, `resumeJ5Save`, `breakPingOnlyWhenChargedBlowInJ5`, `counterTexts`, `previewNeverReadsPartnerPlan`, `hintShownOnce`, `soloUsesBridge9InJ5`, `alphaHasWolfPortrait`
- [ ] **Step 2:** rodar e ver falhar. **Step 3:** implementar; Alfa = sprite do Eco-Lobo, escala maior e luz de líder; quebra = sprites `vfx_*`.
- [ ] **Step 4:** `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug` verde.
- [ ] **Step 5:** capturar no emulador, se houver AVD utilizável, e inspecionar as imagens. Sem emulador, declarar como não verificado.

---

### Task 4: Revisão, medição e fechamento

- [ ] Revisor novo lê o diff inteiro contra a spec; corrigir achados altos e médios.
- [ ] Rodar a medição com ao menos 1.000 sementes por luta. Critério que falhar: ajustar só números da §5 e medir de novo, com cada rodada registrada. Persistindo a falha, parar e levar ao autor.
- [ ] Atualizar a spec com os resultados, `docs/ROADMAP.md`, `README.md` e o registro de validação; `.\scripts\floorplan.ps1 refresh`, `describe`, `recent-work.json`, `build`.
- [ ] Remover `.claude/roadmap-hold`, rodar `.\scripts\higienizar.ps1` em simulação e conferir os alvos antes de aplicar.
