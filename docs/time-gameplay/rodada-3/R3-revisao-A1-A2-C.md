# Rodada 3 · Revisão R3 · Trilhas A1 (replay e ritmo), A2 (planejamento) e C (jornada, textos e exportação)

20/12/2026 · Revisor do time de gameplay · Base `071e221`, mudanças sem commit. Conferi o código, rodei os testes e li os relatórios `A1-replay-ritmo.md`, `A2-planejamento.md` e `C-jornada-textos-exportacao.md`. Ficaram fora as trilhas B1 e B2 (`core/bot/**`, `core/src/test/**/playtest/**` e os arquivos novos de `core/rules` que não são da A1), que ainda estão em edição.

## Veredito

| Trilha | Item | Veredito |
|---|---|---|
| A1 | **MOB-5**: ritmo (miúdos a 50%, clímax intacto) e segurar para 2× | **APROVADO** |
| A1 | **MOB-5**: vibração e interruptor | **APROVADO** (baixos R-14 e R-15) |
| A1 | **DS-2 item 3**: mote da Centelha | **APROVADO COM CORREÇÃO**: R-5 (média) |
| A1 | **DS-6**: retratos da dupla na vitória | **APROVADO** (baixo R-12, inspeção visual) |
| A1 | **FE-2**: teste exaustivo e `project` sem `else` | **APROVADO** |
| A1 | **FE-5 (1)**: corte do Especial no core | **APROVADO COM CORREÇÃO**: R-1 (média) |
| A2 | **UX-6**: glossário da tela | **APROVADO COM CORREÇÃO**: R-2 e R-3 (médias) e R-10 (baixa) |
| A2 | **UX-8**: acessibilidade do inimigo | **APROVADO COM CORREÇÃO**: R-4 (média) |
| A2 | **CG-6**: esconder "Curar" | **APROVADO** (baixa R-11) |
| A2 | **DS-2 itens 2 e 4**: selo do Supremo e marcas | **APROVADO**, inclusive o desvio barras × losangos (§3) |
| A2 | **DS-5**: função na faixa exposta da mão | **APROVADO** |
| A2 | **A-6 e A-7** (P41) | **APROVADO** |
| C | Textos das incoerências 6, 7 e 9 | **APROVADO** |
| C | **MOB-6**: dicas enxutas e marco de ato | **APROVADO** (baixa R-13) |
| C | **UX-7**: linha de efeito na cena | **APROVADO** |
| C | **PR-2**: pedido de exportação | **APROVADO COM CORREÇÃO**: R-6 (média) e R-16 (baixa) |
| C | Teste instrumentado `JourneyLote2ScreensTest` | **REPROVADO até corrigir**: R-0 (alta, quebra o `:app:lintDebug`) |
| C | Guia de textos | **APROVADO COM CORREÇÃO**: R-3 (média, os textos da A2) |
| Todas | `VfxStyleGuardrailTest` cobrindo o VFX novo | **CORREÇÃO**: R-7 (média) |

Há um achado alto (R-0): o lint do app voltou a falhar, e o ROADMAP registrava 0 erros. As correções alta e médias (R-0 a R-7) são obrigatórias antes de fechar o Lote 2. As baixas podem ir para o fechamento ou para o próximo lote. Nenhum item fica pronto antes da verificação em aparelho (§5).

## 1. Testes que rodei

`:app:testDebugUnitTest --rerun` e `:app:lintDebug`, com a trava compartilhada, às 19:08 de 20/12/2026, sobre o checkout com B1 e B2 em andamento.

- `:app:testDebugUnitTest`: **511 testes em 75 classes, 0 falhas, 0 ignorados.** Confere com os três relatórios.
  - Por classe: `ReplayRhythmTest` 9, `PlanningGlossaryAndAccessibilityTest` 12, `CombatPresentationTest` 16, `FirstMatchTipsTest` 10, `JourneyMilestoneAndEffectLineTest` 5, `TesterFeedbackStoreTest` 5, `VfxStyleGuardrailTest` 4, `DuoBreakViewModelTest` 16 e `TargetNumberAndSignalsTest` 6. Todos conferem com os relatórios.
