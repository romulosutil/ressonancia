# RELATÓRIO PT2 — Playtest da dupla local e integridade de regras

Regras `5.0-T.1` / conteúdo `0.2.0` (catálogo central). O código de produção não foi alterado. Tudo foi executado no sandbox `scratchpad/pt2` com `./gradlew --offline :core:test` (JVM 21, Windows).

**O que este relatório cobre:** testes JVM do motor puro (`:core`), mais uma emulação, por comandos, dos caminhos `LOCAL_DUO` do `RessonanciaViewModel`. Nada foi instalado nem jogado em aparelho, e a interface Compose não foi renderizada. Quando um achado cita código de UI (`app/...`), a consequência visual foi deduzida da leitura desse código, não vista na tela.

## 1. Resumo numérico

| Item | Lote A (seeds 1–400) | Lote B (seeds 401–800) | Total |
|---|---|---|---|
| Aventuras completas, dupla local, dois humanos simulados | 400 | 400 | **800** |
| Vitória sobre Kael / derrota tratável (2 retentativas por nó esgotadas) | 369 / 31 | 369 / 31 | 738 / 62 |
| Rota vila / rastros (rota escolhida, inclusive nas aventuras que terminaram em derrota) | 200 / 200 | 198 / 202 | 398 / 402 |
| Turnos resolvidos | 5.389 | 5.509 | 10.898 |
| Comandos aplicados (voto, rascunho, confirmação, descarte, vitória, retentativa) | 74.073 | 75.655 | 149.728 |
| Turnos de herói planejados | 10.687 | 10.931 | 21.618 |
| Ações oferecidas pela assistência e aplicadas pelos setters do ViewModel | 43.509 | 44.477 | 87.986 |
| Derrotas (todas retentadas ou com retentativa provada possível) | 104 | 108 | 212 |
| Descartes obrigatórios por excesso | 97 | 99 | 196 |
| Votos discordantes / desempates pelo líder | 500 / 348 | 500 / 337 | 1.000 / 685 |
| Reinícios de luta no meio do combate (turno 3) | 31 | 31 | 62 |
| **Violações de invariantes** | **0** | **0** | **0** |

Perfis: 5×5 pares (Rhen × Ilsa) entre `RANDOM` (aleatório entre ações oferecidas), `GREEDY`, `BRIDGE_HEAVY`, `NEVER_COOP` e `MERGE_ALWAYS`, com votos `AGREE`, `DISAGREE` e `RANDOM`. Cada par jogou 32 aventuras.

Duas observações sobre os resultados por par: `RANDOM+RANDOM` perdeu as 32 aventuras e `RANDOM+BRIDGE_HEAVY` perdeu 30 de 32, com média de 47–51 turnos. Todos os demais pares venceram.

Tempo de execução: cerca de 1 min por lote de 400 aventuras.

### Invariantes verificadas (contagens somadas dos dois lotes)

- **Conservação de cartas** (150.528 verificações de estado; 3,46 milhões de cartas físicas conferidas):
  - os 24 IDs existem exatamente uma vez entre mãos, montes, descartes e exílio;
  - o objeto `PhysicalCard` (dono, habilidade e tipo) nunca muda;
  - monte, descarte e exílio só contêm cartas do próprio dono;
  - nenhuma pilha mistura habilidades.
  - **0 falhas.**
- **Prévia do plano == resolução**, na mesma entrada e com o parceiro passando:
  - validade: 67.072 slots;
  - dano: 30.869 golpes;
  - Centelhas próprias: 21.618 planos.
  - **0 falhas.** Prévia e resolução usam a mesma `computeHeroHitAgainstEnemy`; não existe outra regra de dano na prévia.
