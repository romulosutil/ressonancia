# P1 — Regras de teste (5.0-T.3-cand4) nos modos locais

Código 0.2.5 (versionCode 31). Nada foi instalado nem jogado em aparelho por este operário; só compilação e testes JVM. O androidTest compila (`:app:assembleDebugAndroidTest`), mas não foi executado.

## Arquivos alterados (todos em `android/`, salvo README)
- `core/.../content/RulesetCatalogue.kt`: `localPlaytestRulesets` (só `rulesetT3Cand4`), `isLocalPlaytestRuleset`, `isLocallyPlayable(ruleset, content)` = `isSupported` ou candidato da lista com o mesmo `contentVersion`. `isSupported`, `rulesetFor`, `supportedRulesets`, `defaultRuleset`: **inalterados**.
- `app/.../persistence/SaveRepository.kt`: `load()` usa `isLocallyPlayable`; mensagem de incompatibilidade cita também o candidato; `AppPreferencesSnapshot.playtestRulesEnabled = false` (só no arquivo de preferências, nunca no `SaveSnapshot`).
- `app/.../ui/PlaytestRules.kt` (novo): escolha do ruleset (`forNewAdventure`, `forRestart`), textos e `PlaytestRulesBadge`.
- `app/.../ui/RessonanciaViewModel.kt`: `playtestRulesEnabled` no estado, `setPlaytestRulesEnabled`, `startNewAdventure(..., config: RulesetConfig? = null)`, `restartEntireAdventure` passa o ruleset da aventura atual, `preferencesSnapshotOf` (a preferência não se perde ao salvar outras).
- `app/.../ui/HomeAndAdventureScreens.kt`: interruptor na tela "Vamos formar a dupla"; cartas de herói e guia usam o ruleset da próxima aventura; "Treinar combos" usa `referenceScenarioRules` (T.2); etiqueta no cartão "Aventura em andamento" e na tela de relatório.
- `app/.../ui/NarratedAdventureScreen.kt`, `app/.../ui/CombatScreen.kt`: etiqueta na cena, no cabeçalho do combate, no menu e nas "Opções do Combate" (com nota de que recomeçar mantém as regras).
- `app/.../MainActivity.kt`: liga a tela ao ViewModel; Diário usa as regras da próxima aventura quando não há aventura.
- `app/build.gradle.kts`: versionCode 31, versionName 0.2.5.
- `core/src/test/.../RulesetExplicitnessArchitectureTest.kt`: `PlaytestRules.kt` entra na lista de arquivos autorizados a ler `defaultRuleset` (é caminho de criação). Única alteração em teste existente.
- `README.md`: seção "Código 0.2.5 (em preparação)".
- Testes novos: `core/.../LocalPlaytestRulesetsTest.kt` (3 + `RemoteRegistrationDefaultsTest` 1), `app/src/test/.../PlaytestRulesetTest.kt` (10), `app/src/androidTest/.../ui/PlaytestRulesetTest.kt` (4, só compilado).

## Onde fica a opção
Início > **Nova aventura** > (modo Solo ou Dupla no mesmo aparelho) > rolar até o interruptor **"Regras de teste (T.3 candidato)"** (abaixo do código de teste, acima de "Entrar na Taverna do Elo") > ligar > **Entrar na Taverna do Elo**. `testTag`s: interruptor `setting-toggle:playtest-rules`; etiqueta `playtest-rules-badge`; cena `narrated-scene`. Interruptor com `toggleable(role = Switch)`, linha de no mínimo 56 dp, rótulo e frase juntos no mesmo nó de acessibilidade. Frase: "Kael mais forte e Juízo mais cedo nos rastros. Para sessões de teste."

## Decisões
- **Recomeçar a aventura:** mantém o ruleset da aventura em curso (candidato continua candidato mesmo com a preferência desligada; aventura T.1/T.2 recomeça no padrão T.2 como antes, mesmo com a preferência ligada depois). Documentado no modal de opções.
- **Preferência lembrada:** sim, em `ressonancia_prefs_v1.json` (campo novo, padrão `false`). Não vai no save, então o save T.2 mantém formato e bytes (teste: ligar/desligar a opção deixa os bytes do save idênticos). Afeta só aventuras novas.
- **Remoto:** nenhum caminho do app leva a aventura local ao servidor. `RoomRegistration` usa `defaultRuleset` (T.2) por padrão (teste novo), `RoomService` e `RemoteHttpClient` seguem em `isSupported`. Servidor não foi tocado. Salas ficam sempre em T.2.
- **Treinar combos (cenários de referência):** seguem em T.2 mesmo com a opção ligada, sem etiqueta.
- **Retomar:** save com candidato + content `0.3.0-cand4` retoma; outros candidatos (cand/2/3), content diferente e versões desconhecidas continuam recusados com o arquivo intacto.
- **Textos:** conferi telas e ajuda; os números de Vida, Carga, Ressonância, Fogueira etc. já vêm do `config` (cena em andamento via `configFor`, ajuda via `rules`). Sem leitura de `defaultRuleset` em aventura em curso. Sobra um literal: "+4 em Ponte Flamejante" no cenário de referência "Kael fase 2", que espelha o valor fixo `bridgeBonusDamageFixed = 4` de `ReferenceScenarios.kt` (core); fica em T.2, não afeta o candidato.
- **Relatório:** `PlaytestReport` já carrega `rulesetVersion`; JSON e resumo Markdown de uma aventura candidata trazem `5.0-T.3-cand4` (teste).

## Testes (antes -> depois)
| Módulo | Antes | Depois |
|---|---|---|
| core | 219 (2 ignorados) | 223 (2 ignorados) |
| app | 125 | 135 |
| server | 43 | 43 |

Novos no app JVM: padrão desligado -> T.2; ligado -> cand4 em solo e dupla; preferência lembrada e não se perde; retomada do candidato (com preferência desligada depois); retry/recomeçar mantêm regras; save T.2 inalterado; recusa de cand3, content errado e versão desconhecida; relatório com `5.0-T.3-cand4`; cenários de referência em T.2; `forNewAdventure`/`forRestart`.

## Comandos e resultados
```
T=$PWD/.tooling; export JAVA_HOME=... ANDROID_HOME=... ANDROID_USER_HOME=... GRADLE_USER_HOME=...; cd android
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :app:testDebugUnitTest :server:test :app:assembleDebug :app:assembleDebugAndroidTest
```
Resultado final: BUILD SUCCESSFUL (2 min 36 s), 0 falhas. Duas execuções anteriores falharam por causas minhas, já corrigidas: o teste de arquitetura `RulesetExplicitnessArchitectureTest` (lista de arquivos com `defaultRuleset`) e um import faltando (`DpRect.height`) no androidTest.

Goldens (`core/src/test/resources/digests`): não tocados. Digests e testes T.1/T.2 passaram sem alteração.

## Pendências
- Rodar `PlaytestRulesetTest` (androidTest) no emulador e conferir visualmente o interruptor e a etiqueta (cena, combate, menu, opções, relatório), inclusive 320 dp e fonte 130%.
- Etiqueta no cabeçalho do combate (largura em telas estreitas) não foi vista em aparelho.
- Registro de validação da 0.2.5 e APK assinado: do orquestrador.