- `:app:lintDebug`: **falhou, com 3 erros e 36 avisos.** Os três erros estão no teste novo da C (R-0). Nenhum aviso aponta para os arquivos de produção das três trilhas.
- Não rodei `:core:test`, porque o core está em edição pelas trilhas B. O `SpecialMitigationPctTest` (3) aparece só no relatório da A1.
- Nada instrumentado: não havia aparelho.

## 2. Invariantes conferidos

| Critério | Resultado | Onde |
|---|---|---|
| Motor separado da UI, sem regra nova na tela | **OK, com R-1 e R-11.** O ritmo, a vibração, o mote, o selo e as marcas só leem quadros confirmados e o estado. A frase do TalkBack sai do mesmo estado da placa. `ultimateLitThisTurn` lê a janela que o motor abre no início do turno (`GameEngine.kt:2105`) e desconta no fim (`:2043`), então "janela cheia = acendeu neste turno" está certo. O corte do Especial ainda tem cópias no core (R-1). O "algo cura" é inferido do texto (R-11). | `CombatPresentation.kt`, `BattleHaptics.kt`, `CombatReadyGlow.kt:41` |
| Uma única regra de dano | **OK.** Nenhuma conta de dano nova. A frase "O golpe perde força: -N%" lê o inimigo já projetado (`CombatPresentation.kt:352-358` grava o teto de pontos), então mostra o mesmo 40% de antes. | `CombatPresentation.kt:225-229` |
| Números do catálogo | **Parcial (R-1, R-8, R-13).** `MINOR_BEAT_SCALE`, `FAN_ROLE_ICON_SCALE`, `TesterFeedbackCatalogue` e `JourneyPacingCatalogue` têm nome e motivo. O limite de 2 sinais continua literal no VM e no texto da janela, e a dica nova usa o teto do **bot** (R-8). O "~5 min" mora num objeto da UI (R-13). Os tempos de quadro (`baseDurationMs`, hitstop, `SPARK_MOTE_START`) são ritmo de apresentação e já eram literais. | `RessonanciaViewModel.kt:1733`, `CombatScreen.kt:1671`, `FirstMatchTips.kt:53` |
| Save e protocolo | **OK.** `hapticsEnabled` mora só em `AppPreferencesSnapshot`, que já usa `encodeDefaults = true`, como os demais campos daquele arquivo. Não entra no save nem no remoto e é relido nos quatro desfechos de carga (`RessonanciaViewModel.kt:617`). `TesterFeedbackLog` e `TesterFeedbackAnswer` usam `@EncodeDefault(NEVER)` e `ignoreUnknownKeys`. `PingType.HEAL` continua no enum, e `offeredPings` e o motor não mudaram. | `SaveRepository.kt:42`, `TesterFeedbackStore.kt` |
| Nada lido por RNG, nem `INTERNET` | **OK.** O manifesto não declara nenhuma permissão. Vibração e respostas não alimentam regra, bot ou prévia. | `AndroidManifest.xml` |
| VFX pelo kit | **OK no código, falha na guarda (R-7).** O mote usa `drawUnitRadial(kit.softMoteGold)` e `drawVfxSprite(hitSparks/arcaneAura)`. O selo usa `vfx_blessing_seal` e `arcaneAura` de `rememberVfxRenderKit()`. O `readyGlow` com `Stroke` saiu. As marcas são `drawRoundRect` preenchido, como as três de ação já aprovadas na R2. Não há `drawCircle(Stroke)` nem `drawLine` novos. | `BattlePlaybackScreen.kt:578-606`, `CombatReadyGlow.kt` |
| Movimento reduzido | **OK.** Sem vibração (`battleHapticsAllowed`) e sem mote (`sparkMoteHero` nulo). O selo pula direto para o estado final. `reduced` já inclui as animações do sistema desligadas (`BattlePlaybackScreen.kt:157`). | |
| Teto de 1 vibração por quadro, e nada ao voltar | **OK.** Há um momento por quadro. A chave do evento evita repetir o mesmo golpe ou a mesma mordida. `hapticsFired` (por `resultId`) impede vibrar de novo ao voltar, e só vibra com `isPlaying`. | `BattleHaptics.kt:24-36`, `BattlePlaybackScreen.kt:210-218` |
| MOB-5 não quebra pular, voltar nem a retomada | **OK.** O `pointerInput` fica só na caixa do palco. "Anterior", "Pausar", "Pular" e "Continuar" estão fora dela (`:498-538`). O índice salvo e o save antes de animar não foram tocados. O laço de tempo lê `holdBoost` a cada quadro. | `BattlePlaybackScreen.kt:411-416` |
| FE-2 | **OK.** O teste lê `PermittedSubclasses`, exige raiz não nula e pelo menos 40 subtipos, desce em hierarquias seladas aninhadas e falha se faltar classificação, se houver duplicata ou classe estranha. Não passa em vazio. O `when` sem `else` falha a compilação antes do teste. Conferi o comportamento: os 25 ramos antigos ficaram iguais e os 15 novos devolvem `state`, como fazia o `else`. | `CombatPresentationTest.kt:250-270` |

