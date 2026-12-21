# Rodada 3 · Revisão R5 · Trilha E (UX-4 e MOB-2 no app) e conferência das correções R3/R4

20/12/2026 · Revisor do time de gameplay · Base `071e221`, mudanças sem commit, com todas as trilhas do Lote 2 encerradas. Li `E-ligacao-ux4-mob2.md`, as seções "Correções R3" (A1, A2, C) e "Correções R4" (B1, B2, E), conferi o código e rodei os testes do app. Nada foi rodado em aparelho.

## Veredito

| Item | Veredito |
|---|---|
| **UX-4**: faixa do fim do turno (`TurnSummaryStrip.kt`) e desvio "faixa no planejamento, não no replay" | **APROVADO** (baixas R5-4 e R5-5). O desvio está certo: no turno normal o replay chama `onContinue` no último quadro, e pôr a faixa ali alongaria o turno, o risco que a própria UX-4 registra. Nos replays que já esperam toque (derrota, descarte de excesso) a linha entra na legenda. |
| **MOB-2**: chave de debug "Bot avisa antes (bridge-10, teste)" | **APROVADO como chave de debug** (baixas R5-1 e R5-2) |
| Chip "pretende", painel do parceiro e dica da Ponte (condição b da R4 e R4-3) | **APROVADO** |
| "Ilsa mudou de plano" ligado a `BotPlanOutcome.announcementKept` (R4-2, condição a) | **APROVADO** (baixa R5-3) |
| Correções R3 (R-0 a R-12, R-14 a R-16) | **Todas feitas**, R-8 e R-11 com ressalva (§4) |
| Correções R4 (R4-1, R4-2) | **Feitas** (§4) |
| Guia de textos | **Falta consolidar** os textos novos da A2 (Correções R3) e todos os da E (§5) |
| **Lote 2** | **Pode fechar** depois do guia e do registro no ROADMAP (§6). Não há correção de código obrigatória. |

Não há achado alto nem médio nesta revisão.

## 1. Testes que rodei

Com a trava compartilhada, em 20/12/2026, sobre a árvore final do Lote 2: `:app:testDebugUnitTest --rerun :app:lintDebug` → `BUILD SUCCESSFUL`.

- `:app:testDebugUnitTest`: **528 testes, 0 falhas, 0 erros, 0 ignorados.** Confere com o relatório da E. `TurnSummaryStripAndBotAnnounceTest` 14/14. `VfxStyleGuardrailTest`, `PlanningGlossaryAndAccessibilityTest`, `DuoBreakViewModelTest` e `ReplayRhythmTest` verdes.
- `:app:lintDebug`: **0 erros, 36 avisos.** A tarefa saiu `UP-TO-DATE`, ou seja, as entradas não mudaram desde a última execução sobre esta mesma árvore. Os 36 avisos estão em `libs.versions.toml` (30), no manifesto (2), nos ícones e em dois sprites. Nenhum aponta para código.
- Não rodei `:core:test` nem `:server:test` (a E não tocou o core). O último `:core:test` completo é o da B1 depois da R4-2: 822 testes, 0 falhas. **No fechamento, rodar `:core:test` e `:server:test` na árvore final antes do commit.**
- Nada instrumentado. `TurnSummaryAndBotAnnounceUiTest` foi compilado pela E e não rodou.

## 2. Trilha E: o que conferi

### 2.1 Chave desligada e release

