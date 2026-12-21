# Rodada 3 · Trilha E · Ligação no app: UX-4 (resumo do turno) e MOB-2 (bot avisa antes, chave de debug)

Data: 20/12/2026. Base: `main` em `071e221`, com as edições das outras trilhas do Lote 2 na mesma árvore.
Natureza: código do app e testes na JVM. **Nada foi instalado nem jogado em aparelho.** O teste instrumentado foi escrito e compilado, mas não rodou.

## 1. O que mudou e onde

### UX-4: faixa do fim do turno

- **`ui/TurnSummaryStrip.kt` (novo).** Contém:
  - `turnSummaryStripPt(summary, enemyLabels)`: só formata o `TurnSummary` do core e não tem soma própria;
  - `turnSummaryStripPt(result)`: lê `TurnSummary.of(result)` e usa os nomes de placa de `combatEnemyLabelsPt(presentationStartState.enemies)`, os mesmos da A2;
  - `turnSummarySpokenPt` (TalkBack);
  - o composable `TurnSummaryStrip`, um painel simples: botão de 48 dp, `onClickLabel` "Rever turno", sem arte e sem animação.
  - Regras do texto:
    - partes zeradas saem da frase;
    - a primeira letra fica maiúscula;
    - só quem **caiu** antes de agir recebe nome ("(Eco-Lobo 1 caiu antes)", "(Lobo 1 e Lobo 3 caíram antes)");
    - a faixa vira `null` quando o resumo é `null`, quando `isEmpty` ou quando as três partes valem 0.
- **`ui/CombatScreen.kt` (planejamento).**
  - **Quando aparece:** logo depois do replay de um turno normal, se `lastCompletedTurnResult.nextState` for este turno desta luta.
  - **Onde:** sobreposta ao topo do palco, na mesma posição do rótulo de arraste.
  - **Como some:** no próximo toque em qualquer ponto da tela. O toque é observado no passe `Initial` e não é consumido, então chega ao alvo de sempre.
  - **Toque na faixa:** abre o "Rever último turno", fluxo que já existia (`showLastTurnHistoryModal`).
  - **Ritmo do turno:** a faixa não alonga o turno nem segura o avanço automático. O replay continua sozinho e a faixa só aparece no planejamento.
  - **No remoto** (`remote != null`), não há faixa.
  - **Escolha registrada:** a faixa não ficou dentro de `BattlePlaybackScreen` nos turnos normais. Ali, o replay chama `onContinue` no último quadro, e mostrar a faixa obrigaria a esperar.
- **`ui/BattlePlaybackScreen.kt`:** só nos replays que já esperam um toque (derrota e descarte de excesso), a mesma linha entra na legenda "Sequência concluída", com a tag `turn-summary-strip`. Não aparece no remoto (`onConnection != null`). Na vitória, o brasão continua como estava.

### MOB-2: "Bot avisa antes (bridge-10, teste)"

- **`ui/PlaytestRules.kt`:** constantes da chave: tag `setting-toggle:bot-announces-first`, rótulo e detalhe.
- **`ui/HomeAndAdventureScreens.kt`:** em `MoreScreen`, mais um `SettingToggleRow` dentro do bloco `if (showDebugTools)` ("Para sessões de teste"), logo depois da Quebra em Dupla.
- **`MainActivity.kt` (sob a trava `vm.lock`):** duas linhas ligam o interruptor ao VM.
- **`persistence/SaveRepository.kt`:** `AppPreferencesSnapshot.botAnnouncesFirst = false`, com `@EncodeDefault(NEVER)`. Desligada, a chave não é gravada, e o arquivo de preferências de hoje fica com os mesmos bytes. Não há campo novo no save da jornada nem no fio.
- **`ui/RessonanciaViewModel.kt` (sob a trava `vm.lock`):**
  - `RessonanciaUiState.botAnnouncesFirst`;
  - leitura no `reloadAdventureFromDisk`, sempre `debugToolsEnabled && prefs.botAnnouncesFirst`;
  - inclusão em `preferencesSnapshotOf`;
  - `setBotAnnouncesFirst`, que não faz nada em release;
  - `syncSoloBotAnnouncement()`, que no solo local, em PLANNING, com o plano do bot aberto e a chave ligada, grava `BotPolicies.announce(soloPolicyFor(config, true), …)` nos `pings` do plano **não confirmado** do bot. A chave desligada limpa um anúncio que tenha sobrado. A função é idempotente e só mexe na memória: o próximo save leva o anúncio, e uma retomada o recalcula, porque o anúncio é puro e ignora os planos.
  - `confirmActiveHeroPlan` e `passTurnWhenHumanFallenInSolo` usam `BotPolicies.soloPolicyFor(config, soloBotAnnouncesFirst())`. Com a chave desligada, isso é exatamente `soloDefaultFor`. A escolha do empréstimo continua em `soloDefaultFor`, como a B1 indica.