- **Oferecida ⇒ aceita:** das 87.986 ações oferecidas, **0 foram rejeitadas** pelos setters + `validatePlannedAction`. Além disso, 71.768 verificações "aplicada sozinha" (resolução isolada logo após entrar no rascunho) tiveram **0 falhas da própria ação oferecida**.
- **Não oferecida ⇒ recusada:** 22.249 sondagens. 50 foram aceitas pelo validador; 7 delas falham na resolução (ver PT2-5).
- **Idempotência:** 16.844 reaplicações (voto, turno com o mesmo `resultId`, descarte, vitória, retentativa) mantiveram o estado idêntico, sem eventos novos. Além disso, cada turno foi resolvido duas vezes a partir da mesma entrada, com resultado idêntico.
- **Determinismo:** as 800 aventuras foram reexecutadas comando a comando e comparadas em todos os 149.728 estados. Também foi feito um digest SHA-256 do estado final + relatório das seeds 1–400 em duas JVMs separadas: `digests-1-400-jvmA.txt` e `jvmB` são idênticos.
- **Salvar/retomar:** o JSON usa a mesma configuração do `SaveRepository` (`prettyPrint`, `ignoreUnknownKeys`, `encodeDefaults`). Cada ponto foi codificado, decodificado e, a partir daí, o jogo continuou com o estado decodificado.
  - meio do voto: 1.600;
  - voto liberado: 1.600;
  - plano parcial: 29.179;
  - primeiro plano confirmado: 10.720;
  - após a resolução, antes da reprodução, com `TurnResolutionResult` pendente: 10.898;
  - aguardando descarte: 196;
  - derrota: 212;
  - após retentativa: 212;
  - vitória pendente / após vitória: 1.538 / 1.538;
  - aleatórios: 3.327.
  - **0 diferenças.** Também não houve diferença na igualdade estrutural, na estabilidade do JSON nem na prévia antes/depois de retomar.
- **Término sem softlock:** 0 casos. Foram cobertos:
  - limite de comandos e de turnos (150 por luta);
  - cena sem opções;
  - voto sem progresso;
  - descarte sem progresso ou sem herói pendente;
  - planejador ativo Caído ou já confirmado;
  - turno sem avanço.
  - Também houve 0 turnos sem nenhuma ação útil oferecida (`DEAD_TURN`) e 0 mãos vazias.
- **Relatório** (800 relatórios): 0 falhas. Foram conferidos:
  - Σ dano em Vida (heróis + Ressonância) == Vida perdida pelos inimigos, por tentativa;
  - Σ dano recebido == Vida perdida por herói;
  - `outcome`, número de logs, `careerSparksAfterTurn`, `rhenBrasaPct`;
  - resumos de vitória e Markdown;
  - escolhas registradas.

## 2. Achados — confirmados por execução

### PT2-1 — Reprodução mostra a Vida perdida na Ressonância duas vezes · Severidade **média** · Categoria **UX / relatório**

- **Frequência:** 177 de 177 Ressonâncias (94 no lote A, 83 no B). A reprodução soma −100 de Vida nos passos da Ressonância; o real foi 50, ou menos quando há Guarda ou excesso.
- **Reprodução:** `Pt2ReproducersTest.pt2_1_resonancePlaybackShowsHpLossOnce`, usando `ReferenceScenarios.createDoubleResonanceReadyScenario()` com os dois Supremos no slot 1. Resultado: `expected:<50> but was:<100>`. No harness, as primeiras seeds afetadas são 8, 12 e 13 (Kael, turno 6).
- **Causa:** `core/.../rules/TurnPlaybackAndAssistanceRules.kt:909-920`. O passo de `DoubleResonanceTriggered` usa `damageToHp = ev.fixedDamage`, além do passo do `DamageDealtToEnemy(isResonance)` (linha 827, `hpLost`).
- **Efeito na interface (deduzido do código, não visto em aparelho):** o app exibe "−N Vida" por passo (`app/.../BattlefieldStage.kt:362` e `CombatPlaybackAndHelpComponents.kt:1121`). A Ressonância provavelmente aparece como "−50 Vida" duas vezes.
- **Correção sugerida:** no passo da Ressonância, usar `damageToHp = 0`, ou fundir os dois passos e usar o `hpLost`/`absorbedByGuard` do evento de dano.

### PT2-1b — Ressonância letal: resumo e manchete com números/efeitos que não aconteceram · Severidade **baixa** · Categoria **UX / relatório**

- **Frequência:** 9 resumos e 10 manchetes errados (seeds 95, 232, 347, 384, 392…). Quando a Ressonância derruba Kael:
  - `contributionSummary.resonanceDamage = 50`, mas a Vida real perdida foi de 28 a 39, e o restante foi excesso;
  - a manchete diz "intenção cancelada por Atordoar!", mas `stunned=false`.