| Critério | Resultado | Onde |
|---|---|---|
| Desligada = hoje, byte a byte | **OK.** `soloPolicyFor(config, false)` devolve `soloDefaultFor(config)`. Com a chave desligada, `syncSoloBotAnnouncement` calcula `emptyList()`, compara com os `pings` do plano aberto (vazios) e retorna sem mexer no estado. O teste compara o plano confirmado com `planWithTrace(soloDefaultFor, …)` calculado à parte, em 2 turnos. | `BotPolicies.kt` (`soloPolicyFor`), `RessonanciaViewModel.kt:746-761`, `:1828` |
| Release sem a chave | **OK, por leitura e teste.** Há quatro portas: o interruptor só existe dentro de `if (showDebugTools)` (`HomeAndAdventureScreens.kt:576-587`); `setBotAnnouncesFirst` retorna se `!debugToolsEnabled` (`:717`); a leitura força `debugToolsEnabled && prefs.botAnnouncesFirst` (`:622`); e `soloBotAnnouncesFirst()` exige `debugToolsEnabled` (`:730`). O teste `releaseHasNoKey` grava a chave ligada no arquivo e prova que o release a ignora. `assembleRelease` não foi rodado (não era pedido). | |
| Nada novo no save nem no fio | **OK.** `botAnnouncesFirst` mora só em `AppPreferencesSnapshot`, com `@EncodeDefault(NEVER)` (`SaveRepository.kt:44-52`). `preferencesSnapshotOf` é o único lugar que o grava (`RessonanciaViewModel.kt:2170`). `botChangedPlanResultId` fica em `RessonanciaUiState`, que não é serializado. `HeroTurnPlan` não mudou. Com a chave ligada, o anúncio ocupa o campo `pings`, que já existia, no plano aberto do bot, e só no solo local. | |
| Retomada de save com o anúncio no plano aberto do bot | **Compatível.** O anúncio é puro e ignora os dois planos, então a retomada recalcula o mesmo valor (idempotente). Com a chave desligada, ou num release, a primeira sincronização limpa o que sobrou. Na confirmação, o plano do bot é substituído inteiro. Os `pings` não entram em regra de dano. O motor (`GameEngine.kt:445`) e o servidor (`RoomService.kt:393`) aceitam até `PingType.entries.size` sinais distintos, então um plano com 2 sinais vale. | |

### 2.2 Concorrência e determinismo no VM

- **Thread:** o VM não usa `Dispatchers` nem `launch`. `syncSoloBotAnnouncement` roda no `LaunchedEffect` da `CombatScreen` (`CombatScreen.kt:94-95`), que usa o despachante principal do Compose, a mesma thread de todas as outras chamadas do VM. Não há corrida de leitura e escrita em `_uiState`.
- **Determinismo:** `BotPolicies.announce` é a busca da bridge-10 sem RNG, calculada sobre o estado com os dois planos zerados. Na confirmação, `planWithTrace(UTILITY_10)` recalcula o mesmo anúncio. O estado só difere nos planos, então o resultado é o mesmo, e o teste confere isso turno a turno (`keyOnAnnouncesInTheOpenPlanAndKeepsItOnConfirmation`).
- **Custo (R5-1):** o efeito dispara quando `turnNumber` muda, e isso acontece no commit da resolução. A busca do anúncio roda, portanto, no **primeiro quadro do replay**, na thread principal, depois das duas buscas da confirmação. Detalhe na R5-1.

### 2.3 Faixa do fim do turno

| Critério | Resultado | Onde |
|---|---|---|
| Não bloqueia o avanço | **OK.** A faixa só existe no planejamento. O replay normal continua chamando `onContinue` sozinho, e a faixa não tem temporizador nem espera. | `CombatScreen.kt:541-559`, `:936-945` |
| Some no próximo toque sem engolir o toque | **OK no código.** `awaitFirstDown(requireUnconsumed = false, pass = Initial)` e `waitForUpOrCancellation(Initial)` não consomem nada. A dispensa acontece no "solta" ou no cancelamento, qualquer que seja o retorno. O toque **na própria faixa** abre "Rever último turno", como pedido. Falta conferir no aparelho com arraste de carta e com o toque no inimigo. | `CombatScreen.kt:553-559` |
| `null` → sem faixa | **OK.** Resumo nulo, vazio ou sem nenhuma das três partes dá `null`. O mesmo vale sem `presentationStartState`, na continuação do descarte e com `nextState.phase != PLANNING`. Na vitória, o brasão segue como estava. | `TurnSummaryStrip.kt:32-60`, `CombatScreen.kt:548` |
| Remoto sem faixa | **OK.** No planejamento, `remote == null`. No replay, `onConnection == null`, e no remoto `RemoteCombatContext.onConnection` não é anulável (`CombatActions.kt:69`). "Mudou de plano" exige `SOLO_BOT`, e o remoto é `LOCAL_DUO`. | |
| Números só formatados do core | **OK.** A faixa lê `damageDealt`, `avoidedDamage`, `fellBeforeActing` e `guardAbsorbed` de `TurnSummary`, sem soma própria. Os nomes vêm de `combatEnemyLabelsPt`, os mesmos da placa. | `TurnSummaryStrip.kt:36-46` |
| Turno certo | **OK.** A faixa exige `lastTurn.nextState.combatId` e `turnNumber` iguais aos da luta atual. A dispensa fica em `rememberSaveable` por luta. | `CombatScreen.kt:550-552` |