## 3. Desvio da A2: barras em vez de losangos (DS-2 item 4)

**Aprovo.** O pedido aprovado (R1, §1, DS-2) dizia "6 losangos". Ele é anterior à L1-3, e na L1-3 a UX-5 tirou o ◆ das três marcas de ação porque o losango é a moeda Diamantes. A R2 aprovou essa troca. Voltar ao losango no mesmo botão ao lado das barras de ação criaria duas linguagens para "medidor" e reabriria a confusão com Diamantes que a UX-5 fechou. A A2 também mantém a proporção barra/vão (`progressPipBarWidth`) e um só composable (`ProgressPips`).

Não vejo motivo para levar a questão ao autor como bloqueio. Registrar no ROADMAP como decisão tomada ("marcas do Supremo em barras, pela UX-5"), que o autor pode reverter.

## 4. Achados

### Alta

- **R-0 · `:app:lintDebug` falha no teste novo da C.**
  - **Onde:** `JourneyLote2ScreensTest.kt:70, 84, 94`. `mapProgress = mutableIntStateOf(0)` (e `(1)`) é criado dentro de `setContent` sem `remember` (`UnrememberedMutableState`, que o lint trata como erro).
  - **Por que é alta:**
    - O ROADMAP registra lint com 0 erros em todas as entregas anteriores, e agora o portão quebra.
    - O teste também fica errado. A cada recomposição o progresso do mapa volta a 0, então `travelling` (`JourneyScreens.kt:560`) pode nunca terminar com a animação ligada, e o marco nunca aparece. O teste "chegada mostra o marco" pode falhar ou passar por acaso no aparelho.
  - **Correção pedida:**
    - `val progress = remember { mutableIntStateOf(0) }` dentro do `setContent`, nas três linhas.
    - Rodar `:app:lintDebug` até 0 erros.
    - A C disse "Lint não foi rodado". O lint passa a ser obrigatório no fechamento de cada trilha.

### Média (obrigatórios)

- **R-1 · FE-5 (1): a fórmula do corte continua em três lugares do core.**
  - **Onde:** `EnemyRules.kt:731-735` (`applyEnemyDamageComponentToHero`, a resolução do golpe), `TurnPlaybackBuilder.kt:520` (`specialMitigationPoints * config.specialMitigationPctPerChargeRemoved`) e `ContextualHelpAndAssistanceModels.kt:61` (teto `r.specialMitigationPctPerChargeRemoved * r.specialMitigationMaxPoints`).
  - **O problema:** o parecer da R1 aprovou a FE-5 (1) porque "também duplica o J.4". A função nova existe, mas o motor não a usa. Hoje a igualdade vale por convenção. O `SpecialMitigationPctTest` refaz a fórmula, sem comparar com a resolução. A A1 já editou `EnemyRules.kt`, então a troca estava ao alcance.
  - **Correção pedida:**
    - Criar `EnemyRules.specialMitigationPct(intention: EnemyIntention, points: Int, config)`. A versão por inimigo passa a delegar a ela.
    - Usar essa função em `applyEnemyDamageComponentToHero` (o golpe recebe `intention` por parâmetro) e em `TurnPlaybackBuilder.kt:520`.
    - Usar `maxSpecialMitigationPct` em `ContextualHelpAndAssistanceModels.kt:61`.
    - Os goldens e os testes de core têm de ficar iguais, porque o número não muda. Rodar `:core:test` com B1 e B2 fechados ou na trava.
  - **Teste:** um caso que resolve um Especial com 1 e 2 pontos e compara a redução aplicada com `specialMitigationPct`.