- **Reprodução:** `pt2_1b_resonanceKillingBlowSummaryUsesRealNumbers` (Kael com 100 de Vida). Resultado: `expected:<25> but was:<50>`.
- **Causa:**
  - `TurnPlaybackAndAssistanceRules.kt:1178` (`resonanceDamage = resEv.fixedDamage`) e `:1163`;
  - `GameEngine.kt:2117` e `TurnPlaybackAndAssistanceRules.kt:915`, cujo texto fixo ignora `ev.stunned`.
- **Correção sugerida:** somar `hpLost + absorbedByGuard` do evento de dano da Ressonância e condicionar o texto a `stunned`.

### PT2-2 — Número do botão de alvo diverge da prévia do plano e da resolução · Severidade **média** · Categoria **prévia**

- **Frequência:** em 7.049 de 30.546 jogadas com alvo (**23,1%**), o valor de `evaluateCardOptions.enemyTargetPreviews` (botão "🎯 Atacar X — N dano previsto") é diferente do valor da prévia do plano. A prévia do plano, por sua vez, sempre bateu com a resolução.
- **Causas, por frequência:**
  - 5.308: Brasa ganha por fusão anterior do próprio Rhen no M ou num slot pago;
  - 1.343: golpe ou status próprio anterior (Chamuscar, morte do alvo, Guarda);
  - 373: o M mudou a pilha;
  - 25: substituição de um movimento pago da mesma carta. Aqui o botão mostra o rank após o movimento substituído (ex.: Prisão Ouro 14) e a jogada sai Bronze (8). Seeds 81, 102, 136, 199, 272, 298.
- **Reprodução:** `pt2_2_targetButtonDamageEqualsPlanPreviewAndResolution`. Rhen com 1 Centelha de carreira; o M funde duas Posturas; Impacto Bronze no slot 1. Resultado: prévia do plano 13 == resolução 13, mas o botão mostra 12 (`expected:<13> but was:<12>`).
- **Causa:** `TurnPlaybackAndAssistanceRules.kt:272-274` e `:297-299`. `previewCardHitAgainstEnemy(state, …)` usa o estado **atual**, e `effectiveStack` usa a mão **após o plano inteiro**. Nenhum dos dois usa o estado simulado imediatamente antes de `nextOpenSlot`.
- **Correção sugerida:**
  - expor em `GameEngine` o `simulateOwnPlanUpTo(…, nextOpenSlot)`, hoje privado;
  - calcular `enemyTargetPreviews` e `effectiveStack` sobre esse estado;
  - ao substituir o slot da mesma carta, simular o plano sem esse slot.

### PT2-3 — Selo "fusão" dos destinos de movimento calculado na mão errada · Severidade **média-baixa** · Categoria **prévia / UX**

- **Frequência:** em 895 de 29.308 movimentos oferecidos (3,1%), `moveDestinations[].triggersMerge`/`grantsSpark` disse o contrário do que aconteceu (resolução isolada, parceiro passando):
  - 699 movimentos grátis (4,6% dos M aplicados), **todos** com ações pagas já planejadas: o selo é calculado sobre a mão depois dessas ações, mas o M resolve antes delas;
  - 196 movimentos pagos (1,4%), **todos** ao substituir o movimento pago já marcado da mesma carta.
- **Consequência:** 92 casos (`OFFER_BREAKS_OWN_EARLIER_ACTION`; seeds 1, 12, 33, 38…) em que a ação oferecida invalida, sem aviso na oferta, uma ação própria já planejada. Exemplos: Ponte no slot 2 falha com `ORIGIN_IN_PARTNER_HAND`; um Véu Bronze sai Prata e consome as duas cópias. A prévia do plano (revisão) acusa a falha em 92/92 casos.
- **Reprodução:** `pt2_3_freeMoveMergeBadgeMatchesResolutionWhenPaidActionsArePlanned`. Mão de Ilsa [Véu1, Prisão, Véu2, Elo]; slot 1 joga Véu1; M "Véu2 → Posição 1". O selo diz que não há fusão, mas a resolução funde e o slot 1 resolve como Prata (`expected:<true> but was:<false>`).
- **Causa:** `TurnPlaybackAndAssistanceRules.kt:420-430` (`currentHandForMoves = simHand` do plano inteiro). O mesmo vale para `findMergeOpportunitiesInHand` (`:155`), que alimenta "Fusão Grátis disponível (M)".
- **Correção sugerida:**
  - para M, usar a mão anterior a qualquer ação paga (prévia do plano com pagos = Passar e `freeMove = null`);
  - para movimento pago, simular até `nextOpenSlot` sem o slot substituído;
  - avisar na oferta quando a nova ação muda a validade de outra já planejada (reaproveitar `isValidInPreview` da prévia resultante).