### 2.4 Chip, painel, dica e "mudou de plano"

- **Chip:** no solo local, o chip usa `botAnnouncementChipPt` ("Ilsa pretende: Ponte → você +1"). O TalkBack diz "pretende … Pode mudar se a luta mudar.". A dupla local mantém `partnerSignalChipPt`, e a tela de passe só existe na dupla. O nome sai de `humanHero.partner()`, então com Ilsa humana o chip diz "Rhen pretende". Isso cumpre a condição (b) da R4. (`CombatScreen.kt:660-662`, `CoopSignals.kt:100-140`)
- **Dica da Ponte (R4-3):** "Ilsa pretende enviar uma Ponte para você." aparece só no solo local e só com BRIDGE anunciada. A dica genérica não aparece junto do chip. (`CombatScreen.kt:1200-1202`)
- **R4-2:** `soloBotAnnouncementKept(outcome) = outcome?.announcementKept`. A marca é gravada só se `botPolicy.announcesFirst` e o valor for `false`, logo depois de `resolveAndPersistTurn`. O `resultId` é lido do modal, então uma falha ao gravar não marca nada. `plan.pings` continua com o anúncio inteiro. O teste de fluxo real exige turnos cumpridos e descumpridos e marca exatamente quando o core diz `false`. (`RessonanciaViewModel.kt:1846-1849`)
- **Condição (d) da R4:** já atendida antes do lote. `TelemetryRecorder` grava `botPolicyVersion` por turno do bot ("bridge-10-anuncia"), e isso vai para o relatório exportado.

### 2.5 Invariantes

| Critério | Resultado |
|---|---|
| Motor separado da UI | **OK.** A E não tocou o core. A UI só lê `TurnSummary`, `BotPolicies.announce` e `announcementKept`. |
| Uma regra de dano | **OK.** Nenhuma conta nova. A faixa formata somas do core. |
| Números em catálogo | **OK.** O limite de sinais vem de `CoopSignalsCatalogue.MAX_PINGS_PER_PLAN`, e o anúncio vem de `BotUtilityCatalogue.MAX_PINGS` (core). O 54 dp da faixa é posição de layout, a mesma do rótulo de arraste. |
| VFX | **OK.** A faixa e o chip não têm arte nem animação (`GameSurface` simples). `VfxStyleGuardrailTest` passou. |
| Movimento reduzido | **OK.** A faixa não tem movimento, então não há o que reduzir. |

## 3. Achados

### Baixa

- **R5-1 · Com a chave ligada, a busca do anúncio roda no primeiro quadro do replay, na thread principal.**
  - **Onde:** `CombatScreen.kt:94-95`. A chave do efeito inclui `turnNumber`, que muda no commit da resolução, então `syncSoloBotAnnouncement` (`RessonanciaViewModel.kt:746-761`) roda junto com a entrada do replay.
  - **Custo:** são três buscas da bridge-10 por turno: o anúncio, e as duas da confirmação. Na JVM do PC, cada busca leva alguns milissegundos (o teste de 3 turnos leva 110 ms). No aparelho, a do anúncio pode custar alguns quadros no começo do replay. Isso só afeta a chave de debug. O bot já planeja na thread principal hoje (FE-1).
  - **Correção recomendada (antes da partida com pessoas, ou depois de medir):**
    - Em `syncSoloBotAnnouncement`, colocar `if (current.activeTurnResolutionModal != null) return`.
    - Acrescentar `uiState.activeTurnResolutionModal?.resultId` às chaves do `LaunchedEffect`.
    - Assim a busca passa para a troca do replay para o planejamento.
    - A alternativa melhor é calcular o anúncio do turno seguinte dentro de `resolveAndPersistTurn`, no mesmo bloco síncrono da confirmação. Nesse caso, o save já leva o anúncio.
  - **Medir** com Perfetto no aparelho, com a chave ligada.
- **R5-2 · A condição (c) da R4 ("só no J.4, sem Quebra") não é imposta.**
  - **Onde:** `BotPolicies.soloPolicyFor` liga a `UTILITY_10` em todos os rulesets, inclusive o J.5, e o detalhe da chave (`PlaytestRules.kt:34-37`) não avisa.
  - **Por que importa:** com a Quebra em Dupla ligada, vale a R4-5: a promessa passa à frente do "Quebrar" do humano.
  - **Correção (obrigatória no fechamento, só documento):** registrar no ROADMAP e no roteiro da sessão com pessoas que a chave se usa com a Quebra em Dupla desligada (J.4). Uma guarda no código é opcional: no detalhe da chave, ou desligando a bridge-10 quando `config.duoBreak != null`. Se a guarda entrar, o texto novo vai ao guia.