- **R-2 · UX-6: "(mitig.)" continua na placa.**
  - **Onde:** `CombatPlaybackAndHelpComponents.kt:399` (`compactEnemyIntentionPt`), com o `Prova25DAndClarityTest`, linhas 51-52, afirmando "(mitig.)".
  - **O problema:** a troca por "(enfraquecido)" é um dos quatro pontos do UX-6 (`06-ux-ui.md:30`). A A2 deixou para a A1, e a A1 não fez. O TalkBack já diz "enfraquecido" (`BattleHud.kt:231`), então a tela e a fala hoje usam palavras diferentes.
  - **Correção pedida:**
    - Trocar por " (enfraquecido)".
    - Ajustar o `Prova25DAndClarityTest`.
    - Conferir a 1,5× no `LargeFontWordSafeLabelsTest`, porque a palavra é mais longa.

- **R-3 · O guia não traz os textos da A2.**
  - **Onde:** `guia_de_textos_do_jogo.md`. Não há "ataca Rhen com", a fila com o nome da placa, "Escolher alvo", "Mover grátis" nos três lugares, "· Centelhas 2/6" nem "Curar oculto".
  - **O problema:** a C registrou a falta, porque o relatório da A2 não existia quando ela terminou. O UX-6 envolve o guia (`06-ux-ui.md:40`), e é o mesmo caso do achado A-3 da R2.
  - **Correção pedida:** uma seção "Planejamento: glossário e TalkBack (Lote 2, A2)" com a tabela da §2 do `A2-planejamento.md`, incluindo "(enfraquecido)" da R-2.

- **R-4 · UX-8: o inimigo ainda tem duas paradas no TalkBack, e uma delas lê "→".**
  - **Onde:** `EnemySceneVisuals.kt:328-332` e `BattlefieldStage.kt:408-414`.
    - O sprite é clicável e tem descrição própria: "Eco-Lobo 1, 55 de 55 Vida, 0 Guarda. 12 → Rhen" (`formatAnimatedEnemyIntentionText`).
    - A faixa clicável atrás da placa não tem rótulo.
  - **O problema:** o UX-8 pede uma descrição única. O sprite repete o "→" que o UX-6 manda ler como "ataca".
  - **Sobre a justificativa da A2:** ela diz que esconder exigiria `invisibleToUser`, que é experimental. Não exige. `Modifier.clearAndSetSemantics {}` é API estável e apaga o nó e os filhos da árvore de acessibilidade quando vem antes do `clickable`.
  - **Correção pedida:**
    - No sprite (quando há placa no palco), `clearAndSetSemantics {}` antes do `clickable`. O toque continua.
    - Na faixa da `:409`, o mesmo.
    - Antes, conferir que nenhum teste instrumentado procura o sprite pela descrição (`UsabilityAccessibilityTest`, `DirectTargetInteractionTest`). Se procurar, trocar pela tag `enemy-sprite:`.
  - **Teste:** um JVM ou instrumentado que conte um único nó com `onClickLabel = "Escolher alvo"` por inimigo vivo.

- **R-5 · DS-2 (3): o mote mira um contador que a A2 mudou.**
  - **Onde:** `BattlePlaybackScreen.kt:589`. O alvo é `portrait.right + 40.dp`, estimado para "· n/6 U".
  - **O problema:** com o UX-6, a ficha passou a dizer "Rhen · Centelhas 2/6" (`BattlefieldStage.kt:658`, `heroBarUltimatePt`), que é bem mais largo. O número fica mais à direita, e o ponto fixo de 40 dp tende a cair sobre o nome.
  - **Correção pedida:**
    - Registrar os limites do texto do medidor nas âncoras do replay (`replayAnchors`, chave `ultimate:<HERO>`, com `onGloballyPositioned` no `WordSafeText` da `:657`).
    - Pousar o mote no centro dele, e usar `+40 dp` só como reserva.
    - Corrigir o KDoc da `:575` ("· n/6 U").

