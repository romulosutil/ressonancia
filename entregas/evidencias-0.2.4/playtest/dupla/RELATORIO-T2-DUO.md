# T2-DUO — harness de dupla local sob 5.0-T.2, salvar/retomar e continuidade de saves T.1

Data: 2026-10-27. Escopo: simulação JVM (Kotlin, `:core` e `:app` unit tests) numa cópia do código em sandbox.
**Nada foi instalado nem jogado em aparelho**; nenhum arquivo de `C:\Users\sutil\dev\Pessoal\rpg-coop` foi alterado.

Sandbox: `...\scratchpad\t2-duo\android` (código atual, 0.2.4, padrão T.2) · `android-t1` (cópia idêntica para rodar T.1 em paralelo) ·
`old-023` (motor 0.2.3, só T.1: cópia do `scratchpad\pt2`, cujo `core/src/main` é idêntico a `scratchpad\base`).

## 1. Método

1. Harness PT2 (`DuoPlaytestHarness`/`DuoAppSimulator`/`DuoPlanningEmulation`) sem mudança de política, com ganchos que
   só leem estado (sem RNG — trajetórias inalteradas, comprovado pelos digests) para um verificador extra,
   `T2ExtraChecks.kt` (prefixo `T2X_` nas violações). Diff dos ganchos: `fontes/DuoPlaytestHarness-ganchos.diff`.
   - versão de regras: aventura/combate/relatório = versão pedida; Vida máxima de heróis;
   - Vida máxima de cada inimigo = config do estado (Lobo 35/55, Sentinela 45/70, Kael 540);
   - **números das intenções** (o que `formatAnimatedEnemyIntentionText` mostra): cada componente anunciado ∈ valores do
     config do estado (base fase 1/2 + Fúria do turno + Uivo acumulado); se não, diz se casa com a outra versão;
     Uivo e Guarda anunciados também;
   - golpe inimigo real: dano bruto = componente anunciado (direto ou redirecionado por Provocar); violação se acima;
   - **Ressonância**: `fixedDamage` do evento = config; exatamente 1 golpe de Ressonância; reprodução **gerada pelo
     motor** (`causeAndEffectSteps`, o que o app mostra) soma −Vida/−Guarda = golpe real (pega −200/dobro);
     texto do passo traz "N de dano fixo" com N do config e nunca o N da outra versão; manchete e
     `contributionSummary` = Vida+Guarda efetivos;
   - textos: dica de ajuda `SLOT_U`/`INTENCOES` (Ressonância, Fúria) com `configFor`; cena da Fogueira (cura, bônus
     de Ponte, Descansar com Vida máx.) e portão de Kael (Vida/limiar) com os números do config;
   - recuperação de Caído pós-vitória = `maxHp * fallenPostVictoryRecoveryPct / 100`;
   - contagem de quedas (Caído), tentativas de novo por nó/fase.
   Todos os invariantes originais do harness continuam (cartas/IDs/donos, prévia × resolução, botão de alvo, idempotência,
   determinismo de turno, save/retomada com JSON igual ao `SaveRepository` em ~13 categorias de ponto, replay completo
   sem saves, relatório, softlocks).
2. T.2 seeds 1–800 (blocos 1–400 e 401–800, mesma derivação de perfil por índice que o PT2) e T.1 seeds 401–800.
3. Continuidade cruzada com **saves gerados pelo motor 0.2.3** (não pelo código novo):
   - `CrossDriver.kt` (compilado sem mudança nas duas árvores): piloto determinístico só de estado — bot planeja os dois
     heróis via emulação do app LOCAL_DUO; 1/3 das seeds Ilsa só passa e 1/6 ninguém age contra Kael (força Caído,
     derrotas, "tentar de novo", Fúria e fim em derrota).
   - `CrossGenerateOldTest` (árvore 0.2.3): seeds 401–460, grava JSON (mesma configuração do `SaveRepository`) de
     aventura+relatório+resultado pendente na 1ª ocorrência de cada ponto e o digest final.
   - `CrossContinuityTest` (árvore 0.2.4): (a) do zero em T.1 deve dar o mesmo digest/passos do 0.2.3; (b) cada save 0.2.3
     decodificado deve ser igual ao estado do código novo no mesmo passo, re-codificar byte a byte igual, e jogado até o
     fim deve dar o **mesmo digest final do 0.2.3**, com `T2ExtraChecks(T.1)` em todo estado/turno; (c) depois, 20
     aventuras novas (padrão) devem ser T.2 do início ao fim.
   - `AppCrossSaveContinuityTest` (`:app`): os mesmos saves 0.2.3 embrulhados em `SaveSnapshot` schema 1 (`5.0-T.1`/`0.2.0`)
     via `SaveRepository.saveAtomic` → `load()` → `RessonanciaViewModel`; o ViewModel joga até o fim (votos, passar
     aparelho, planos via `updateActiveHeroPlan`, confirmar, reprodução, vitória, tentar de novo, excesso); checa números
     T.1 (inimigos, intenções e texto de intenção, ajuda, Ressonância, golpes), o save gravado depois continua T.1 e,
     no mesmo ViewModel, `startNewAdventure` gera aventura/save/relatório T.2 com primeiro combate em números T.2.