- **R5-3 · "Ilsa mudou de plano" não sobrevive à retomada nem entra no relatório.**
  - **Na retomada:** `botChangedPlanResultId` vive só em memória. Se o app morrer no meio do replay, a nota some ao voltar. O caminho que resolve um turno já confirmado ao carregar (`RessonanciaViewModel.kt:451-525`) também não tem `BotPlanOutcome`. **Aceito para uma chave de debug**, porque o anúncio continua correto e só a nota se perde.
  - **No relatório:** o descumprimento não é gravado em lugar nenhum. A pergunta da sessão "o anúncio foi cumprido?" fica sem o dado do jogo para comparar.
  - **Sugestão (próximo lote, não obrigatória):** levar `announcement.broken` para o `BotDecisionTrace` do turno, que já vai só para o relatório.
- **R5-4 · Duas "Guardas" na mesma legenda da derrota e do descarte.**
  - **Onde:** `BattlePlaybackScreen.kt:485-495`. A linha antiga "N em Vida · N na Guarda · N excesso" fala da Guarda **dos inimigos**. Logo abaixo, a faixa diz "Guarda segurou N", que é a Guarda **dos heróis**.
  - **Escopo:** só aparece nos replays que esperam toque. No planejamento, a faixa aparece sozinha.
  - **Sugestão:** levar à sessão com pessoas. Se confundir, usar "a Guarda de vocês segurou N" ou "Guarda da dupla segurou N", o que é decisão de texto e vai ao guia.
- **R5-5 · Com TalkBack, a faixa não some.**
  - **Por quê:** na exploração por toque, o toque não chega ao `pointerInput` (`CombatScreen.kt:553-559`). A faixa continua como botão focável sobre o topo do palco durante todo o planejamento.
  - **Gravidade:** é inofensivo (o botão "Rever turno" é útil), mas cobre a área da placa e da barra do chefe.
  - **Ação:** conferir no aparelho. Se atrapalhar, esconder também quando o plano do jogador mudar.

### Fora do escopo desta revisão, ainda abertas (baixas da R3/R4 que não foram mandadas)

- **R-13:** o "~5 min" mora na UI, à espera da L1-4.
- **R4-4:** o comentário do `ego-u` ainda diz "(c) pela metade" (`PlayerProfiles.kt:100`).
- **R4-5:** a J.5 com a bridge-10 fica com a DQ-4.
- **R4-6:** a KDoc de `TurnSummary.of` continua prometendo `null` para outra configuração (`TurnSummary.kt:71`).
- **R4-7:** `DuoBreakRules.kt:192` ainda não usa `allHeroesStanding`.
- **R4-8:** `CandidateRulesetTemplate.kt:158` aceita qualquer exceção.
- **R4-9:** `DecisionProbe` e `DerivedProfiles` não contam `announcementMissing`.
- **R4-10:** o anúncio quase não informa, e isso é pergunta para a sessão.

Todas podem ir para o próximo lote. Registrar no ROADMAP.

## 4. Correções pedidas: conferência