- **`ui/CombatScreen.kt`:**
  - a sobrecarga local (a do VM) chama `syncSoloBotAnnouncement()` num `LaunchedEffect` a cada luta, tentativa, turno ou fase, e quando a chave muda;
  - no solo local, o chip do parceiro passa a usar `botAnnouncementChipPt`. A dupla local continua com o `partnerSignalChipPt` da L1-3.
  - Com a chave desligada, o plano aberto do bot não tem sinal, e as duas funções devolvem `null`, como hoje.
- **`ui/CoopSignals.kt`:** `botAnnouncedShortPt`, `botAnnouncedSpokenPt` e `botAnnouncementChipPt`. O chip diz o que o bot **vai** fazer. A Ponte deixa explícito que é o bot quem envia ("Ponte → você"), para tratar o risco 2 da B1. O TalkBack diz "pretende" e "pode mudar se a luta mudar", para tratar o risco 1 da B1.

### Ajustes da revisão R4 (`R4-revisao-B1-B2.md`)

- **Chip com "pretende" (condição b):** "Ilsa pretende: Congelar", "Ilsa pretende: Ponte → você", "Ilsa pretende: Atacar +1". No painel do parceiro, no solo, a linha passa de "Ilsa: Vamos de Ponte?" para "Ilsa pretende: Ponte → você" (`botAnnouncementLinesPt`).
- **R4-3:** na janela "Combinar", quando o bot do solo já anunciou a Ponte, a dica genérica "Deixe uma Ponte na borda para receber." vira "Ilsa pretende enviar uma Ponte para você." (`coopHintPt`). Nos outros casos, a dica é a de sempre.
- **R4-2, "mudou de plano": ligado** à API da B1 (§8 de `B1-bot-bridge-10.md`). Ver "Correções R4" abaixo.

### Correções R4

- **Ligação da R4-2:** `RessonanciaViewModel.soloBotAnnouncementKept(outcome)` devolve `outcome?.announcementKept` (`BotPlanOutcome.announcementKept`). O valor é `null` fora da UTILITY_10 e para o bot Caído.
- **Quando a nota aparece:** em `confirmActiveHeroPlan`, logo depois de `resolveAndPersistTurn`, se a política for a bridge-10 e o valor for `false`, o VM grava o `resultId` em `RessonanciaUiState.botChangedPlanResultId`, só na memória.
  - A faixa do fim do turno ganha, no fim, a nota discreta "Ilsa mudou de plano" (`botChangedPlanPt` em `CoopSignals.kt`).
  - Isso vale na faixa do planejamento e na legenda final do replay (parâmetro `botChangedPlanPt` de `BattlePlaybackScreen`).
  - Sem resumo, a faixa mostra só a nota.
  - A nota não lista os sinais de `broken`, para ficar curta.
- **O que não mudou:** `plan.pings` continua com o anúncio inteiro. Não há campo novo no save, no fio nem em `HeroTurnPlan`.
- **Limite:** o indicador julga o **plano**, não a resolução. Um alvo que cai antes continua fora dele (risco 1 da B1).
- **Fora do alcance:** `passTurnWhenHumanFallenInSolo`. Com o humano Caído, não há chip, então não há anúncio a desmentir na tela.
- **Testes novos:**
  - `keptFlagComesFromTheCoresOutcome` cobre `null` sem plano, `null` fora da bridge-10, `true` cumprido e `false` descumprido;
  - `brokenAnnouncementMarksTheTurnAndKeptDoesNot` usa o fluxo real do VM, com o humano sinalizando "Ponte" e "Supremo pronto". Nele, o VM marca o turno exatamente quando o core diz `false`, e só nesses turnos. A faixa termina em "Ilsa mudou de plano" e `plan.pings` continua igual ao anúncio. O teste exige ao menos um turno cumprido e um descumprido, e os dois ocorreram.

**Release:**
- `debugToolsEnabled = BuildConfig.DEBUG` é falso no release;
- o interruptor só existe dentro de `if (showDebugTools)`;
- o setter retorna sem fazer nada;
- a leitura das preferências força `false`;
- `soloBotAnnouncesFirst()` exige `debugToolsEnabled`.

A conferência foi feita por leitura e por teste (§3). `assembleRelease` não foi rodado.

## 2. Textos novos (para a trilha C levar ao guia)

| Onde | Texto |
|---|---|
| Faixa do fim do turno (modelo) | "Causaram 26 · evitaram 12 (Eco-Lobo 1 caiu antes) · Guarda segurou 6"; variações: "(Lobo 1 e Lobo 3 caíram antes)", "(Inimigo caiu antes)" se faltar o nome |
| Faixa, TalkBack | "Resumo do turno 3: Causaram 26; evitaram 12 (…); Guarda segurou 6."; ação "Rever turno" |
| Mais › Para sessões de teste | "Bot avisa antes (bridge-10, teste)"; detalhe "No solo, o parceiro mostra o que vai fazer antes de você planejar." |
| Falha ao gravar | "Falha ao salvar a preferência do aviso do bot." |
| Chip do bot (curto) | "Ilsa pretende: Atacar" / "Proteger" / "Congelar" / "Ponte → você" / "Supremo" (+ "+1" com dois sinais) |
| Chip do bot, TalkBack | "Ilsa, o bot, pretende atacar e enviar uma Ponte para você. Pode mudar se a luta mudar." ("usar o Supremo", "proteger", "congelar") |
| Painel do parceiro (solo) | "Ilsa pretende: Ponte → você" (uma linha por sinal) |
| Combinar, dica da Ponte com o anúncio do bot | "Ilsa pretende enviar uma Ponte para você." |
| Faixa, anúncio descumprido (R4-2) | "… · Ilsa mudou de plano" (ou só "Ilsa mudou de plano") |