4. `RulesetDigestRegressionTest` (T.1 e T.2, seeds 1–200) no sandbox.

## 2. Volume

| Corrida | Aventuras | Turnos resolvidos | Comandos | Pontos de save/retomada | Replays comparados |
|---|---|---|---|---|---|
| T.2 seeds 1–400 | 400 | 6.107 | 84.917 | 34.284 | 84.917 cmds |
| T.2 seeds 401–800 | 400 | 6.026 | 84.747 | 34.293 | 84.747 cmds |
| T.1 seeds 401–800 | 400 | 5.432 | 76.388 | 30.977 | 76.388 cmds |
| Cruzada core (saves 0.2.3) | 60 + 713 continuações + 20 novas T.2 | 8.278 | 50.701 | 713 saves 0.2.3 retomados | — |
| Cruzada app (ViewModel) | 20 seeds, 243 saves 0.2.3 jogados pelo ViewModel até o fim + 20 novas T.2 | 2.736 | — | 243 | — |

Pontos de retomada por categoria (T.2 1–800): partialPlan 33.946 · firstPlanConfirmed 11.744 · afterResolutionBeforePlayback
12.133 · midVote/voteUnlocked 1.600+1.600 · victoryPending/afterVictory 1.512+1.512 · defeat 347 · afterRetry 321 ·
awaitingExcessDiscard 190 · random 3.672.

## 3. Violações (esperado 0)

| Corrida | Violações (originais + T2X) | Fricções |
|---|---|---|
| T.2 1–400 | **0** | 450 (158 OFFER_BREAKS_OWN_EARLIER_ACTION.warned, 292 PARTNER_BRIDGE_LOCKS_PLANNED_CARD) |
| T.2 401–800 | **0** | 407 (148 / 259) |
| T.1 401–800 | **0** | 381 (138 / 243) — igual ao 0.2.3 |
| Cruzada core | **0** | — |
| Cruzada app (ViewModel) | **2** (`RESONANCE_PLAYBACK`, ver §7) | — |

Nenhuma ocorrência de: PREVIEW_DAMAGE_MISMATCH, PREVIEW_VALIDITY_MISMATCH, OFFERED_ACTION_*, EVAL_TARGET_DAMAGE_DIFFERS
(botão de alvo × prévia × resolução), RESONANCE_PLAYBACK_HP_WRONG/CONTRIBUTION_WRONG/HEADLINE_CLAIMS_STUN, SAVE_*,
DETERMINISM_*, IDEMPOTENCY_*, CARD_*, HP_*, SOFTLOCK_*, REPORT_*, nem nenhum T2X_*.
As duas fricções são as já conhecidas de PT2 (avisadas na oferta e na prévia / Ponte do parceiro em trânsito); sobem
com T.2 só porque há mais turnos.

Checagens T2X executadas (T.2 1–800): 212.646 componentes de intenção, 10.492 golpes inimigos comparados com o anunciado
(10.109 iguais, 383 redirecionados por Provocar, 0 acima, 0 abaixo), 199 Ressonâncias (todas bruto = 100, reprodução
e manchete corretas), 3.112 textos de cena (800 da Fogueira), 800 dicas de ajuda, 37 recuperações de Caído pós-vitória
(36 Kael, 1 encontro) com 25% exatos. Em T.1 401–800: 96 Ressonâncias todas bruto = 50, 96.641 componentes de intenção.

## 4. T.2 × T.1 (mesmas seeds 401–800, mesmos perfis)

| | T.1 (=0.2.3) | T.2 | T.2 seeds 1–400 |
|---|---|---|---|
| Vitórias / DEFEAT_TREATABLE | 370 / 30 | 356 / 44 | 356 / 44 |
| Derrotas de combate (total) | 100 | 170 | 177 |
| Tentar de novo após derrota (Kael / encontro) | 70 / 0 | 125 / 1 | 130 / 3 |
| Quedas (Caído) Rhen / Ilsa | 104 / 101 | 176 / 180 | 184 / 191 |
| Caídos recuperados pós-vitória | 5 | 16 | 21 |
| Turnos resolvidos | 5.432 | 6.026 (+11%) | 6.107 |
| Descartes de excesso | 105 | 85 | 105 |
| Ressonâncias | 96 (50) | 107 (100) | 92 (100) |