| Id | Sev. | Estado | Prova |
|---|---|---|---|
| R-0 | alta | **Feita** | `JourneyLote2ScreensTest.kt:72, 86, 96` com `remember { mutableIntStateOf(…) }`. Lint com 0 erros. |
| R-1 | média | **Feita** | `EnemyRules.kt:16-29` e `:738` (resolução), `TurnPlaybackBuilder.kt:520`, `ContextualHelpAndAssistanceModels.kt:61` (`maxSpecialMitigationPct`), e o teste `resolvedEspecialAppliesExactlyTheCoreCut`. Goldens iguais (R4 e B1). |
| R-2 | média | **Feita** | `CombatPlaybackAndHelpComponents.kt:399` com " (enfraquecido)", e `Prova25DAndClarityTest.kt:51-52`. A conferência a 1,5× é instrumentada e não rodou. |
| R-3 | média | **Feita** | Seção "Planejamento: glossário e TalkBack (Lote 2, A2)" no guia (`:319-338`). Os textos das Correções R3 da A2 ainda faltam (§5). |
| R-4 | média | **Feita** | `clearAndSetSemantics {}` antes do `clickable` em `EnemySceneVisuals.kt:331` e `BattlefieldStage.kt:410`. O sprite do replay sem "→". `PlanningGlossaryUiTest` conta um nó por inimigo (não rodado). |
| R-5 | média | **Feita** (A1 e A2) | A âncora fica em `BattlefieldStage.kt:667` (`sparkMeterAnchorKey`), e o mote pousa nela (`BattlePlaybackScreen.kt:602`). A reserva só vale sem a âncora. |
| R-6 | média | **Feita** | `RessonanciaAppRoot(exportPromptEnabled = false)` por padrão. A `MainActivity` liga o pedido com o extra `EXTRA_EXPORT_PROMPT` (`MainActivity.kt:63, 72, 544`). `ScrollCaptureGuardTest.kt:54` desliga. `obtain` compara a pasta (`TesterFeedbackStore.kt:244-250`). |
| R-7 | média | **Feita** | `VfxStyleGuardrailTest.kt:116-137`: `CombatReadyGlow`, `SparkMoteOverlay` e os retratos da vitória, sem `Stroke(`, `drawLine(`, `drawCircle(` nem `.border(`. Inclui `vfx_blessing_seal.webp` (`:153`). |
| R-8 | baixa | **Feita em parte** | Uma fonte no app (`CoopSignalsCatalogue.MAX_PINGS_PER_PLAN`, `CoopSignals.kt:35-37`), lida pelo VM (`:1788`), pela janela (`coopSignalsIntroPt`) e pela dica. **O ajuste do autor em `FirstMatchTips.kt:52` está feito e correto.** Falta mover a constante para o core e fazer `BotUtilityCatalogue.MAX_PINGS` apontar para ela, o que é do próximo lote. |
| R-9 | baixa | **Feita** | `CombatQuickSelection.kt:115` com `EnemySkinCatalogue.shortNamePt`, sem `substringBefore`. |
| R-10 | baixa | **Feita** | Não há mais "M grátis" nem "U pronto" em `HomeAndAdventureScreens.kt`, e o arquivo entrou na varredura. |
| R-11 | baixa | **Feita, por outro caminho** | Classificação exaustiva de `EffectOp` compilado (`CoopSignals.kt:53-79`), sem regex. Um "Curar" já escolhido continua listado. A operação de cura no core fica para o próximo lote. |
| R-12 | baixa | **Feita** | O aro saiu, e entrou `vfx_arcane_aura` atrás do retrato (`BattlePlaybackScreen.kt:800-812`). Falta a inspeção visual da captura. |
| R-14 | baixa | **Feita** | `ultimateSealPlayKey(heroId, turnNumber)` em `rememberSaveable` (`CombatScreen.kt:913-917`). |
| R-15 | baixa | **Feita** | `effectiveSpeed = playbackSpeed(…, holdBoost && isPlaying)` (`BattlePlaybackScreen.kt:193`). O laço de tempo só anda tocando. |
| R-16 | baixa | **Feita** | `withContext(Dispatchers.IO)` na leitura, no "Agora não" e na gravação (`ExportFeedbackPrompt.kt:89, 108, 122`). Mostra o aviso quando não há relatório. |
| R4-1 | média | **Feita** | `ExperimentRunnerTest.kt:118-138`: casa a linha na seção `### <luta>:`, termina com `assertEquals(mine.size, same)` e a KDoc foi corrigida. A B2 relata 48/48. |
| R4-2 | média | **Feita** (core B1 + app E) | `AnnouncementOutcome`, `BotPlanOutcome.announcementKept` (`BotPolicies.kt`), e a nota "Ilsa mudou de plano" na faixa e na legenda (§2.4). |
| R4-3 | baixa | **Feita** (E) | `coopHintPt` (§2.4). |

## 5. Textos que ainda não estão no guia

O fechamento deve incluí-los em `guia_de_textos_do_jogo.md`.

**Da A2, Correções R3**: completar a seção "Planejamento: glossário e TalkBack":