- **R-6 · PR-2: o pedido pode travar os testes instrumentados que abrem a `MainActivity`.**
  - **Onde:** `MainActivity.kt:533` e `ExportFeedbackPrompt.kt:72-80`.
  - **Como acontece:**
    - O host lê `ProductTelemetryStore.currentLog()`, que é o singleton do processo e usa a pasta real do app, e abre um diálogo que não fecha com Voltar nem com toque fora.
    - `ScrollCaptureGuardTest`, `PlaytestRulesetTest` e `WorldVisualThemeTest` abrem a `MainActivity` e passam pelo Início.
    - Num emulador cuja primeira abertura foi há 7 dias ou mais, ou onde qualquer sessão (testes do A3, jogo manual) já concluiu uma jornada, o pedido abre no Início.
    - Daí em diante, esses testes ficam presos atrás do diálogo.
  - **Outro defeito:** `TesterFeedbackStore.obtain(storageDir)` guarda a primeira pasta do processo e ignora as seguintes.
  - **Correção pedida:**
    - Um interruptor explícito: `LocalExportPromptEnabled`, ou um parâmetro `exportPromptEnabled` em `RessonanciaAppRoot`, ligado só pela `MainActivity` de produção. Os testes desligam pela mesma porta, ou por um argumento do runner.
    - Ou então: no `setUp` desses testes, gravar um `ressonancia_tester_feedback_v1.json` com os dois gatilhos já mostrados.
    - Fazer `obtain` comparar a pasta.

- **R-7 · `VfxStyleGuardrailTest` não cobre o VFX novo.**
  - **Onde:** `VfxStyleGuardrailTest.kt`. Ele vigia só `PerkRewardScreen`, `PerkEmblems`, `HomeIntro`, os kits sem sprite e os arquivos de sprite.
  - **O problema:** o selo do Supremo, o mote e o brasão com retratos entraram sem guarda.
    - A varredura de `CombatReadyGlow.kt` existe, mas mora no `PlanningGlossaryAndAccessibilityTest`.
    - `BattlePlaybackScreen.kt` já importa `Stroke` para outras coisas, então uma regressão no `SparkMoteOverlay` passaria.
  - **Correção pedida:** no `VfxStyleGuardrailTest`:
    - `CombatReadyGlow.kt` precisa conter `rememberVfxRenderKit()` e `R.drawable.vfx_blessing_seal`, sem `Stroke(`, `drawLine(` nem `drawCircle(`.
    - O corpo de `SparkMoteOverlay` (recortado do `private fun SparkMoteOverlay` até o `private const val SPARK_MOTE_START`) precisa conter `drawVfxSprite`, sem `Stroke(`, `drawLine(` nem `drawCircle(`.
    - Acrescentar `vfx_blessing_seal.webp` à lista do selo do Supremo. Ele já está na lista de arquivos.

### Baixa

- **R-8 · Limite de sinais em três fontes.**
  - **Onde:**
    - `RessonanciaViewModel.kt:1733`: `currentPings.size >= 2`, que é o limite real do jogador.
    - `CombatScreen.kt:1671`: "Mande até 2 sinais".
    - `FirstMatchTips.kt:53`: usa `BotUtilityCatalogue.MAX_PINGS`, que é o teto do **bot**.
  - **Correção pedida:** uma constante do jogador num catálogo do core (por exemplo `CoopSignalsCatalogue.MAX_PINGS_PER_PLAN`), usada pelo VM, pela janela e pela dica. O `BotUtilityCatalogue.MAX_PINGS` pode apontar para ela. A parte do VM é anterior ao lote. A dica nova não deve depender do catálogo do bot.
- **R-9 · `queuedActionTargetPt` corta no primeiro ","** (`CombatQuickSelection.kt:111`).
  - Funciona para "Kael, General das Cinzas", mas depende da pontuação do nome.
  - **Correção pedida:** preferir o `bossShortName` / `EnemySkinCatalogue.shortNamePt` já usados no cabeçalho, como diz o comentário.