Por perfil (T.2 401–800): os perfis fortes seguem 16/16; as derrotas extras vêm de duplas com RANDOM
(RANDOM+MERGE_ALWAYS 9 derrotas vs 1; BRIDGE_HEAVY+RANDOM e MERGE_ALWAYS+RANDOM 1 cada, antes 0).
Fluxo de derrota: todo DEFEAT levou a "tentar de novo" (turno 1, Vida cheia, mesma semente, idempotente) até o
limite do harness (2 por nó); no 3º, a sonda confirmou nova tentativa válida e a aventura foi encerrada como
DEFEAT_TREATABLE. Zero softlocks, zero combates acima de 150 turnos, zero aventuras sem fim (limite de 6.000 comandos
nunca atingido). Caído com plano aberto, planejador ativo Caído e Ponte para Caído: 0.

## 5. Regressão T.1 401–800 contra 0.2.3

`summary-T1-401-400.md` comparado linha a linha com `entregas\evidencias-0.2.3\playtest\depois\summary-401-400.md`:
**idêntico** (resultados, perfis, todos os contadores, as 381 fricções e as amostras), exceto a linha de cabeçalho
(agora traz "regras 5.0-T.1" e o tempo) e os contadores novos `t2x.*`. Os agregados batem.
Digests T.2 seeds 1–200 desta corrida = `duo-5.0-T.2-seeds-1-200.txt` (os ganchos não mudaram trajetórias).
`RulesetDigestRegressionTest`: **verde** (2 testes; T.1 = digests pré-0.2.4 e T.2 = digests registrados).

## 6. Continuidade cruzada (saves T.1 → código novo)

Core (`cross-continuidade-T1.md`): 60 aventuras T.1 geradas pelo motor 0.2.3 (50 vitórias, 10 terminadas em derrota),
**713 saves 0.2.3** retomados: início 60, voto parcial na taverna 60, combate 1 t1 rascunho 60, t2 um plano confirmado 55,
t3 reprodução pendente 1, vitória pendente 110 (encontro+Kael), Fogueira 60 + voto parcial na Fogueira 60, Kael início 60,
Kael t3 rascunho 50, Kael t5 reprodução pendente 46, Kael fase 2 50, Kael Fúria 14, Caído 7, derrota 10,
após tentar de novo 10.
- do zero no código novo em T.1: 60/60 com digest, passos e desfecho iguais ao 0.2.3;
- 713/713 saves decodificados iguais ao estado do código novo no mesmo passo; 713/713 re-codificam byte a byte iguais;
- 713/713 continuações chegam ao **mesmo digest final do 0.2.3**, com todos os estados/turnos em números T.1
  (321 Ressonâncias bruto 50; intenções e Vida de inimigos T.1; `configFor` = T.1); 0 violações;
- depois disso, 20 aventuras novas pelo padrão: todas T.2 (16 vitórias, 4 derrotas; 9 Ressonâncias bruto 100);
- nenhuma mistura de números entre versões num mesmo estado.

App (`cross-app-viewmodel-T1.md`): 20 seeds (401–420), **243 saves 0.2.3** em `SaveSnapshot` schema 1 → `SaveRepository.load()` = `Loaded` (243/243,
aventura idêntica), `RessonanciaViewModel` aceita (sem aviso de incompatível), joga até o fim (192 vitórias, 51 fins em
derrota, 98 "tentar de novo", 2.736 turnos, 16.334 estados, 19.562 componentes de intenção e o texto
`formatAnimatedEnemyIntentionText`, 2.840 golpes inimigos, 99 Ressonâncias — todos em números T.1), save gravado depois
segue `5.0-T.1` no cabeçalho, aventura e relatório. No mesmo ViewModel, `startNewAdventure` → save/aventura/relatório
`5.0-T.2` e primeiro combate com Lobo 55 / Sentinela 70 (20/20). Na carga em dupla o ViewModel só reativa a tela de
passar o aparelho (esperado, privacidade). `RulesetSaveContinuityTest` (3 testes do projeto): verde.
**Exceção (2 violações)**: saves 0.2.3 gravados com a reprodução de um turno de Ressonância Dupla pendente — ver §7.