## 3. Testes

`:app:testDebugUnitTest --tests '*TurnSummaryStripAndBotAnnounceTest*'`: **14/14 verdes** (10 iniciais + 4 dos ajustes R4). O arquivo é `app/src/test/kotlin/br/com/ressonancia/prototype/TurnSummaryStripAndBotAnnounceTest.kt`.

**Faixa (4 testes de texto e 1 com o motor real):**
- as três partes, com o nome da placa;
- partes zeradas omitidas, com maiúscula inicial;
- várias quedas na mesma frase;
- `null`, turno vazio e turno só com Vida perdida não geram faixa;
- num turno real do VM, a faixa é igual ao `TurnSummary.of` com os nomes da placa, e um resultado sem `presentationStartState` não gera faixa.

**MOB-2:**
- **Chave desligada:** a preferência começa desligada e fica fora do JSON. Em 2 turnos, o plano aberto do bot fica vazio, sem chip, e o plano confirmado é **igual** ao `planWithTrace(soloDefaultFor, …)` calculado à parte, sem ser `bridge-10`.
- **Chave ligada:** em 3 turnos, o anúncio no plano aberto é igual a `BotPolicies.announce(UTILITY_10, …)`, tem no máximo 2 sinais, nunca "Quebrar", e a chamada é idempotente. O chip começa com "Ilsa pretende: ". Na confirmação, o plano é igual ao `planWithTrace(UTILITY_10, …)`, com `botPolicyVersion = "bridge-10-anuncia"` e `pings` iguais ao anúncio. Houve anúncio em pelo menos um turno. Uma nova sessão em debug volta com a chave ligada.
- **Desligar no meio:** limpa o anúncio que sobrou.
- **Textos do chip:** "Ilsa pretende: Ponte → você +1" e a frase do TalkBack. A dupla local mantém "Vamos de Ponte? +1".
- **Release** (`debugToolsEnabled = false`): ignora o arquivo com a chave ligada, o setter não liga e o bot planeja com `soloDefaultFor`. Pela leitura da fonte, o interruptor aparece uma única vez, dentro do bloco `if (showDebugTools)`.

**Bateria completa e lint:** ver §5.

**Instrumentado escrito para depois** (`androidTest/.../ui/TurnSummaryAndBotAnnounceUiTest.kt`, compilado e **não rodado**):
- a faixa é um botão de 48 dp com descrição a 1,0× e 1,5×, e o toque abre a revisão;
- a faixa aparece no planejamento depois do replay e some no próximo toque;
- o interruptor existe com as ferramentas de teste e não existe sem elas;
- o chip "Ilsa pretende: …" aparece no solo com a chave ligada.

## 4. Depende do aparelho

- Posição da faixa sobre o palco: 54 dp abaixo da barra de status, como o rótulo de arraste. Conferir em 360 e 414 dp e em fonte 1,5×, numa luta de chefe, onde o cabeçalho é a barra do chefe, e confirmar que ela não cobre a placa de um inimigo que a pessoa precise ler antes de tocar.
- O toque que esconde a faixa precisa continuar chegando ao alvo (arrastar carta, tocar inimigo).
- TalkBack: o anúncio `Polite` da faixa e do chip "pretende".
- O chip "Ilsa pretende: Ponte → você +1" precisa caber sob o retrato em 360 dp; ele corta com reticências.
- Custo: a bridge-10 faz duas buscas por turno (B1 §7.4), e a faixa roda de novo a fase dos heróis uma vez por turno (B2 §6). Nada disso foi medido em aparelho.
- Captura e inspeção visual exigidas pelo AGENTS.md: não feitas. A faixa não usa VFX.

## 5. Bateria completa

Rodado em 20/12/2026, depois das Correções R4, com a trava de Gradle e com as outras trilhas ainda editando a árvore. Resultado da execução combinada: `BUILD SUCCESSFUL in 1m 50s`.

- `:app:testDebugUnitTest`: **528 testes em 76 classes, 0 falhas, 0 erros**. Inclui `TurnSummaryStripAndBotAnnounceTest` (14 de 14), `VfxStyleGuardrailTest` e `DuoBreakViewModelTest`.
- `:app:lintDebug`: **0 erros, 36 avisos**. Nenhum dos avisos está nos arquivos desta trilha.
- `:app:compileDebugAndroidTestKotlin`: compila.
- `:core:test`: não rodado, porque o core não foi tocado.