- **R-10 · Restos do glossário antigo fora da tela de luta.**
  - **Onde:** `HomeAndAdventureScreens.kt:826` ("com M grátis") e `:831` ("começam com U pronto"), nas descrições dos cenários de referência.
  - **Correção pedida:** trocar por "Mover grátis" e "Supremo pronto", e incluir o arquivo na varredura do `PlanningGlossaryAndAccessibilityTest:79`.
- **R-11 · CG-6 por texto.** `rulesetHealsInCombat` (`CoopSignals.kt:49-55`) procura "cura/recupera/restaura … Vida" nos textos PT do catálogo.
  - Funciona hoje, porque é falso em todos os rulesets, e só esconde.
  - O risco: uma carta que cure com outro verbo ("devolve 5 de Vida" passa, "+5 Vida" não) ou um texto de inimigo que use "recupera … Vida".
  - **Correção pedida (próximo lote):** uma operação de efeito ou um campo `heals` na definição da carta no core, e a UI só lê esse dado.
  - Também: se um plano antigo já tiver `HEAL`, a janela não o lista e o jogador não consegue tirá-lo. Listar `HEAL` quando ele já está em `currentPlan.pings`.
- **R-12 · DS-6: aro vetorial no retrato da vitória.** `BattlePlaybackScreen.kt:778-782` usa `clip(CircleShape).border(2.dp, gold, CircleShape)` numa tela de vitória.
  - Há precedente idêntico (`ProvaScreens.kt:571, 668` e `DeckSelectionScreen.kt:382`), e o conteúdo é o retrato pintado. Por isso não bloqueio.
  - Conferir na captura que não lê como medalhão sintetizado. Se ler, trocar o aro por `vfx_arcane_aura` pequeno atrás do retrato.
- **R-13 · O "~5 min" mora na UI** (`JourneyScreens.kt:111`, `JourneyPacingCatalogue`). É estimativa B e não é regra, então aceito.
  - **Correção pedida:** quando a mediana do registro de produto o substituir (L1-4), o número deve vir do core ou do resumo do registro, não de uma constante da tela.
- **R-14 · O selo do Supremo reacende ao trocar de herói na dupla local.** `remember(key = heroId, stage)` refaz a animação sempre que o botão volta para o herói que acendeu no turno (`CombatReadyGlow.kt:79`).
  - Isso é menor: o acendimento continua só no turno certo.
  - **Correção pedida:** guardar "já acendeu" por `(heroId, turnNumber)` num `rememberSaveable` acima da barra.
- **R-15 · O "2x" do botão engana com o replay parado.** Segurar o dedo com o replay pausado mostra "2x" (`BattlePlaybackScreen.kt:401`), mas nada anda.
  - **Correção pedida:** `effectiveSpeed` só com `isPlaying`.
- **R-16 · PR-2: disco na thread principal.**
  - **Onde:**
    - `TesterFeedbackStore.obtain` lê o arquivo dentro de `remember` na composição.
    - `answer` e `dismiss` fazem fsync no toque.
    - `writeExportFiles` grava os relatórios no mesmo toque.
  - O arquivo é pequeno e tem teto, mas o StrictMode vai acusar.
  - **Correção pedida:** carregar e gravar no `Dispatchers.IO` (o registro de produto já tem thread própria), e exportar depois da gravação.
  - Também: se `uiState.playtestReport` for nulo, "Responder e exportar" grava as respostas e não exporta nada, sem aviso. Mostrar o mesmo aviso de "Opções e relatório".

## 5. O que só o aparelho confirma

