# R1 - Relatório da refatoração A5-11 (somente movimento de código)

Escopo: `android/core/**`. Nenhuma assinatura pública, nome de classe `@Serializable`, `SerialName` ou pacote mudou; nenhum chamador em `app/` ou `server/` precisou de edição (os objetos já eram de nível superior, então basta mudá-los de arquivo no mesmo pacote).

## Mapa antigo -> novo

| Antigo | Novo | Símbolos | Linhas |
|---|---|---|---|
| `core/rules/TurnPlaybackAndAssistanceRules.kt` (1.396) | `core/rules/ContextualHelpAndAssistanceModels.kt` | `ContextualHelpTopic`, `NextStepGuidance`, `LegalEnemyTargetPreview`, `LegalPromotionTargetPreview`, `MoveDestinationOption`, `HandMergeOpportunity`, `CardActionEvaluation` | 164 |
| idem | `core/rules/PlanAssistanceRules.kt` | `object PlanAssistanceRules` | 610 |
| idem | `core/rules/TurnPlaybackBuilder.kt` | `object TurnPlaybackBuilder` | 629 |
| `core/replay/TelemetryAndReport.kt` (620) | `core/replay/PlaytestReport.kt` | `HeroTurnTelemetry`, `SharedTurnDamageTelemetry`, `CombatAttemptReport`, `PlaytestReport` | 81 |
| idem | `core/replay/TelemetryRecorder.kt` | `object TelemetryRecorder` | 193 |
| idem | `core/replay/ReferenceScenarios.kt` | `object ReferenceScenarios` | 229 |
| idem | `core/src/test/kotlin/.../core/replay/AgencyExplorationProbe.kt` (pacote `br.com.ressonancia.core.replay` mantido) | `AgencySimulationMetrics`, `object AgencyExplorationProbe` (só `ContractRulesTest` os usa; a chamada qualificada segue válida) | 133 |
| `core/rules/GameEngine.kt` (2.305 -> 2.350) | mesmo arquivo | `executeSingleAction` mantém guardas (caído/PASS/vitória) e despacha por verbo para `executeMoveAction` (FREE_MOVE/PAID_MOVE), `executeBridgeAction`, `executeUltimateAction`, `executePlayAction` (privadas, logo após `executeSingleAction`) | +45 |

Corpos movidos verificados byte a byte (módulo cabeçalho/imports) contra o backup `.work-backups/backup-orquestrador-rodada1-20261027`. Imports não usados foram removidos de cada arquivo novo. Finais de linha preservados (arquivos de `replay/` CRLF; `rules/` LF, como no original). Nos extraídos de `GameEngine`, os `return currentState` internos continuam retornando da função, e o `currentState` final virou `return currentState`; `hero` é recomputado a partir do mesmo estado de entrada (idêntico ao original). Só `executeBridgeAction` recebe `isPreviewSimulation` (único que o usa).

## app / server inalterados
`diff -rq` de `android/app/src` e `android/server/src` contra o backup: sem diferenças. `core/src/test/resources/digests/*` idênticos ao backup (goldens não regravados). Em `core` só diferem os arquivos acima.

## Testes finais
`BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline :core:cleanTest :server:cleanTest :app:cleanTestDebugUnitTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug` -> BUILD SUCCESSFUL (testes forçados a reexecutar; sem cache).

- core: 156 testes, 1 ignorado, 0 falhas
- server: 43 testes, 0 falhas
- app (unit): 125 testes, 0 falhas
- `:app:assembleDebug` OK (`app/build/outputs/apk/debug/app-debug.apk`)

Não verificado: instalação/execução em aparelho (fora do escopo desta refatoração).