| Onde | Texto |
|---|---|
| Cenário de referência (Início) | "Aproxime dois Impactos com Mover grátis…" (antes "com M grátis") |
| Cenário de referência (Início) | "Rhen e Ilsa começam com Supremo pronto (6/6 Centelhas)…" (antes "U pronto") |
| Sprite no replay (TalkBack) | "Eco-Lobo 1, 55 de 55, ataca Rhen com 12" (+ ". " e a linha da Quebra em Dupla, se houver). Antes era "… 12 → Rhen". |
| Sprite e faixa no planejamento (TalkBack) | sem parada própria; a placa é a única |
| Janela "Combinar" e dica "Combinem a próxima jogada" | "Mande até 2 sinais…" e "…enviar até 2 sinais rápidos…": o número vem de `MAX_PINGS_PER_PLAN` |
| Combinar, "Curar" | completar a linha atual (`:336`): "um 'Curar' já escolhido continua listado, para poder ser retirado" |

**Da E (§2 do relatório)**: nenhum está no guia. Sugiro uma seção "Resumo do turno e bot que avisa antes (Lote 2, E)":

| Onde | Texto |
|---|---|
| Faixa do fim do turno | "Causaram 26 · evitaram 12 (Eco-Lobo 1 caiu antes) · Guarda segurou 6"; "(Lobo 1 e Lobo 3 caíram antes)"; "(Inimigo caiu antes)" sem nome |
| Faixa, TalkBack | "Resumo do turno 3: Causaram 26; evitaram 12 (…); Guarda segurou 6."; ação "Rever turno" |
| Faixa, anúncio descumprido | "… · Ilsa mudou de plano" (ou só "Ilsa mudou de plano") |
| Mais › Para sessões de teste | "Bot avisa antes (bridge-10, teste)"; detalhe "No solo, o parceiro mostra o que vai fazer antes de você planejar." |
| Falha ao gravar | "Falha ao salvar a preferência do aviso do bot." |
| Chip do bot | "Ilsa pretende: Atacar" / "Proteger" / "Congelar" / "Ponte → você" / "Supremo" (+ "+1") |
| Chip do bot, TalkBack | "Ilsa, o bot, pretende atacar e enviar uma Ponte para você. Pode mudar se a luta mudar." ("usar o Supremo", "proteger", "congelar") |
| Painel do parceiro (solo) | "Ilsa pretende: Ponte → você" (uma linha por sinal) |
| Combinar, dica da Ponte com anúncio | "Ilsa pretende enviar uma Ponte para você." |

## 6. Veredito geral do Lote 2

**Pode fechar.** Não há correção de código obrigatória: as altas e médias da R3 e da R4 estão feitas, e a E não tem achado alto nem médio. Antes do commit, ainda faltam:

1. **Guia:** os textos da §5.
2. **ROADMAP:**
   - o estado de cada item;
   - a decisão "marcas do Supremo em barras" (R3 §3);
   - BE-3 parcial (J.5 com a DQ-4);
   - a bridge-10 só como chave de debug, com o padrão decidido na AUT-3;
   - as condições da sessão (R5-2: J.4, sem a Quebra);
   - as baixas abertas (§3, "Fora do escopo") e as pendências R-8 e R-11 do core.
3. **Bateria final na árvore do commit:** `:core:test`, `:server:test`, `:app:testDebugUnitTest` e `:app:lintDebug`. Depois, o Floorplan e o `higienizar.ps1`, conforme o AGENTS.md.

**Pendente para o aparelho:**
- Todos os instrumentados escritos e não rodados: `TurnSummaryAndBotAnnounceUiTest`, `PlanningGlossaryUiTest`, `JourneyLote2ScreensTest`, `LargeFontWordSafeLabelsTest`, `FinishLayoutTest`, `ApprovedCombatLayoutTest`, `GameplayClarityTest`, `PortraitAndAlignmentTest`, e os três que abrem a `MainActivity`.
- Faixa:
  - posição a 360 e 414 dp e a 1,5×, e na luta de chefe;
  - o toque que esconde a faixa precisa chegar ao alvo e à carta;
  - TalkBack (R5-5).
- Chip "pretende" a 360 dp.
- Custo da bridge-10 na thread principal (R5-1).
- Vibração.
- Mote e selo.
- Retrato da vitória.
- Capturas com inspeção visual de VFX, exigidas pelo AGENTS.md e não feitas por nenhuma trilha.

**Pendente para o autor:**
- AUT-3: a bridge-10 vira padrão? Decidir depois da partida com pessoas, nas condições (a) a (d) da R4, todas atendidas no código ou no roteiro. (c) só fica atendida com o registro da R5-2.
- Reverter as barras do Supremo, se quiser.
- DQ-4 e AUT-2, para a J.5.