### PT2-4 — Ponte oferecida e enviada a parceiro Caído · Severidade **baixa-média** · Categoria **regra / UX** (decisão de design a confirmar)

- **Frequência:**
  - `canSendBridge = true` com o parceiro Caído em 130 turnos de herói;
  - 21 envios efetivos (seeds 51, 101, 161…): as cartas ficam presas na mão de quem não age até o fim da luta;
  - 6 descartes obrigatórios na mão do herói Caído (pedidos ao jogador no aparelho compartilhado).
- **Reprodução:** `pt2_4_bridgeIsNotOfferedTowardsFallenPartner`. O teste confirma que a carta vai parar na mão da Ilsa Caída e depois falha na asserção `canSendBridge == false`.
- **Causa:**
  - `TurnPlaybackAndAssistanceRules.kt:411-418` não checa `partner.isFallen`;
  - `GameEngine.kt:169-181` (validação) e `:827-985` (execução) também não checam.
  - Por contraste, Véu e Elo checam alvo Caído. O GDD §10 diz "Caído: sem compra e ações; mão fica preservada", e §6.3 não proíbe o envio.
- **Correção sugerida:** decidir a regra. Se for proibir, bloquear na assistência e no validador. Se for permitir, avisar na oferta que a carta fica presa.

### PT2-5 — `validatePlannedAction` aceita Elo com Rhen Caído · Severidade **baixa** · Categoria **regra / validação**

- **Frequência:** 7 sondagens (seeds 241, 301…). A assistência marca `canPlay = false`, mas o validador aceita. Na resolução: `TARGET_HERO_FALLEN`, carta descartada e ação gasta.
- **Alcance no app:** não atingível pela UI atual, que filtra por `canPlay`. Atinge qualquer caminho que confie só no validador (plano remoto/servidor, testes, bot futuro).
- **Reprodução:** `pt2_5_validatorRejectsEloWhenRhenIsFallen`.
- **Causa:** `GameEngine.kt:202-228`, que não verifica `state.rhen.isFallen` para `ELO_INSPIRACAO`.
- **Correção sugerida:** recusar com `TARGET_HERO_FALLEN`.

### PT2-6 — `resolveMandatoryExcessDiscard` aceita carta de herói que não está pendente · Severidade **baixa** · Categoria **robustez de regra**

- **Comportamento:** com Ilsa pendente (7 posições), uma chamada com `heroId = RHEN` descarta uma carta de Rhen e mantém o excesso de Ilsa.
- **Alcance no app:** o ViewModel sempre passa `pendingExcessDiscardHero`, então no fluxo do app isto é suspeita. No motor, foi confirmado por execução.
- **Reprodução:** `pt2_6_excessDiscardOnlyFromPendingHero`.
- **Causa:** `GameEngine.kt:580-604`. Também não há verificação de que a carta existe; um ID inexistente consome o `commandId` sem progresso.
- **Correção sugerida:** recusar quando `heroId != state.pendingExcessDiscardHero` ou quando a carta não está na mão, sem registrar o `commandId`.

### PT2-7 — Números fora do catálogo central · Severidade **baixa** · Categoria **regra / catálogo**

- **Brasa:** `HeroCombatState.brasaBonusPct = minOf(30, careerSparksGained * 5)` (`model/CombatModels.kt:76-77`) ignora `RulesetConfig.rhenBrasaPctPerSpark/rhenBrasaMaxPct`. A telemetria usa o config. Hoje os valores coincidem, mas um ajuste no catálogo desalinharia dano e relatório.
  - Reprodução: `pt2_7_brasaComesFromRulesetConfig` (`expected:<12> but was:<11>`).
- **Textos fixos:**
  - opções da Fogueira, "Rhen 80/80, Ilsa 60/60", "+20", "+4" (`adventure/AdventureEngine.kt:88,95`);
  - resumo "Vida 80/60" (`:410`);
  - encerramento "+4" (`:156`).
  - Reprodução: `pt2_7b_campfireTextFollowsAdventureMaxHp`.