## 7. Bugs

### B1 (baixa) — reprodução salva pelo 0.2.3 mostra a Ressonância em dobro depois da atualização
- Onde aparece: save do 0.2.3 (T.1) feito com a reprodução de um turno com Ressonância Dupla pendente
  (`pendingAnimationResult`) — e, pelo mesmo mecanismo (não exercitado no teste), o "último turno" do histórico
  (`lastCompletedTurnResult`). Em 0.2.4, os textos flutuantes mostram "−50 Vida" duas vezes (passo do golpe +
  passo "⚡ RESSONÂNCIA DUPLA") para 50 reais. Barras de Vida ficam certas (usam `remainingHp` dos eventos).
  Números são T.1 (sem mistura de versões); é o defeito antigo de contagem dobrada preservado no dado salvo.
- Causa provável: o 0.2.3 gravava o passo `DoubleResonanceTriggered` com `damageToHp = ev.fixedDamage`
  (`scratchpad/base/core/.../rules/TurnPlaybackAndAssistanceRules.kt:916`; 0.2.4 corrigiu para 0 em
  `core/.../rules/TurnPlaybackAndAssistanceRules.kt:1088-1100`). O app 0.2.4 restaura os resultados como estão
  (`app/.../ui/RessonanciaViewModel.kt:102-104`) e exibe `step.damageToHp` sem recalcular
  (`app/.../ui/BattlefieldStage.kt:362`, `app/.../ui/CombatPlaybackAndHelpComponents.kt:1123`).
- Frequência: 10 dos 60 saves 0.2.3 de "Kael t5 reprodução pendente" tinham Ressonância; só aparece se o processo
  morreu/foi fechado exatamente nessa reprodução antes de atualizar o APK.
- Reprodutor mínimo: `out/repro/LegacyResonancePlaybackReproTest.kt` + `out/repro/save-023-seed412-ressonancia-pendente.json`
  (coloque o JSON em `core/src/test/resources/t2duo/`): imprime `real=50 armazenado(0.2.3)=100 reconstruído(0.2.4)=50`
  e passa documentando o defeito. Correção sugerida (não aplicada): na carga, reconstruir `causeAndEffectSteps` de
  `pendingAnimationResult`/`lastCompletedTurnResult` com `TurnPlaybackBuilder.buildCauseAndEffectTimeline(events,
  configFor(nextState))`, ou zerar `damageToHp` dos passos `DoubleResonanceTriggered`.

Nenhum outro bug de produto encontrado.

Observações (não são defeitos visíveis hoje, apenas fragilidade se T.x futuros divergirem nesses campos):
- `DuoPlaytestHarness.kt:565` e `:581` (harness, não produto) validam `sparkMeterMax`/`handTargetPositions` com
  `defaultRuleset` em vez de `configFor(combat)`; e `:608` reconstrói a timeline com o config padrão. Hoje T.1 = T.2
  nesses campos.
- `app/.../ui/HowToPlayGuide.kt:24` e `VictoryJournalScreen.kt:70` usam `defaultRuleset` para textos de ajuda/bestiário;
  os números mostrados ali (ações por turno, teto/medidor de Centelhas, janela do Supremo, Vida e limiar de Kael) são
  iguais em T.1 e T.2, então um save T.1 não mostra número errado. Os textos com números que mudaram (Ressonância,
  Fúria, intenções, Fogueira) usam `configFor(...)`/estado.

## 8. Arquivos

- `out/summary-T2-1-400.md`, `out/summary-T2-401-400.md`, `out/summary-T1-401-400.md` (+ `digests-*.txt`, `gradle-*.log`)
- `out/cross-continuidade-T1.md`, `out/cross-app-viewmodel-T1.md`, `out/cross-saves-023/<seed>/` (saves 0.2.3 + manifest + final)
- `out/repro/`: reprodutor B1
- `out/fontes/`: `T2ExtraChecks.kt`, `DuoPlaytestHarness-ganchos.diff`, `CrossDriver.kt`, `CrossGenerateOldTest.kt`,
  `CrossContinuityTest.kt`, `AppCrossSaveContinuityTest.kt`

Reproduzir (Git Bash, no sandbox): `source ../../gradle-env.sh`; `PT2_SEED_START=401 PT2_SEEDS=400 PT2_RULESET=5.0-T.1
PT2_STRICT=false ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest' --rerun` (a propriedade `pt2.ruleset`
chega ao teste pela variável `PT2_RULESET` ou por `core/pt2-run.properties`; `-D` no Gradle não é repassado ao JVM de teste).