- Vibração real: a força de `LONG_PRESS` e de `VIRTUAL_KEY`, e o silêncio com a vibração ao toque do sistema desligada.
- Segurar para 2×: não rouba toques. Hoje o palco do replay não tem alvo tocável, mas falta conferir com o selo das bênçãos e o cut-in.
- O mote pousa no contador depois da R-5 (360 e 414 dp, fonte 1,0× e 1,5×).
- Brasão da vitória com retratos, com um herói caído e a 1,5× (`FinishLayoutTest`). Inspeção visual do aro (R-12).
- Selo do Supremo: o acendimento e o pouso não cobrem "2/6" nem o rótulo. Barra com "Centelhas" + 6 marcas a 1,5× em 360 dp.
- Leque com abas e ícones 20% maiores, em cor e em tons de cinza.
- TalkBack: uma parada por inimigo depois da R-4, "Escolher alvo" e "ataca".
- Marco de ato depois da travessia do mapa. Linhas de efeito a 1,5×. Diálogo do PR-2 com o teclado aberto e compartilhamento real.
- Os instrumentados escritos e não rodados: `PlanningGlossaryUiTest`, `JourneyLote2ScreensTest`, `LargeFontWordSafeLabelsTest`, `FinishLayoutTest`, `ApprovedCombatLayoutTest`, `GameplayClarityTest` e `PortraitAndAlignmentTest`. Depois da R-6, também os três que abrem a `MainActivity`.
- A inspeção visual das capturas exigida pelo AGENTS.md para VFX: nenhuma trilha fez.

## 6. Afirmações dos relatórios que conferi

| Afirmação | Resultado |
|---|---|
| 511 testes em 75 classes, 0 falhas (A1, A2, C) | **Certa.** Reproduzi com `--rerun`. |
| Turno de referência 10,35 s → 9,05 s; mediana 9,73 → 8,00 s; média 9,39 → 7,86; p90 11,59 → 9,80; 55 turnos; 15 quadros em destaque | **Certa.** Saída do `ReplayRhythmTest` na minha execução: 10354 → 9054 ms, mediana 9734 → 8004, média 9387 → 7859, p90 11589 → 9800. **Ressalva:** a amostra usa o bot nos dois lados, e o bot está sendo mudado pela B1 agora. O número pode mudar depois do commit dela, então medir de novo no fechamento. |
| `STATE_CHANGING_EVENTS` (25) + `CELEBRATION_ONLY_EVENTS` (15) = 40 subtipos | **Certa.** São 40 subtipos de `CombatDomainEvent` em `EventsAndResults.kt`, e os 25 ramos antigos do `project` são os 25 "muda estado". |
| Fusão 700 → 350, Guarda sem carta e Centelha 280 → 140, Ressonância 1050 e Quebra 850 intactas | **Certa** (`ReplayRhythmTest`, verde). |
| O teste da FE-2 lê `PermittedSubclasses` | **Certa e robusta** (§2). |
| "A resolução do golpe ainda faz a conta própria" (A1) | **Certa**, e por isso a R-1. |
| "`FirstMatchTips.kt` ainda escreve a fórmula do teto" (A1) | **Desatualizada.** A C já trocou por `maxSpecialMitigationPct` (`FirstMatchTips.kt:26`). A cópia que sobra no texto é `ContextualHelpAndAssistanceModels.kt:61`, no core (R-1). |
| "Esconder a faixa exigiria `invisibleToUser`, experimental" (A2) | **Errada.** `clearAndSetSemantics {}` basta (R-4). |
| `PingType.HEAL` intacto; "Curar" oculto em todos os rulesets | **Certa** (`PlanningGlossaryAndAccessibilityTest`, verde; o enum não mudou). |
| "Nenhum arquivo de `core/**` foi editado" (C) | **Certa.** O diff do core fora de B1 e B2 é só a função nova da A1 em `EnemyRules.kt`. |
| O texto do motor do fim não mudou e nenhum golden muda (C) | **Certa.** `JourneyDirector.kt:471-473` está igual. A tela monta `leadPt + closingPt`, e o espaço vem do fim de `leadPt`, como no motor. |
| O marco não aparece no remoto (C) | **Certa.** `RemoteJourneyScreens.kt:149` chama `JourneySceneScreen` sem `showActMilestone`, que por padrão é falso. |
| As chaves das dicas não mudaram (C) | **Certa.** As mesmas chaves, e o progresso antigo é coberto pelo `FirstMatchTipsTest`. |
| "Ao chegar a 8" → 6 no guia (C) | **Certa** (`sparkMeterMax = 6`). |
| `hapticsEnabled` só no arquivo de preferências (A1) | **Certa** (§2). |
| Lint "não foi rodado" (C) | Rodei: **3 erros**, todos no `JourneyLote2ScreensTest` da própria C (R-0). A A1 e a A2 também não citam lint. |