- **Correção sugerida:** derivar do `RulesetConfig` e do estado (`rhenMaxHp`, `campfirePrepareHealAmount`, `bridgeBonusDamageFixed`).

## 3. Fricções de experiência (comportamento conforme a regra; medido)

- **PT2-8 — A Ponte do parceiro trava a ação planejada do receptor.**
  - **Frequência:** 543 falhas reais `ORIGIN_IN_TRANSIT`, com custo, em 10.898 turnos (≈5%; 270 seeds).
  - **Mecanismo:** a Iniciativa envia Ponte; ela funde na Ponte da borda do receptor; a pilha resultante fica Em trânsito (GDD §6.5); a ação que o receptor planejou para essa pilha (jogar ou mover) falha e gasta a ação. Isso é conforme a regra.
  - **Ressalva:** os perfis simulados não usam pings, então a taxa está superestimada.
  - **Sugestão:** quando o parceiro marcou o ping Ponte e a borda própria é Ponte elegível, a assistência do receptor deveria avisar que a carta da borda pode ficar Em trânsito.
- **Divergências por interferência do parceiro**, esperadas pela regra:
  - 35 `ORIGIN_IN_PARTNER_HAND`;
  - 17 `ORIGIN_NOT_IN_HAND` reais.
- **Turnos com os dois heróis de pé sem nenhuma ação planejada:** 45 (perfil RANDOM). Não houve turno sem ação útil oferecida.

## 4. Suspeitas (não confirmadas por execução)

- Relatório do app após descarte obrigatório: `chooseMandatoryExcessDiscard` não atualiza o `PlaytestReport` (`app/.../RessonanciaViewModel.kt:1019-1058`). O `totalTurns` fica um turno atrás até a próxima resolução. Na emulação isso nunca ficou visível no fim de uma tentativa (0 casos `REPORT_TOTAL_TURNS_STALE`), mas apareceria se o jogador reiniciasse a luta logo após um descarte.
- `submitDuoSceneVote` não verifica `voter == currentVoter` nem `awaitingPassDeviceForVote` (`AdventureEngine.kt:243-301`). O app protege, então isto só importa para caminhos que chamem o motor direto (remoto).
- Retentativa com toque duplo: o `commandId` do app inclui `attemptCounter + 1`. Um segundo toque processado depois da atualização criaria outra tentativa. O motor é idempotente para o mesmo ID; o risco depende da UI.

## 5. Limitações

- O fluxo do app foi **emulado**: cópia das chamadas do `RessonanciaViewModel` (`DuoAppSimulator`, `DuoPlanSetters`), porque `:app` é Android e não está disponível nos testes de `:core`. Mudanças futuras no ViewModel não são acompanhadas automaticamente.
- Os humanos simulados não usam pings nem pedidos de promoção; Elo Prata/Ouro usa a seleção padrão da UI e variantes de alvo único.
- O balanceamento não foi avaliado. As derrotas vieram dos perfis aleatórios.

## 6. Arquivos

Todos os caminhos são relativos a `scratchpad/pt2`.

- Harness, em `core/src/test/kotlin/br/com/ressonancia/core/playtest/`:
  - `DuoAppSimulator.kt` — emulação do ViewModel e do relatório;
  - `DuoPlanningEmulation.kt` — setters, enumeração de ofertas;
  - `DuoPlaytestHarness.kt` — perfis, invariantes, save/retomar, replay, relatório;
  - `DuoPlaytestHarnessTest.kt` — runner; parâmetros em `core/pt2-run.properties`: `pt2.seeds`, `pt2.seedStart`, `pt2.label`, `pt2.strict`.
- Reprodutores: `core/src/test/kotlin/br/com/ressonancia/core/playtest/Pt2ReproducersTest.kt`. São 9 testes e todos **falham** hoje na asserção pretendida (XML em `evidencias-pt2/`).
- Evidências: `evidencias-pt2/summary-1-400.md`, `summary-401-400.md`, `digests-1-400-jvmA.txt`, `digests-1-400-jvmB.txt` (idênticos) e `digests-401-400-jvmA.txt`.
- Comandos:
  - `source ../gradle-env.sh && ./gradlew --offline :core:test --tests 'br.com.ressonancia.core.playtest.DuoPlaytestHarnessTest' --rerun`
  - `./gradlew --offline :core:test --tests 'br.com.ressonancia.core.playtest.Pt2ReproducersTest'`
